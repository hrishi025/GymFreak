package com.gymfreak.app.ui.library

import com.gymfreak.app.ui.components.AppBottomSheet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.SetLogEntity
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.data.repo.QuickLog
import com.gymfreak.app.domain.Metric
import com.gymfreak.app.domain.Metrics
import com.gymfreak.app.domain.formatWeight
import com.gymfreak.app.ui.components.GlassButton
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.GlassIconButton
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.Tag
import com.gymfreak.app.ui.components.glassFieldColors
import com.gymfreak.app.ui.theme.Brand
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseQuickLogSheet(
    exercise: ExerciseEntity,
    previous: List<SetLogEntity>,
    onDismiss: () -> Unit,
    onSubmit: (QuickLog) -> Unit,
) {
    val timed = exercise.trackingType == TrackingType.DURATION
    val metrics = Metrics.forExercise(exercise)
    val last = previous.lastOrNull()
    var sets by rememberSaveable(exercise.id) { mutableIntStateOf(if (timed) 1 else maxOf(1, previous.size).coerceAtMost(20)) }
    var reps by rememberSaveable(exercise.id) { mutableStateOf((last?.reps ?: 12).toString()) }
    var weight by rememberSaveable(exercise.id) { mutableStateOf(formatWeight(last?.weightKg)) }
    var minutes by rememberSaveable(exercise.id) { mutableStateOf(last?.durationSeconds?.let { formatWeight(it / 60.0) }.orEmpty()) }
    var rest by rememberSaveable(exercise.id) { mutableIntStateOf(last?.restSeconds ?: 60) }
    var completed by rememberSaveable(exercise.id) { mutableStateOf(true) }
    val metricValues = remember(exercise.id) {
        mutableStateMapOf<String, String>().apply {
            metrics.forEach { metric -> put(metric.key, last?.metrics?.get(metric.key)?.let(metric::format).orEmpty()) }
        }
    }
    val repsValid = reps.toIntOrNull()?.let { it in 1..999 } == true
    val durationSeconds = minutes.toDoubleOrNull()?.let { (it * 60).toInt() } ?: 0
    val durationValid = durationSeconds in 1..21_600
    val canSubmit = !completed || if (timed) durationValid else repsValid

    AppBottomSheet(onDismissRequest = onDismiss, containerColor = Brand.Night) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Quick log", style = MaterialTheme.typography.headlineSmall)
                Text(exercise.name, style = MaterialTheme.typography.titleMedium, color = Brand.Ember)
                Text("Values are saved with this workout so you can review or correct them.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
            }

            GlassCard(Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Sets", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
                        Text("$sets", style = MaterialTheme.typography.headlineSmall)
                    }
                    GlassIconButton(Icons.Rounded.Remove, "Remove a set", { sets = (sets - 1).coerceAtLeast(1) })
                    Spacer(Modifier.width(8.dp))
                    GlassIconButton(Icons.Rounded.Add, "Add a set", { sets = (sets + 1).coerceAtMost(20) }, tint = Brand.Ember)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (timed) {
                        NumberField("Duration", minutes, { minutes = it }, "min", decimal = true, modifier = Modifier.weight(1f))
                        NumberField("Rest", rest.toString(), { rest = it.toIntOrNull()?.coerceIn(0, 900) ?: 0 }, "sec", modifier = Modifier.weight(1f))
                    } else {
                        NumberField("Weight", weight, { weight = it }, "kg", decimal = true, modifier = Modifier.weight(1f))
                        NumberField("Reps", reps, { reps = it }, "reps", modifier = Modifier.weight(1f))
                    }
                }
                if (timed && minutes.isNotBlank() && !durationValid) {
                    Text("Enter a duration between 1 second and 360 minutes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (!timed) NumberField("Rest between sets", rest.toString(), { rest = it.toIntOrNull()?.coerceIn(0, 900) ?: 0 }, "sec", modifier = Modifier.fillMaxWidth())
            }

                if (metrics.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Machine details", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Tag("Optional", color = Brand.TextDim)
                    }
                    metrics.forEach { metric ->
                        NumberField(
                            metric.label,
                            metricValues[metric.key].orEmpty(),
                            { metricValues[metric.key] = it },
                            metric.unit.ifBlank { "value" },
                            metric.decimal,
                            Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            GlassCard(Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Already completed?", style = MaterialTheme.typography.titleSmall)
                        Text("Turn off to start these sets live in the workout screen.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                    }
                    Switch(checked = completed, onCheckedChange = { completed = it })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                GlassButton("Cancel", onDismiss, Modifier.weight(1f))
                GradientButton(
                    if (completed) "Log $sets sets" else "Start live",
                    onClick = {
                        onSubmit(
                            QuickLog(
                                sets = sets,
                                reps = reps.toIntOrNull(),
                                weightKg = weight.toDoubleOrNull(),
                                durationSeconds = durationSeconds.takeIf { timed },
                                restSeconds = rest,
                                metrics = metricValues.mapNotNull { (key, value) -> value.toDoubleOrNull()?.let { key to (Metric.of(key)?.clamp(it) ?: it) } }.toMap(),
                                markDone = completed,
                            )
                        )
                    },
                    Modifier.weight(1f),
                    enabled = canSubmit,
                    height = 50.dp,
                )
            }
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    unit: String,
    decimal: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
        OutlinedTextField(
            value = value,
            onValueChange = { typed -> if (typed.matches(if (decimal) Regex("""\d{0,4}([.,]\d{0,2})?""") else Regex("""\d{0,5}"""))) onValue(typed.replace(',', '.')) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            suffix = { Text(unit, style = MaterialTheme.typography.labelSmall, color = Brand.TextDim) },
            keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
            colors = glassFieldColors(),
        )
    }
}
