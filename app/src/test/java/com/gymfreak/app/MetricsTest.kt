package com.gymfreak.app

import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.data.db.SetLogEntity
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.domain.CardioKind
import com.gymfreak.app.domain.Metric
import com.gymfreak.app.domain.Metrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetricsTest {
    private fun exercise(id: String, name: String, group: MuscleGroup = MuscleGroup.CARDIO, type: TrackingType = TrackingType.DURATION, metrics: List<String> = emptyList()) =
        ExerciseEntity(id = id, name = name, muscleGroup = group, trackingType = type, equipment = "machine", metrics = metrics)

    private fun set(seconds: Int, vararg metrics: Pair<String, Double>) = SetLogEntity(
        sessionId = 1, exerciseId = "x", exerciseName = "x", trackingType = TrackingType.DURATION,
        exerciseOrder = 0, setIndex = 0, durationSeconds = seconds, metrics = metrics.toMap(),
    )

    @Test fun treadmillGetsSpeedAndIncline() {
        val m = Metrics.forExercise(exercise("treadmill_walk", "Treadmill Walk"))
        assertTrue(Metric.SPEED in m && Metric.INCLINE in m)
    }

    @Test fun machinesGetTheirOwnMetrics() {
        assertTrue(Metric.CADENCE in Metrics.forExercise(exercise("stationary_bike", "Stationary Bike")))
        assertTrue(Metric.STROKE_RATE in Metrics.forExercise(exercise("rowing_machine", "Rowing Machine")))
        assertTrue(Metric.FLOORS in Metrics.forExercise(exercise("stair_climber", "Stair Climber")))
    }

    @Test fun strengthExercisesHaveNoMetricsAndBarbellRowIsNotARower() {
        assertTrue(Metrics.forExercise(exercise("bb_row", "Barbell Row", MuscleGroup.BACK, TrackingType.WEIGHT_REPS)).isEmpty())
        assertNull(Metrics.kindOf(exercise("bb_row", "Barbell Row", MuscleGroup.BACK, TrackingType.WEIGHT_REPS)))
    }

    @Test fun customSelectionWins() {
        assertEquals(listOf(Metric.LEVEL), Metrics.forExercise(exercise("c", "Assault Bike", metrics = listOf("level"))))
    }

    @Test fun caloriesPreferLoggedValueThenEstimate() {
        assertEquals(250.0, Metrics.calories(set(1800, "kcal" to 250.0), CardioKind.TREADMILL, 80.0)!!, 0.01)
        val walk = Metrics.calories(set(1800, "speed" to 5.0, "incline" to 8.0), CardioKind.TREADMILL, 80.0)!!
        val flat = Metrics.calories(set(1800, "speed" to 5.0), CardioKind.TREADMILL, 80.0)!!
        assertTrue("incline burns more", walk > flat)
        assertNull("no body weight, no estimate", Metrics.calories(set(1800), CardioKind.BIKE, null))
    }

    @Test fun averageSpeed() {
        assertEquals(10.0, Metrics.averageSpeed(5.0, 1800)!!, 0.001)
        assertNull(Metrics.averageSpeed(null, 1800))
    }
}
