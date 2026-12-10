package com.gymfreak.app.data.health

import com.gymfreak.app.data.db.DailyHealthEntity
import com.gymfreak.app.data.db.ExternalWorkoutEntity
import com.gymfreak.app.data.db.HealthSource
import org.xmlpull.v1.XmlPullParser
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** Time window of a GymFreak session, used to attach watch heart-rate / calories to it. */
data class SessionWindow(val sessionId: Long, val startMs: Long, val endMs: Long)

data class SessionHealth(val avgHr: Int?, val maxHr: Int?, val kcal: Double?)

data class AppleHealthResult(
    val days: List<DailyHealthEntity>,
    val workouts: List<ExternalWorkoutEntity>,
    val sessions: Map<Long, SessionHealth>,
    val records: Int,
)

/**
 * Streaming parser for Apple Health's `export.xml` (Health app → profile → Export All Health Data).
 * Only aggregates are kept, so even multi-hundred-MB exports stay light on memory.
 */
class AppleHealthParser(windows: List<SessionWindow>) {
    private val windows = windows.sortedBy { it.startMs }
    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss Z")

    private class DayAcc {
        val steps = HashMap<String, Double>()
        val kcal = HashMap<String, Double>()
        var hrSum = 0.0; var hrCount = 0; var hrMax = 0.0
        var restSum = 0.0; var restCount = 0
    }

    private class SessionAcc { var hrSum = 0.0; var hrCount = 0; var hrMax = 0.0; var kcal = 0.0 }

    private class WorkoutAcc(
        val type: String, val startMs: Long, val endMs: Long,
        var kcal: Double?, var distanceM: Double?, var avgHr: Double? = null, var maxHr: Double? = null,
    )

    fun parse(parser: XmlPullParser, onProgress: (Int) -> Unit = {}): AppleHealthResult {
        val days = HashMap<Long, DayAcc>()
        val sessions = HashMap<Long, SessionAcc>()
        val workouts = ArrayList<ExternalWorkoutEntity>()
        var current: WorkoutAcc? = null
        var records = 0

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "Record" -> {
                        records++
                        if (records % 20_000 == 0) onProgress(records)
                        handleRecord(parser, days, sessions)
                    }
                    "Workout" -> current = parseWorkoutStart(parser)
                    "WorkoutStatistics" -> current?.let { applyStatistics(parser, it) }
                }
            } else if (event == XmlPullParser.END_TAG && parser.name == "Workout") {
                current?.let { workouts += it.toEntity() }
                current = null
            }
            event = parser.next()
        }
        onProgress(records)

        return AppleHealthResult(
            days = days.map { (day, a) ->
                DailyHealthEntity(
                    epochDay = day, source = HealthSource.APPLE_HEALTH,
                    // iPhone and Watch both count steps: keep the larger source instead of double counting.
                    steps = a.steps.values.maxOrNull()?.roundToInt()?.toLong(),
                    activeKcal = a.kcal.values.maxOrNull(),
                    restingHr = a.restCount.takeIf { it > 0 }?.let { (a.restSum / it).roundToInt() },
                    avgHr = a.hrCount.takeIf { it > 0 }?.let { (a.hrSum / it).roundToInt() },
                    maxHr = a.hrMax.takeIf { it > 0 }?.roundToInt(),
                )
            }.sortedBy { it.epochDay },
            workouts = workouts,
            sessions = sessions.mapValues { (_, s) ->
                SessionHealth(
                    avgHr = s.hrCount.takeIf { it > 0 }?.let { (s.hrSum / it).roundToInt() },
                    maxHr = s.hrMax.takeIf { it > 0 }?.roundToInt(),
                    kcal = s.kcal.takeIf { it > 0 },
                )
            },
            records = records,
        )
    }

    private fun handleRecord(p: XmlPullParser, days: HashMap<Long, DayAcc>, sessions: HashMap<Long, SessionAcc>) {
        val type = p.attr("type") ?: return
        if (type !in TRACKED) return
        val value = p.attr("value")?.toDoubleOrNull() ?: return
        val start = p.attr("startDate")?.let(::parseDate) ?: return
        val day = days.getOrPut(start.toLocalDate().toEpochDay()) { DayAcc() }
        val source = p.attr("sourceName") ?: "?"
        val ms = start.toInstant().toEpochMilli()
        when (type) {
            STEPS -> day.steps.merge(source, value, Double::plus)
            ACTIVE_ENERGY -> {
                val kcal = toKcal(value, p.attr("unit"))
                day.kcal.merge(source, kcal, Double::plus)
                windowFor(ms)?.let { sessions.getOrPut(it) { SessionAcc() }.kcal += kcal }
            }
            HEART_RATE -> {
                day.hrSum += value; day.hrCount++; day.hrMax = maxOf(day.hrMax, value)
                windowFor(ms)?.let { id ->
                    val s = sessions.getOrPut(id) { SessionAcc() }
                    s.hrSum += value; s.hrCount++; s.hrMax = maxOf(s.hrMax, value)
                }
            }
            RESTING_HR -> { day.restSum += value; day.restCount++ }
        }
    }

    private fun parseWorkoutStart(p: XmlPullParser): WorkoutAcc? {
        val start = p.attr("startDate")?.let(::parseDate) ?: return null
        val end = p.attr("endDate")?.let(::parseDate) ?: return null
        val kcal = p.attr("totalEnergyBurned")?.toDoubleOrNull()?.let { toKcal(it, p.attr("totalEnergyBurnedUnit")) }
        val distance = p.attr("totalDistance")?.toDoubleOrNull()?.let { toMeters(it, p.attr("totalDistanceUnit")) }
        return WorkoutAcc(p.attr("workoutActivityType") ?: "HKWorkoutActivityTypeOther", start.toInstant().toEpochMilli(), end.toInstant().toEpochMilli(), kcal, distance)
    }

    /** Newer exports (iOS 16+) put totals in nested WorkoutStatistics elements. */
    private fun applyStatistics(p: XmlPullParser, w: WorkoutAcc) {
        when (p.attr("type")) {
            HEART_RATE -> {
                p.attr("average")?.toDoubleOrNull()?.let { w.avgHr = it }
                p.attr("maximum")?.toDoubleOrNull()?.let { w.maxHr = it }
            }
            ACTIVE_ENERGY -> p.attr("sum")?.toDoubleOrNull()?.let { if (w.kcal == null) w.kcal = toKcal(it, p.attr("unit")) }
            DISTANCE_WALK_RUN, DISTANCE_CYCLING, DISTANCE_SWIM ->
                p.attr("sum")?.toDoubleOrNull()?.let { if (w.distanceM == null) w.distanceM = toMeters(it, p.attr("unit")) }
        }
    }

    private fun WorkoutAcc.toEntity(): ExternalWorkoutEntity {
        val name = prettyType(type)
        return ExternalWorkoutEntity(
            id = "apple-$startMs-${type.hashCode()}", source = HealthSource.APPLE_HEALTH, type = name, title = name,
            startMs = startMs, endMs = endMs, kcal = kcal, avgHr = avgHr?.roundToInt(), maxHr = maxHr?.roundToInt(), distanceM = distanceM,
        )
    }

    private fun windowFor(ms: Long): Long? {
        var lo = 0
        var hi = windows.lastIndex
        var found = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (windows[mid].startMs <= ms) { found = mid; lo = mid + 1 } else hi = mid - 1
        }
        return windows.getOrNull(found)?.takeIf { ms <= it.endMs }?.sessionId
    }

    private fun parseDate(s: String): ZonedDateTime? = runCatching { ZonedDateTime.parse(s, formatter) }.getOrNull()

    private fun XmlPullParser.attr(name: String): String? = getAttributeValue(null, name)

    companion object {
        const val STEPS = "HKQuantityTypeIdentifierStepCount"
        const val ACTIVE_ENERGY = "HKQuantityTypeIdentifierActiveEnergyBurned"
        const val HEART_RATE = "HKQuantityTypeIdentifierHeartRate"
        const val RESTING_HR = "HKQuantityTypeIdentifierRestingHeartRate"
        const val DISTANCE_WALK_RUN = "HKQuantityTypeIdentifierDistanceWalkingRunning"
        const val DISTANCE_CYCLING = "HKQuantityTypeIdentifierDistanceCycling"
        const val DISTANCE_SWIM = "HKQuantityTypeIdentifierDistanceSwimming"
        private val TRACKED = setOf(STEPS, ACTIVE_ENERGY, HEART_RATE, RESTING_HR)

        fun toKcal(value: Double, unit: String?) = if (unit?.lowercase() == "kj") value / 4.184 else value

        fun toMeters(value: Double, unit: String?) = when (unit?.lowercase()) {
            "km" -> value * 1000
            "mi" -> value * 1609.344
            "ft" -> value * 0.3048
            "yd" -> value * 0.9144
            else -> value
        }

        /** "HKWorkoutActivityTypeTraditionalStrengthTraining" -> "Traditional Strength Training". */
        fun prettyType(raw: String): String =
            raw.removePrefix("HKWorkoutActivityType").replace(Regex("(?<=[a-z])(?=[A-Z])"), " ").ifBlank { "Workout" }
    }
}
