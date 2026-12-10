package com.gymfreak.app

import com.gymfreak.app.data.repo.Goal
import com.gymfreak.app.data.repo.Sex
import com.gymfreak.app.data.seed.PlanTemplates
import com.gymfreak.app.domain.BmiCategory
import com.gymfreak.app.domain.Energy
import com.gymfreak.app.domain.Strategy
import kotlin.math.roundToInt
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

    @Test fun maintenanceUsesFaoPalForActivity() {
        val bmr = Energy.bmr(80.0, 180.0, 30, Sex.MALE)
        assertEquals((bmr * 1.40).roundToInt(), Energy.plan(80.0, 180.0, 30, Sex.MALE, Goal.STAY_FIT, sessionsPerWeek = 0).maintenance)
        assertEquals((bmr * 1.70).roundToInt(), Energy.plan(80.0, 180.0, 30, Sex.MALE, Goal.STAY_FIT, sessionsPerWeek = 3).maintenance)
        assertEquals((bmr * 2.00).roundToInt(), Energy.plan(80.0, 180.0, 30, Sex.MALE, Goal.STAY_FIT, sessionsPerWeek = 7).maintenance)
    }

    @Test fun healthyRangeComesFromBmi() {
        val p = Energy.plan(70.0, 175.0, 30, Sex.MALE, Goal.STAY_FIT, 3)
        assertEquals(56.7, p.healthyMinKg, 0.1)
        assertEquals(76.3, p.healthyMaxKg, 0.1)
        assertEquals(Strategy.MAINTAIN, p.strategy)
        assertNull(p.weeksToHealthy)
    }

    @Test fun overweightLoseFatIsAboutFiveHundredDeficit() {
        val p = Energy.plan(90.0, 175.0, 35, Sex.MALE, Goal.LOSE_FAT, 3) // BMI 29.4
        assertEquals(BmiCategory.OVERWEIGHT, p.bmiCategory)
        assertEquals(Strategy.DEFICIT, p.strategy)
        assertEquals(-500.0, p.dailyDelta.toDouble(), 1.0)
        assertEquals(-500 * 7 / 7700.0, p.weeklyChangeKg, 0.01)
        assertNotNull(p.weeksToHealthy)
        assertEquals(250, p.weeklyActiveMinutes)
    }

    @Test fun obesityGetsLargerDeficitAndReferenceWeightProtein() {
        val p = Energy.plan(120.0, 175.0, 40, Sex.MALE, Goal.LOSE_FAT, 2) // BMI 39.2
        assertEquals(BmiCategory.OBESITY, p.bmiCategory)
        assertEquals(-625.0, p.dailyDelta.toDouble(), 1.0)
        assertEquals(Energy.weightForBmi(25.0, 175.0), p.macros.proteinBasisKg, 0.01)
        assertEquals(300, p.weeklyActiveMinutes)
        assertNotNull(p.caution)
    }

    @Test fun overweightBuildMuscleIsRecompNotSurplus() {
        val p = Energy.plan(88.0, 178.0, 28, Sex.MALE, Goal.BUILD_MUSCLE, 4)
        assertEquals(Strategy.RECOMP, p.strategy)
        assertTrue(p.intakeMax <= p.maintenance)
    }

    @Test fun healthyLoseFatIsAGentleCut() {
        val p = Energy.plan(72.0, 178.0, 28, Sex.MALE, Goal.LOSE_FAT, 4)
        assertEquals(Strategy.GENTLE_DEFICIT, p.strategy)
        assertTrue(p.dailyDelta < 0 && p.dailyDelta >= -500)
    }

    @Test fun deficitNeverDropsBelowSafeFloor() {
        val p = Energy.plan(60.0, 150.0, 70, Sex.FEMALE, Goal.LOSE_FAT, 0) // TDEE ≈ 1437, a 25% cut would be < 1200
        assertTrue(p.intakeMin >= Energy.intakeFloor(Sex.FEMALE))
        assertTrue(p.caution!!.contains("1200"))
    }

    @Test fun underweightAlwaysGetsASurplus() {
        Goal.entries.forEach { goal ->
            val p = Energy.plan(50.0, 180.0, 25, Sex.MALE, goal, 3)
            assertEquals(BmiCategory.UNDERWEIGHT, p.bmiCategory)
            assertEquals(Strategy.SURPLUS, p.strategy)
            assertTrue(p.dailyDelta in 300..500)
            assertNotNull(p.weeksToHealthy)
            assertNotNull(p.caution)
        }
    }

    @Test fun buildMuscleIsTenToTwentyPercentSurplusWhenHealthy() {
        val p = Energy.plan(70.0, 175.0, 25, Sex.MALE, Goal.BUILD_MUSCLE, 6)
        assertEquals(Strategy.LEAN_GAIN, p.strategy)
        assertEquals(p.maintenance * 1.1, p.intakeMin.toDouble(), 1.0)
        assertEquals(p.maintenance * 1.2, p.intakeMax.toDouble(), 1.0)
    }

    @Test fun macrosAddUpToTheTarget() {
        val p = Energy.plan(80.0, 180.0, 30, Sex.MALE, Goal.BUILD_MUSCLE, 4)
        val m = p.macros
        val kcal = (m.proteinMin + m.proteinMax) / 2 * 4 + m.fat * 9 + m.carbs * 4
        assertEquals(p.intakeTarget.toDouble(), kcal.toDouble(), 15.0)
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
