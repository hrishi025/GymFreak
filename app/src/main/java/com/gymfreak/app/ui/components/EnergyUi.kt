package com.gymfreak.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.SessionWithSets
import com.gymfreak.app.domain.Metrics
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.data.repo.Profile
import com.gymfreak.app.data.seed.Reference
import com.gymfreak.app.domain.BmiCategory
import com.gymfreak.app.domain.Energy
import com.gymfreak.app.domain.EnergyPlan
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.Pop

/** Energy guidance for this profile, or null until weight, height and age are known. */
fun Profile.energyPlan(trainingDaysPerWeek: Int): EnergyPlan? {
    val w = weightKg ?: return null
    val h = heightCm ?: return null
    val a = age ?: return null
    return Energy.plan(w, h, a, sex, goal, trainingDaysPerWeek)
}

/** Calories for a session: the watch reading when synced, otherwise cardio estimates plus MET for lifting time. */
fun SessionWithSets.estimatedKcal(weightKg: Double, exercises: Map<String, ExerciseEntity>): Int {
    session.kcal?.let { return it.toInt() }
    val end = session.finishedAt ?: System.currentTimeMillis()
    val minutes = ((end - session.startedAt) / 60000.0).coerceIn(0.0, 300.0)
    val cardio = sets.filter { it.completed && !it.skipped && it.trackingType == TrackingType.DURATION }
        .mapNotNull { set -> exercises[set.exerciseId]?.let(Metrics::kindOf)?.let { kind -> set to kind } }
    val cardioMinutes = cardio.sumOf { (set, _) -> (set.durationSeconds ?: 0) / 60.0 }.coerceAtMost(minutes)
    val cardioKcal = cardio.sumOf { (set, kind) -> Metrics.calories(set, kind, weightKg) ?: 0.0 }
    return Energy.workoutKcal(weightKg, minutes, cardioMinutes, cardioKcal)
}

val BmiCategory.color get() = when (this) {
    BmiCategory.UNDERWEIGHT -> Pop.Lavender
    BmiCategory.HEALTHY -> Pop.Lime
    BmiCategory.OVERWEIGHT -> Pop.Tangerine
    BmiCategory.OBESITY -> Pop.Pink
}

/** Tappable list of sources; opens each link in the browser. */
@Composable
fun ReferenceList(references: List<Reference>, modifier: Modifier = Modifier) {
    val uri = LocalUriHandler.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        references.forEach { ref ->
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { runCatching { uri.openUri(ref.url) } }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Pop.Teal))
                Spacer(Modifier.width(8.dp))
                Text(ref.title, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, "Open source", tint = Brand.TextDim, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Full breakdown of the daily energy plan with its sources. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergySheet(plan: EnergyPlan, burnedToday: Int, goalLabel: String?, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Brand.Night) {
        Column(
            Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("YOUR ENERGY PLAN", style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StickerPill("BMI ${"%.1f".format(plan.bmi)} · ${plan.bmiCategory.label}", plan.bmiCategory.color, style = MaterialTheme.typography.labelMedium, horizontal = 12.dp, vertical = 4.dp)
                if (goalLabel != null) StickerPill("🎯 $goalLabel", Pop.Teal, style = MaterialTheme.typography.labelMedium, horizontal = 12.dp, vertical = 4.dp)
            }
            GlassCard(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                EnergyRow("Resting burn (BMR)", "${plan.bmr} kcal")
                EnergyRow("Maintenance (with training)", "${plan.maintenance} kcal")
                EnergyRow("Eat per day", if (plan.intakeMin == plan.intakeMax) "${plan.intakeMin} kcal" else "${plan.intakeMin}–${plan.intakeMax} kcal", strong = true)
                EnergyRow("Burn through exercise / day", "~${plan.dailyBurnGoal} kcal", strong = true)
                EnergyRow("Weekly activity goal", "${plan.weeklyActiveMinutes} min")
                EnergyRow("Burned in workouts today", "$burnedToday kcal")
            }
            Text(plan.advice, style = MaterialTheme.typography.bodyMedium)
            plan.caution?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = Pop.Maroon, modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Pop.Pink.copy(alpha = 0.5f)).padding(12.dp))
            }
            Text(
                "Estimates only (±10% or more for most people). BMI is a screening measure, not a diagnosis. Workout calories use your logged cardio numbers or MET values unless your watch synced the session.",
                style = MaterialTheme.typography.bodySmall, color = Brand.TextDim,
            )
            Text("SOURCES", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim, modifier = Modifier.padding(top = 4.dp))
            ReferenceList(Energy.references)
        }
    }
}

@Composable
private fun EnergyRow(label: String, value: String, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = if (strong) Brand.Text else Brand.TextDim, modifier = Modifier.weight(1f))
        Text(value, style = if (strong) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium)
    }
}
