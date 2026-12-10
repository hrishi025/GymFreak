package com.gymfreak.app.domain

import com.gymfreak.app.data.repo.Goal
import com.gymfreak.app.data.repo.Sex
import com.gymfreak.app.data.seed.Reference
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/** CDC adult BMI categories (adults 20+). BMI is a screening measure, not a diagnosis. */
enum class BmiCategory(val label: String, val min: Double, val max: Double) {
    UNDERWEIGHT("Underweight", 0.0, 18.5),
    HEALTHY("Healthy weight", 18.5, 25.0),
    OVERWEIGHT("Overweight", 25.0, 30.0),
    OBESITY("Obesity", 30.0, 99.0),
}

/** FAO/WHO/UNU (2004) physical activity level, estimated from training sessions per week. */
enum class ActivityLevel(val label: String, val pal: Double, val sessions: String) {
    SEDENTARY("Sedentary", 1.40, "0 sessions/wk"),
    LIGHT("Lightly active", 1.55, "1–2 sessions/wk"),
    MODERATE("Moderately active", 1.70, "3–4 sessions/wk"),
    ACTIVE("Active", 1.85, "5–6 sessions/wk"),
    VERY_ACTIVE("Very active", 2.00, "7+ sessions/wk"),
    ;

    companion object {
        fun forSessions(perWeek: Int) = when {
            perWeek <= 0 -> SEDENTARY
            perWeek <= 2 -> LIGHT
            perWeek <= 4 -> MODERATE
            perWeek <= 6 -> ACTIVE
            else -> VERY_ACTIVE
        }
    }
}

/** How intake relates to maintenance. */
enum class Strategy(val label: String) {
    SURPLUS("Calorie surplus"),
    LEAN_GAIN("Lean gain"),
    MAINTAIN("Maintain"),
    RECOMP("Body recomposition"),
    GENTLE_DEFICIT("Gentle deficit"),
    DEFICIT("Calorie deficit"),
}

data class Macros(val proteinMin: Int, val proteinMax: Int, val fat: Int, val carbs: Int, val proteinPerKg: String, val proteinBasisKg: Double)

/** Daily energy guidance for one person, goal and activity level. All values are estimates in kcal. */
data class EnergyPlan(
    val weightKg: Double,
    val bmi: Double,
    val bmiCategory: BmiCategory,
    /** Weight range for BMI 18.5–24.9 at this height. */
    val healthyMinKg: Double,
    val healthyMaxKg: Double,
    /** Resting energy expenditure (Mifflin-St Jeor). */
    val bmr: Int,
    val activity: ActivityLevel,
    val sessionsPerWeek: Int,
    /** Maintenance calories (TDEE) = BMR × PAL. */
    val maintenance: Int,
    val strategy: Strategy,
    val intakeMin: Int,
    val intakeMax: Int,
    /** Expected weekly body-weight change at the target intake (≈7,700 kcal per kg). */
    val weeklyChangeKg: Double,
    /** Weeks until the healthy BMI range at that pace, when moving towards it. */
    val weeksToHealthy: Int?,
    val macros: Macros,
    /** Calories to burn through exercise on an average day (weekly activity goal ÷ 7). */
    val dailyBurnGoal: Int,
    /** Weekly minutes of moderate activity behind [dailyBurnGoal]. */
    val weeklyActiveMinutes: Int,
    val headline: String,
    /** Why this strategy fits this BMI and goal. */
    val reason: String,
    val advice: String,
    /** Set when the goal is adjusted for safety (e.g. no deficit when underweight). */
    val caution: String? = null,
) {
    val intakeTarget get() = (intakeMin + intakeMax) / 2
    val dailyDelta get() = intakeTarget - maintenance
}

object Energy {
    /** MET for moderate gym resistance training (Compendium 02054: multiple exercises, 8–15 reps). */
    const val MET_RESISTANCE = 3.5
    /** Moderate aerobic activity used for weekly burn goals (Compendium 17200 brisk walking ≈ 4.8; rounded down). */
    private const val MET_MODERATE = 4.5
    /** Energy in 1 kg of body-weight change (≈3,500 kcal per lb). */
    const val KCAL_PER_KG = 7700.0
    /** Never cut more than this share of maintenance. */
    private const val MAX_DEFICIT_SHARE = 0.25

    val references = listOf(
        Reference("Mifflin-St Jeor resting energy equation (Am J Clin Nutr, 1990)", "https://pubmed.ncbi.nlm.nih.gov/2305711/"),
        Reference("FAO/WHO/UNU · Human energy requirements: physical activity levels (2004)", "https://www.fao.org/4/y5686e/y5686e07.htm"),
        Reference("CDC · Adult BMI categories", "https://cdc.gov/bmi/adult-calculator/bmi-categories.html"),
        Reference("CDC · Steps for losing weight (1–2 lb a week, 3,500 kcal per lb)", "https://www.cdc.gov/healthy-weight-growth/losing-weight/index.html"),
        Reference("NHLBI/DGAC · 500–750 kcal deficit, 1,200–1,500 (women) / 1,500–1,800 (men) kcal diets", "https://odphp.health.gov/sites/default/files/2019-09/Appendix-E-2.27.pdf"),
        Reference("Iraki et al. 2019 · 10–20% surplus for muscle gain", "https://pmc.ncbi.nlm.nih.gov/articles/PMC6680710/"),
        Reference("ISSN Position Stand: protein and exercise (2017)", "https://pmc.ncbi.nlm.nih.gov/articles/PMC5477153/"),
        Reference("IOM Acceptable Macronutrient Distribution Ranges (fat 20–35%)", "https://ncbi.nlm.nih.gov/books/NBK56068/table/summarytables.t5/"),
        Reference("ACSM Position Stand on physical activity for weight loss (2009)", "https://pubmed.ncbi.nlm.nih.gov/19127177/"),
        Reference("CDC · Physical activity guidelines for adults", "https://www.cdc.gov/physical-activity-basics/guidelines/adults.html"),
        Reference("2024 Adult Compendium of Physical Activities (MET values)", "https://pacompendium.com/adult-compendium/"),
    )

    /** Plain-language formulas shown in the app. */
    val formulas = listOf(
        "BMI = weight (kg) ÷ height (m)²",
        "BMR (men) = 10·kg + 6.25·cm − 5·age + 5",
        "BMR (women) = 10·kg + 6.25·cm − 5·age − 161",
        "Maintenance (TDEE) = BMR × PAL (1.40–2.00)",
        "Weekly change (kg) = daily surplus/deficit × 7 ÷ 7,700",
        "Exercise kcal = MET × kg × hours",
    )

    fun bmi(weightKg: Double, heightCm: Double): Double = weightKg / ((heightCm / 100) * (heightCm / 100))

    fun bmiCategory(bmi: Double) = when {
        bmi < 18.5 -> BmiCategory.UNDERWEIGHT
        bmi < 25 -> BmiCategory.HEALTHY
        bmi < 30 -> BmiCategory.OVERWEIGHT
        else -> BmiCategory.OBESITY
    }

    fun weightForBmi(bmi: Double, heightCm: Double) = bmi * (heightCm / 100) * (heightCm / 100)

    /** Mifflin-St Jeor: 10·kg + 6.25·cm − 5·age + 5 (male) / −161 (female); midpoint when sex is not given. */
    fun bmr(weightKg: Double, heightCm: Double, age: Int, sex: Sex): Double {
        val base = 10 * weightKg + 6.25 * heightCm - 5 * age
        return base + when (sex) {
            Sex.MALE -> 5.0
            Sex.FEMALE -> -161.0
            else -> -78.0
        }
    }

    /** Lowest daily intake we suggest without professional supervision (NHLBI low-calorie diet lower bounds). */
    fun intakeFloor(sex: Sex) = when (sex) { Sex.MALE -> 1500; Sex.FEMALE -> 1200; else -> 1350 }

    /** kcal ≈ MET × kg × hours (1 MET ≈ 1 kcal/kg/h). */
    fun kcal(met: Double, weightKg: Double, minutes: Double): Double = met * weightKg * minutes / 60.0

    /**
     * Workout estimate: [cardioKcal] covers the timed cardio sets (logged or MET-estimated, see Metrics.calories);
     * the rest of the session (lifting, planks, rest between sets) counts as moderate resistance training.
     */
    fun workoutKcal(weightKg: Double, sessionMinutes: Double, cardioMinutes: Double, cardioKcal: Double): Int =
        (cardioKcal + kcal(MET_RESISTANCE, weightKg, (sessionMinutes - cardioMinutes).coerceAtLeast(0.0))).roundToInt()

    private data class Rule(
        val strategy: Strategy,
        /** Offset from maintenance as (min, max) kcal; percentages are applied before calling. */
        val minDelta: Int,
        val maxDelta: Int,
        val weeklyMinutes: Int,
        val headline: String,
        val reason: String,
        val advice: String,
        val caution: String? = null,
        val proteinPerKg: Pair<Double, Double>,
    )

    private fun rule(category: BmiCategory, goal: Goal?, tdee: Int): Rule {
        fun pct(p: Double) = (tdee * p).roundToInt()
        val deficitCap = -pct(MAX_DEFICIT_SHARE)
        return when (category) {
            BmiCategory.UNDERWEIGHT -> Rule(
                Strategy.SURPLUS, 300, 500, 150,
                headline = "+300–500 kcal a day",
                reason = "Your BMI is under 18.5, so every goal starts with gaining weight back into the healthy range.",
                advice = "Eat a steady surplus with plenty of protein, and keep cardio moderate so the extra energy goes into muscle.",
                caution = if (goal == Goal.LOSE_FAT) "You picked lose weight, but at your BMI a calorie deficit isn't advised. Talk to a doctor or dietitian." else
                    "If your weight stays low or keeps dropping, check in with a doctor or dietitian.",
                proteinPerKg = 1.6 to 2.0,
            )
            BmiCategory.HEALTHY -> when (goal) {
                Goal.LOSE_FAT -> Rule(
                    Strategy.GENTLE_DEFICIT, -minOf(500, pct(0.20)), -minOf(300, pct(0.10)), 250,
                    headline = "Small deficit · lean cut",
                    reason = "You're already in the healthy range, so a modest 10–20% cut trims fat while protecting muscle.",
                    advice = "Keep lifting heavy and protein high; aim for 250+ min of activity a week.",
                    proteinPerKg = 2.0 to 2.3,
                )
                Goal.BUILD_MUSCLE -> Rule(
                    Strategy.LEAN_GAIN, pct(0.10), pct(0.20), 150,
                    headline = "+10–20% lean surplus",
                    reason = "In the healthy range, a small surplus plus progressive lifting builds muscle with limited fat gain.",
                    advice = "Aim to gain about 0.25–0.5% of body weight a week; if you gain faster, trim 100–200 kcal.",
                    proteinPerKg = 1.6 to 2.0,
                )
                Goal.GET_STRONGER -> Rule(
                    Strategy.LEAN_GAIN, 0, pct(0.10), 150,
                    headline = "Maintenance to +10%",
                    reason = "Strength climbs fastest when you're fuelled, so eat at maintenance or slightly above.",
                    advice = "Prioritise sleep and protein; add calories if your lifts stall for 2+ weeks.",
                    proteinPerKg = 1.6 to 2.0,
                )
                Goal.ENDURANCE -> Rule(
                    Strategy.MAINTAIN, -100, 100, 200,
                    headline = "Eat at maintenance",
                    reason = "Healthy weight and an endurance goal: match intake to output and fuel your sessions.",
                    advice = "Add carbs on long cardio days; build towards 200+ min of aerobic work a week.",
                    proteinPerKg = 1.4 to 1.6,
                )
                else -> Rule(
                    Strategy.MAINTAIN, -100, 100, 150,
                    headline = "Eat at maintenance",
                    reason = "You're in the healthy range, so the goal is to stay there while getting fitter.",
                    advice = "150+ min of moderate activity and 2 strength days a week keeps you healthy.",
                    proteinPerKg = 1.4 to 1.6,
                )
            }
            BmiCategory.OVERWEIGHT -> when (goal) {
                Goal.BUILD_MUSCLE, Goal.GET_STRONGER -> Rule(
                    Strategy.RECOMP, -pct(0.10), 0, 200,
                    headline = "Recomposition: maintenance to −10%",
                    reason = "With a BMI of 25–30 you can build muscle and strength while slowly losing fat, so no surplus is needed.",
                    advice = "Lift progressively, keep protein high and let the scale drift down slowly.",
                    proteinPerKg = 1.8 to 2.2,
                )
                Goal.LOSE_FAT -> Rule(
                    Strategy.DEFICIT, maxOf(-600, deficitCap), maxOf(-400, deficitCap), 250,
                    headline = "~500 kcal a day deficit",
                    reason = "A BMI of 25–30 plus a fat-loss goal: about 500 kcal a day is roughly 0.5 kg (1 lb) a week, a pace people keep off.",
                    advice = "Split it between eating a little less and moving more; aim for 250+ min of activity a week.",
                    proteinPerKg = 1.8 to 2.2,
                )
                else -> Rule(
                    Strategy.GENTLE_DEFICIT, -300, -200, 200,
                    headline = "Gentle ~250 kcal deficit",
                    reason = "With a BMI of 25–30, a gentle deficit moves you towards the healthy range without hurting training.",
                    advice = "Keep training for your goal and add daily walking.",
                    proteinPerKg = 1.6 to 2.0,
                )
            }
            BmiCategory.OBESITY -> when (goal) {
                Goal.BUILD_MUSCLE, Goal.GET_STRONGER -> Rule(
                    Strategy.RECOMP, -pct(0.20), -pct(0.10), 250,
                    headline = "Recomposition: −10–20%",
                    reason = "With a BMI of 30+, strength training in a moderate deficit builds muscle while reducing fat, so a surplus isn't recommended.",
                    advice = "Train progressively, keep protein high and aim for 250+ min of activity a week.",
                    proteinPerKg = 1.6 to 2.0,
                )
                else -> Rule(
                    Strategy.DEFICIT, maxOf(-750, deficitCap), maxOf(-500, deficitCap), 300,
                    headline = "500–750 kcal a day deficit",
                    reason = "With a BMI of 30+, a 500–750 kcal daily deficit (about 0.5–0.75 kg a week) gives meaningful health benefits; even 5% weight loss helps.",
                    advice = "Build up gradually to 300 min of moderate activity a week; walking counts.",
                    caution = "With a BMI of 30+, check with a doctor before starting vigorous exercise.",
                    proteinPerKg = 1.6 to 2.0,
                )
            }
        }
    }

    fun plan(weightKg: Double, heightCm: Double, age: Int, sex: Sex, goal: Goal?, sessionsPerWeek: Int): EnergyPlan {
        val bmi = bmi(weightKg, heightCm)
        val category = bmiCategory(bmi)
        val bmr = bmr(weightKg, heightCm, age, sex)
        val activity = ActivityLevel.forSessions(sessionsPerWeek)
        val tdee = (bmr * activity.pal).roundToInt()
        val r = rule(category, goal, tdee)
        val floor = intakeFloor(sex)
        var lo = tdee + r.minDelta
        var hi = tdee + r.maxDelta
        val floored = lo < floor || hi < floor
        lo = lo.coerceAtLeast(floor)
        hi = hi.coerceAtLeast(lo)
        val target = (lo + hi) / 2
        val weekly = (target - tdee) * 7 / KCAL_PER_KG
        val healthyMin = weightForBmi(18.5, heightCm)
        val healthyMax = weightForBmi(24.9, heightCm)
        val weeksToHealthy = when {
            weekly < -0.01 && weightKg > healthyMax -> ceil((weightKg - healthyMax) / abs(weekly)).toInt()
            weekly > 0.01 && weightKg < healthyMin -> ceil((healthyMin - weightKg) / weekly).toInt()
            else -> null
        }
        // Protein on body weight, or on the BMI-25 reference weight when BMI ≥ 30 (avoids inflated needs).
        val basis = if (category == BmiCategory.OBESITY) weightForBmi(25.0, heightCm) else weightKg
        val pMin = (r.proteinPerKg.first * basis).roundToInt()
        val pMax = (r.proteinPerKg.second * basis).roundToInt()
        val fat = (target * 0.28 / 9).roundToInt()
        val carbs = ((target - (pMin + pMax) / 2 * 4 - fat * 9) / 4.0).roundToInt().coerceAtLeast(0)
        val burn = (kcal(MET_MODERATE, weightKg, r.weeklyMinutes.toDouble()) / 7).roundToInt()
        val floorNote = "Kept at $floor kcal minimum; going lower needs medical supervision.".takeIf { floored }
        return EnergyPlan(
            weightKg = weightKg, bmi = bmi, bmiCategory = category, healthyMinKg = healthyMin, healthyMaxKg = healthyMax,
            bmr = bmr.roundToInt(), activity = activity, sessionsPerWeek = sessionsPerWeek, maintenance = tdee,
            strategy = r.strategy, intakeMin = lo, intakeMax = hi, weeklyChangeKg = weekly, weeksToHealthy = weeksToHealthy,
            macros = Macros(pMin, pMax, fat, carbs, "%.1f–%.1f g/kg".format(r.proteinPerKg.first, r.proteinPerKg.second), basis),
            dailyBurnGoal = burn, weeklyActiveMinutes = r.weeklyMinutes,
            headline = r.headline, reason = r.reason, advice = r.advice,
            caution = listOfNotNull(r.caution, floorNote).joinToString(" ").ifBlank { null },
        )
    }
}
