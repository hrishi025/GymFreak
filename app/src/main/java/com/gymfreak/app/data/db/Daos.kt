package com.gymfreak.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE isArchived = 0 ORDER BY name")
    fun observeAll(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE id = :id")
    fun observe(id: String): Flow<ExerciseEntity?>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun get(id: String): ExerciseEntity?

    @Query("SELECT * FROM exercises")
    suspend fun getAll(): List<ExerciseEntity>

    /** Built-ins are inserted only when missing so user edits are never overwritten. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(items: List<ExerciseEntity>)

    /** Refreshes bundled guide content without touching user edits (name, notes, photo…). */
    @Query("UPDATE exercises SET gifUrl = :gifUrl, form = :form, builtInImages = :images WHERE id = :id AND isCustom = 0")
    suspend fun updateGuide(id: String, gifUrl: String?, form: FormGuide?, images: List<String>)

    @Query("UPDATE exercises SET level = :level, secondaryMuscles = :secondary WHERE id = :id AND isCustom = 0")
    suspend fun updateMeta(id: String, level: String?, secondary: List<String>)

    @Upsert suspend fun upsert(item: ExerciseEntity)
    @Upsert suspend fun upsertAll(items: List<ExerciseEntity>)
    @Delete suspend fun delete(item: ExerciseEntity)
}

@Dao
interface PlanDao {
    @Query("SELECT * FROM plans ORDER BY createdAt")
    fun observePlans(): Flow<List<PlanEntity>>

    @Query("SELECT * FROM plans WHERE isActive = 1 LIMIT 1")
    fun observeActivePlan(): Flow<PlanEntity?>

    @Query("SELECT * FROM plans WHERE isActive = 1 LIMIT 1")
    suspend fun getActivePlan(): PlanEntity?

    @Query("SELECT * FROM plans WHERE id = :id")
    suspend fun getPlan(id: Long): PlanEntity?

    @Query("SELECT COUNT(*) FROM plans")
    suspend fun countPlans(): Int

    @Insert suspend fun insertPlan(plan: PlanEntity): Long
    @Update suspend fun updatePlan(plan: PlanEntity)
    @Delete suspend fun deletePlan(plan: PlanEntity)

    @Query("UPDATE plans SET isActive = (id = :planId)")
    suspend fun setActive(planId: Long)

    @Transaction
    @Query("SELECT * FROM plan_days WHERE planId = :planId ORDER BY dayOfWeek")
    fun observeDays(planId: Long): Flow<List<DayWithExercises>>

    @Transaction
    @Query("SELECT * FROM plan_days WHERE planId = :planId ORDER BY dayOfWeek")
    suspend fun getDays(planId: Long): List<DayWithExercises>

    @Transaction
    @Query("SELECT * FROM plan_days WHERE id = :dayId")
    fun observeDay(dayId: Long): Flow<DayWithExercises?>

    @Transaction
    @Query("SELECT * FROM plan_days WHERE id = :dayId")
    suspend fun getDay(dayId: Long): DayWithExercises?

    @Insert suspend fun insertDay(day: PlanDayEntity): Long
    @Update suspend fun updateDay(day: PlanDayEntity)
    @Delete suspend fun deleteDay(day: PlanDayEntity)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM plan_exercises WHERE trainingId = :trainingId")
    suspend fun nextPosition(trainingId: Long): Int

    @Transaction
    @Query("SELECT * FROM trainings ORDER BY name COLLATE NOCASE")
    fun observeTrainings(): Flow<List<TrainingWithExercises>>

    @Transaction
    @Query("SELECT * FROM trainings WHERE id = :id")
    fun observeTraining(id: Long): Flow<TrainingWithExercises?>

    @Transaction
    @Query("SELECT * FROM trainings WHERE id = :id")
    suspend fun getTraining(id: Long): TrainingWithExercises?

    @Insert suspend fun insertTraining(training: TrainingEntity): Long
    @Update suspend fun updateTraining(training: TrainingEntity)
    @Delete suspend fun deleteTraining(training: TrainingEntity)

    /** Days of every plan, for "used on Mon · Thu" labels. */
    @Query("SELECT * FROM plan_days")
    fun observeAllDays(): Flow<List<PlanDayEntity>>

    @Query("SELECT * FROM plan_days WHERE trainingId = :trainingId")
    suspend fun daysUsing(trainingId: Long): List<PlanDayEntity>

    @Update suspend fun updateDays(days: List<PlanDayEntity>)

    @Query("SELECT * FROM plan_days WHERE planId = :planId AND dayOfWeek = :dayOfWeek LIMIT 1")
    suspend fun dayFor(planId: Long, dayOfWeek: Int): PlanDayEntity?

    @Insert suspend fun insertPlanExercise(item: PlanExerciseEntity): Long
    @Update suspend fun updatePlanExercise(item: PlanExerciseEntity)
    @Update suspend fun updatePlanExercises(items: List<PlanExerciseEntity>)
    @Delete suspend fun deletePlanExercise(item: PlanExerciseEntity)

    @Query("DELETE FROM plan_exercises WHERE exerciseId = :exerciseId")
    suspend fun deletePlanExercisesFor(exerciseId: String)

    @Query("SELECT * FROM plans") suspend fun allPlans(): List<PlanEntity>
    @Query("SELECT * FROM plan_days") suspend fun allDays(): List<PlanDayEntity>
    @Query("SELECT * FROM plan_exercises") suspend fun allPlanExercises(): List<PlanExerciseEntity>
    @Query("SELECT * FROM trainings") suspend fun allTrainings(): List<TrainingEntity>
    @Insert suspend fun insertTrainings(items: List<TrainingEntity>)
    @Insert suspend fun insertPlans(items: List<PlanEntity>)
    @Insert suspend fun insertDays(items: List<PlanDayEntity>)
    @Insert suspend fun insertPlanExercises(items: List<PlanExerciseEntity>)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions WHERE finishedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun observeActiveSession(): Flow<SessionEntity?>

    @Query("SELECT id FROM sessions WHERE finishedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActiveSessionId(): Long?

    @Transaction
    @Query("SELECT * FROM sessions WHERE id = :id")
    fun observeSession(id: Long): Flow<SessionWithSets?>

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun getSession(id: Long): SessionEntity?

    @Transaction
    @Query("SELECT * FROM sessions WHERE finishedAt IS NOT NULL ORDER BY startedAt DESC")
    fun observeFinishedSessions(): Flow<List<SessionWithSets>>

    @Insert suspend fun insertSession(session: SessionEntity): Long
    @Update suspend fun updateSession(session: SessionEntity)
    @Delete suspend fun deleteSession(session: SessionEntity)

    @Insert suspend fun insertSets(sets: List<SetLogEntity>)
    @Insert suspend fun insertSet(set: SetLogEntity): Long
    @Update suspend fun updateSet(set: SetLogEntity)
    @Delete suspend fun deleteSet(set: SetLogEntity)

    @Query("SELECT COALESCE(MAX(exerciseOrder), -1) + 1 FROM set_logs WHERE sessionId = :sessionId")
    suspend fun nextOrder(sessionId: Long): Int

    @Query("DELETE FROM set_logs WHERE sessionId = :sessionId AND exerciseOrder = :order")
    suspend fun deleteExerciseFromSession(sessionId: Long, order: Int)

    /** Sets from the most recent finished session of an exercise, used to pre-fill weights. */
    @Query(
        """SELECT s.* FROM set_logs s WHERE s.exerciseId = :exerciseId AND s.completed = 1
           AND s.sessionId = (SELECT x.id FROM sessions x JOIN set_logs s2 ON x.id = s2.sessionId
                              WHERE s2.exerciseId = :exerciseId AND s2.completed = 1 AND x.finishedAt IS NOT NULL
                              ORDER BY x.startedAt DESC LIMIT 1)
           ORDER BY s.setIndex"""
    )
    suspend fun lastSetsFor(exerciseId: String): List<SetLogEntity>

    @Query(
        """SELECT x.id AS sessionId, x.epochDay AS epochDay, MAX(s.weightKg) AS maxWeightKg, MAX(s.reps) AS maxReps,
           SUM(s.durationSeconds) AS totalSeconds, SUM(COALESCE(s.weightKg, 0) * COALESCE(s.reps, 0)) AS volumeKg
           FROM set_logs s JOIN sessions x ON x.id = s.sessionId
           WHERE s.exerciseId = :exerciseId AND s.completed = 1 AND x.finishedAt IS NOT NULL
           GROUP BY x.id ORDER BY x.startedAt"""
    )
    fun observeProgress(exerciseId: String): Flow<List<ExerciseProgressPoint>>

    @Query(
        """SELECT s.exerciseId AS exerciseId, MAX(s.exerciseName) AS exerciseName, COUNT(DISTINCT x.id) AS sessions,
           MAX(x.epochDay) AS lastEpochDay
           FROM set_logs s JOIN sessions x ON x.id = s.sessionId
           WHERE s.completed = 1 AND x.finishedAt IS NOT NULL
           GROUP BY s.exerciseId ORDER BY lastEpochDay DESC"""
    )
    fun observeLoggedExercises(): Flow<List<LoggedExercise>>

    /** Completed sets and minutes trained today (finished + in-progress sessions). */
    @Query(
        """SELECT COUNT(CASE WHEN s.completed = 1 THEN 1 END) FROM set_logs s JOIN sessions x ON x.id = s.sessionId
           WHERE x.epochDay = :epochDay"""
    )
    fun observeCompletedSetsOn(epochDay: Long): Flow<Int>

    @Query("SELECT * FROM sessions WHERE epochDay = :epochDay")
    fun observeSessionsOn(epochDay: Long): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE finishedAt IS NOT NULL AND startedAt >= :fromMs")
    suspend fun finishedSince(fromMs: Long): List<SessionEntity>

    @Transaction
    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun getSessionWithSets(id: Long): SessionWithSets?

    @Query("SELECT * FROM set_logs WHERE sessionId = :sessionId ORDER BY exerciseOrder, setIndex")
    suspend fun setsFor(sessionId: Long): List<SetLogEntity>

    @Update suspend fun updateSets(sets: List<SetLogEntity>)

    @Transaction
    @Query("SELECT * FROM sessions WHERE finishedAt IS NOT NULL ORDER BY startedAt")
    suspend fun finishedWithSets(): List<SessionWithSets>

    @Transaction
    @Query("SELECT * FROM sessions WHERE finishedAt IS NOT NULL AND epochDay BETWEEN :fromDay AND :toDay ORDER BY startedAt")
    suspend fun finishedBetween(fromDay: Long, toDay: Long): List<SessionWithSets>

    /** Most recent earlier finished session of the same plan day (or same title for unplanned ones). */
    @Transaction
    @Query(
        """SELECT * FROM sessions WHERE finishedAt IS NOT NULL AND id != :excludeId AND startedAt < :before
           AND ((:dayId IS NOT NULL AND dayId = :dayId) OR (:dayId IS NULL AND title = :title))
           ORDER BY startedAt DESC LIMIT 1"""
    )
    suspend fun previousComparable(excludeId: Long, before: Long, dayId: Long?, title: String): SessionWithSets?

    /** Exercise ids performed since [fromMs], most recent first. */
    @Query(
        """SELECT s.exerciseId FROM set_logs s JOIN sessions x ON x.id = s.sessionId
           WHERE s.completed = 1 AND x.startedAt >= :fromMs GROUP BY s.exerciseId ORDER BY MAX(x.startedAt) DESC"""
    )
    fun observeRecentExerciseIds(fromMs: Long): Flow<List<String>>

    @Query("SELECT * FROM sessions") suspend fun allSessions(): List<SessionEntity>
    @Query("SELECT * FROM set_logs") suspend fun allSets(): List<SetLogEntity>
    @Insert suspend fun insertSessions(items: List<SessionEntity>)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings") fun observeAll(): Flow<List<SettingEntity>>
    @Query("SELECT * FROM settings") suspend fun getAll(): List<SettingEntity>
    @Upsert suspend fun put(setting: SettingEntity)
    @Upsert suspend fun putAll(items: List<SettingEntity>)
}

@Dao
interface HealthDao {
    @Upsert suspend fun upsertDaily(items: List<DailyHealthEntity>)
    @Upsert suspend fun upsertWorkouts(items: List<ExternalWorkoutEntity>)

    @Query("SELECT * FROM daily_health WHERE epochDay >= :fromDay ORDER BY epochDay")
    fun observeDaily(fromDay: Long): Flow<List<DailyHealthEntity>>

    @Query("SELECT * FROM external_workouts ORDER BY startMs DESC")
    fun observeWorkouts(): Flow<List<ExternalWorkoutEntity>>

    @Query("SELECT * FROM external_workouts WHERE endMs >= :fromMs AND startMs <= :toMs")
    suspend fun workoutsOverlapping(fromMs: Long, toMs: Long): List<ExternalWorkoutEntity>

    @Query("SELECT COUNT(*) FROM daily_health WHERE source = :source")
    fun observeDayCount(source: HealthSource): Flow<Int>

    @Query("SELECT * FROM daily_health") suspend fun allDaily(): List<DailyHealthEntity>
    @Query("SELECT * FROM external_workouts") suspend fun allWorkouts(): List<ExternalWorkoutEntity>
}

@Dao
interface GamificationDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertCheckIn(item: CheckInEntity): Long
    @Query("SELECT * FROM check_ins WHERE epochDay >= :fromDay ORDER BY epochDay")
    fun observeCheckIns(fromDay: Long): Flow<List<CheckInEntity>>

    /** IGNORE on the unique dedupe key keeps every award idempotent. */
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertPoints(items: List<PointsEntryEntity>)
    @Query("DELETE FROM points_ledger WHERE sessionId = :sessionId") suspend fun deletePointsForSession(sessionId: Long)
    @Query("DELETE FROM points_ledger WHERE dedupeKey IN (:keys)") suspend fun deletePointsByKeys(keys: List<String>)
    @Query("SELECT * FROM points_ledger WHERE epochDay = :epochDay") suspend fun pointsOn(epochDay: Long): List<PointsEntryEntity>
    @Query("SELECT * FROM points_ledger WHERE sessionId = :sessionId ORDER BY id") fun observePointsForSession(sessionId: Long): Flow<List<PointsEntryEntity>>
    @Query("SELECT COALESCE(SUM(points), 0) FROM points_ledger") fun observeTotal(): Flow<Int>
    @Query("SELECT * FROM points_ledger ORDER BY createdAt DESC, id DESC LIMIT 200") fun observeRecent(): Flow<List<PointsEntryEntity>>

    @Upsert suspend fun upsertOverride(item: ScheduleOverrideEntity)
    @Query("DELETE FROM schedule_overrides WHERE epochDay = :epochDay") suspend fun deleteOverride(epochDay: Long)
    @Query("SELECT * FROM schedule_overrides WHERE epochDay BETWEEN :fromDay AND :toDay")
    fun observeOverrides(fromDay: Long, toDay: Long): Flow<List<ScheduleOverrideEntity>>

    @Query("SELECT * FROM check_ins") suspend fun allCheckIns(): List<CheckInEntity>
    @Query("SELECT * FROM points_ledger") suspend fun allPoints(): List<PointsEntryEntity>
    @Query("SELECT * FROM schedule_overrides") suspend fun allOverrides(): List<ScheduleOverrideEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertCheckIns(items: List<CheckInEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertOverrides(items: List<ScheduleOverrideEntity>)
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM body_weights ORDER BY epochDay")
    fun observeWeights(): Flow<List<BodyWeightEntity>>

    @Query("SELECT * FROM body_weights ORDER BY epochDay DESC LIMIT 1")
    suspend fun latestWeight(): BodyWeightEntity?

    @Upsert suspend fun upsertWeight(item: BodyWeightEntity)
    @Query("DELETE FROM body_weights WHERE epochDay = :epochDay") suspend fun deleteWeight(epochDay: Long)
    @Query("SELECT * FROM body_weights") suspend fun allWeights(): List<BodyWeightEntity>
    @Upsert suspend fun upsertWeights(items: List<BodyWeightEntity>)
}
