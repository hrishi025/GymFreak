package com.gymfreak.app.domain

import com.gymfreak.app.data.db.SessionWithSets
import com.gymfreak.app.data.db.TrackingType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class PrMetric { WEIGHT, REPS, DURATION }

data class PersonalRecord(
    val exerciseId: String,
    val exerciseName: String,
    val metric: PrMetric,
    val value: Double,
    val previous: Double,
) {
    val label get() = format(value)
    val previousLabel get() = format(previous)

    private fun format(v: Double) = when (metric) {
        PrMetric.WEIGHT -> "${formatWeight(v)} kg"
        PrMetric.REPS -> "${v.toInt()} reps"
        PrMetric.DURATION -> formatSeconds(v.toInt())
    }
}

data class SessionInsight(
    val data: SessionWithSets,
    val prs: List<PersonalRecord>,
    val volumeKg: Double,
    val doneSets: Int,
    val minutes: Int,
)

/** Derives personal records and per-session stats from the full (finished) workout history. */
object HistoryAnalyzer {
    fun analyze(sessions: List<SessionWithSets>): List<SessionInsight> {
        val best = HashMap<Pair<String, PrMetric>, Double>()
        return sessions.filter { it.session.finishedAt != null }.sortedBy { it.session.startedAt }.map { s ->
            val done = s.sets.filter { it.completed && !it.skipped }
            val prs = done.groupBy { it.exerciseId }.mapNotNull { (id, sets) ->
                val type = sets.first().trackingType
                val (metric, value) = when (type) {
                    TrackingType.WEIGHT_REPS -> PrMetric.WEIGHT to sets.maxOf { it.weightKg ?: 0.0 }
                    TrackingType.REPS -> PrMetric.REPS to sets.maxOf { (it.reps ?: 0).toDouble() }
                    TrackingType.DURATION -> PrMetric.DURATION to sets.maxOf { (it.durationSeconds ?: 0).toDouble() }
                }
                if (value <= 0) return@mapNotNull null
                val key = id to metric
                val previous = best[key]
                if (previous == null || value > previous) best[key] = value
                if (previous != null && value > previous) PersonalRecord(id, sets.first().exerciseName, metric, value, previous) else null
            }
            SessionInsight(
                data = s,
                prs = prs,
                volumeKg = done.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) },
                doneSets = done.size,
                minutes = (((s.session.finishedAt ?: s.session.startedAt) - s.session.startedAt) / 60000).toInt(),
            )
        }
    }
}

/** Running totals used to evaluate achievements. */
data class TrainingStats(
    val workouts: Int = 0,
    val volumeKg: Double = 0.0,
    val sets: Int = 0,
    val prs: Int = 0,
    val bestWeekStreak: Int = 0,
    val earlyBird: Int = 0,
    val nightOwl: Int = 0,
    val longestMinutes: Int = 0,
)

data class Achievement(
    val id: String,
    val emoji: String,
    val title: String,
    val description: String,
    val target: Int,
    val progress: (TrainingStats) -> Int,
)

data class AchievementState(val achievement: Achievement, val progress: Int, val unlockedEpochDay: Long?, val unlockedSessionId: Long?) {
    val unlocked get() = unlockedEpochDay != null
    val fraction get() = (progress.toFloat() / achievement.target).coerceIn(0f, 1f)
}

object Achievements {
    val all = listOf(
        Achievement("first", "🎉", "First Rep", "Finish your first workout", 1) { it.workouts },
        Achievement("w10", "💪", "Committed", "Finish 10 workouts", 10) { it.workouts },
        Achievement("w25", "🦾", "Regular", "Finish 25 workouts", 25) { it.workouts },
        Achievement("w50", "🏅", "Half Century", "Finish 50 workouts", 50) { it.workouts },
        Achievement("w100", "👑", "Centurion", "Finish 100 workouts", 100) { it.workouts },
        Achievement("streak2", "🔥", "On Fire", "Train 2 weeks in a row", 2) { it.bestWeekStreak },
        Achievement("streak6", "☄️", "Six Week Warrior", "Train 6 weeks in a row", 6) { it.bestWeekStreak },
        Achievement("streak12", "🌋", "Unstoppable", "Train 12 weeks in a row", 12) { it.bestWeekStreak },
        Achievement("pr1", "⚡", "New PR", "Beat a personal record", 1) { it.prs },
        Achievement("pr10", "🚀", "PR Machine", "Set 10 personal records", 10) { it.prs },
        Achievement("pr50", "🧨", "Record Breaker", "Set 50 personal records", 50) { it.prs },
        Achievement("t1", "🏋️", "One Tonne", "Lift 1,000 kg in total", 1_000) { it.volumeKg.toInt() },
        Achievement("t10", "🦍", "Ten Tonnes", "Lift 10,000 kg in total", 10_000) { it.volumeKg.toInt() },
        Achievement("t100", "🐘", "Elephant Lifter", "Lift 100,000 kg in total", 100_000) { it.volumeKg.toInt() },
        Achievement("sets500", "🔁", "500 Club", "Complete 500 sets", 500) { it.sets },
        Achievement("early", "🌅", "Early Bird", "Start a workout before 7 am", 1) { it.earlyBird },
        Achievement("night", "🦉", "Night Owl", "Start a workout after 9 pm", 1) { it.nightOwl },
        Achievement("long", "⏳", "Iron Will", "Train for 90 minutes in one go", 90) { it.longestMinutes },
    )

    /** Replays history so every badge knows when (and in which session) it was unlocked. */
    fun evaluate(insights: List<SessionInsight>, zone: ZoneId = ZoneId.systemDefault()): List<AchievementState> {
        val unlocked = HashMap<String, Pair<Long, Long>>()
        val weeks = sortedSetOf<Long>()
        var stats = TrainingStats()
        insights.forEach { i ->
            val s = i.data.session
            val hour = Instant.ofEpochMilli(s.startedAt).atZone(zone).hour
            weeks += ProgramCalendar.weekStart(LocalDate.ofEpochDay(s.epochDay))
            stats = stats.copy(
                workouts = stats.workouts + 1,
                volumeKg = stats.volumeKg + i.volumeKg,
                sets = stats.sets + i.doneSets,
                prs = stats.prs + i.prs.size,
                bestWeekStreak = maxOf(stats.bestWeekStreak, longestRun(weeks)),
                earlyBird = stats.earlyBird + if (hour < 7) 1 else 0,
                nightOwl = stats.nightOwl + if (hour >= 21) 1 else 0,
                longestMinutes = maxOf(stats.longestMinutes, i.minutes),
            )
            all.forEach { a -> if (a.id !in unlocked && a.progress(stats) >= a.target) unlocked[a.id] = s.epochDay to s.id }
        }
        return all.map { a -> AchievementState(a, a.progress(stats).coerceAtMost(a.target), unlocked[a.id]?.first, unlocked[a.id]?.second) }
    }

    private fun longestRun(weekStarts: Set<Long>): Int {
        var best = 0
        var run = 0
        var prev: Long? = null
        weekStarts.sorted().forEach { w ->
            run = if (prev != null && w - prev!! == 7L) run + 1 else 1
            best = maxOf(best, run)
            prev = w
        }
        return best
    }
}
