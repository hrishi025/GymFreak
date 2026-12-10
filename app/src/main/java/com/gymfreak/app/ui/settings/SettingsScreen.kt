package com.gymfreak.app.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.graphics.Color
import com.gymfreak.app.ui.theme.AccentColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.gymfreak.app.AppContainer
import com.gymfreak.app.RestTimerController
import com.gymfreak.app.data.repo.AppSettings
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.domain.formatSeconds
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.ConfirmDialog
import com.gymfreak.app.ui.components.EmojiBadge
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.PillChip
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.components.SectionTitle
import com.gymfreak.app.ui.plan.switchColors
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import kotlinx.coroutines.launch

private const val PRIVACY_POLICY_URL = "https://hrishi025.github.io/GymFreak/privacy-policy/"

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings = c.settings.settings.stateIn(this, AppSettings())
    fun setRest(s: Int) = viewModelScope.launch { c.settings.setDefaultRest(s) }
    fun setVibrate(on: Boolean) = viewModelScope.launch { c.settings.setVibrate(on) }
    fun setKeepScreenOn(on: Boolean) = viewModelScope.launch { c.settings.setKeepScreenOn(on) }
    fun setAnimatedGuides(on: Boolean) = viewModelScope.launch { c.settings.setAnimatedGuides(on) }
    fun setRestAlerts(on: Boolean) = viewModelScope.launch { c.restTimer.setAlertsEnabled(on) }
    fun setWeeklyTarget(target: Int) = viewModelScope.launch { c.gamification.setWeeklyTarget(target) }
    fun setTheme(mode: String) = viewModelScope.launch { c.settings.setThemeMode(mode) }
    fun setAccent(accent: String) = viewModelScope.launch { c.settings.setAccent(accent) }

    suspend fun export(uri: Uri): Result<Unit> = runCatching { c.backup.export(uri) }
    suspend fun import(uri: Uri): Result<Unit> = runCatching {
        c.backup.import(uri)
        c.restTimer.restoreActive()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, openHealth: () -> Unit, openProfile: () -> Unit) {
    val vm = appViewModel { c, _ -> SettingsViewModel(c) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var pendingImport by rememberSaveable { mutableStateOf<Uri?>(null) }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.setRestAlerts(granted)
        if (!granted) scope.launch { snackbar.showSnackbar("Allow notifications to get rest timer alerts while your screen is off.") }
    }
    val notificationsAllowed = RestTimerController.canNotify(context)
    LaunchedEffect(notificationsAllowed, settings.restAlerts) {
        if (!notificationsAllowed && settings.restAlerts) vm.setRestAlerts(false)
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            snackbar.showSnackbar(vm.export(uri).fold({ "Backup saved" }, { "Backup failed: ${it.message}" }))
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingImport = uri }
    val inset = Modifier.padding(horizontal = 18.dp)

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
            ScreenHeader("Settings", eyebrow = "Make it yours", onBack = onBack)

            PremiumSettingsCard(inset)

            SectionTitle("Appearance", inset, emoji = "🎨")
            GlassCard(inset.fillMaxWidth()) {
                Text("Theme", style = MaterialTheme.typography.titleMedium)
                FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Triple("SYSTEM", "System", "📱"), Triple("LIGHT", "Light", "☀️"), Triple("DARK", "Dark", "🌙")).forEach { (k, label, icon) ->
                        PillChip(label, settings.themeMode == k, { vm.setTheme(k) }, emoji = icon)
                    }
                }
                Text("Accent color", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 18.dp))
                Text("Buttons, highlights and progress use this color.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AccentColor.entries.forEach { accent ->
                        val selected = (AccentColor.entries.firstOrNull { it.name == settings.accent } ?: AccentColor.MAROON) == accent
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(accent.main)
                                .border(if (selected) 3.dp else 0.dp, if (selected) Brand.Text else Color.Transparent, CircleShape)
                                .clickable(onClickLabel = "${accent.label} accent") { vm.setAccent(accent.name) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = "${accent.label} selected", tint = accent.onMain, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }

            SectionTitle("Workout", inset, emoji = "🏋️")
            GlassCard(inset.fillMaxWidth()) {
                Text("Default rest for new exercises", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(1.dp))
                FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 45, 60, 90, 120, 180).forEach { s -> PillChip(formatSeconds(s), settings.defaultRestSeconds == s, { vm.setRest(s) }) }
                }
                ToggleRow("📳", "Vibrate when timer ends", "Buzz at the end of rest and timed sets", settings.vibrateOnRestEnd, vm::setVibrate)
                ToggleRow("💡", "Keep screen on", "Screen stays awake during workouts", settings.keepScreenOn, vm::setKeepScreenOn)
                ToggleRow(
                    "🔔",
                    "Rest timer notifications",
                    "Show a countdown and alert when rest ends, even with the screen off",
                    settings.restAlerts && notificationsAllowed,
                ) { enabled ->
                    when {
                        !enabled -> vm.setRestAlerts(false)
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsAllowed ->
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else -> vm.setRestAlerts(true)
                    }
                }
                ToggleRow("🎬", "Animated exercise guides", "Streams demo animations once, then works offline", settings.animatedGuides, vm::setAnimatedGuides)
            }

            SectionTitle("Goals & rewards", inset, emoji = "🏆")
            GlassCard(inset.fillMaxWidth()) {
                Text("Weekly workout target", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (settings.weeklyTarget == 0) "Automatic · based on your active plan"
                    else "${settings.weeklyTarget} workouts per week",
                    style = MaterialTheme.typography.bodySmall,
                    color = Brand.TextDim,
                    modifier = Modifier.padding(top = 4.dp),
                )
                FlowRow(
                    Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PillChip("Auto", settings.weeklyTarget == 0, { vm.setWeeklyTarget(0) }, emoji = "⚙️")
                    (1..7).forEach { target ->
                        PillChip("$target / wk", settings.weeklyTarget == target, { vm.setWeeklyTarget(target) })
                    }
                }
                Text(
                    "Consistency rewards are capped by this target. You never earn extra points for exceeding it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Brand.TextDim,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }

            SectionTitle("Connected apps", inset, emoji = "⌚")
            GlassCard(inset.fillMaxWidth(), contentPadding = 6.dp) {
                ActionRow(
                    "💚", "Health & Watch",
                    if (com.gymfreak.app.ui.premium.LocalTier.current == com.gymfreak.app.data.premium.Tier.PREMIUM) "Health Connect (Galaxy/Wear OS/Fitbit/Garmin) and Apple Health import"
                    else "★ Premium · Health Connect and Apple Health import",
                    Brand.mint,
                    openHealth,
                )
            }

            SectionTitle("Your data", inset, emoji = "🔐")
            GlassCard(inset.fillMaxWidth(), contentPadding = 6.dp) {
                ActionRow("👤", "Profile", "Name, body weight, goals and training experience", Brand.ember, openProfile)
                ActionRow("🔒", "Workout and health data stay on this phone", "No account or workout-data server. Basic ads may send ad-request and device data to Google AdMob; exercise animations are streamed.", Brand.mint, null)
                val activity = androidx.activity.compose.LocalActivity.current
                if (activity != null && com.gymfreak.app.ads.Ads.privacyOptionsRequired(context)) {
                    ActionRow("🛡️", "Ad privacy", "Change your ad consent choices", Brand.violet) { com.gymfreak.app.ads.Ads.showPrivacyOptions(activity) }
                }
                ActionRow("📄", "Privacy policy", "How GymFreak handles profile, workout, health and ad data", Brand.violet) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)))
                }
                ActionRow("📤", "Export backup", "Plans, exercises, photos & history in one .zip", Brand.ember) {
                    exportLauncher.launch("gymfreak-backup-${ProgramCalendar.format(ProgramCalendar.todayEpochDay(), "yyyy-MM-dd")}.zip")
                }
                ActionRow("📥", "Restore from backup", "Replaces all data on this phone", Brand.violet) {
                    importLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                }
            }

            SectionTitle("About", inset, emoji = "✨")
            GlassCard(inset.fillMaxWidth()) {
                Text("GymFreak 1.0", style = MaterialTheme.typography.titleMedium.copy(brush = Brand.ember))
                Text(
                    "Exercise photos and instructions: free-exercise-db (public domain). Exercise animations: ExerciseDB by AscendAPI (oss.exercisedb.dev, free tier, non-commercial). Font: Outfit (SIL Open Font License). Form cues are general guidance, not medical advice.",
                    style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }

    pendingImport?.let { uri ->
        ConfirmDialog(
            "Restore backup?", "Everything currently in the app will be replaced with the backup's contents.", "Restore",
            onConfirm = { scope.launch { snackbar.showSnackbar(vm.import(uri).fold({ "Backup restored" }, { "Restore failed: ${it.message}" })) } },
            onDismiss = { pendingImport = null },
        )
    }
}

@Composable
private fun ToggleRow(emoji: String, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp).clickable { onChange(!checked) }, verticalAlignment = Alignment.CenterVertically) {
        EmojiBadge(emoji, size = 40.dp, brush = Brand.violet)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
        }
        Switch(checked, onChange, colors = switchColors())
    }
}

@Composable
private fun ActionRow(emoji: String, title: String, subtitle: String, brush: Brush, onClick: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EmojiBadge(emoji, size = 42.dp, brush = brush)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
        }
        if (onClick != null) Icon(Icons.Rounded.ChevronRight, null, tint = Brand.TextDim)
    }
}

/** Membership card at the top of Settings: current tier and a way to unlock or manage Premium. */
@Composable
private fun PremiumSettingsCard(modifier: Modifier) {
    val premium = com.gymfreak.app.ui.premium.LocalTier.current == com.gymfreak.app.data.premium.Tier.PREMIUM
    val open = com.gymfreak.app.ui.premium.LocalOpenPremium.current
    Row(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(com.gymfreak.app.ui.theme.Pop.Maroon).clickable(onClick = open).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(if (premium) "★ PREMIUM ACTIVE" else "YOU'RE ON BASIC", style = MaterialTheme.typography.labelSmall, color = com.gymfreak.app.ui.theme.Pop.Lime)
            Text(if (premium) "Thanks for going Premium" else "Go Premium", style = MaterialTheme.typography.titleLarge, color = com.gymfreak.app.ui.theme.Pop.Cream)
            Text(
                if (premium) "No ads · all programs and tools unlocked" else "No ads, every program, plan tools, full energy plan and watch sync",
                style = MaterialTheme.typography.bodySmall, color = com.gymfreak.app.ui.theme.Pop.Cream.copy(alpha = 0.8f),
            )
        }
        Text(if (premium) "Manage ›" else "Unlock ›", style = MaterialTheme.typography.labelMedium, color = com.gymfreak.app.ui.theme.Pop.Lime)
    }
}
