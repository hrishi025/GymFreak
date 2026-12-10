package com.gymfreak.app

import com.gymfreak.app.data.seed.PlanTemplates
import com.gymfreak.app.ui.plan.customized
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanCustomizeTest {
    private fun trainingDows(days: List<com.gymfreak.app.data.seed.DayTemplate>) = days.filter { !it.isRestDay && it.items.isNotEmpty() }.map { it.dayOfWeek }

    @Test fun keepsAllSevenDaysAndRenames() {
        val t = PlanTemplates.phul.customized("My PHUL", 16, startDow = 1, kept = setOf(1, 2, 4, 5))
        assertEquals("My PHUL", t.name)
        assertEquals(16, t.totalWeeks)
        assertEquals((1..7).toList(), t.days.map { it.dayOfWeek })
        assertEquals(listOf(1, 2, 4, 5), trainingDows(t.days))
    }

    @Test fun shiftsTheWeekToANewStartDay() {
        // PHUL trains Mon, Tue, Thu, Fri; starting on Wednesday moves them to Wed, Thu, Sat, Sun.
        val t = PlanTemplates.phul.customized("PHUL", 12, startDow = 3, kept = setOf(1, 2, 4, 5))
        assertEquals(listOf(3, 4, 6, 7), trainingDows(t.days))
        assertEquals("Upper Power", t.days.first { it.dayOfWeek == 3 }.title)
    }

    @Test fun droppedDaysBecomeRest() {
        val t = PlanTemplates.redditPpl.customized("PPL x3", 12, startDow = 1, kept = setOf(1, 2, 3))
        assertEquals(listOf(1, 2, 3), trainingDows(t.days))
        assertTrue(t.days.filter { it.dayOfWeek > 3 }.all { it.isRestDay })
    }
}
