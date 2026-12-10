package com.gymfreak.app.domain

import com.gymfreak.app.data.db.PlanEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** Date helpers for multi-week programs. Weeks always start on Monday. */
object ProgramCalendar {
    fun today(): LocalDate = LocalDate.now()
    fun todayEpochDay(): Long = today().toEpochDay()

    fun weekStart(date: LocalDate): Long = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
    fun currentWeekStart(): Long = weekStart(today())

    /** 1-based week of the program for [epochDay], or null when not started. Can exceed totalWeeks. */
    fun weekNumber(plan: PlanEntity, epochDay: Long = todayEpochDay()): Int? {
        val start = plan.startEpochDay ?: return null
        if (epochDay < start) return null
        return ((epochDay - start) / 7).toInt() + 1
    }

    fun dayName(dayOfWeek: Int, style: TextStyle = TextStyle.FULL): String =
        DayOfWeek.of(dayOfWeek).getDisplayName(style, Locale.getDefault())

    fun format(epochDay: Long, pattern: String = "EEE, d MMM"): String =
        LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
}

fun formatSeconds(totalSeconds: Int): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return when {
        m == 0 -> "${s}s"
        s == 0 -> "$m min"
        else -> "%d:%02d".format(m, s)
    }
}

fun plural(count: Int, word: String): String = "$count $word${if (count == 1) "" else "s"}"

fun formatWeight(kg: Double?): String = when {
    kg == null -> ""
    kg % 1.0 == 0.0 -> kg.toInt().toString()
    else -> "%.1f".format(kg).trimEnd('0').trimEnd('.')
}

/** "3 × 12", "15 / 12 / 10" or "3 × 30s". */
fun formatTargets(targets: List<Int>, timed: Boolean): String {
    if (targets.isEmpty()) return ""
    val label: (Int) -> String = if (timed) ::formatSeconds else { it -> it.toString() }
    return if (targets.distinct().size == 1) {
        if (targets.size == 1) label(targets[0]) else "${targets.size} × ${label(targets[0])}"
    } else targets.joinToString(" / ") { label(it) }
}
