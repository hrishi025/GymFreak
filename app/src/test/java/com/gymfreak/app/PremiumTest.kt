package com.gymfreak.app

import com.gymfreak.app.data.premium.Premium
import com.gymfreak.app.data.premium.Tier
import com.gymfreak.app.data.repo.Goal
import com.gymfreak.app.data.seed.PlanTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PremiumTest {
    @Test fun codesAreCaseAndSeparatorInsensitive() {
        assertTrue(Premium.isValidCode("FEELSTRONG2026"))
        assertTrue(Premium.isValidCode("feel-strong 2026"))
        assertTrue(Premium.isValidCode(" gymfreak pro "))
        assertFalse(Premium.isValidCode(""))
        assertFalse(Premium.isValidCode("FEELSTRONG2025"))
    }

    @Test fun basicGetsOnlyTheFreePrograms() {
        val free = PlanTemplates.programs.filter { Premium.canUseProgram(it, Tier.BASIC) }.map { it.id }.toSet()
        assertEquals(Premium.freeProgramIds + PlanTemplates.foundation.id, free)
        assertEquals(3, Premium.freeProgramIds.size)
        assertTrue(PlanTemplates.programs.all { Premium.canUseProgram(it, Tier.PREMIUM) })
        assertTrue(Premium.canUseProgram(PlanTemplates.blank, Tier.BASIC))
    }

    @Test fun basicPlanLimit() {
        assertTrue(Premium.canAddPlan(0, Tier.BASIC))
        assertTrue(Premium.canAddPlan(Premium.BASIC_PLAN_LIMIT - 1, Tier.BASIC))
        assertFalse(Premium.canAddPlan(Premium.BASIC_PLAN_LIMIT, Tier.BASIC))
        assertTrue(Premium.canAddPlan(50, Tier.PREMIUM))
    }

    @Test fun everyGoalHasAUsableRecommendation() {
        (Goal.entries + listOf(null)).forEach { goal ->
            assertTrue(Premium.canUseProgram(Premium.bestAvailable(goal, Tier.BASIC), Tier.BASIC))
            assertEquals(PlanTemplates.recommended(goal), Premium.bestAvailable(goal, Tier.PREMIUM))
        }
        assertEquals(PlanTemplates.basicBeginner, Premium.bestAvailable(Goal.GET_STRONGER, Tier.BASIC))
        assertEquals(PlanTemplates.fatLoss, Premium.bestAvailable(Goal.LOSE_FAT, Tier.BASIC))
    }

    @Test fun comparisonTableCoversAdsAndPremiumOnlyFeatures() {
        assertTrue(Premium.features.any { it.title == "Ads" && it.premium == "No ads" })
        assertTrue(Premium.features.any { it.basic == null })
    }
}
