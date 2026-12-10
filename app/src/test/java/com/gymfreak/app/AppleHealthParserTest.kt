package com.gymfreak.app

import com.gymfreak.app.data.health.AppleHealthParser
import com.gymfreak.app.data.health.SessionWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.kxml2.io.KXmlParser
import java.io.StringReader
import java.time.LocalDate
import java.time.ZonedDateTime

class AppleHealthParserTest {
    private val xml = """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE HealthData [
<!ELEMENT HealthData (ExportDate,Me,(Record|Workout)*)>
<!ATTLIST Record type CDATA #REQUIRED>
]>
<HealthData locale="en_IN">
 <ExportDate value="2026-12-01 09:00:00 +0530"/>
 <Me HKCharacteristicTypeIdentifierBiologicalSex="HKBiologicalSexMale"/>
 <Record type="HKQuantityTypeIdentifierStepCount" sourceName="iPhone" unit="count" startDate="2026-11-30 08:00:00 +0530" endDate="2026-11-30 08:10:00 +0530" value="3000"/>
 <Record type="HKQuantityTypeIdentifierStepCount" sourceName="iPhone" unit="count" startDate="2026-11-30 18:00:00 +0530" endDate="2026-11-30 18:10:00 +0530" value="2000"/>
 <Record type="HKQuantityTypeIdentifierStepCount" sourceName="Apple Watch" unit="count" startDate="2026-11-30 08:00:00 +0530" endDate="2026-11-30 08:10:00 +0530" value="4500"/>
 <Record type="HKQuantityTypeIdentifierActiveEnergyBurned" sourceName="Apple Watch" unit="kcal" startDate="2026-11-30 10:05:00 +0530" endDate="2026-11-30 10:06:00 +0530" value="12.5"/>
 <Record type="HKQuantityTypeIdentifierActiveEnergyBurned" sourceName="Apple Watch" unit="kJ" startDate="2026-11-30 20:00:00 +0530" endDate="2026-11-30 20:01:00 +0530" value="41.84"/>
 <Record type="HKQuantityTypeIdentifierHeartRate" sourceName="Apple Watch" unit="count/min" startDate="2026-11-30 10:10:00 +0530" endDate="2026-11-30 10:10:00 +0530" value="120">
  <MetadataEntry key="HKMetadataKeyHeartRateMotionContext" value="2"/>
 </Record>
 <Record type="HKQuantityTypeIdentifierHeartRate" sourceName="Apple Watch" unit="count/min" startDate="2026-11-30 10:20:00 +0530" endDate="2026-11-30 10:20:00 +0530" value="150"/>
 <Record type="HKQuantityTypeIdentifierHeartRate" sourceName="Apple Watch" unit="count/min" startDate="2026-11-30 22:00:00 +0530" endDate="2026-11-30 22:00:00 +0530" value="60"/>
 <Record type="HKQuantityTypeIdentifierRestingHeartRate" sourceName="Apple Watch" unit="count/min" startDate="2026-11-30 07:00:00 +0530" endDate="2026-11-30 07:00:00 +0530" value="58"/>
 <Record type="HKQuantityTypeIdentifierBodyMass" sourceName="Health" unit="kg" startDate="2026-11-30 07:00:00 +0530" endDate="2026-11-30 07:00:00 +0530" value="75"/>
 <Workout workoutActivityType="HKWorkoutActivityTypeTraditionalStrengthTraining" duration="45" durationUnit="min" sourceName="Apple Watch" startDate="2026-11-30 10:00:00 +0530" endDate="2026-11-30 10:45:00 +0530">
  <WorkoutStatistics type="HKQuantityTypeIdentifierActiveEnergyBurned" startDate="2026-11-30 10:00:00 +0530" endDate="2026-11-30 10:45:00 +0530" sum="310" unit="Cal"/>
  <WorkoutStatistics type="HKQuantityTypeIdentifierHeartRate" startDate="2026-11-30 10:00:00 +0530" endDate="2026-11-30 10:45:00 +0530" average="128.4" minimum="90" maximum="161" unit="count/min"/>
 </Workout>
 <Workout workoutActivityType="HKWorkoutActivityTypeRunning" duration="30" durationUnit="min" totalDistance="5.2" totalDistanceUnit="km" totalEnergyBurned="400" totalEnergyBurnedUnit="kcal" sourceName="Apple Watch" startDate="2026-11-29 07:00:00 +0530" endDate="2026-11-29 07:30:00 +0530"/>
</HealthData>"""

    private fun ms(s: String) = ZonedDateTime.parse(s.replace(" +0530", "+05:30").replace(" ", "T")).toInstant().toEpochMilli()

    @Test fun parsesDailyTotalsWorkoutsAndSessionHeartRate() {
        val window = SessionWindow(7, ms("2026-11-30 10:00:00 +0530"), ms("2026-11-30 10:45:00 +0530"))
        val parser = KXmlParser().apply { setInput(StringReader(xml)) }
        val result = AppleHealthParser(listOf(window)).parse(parser)

        assertEquals(10, result.records)
        val day = result.days.single { it.epochDay == LocalDate.of(2026, 11, 30).toEpochDay() }
        assertEquals(5000L, day.steps) // iPhone 5000 vs Watch 4500: larger source wins, no double count
        assertEquals(22.5, day.activeKcal!!, 0.001) // 12.5 kcal + 41.84 kJ
        assertEquals(58, day.restingHr)
        assertEquals(110, day.avgHr)
        assertEquals(150, day.maxHr)

        val session = result.sessions.getValue(7)
        assertEquals(135, session.avgHr)
        assertEquals(150, session.maxHr)
        assertEquals(12.5, session.kcal!!, 0.001)

        val strength = result.workouts.single { it.type == "Traditional Strength Training" }
        assertEquals(310.0, strength.kcal!!, 0.0)
        assertEquals(128, strength.avgHr)
        assertEquals(161, strength.maxHr)
        val run = result.workouts.single { it.type == "Running" }
        assertEquals(5200.0, run.distanceM!!, 0.001)
        assertEquals(400.0, run.kcal!!, 0.0)
        assertNull(run.avgHr)
    }
}
