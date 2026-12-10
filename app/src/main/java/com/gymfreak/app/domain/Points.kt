package com.gymfreak.app.domain

import com.gymfreak.app.data.db.PointsType
import com.gymfreak.app.data.db.SessionKind
import com.gymfreak.app.data.db.SessionWithSets
import com.gymfreak.app.data.db.SetLogEntity
import com.gymfreak.app.data.db.SetOrigin
import com.gymfreak.app.data.db.TrackingType

/** All reward values and caps in one place so they are easy to tune. See docs/FEATURE_SPEC.md §11. */
object PointsRules {
    const val CHECK_IN = 5
    const val EXERCISE = 10
    const val EXERCISE_CAP_PER_SESSION = 12
    const val WORKOUT = 20
    const val WORKOUT_MIN_SETS = 3
    const val WORKOUT_MIN_MINUTES = 10
    const val ALL_PLANNED = 30
    const val EXTRA_EXERCISE = 5
    const val EXTRA_EXERCISE_CAP_PER_DAY = 4
    const val EXTRA_GROUP = 10
    const val PR = 20
    const val PR_CAP_PER_SESSION = 3
    const val WEEKLY_TARGET = 50
    const val WEEKLY_STREAK = 25

    const val MAX_WEIGHT_KG = 500.0
    const val MAX_REPS = 100
    const val MIN_DURATION_SECONDS = 10
    const val PR_MAX_WEIGHT_JUMP = 1.5
    const val PR_MAX_REPS = 60
    const val PR_MAX_SECONDS = 7_200
}

data class PointsAward(val type: PointsType, val points: Int, val dedupeKey: String, val detail: String = "")

/** Ledger rows for the same day written by other sessions, used for day-level caps. */
data class DayContext(val extraExercisesElsewhere: Int = 0, val extraGroupElsewhere: Boolean = false)

object PointsEngine {
    /** A set counts only if it was completed, not skipped and holds realistic numbers. */
    fun isValidSet(set: SetLogEntity): Boolean {
        if (!set.completed || set.skipped) return false
        return when (set.trackingType) {
            TrackingType.DURATION -> (set.durationSeconds ?: 0) >= PointsRules.MIN_DURATION_SECONDS
            TrackingType.REPS -> (set.reps ?: 0) in 1..PointsRules.MAX_REPS
            TrackingType.WEIGHT_REPS -> (set.reps ?: 0) in 1..PointsRules.MAX_REPS &&
                (set.weightKg ?: 0.0) in 0.0..PointsRules.MAX_WEIGHT_KG
        }
    }

    /** An exercise block is done when ≥1 set is valid and at least half of its non-skipped sets are valid. */
    fun isBlockDone(sets: List<SetLogEntity>): Boolean {
        val active = sets.filterNot { it.skipped }
        if (active.isEmpty()) return false
        val valid = active.count(::isValidSet)
        return valid >= 1 && valid * 2 >= active.size
    }

    fun isPlausible(pr: PersonalRecord): Boolean = when (pr.metric) {
        PrMetric.WEIGHT -> pr.previous > 0 && pr.value <= pr.previous * PointsRules.PR_MAX_WEIGHT_JUMP
        PrMetric.REPS -> pr.value <= PointsRules.PR_MAX_REPS
        PrMetric.DURATION -> pr.value <= PointsRules.PR_MAX_SECONDS
    }

    /** Rewards for one finished session. Pure and deterministic, so re-evaluating gives the same rows. */
    fun evaluateSession(
        data: SessionWithSets,
        prs: List<PersonalRecord>,
        day: DayContext = DayContext(),
    ): List<PointsAward> {
        val s = data.session
        if (s.finishedAt == null) return emptyList()
        val awards = mutableListOf<PointsAward>()
        val blocks = data.sets.groupBy { it.exerciseOrder }.toSortedMap()

        var exerciseCount = 0
        var extraCount = day.extraExercisesElsewhere
        var extraDone = false
        blocks.forEach { (order, sets) ->
            if (!isBlockDone(sets)) return@forEach
            val name = sets.first().exerciseName
            if (sets.first().origin == SetOrigin.EXTRA) {
                extraDone = true
                if (extraCount < PointsRules.EXTRA_EXERCISE_CAP_PER_DAY) {
                    extraCount++
                    awards += PointsAward(PointsType.EXTRA_EXERCISE, PointsRules.EXTRA_EXERCISE, "extra:${s.id}:$order", name)
                }
            } else if (exerciseCount < PointsRules.EXERCISE_CAP_PER_SESSION) {
                exerciseCount++
                awards += PointsAward(PointsType.EXERCISE, PointsRules.EXERCISE, "ex:${s.id}:$order", name)
            }
        }
        if (extraDone && !day.extraGroupElsewhere) {
            awards += PointsAward(PointsType.EXTRA_GROUP, PointsRules.EXTRA_GROUP, "extragroup:${s.epochDay}", "Bonus muscle group")
        }

        val validSets = data.sets.count(::isValidSet)
        val minutes = ((s.finishedAt - s.startedAt) / 60_000).toInt()
        if (validSets >= PointsRules.WORKOUT_MIN_SETS && minutes >= PointsRules.WORKOUT_MIN_MINUTES) {
            awards += PointsAward(PointsType.WORKOUT, PointsRules.WORKOUT, "finish:${s.id}", s.title)
        }

        val replacedExerciseIds = data.sets.mapNotNull { it.replacedFromId }.toSet()
        val planned = blocks.values.filter {
            it.first().origin == SetOrigin.PLANNED && it.first().exerciseId !in replacedExerciseIds
        }
        if ((s.kind == SessionKind.PLANNED || s.kind == SessionKind.SWAPPED) && planned.isNotEmpty() &&
            planned.all { sets -> sets.none { it.skipped } && isBlockDone(sets) }
        ) {
            awards += PointsAward(PointsType.ALL_PLANNED, PointsRules.ALL_PLANNED, "allplanned:${s.id}", s.title)
        }

        prs.filter(::isPlausible).distinctBy { it.exerciseId }.take(PointsRules.PR_CAP_PER_SESSION).forEach { pr ->
            awards += PointsAward(PointsType.PR, PointsRules.PR, "pr:${s.id}:${pr.exerciseId}", "${pr.exerciseName} ${pr.label}")
        }
        return awards
    }

    /** Weekly target (+ streak bonus when last week was met too). */
    fun evaluateWeek(weekStart: Long, trainingDays: Int, target: Int, previousWeekMet: Boolean): List<PointsAward> {
        if (target <= 0 || trainingDays < target) return emptyList()
        val awards = mutableListOf(PointsAward(PointsType.WEEKLY_TARGET, PointsRules.WEEKLY_TARGET, "week:$weekStart", "$trainingDays / $target workouts"))
        if (previousWeekMet) awards += PointsAward(PointsType.WEEKLY_STREAK, PointsRules.WEEKLY_STREAK, "streak:$weekStart", "Consecutive target weeks")
        return awards
    }

    fun weekKeys(weekStart: Long) = listOf("week:$weekStart", "streak:$weekStart")
}

/** Weekly consistency: a "training day" is a date with a finished session holding at least one valid set. */
object WeeklyProgress {
    fun trainingDays(sessions: List<SessionWithSets>): Set<Long> =
        sessions.filter { s -> s.session.finishedAt != null && s.sets.any(PointsEngine::isValidSet) }
            .mapTo(HashSet()) { it.session.epochDay }

    fun daysInWeek(days: Set<Long>, weekStart: Long) = days.count { it in weekStart until weekStart + 7 }

    /**
     * Consecutive weeks (Monday-based) that met [target], counting back from the current week. The current week only
     * counts once it is met, so an in-progress week never breaks the streak.
     */
    fun streak(days: Set<Long>, target: Int, currentWeekStart: Long): Int {
        if (target <= 0) return 0
        var week = currentWeekStart
        var streak = 0
        if (daysInWeek(days, week) >= target) streak++
        week -= 7
        while (daysInWeek(days, week) >= target) { streak++; week -= 7 }
        return streak
    }
}
