package com.gymfreak.app

import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.FormGuide
import com.gymfreak.app.data.db.FormVariation
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.data.db.OverrideMode
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.domain.Replacements
import com.gymfreak.app.domain.Schedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ScheduleAndReplacementTest {
    private val monday = LocalDate.of(2026, 11, 2).toEpochDay()
    private val wednesday = monday + 2
    // Mon chest(10), Tue rest, Wed back(11), Thu rest, Fri legs(12), weekend rest
    private val scheduled = mapOf(1 to 10L, 2 to null, 3 to 11L, 4 to null, 5 to 12L, 6 to null, 7 to null)

    @Test fun resolvesPlanWithoutOverrides() {
        val slot = Schedule.resolve(wednesday, 1, scheduled, emptyList())
        assertEquals(11L, slot.dayId)
        assertFalse(slot.isSwapped)
    }

    @Test fun justTodayOnlyChangesToday() {
        val rows = Schedule.swap(monday, 1, scheduled, emptyList(), chosenDayId = 11, mode = OverrideMode.TODAY_ONLY)
        assertEquals(1, rows.size)
        val today = Schedule.resolve(monday, 1, scheduled, rows)
        assertEquals(11L, today.dayId)
        assertEquals(10L, today.scheduledDayId)
        assertTrue(today.isSwapped)
        assertEquals(11L, Schedule.resolve(wednesday, 1, scheduled, rows).dayId)
    }

    @Test fun swapWeekExchangesTheTwoDays() {
        val rows = Schedule.swap(monday, 1, scheduled, emptyList(), chosenDayId = 11, mode = OverrideMode.SWAP_WEEK)
        assertEquals(11L, Schedule.resolve(monday, 1, scheduled, rows).dayId)
        assertEquals(10L, Schedule.resolve(wednesday, 1, scheduled, rows).dayId)
        assertEquals("next week is untouched", 11L, Schedule.resolve(wednesday + 7, 1, scheduled, rows).dayId)
    }

    @Test fun trainingOnARestDayAndSkippingADay() {
        val tuesday = monday + 1
        val train = Schedule.swap(tuesday, 1, scheduled, emptyList(), chosenDayId = 12, mode = OverrideMode.SWAP_WEEK)
        assertEquals(12L, Schedule.resolve(tuesday, 1, scheduled, train).dayId)
        assertNull("Friday becomes the rest day Tuesday had", Schedule.resolve(monday + 4, 1, scheduled, train).dayId)
        val rest = Schedule.swap(monday, 1, scheduled, emptyList(), chosenDayId = null, mode = OverrideMode.TODAY_ONLY)
        assertNull(Schedule.resolve(monday, 1, scheduled, rest).dayId)
    }

    @Test fun overridesOfAnotherPlanAreIgnored() {
        val rows = Schedule.swap(monday, 2, scheduled, emptyList(), chosenDayId = 11, mode = OverrideMode.TODAY_ONLY)
        assertEquals(10L, Schedule.resolve(monday, 1, scheduled, rows).dayId)
    }

    private fun ex(id: String, group: MuscleGroup, equipment: String, form: FormGuide? = null) =
        ExerciseEntity(id, id, group, TrackingType.WEIGHT_REPS, equipment = equipment, form = form)

    @Test fun replacementsPreferLinkedVariationsThenSameEquipment() {
        val bench = ex("bench", MuscleGroup.CHEST, "barbell", FormGuide(variations = listOf(FormVariation("alternative", "Machine", "", "machine"))))
        val all = listOf(
            bench, ex("machine", MuscleGroup.CHEST, "machine"), ex("db_bench", MuscleGroup.CHEST, "dumbbell"),
            ex("incline", MuscleGroup.CHEST, "barbell"), ex("squat", MuscleGroup.LEGS, "barbell"),
        )
        val ranked = Replacements.rank(bench, all).map { it.exercise.id }
        assertEquals(listOf("machine", "incline", "db_bench"), ranked)
    }
}
