package com.gymfreak.app

import com.gymfreak.app.data.repo.Goal
import com.gymfreak.app.data.repo.Sex
import com.gymfreak.app.data.seed.PlanTemplates
import com.gymfreak.app.domain.BmiCategory
import com.gymfreak.app.domain.Energy
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EnergyAndProgramsTest {
    private val libraryIds = Json.parseToJsonElement(File("src/main/assets/exercises/library.json").readText())
        .jsonObject["exercises"]!!.jsonArray.map { it.jsonObject["id"]!!.jsonPrimitive.content }.toSet()

    @Test fun mifflinStJeorMatchesPublishedFormula() {
        // 10*80 + 6.25*180 - 5*30 + 5 = 1780
        assertEquals(1780.0, Energy.bmr(80.0, 180.0, 30, Sex.MALE), 0.001)
        // 10*60 + 6.25*165 - 5*25 - 161 = 1345.25
        assertEquals(1345.25, Energy.bmr(60.0, 165.0, 25, Sex.FEMALE), 0.001)
    }

    @Test fun bmiUsesCdcCutoffs() {
        assertEquals(24.69, Energy.bmi(80.0, 180.0), 0.01)
        assertEquals(BmiCategory.UNDERWEIGHT, Energy.bmiCategory(18.4))
        assertEquals(BmiCategory.HEALTHY, Energy.bmiCategory(18.5))
        assertEquals(BmiCategory.OVERWEIGHT, Energy.bmiCategory(25.0))
        assertEquals(BmiCategory.OBESITY, Energy.bmiCategory(30.0))
    }

    @Test fun loseFatIsAFiveHundredDeficitAboveTheFloor() {
        val p = Energy.plan(90.0, 180.0, 30, Sex.MALE, Goal.LOSE_FAT, trainingDaysPerWeek = 4)
        assertEquals(p.maintenance - 500, p.intakeTarget)
        assertEquals(250, p.weeklyActiveMinutes)
        assertTrue(p.dailyBurnGoal > 0)
    }

    @Test fun deficitNeverDropsBelowSafeFloor() {
        val p = Energy.plan(45.0, 150.0, 60, Sex.FEMALE, Goal.LOSE_FAT, trainingDaysPerWeek = 0)
        assertTrue(p.intakeMin >= 1100)
        assertTrue(p.intakeTarget >= 1200)
    }

    @Test fun noDeficitWhenUnderweight() {
        val p = Energy.plan(50.0, 180.0, 25, Sex.MALE, Goal.LOSE_FAT, trainingDaysPerWeek = 3)
        assertEquals(BmiCategory.UNDERWEIGHT, p.bmiCategory)
        assertEquals(p.maintenance, p.intakeTarget)
        assertNotNull(p.caution)
    }

    @Test fun buildMuscleIsTenToTwentyPercentSurplus() {
        val p = Energy.plan(70.0, 175.0, 25, Sex.MALE, Goal.BUILD_MUSCLE, trainingDaysPerWeek = 6)
        assertEquals((p.maintenance * 1.1).toInt().toDouble(), p.intakeMin.toDouble(), 1.0)
        assertEquals((p.maintenance * 1.2).toInt().toDouble(), p.intakeMax.toDouble(), 1.0)
        assertNull(p.caution)
    }

    @Test fun workoutEstimateSplitsCardioAndLifting() {
        // 60 min session, 20 min cardio worth 200 kcal, 40 min lifting at 3.5 MET for 80 kg = 186.7 kcal
        assertEquals(387, Energy.workoutKcal(80.0, 60.0, 20.0, 200.0))
        assertEquals(0, Energy.workoutKcal(80.0, 0.0, 0.0, 0.0))
    }

    @Test fun everyProgramUsesBundledExercisesAndCitesSources() {
        PlanTemplates.programs.forEach { t ->
            t.days.flatMap { it.items }.forEach { assertTrue("${t.id} uses unknown ${it.exerciseId}", it.exerciseId in libraryIds) }
            assertTrue("${t.id} has no training days", t.trainingDays > 0)
            if (t.id != PlanTemplates.foundation.id) assertTrue("${t.id} needs a reference", t.references.isNotEmpty())
            t.references.forEach { assertTrue(it.url.startsWith("https://")) }
        }
        assertEquals(PlanTemplates.all.size, PlanTemplates.all.map { it.id }.toSet().size)
    }

    @Test fun everyGoalHasARecommendedProgram() {
        Goal.entries.forEach { goal ->
            val best = PlanTemplates.recommended(goal)
            assertTrue("$goal -> ${best.id}", goal in best.goals)
        }
        assertEquals(PlanTemplates.redditPpl, PlanTemplates.recommended(Goal.BUILD_MUSCLE))
        assertEquals(PlanTemplates.fatLoss, PlanTemplates.recommended(Goal.LOSE_FAT))
    }
}
