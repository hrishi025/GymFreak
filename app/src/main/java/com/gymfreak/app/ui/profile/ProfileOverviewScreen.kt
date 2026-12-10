package com.gymfreak.app.ui.profile

import com.gymfreak.app.ui.components.AppBottomSheet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.BodyWeightEntity
import com.gymfreak.app.data.repo.Experience
import com.gymfreak.app.data.repo.Goal
import com.gymfreak.app.data.repo.Profile
import com.gymfreak.app.data.repo.Sex
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.GradientCard
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.LineChart
import com.gymfreak.app.ui.components.PillChip
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.components.Tag
import com.gymfreak.app.ui.components.glassFieldColors
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import kotlinx.coroutines.launch
import java.util.Locale

private class ProfileOverviewViewModel(private val c: AppContainer) : ViewModel() {
    val profile = c.profile.profile.stateIn(this, Profile())
    suspend fun save(name: String, age: Int?, sex: Sex, height: Double?, goal: Goal?, level: Experience?, target: Double?) =
        c.profile.save(name, age, sex, height, goal, level, target)
    suspend fun logWeight(kg: Double) = c.profile.logWeight(kg)
    suspend fun deleteWeight(epochDay: Long) = c.profile.deleteWeight(epochDay)
}

@Composable
fun ProfileOverviewScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, _ -> ProfileOverviewViewModel(c) }
    val profile by vm.profile.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var showEdit by rememberSaveable { mutableStateOf(false) }
    var weightInput by rememberSaveable { mutableStateOf("") }
    var weightMessage by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(profile.weightKg) {
        if (weightInput.isBlank()) weightInput = profile.weightKg?.let(::formatNumber).orEmpty()
    }
    val recent = profile.weights.takeLast(7)
    val change = if (recent.size >= 2) recent.last().weightKg - recent[recent.lastIndex - 1].weightKg else null

    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader("Profile", eyebrow = "Your training identity", onBack = onBack, actions = {
            androidx.compose.foundation.layout.Box {
                androidx.compose.material3.IconButton(onClick = { showEdit = true }) {
                    androidx.compose.material3.Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = Brand.Text)
                }
            }
        })

        GradientCard(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            brush = Brand.hero,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(64.dp).background(Color.White.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (profile.initials.isBlank()) Glyph("👤", 32.dp, tint = Color.White)
                    else Text(profile.initials, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(profile.name.ifBlank { "Your profile" }, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text(
                        listOfNotNull(
                            profile.age?.let { "$it years" },
                            profile.goal?.label,
                            profile.experience?.label,
                        ).joinToString(" · ").ifBlank { "Add a few details to personalize your training" },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
            Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileMetric("CURRENT WEIGHT", profile.weightKg?.let { "${formatNumber(it)} kg" } ?: "—", Modifier.weight(1f))
                ProfileMetric("TARGET", profile.targetWeightKg?.let { "${formatNumber(it)} kg" } ?: "—", Modifier.weight(1f))
                ProfileMetric("HEIGHT", profile.heightCm?.let { "${formatNumber(it)} cm" } ?: "—", Modifier.weight(1f))
            }
        }

        com.gymfreak.app.ui.premium.MembershipBadgeCard(
            memberName = profile.name,
            modifier = Modifier.padding(horizontal = 18.dp),
        )

        GlassCard(Modifier.fillMaxWidth().padding(horizontal = 18.dp), contentPadding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Body weight", style = MaterialTheme.typography.titleLarge)
                    Text("A simple trend, not a daily score.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                }
                profile.bmi?.let { Tag("BMI ${formatNumber(it)}", emoji = "📊", color = Brand.TextDim) }
            }
            if (profile.bmi != null) {
                Text("BMI is a rough estimate, not a health assessment.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(top = 6.dp))
            }
            Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = weightInput,
                    onValueChange = { weightInput = decimal(it); weightMessage = null },
                    label = { Text("Today's weight") },
                    suffix = { Text("kg") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = glassFieldColors(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )
                GradientButton(
                    "Log today's weight",
                    onClick = {
                        val kg = weightInput.toDoubleOrNull()
                        if (kg == null || kg !in 25.0..350.0) {
                            weightMessage = "Enter a value from 25 to 350 kg."
                        } else {
                            scope.launch {
                                vm.logWeight(kg)
                                weightMessage = "Weight saved for today."
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            weightMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(top = 4.dp)) }
            if (recent.size >= 2) {
                Spacer(Modifier.height(12.dp))
                LineChart(recent.map { it.weightKg }, Modifier.fillMaxWidth().height(120.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(ProgramCalendar.format(recent.first().epochDay, "d MMM"), style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
                    Text(ProgramCalendar.format(recent.last().epochDay, "d MMM"), style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
                }
                change?.let {
                    val sign = if (it > 0) "+" else ""
                    Text("Change from previous log: $sign${formatNumber(it)} kg", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim, modifier = Modifier.padding(top = 4.dp))
                }
            } else {
                Text("Log a few readings to see your trend here.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(top = 8.dp))
            }
        }

        GlassCard(Modifier.fillMaxWidth().padding(horizontal = 18.dp), contentPadding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Recent readings", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("${profile.weights.size} total", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
            }
            if (profile.weights.isEmpty()) {
                Text("Your weight history will appear here after your first log.", style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim, modifier = Modifier.padding(top = 8.dp))
            } else {
                profile.weights.asReversed().take(5).forEach { reading ->
                    WeightHistoryRow(reading) {
                        scope.launch {
                            vm.deleteWeight(reading.epochDay)
                            weightMessage = "Reading removed."
                        }
                    }
                }
            }
        }

        GlassCard(Modifier.fillMaxWidth().padding(horizontal = 18.dp), contentPadding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph("🔒", 20.dp, Modifier.padding(end = 10.dp), tint = Brand.Mint)
                Column {
                    Text("Private by default", style = MaterialTheme.typography.titleSmall)
                    Text("Profile and weight data stay on this device and are included only in your local backup.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                }
            }
        }
    }

    if (showEdit) {
        ProfileEditSheet(
            profile = profile,
            onSave = { name, age, sex, height, goal, experience, target ->
                scope.launch {
                    vm.save(name, age, sex, height, goal, experience, target)
                    showEdit = false
                }
            },
            onDismiss = { showEdit = false },
        )
    }
}

@Composable
private fun ProfileMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
        Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun WeightHistoryRow(reading: BodyWeightEntity, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph("⚖️", 18.dp, Modifier.padding(end = 10.dp), tint = Brand.TextDim)
        Text(ProgramCalendar.format(reading.epochDay, "EEE, d MMM"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text("${formatNumber(reading.weightKg)} kg", style = MaterialTheme.typography.titleSmall)
        androidx.compose.material3.IconButton(onClick = onDelete) {
            androidx.compose.material3.Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove weight reading", tint = Brand.TextDim)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileEditSheet(profile: Profile, onSave: (String, Int?, Sex, Double?, Goal?, Experience?, Double?) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var age by rememberSaveable { mutableStateOf(profile.age?.toString().orEmpty()) }
    var height by rememberSaveable { mutableStateOf(profile.heightCm?.let(::formatNumber).orEmpty()) }
    var target by rememberSaveable { mutableStateOf(profile.targetWeightKg?.let(::formatNumber).orEmpty()) }
    var sex by rememberSaveable { mutableStateOf(profile.sex) }
    var goal by rememberSaveable { mutableStateOf(profile.goal) }
    var experience by rememberSaveable { mutableStateOf(profile.experience) }
    AppBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Personal details", style = MaterialTheme.typography.headlineSmall)
            Text("Optional. Used only to personalize your experience and estimate cardio calories.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
            OutlinedTextField(name, { name = it.take(40) }, label = { Text("Name") }, singleLine = true, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(age, { age = it.filter(Char::isDigit).take(3) }, label = { Text("Age") }, suffix = { Text("years") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.weight(1f))
                OutlinedTextField(height, { height = decimal(it) }, label = { Text("Height") }, suffix = { Text("cm") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.weight(1f))
            }
            Text("Sex · optional", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Sex.entries.forEach { value -> PillChip(value.label, sex == value, { sex = value }) }
            }
            Text("Primary goal", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Goal.entries.forEach { value -> PillChip(value.label, goal == value, { goal = if (goal == value) null else value }) }
            }
            Text("Experience", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Experience.entries.forEach { value -> PillChip(value.label, experience == value, { experience = if (experience == value) null else value }) }
            }
            OutlinedTextField(target, { target = decimal(it) }, label = { Text("Target weight") }, suffix = { Text("kg") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            GradientButton(
                "Save profile",
                {
                    onSave(name.trim(), age.toIntOrNull(), sex, height.toDoubleOrNull(), goal, experience, target.toDoubleOrNull())
                },
                Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun decimal(value: String): String =
    value.filter { it.isDigit() || it == '.' }.let { filtered ->
        filtered.indexOf('.').let { dot -> if (dot < 0) filtered else filtered.take(dot + 1) + filtered.drop(dot + 1).replace(".", "") }
    }

private fun formatNumber(value: Double): String = String.format(Locale.US, "%.1f", value).removeSuffix(".0")
