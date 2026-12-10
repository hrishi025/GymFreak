package com.gymfreak.app

import com.gymfreak.app.data.db.SessionEntity
import com.gymfreak.app.data.db.SessionWithSets
import com.gymfreak.app.data.db.SetLogEntity
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.domain.Achievements
import com.gymfreak.app.domain.HistoryAnalyzer
import com.gymfreak.app.domain.PrMetric
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class InsightsTest {
    private val monday = LocalDate.of(2026, 11, 2)

    private fun session(id: Long, day: LocalDate, hour: Int, minutes: Int, vararg sets: SetLogEntity): SessionWithSets {
        val start = day.atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        return SessionWithSets(
            SessionEntity(id = id, planId = 1, dayId = 1, title = "S$id", epochDay = day.toEpochDay(), weekNumber = 1, startedAt = start, finishedAt = start + minutes * 60_000L),
            sets.map { it.copy(sessionId = id) },
        )
    }

    private fun lift(kg: Double, reps: Int, done: Boolean = true) =
        SetLogEntity(sessionId = 0, exerciseId = "lat", exerciseName = "Lat Pulldown", trackingType = TrackingType.WEIGHT_REPS, exerciseOrder = 0, setIndex = 0, reps = reps, weightKg = kg, completed = done)

    private fun plank(seconds: Int) =
        SetLogEntity(sessionId = 0, exerciseId = "plank", exerciseName = "Plank", trackingType = TrackingType.DURATION, exerciseOrder = 1, setIndex = 0, durationSeconds = seconds, completed = true)

    @Test fun prsOnlyWhenBeatingPreviousBest() {
        val history = listOf(
            session(1, monday, 10, 40, lift(30.0, 10), plank(30)),
            session(2, monday.plusDays(2), 10, 40, lift(30.0, 12), plank(45)),
            session(3, monday.plusDays(4), 10, 40, lift(35.0, 8), lift(50.0, 5, done = false)),
        )
        val insights = HistoryAnalyzer.analyze(history)
        assertTrue("first session is the baseline", insights[0].prs.isEmpty())
        assertEquals(listOf(PrMetric.DURATION), insights[1].prs.map { it.metric })
        assertEquals(45.0, insights[1].prs.single().value, 0.0)
        val weightPr = insights[2].prs.single()
        assertEquals(35.0, weightPr.value, 0.0)
        assertEquals(30.0, weightPr.previous, 0.0)
        assertEquals(35.0 * 8, insights[2].volumeKg, 0.0)
    }

    @Test fun achievementsUnlockInTheRightSession() {
        val history = listOf(
            session(1, monday, 6, 30, lift(40.0, 10), lift(40.0, 10)),
            session(2, monday.plusWeeks(1), 22, 95, lift(45.0, 10), lift(45.0, 10)),
            session(3, monday.plusWeeks(3), 12, 30, lift(20.0, 10)),
        )
        val states = Achievements.evaluate(HistoryAnalyzer.analyze(history), ZoneOffset.UTC).associateBy { it.achievement.id }
        assertEquals(1L, states.getValue("first").unlockedSessionId)
        assertEquals(1L, states.getValue("early").unlockedSessionId)
        assertEquals(2L, states.getValue("night").unlockedSessionId)
        assertEquals(2L, states.getValue("streak2").unlockedSessionId)
        assertEquals(2L, states.getValue("long").unlockedSessionId)
        assertEquals(2L, states.getValue("pr1").unlockedSessionId)
        assertEquals(2L, states.getValue("t1").unlockedSessionId) // 800 + 900 kg crosses 1 t
        assertNull(states.getValue("streak6").unlockedEpochDay)
        assertEquals(2, states.getValue("streak6").progress)
        assertEquals(3, states.getValue("w10").progress)
    }
}
