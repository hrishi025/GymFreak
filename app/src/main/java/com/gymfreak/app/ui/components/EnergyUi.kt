package com.gymfreak.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.SessionWithSets
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.data.repo.Profile
import com.gymfreak.app.data.seed.Reference
import com.gymfreak.app.domain.BmiCategory
import com.gymfreak.app.domain.Energy
import com.gymfreak.app.domain.EnergyPlan
import com.gymfreak.app.domain.Metrics
import com.gymfreak.app.domain.Strategy
import com.gymfreak.app.domain.formatWeight
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.Pop
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Energy guidance for this profile, or null until weight, height and age are known. Activity comes from the
 * last 4 weeks of finished workouts once there are at least 2, otherwise from the planned training days.
 */
fun Profile.energyPlan(plannedDaysPerWeek: Int, sessionsLast28Days: Int = 0): EnergyPlan? {
    val w = weightKg ?: return null
    val h = heightCm ?: return null
    val a = age ?: return null
    val sessions = if (sessionsLast28Days >= 2) (sessionsLast28Days / 4.0).roundToInt() else plannedDaysPerWeek
    return Energy.plan(w, h, a, sex, goal, sessions)
}

/** Whether the activity level came from logged workouts rather than the plan. */
fun usesLoggedActivity(sessionsLast28Days: Int) = sessionsLast28Days >= 2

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

val Strategy.color get() = when (this) {
    Strategy.SURPLUS, Strategy.LEAN_GAIN -> Pop.Lime
    Strategy.MAINTAIN -> Pop.Lavender
    Strategy.RECOMP -> Pop.Teal
    Strategy.GENTLE_DEFICIT, Strategy.DEFICIT -> Pop.Tangerine
}

/** "−0.45 kg / week" style pace label. */
fun EnergyPlan.paceLabel(): String = when {
    abs(weeklyChangeKg) < 0.05 -> "Weight stays steady"
    weeklyChangeKg > 0 -> "+${"%.2f".format(weeklyChangeKg)} kg / week"
    else -> "−${"%.2f".format(-weeklyChangeKg)} kg / week"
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

/** CDC BMI scale (15–40) with the four categories and a marker at the user's BMI. */
@Composable
fun BmiGauge(bmi: Double, modifier: Modifier = Modifier) {
    val lo = 15.0
    val hi = 40.0
    val bands = listOf(18.5 to Pop.Lavender, 25.0 to Pop.Lime, 30.0 to Pop.Tangerine, hi to Pop.Pink)
    val ink = Brand.Text
    Column(modifier) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(30.dp)) {
            val frac = ((bmi.coerceIn(lo, hi) - lo) / (hi - lo)).toFloat()
            Canvas(Modifier.fillMaxWidth().height(14.dp).offset(y = 12.dp)) {
                var start = lo
                bands.forEach { (end, color) ->
                    val x0 = ((start - lo) / (hi - lo) * size.width).toFloat()
                    val x1 = ((end - lo) / (hi - lo) * size.width).toFloat()
                    drawRoundRect(color, Offset(x0, 0f), Size(x1 - x0 - 2.dp.toPx(), size.height), CornerRadius(size.height / 2))
                    start = end
                }
            }
            Box(
                Modifier.offset(x = maxWidth * frac - 7.dp).size(14.dp, 26.dp).clip(RoundedCornerShape(7.dp)).background(ink),
            )
        }
        val label = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text("15", style = label, color = Brand.TextDim, modifier = Modifier.weight(3.5f))
            Text("18.5", style = label, color = Brand.TextDim, modifier = Modifier.weight(6.5f))
            Text("25", style = label, color = Brand.TextDim, modifier = Modifier.weight(5f))
            Row(Modifier.weight(10f)) {
                Text("30", style = label, color = Brand.TextDim)
                Spacer(Modifier.weight(1f))
                Text("40", style = label, color = Brand.TextDim)
            }
        }
    }
}

/** Full, dynamic breakdown of the energy plan with formulas and sources. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergySheet(plan: EnergyPlan, burnedToday: Int, goalLabel: String?, loggedActivity: Boolean, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Brand.Night) {
        Column(
            Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("YOUR ENERGY PLAN", style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StickerPill(plan.strategy.label.uppercase(), plan.strategy.color, tilt = -2f, style = MaterialTheme.typography.labelMedium, horizontal = 12.dp, vertical = 4.dp)
                if (goalLabel != null) StickerPill("🎯 $goalLabel", Brand.GlassStrong, content = Brand.Text, style = MaterialTheme.typography.labelMedium, horizontal = 12.dp, vertical = 4.dp)
            }

            Section("1 · Your body") {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("%.1f".format(plan.bmi), style = MaterialTheme.typography.displaySmall)
                    Text("  BMI · ${plan.bmiCategory.label}", style = MaterialTheme.typography.titleMedium, color = Brand.TextDim, modifier = Modifier.padding(bottom = 6.dp))
                }
                BmiGauge(plan.bmi, Modifier.padding(vertical = 6.dp))
                Line("Healthy weight for your height", "${formatWeight(plan.healthyMinKg.roundTo1())}–${formatWeight(plan.healthyMaxKg.roundTo1())} kg")
                Line("Your weight", "${formatWeight(plan.weightKg)} kg")
                val gap = when {
                    plan.weightKg > plan.healthyMaxKg -> "${formatWeight((plan.weightKg - plan.healthyMaxKg).roundTo1())} kg above range"
                    plan.weightKg < plan.healthyMinKg -> "${formatWeight((plan.healthyMinKg - plan.weightKg).roundTo1())} kg below range"
                    else -> "Inside the healthy range ✓"
                }
                Line("Distance to healthy range", gap, strong = true)
            }

            Section("2 · What you burn") {
                Line("Resting burn (BMR, Mifflin-St Jeor)", "${plan.bmr} kcal")
                Line(
                    "Activity: ${plan.activity.label} (PAL ${"%.2f".format(plan.activity.pal)})",
                    "${plan.sessionsPerWeek}×/wk",
                )
                Text(
                    if (loggedActivity) "Based on your workouts from the last 4 weeks." else "Based on your planned training days until you've logged a few workouts.",
                    style = MaterialTheme.typography.bodySmall, color = Brand.TextDim,
                )
                Line("Maintenance (TDEE = BMR × PAL)", "${plan.maintenance} kcal", strong = true)
            }

            Section("3 · Your daily target") {
                Text(plan.headline, style = MaterialTheme.typography.titleLarge)
                Text(plan.reason, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(bottom = 6.dp))
                Line("Eat per day", plan.intakeLabel(), strong = true)
                Line("vs maintenance", (if (plan.dailyDelta >= 0) "+" else "−") + "${abs(plan.dailyDelta)} kcal")
                Line("Expected pace", plan.paceLabel())
                plan.weeksToHealthy?.let { Line("Reach healthy range in", "~$it weeks") }
                Text(plan.advice, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            }

            Section("4 · Macros") {
                val m = plan.macros
                MacroBar(m.proteinMin, m.proteinMax, m.fat, m.carbs)
                Line("Protein (${m.proteinPerKg}${if (m.proteinBasisKg != plan.weightKg) " of ${formatWeight(m.proteinBasisKg.roundTo1())} kg ref." else ""})", "${m.proteinMin}–${m.proteinMax} g")
                Line("Fat (~28% of calories)", "${m.fat} g")
                Line("Carbs (the rest)", "${m.carbs} g")
            }

            Section("5 · Exercise") {
                Line("Weekly activity goal", "${plan.weeklyActiveMinutes} min moderate")
                Line("Burn through exercise / day", "~${plan.dailyBurnGoal} kcal", strong = true)
                Line("Burned in workouts today", "$burnedToday kcal")
                Text(
                    "Your maintenance already includes your training, so the burn goal is how you get there, not extra food.",
                    style = MaterialTheme.typography.bodySmall, color = Brand.TextDim,
                )
            }

            plan.caution?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = Pop.Maroon, modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Pop.Pink.copy(alpha = 0.55f)).padding(12.dp))
            }

            Section("Formulas used") {
                Energy.formulas.forEach { f ->
                    Text(f, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.padding(vertical = 2.dp))
                }
            }
            Text(
                "Estimates for healthy adults (±10% or more for most people). BMI is a screening measure, not a diagnosis. Re-check every couple of weeks: as your weight and training change, this plan updates automatically. Not medical advice.",
                style = MaterialTheme.typography.bodySmall, color = Brand.TextDim,
            )
            Text("SOURCES", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
            ReferenceList(Energy.references)
        }
    }
}

fun EnergyPlan.intakeLabel() = if (intakeMin == intakeMax) "$intakeMin kcal" else "$intakeMin–$intakeMax kcal"

private fun Double.roundTo1() = (this * 10).roundToInt() / 10.0

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, color = Pop.Teal, modifier = Modifier.padding(bottom = 6.dp))
        content()
    }
}

@Composable
private fun Line(label: String, value: String, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = if (strong) Brand.Text else Brand.TextDim, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(value, style = if (strong) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun MacroBar(pMin: Int, pMax: Int, fat: Int, carbs: Int) {
    val p = (pMin + pMax) / 2 * 4f
    val f = fat * 9f
    val c = carbs * 4f
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(14.dp).clip(CircleShape)) {
        listOf(p to Pop.Pink, f to Pop.Tangerine, c to Pop.Lime).filter { it.first > 0 }.forEach { (v, col) ->
            Box(Modifier.weight(v).height(14.dp).background(col))
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf("Protein" to Pop.Pink, "Fat" to Pop.Tangerine, "Carbs" to Pop.Lime).forEach { (l, col) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(col))
                Text(" $l", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
            }
        }
    }
}
