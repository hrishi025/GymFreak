package com.gymfreak.app.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.gymfreak.app.data.db.DailyHealthEntity
import com.gymfreak.app.data.db.ExternalWorkoutEntity
import com.gymfreak.app.data.db.HealthSource
import com.gymfreak.app.data.db.SessionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId

/** Thin wrapper around Android Health Connect (Galaxy Watch, Wear OS, Fitbit, Garmin… all write here). */
class HealthConnectManager(private val context: Context) {
    val readSteps = HealthPermission.getReadPermission(StepsRecord::class)
    val readCalories = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
    val readHeartRate = HealthPermission.getReadPermission(HeartRateRecord::class)
    val readRestingHr = HealthPermission.getReadPermission(RestingHeartRateRecord::class)
    val readExercise = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    val writeExercise = HealthPermission.getWritePermission(ExerciseSessionRecord::class)
    val permissions = setOf(readSteps, readCalories, readHeartRate, readRestingHr, readExercise, writeExercise)

    fun requestContract() = PermissionController.createRequestPermissionResultContract()

    fun sdkStatus(): Int = HealthConnectClient.getSdkStatus(context)
    val isAvailable get() = sdkStatus() == HealthConnectClient.SDK_AVAILABLE

    private val client by lazy { HealthConnectClient.getOrCreate(context) }

    suspend fun granted(): Set<String> = if (isAvailable) client.permissionController.getGrantedPermissions() else emptySet()

    /** Per-day steps, active calories and heart rate for the last [days] days. */
    suspend fun readDaily(granted: Set<String>, days: Long, zone: ZoneId = ZoneId.systemDefault()): List<DailyHealthEntity> {
        val metrics = buildSet {
            if (readSteps in granted) add(StepsRecord.COUNT_TOTAL)
            if (readCalories in granted) add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            if (readHeartRate in granted) { add(HeartRateRecord.BPM_AVG); add(HeartRateRecord.BPM_MAX) }
            if (readRestingHr in granted) add(RestingHeartRateRecord.BPM_AVG)
        }
        if (metrics.isEmpty()) return emptyList()
        val start = LocalDate.now(zone).minusDays(days - 1).atStartOfDay()
        val groups = client.aggregateGroupByPeriod(
            AggregateGroupByPeriodRequest(metrics, TimeRangeFilter.between(start, LocalDate.now(zone).plusDays(1).atStartOfDay()), Period.ofDays(1))
        )
        return groups.map { g ->
            val r = g.result
            DailyHealthEntity(
                epochDay = g.startTime.toLocalDate().toEpochDay(), source = HealthSource.HEALTH_CONNECT,
                steps = r[StepsRecord.COUNT_TOTAL],
                activeKcal = r[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories?.takeIf { it > 0 },
                restingHr = r[RestingHeartRateRecord.BPM_AVG]?.toInt(),
                avgHr = r[HeartRateRecord.BPM_AVG]?.toInt(),
                maxHr = r[HeartRateRecord.BPM_MAX]?.toInt(),
            )
        }.filter { it.steps != null || it.activeKcal != null || it.avgHr != null || it.restingHr != null }
    }

    /** Workouts recorded by other apps / watches (our own written sessions are skipped). */
    suspend fun readWorkouts(granted: Set<String>, since: Instant): List<ExternalWorkoutEntity> {
        if (readExercise !in granted) return emptyList()
        val records = client.readRecords(ReadRecordsRequest(ExerciseSessionRecord::class, TimeRangeFilter.after(since))).records
        return records.filter { it.metadata.dataOrigin.packageName != context.packageName }.map { r ->
            val stats = windowStats(granted, r.startTime, r.endTime)
            val type = exerciseName(r.exerciseType)
            ExternalWorkoutEntity(
                id = "hc-${r.metadata.id}", source = HealthSource.HEALTH_CONNECT, type = type, title = r.title ?: type,
                startMs = r.startTime.toEpochMilli(), endMs = r.endTime.toEpochMilli(),
                kcal = stats.kcal, avgHr = stats.avgHr, maxHr = stats.maxHr,
            )
        }
    }

    /** Heart rate + calories the watch recorded during a time window. */
    suspend fun windowStats(granted: Set<String>, start: Instant, end: Instant): SessionHealth {
        val metrics = buildSet {
            if (readHeartRate in granted) { add(HeartRateRecord.BPM_AVG); add(HeartRateRecord.BPM_MAX) }
            if (readCalories in granted) add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
        }
        if (metrics.isEmpty() || !end.isAfter(start)) return SessionHealth(null, null, null)
        val r = client.aggregate(AggregateRequest(metrics, TimeRangeFilter.between(start, end)))
        return SessionHealth(
            avgHr = r[HeartRateRecord.BPM_AVG]?.toInt(),
            maxHr = r[HeartRateRecord.BPM_MAX]?.toInt(),
            kcal = r[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories?.takeIf { it > 0 },
        )
    }

    /** Saves GymFreak workouts as strength sessions; the client record id makes re-syncs update instead of duplicate. */
    suspend fun writeSessions(granted: Set<String>, sessions: List<SessionEntity>) {
        if (writeExercise !in granted || sessions.isEmpty()) return
        val zone = ZoneId.systemDefault()
        client.insertRecords(sessions.mapNotNull { s ->
            val end = s.finishedAt ?: return@mapNotNull null
            if (end <= s.startedAt) return@mapNotNull null
            val start = Instant.ofEpochMilli(s.startedAt)
            val finish = Instant.ofEpochMilli(end)
            ExerciseSessionRecord(
                startTime = start, startZoneOffset = zone.rules.getOffset(start),
                endTime = finish, endZoneOffset = zone.rules.getOffset(finish),
                metadata = Metadata.manualEntry("gymfreak-session-${s.id}", end),
                exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
                title = "GymFreak · ${s.title}",
            )
        })
    }

    private fun exerciseName(type: Int): String = when (type) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING, ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> "Running"
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> "Walking"
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING, ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> "Cycling"
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING -> "Strength Training"
        ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING -> "Weightlifting"
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> "Yoga"
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL, ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> "Swimming"
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> "HIIT"
        ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL -> "Elliptical"
        ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE -> "Rowing"
        ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING_MACHINE -> "Stair Climber"
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> "Hiking"
        ExerciseSessionRecord.EXERCISE_TYPE_PILATES -> "Pilates"
        ExerciseSessionRecord.EXERCISE_TYPE_BADMINTON -> "Badminton"
        ExerciseSessionRecord.EXERCISE_TYPE_CRICKET -> "Cricket"
        ExerciseSessionRecord.EXERCISE_TYPE_FOOTBALL_AMERICAN, ExerciseSessionRecord.EXERCISE_TYPE_SOCCER -> "Football"
        else -> "Workout"
    }
}
