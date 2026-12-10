package com.gymfreak.app.domain

import com.gymfreak.app.data.repo.Goal
import com.gymfreak.app.data.repo.Sex
import com.gymfreak.app.data.seed.Reference
import kotlin.math.roundToInt

/** CDC adult BMI categories (adults 20+). BMI is a screening measure, not a diagnosis. */
enum class BmiCategory(val label: String) { UNDERWEIGHT("Underweight"), HEALTHY("Healthy weight"), OVERWEIGHT("Overweight"), OBESITY("Obesity") }

/** Daily energy guidance for one person and goal. All values are estimates in kcal. */
data class EnergyPlan(
    val bmi: Double,
    val bmiCategory: BmiCategory,
    /** Resting energy expenditure (Mifflin-St Jeor). */
    val bmr: Int,
    /** Maintenance calories: BMR × activity factor from planned training days. */
    val maintenance: Int,
    val intakeMin: Int,
    val intakeMax: Int,
    /** Calories to burn through exercise on an average day (weekly activity goal ÷ 7). */
    val dailyBurnGoal: Int,
    /** Weekly minutes of moderate activity behind [dailyBurnGoal]. */
    val weeklyActiveMinutes: Int,
    val headline: String,
    val advice: String,
    /** Set when the goal is adjusted for safety (e.g. no deficit when underweight). */
    val caution: String? = null,
) {
    val intakeTarget get() = (intakeMin + intakeMax) / 2
}

object Energy {
    /** MET for moderate gym resistance training (Compendium 02054: multiple exercises, 8–15 reps). */
    const val MET_RESISTANCE = 3.5
    /** MET used for weekly activity goals (moderate-intensity, e.g. brisk walking 17200 ≈ 4.8; rounded down). */
    private const val MET_MODERATE = 4.5
    private const val DEFICIT = 500
    private const val SURPLUS_MIN = 0.10
    private const val SURPLUS_MAX = 0.20

    val references = listOf(
        Reference("Mifflin-St Jeor resting energy equation (Am J Clin Nutr, 1990)", "https://pubmed.ncbi.nlm.nih.gov/2305711/"),
        Reference("CDC · Adult BMI categories", "https://cdc.gov/bmi/adult-calculator/bmi-categories.html"),
        Reference("CDC · Steps for losing weight (1–2 lb a week)", "https://www.cdc.gov/healthy-weight-growth/losing-weight/index.html"),
        Reference("Iraki et al. 2019 · Off-season bodybuilding nutrition (10–20% surplus)", "https://pmc.ncbi.nlm.nih.gov/articles/PMC6680710/"),
        Reference("ACSM Position Stand on physical activity for weight loss (2009)", "https://pubmed.ncbi.nlm.nih.gov/19127177/"),
        Reference("2024 Adult Compendium of Physical Activities (MET values)", "https://pacompendium.com/adult-compendium/"),
    )

    fun bmi(weightKg: Double, heightCm: Double): Double = weightKg / ((heightCm / 100) * (heightCm / 100))

    fun bmiCategory(bmi: Double) = when {
        bmi < 18.5 -> BmiCategory.UNDERWEIGHT
        bmi < 25 -> BmiCategory.HEALTHY
        bmi < 30 -> BmiCategory.OVERWEIGHT
        else -> BmiCategory.OBESITY
    }

    /** Mifflin-St Jeor: 10·kg + 6.25·cm − 5·age + 5 (male) / −161 (female); midpoint when sex is not given. */
    fun bmr(weightKg: Double, heightCm: Double, age: Int, sex: Sex): Double {
        val base = 10 * weightKg + 6.25 * heightCm - 5 * age
        return base + when (sex) {
            Sex.MALE -> 5.0
            Sex.FEMALE -> -161.0
            else -> -78.0
        }
    }

    /** Standard activity multipliers by planned training days per week. */
    fun activityFactor(trainingDaysPerWeek: Int) = when {
        trainingDaysPerWeek <= 1 -> 1.2
        trainingDaysPerWeek <= 3 -> 1.375
        trainingDaysPerWeek <= 5 -> 1.55
        else -> 1.725
    }

    /** Lowest daily intake we will suggest without professional supervision. */
    private fun intakeFloor(sex: Sex) = when (sex) { Sex.MALE -> 1500; Sex.FEMALE -> 1200; else -> 1350 }

    /** kcal ≈ MET × kg × hours (1 MET ≈ 1 kcal/kg/h). */
    fun kcal(met: Double, weightKg: Double, minutes: Double): Double = met * weightKg * minutes / 60.0

    /**
     * Workout estimate: [cardioKcal] covers the timed cardio sets (logged or MET-estimated, see Metrics.calories);
     * the rest of the session (lifting, planks, rest between sets) counts as moderate resistance training.
     */
    fun workoutKcal(weightKg: Double, sessionMinutes: Double, cardioMinutes: Double, cardioKcal: Double): Int =
        (cardioKcal + kcal(MET_RESISTANCE, weightKg, (sessionMinutes - cardioMinutes).coerceAtLeast(0.0))).roundToInt()

    fun plan(weightKg: Double, heightCm: Double, age: Int, sex: Sex, goal: Goal?, trainingDaysPerWeek: Int): EnergyPlan {
        val bmi = bmi(weightKg, heightCm)
        val category = bmiCategory(bmi)
        val bmr = bmr(weightKg, heightCm, age, sex)
        val maintenance = (bmr * activityFactor(trainingDaysPerWeek)).roundToInt()
        val floor = intakeFloor(sex)
        fun burnGoal(minutes: Int) = (kcal(MET_MODERATE, weightKg, minutes.toDouble()) / 7).roundToInt()
        return when {
            goal == Goal.LOSE_FAT && category == BmiCategory.UNDERWEIGHT -> EnergyPlan(
                bmi, category, bmr.roundToInt(), maintenance, maintenance, maintenance, burnGoal(150), 150,
                headline = "Eat at maintenance",
                advice = "Focus on strength training and keep your intake around maintenance.",
                caution = "Your BMI is under 18.5, so we don't suggest a calorie deficit. Talk to a doctor or dietitian before trying to lose weight.",
            )
            goal == Goal.LOSE_FAT -> {
                val target = (maintenance - DEFICIT).coerceAtLeast(floor)
                EnergyPlan(
                    bmi, category, bmr.roundToInt(), maintenance, target - 100, target + 100, burnGoal(250), 250,
                    headline = "~$DEFICIT kcal/day deficit",
                    advice = "A daily deficit of about $DEFICIT kcal (eat less + move more) is roughly 0.5 kg / 1 lb a week, a pace people tend to keep off. Aim for 250+ min of activity a week.",
                    caution = "Don't go below $floor kcal a day without medical supervision.".takeIf { target == floor },
                )
            }
            goal == Goal.BUILD_MUSCLE -> EnergyPlan(
                bmi, category, bmr.roundToInt(), maintenance,
                (maintenance * (1 + SURPLUS_MIN)).roundToInt(), (maintenance * (1 + SURPLUS_MAX)).roundToInt(), burnGoal(150), 150,
                headline = "+10–20% surplus",
                advice = "Eat a small surplus above maintenance and aim to gain about 0.25–0.5% of body weight a week, with plenty of protein.",
                caution = "With a BMI of 30+, consider building muscle at maintenance instead of a surplus.".takeIf { category == BmiCategory.OBESITY },
            )
            goal == Goal.GET_STRONGER -> EnergyPlan(
                bmi, category, bmr.roundToInt(), maintenance, maintenance, (maintenance * 1.10).roundToInt(), burnGoal(150), 150,
                headline = "Maintenance to +10%",
                advice = "Strength gains come fastest when you're not under-eating. Eat at maintenance or slightly above.",
            )
            else -> EnergyPlan(
                bmi, category, bmr.roundToInt(), maintenance, maintenance - 100, maintenance + 100,
                burnGoal(if (goal == Goal.ENDURANCE) 200 else 150), if (goal == Goal.ENDURANCE) 200 else 150,
                headline = "Eat at maintenance",
                advice = "Match what you burn and keep moving: 150+ min of moderate activity and 2 strength days a week.",
            )
        }
    }
}
