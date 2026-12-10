package com.gymfreak.app

import com.gymfreak.app.data.db.PointsType
import com.gymfreak.app.data.db.SessionEntity
import com.gymfreak.app.data.db.SessionKind
import com.gymfreak.app.data.db.SessionWithSets
import com.gymfreak.app.data.db.SetLogEntity
import com.gymfreak.app.data.db.SetOrigin
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.domain.DayContext
import com.gymfreak.app.domain.PersonalRecord
import com.gymfreak.app.domain.PointsEngine
import com.gymfreak.app.domain.PointsRules
import com.gymfreak.app.domain.PrMetric
import com.gymfreak.app.domain.WeeklyProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PointsEngineTest {
    private fun set(order: Int, index: Int, done: Boolean = true, reps: Int = 10, kg: Double = 40.0, origin: SetOrigin = SetOrigin.PLANNED, skipped: Boolean = false) =
        SetLogEntity(
            sessionId = 7, exerciseId = "ex$order", exerciseName = "Exercise $order", trackingType = TrackingType.WEIGHT_REPS,
            exerciseOrder = order, setIndex = index, reps = reps, weightKg = kg, completed = done, origin = origin, skipped = skipped,
        )

    private fun session(minutes: Int = 45, kind: SessionKind = SessionKind.PLANNED, vararg sets: SetLogEntity) = SessionWithSets(
        SessionEntity(id = 7, planId = 1, dayId = 1, title = "Push", epochDay = 100, weekNumber = 1, startedAt = 0, finishedAt = minutes * 60_000L, kind = kind),
        sets.toList(),
    )

    private fun block(order: Int, done: Int, total: Int = 3, origin: SetOrigin = SetOrigin.PLANNED) =
        (0 until total).map { set(order, it, done = it < done, origin = origin) }.toTypedArray()

    private fun List<com.gymfreak.app.domain.PointsAward>.of(type: PointsType) = filter { it.type == type }

    @Test fun fullPlannedWorkoutEarnsExercisesFinishAndAllPlanned() {
        val awards = PointsEngine.evaluateSession(session(45, SessionKind.PLANNED, *block(0, 3), *block(1, 3)), emptyList())
        assertEquals(2, awards.of(PointsType.EXERCISE).size)
        assertEquals(1, awards.of(PointsType.WORKOUT).size)
        assertEquals(1, awards.of(PointsType.ALL_PLANNED).size)
        assertEquals(2 * PointsRules.EXERCISE + PointsRules.WORKOUT + PointsRules.ALL_PLANNED, awards.sumOf { it.points })
    }

    @Test fun halfDoneBlockCountsButSkippedPlannedBlockBlocksAllPlannedBonus() {
        val skippedBlock = (0 until 3).map { set(1, it, done = false, skipped = true) }.toTypedArray()
        val awards = PointsEngine.evaluateSession(session(45, SessionKind.PLANNED, *block(0, 2), *skippedBlock), emptyList())
        assertEquals(1, awards.of(PointsType.EXERCISE).size)
        assertTrue(awards.of(PointsType.ALL_PLANNED).isEmpty())
    }

    @Test fun completedReplacementSatisfiesTheOriginalPlannedExercise() {
        val original = (0 until 3).map { index ->
            set(0, index, done = index == 0).let { old ->
                if (index == 0) old else old.copy(skipped = true)
            }
        }
        val replacement = block(2, 3).map {
            it.copy(exerciseId = "replacement", exerciseName = "Replacement", replacedFromId = "ex0")
        }
        val awards = PointsEngine.evaluateSession(
            session(45, SessionKind.PLANNED, *(original + replacement).toTypedArray()),
            emptyList(),
        )
        assertEquals(1, awards.of(PointsType.ALL_PLANNED).size)
    }

    @Test fun lessThanHalfDoneIsNotAnExercise() {
        val awards = PointsEngine.evaluateSession(session(45, SessionKind.PLANNED, *block(0, 1, total = 4)), emptyList())
        assertTrue(awards.of(PointsType.EXERCISE).isEmpty())
    }

    @Test fun shortOrTinyWorkoutGetsNoFinishBonus() {
        assertTrue(PointsEngine.evaluateSession(session(5, SessionKind.PLANNED, *block(0, 3)), emptyList()).of(PointsType.WORKOUT).isEmpty())
        assertTrue(PointsEngine.evaluateSession(session(45, SessionKind.QUICK, *block(0, 2, total = 2)), emptyList()).of(PointsType.WORKOUT).isEmpty())
    }

    @Test fun unrealisticSetsAreInvalid() {
        assertFalse(PointsEngine.isValidSet(set(0, 0, reps = 500)))
        assertFalse(PointsEngine.isValidSet(set(0, 0, kg = 900.0)))
        assertFalse(PointsEngine.isValidSet(set(0, 0, reps = 0)))
        assertTrue(PointsEngine.isValidSet(set(0, 0, kg = 0.0)))
    }

    @Test fun extrasAreCappedPerDayAndGroupBonusOncePerDay() {
        val extras = (0 until 6).flatMap { block(it, 3, origin = SetOrigin.EXTRA).toList() }.toTypedArray()
        val fresh = PointsEngine.evaluateSession(session(45, SessionKind.EXTRA, *extras), emptyList())
        assertEquals(PointsRules.EXTRA_EXERCISE_CAP_PER_DAY, fresh.of(PointsType.EXTRA_EXERCISE).size)
        assertEquals(1, fresh.of(PointsType.EXTRA_GROUP).size)
        assertTrue("extra sessions never get the all-planned bonus", fresh.of(PointsType.ALL_PLANNED).isEmpty())

        val later = PointsEngine.evaluateSession(session(45, SessionKind.EXTRA, *extras), emptyList(), DayContext(extraExercisesElsewhere = 3, extraGroupElsewhere = true))
        assertEquals(1, later.of(PointsType.EXTRA_EXERCISE).size)
        assertTrue(later.of(PointsType.EXTRA_GROUP).isEmpty())
    }

    @Test fun exerciseAwardsCappedPerSession() {
        val many = (0 until 15).flatMap { block(it, 3).toList() }.toTypedArray()
        assertEquals(PointsRules.EXERCISE_CAP_PER_SESSION, PointsEngine.evaluateSession(session(90, SessionKind.PLANNED, *many), emptyList()).of(PointsType.EXERCISE).size)
    }

    @Test fun implausiblePrsEarnNothingAndPrsAreCapped() {
        val prs = listOf(
            PersonalRecord("a", "A", PrMetric.WEIGHT, 60.0, 50.0),
            PersonalRecord("b", "B", PrMetric.WEIGHT, 200.0, 50.0),
            PersonalRecord("c", "C", PrMetric.REPS, 20.0, 15.0),
            PersonalRecord("d", "D", PrMetric.REPS, 25.0, 20.0),
            PersonalRecord("e", "E", PrMetric.DURATION, 90.0, 60.0),
        )
        val awards = PointsEngine.evaluateSession(session(45, SessionKind.PLANNED, *block(0, 3)), prs).of(PointsType.PR)
        assertEquals(PointsRules.PR_CAP_PER_SESSION, awards.size)
        assertTrue(awards.none { it.dedupeKey.endsWith(":b") })
    }

    @Test fun evaluationIsDeterministicSoDedupeKeysPreventDoubleCounting() {
        val s = session(45, SessionKind.PLANNED, *block(0, 3), *block(1, 3))
        val first = PointsEngine.evaluateSession(s, emptyList())
        assertEquals(first, PointsEngine.evaluateSession(s, emptyList()))
        assertEquals(first.size, first.map { it.dedupeKey }.toSet().size)
    }

    @Test fun unfinishedSessionEarnsNothing() {
        val s = session(45, SessionKind.PLANNED, *block(0, 3)).let { it.copy(session = it.session.copy(finishedAt = null)) }
        assertTrue(PointsEngine.evaluateSession(s, emptyList()).isEmpty())
    }

    @Test fun weeklyTargetAndStreak() {
        assertTrue(PointsEngine.evaluateWeek(7, trainingDays = 2, target = 3, previousWeekMet = true).isEmpty())
        assertEquals(listOf(PointsType.WEEKLY_TARGET), PointsEngine.evaluateWeek(7, 3, 3, previousWeekMet = false).map { it.type })
        assertEquals(PointsRules.WEEKLY_TARGET + PointsRules.WEEKLY_STREAK, PointsEngine.evaluateWeek(7, 4, 3, previousWeekMet = true).sumOf { it.points })
    }

    @Test fun streakCountsConsecutiveMetWeeksAndIgnoresUnfinishedCurrentWeek() {
        val week = 70L
        val days = setOf(week - 14, week - 13, week - 7, week - 5, week) // two met weeks before, current has 1
        assertEquals(2, WeeklyProgress.streak(days, target = 2, currentWeekStart = week))
        assertEquals(3, WeeklyProgress.streak(days + (week + 2), target = 2, currentWeekStart = week))
        assertEquals(0, WeeklyProgress.streak(setOf(week - 21, week - 20), target = 2, currentWeekStart = week))
    }
}
