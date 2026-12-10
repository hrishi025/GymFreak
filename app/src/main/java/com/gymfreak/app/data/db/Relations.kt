package com.gymfreak.app.data.db

import androidx.room.Embedded
import androidx.room.Relation

data class PlanExerciseWithExercise(
    @Embedded val item: PlanExerciseEntity,
    @Relation(parentColumn = "exerciseId", entityColumn = "id") val exercise: ExerciseEntity,
)

data class DayWithExercises(
    @Embedded val day: PlanDayEntity,
    @Relation(entity = PlanExerciseEntity::class, parentColumn = "trainingId", entityColumn = "trainingId")
    val exercises: List<PlanExerciseWithExercise>,
) {
    val sorted get() = exercises.sortedBy { it.item.position }
}

data class TrainingWithExercises(
    @Embedded val training: TrainingEntity,
    @Relation(entity = PlanExerciseEntity::class, parentColumn = "id", entityColumn = "trainingId")
    val exercises: List<PlanExerciseWithExercise>,
) {
    val sorted get() = exercises.sortedBy { it.item.position }
}

data class SessionWithSets(
    @Embedded val session: SessionEntity,
    @Relation(parentColumn = "id", entityColumn = "sessionId") val sets: List<SetLogEntity>,
)

/** Best set of an exercise within one finished session, for progress charts. */
data class ExerciseProgressPoint(
    val sessionId: Long,
    val epochDay: Long,
    val maxWeightKg: Double?,
    val maxReps: Int?,
    val totalSeconds: Int?,
    val volumeKg: Double?,
)

data class LoggedExercise(val exerciseId: String, val exerciseName: String, val sessions: Int, val lastEpochDay: Long)
