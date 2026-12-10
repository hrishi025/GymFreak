package com.gymfreak.app.data.repo

import androidx.room.withTransaction
import com.gymfreak.app.data.db.AppDatabase
import com.gymfreak.app.data.db.CheckInSource
import com.gymfreak.app.data.db.DayWithExercises
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.PlanEntity
import com.gymfreak.app.data.db.PlanExerciseEntity
import com.gymfreak.app.data.db.SessionEntity
import com.gymfreak.app.data.db.SessionKind
import com.gymfreak.app.data.db.SetLogEntity
import com.gymfreak.app.data.db.SetOrigin
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.domain.HistoryAnalyzer
import com.gymfreak.app.domain.ProgramCalendar
import kotlinx.coroutines.flow.map

/** What the quick logger collects for one exercise. */
data class QuickLog(
    val sets: Int,
    val reps: Int?,
    val weightKg: Double?,
    val durationSeconds: Int?,
    val restSeconds: Int,
    val metrics: Map<String, Double> = emptyMap(),
    val markDone: Boolean = false,
)

class SessionRepository(private val db: AppDatabase, private val gamification: GamificationRepository) {
    private val dao = db.sessionDao()

    fun observeActive() = dao.observeActiveSession()
    fun observeSession(id: Long) = dao.observeSession(id)
    fun observeFinished() = dao.observeFinishedSessions()
    fun observeProgress(exerciseId: String) = dao.observeProgress(exerciseId)
    fun observeLoggedExercises() = dao.observeLoggedExercises()
    fun observeCompletedSetsOn(epochDay: Long) = dao.observeCompletedSetsOn(epochDay)
    fun observeSessionsOn(epochDay: Long) = dao.observeSessionsOn(epochDay)
    fun observeInsights() = dao.observeFinishedSessions().map(HistoryAnalyzer::analyze)
    fun observeRecentExerciseIds(days: Int = 30) =
        dao.observeRecentExerciseIds(System.currentTimeMillis() - days * 86_400_000L)

    suspend fun activeSessionId(): Long? = db.sessionDao().getActiveSessionId()
    suspend fun lastSetsFor(exerciseId: String): List<SetLogEntity> = dao.lastSetsFor(exerciseId)

    /**
     * Starts a session (or returns the running one). Planned exercises come from [day]; [extras] are added as an
     * EXTRA block group (Today's "Log extra workout"). Weights are pre-filled from the last time and the previous
     * performance is snapshotted on every set.
     */
    suspend fun start(
        plan: PlanEntity?,
        day: DayWithExercises?,
        kind: SessionKind = if (day == null) SessionKind.QUICK else SessionKind.PLANNED,
        scheduledDayId: Long? = day?.day?.id,
        title: String? = null,
        extras: List<ExerciseEntity> = emptyList(),
        defaultRest: Int = 90,
    ): Long = db.withTransaction {
        activeSessionId()?.let { return@withTransaction it }
        val today = ProgramCalendar.todayEpochDay()
        val sessionId = dao.insertSession(
            SessionEntity(
                planId = plan?.id, dayId = day?.day?.id, title = title ?: day?.day?.title ?: "Quick workout",
                epochDay = today, weekNumber = plan?.let { ProgramCalendar.weekNumber(it, today) },
                kind = kind, scheduledDayId = scheduledDayId,
            )
        )
        var order = 0
        day?.sorted?.forEach { planned -> dao.insertSets(buildSets(sessionId, order++, planned.exercise, planned.item, SetOrigin.PLANNED, defaultRest)) }
        extras.forEach { e -> dao.insertSets(buildSets(sessionId, order++, e, null, SetOrigin.EXTRA, defaultRest)) }
        gamification.checkIn(CheckInSource.AUTO, today)
        sessionId
    }

    private suspend fun buildSets(
        sessionId: Long,
        order: Int,
        exercise: ExerciseEntity,
        planned: PlanExerciseEntity?,
        origin: SetOrigin,
        defaultRest: Int,
        count: Int? = null,
    ): List<SetLogEntity> {
        val timed = exercise.trackingType == TrackingType.DURATION
        val base = planned?.targets?.takeIf { it.isNotEmpty() } ?: if (timed) listOf(60) else listOf(12, 12, 12)
        val targets = count?.let { n -> List(n) { base.getOrElse(it) { base.last() } } } ?: base
        val last = dao.lastSetsFor(exercise.id)
        return targets.mapIndexed { i, target ->
            val previous = last.getOrNull(i) ?: last.lastOrNull()
            SetLogEntity(
                sessionId = sessionId, exerciseId = exercise.id, exerciseName = exercise.name,
                trackingType = exercise.trackingType, exerciseOrder = order, setIndex = i, target = target,
                reps = if (timed) null else target,
                weightKg = if (exercise.trackingType == TrackingType.WEIGHT_REPS) previous?.weightKg ?: planned?.targetWeightKg else null,
                durationSeconds = if (timed) target else null,
                restSeconds = planned?.restSeconds ?: if (timed) 0 else defaultRest,
                perSide = planned?.perSide ?: false,
                origin = origin, muscleGroup = exercise.muscleGroup,
                prevWeightKg = previous?.weightKg, prevReps = previous?.reps, prevDurationSeconds = previous?.durationSeconds,
                metrics = previous?.metrics.orEmpty(),
            )
        }
    }

    suspend fun addExercises(sessionId: Long, exercises: List<ExerciseEntity>, defaultRest: Int, origin: SetOrigin = SetOrigin.ADDED) = db.withTransaction {
        var order = dao.nextOrder(sessionId)
        exercises.forEach { e -> dao.insertSets(buildSets(sessionId, order++, e, null, origin, defaultRest)) }
    }

    /**
     * Quick logger from the exercise library: appends [exercise] to the running workout, or starts a quick one.
     * With [QuickLog.markDone] the sets are saved as already completed (logging after the fact).
     */
    suspend fun quickLog(exercise: ExerciseEntity, log: QuickLog): Long = db.withTransaction {
        val sessionId = activeSessionId() ?: run {
            val today = ProgramCalendar.todayEpochDay()
            dao.insertSession(SessionEntity(planId = null, dayId = null, title = exercise.name, epochDay = today, weekNumber = null, kind = SessionKind.QUICK))
                .also { gamification.checkIn(CheckInSource.AUTO, today) }
        }
        val timed = exercise.trackingType == TrackingType.DURATION
        val last = dao.lastSetsFor(exercise.id)
        val order = dao.nextOrder(sessionId)
        val count = log.sets.coerceIn(1, 20)
        dao.insertSets(List(count) { i ->
            val previous = last.getOrNull(i) ?: last.lastOrNull()
            SetLogEntity(
                sessionId = sessionId, exerciseId = exercise.id, exerciseName = exercise.name,
                trackingType = exercise.trackingType, exerciseOrder = order, setIndex = i,
                target = if (timed) log.durationSeconds else log.reps,
                reps = if (timed) null else log.reps?.coerceIn(0, 999),
                weightKg = if (exercise.trackingType == TrackingType.WEIGHT_REPS) log.weightKg?.coerceIn(0.0, 999.0) else null,
                durationSeconds = if (timed) log.durationSeconds?.coerceIn(0, 6 * 3600) else null,
                restSeconds = log.restSeconds.coerceIn(0, 900),
                completed = log.markDone, touched = true,
                origin = SetOrigin.ADDED, muscleGroup = exercise.muscleGroup,
                prevWeightKg = previous?.weightKg, prevReps = previous?.reps, prevDurationSeconds = previous?.durationSeconds,
                metrics = log.metrics,
            )
        })
        sessionId
    }

    /**
     * Swaps the exercise of block [order]. Untouched blocks are replaced in place; if some sets are already done
     * they stay as logged, the rest is skipped and a new block with the replacement continues the work.
     */
    suspend fun replaceExercise(sessionId: Long, order: Int, replacement: ExerciseEntity, defaultRest: Int) = db.withTransaction {
        val block = dao.setsFor(sessionId).filter { it.exerciseOrder == order }
        if (block.isEmpty()) return@withTransaction
        val first = block.first()
        val remaining = block.filter { !it.completed && !it.skipped }
        if (remaining.isEmpty()) return@withTransaction
        val fresh = buildSets(sessionId, order, replacement, null, first.origin, first.restSeconds.takeIf { it > 0 } ?: defaultRest, count = remaining.size)
            .map { it.copy(replacedFromId = first.exerciseId) }
        if (block.none { it.completed }) {
            block.forEach { dao.deleteSet(it) }
            dao.insertSets(fresh)
        } else {
            dao.updateSets(remaining.map { it.copy(skipped = true) })
            val next = dao.nextOrder(sessionId)
            dao.insertSets(fresh.map { it.copy(exerciseOrder = next) })
        }
    }

    /** Skips (or un-skips) every set of a block that is not completed yet. Skipped sets stay in history. */
    suspend fun setSkipped(sessionId: Long, order: Int, skipped: Boolean) = db.withTransaction {
        dao.updateSets(dao.setsFor(sessionId).filter { it.exerciseOrder == order && !it.completed }.map { it.copy(skipped = skipped) })
    }

    /** Appends the same exercise again with the same targets and the last weights used. */
    suspend fun repeatExercise(sessionId: Long, order: Int) = db.withTransaction {
        val block = dao.setsFor(sessionId).filter { it.exerciseOrder == order }.sortedBy { it.setIndex }
        if (block.isEmpty()) return@withTransaction
        val next = dao.nextOrder(sessionId)
        val lastWeight = block.lastOrNull { it.completed }?.weightKg ?: block.last().weightKg
        dao.insertSets(block.map {
            it.copy(
                id = 0, exerciseOrder = next, completed = false, skipped = false, touched = false,
                origin = if (it.origin == SetOrigin.EXTRA) SetOrigin.EXTRA else SetOrigin.ADDED,
                reps = if (it.trackingType == TrackingType.DURATION) null else it.target ?: it.reps,
                weightKg = lastWeight, replacedFromId = null,
            )
        })
    }

    /** Keep already-completed work in the workout history; removing a partially logged block skips its remainder. */
    suspend fun removeExercise(sessionId: Long, order: Int) = db.withTransaction {
        val block = dao.setsFor(sessionId).filter { it.exerciseOrder == order }
        if (block.isEmpty()) return@withTransaction
        if (block.any { it.completed }) {
            dao.updateSets(block.filter { !it.completed && !it.skipped }.map { it.copy(skipped = true) })
        } else {
            dao.deleteExerciseFromSession(sessionId, order)
        }
    }

    suspend fun addSet(from: SetLogEntity) =
        dao.insertSet(from.copy(id = 0, setIndex = from.setIndex + 1, completed = false, skipped = false, touched = false))

    /** User edits mark the set as touched so copy-forward never overwrites them. */
    suspend fun updateSet(set: SetLogEntity) = dao.updateSet(set.copy(touched = true))

    /**
     * Toggles completion. Completing set n copies its values into set n+1 of the same block when the user has not
     * edited that one yet. Returns the updated set.
     */
    suspend fun toggleSet(set: SetLogEntity): SetLogEntity = db.withTransaction {
        val updated = set.copy(completed = !set.completed, skipped = false)
        dao.updateSet(updated)
        if (updated.completed) {
            dao.setsFor(set.sessionId)
                .firstOrNull { it.exerciseOrder == set.exerciseOrder && it.setIndex == set.setIndex + 1 && !it.completed && !it.skipped && !it.touched }
                ?.let { next ->
                    dao.updateSet(next.copy(
                        weightKg = set.weightKg ?: next.weightKg,
                        reps = if (set.trackingType == TrackingType.DURATION) next.reps else set.reps ?: next.reps,
                        durationSeconds = if (set.trackingType == TrackingType.DURATION) set.durationSeconds ?: next.durationSeconds else next.durationSeconds,
                        metrics = next.metrics + set.metrics,
                    ))
                }
        }
        updated
    }

    suspend fun deleteSet(set: SetLogEntity) = dao.deleteSet(set)

    suspend fun setRest(sessionId: Long, endsAt: Long?, totalSeconds: Int?, pausedRemainingMs: Long?) {
        val s = dao.getSession(sessionId) ?: return
        dao.updateSession(s.copy(restEndsAt = endsAt, restTotalSeconds = totalSeconds, restPausedRemainingMs = pausedRemainingMs))
    }

    /** Finishes the workout and writes its rewards in the same transaction. */
    suspend fun finish(sessionId: Long, notes: String) = db.withTransaction {
        val s = dao.getSession(sessionId) ?: return@withTransaction
        dao.updateSession(s.copy(finishedAt = System.currentTimeMillis(), notes = notes, restEndsAt = null, restPausedRemainingMs = null))
        gamification.awardSession(sessionId)
    }

    /** Deletes a session and revokes every point it earned (weekly rows are re-checked). */
    suspend fun delete(sessionId: Long) = db.withTransaction {
        val s = dao.getSession(sessionId) ?: return@withTransaction
        dao.deleteSession(s)
        gamification.revokeSession(s)
    }
}
