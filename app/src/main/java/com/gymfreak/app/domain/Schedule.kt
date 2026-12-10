package com.gymfreak.app.domain

import com.gymfreak.app.data.db.OverrideMode
import com.gymfreak.app.data.db.ScheduleOverrideEntity
import java.time.LocalDate

/** What is planned for a date once date-specific swaps are applied. [dayId] null = rest / nothing planned. */
data class ResolvedSlot(val epochDay: Long, val dayId: Long?, val scheduledDayId: Long?, val override: ScheduleOverrideEntity?) {
    val isSwapped get() = override != null && dayId != scheduledDayId
}

object Schedule {
    fun dayOfWeek(epochDay: Long) = LocalDate.ofEpochDay(epochDay).dayOfWeek.value

    /** [scheduled] maps day-of-week (1..7) to the plan day id, null for rest days. */
    fun resolve(epochDay: Long, planId: Long, scheduled: Map<Int, Long?>, overrides: List<ScheduleOverrideEntity>): ResolvedSlot {
        val planned = scheduled[dayOfWeek(epochDay)]
        val override = overrides.firstOrNull { it.epochDay == epochDay && it.planId == planId }
        return ResolvedSlot(epochDay, if (override != null) override.dayId else planned, planned, override)
    }

    /**
     * Overrides for choosing [chosenDayId] today. [SWAP_WEEK] also moves today's workout to the weekday the chosen day
     * normally sits on (same week only). Returns the rows to upsert.
     */
    fun swap(
        today: Long,
        planId: Long,
        scheduled: Map<Int, Long?>,
        current: List<ScheduleOverrideEntity>,
        chosenDayId: Long?,
        mode: OverrideMode,
    ): List<ScheduleOverrideEntity> {
        val todaySlot = resolve(today, planId, scheduled, current)
        val rows = mutableListOf(ScheduleOverrideEntity(today, planId, chosenDayId, mode))
        if (mode == OverrideMode.SWAP_WEEK && chosenDayId != null) {
            val chosenDow = scheduled.entries.firstOrNull { it.value == chosenDayId }?.key
            if (chosenDow != null) {
                val other = ProgramCalendar.weekStart(LocalDate.ofEpochDay(today)) + chosenDow - 1
                if (other != today) rows += ScheduleOverrideEntity(other, planId, todaySlot.scheduledDayId, mode)
            }
        }
        return rows
    }
}
