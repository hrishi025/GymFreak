package com.gymfreak.app

import com.gymfreak.app.data.db.PlanEntity
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.data.seed.PlanTemplates
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.domain.formatSeconds
import com.gymfreak.app.domain.formatTargets
import com.gymfreak.app.domain.formatWeight
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class PlanAndLibraryTest {
    private val assets = File("src/main/assets")
    private val library = Json.parseToJsonElement(File(assets, "exercises/library.json").readText()).jsonObject
    private val exercises = library["exercises"]!!.jsonArray.map { it.jsonObject }
    private val byId = exercises.associateBy { it["id"]!!.jsonPrimitive.content }

    @Test fun libraryIsVersionedAndIdsUnique() {
        assertTrue(library["version"]!!.jsonPrimitive.int >= 1)
        assertEquals(exercises.size, byId.size)
    }

    @Test fun everyLibraryImageIsBundled() {
        exercises.forEach { e ->
            val images = e["images"]!!.jsonArray.map { it.jsonPrimitive.content }
            assertTrue("${e["id"]} has no images", images.isNotEmpty())
            images.forEach { assertTrue("missing $it", File(assets, it).exists()) }
        }
    }

    @Test fun everyExerciseHasACompleteFormGuide() {
        exercises.forEach { e ->
            val id = e["id"]!!.jsonPrimitive.content
            val form = e["form"]!!.jsonObject
            assertTrue("$id needs >= 3 posture checkpoints", form["checkpoints"]!!.jsonArray.size >= 3)
            assertTrue("$id needs mistakes", form["mistakes"]!!.jsonArray.isNotEmpty())
            assertTrue("$id needs breathing", form["breathing"]!!.jsonPrimitive.content.isNotBlank())
            val variations = form["variations"]!!.jsonArray.map { it.jsonObject }
            assertTrue("$id needs variations", variations.isNotEmpty())
            variations.forEach { v ->
                assertTrue(v["level"]!!.jsonPrimitive.content in setOf("easier", "harder", "alternative"))
                v["exerciseId"]?.jsonPrimitive?.contentOrNull?.let { ref -> assertTrue("$id -> $ref", ref in byId) }
            }
        }
    }

    @Test fun animationUrlsAreSecureCdnLinks() {
        val gifs = exercises.mapNotNull { it["gifUrl"]?.jsonPrimitive?.contentOrNull }
        assertTrue("most exercises should have an animation", gifs.size >= 60)
        gifs.forEach { assertTrue(it, it.startsWith("https://static.exercisedb.dev/media/") && it.endsWith(".gif")) }
    }

    @Test fun templatesOnlyReferenceKnownExercisesWithMatchingTargets() {
        PlanTemplates.all.forEach { t ->
            assertEquals("${t.id} must define all 7 days", (1..7).toList(), t.days.map { it.dayOfWeek }.sorted())
            t.days.flatMap { it.items }.forEach { item ->
                val e = byId[item.exerciseId] ?: error("${t.id}: unknown exercise ${item.exerciseId}")
                assertTrue("${item.exerciseId} needs targets", item.targets.isNotEmpty())
                val timed = TrackingType.valueOf(e["trackingType"]!!.jsonPrimitive.content) == TrackingType.DURATION
                if (timed) assertTrue("${item.exerciseId} targets are seconds", item.targets.all { it >= 15 })
            }
        }
    }

    @Test fun foundationPlanMatchesProgram() {
        val days = PlanTemplates.foundation.days.associateBy { it.dayOfWeek }
        assertEquals("Chest & Triceps", days[1]!!.title)
        assertEquals(listOf(3, 3, 3, 3, 3), days[1]!!.items.first().targets)
        assertEquals(listOf(15, 12, 10), days[2]!!.items[1].targets)
        assertEquals(2.5, days[3]!!.items.first { it.exerciseId == "dumbbell_lateral_raise" }.targetWeightKg)
        assertEquals(listOf(20 * 60), days[3]!!.items.last().targets)
        assertTrue(days[6]!!.isRestDay && days[7]!!.isRestDay)
    }

    @Test fun formatting() {
        assertEquals("3 × 12", formatTargets(listOf(12, 12, 12), timed = false))
        assertEquals("15 / 12 / 10", formatTargets(listOf(15, 12, 10), timed = false))
        assertEquals("3 × 30s", formatTargets(listOf(30, 30, 30), timed = true))
        assertEquals("20 min", formatTargets(listOf(1200), timed = true))
        assertEquals("1:30", formatSeconds(90))
        assertEquals("2.5", formatWeight(2.5))
        assertEquals("20", formatWeight(20.0))
    }

    @Test fun weekNumbers() {
        val monday = LocalDate.of(2026, 11, 30).toEpochDay()
        val plan = PlanEntity(name = "p", startEpochDay = monday)
        assertEquals(monday, ProgramCalendar.weekStart(LocalDate.of(2026, 12, 6)))
        assertEquals(1, ProgramCalendar.weekNumber(plan, monday + 6))
        assertEquals(2, ProgramCalendar.weekNumber(plan, monday + 7))
        assertEquals(6, ProgramCalendar.weekNumber(plan, monday + 41))
        assertNull(ProgramCalendar.weekNumber(plan, monday - 1))
    }
}
