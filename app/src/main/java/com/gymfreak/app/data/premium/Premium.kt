package com.gymfreak.app.data.premium

import com.gymfreak.app.data.db.AppDatabase
import com.gymfreak.app.data.db.SettingEntity
import com.gymfreak.app.data.repo.Goal
import com.gymfreak.app.data.seed.PlanTemplate
import com.gymfreak.app.data.seed.PlanTemplates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class Tier(val label: String) { BASIC("Basic"), PREMIUM("Premium") }

/** One row of the Basic vs Premium comparison. [basic] describes what Basic gets (null = not included). */
data class PlanFeature(val emoji: String, val title: String, val basic: String?, val premium: String)

/**
 * Tier rules and unlock codes. Everything here is checked on the device for now; a license server will replace
 * [isValidCode] later (see README "Premium").
 */
object Premium {
    /** Three full library programs anyone can use; the rest can still be previewed. */
    val freeProgramIds = setOf(PlanTemplates.basicBeginner.id, PlanTemplates.fatLoss.id, PlanTemplates.healthyAdult.id)

    /** Basic can keep this many weekly plans (the starter plan counts). */
    const val BASIC_PLAN_LIMIT = 2

    /**
     * Fixed unlock codes for testing and early users. Anyone who decompiles the app can read these, so they will be
     * replaced by server-issued licenses.
     */
    private val codes = setOf("FEELSTRONG2026", "GYMFREAKPRO", "FSPREMIUMEARLY")

    /** Uppercase, letters and digits only, so "feel-strong 2026" matches "FEELSTRONG2026". */
    fun normalize(code: String) = code.uppercase().filter { it.isLetterOrDigit() }

    fun isValidCode(code: String) = normalize(code) in codes

    fun isProgramFree(template: PlanTemplate) =
        template.id in freeProgramIds || template.id == PlanTemplates.foundation.id || template.id == PlanTemplates.blank.id

    fun canUseProgram(template: PlanTemplate, tier: Tier) = tier == Tier.PREMIUM || isProgramFree(template)

    fun canAddPlan(currentPlans: Int, tier: Tier) = tier == Tier.PREMIUM || currentPlans < BASIC_PLAN_LIMIT

    /** Best program the user can actually use for [goal]; falls back to the free starter plan. */
    fun bestAvailable(goal: Goal?, tier: Tier): PlanTemplate =
        PlanTemplates.forGoal(goal).firstOrNull { canUseProgram(it, tier) } ?: PlanTemplates.foundation

    val features = listOf(
        PlanFeature("🏋️", "Workout tracking", "Live workouts, rest timer, history", "Everything in Basic"),
        PlanFeature("📚", "Exercise library", "All exercises with animated guides", "Everything in Basic"),
        PlanFeature("🗓️", "Weekly plans", "Up to 2 total (starter counts)", "Unlimited plans"),
        PlanFeature("⭐", "Program library", "3 programs · preview all", "All ${PlanTemplates.programs.size} programs"),
        PlanFeature("🎛️", "Customize programs", null, "Length, start day, training days"),
        PlanFeature("🧰", "Plan tools", "Assign days, rename, restart", "Duplicate, extend, swap days, unique copies"),
        PlanFeature("🔥", "Energy plan", "BMI, calorie target, burn goal", "Plus macros, weekly pace, time to goal"),
        PlanFeature("📊", "Stats", "Points, 28-day streaks, weekly focus, PRs", "Plus all-time muscle focus"),
        PlanFeature("⌚", "Health & watch sync", null, "Health Connect + Apple Health import"),
        PlanFeature("💾", "Backup & restore", "Local .zip backup", "Everything in Basic"),
        PlanFeature("🚫", "Ads", "Banner ads", "No ads"),
    )
}

/** Replace this local provider with Play Billing or a server-verified license provider before paid distribution. */
interface PremiumEntitlementProvider {
    val tier: Flow<Tier>
    val since: Flow<Long?>
    suspend fun redeem(code: String): Boolean
    suspend fun revoke()
}

/** Prototype provider: validates fixed codes locally and stores the entitlement in settings. */
class PremiumRepository(db: AppDatabase) : PremiumEntitlementProvider {
    private val dao = db.settingsDao()

    override val tier: Flow<Tier> = dao.observeAll().map { list ->
        val code = list.firstOrNull { it.key == CODE }?.value.orEmpty()
        if (Premium.isValidCode(code)) Tier.PREMIUM else Tier.BASIC
    }

    /** When Premium was unlocked (epoch millis), or null. */
    override val since: Flow<Long?> = dao.observeAll().map { list -> list.firstOrNull { it.key == SINCE }?.value?.toLongOrNull() }

    /** Returns true and unlocks Premium when [code] is valid. */
    override suspend fun redeem(code: String): Boolean {
        if (!Premium.isValidCode(code)) return false
        dao.putAll(listOf(SettingEntity(CODE, Premium.normalize(code)), SettingEntity(SINCE, System.currentTimeMillis().toString())))
        return true
    }

    /** Back to Basic on this device (used for testing and when a license is removed). */
    override suspend fun revoke() = dao.putAll(listOf(SettingEntity(CODE, ""), SettingEntity(SINCE, "")))

    private companion object {
        const val CODE = "premium_code"
        const val SINCE = "premium_since"
    }
}
