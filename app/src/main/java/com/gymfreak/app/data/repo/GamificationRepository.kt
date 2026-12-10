package com.gymfreak.app.data.repo

import androidx.room.withTransaction
import com.gymfreak.app.data.db.AppDatabase
import com.gymfreak.app.data.db.CheckInEntity
import com.gymfreak.app.data.db.CheckInSource
import com.gymfreak.app.data.db.PointsEntryEntity
import com.gymfreak.app.data.db.PointsType
import com.gymfreak.app.data.db.SessionEntity
import com.gymfreak.app.domain.DayContext
import com.gymfreak.app.domain.HistoryAnalyzer
import com.gymfreak.app.domain.PointsEngine
import com.gymfreak.app.domain.PointsRules
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.domain.WeeklyProgress
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.LocalDate

data class GamificationSummary(
    val totalPoints: Int = 0,
    val todayPoints: Int = 0,
    val checkedInToday: Boolean = false,
    val streakWeeks: Int = 0,
    val weeklyTarget: Int = 1,
    /** Days (1..7, Monday = 1) of this week with a finished workout. */
    val trainedDays: Set<Int> = emptySet(),
    /** Days of this week with a check-in or workout. */
    val activeDays: Set<Int> = emptySet(),
    val weekMinutes: Int = 0,
    val recent: List<PointsEntryEntity> = emptyList(),
) {
    val workoutsThisWeek get() = trainedDays.size
}

/** Check-ins, the points ledger and weekly consistency. Points are only written here, inside transactions. */
class GamificationRepository(private val db: AppDatabase, private val settings: SettingsRepository) {
    private val dao = db.gamificationDao()
    private val sessions = db.sessionDao()

    /** Weekly target from settings, or the number of training days in the active plan when set to automatic. */
    suspend fun weeklyTarget(): Int {
        val configured = settings.settings.first().weeklyTarget
        if (configured > 0) return configured
        val plan = db.planDao().getActivePlan() ?: return 3
        return db.planDao().getDays(plan.id).count { !it.day.isRestDay && it.exercises.isNotEmpty() }.coerceAtLeast(1)
    }

    /** Keeps this week's target reward aligned with the goal the user just chose. */
    suspend fun setWeeklyTarget(target: Int) = db.withTransaction {
        val normalized = target.coerceIn(0, 7)
        settings.setWeeklyTarget(normalized)
        val effectiveTarget = if (normalized > 0) normalized else {
            val plan = db.planDao().getActivePlan()
            if (plan == null) 3
            else db.planDao().getDays(plan.id).count { !it.day.isRestDay && it.exercises.isNotEmpty() }.coerceAtLeast(1)
        }
        reevaluateWeek(ProgramCalendar.currentWeekStart(), effectiveTarget)
    }

    /** Returns true when this created today's check-in (points are awarded once per day). */
    suspend fun checkIn(source: CheckInSource, epochDay: Long = ProgramCalendar.todayEpochDay()): Boolean = db.withTransaction {
        val created = dao.insertCheckIn(CheckInEntity(epochDay, source = source)) != -1L
        if (created) dao.insertPoints(listOf(PointsEntryEntity(epochDay = epochDay, sessionId = null, type = PointsType.CHECK_IN, points = PointsRules.CHECK_IN, dedupeKey = "checkin:$epochDay")))
        created
    }

    /** (Re)computes the rewards of a finished session. Idempotent: old rows of the session are replaced. */
    suspend fun awardSession(sessionId: Long) = db.withTransaction {
        val data = sessions.getSessionWithSets(sessionId) ?: return@withTransaction
        if (data.session.finishedAt == null) return@withTransaction
        dao.deletePointsForSession(sessionId)
        val prs = HistoryAnalyzer.analyze(sessions.finishedWithSets()).firstOrNull { it.data.session.id == sessionId }?.prs.orEmpty()
        val sameDay = dao.pointsOn(data.session.epochDay).filter { it.sessionId != sessionId }
        val context = DayContext(
            extraExercisesElsewhere = sameDay.count { it.type == PointsType.EXTRA_EXERCISE },
            extraGroupElsewhere = sameDay.any { it.type == PointsType.EXTRA_GROUP },
        )
        dao.insertPoints(PointsEngine.evaluateSession(data, prs, context).map { it.toEntity(data.session.epochDay, sessionId) })
        reevaluateWeek(weekOf(data.session.epochDay))
    }

    /** Called after a session was deleted: drops its rows and lets other sessions that day re-claim day-level caps. */
    suspend fun revokeSession(session: SessionEntity) = db.withTransaction {
        dao.deletePointsForSession(session.id)
        sessions.finishedBetween(session.epochDay, session.epochDay).forEach { awardSession(it.session.id) }
        reevaluateWeek(weekOf(session.epochDay))
    }

    private suspend fun reevaluateWeek(weekStart: Long, configuredTarget: Int? = null) {
        val target = configuredTarget ?: weeklyTarget()
        val days = WeeklyProgress.trainingDays(sessions.finishedBetween(weekStart - 7, weekStart + 6))
        dao.deletePointsByKeys(PointsEngine.weekKeys(weekStart))
        val previousMet = WeeklyProgress.daysInWeek(days, weekStart - 7) >= target
        dao.insertPoints(PointsEngine.evaluateWeek(weekStart, WeeklyProgress.daysInWeek(days, weekStart), target, previousMet).map { it.toEntity(weekStart, null) })
    }

    fun observeTotal() = dao.observeTotal()
    fun observePointsForSession(sessionId: Long) = dao.observePointsForSession(sessionId)

    fun observeSummary(): Flow<GamificationSummary> {
        val today = ProgramCalendar.todayEpochDay()
        val weekStart = ProgramCalendar.currentWeekStart()
        return combine(
            dao.observeTotal(), dao.observeRecent(), dao.observeCheckIns(weekStart), sessions.observeFinishedSessions(), settings.settings,
        ) { total, recent, checkIns, finished, _ ->
            val target = weeklyTarget()
            val days = WeeklyProgress.trainingDays(finished)
            val trained = days.filter { it in weekStart until weekStart + 7 }.map { (it - weekStart).toInt() + 1 }.toSet()
            GamificationSummary(
                totalPoints = total,
                todayPoints = recent.filter { it.epochDay == today && it.type != PointsType.WEEKLY_TARGET && it.type != PointsType.WEEKLY_STREAK }.sumOf { it.points },
                checkedInToday = checkIns.any { it.epochDay == today },
                streakWeeks = WeeklyProgress.streak(days, target, weekStart),
                weeklyTarget = target,
                trainedDays = trained,
                activeDays = trained + checkIns.map { (it.epochDay - weekStart).toInt() + 1 }.filter { it in 1..7 },
                weekMinutes = finished.filter { it.session.epochDay >= weekStart }
                    .sumOf { (((it.session.finishedAt ?: it.session.startedAt) - it.session.startedAt) / 60_000).toInt() },
                recent = recent,
            )
        }
    }

    private fun weekOf(epochDay: Long) = ProgramCalendar.weekStart(LocalDate.ofEpochDay(epochDay))

    private fun com.gymfreak.app.domain.PointsAward.toEntity(epochDay: Long, sessionId: Long?) =
        PointsEntryEntity(epochDay = epochDay, sessionId = sessionId, type = type, points = points, dedupeKey = dedupeKey, detail = detail)
}
