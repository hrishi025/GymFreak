package com.gymfreak.app.ui.components

import androidx.compose.ui.graphics.Brush
import com.gymfreak.app.data.db.DayWithExercises
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.data.db.TrainingWithExercises
import com.gymfreak.app.ui.theme.Brand
import java.time.LocalTime

/** Most frequent muscle group of a day, used for its emoji and colour. */
fun DayWithExercises.dominantGroup(): MuscleGroup? =
    exercises.groupingBy { it.exercise.muscleGroup }.eachCount().maxByOrNull { it.value }?.key

fun DayWithExercises.isTraining() = day.trainingId != null || (!day.isRestDay && exercises.isNotEmpty())

fun DayWithExercises.emoji(): String = if (!isTraining()) "😴" else dominantGroup()?.emoji ?: "💪"

@androidx.compose.runtime.Composable
fun DayWithExercises.brush(): Brush = if (!isTraining()) Brand.violet else dominantGroup()?.brush ?: Brand.ember

/** Rough duration: ~40s per working set plus planned rest, timed sets use their target. */
fun DayWithExercises.estimatedMinutes(): Int {
    val seconds = exercises.sumOf { pe ->
        val timed = pe.exercise.trackingType == TrackingType.DURATION
        pe.item.targets.sumOf { (if (timed) it else 40) * (if (pe.item.perSide) 2 else 1) + pe.item.restSeconds }
    }
    return ((seconds + 59) / 60).coerceAtLeast(1)
}

fun TrainingWithExercises.estimatedMinutes(): Int {
    val seconds = exercises.sumOf { pe ->
        val timed = pe.exercise.trackingType == TrackingType.DURATION
        pe.item.targets.sumOf { (if (timed) it else 40) * (if (pe.item.perSide) 2 else 1) + pe.item.restSeconds }
    }
    return ((seconds + 59) / 60).coerceAtLeast(1)
}

fun greeting(now: LocalTime = LocalTime.now()): Pair<String, String> = when (now.hour) {
    in 5..11 -> "Good morning" to "☀️"
    in 12..16 -> "Good afternoon" to "⚡"
    in 17..21 -> "Good evening" to "🌆"
    else -> "Late night grind" to "🌙"
}

/** Emoji for a posture checkpoint body area / topic. */
fun areaEmoji(area: String): String {
    val a = area.lowercase()
    return when {
        listOf("head", "neck", "chin").any { it in a } -> "🙂"
        listOf("back", "spine", "torso", "posture").any { it in a } -> "🦴"
        "core" in a -> "🎯"
        listOf("shoulder", "elbow", "arm").any { it in a } -> "💪"
        listOf("wrist", "hand", "grip").any { it in a } -> "✋"
        listOf("hip", "pelvis").any { it in a } -> "🍑"
        listOf("knee", "leg").any { it in a } -> "🦵"
        listOf("feet", "foot", "stance", "step").any { it in a } -> "🦶"
        listOf("seat", "bench", "pad", "support", "cable").any { it in a } -> "🪑"
        "safety" in a -> "⛑️"
        listOf("breath").any { it in a } -> "🌬️"
        listOf("tempo", "pace", "hold").any { it in a } -> "⏱️"
        listOf("weight", "effort", "intensity", "bar", "rope").any { it in a } -> "⚖️"
        else -> "📐"
    }
}
