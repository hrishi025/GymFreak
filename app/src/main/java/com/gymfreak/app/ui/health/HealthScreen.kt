package com.gymfreak.app.ui.health

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.HealthConnectClient
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.ExternalWorkoutEntity
import com.gymfreak.app.data.db.HealthSource
import com.gymfreak.app.data.health.DayHealth
import com.gymfreak.app.data.health.ImportState
import com.gymfreak.app.data.health.SyncState
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.BarChart
import com.gymfreak.app.ui.components.EmojiBadge
import com.gymfreak.app.ui.components.GlassButton
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.components.SectionTitle
import com.gymfreak.app.ui.components.StatTile
import com.gymfreak.app.ui.components.Tag
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class HealthViewModel(private val c: AppContainer) : ViewModel() {
    val health = c.health
    val days = health.observeDays(ProgramCalendar.todayEpochDay() - 6).stateIn(this, emptyList())
    val workouts = health.observeWorkouts().stateIn(this, emptyList())
    val appleDays = health.observeDayCount(HealthSource.APPLE_HEALTH).stateIn(this, 0)
    val granted = health.granted
    val sync = health.syncState
    val import = health.importState
    val sdkStatus get() = health.connect.sdkStatus()

    fun refresh() = viewModelScope.launch { health.refreshPermissions() }
    fun syncNow() = health.syncHealthConnect()
    fun importApple(uri: Uri) = health.importAppleHealth(uri)
}

@Composable
fun HealthScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, _ -> HealthViewModel(c) }
    val days by vm.days.collectAsStateWithLifecycle()
    val workouts by vm.workouts.collectAsStateWithLifecycle()
    val appleDays by vm.appleDays.collectAsStateWithLifecycle()
    val granted by vm.granted.collectAsStateWithLifecycle()
    val sync by vm.sync.collectAsStateWithLifecycle()
    val import by vm.import.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissions = rememberLauncherForActivityResult(vm.health.connect.requestContract()) { result -> if (result.isNotEmpty()) vm.syncNow() else vm.refresh() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.importApple(uri) }
    LaunchedEffect(Unit) { vm.refresh() }
    val inset = Modifier.padding(horizontal = 18.dp)
    val today = days.firstOrNull { it.epochDay == ProgramCalendar.todayEpochDay() }

    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenHeader("Health & Watch", eyebrow = "Connected apps", subtitle = "Heart rate, calories and steps from your watch, matched to your workouts.", onBack = onBack) }
        item { StepsHero(today, inset) }

        item { SectionTitle("Health Connect", inset, emoji = "⌚") }
        item {
            GlassCard(inset.fillMaxWidth(), border = if (granted.isNotEmpty()) Brand.mint else Brand.glassStroke) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiBadge("💚", brush = Brand.mint, size = 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Android watches & apps", style = MaterialTheme.typography.titleMedium)
                        Text("Galaxy Watch, Wear OS, Fitbit, Garmin, Mi Band…", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                    }
                }
                Spacer(Modifier.height(14.dp))
                when {
                    vm.sdkStatus != HealthConnectClient.SDK_AVAILABLE -> {
                        Text("Health Connect isn't installed or needs an update.", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(10.dp))
                        GradientButton("Get Health Connect", {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.google.android.apps.healthdata")))
                        }, Modifier.fillMaxWidth(), brush = Brand.mint)
                    }
                    granted.isEmpty() -> {
                        Text("Connect once and GymFreak syncs automatically. Your watch app must also be sharing with Health Connect.", style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim)
                        Spacer(Modifier.height(12.dp))
                        GradientButton("Connect Health Connect", { permissions.launch(vm.health.connect.permissions) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Link, brush = Brand.mint)
                    }
                    else -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Tag("Connected", emoji = "✅", color = Brand.Mint)
                            Tag("${granted.size}/${vm.health.connect.permissions.size} permissions")
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            when (val s = sync) {
                                SyncState.Running -> "Syncing…"
                                is SyncState.Done -> "Synced ${timeLabel(s.at)} · ${s.days} days · ${s.workouts} watch workouts"
                                is SyncState.Failed -> "Sync failed: ${s.message}"
                                SyncState.Idle -> "Syncs automatically when you open the app and finish a workout."
                            },
                            style = MaterialTheme.typography.bodySmall, color = Brand.TextDim,
                        )
                        if (sync == SyncState.Running) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp), color = Brand.Mint, trackColor = Brand.GlassStrong)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GradientButton("Sync now", vm::syncNow, Modifier.weight(1f), icon = Icons.Rounded.Sync, brush = Brand.mint, height = 48.dp)
                            GlassButton("Permissions", {
                                val action = if (Build.VERSION.SDK_INT >= 34) "android.health.connect.action.MANAGE_HEALTH_PERMISSIONS" else "androidx.health.ACTION_HEALTH_CONNECT_SETTINGS"
                                runCatching {
                                    context.startActivity(Intent(action).putExtra(Intent.EXTRA_PACKAGE_NAME, context.packageName))
                                }.onFailure { permissions.launch(vm.health.connect.permissions) }
                            })
                        }
                    }
                }
            }
        }

        item { SectionTitle("Google Fit", inset, emoji = "💙") }
        item {
            GlassCard(inset.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiBadge("❤️", brush = Brand.violet, size = 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Import from Google Fit", style = MaterialTheme.typography.titleMedium)
                        Text("Google Fit shares its data through Health Connect.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                    }
                }
                Spacer(Modifier.height(12.dp))
                listOf(
                    "Open Google Fit, then choose Profile and Settings.",
                    "Turn on “Sync Fit with Health Connect”",
                    "Connect Health Connect above, then tap Sync now — Fit steps, workouts and heart rate appear here",
                ).forEachIndexed { i, step ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text("${i + 1}.", style = MaterialTheme.typography.labelLarge, color = Brand.Violet, modifier = Modifier.width(22.dp))
                        Text(step, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(
                    "This is an on-phone import; GymFreak does not need your Google password. Google is retiring its older Fit API, so Health Connect is the supported sync path.",
                    style = MaterialTheme.typography.bodySmall, color = Brand.TextDim,
                )
                Spacer(Modifier.height(12.dp))
                GradientButton("Open Google Fit to enable sync", {
                    val launch = context.packageManager.getLaunchIntentForPackage(GOOGLE_FIT)
                    context.startActivity(launch ?: Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$GOOGLE_FIT")))
                }, Modifier.fillMaxWidth(), brush = Brand.violet)
            }
        }

        item { SectionTitle("Apple Watch", inset, emoji = "🍎") }
        item {
            GlassCard(inset.fillMaxWidth(), border = if (appleDays > 0) Brand.violet else Brand.glassStroke) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiBadge("⌚", brush = Brand.violet, size = 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Import from Apple Health", style = MaterialTheme.typography.titleMedium)
                        Text("Apple Watch data lives on the iPhone. Export it once, import here.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                    }
                }
                Spacer(Modifier.height(12.dp))
                listOf(
                    "On the iPhone open the Health app",
                    "Tap your profile picture → Export All Health Data",
                    "Send export.zip to this phone (Drive, Quick Share, USB…)",
                    "Tap Choose export below and pick the file",
                ).forEachIndexed { i, step ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text("${i + 1}.", style = MaterialTheme.typography.labelLarge.copy(brush = Brand.violet), modifier = Modifier.width(22.dp))
                        Text(step, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(12.dp))
                when (val s = import) {
                    is ImportState.Running -> {
                        Text("Reading export… ${NumberFormat.getIntegerInstance().format(s.records)} records", style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp), color = Brand.Violet, trackColor = Brand.GlassStrong)
                    }
                    is ImportState.Done -> Text("Imported ${s.days} days and ${s.workouts} workouts · heart rate matched to ${s.matchedSessions} GymFreak sessions", style = MaterialTheme.typography.bodyMedium, color = Brand.Mint)
                    is ImportState.Failed -> Text(s.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    ImportState.Idle -> if (appleDays > 0) Text("$appleDays days imported so far. Import a newer export any time to update.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                }
                Spacer(Modifier.height(12.dp))
                GradientButton(
                    if (appleDays > 0) "Import newer export" else "Choose export",
                    { picker.launch(arrayOf("application/zip", "application/xml", "text/xml", "application/octet-stream")) },
                    Modifier.fillMaxWidth(), icon = Icons.Rounded.UploadFile, brush = Brand.violet, enabled = import !is ImportState.Running,
                )
            }
        }

        if (days.any { it.steps != null }) item {
            SectionTitle("Steps this week", inset, emoji = "👟")
            GlassCard(inset.fillMaxWidth()) {
                val week = (6 downTo 0).map { ProgramCalendar.todayEpochDay() - it }
                BarChart(week.map { d -> (days.firstOrNull { it.epochDay == d }?.steps ?: 0L).toDouble() }, week.map { ProgramCalendar.format(it, "EEE").take(2) })
            }
        }
        if (workouts.isNotEmpty()) {
            item { SectionTitle("Watch workouts", inset, emoji = "🏃") }
            items(workouts.take(20), key = { it.id }) { w -> WatchWorkoutRow(w, inset) }
        }
    }
}

private const val GOOGLE_FIT = "com.google.android.apps.fitness"

/** Sandow "Steps Taken": rounded-square rings, big total and three icon stats. */
@Composable
private fun StepsHero(today: DayHealth?, modifier: Modifier) {
    val nf = NumberFormat.getIntegerInstance()
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        com.gymfreak.app.ui.components.ActivityRings(
            listOf(
                com.gymfreak.app.ui.components.RingSpec(((today?.steps ?: 0L) / 8000f), listOf(com.gymfreak.app.ui.theme.Tokens.Orange)),
                com.gymfreak.app.ui.components.RingSpec(((today?.activeKcal ?: 0.0) / 500.0).toFloat(), listOf(com.gymfreak.app.ui.theme.Tokens.Gray80)),
                com.gymfreak.app.ui.components.RingSpec(((today?.maxHr ?: 0) / 180f), listOf(com.gymfreak.app.ui.theme.Tokens.Blue)),
            ),
            size = 220.dp, stroke = 26.dp, gap = 8.dp,
        ) { Glyph("👟", 34.dp, tint = Brand.Ember) }
        Spacer(Modifier.height(18.dp))
        Text(today?.steps?.let(nf::format) ?: "—", style = MaterialTheme.typography.displayMedium)
        Text("total steps today", style = MaterialTheme.typography.titleMedium, color = Brand.TextDim)
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            com.gymfreak.app.ui.components.IconStat("🔥", today?.activeKcal?.let { nf.format(it.toInt()) } ?: "—", "kcal", com.gymfreak.app.ui.theme.Tokens.Orange)
            com.gymfreak.app.ui.components.IconStat("💤", today?.restingHr?.toString() ?: "—", "resting bpm", com.gymfreak.app.ui.theme.Tokens.Gray60)
            com.gymfreak.app.ui.components.IconStat("❤️", today?.maxHr?.toString() ?: "—", "max bpm", com.gymfreak.app.ui.theme.Tokens.Blue)
        }
    }
}

@Composable
private fun TodayTiles(today: DayHealth?, modifier: Modifier) {
    val nf = NumberFormat.getIntegerInstance()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(today?.steps?.let(nf::format) ?: "—", "Steps today", "👟", Modifier.weight(1f), Brand.mint)
            StatTile(today?.activeKcal?.let { nf.format(it.toInt()) } ?: "—", "Active kcal", "🔥", Modifier.weight(1f), Brand.ember)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(today?.restingHr?.toString() ?: "—", "Resting bpm", "💤", Modifier.weight(1f), Brand.violet)
            StatTile(today?.maxHr?.toString() ?: "—", "Max bpm", "❤️", Modifier.weight(1f), Brand.sunrise)
        }
    }
}

@Composable
private fun WatchWorkoutRow(w: ExternalWorkoutEntity, modifier: Modifier) {
    GlassCard(modifier.fillMaxWidth(), contentPadding = 12.dp, shape = MaterialTheme.shapes.medium) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(if (w.source == HealthSource.APPLE_HEALTH) "🍎" else "⌚", brush = if (w.source == HealthSource.APPLE_HEALTH) Brand.violet else Brand.mint, size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(w.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    Instant.ofEpochMilli(w.startMs).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE d MMM, HH:mm")) +
                        " · ${((w.endMs - w.startMs) / 60000)} min",
                    style = MaterialTheme.typography.bodySmall, color = Brand.TextDim,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                w.kcal?.let {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glyph("🔥", 13.dp, Modifier.padding(end = 3.dp), tint = Brand.Ember)
                        Text("${it.toInt()} kcal", style = MaterialTheme.typography.labelMedium)
                    }
                }
                w.avgHr?.let {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glyph("❤️", 13.dp, Modifier.padding(end = 3.dp), tint = Brand.TextDim)
                        Text("$it bpm", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
                    }
                }
                w.distanceM?.let {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glyph("📍", 13.dp, Modifier.padding(end = 3.dp), tint = Brand.TextDim)
                        Text("${"%.1f".format(it / 1000)} km", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

private fun timeLabel(at: Long): String {
    val minutes = (System.currentTimeMillis() - at) / 60000
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        else -> Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("d MMM, HH:mm"))
    }
}
