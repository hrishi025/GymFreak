package com.gymfreak.app.domain

import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.data.db.SetLogEntity
import com.gymfreak.app.data.db.TrackingType

/** Extra values a set can carry besides weight/reps/time, e.g. treadmill speed and incline. */
enum class Metric(val key: String, val label: String, val unit: String, val step: Double, val decimal: Boolean, val max: Double) {
    SPEED("speed", "Speed", "km/h", 0.5, true, 40.0),
    INCLINE("incline", "Incline", "%", 0.5, true, 40.0),
    LEVEL("level", "Level", "", 1.0, false, 40.0),
    DISTANCE("distance", "Distance", "km", 0.1, true, 300.0),
    CALORIES("kcal", "Calories", "kcal", 10.0, false, 5000.0),
    CADENCE("rpm", "Cadence", "rpm", 5.0, false, 250.0),
    STROKE_RATE("spm", "Stroke rate", "spm", 1.0, false, 80.0),
    FLOORS("floors", "Floors", "", 1.0, false, 1000.0),
    HEART_RATE("hr", "Avg HR", "bpm", 1.0, false, 230.0);

    fun clamp(value: Double) = value.coerceIn(0.0, max)
    fun format(value: Double?) = when {
        value == null -> ""
        decimal -> formatWeight(value)
        else -> value.toInt().toString()
    }

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key }
    }
}

/** Which machine the exercise uses; drives default metrics and calorie estimates. */
enum class CardioKind(val met: Double) { TREADMILL(0.0), ELLIPTICAL(5.0), BIKE(7.0), ROWER(7.0), STAIRS(9.0), ROPE(11.0), SWIM(7.0), RUN(0.0), OTHER(6.0) }

object Metrics {
    fun kindOf(e: ExerciseEntity): CardioKind? {
        val text = "${e.id} ${e.name} ${e.equipment}".lowercase()
        return when {
            "treadmill" in text -> CardioKind.TREADMILL
            "elliptical" in text || "cross trainer" in text -> CardioKind.ELLIPTICAL
            "bike" in text || "cycl" in text || "spin" in text -> CardioKind.BIKE
            "row" in text && e.muscleGroup == MuscleGroup.CARDIO -> CardioKind.ROWER
            "stair" in text || "step mill" in text || "stepper" in text -> CardioKind.STAIRS
            "rope" in text || "skipping" in text -> CardioKind.ROPE
            "swim" in text -> CardioKind.SWIM
            "run" in text || "jog" in text || "walk" in text || "sprint" in text -> CardioKind.RUN
            e.muscleGroup == MuscleGroup.CARDIO -> CardioKind.OTHER
            else -> null
        }
    }

    fun defaultsFor(kind: CardioKind?): List<Metric> = when (kind) {
        CardioKind.TREADMILL -> listOf(Metric.SPEED, Metric.INCLINE, Metric.DISTANCE, Metric.CALORIES)
        CardioKind.ELLIPTICAL -> listOf(Metric.LEVEL, Metric.INCLINE, Metric.DISTANCE, Metric.CALORIES)
        CardioKind.BIKE -> listOf(Metric.LEVEL, Metric.CADENCE, Metric.DISTANCE, Metric.CALORIES)
        CardioKind.ROWER -> listOf(Metric.LEVEL, Metric.STROKE_RATE, Metric.DISTANCE, Metric.CALORIES)
        CardioKind.STAIRS -> listOf(Metric.LEVEL, Metric.FLOORS, Metric.CALORIES)
        CardioKind.ROPE -> listOf(Metric.CALORIES, Metric.HEART_RATE)
        CardioKind.SWIM, CardioKind.RUN -> listOf(Metric.DISTANCE, Metric.CALORIES, Metric.HEART_RATE)
        CardioKind.OTHER -> listOf(Metric.LEVEL, Metric.DISTANCE, Metric.CALORIES)
        null -> emptyList()
    }

    /** Metrics chosen for the exercise, or sensible defaults for its machine. Only timed exercises carry them. */
    fun forExercise(e: ExerciseEntity?): List<Metric> {
        if (e == null || e.trackingType != TrackingType.DURATION) return emptyList()
        return e.metrics.mapNotNull(Metric::of).ifEmpty { defaultsFor(kindOf(e)) }
    }

    /** Average speed when distance and time are both known (km/h). */
    fun averageSpeed(distanceKm: Double?, seconds: Int?): Double? =
        if (distanceKm == null || seconds == null || distanceKm <= 0 || seconds <= 0) null else distanceKm / (seconds / 3600.0)

    /**
     * Calories for a timed set: the logged value when present, otherwise a MET estimate (MET × kg × hours).
     * Treadmill/running METs follow speed and incline (ACSM-style approximation).
     */
    fun calories(set: SetLogEntity, kind: CardioKind?, bodyWeightKg: Double?): Double? {
        set.metrics[Metric.CALORIES.key]?.takeIf { it > 0 }?.let { return it }
        val seconds = set.durationSeconds ?: return null
        val weight = bodyWeightKg ?: return null
        if (kind == null || seconds <= 0) return null
        val speed = set.metrics[Metric.SPEED.key] ?: averageSpeed(set.metrics[Metric.DISTANCE.key], seconds)
        val incline = set.metrics[Metric.INCLINE.key] ?: 0.0
        val met = when (kind) {
            CardioKind.TREADMILL, CardioKind.RUN -> when {
                speed == null -> if (kind == CardioKind.RUN) 8.0 else 4.0
                speed < 6.5 -> 2.5 + speed * 0.3 + incline * 0.35
                else -> speed * 1.0 + incline * 0.5
            }
            else -> kind.met + (set.metrics[Metric.LEVEL.key] ?: 0.0) * 0.15
        }
        return met.coerceIn(2.0, 18.0) * weight * seconds / 3600.0
    }
}
