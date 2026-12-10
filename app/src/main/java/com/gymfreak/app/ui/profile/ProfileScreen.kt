package com.gymfreak.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.repo.Experience
import com.gymfreak.app.data.repo.Goal
import com.gymfreak.app.data.repo.Profile
import com.gymfreak.app.data.repo.Sex
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.PillChip
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.components.Tag
import com.gymfreak.app.ui.components.glassFieldColors
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map

class ProfileViewModel(private val c: AppContainer) : ViewModel() {
    val profile = c.profile.profile.map { it as Profile? }.stateIn(this, null)
    suspend fun save(name: String, age: Int?, sex: Sex, height: Double?, goal: Goal?, level: Experience?, target: Double?) =
        c.profile.save(name, age, sex, height, goal, level, target)
    suspend fun logWeight(kg: Double) = c.profile.logWeight(kg)
}

@Composable
fun ProfileScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, _ -> ProfileViewModel(c) }
    val loadedProfile by vm.profile.collectAsStateWithLifecycle()
    val profile = loadedProfile ?: Profile()
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var age by rememberSaveable { mutableStateOf("") }
    var height by rememberSaveable { mutableStateOf("") }
    var targetWeight by rememberSaveable { mutableStateOf("") }
    var currentWeight by rememberSaveable { mutableStateOf("") }
    var sex by rememberSaveable { mutableStateOf(Sex.UNSPECIFIED) }
    var goal by rememberSaveable { mutableStateOf<Goal?>(null) }
    var experience by rememberSaveable { mutableStateOf<Experience?>(null) }
    var loaded by rememberSaveable { mutableStateOf(false) }
    var saved by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(loadedProfile) {
        val savedProfile = loadedProfile ?: return@LaunchedEffect
        if (!loaded) {
            name = savedProfile.name
            age = savedProfile.age?.toString().orEmpty()
            height = savedProfile.heightCm?.let(::formatNumber).orEmpty()
            targetWeight = savedProfile.targetWeightKg?.let(::formatNumber).orEmpty()
            currentWeight = savedProfile.weightKg?.let(::formatNumber).orEmpty()
            sex = savedProfile.sex
            goal = savedProfile.goal
            experience = savedProfile.experience
            loaded = true
        }
    }

    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader("Your profile", eyebrow = "Personal settings", onBack = onBack)
        GlassCard(Modifier.fillMaxWidth().padding(horizontal = 18.dp), contentPadding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(64.dp).background(Brand.ember, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (profile.initials.isBlank()) Glyph("👤", 32.dp, tint = Brand.OnEmber)
                    else Text(profile.initials, style = MaterialTheme.typography.headlineMedium, color = Brand.OnEmber)
                }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(name.ifBlank { "Your name" }, style = MaterialTheme.typography.titleLarge)
                    Text(
                        listOfNotNull(age.takeIf { it.isNotBlank() }?.let { "$it years" }, profile.weightKg?.let { "${formatNumber(it)} kg" }).joinToString(" · ").ifBlank { "Your info stays on this phone" },
                        style = MaterialTheme.typography.bodySmall,
                        color = Brand.TextDim,
                    )
                }
                Tag("ON DEVICE", color = Brand.Mint)
            }
        }

        GlassCard(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            Text("About you", style = MaterialTheme.typography.titleMedium)
            ProfileField("Name", name, { name = it.take(40) }, "First name or nickname")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileField("Age", age, { age = it.filter(Char::isDigit).take(3) }, "Years", Modifier.weight(1f), numeric = true)
                ProfileField("Height", height, { height = decimal(it) }, "cm", Modifier.weight(1f), numeric = true, decimal = true)
            }
            Text("Sex (optional)", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim, modifier = Modifier.padding(top = 4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Sex.entries.forEach { item -> PillChip(item.label, sex == item, { sex = item }) }
            }
            Text("Primary goal", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim, modifier = Modifier.padding(top = 4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Goal.entries.forEach { item -> PillChip(item.label, goal == item, { goal = if (goal == item) null else item }) }
            }
            Text("Experience", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim, modifier = Modifier.padding(top = 4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Experience.entries.forEach { item -> PillChip(item.label, experience == item, { experience = if (experience == item) null else item }) }
            }
            ProfileField("Target weight", targetWeight, { targetWeight = decimal(it) }, "kg", numeric = true, decimal = true)
        }

        GlassCard(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            Text("Body weight", style = MaterialTheme.typography.titleMedium)
            Text("A private trend, not a score. One reading per day; today's entry can be updated.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileField("Today", currentWeight, { currentWeight = decimal(it) }, "kg", Modifier.weight(1f), numeric = true, decimal = true)
                androidx.compose.material3.IconButton(onClick = {
                    currentWeight.toDoubleOrNull()?.let { value -> scope.launch { vm.logWeight(value) } }
                }) { Glyph("➕", 22.dp, tint = Brand.Ember) }
            }
            if (profile.weightKg != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tag("Current · ${formatNumber(profile.weightKg!!)} kg", emoji = "⚖️")
                    profile.bmi?.let { Tag("BMI · ${formatNumber(it)}", emoji = "📊", color = Brand.TextDim) }
                    profile.targetWeightKg?.let { target -> Tag("Goal · ${formatNumber(target)} kg", emoji = "🎯") }
                }
                if (profile.bmi != null) Text("BMI is a rough estimate, not a health assessment.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
            }
            if (profile.weights.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("Recent readings", style = MaterialTheme.typography.labelLarge, color = Brand.TextDim)
                profile.weights.takeLast(7).asReversed().forEach { entry ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(ProgramCalendar.format(entry.epochDay, "EEE, d MMM"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text("${formatNumber(entry.weightKg)} kg", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }

        GradientButton(
            if (saved) "Saved" else "Save profile",
            onClick = {
                scope.launch {
                    vm.save(name, age.toIntOrNull(), sex, height.toDoubleOrNull(), goal, experience, targetWeight.toDoubleOrNull())
                    saved = true
                }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            icon = Icons.Rounded.Save,
        )
    }
}

@Composable
private fun ProfileField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    decimal: Boolean = false,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
        OutlinedTextField(
            value = value,
            onValueChange = onValue,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(placeholder) },
            keyboardOptions = KeyboardOptions(keyboardType = if (!numeric) KeyboardType.Text else if (decimal) KeyboardType.Decimal else KeyboardType.Number),
            colors = glassFieldColors(),
        )
    }
}

private fun decimal(text: String) = text.filter { it.isDigit() || it == '.' }.take(6)
private fun formatNumber(value: Double) = if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(value)
