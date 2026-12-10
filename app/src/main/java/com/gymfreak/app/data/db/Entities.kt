package com.gymfreak.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

enum class MuscleGroup(val label: String) {
    CHEST("Chest"), BACK("Back"), SHOULDERS("Shoulders"), BICEPS("Biceps"), TRICEPS("Triceps"),
    LEGS("Legs"), CORE("Core"), CARDIO("Cardio"), MOBILITY("Mobility"), OTHER("Other")
}

/** How an exercise is measured when logging a set. */
enum class TrackingType(val label: String) {
    WEIGHT_REPS("Weight × reps"), REPS("Reps only"), DURATION("Time")
}

/** Why a session exists. SWAPPED = a different plan day than scheduled; EXTRA = bonus session after the planned one. */
enum class SessionKind { PLANNED, SWAPPED, EXTRA, QUICK }

/** Where an exercise block in a session came from. */
enum class SetOrigin { PLANNED, ADDED, EXTRA }

@Serializable
@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val muscleGroup: MuscleGroup,
    val trackingType: TrackingType,
    val equipment: String = "",
    val instructions: List<String> = emptyList(),
    /** Bundled guide images (asset paths). */
    val builtInImages: List<String> = emptyList(),
    /** Photo the user attached, stored in app-private storage (file name inside images dir). */
    val userImage: String? = null,
    val notes: String = "",
    val isCustom: Boolean = false,
    val isArchived: Boolean = false,
    /** Animated demonstration (ExerciseDB GIF), streamed and cached on-device. */
    val gifUrl: String? = null,
    /** Posture checkpoints, mistakes, breathing and alternative postures. */
    val form: FormGuide? = null,
    /** "beginner" | "intermediate" | "expert" from the bundled library. */
    val level: String? = null,
    /** Lower-case muscle names from the bundled library (e.g. "triceps"), used to rank replacements. */
    @ColumnInfo(defaultValue = "[]") val secondaryMuscles: List<String> = emptyList(),
    /** Machine/cardio metrics to log per set (keys of `domain.Metric`); empty = inferred from the exercise. */
    @ColumnInfo(defaultValue = "[]") val metrics: List<String> = emptyList(),
)

@Serializable
data class FormGuide(
    val checkpoints: List<FormCue> = emptyList(),
    val mistakes: List<String> = emptyList(),
    val breathing: String = "",
    val variations: List<FormVariation> = emptyList(),
)

@Serializable
data class FormCue(val area: String, val cue: String)

/** level: "easier" | "harder" | "alternative". [exerciseId] links to a library exercise when available. */
@Serializable
data class FormVariation(val level: String, val name: String, val note: String, val exerciseId: String? = null)

@Serializable
@Entity(tableName = "plans")
data class PlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val totalWeeks: Int = 6,
    /** Epoch day of the Monday the program started; null = not started. */
    val startEpochDay: Long? = null,
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

/** A reusable workout (e.g. "Push day"): its exercises live in plan_exercises; plans assign it to weekdays. */
@Serializable
@Entity(tableName = "trainings")
data class TrainingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * One weekday of a plan. [trainingId] null = rest day. [title] mirrors the training name so history,
 * Today and swaps keep working without a join.
 */
@Serializable
@Entity(
    tableName = "plan_days",
    foreignKeys = [
        ForeignKey(PlanEntity::class, ["id"], ["planId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(TrainingEntity::class, ["id"], ["trainingId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("planId"), Index("trainingId")],
)
data class PlanDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long,
    /** 1 = Monday … 7 = Sunday (java.time.DayOfWeek value). */
    val dayOfWeek: Int,
    val title: String,
    val notes: String = "",
    val isRestDay: Boolean = false,
    val trainingId: Long? = null,
)

@Serializable
@Entity(
    tableName = "plan_exercises",
    foreignKeys = [
        ForeignKey(TrainingEntity::class, ["id"], ["trainingId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ExerciseEntity::class, ["id"], ["exerciseId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("trainingId"), Index("exerciseId")],
)
data class PlanExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trainingId: Long,
    val exerciseId: String,
    val position: Int,
    /**
     * One entry per set: target reps (e.g. [12,12,12] or pyramid [15,12,10]),
     * or target seconds when the exercise uses [TrackingType.DURATION].
     */
    val targets: List<Int> = listOf(12, 12, 12),
    val targetWeightKg: Double? = null,
    val restSeconds: Int = 90,
    val perSide: Boolean = false,
    val notes: String = "",
)

@Serializable
@Entity(tableName = "sessions", indices = [Index("epochDay"), Index("planId")])
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long?,
    val dayId: Long?,
    val title: String,
    val epochDay: Long,
    val weekNumber: Int?,
    val startedAt: Long = System.currentTimeMillis(),
    val finishedAt: Long? = null,
    val notes: String = "",
    /** Filled from a connected watch (Health Connect / Apple Health) when available. */
    val avgHr: Int? = null,
    val maxHr: Int? = null,
    val kcal: Double? = null,
    @ColumnInfo(defaultValue = "PLANNED") val kind: SessionKind = SessionKind.PLANNED,
    /** The plan day that was scheduled for this date (differs from [dayId] after a swap). */
    val scheduledDayId: Long? = null,
    /** Running rest timer, persisted so it survives process death. */
    val restEndsAt: Long? = null,
    val restTotalSeconds: Int? = null,
    /** Remaining rest while paused; [restEndsAt] is null while paused. */
    val restPausedRemainingMs: Long? = null,
)

@Serializable
@Entity(
    tableName = "set_logs",
    foreignKeys = [ForeignKey(SessionEntity::class, ["id"], ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId"), Index("exerciseId")],
)
data class SetLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    /** Not a foreign key on purpose: history survives deleting an exercise. */
    val exerciseId: String,
    val exerciseName: String,
    val trackingType: TrackingType,
    /** Order of the exercise inside the session. */
    val exerciseOrder: Int,
    val setIndex: Int,
    /** Planned reps, or planned seconds for DURATION exercises. */
    val target: Int? = null,
    val reps: Int? = null,
    val weightKg: Double? = null,
    val durationSeconds: Int? = null,
    val restSeconds: Int = 90,
    val perSide: Boolean = false,
    val completed: Boolean = false,
    @ColumnInfo(defaultValue = "PLANNED") val origin: SetOrigin = SetOrigin.PLANNED,
    /** Skipped sets stay in history but never count for volume, PRs or points. */
    @ColumnInfo(defaultValue = "0") val skipped: Boolean = false,
    /** Original exercise id when this block replaced another one (equipment busy, etc.). */
    val replacedFromId: String? = null,
    /** Muscle group snapshot so stats survive exercise edits. */
    val muscleGroup: MuscleGroup? = null,
    /** What the user did in this set last time, captured when the workout started. */
    val prevWeightKg: Double? = null,
    val prevReps: Int? = null,
    val prevDurationSeconds: Int? = null,
    /** The user edited this set; completing the previous set will not overwrite it. */
    @ColumnInfo(defaultValue = "0") val touched: Boolean = false,
    /** Extra machine/cardio values keyed by `domain.Metric.key` (speed, incline, level, distance, kcal…). */
    @ColumnInfo(defaultValue = "{}") val metrics: Map<String, Double> = emptyMap(),
)

@Serializable
@Entity(tableName = "settings")
data class SettingEntity(@PrimaryKey val key: String, val value: String)

enum class HealthSource(val label: String) { APPLE_HEALTH("Apple Health"), HEALTH_CONNECT("Health Connect") }

/** Daily totals imported from a health source (one row per day per source). */
@Serializable
@Entity(tableName = "daily_health", primaryKeys = ["epochDay", "source"])
data class DailyHealthEntity(
    val epochDay: Long,
    val source: HealthSource,
    val steps: Long? = null,
    val activeKcal: Double? = null,
    val restingHr: Int? = null,
    val avgHr: Int? = null,
    val maxHr: Int? = null,
)

/** A workout recorded by a watch / other app, imported for history and heart-rate matching. */
@Serializable
@Entity(tableName = "external_workouts", indices = [Index("startMs")])
data class ExternalWorkoutEntity(
    @PrimaryKey val id: String,
    val source: HealthSource,
    val type: String,
    val title: String,
    val startMs: Long,
    val endMs: Long,
    val kcal: Double? = null,
    val avgHr: Int? = null,
    val maxHr: Int? = null,
    val distanceM: Double? = null,
)

enum class CheckInSource { MANUAL, AUTO }

@Serializable
@Entity(tableName = "check_ins")
data class CheckInEntity(
    @PrimaryKey val epochDay: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val source: CheckInSource = CheckInSource.MANUAL,
)

enum class PointsType(val label: String) {
    CHECK_IN("Daily check-in"),
    EXERCISE("Exercise completed"),
    WORKOUT("Workout finished"),
    ALL_PLANNED("All planned exercises"),
    EXTRA_EXERCISE("Extra exercise"),
    EXTRA_GROUP("Extra muscle group"),
    PR("Personal record"),
    WEEKLY_TARGET("Weekly target hit"),
    WEEKLY_STREAK("Weekly streak"),
}

/** Append-only reward log. [dedupeKey] makes every award idempotent. */
@Serializable
@Entity(
    tableName = "points_ledger",
    indices = [Index(value = ["dedupeKey"], unique = true), Index("epochDay"), Index("sessionId")],
)
data class PointsEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    val sessionId: Long?,
    val type: PointsType,
    val points: Int,
    val dedupeKey: String,
    val detail: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

enum class OverrideMode { TODAY_ONLY, SWAP_WEEK }

/** Date-specific schedule change; the plan itself is untouched. [dayId] null = rest. */
@Serializable
@Entity(tableName = "schedule_overrides")
data class ScheduleOverrideEntity(
    @PrimaryKey val epochDay: Long,
    val planId: Long,
    val dayId: Long?,
    val mode: OverrideMode,
)

/** One body-weight reading per day, for the profile trend and calorie estimates. */
@Serializable
@Entity(tableName = "body_weights")
data class BodyWeightEntity(
    @PrimaryKey val epochDay: Long,
    val weightKg: Double,
    val createdAt: Long = System.currentTimeMillis(),
)
