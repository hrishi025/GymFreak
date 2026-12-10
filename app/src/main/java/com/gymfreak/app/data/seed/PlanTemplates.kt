package com.gymfreak.app.data.seed

import com.gymfreak.app.data.repo.Goal

/** A published source a program or recommendation is based on. */
data class Reference(val title: String, val url: String)

/**
 * Built-in program templates. Add new programs to [PlanTemplates.all] and they
 * become available from the program library.
 */
data class PlanTemplate(
    val id: String,
    val name: String,
    val description: String,
    val totalWeeks: Int,
    val days: List<DayTemplate>,
    /** Goals this program suits; the first matching program in [PlanTemplates.all] is the default recommendation. */
    val goals: Set<Goal> = emptySet(),
    val level: String = "Beginner",
    val references: List<Reference> = emptyList(),
) {
    val trainingDays get() = days.count { !it.isRestDay && it.items.isNotEmpty() }
}

data class DayTemplate(
    val dayOfWeek: Int,
    val title: String,
    val notes: String = "",
    val isRestDay: Boolean = false,
    val items: List<ItemTemplate> = emptyList(),
)

data class ItemTemplate(
    val exerciseId: String,
    /** Reps per set, or seconds per set for timed exercises. */
    val targets: List<Int>,
    val targetWeightKg: Double? = null,
    val perSide: Boolean = false,
    val restSeconds: Int = 90,
    val notes: String = "",
)

private fun sets(sets: Int, reps: Int) = List(sets) { reps }
private fun minutes(m: Int) = listOf(m * 60)
private val pyramid = listOf(15, 12, 10)

object PlanTemplates {
    val foundation = PlanTemplate(
        id = "foundation_6w",
        name = "6 Week Foundation",
        description = "Beginner-friendly 5-day split to build strength, form and consistency.",
        totalWeeks = 6,
        goals = setOf(Goal.STAY_FIT, Goal.BUILD_MUSCLE),
        days = listOf(
            DayTemplate(
                1, "Chest & Triceps",
                items = listOf(
                    ItemTemplate("knee_push_up", sets(5, 3), restSeconds = 60),
                    ItemTemplate("dumbbell_bench_press", sets(3, 12)),
                    ItemTemplate("incline_dumbbell_flyes", sets(3, 12)),
                    ItemTemplate("chest_press_machine", sets(3, 12)),
                    ItemTemplate("tricep_rope_pushdown", sets(3, 10), restSeconds = 60),
                    ItemTemplate("overhead_triceps_extension", sets(3, 10), restSeconds = 60),
                ),
            ),
            DayTemplate(
                2, "Back & Biceps",
                items = listOf(
                    ItemTemplate("assisted_pull_up", sets(3, 10)),
                    ItemTemplate("lat_pulldown", pyramid, notes = "Start with the lowest comfortable weight, progress gradually."),
                    ItemTemplate("seated_close_grip_row", pyramid),
                    ItemTemplate("single_arm_dumbbell_row", pyramid, perSide = true),
                ),
            ),
            DayTemplate(
                3, "Shoulders + Cardio", notes = "Warm-up first.",
                items = listOf(
                    ItemTemplate("shoulder_press_machine", sets(3, 10)),
                    ItemTemplate("dumbbell_lateral_raise", sets(3, 10), targetWeightKg = 2.5, restSeconds = 60),
                    ItemTemplate("dumbbell_front_raise", sets(3, 10), restSeconds = 60),
                    ItemTemplate("shrugs", sets(3, 10), restSeconds = 60),
                    ItemTemplate("elliptical", minutes(20), restSeconds = 0, notes = "20 mins on any cardio machine you enjoy."),
                ),
            ),
            DayTemplate(
                4, "Legs", notes = "3 sets each exercise, controlled movement. Rep range: 15, 12, 10.",
                items = listOf(
                    ItemTemplate("bodyweight_squat", pyramid),
                    ItemTemplate("dumbbell_squat", pyramid),
                    ItemTemplate("leg_extension", pyramid),
                    ItemTemplate("leg_curl", pyramid),
                    ItemTemplate("standing_calf_raise", pyramid, restSeconds = 60, notes = "Standing or seated."),
                ),
            ),
            DayTemplate(
                5, "Active Recovery", notes = "Light to moderate cardio, then core conditioning / mobility work.",
                items = listOf(
                    ItemTemplate("treadmill_walk", minutes(25), restSeconds = 0, notes = "Light to moderate pace."),
                    ItemTemplate("plank", sets(3, 30), restSeconds = 45),
                    ItemTemplate("dead_bug", sets(3, 10), restSeconds = 45),
                    ItemTemplate("cat_cow", minutes(1), restSeconds = 0),
                    ItemTemplate("hip_flexor_stretch", minutes(1), perSide = true, restSeconds = 0),
                    ItemTemplate("childs_pose", minutes(1), restSeconds = 0),
                ),
            ),
            DayTemplate(6, "Rest", isRestDay = true),
            DayTemplate(7, "Rest", isRestDay = true),
        ),
    )

    private val fitnessWiki = Reference("r/Fitness Wiki · Recommended routines", "https://thefitness.wiki/routines/strength-training-muscle-building/")
    private val cdcAdults = Reference("CDC · Physical activity guidelines for adults", "https://www.cdc.gov/physical-activity-basics/guidelines/adults.html")
    private val pag = Reference("Physical Activity Guidelines for Americans, 2nd ed.", "https://www.cdc.gov/physical-activity/media/pdfs/Physical_Activity_Guidelines_2nd_edition.pdf")

    /** r/Fitness "training wheels" barbell routine: A/B alternated Mon/Wed/Fri, 3×5 with the last set AMRAP. */
    val basicBeginner = PlanTemplate(
        id = "rfitness_basic_beginner",
        name = "r/Fitness Basic Beginner",
        description = "3 days a week, 5 barbell lifts. Workout A and B alternate (A-B-A, then B-A-B). Last set of each lift is as many reps as possible; add 2.5 kg upper / 5 kg lower each session. Run it for up to 3 months.",
        totalWeeks = 12,
        goals = setOf(Goal.GET_STRONGER, Goal.BUILD_MUSCLE),
        references = listOf(
            Reference("r/Fitness Basic Beginner Routine (The Fitness Wiki)", "https://thefitness.wiki/routines/r-fitness-basic-beginner-routine/"),
            fitnessWiki,
        ),
        days = week(
            DayTemplate(1, "Workout A", notes = "3×5+, rest 2–3 min between sets.", items = listOf(
                ItemTemplate("bent_over_barbell_row", sets(3, 5), restSeconds = 150, notes = "Last set AMRAP."),
                ItemTemplate("barbell_bench_press", sets(3, 5), restSeconds = 150, notes = "Last set AMRAP."),
                ItemTemplate("barbell_squat", sets(3, 5), restSeconds = 180, notes = "Last set AMRAP."),
            )),
            DayTemplate(3, "Workout B", notes = "3×5+, rest 2–3 min between sets.", items = listOf(
                ItemTemplate("pull_up", sets(3, 5), restSeconds = 150, notes = "Use assistance or negatives if needed. Last set AMRAP."),
                ItemTemplate("dumbbell_shoulder_press", sets(3, 5), restSeconds = 150, notes = "Barbell overhead press if available. Last set AMRAP."),
                ItemTemplate("deadlift", sets(3, 5), restSeconds = 180, notes = "Last set AMRAP."),
            )),
            DayTemplate(5, "Workout A", notes = "Next week starts with Workout B.", items = listOf(
                ItemTemplate("bent_over_barbell_row", sets(3, 5), restSeconds = 150, notes = "Last set AMRAP."),
                ItemTemplate("barbell_bench_press", sets(3, 5), restSeconds = 150, notes = "Last set AMRAP."),
                ItemTemplate("barbell_squat", sets(3, 5), restSeconds = 180, notes = "Last set AMRAP."),
            )),
        ),
    )

    /** GZCLP (Cody LeFever): T1 heavy 5×3+, T2 3×10, T3 3×15+. */
    val gzclp = PlanTemplate(
        id = "gzclp",
        name = "GZCLP",
        description = "Linear progression with tiers: T1 heavy compound (5×3+), T2 lighter compound (3×10), T3 accessory (3×15+). Four workouts rotate across 3 days a week, so Day 4 comes round next Monday.",
        totalWeeks = 12,
        goals = setOf(Goal.GET_STRONGER),
        references = listOf(Reference("GZCLP (The Fitness Wiki)", "https://thefitness.wiki/routines/gzclp/"), fitnessWiki),
        days = week(
            DayTemplate(1, "GZCLP Day 1", items = listOf(
                ItemTemplate("barbell_squat", sets(5, 3), restSeconds = 180, notes = "T1 · last set AMRAP."),
                ItemTemplate("barbell_bench_press", sets(3, 10), restSeconds = 120, notes = "T2"),
                ItemTemplate("lat_pulldown", sets(3, 15), restSeconds = 75, notes = "T3 · last set AMRAP."),
            )),
            DayTemplate(3, "GZCLP Day 2", items = listOf(
                ItemTemplate("dumbbell_shoulder_press", sets(5, 3), restSeconds = 180, notes = "T1 overhead press · last set AMRAP."),
                ItemTemplate("deadlift", sets(3, 10), restSeconds = 120, notes = "T2"),
                ItemTemplate("single_arm_dumbbell_row", sets(3, 15), perSide = true, restSeconds = 75, notes = "T3 · last set AMRAP."),
            )),
            DayTemplate(5, "GZCLP Day 3", notes = "Day 4 (T1 deadlift, T2 overhead press, T3 dumbbell row) follows next session.", items = listOf(
                ItemTemplate("barbell_bench_press", sets(5, 3), restSeconds = 180, notes = "T1 · last set AMRAP."),
                ItemTemplate("barbell_squat", sets(3, 10), restSeconds = 120, notes = "T2"),
                ItemTemplate("lat_pulldown", sets(3, 15), restSeconds = 75, notes = "T3 · last set AMRAP."),
            )),
        ),
    )

    /** u/Metallicadpa's beginner Push/Pull/Legs, 6 days a week. */
    val redditPpl = PlanTemplate(
        id = "reddit_ppl",
        name = "Reddit PPL (6-day)",
        description = "Push / Pull / Legs twice a week. Main lift first with linear progression (last set AMRAP), then hypertrophy accessories in the 8–12 / 15–20 rep range. Great for building muscle as a motivated beginner.",
        totalWeeks = 12,
        goals = setOf(Goal.BUILD_MUSCLE),
        references = listOf(
            Reference("A Linear Progression Based PPL Program for Beginners (u/Metallicadpa)", "https://thefitness.wiki/reddit-archive/a-linear-progression-based-ppl-program-for-beginners/"),
            fitnessWiki,
        ),
        days = week(
            DayTemplate(1, "Pull (Deadlift)", items = pullDay("deadlift", listOf(5))),
            DayTemplate(2, "Push (Bench)", items = pushDay("barbell_bench_press", "dumbbell_shoulder_press")),
            DayTemplate(3, "Legs", items = legDay()),
            DayTemplate(4, "Pull (Row)", items = pullDay("bent_over_barbell_row", sets(5, 5))),
            DayTemplate(5, "Push (Press)", items = pushDay("dumbbell_shoulder_press", "barbell_bench_press")),
            DayTemplate(6, "Legs", items = legDay()),
            DayTemplate(7, "Rest", isRestDay = true),
        ),
    )

    /** Power Hypertrophy Upper Lower (Brandon Campbell, Muscle & Strength). */
    val phul = PlanTemplate(
        id = "phul",
        name = "PHUL (4-day)",
        description = "Two power days (heavy 3–5 reps) and two hypertrophy days (8–12 reps); every muscle twice a week. Intermediate, 45–60 min sessions.",
        totalWeeks = 12,
        level = "Intermediate",
        goals = setOf(Goal.BUILD_MUSCLE, Goal.GET_STRONGER),
        references = listOf(
            Reference("Power Hypertrophy Upper Lower (Muscle & Strength)", "https://www.muscleandstrength.com/workouts/phul-workout"),
            Reference("PHUL workout routine guide (StrengthLog)", "https://www.strengthlog.com/phul-workout-routine/"),
        ),
        days = week(
            DayTemplate(1, "Upper Power", items = listOf(
                ItemTemplate("barbell_bench_press", sets(4, 5), restSeconds = 180),
                ItemTemplate("incline_dumbbell_press", sets(3, 8), restSeconds = 120),
                ItemTemplate("bent_over_barbell_row", sets(4, 5), restSeconds = 180),
                ItemTemplate("lat_pulldown", sets(3, 8), restSeconds = 120),
                ItemTemplate("dumbbell_shoulder_press", sets(3, 6), restSeconds = 120),
                ItemTemplate("barbell_curl", sets(3, 8), restSeconds = 75),
                ItemTemplate("skull_crusher", sets(3, 8), restSeconds = 75),
            )),
            DayTemplate(2, "Lower Power", items = listOf(
                ItemTemplate("barbell_squat", sets(4, 5), restSeconds = 180),
                ItemTemplate("deadlift", sets(4, 5), restSeconds = 180),
                ItemTemplate("leg_press", sets(4, 12), restSeconds = 120),
                ItemTemplate("leg_curl", sets(3, 8), restSeconds = 90),
                ItemTemplate("standing_calf_raise", sets(4, 8), restSeconds = 60),
            )),
            DayTemplate(4, "Upper Hypertrophy", items = listOf(
                ItemTemplate("incline_dumbbell_press", sets(4, 10), restSeconds = 90),
                ItemTemplate("dumbbell_flyes", sets(3, 12), restSeconds = 75),
                ItemTemplate("seated_close_grip_row", sets(4, 10), restSeconds = 90),
                ItemTemplate("single_arm_dumbbell_row", sets(3, 10), perSide = true, restSeconds = 75),
                ItemTemplate("dumbbell_lateral_raise", sets(4, 12), restSeconds = 60),
                ItemTemplate("incline_dumbbell_curl", sets(3, 10), restSeconds = 60),
                ItemTemplate("tricep_rope_pushdown", sets(3, 12), restSeconds = 60),
            )),
            DayTemplate(5, "Lower Hypertrophy", items = listOf(
                ItemTemplate("dumbbell_squat", sets(4, 10), restSeconds = 120),
                ItemTemplate("dumbbell_lunges", sets(3, 10), perSide = true, restSeconds = 90),
                ItemTemplate("leg_extension", sets(3, 15), restSeconds = 75),
                ItemTemplate("leg_curl", sets(3, 15), restSeconds = 75),
                ItemTemplate("seated_calf_raise", sets(4, 12), restSeconds = 60),
            )),
        ),
    )

    /** Strength 3×/week to keep muscle, plus enough cardio to reach the ACSM weight-loss range (>250 min/week). */
    val fatLoss = PlanTemplate(
        id = "fat_loss_strength_cardio",
        name = "Fat Loss: Strength + Cardio",
        description = "3 full-body strength days to keep muscle while in a calorie deficit, plus brisk cardio for about 250–300 min of activity a week, the range linked to meaningful weight loss. Pair it with the daily calorie target on Today.",
        totalWeeks = 8,
        goals = setOf(Goal.LOSE_FAT),
        references = listOf(
            Reference("ACSM Position Stand: physical activity for weight loss (Donnelly et al., 2009)", "https://pubmed.ncbi.nlm.nih.gov/19127177/"),
            Reference("CDC · Steps for losing weight", "https://www.cdc.gov/healthy-weight-growth/losing-weight/index.html"),
            cdcAdults,
        ),
        days = week(
            DayTemplate(1, "Full Body A + Cardio", items = listOf(
                ItemTemplate("dumbbell_squat", sets(3, 12)),
                ItemTemplate("dumbbell_bench_press", sets(3, 12)),
                ItemTemplate("lat_pulldown", sets(3, 12)),
                ItemTemplate("hip_thrust", sets(3, 12)),
                ItemTemplate("plank", sets(3, 40), restSeconds = 45),
                ItemTemplate("stationary_bike", minutes(20), restSeconds = 0, notes = "Moderate pace: you can talk but not sing."),
            )),
            DayTemplate(2, "Brisk Cardio", items = listOf(
                ItemTemplate("treadmill_walk", minutes(40), restSeconds = 0, notes = "Brisk walk or incline walk (3.5–4 mph)."),
            )),
            DayTemplate(3, "Full Body B + Cardio", items = listOf(
                ItemTemplate("romanian_deadlift", sets(3, 10)),
                ItemTemplate("dumbbell_shoulder_press", sets(3, 12)),
                ItemTemplate("seated_close_grip_row", sets(3, 12)),
                ItemTemplate("dumbbell_lunges", sets(3, 10), perSide = true),
                ItemTemplate("dead_bug", sets(3, 10), restSeconds = 45),
                ItemTemplate("rowing_machine", minutes(15), restSeconds = 0, notes = "Steady, moderate effort."),
            )),
            DayTemplate(4, "Intervals", items = listOf(
                ItemTemplate("elliptical", minutes(30), restSeconds = 0, notes = "Alternate 1 min hard / 2 min easy after a 5 min warm-up."),
            )),
            DayTemplate(5, "Full Body A + Cardio", items = listOf(
                ItemTemplate("leg_press", sets(3, 12)),
                ItemTemplate("incline_dumbbell_press", sets(3, 12)),
                ItemTemplate("single_arm_dumbbell_row", sets(3, 12), perSide = true),
                ItemTemplate("leg_curl", sets(3, 12)),
                ItemTemplate("mountain_climbers", sets(3, 20), restSeconds = 45),
                ItemTemplate("stair_climber", minutes(15), restSeconds = 0),
            )),
            DayTemplate(6, "Long Walk", items = listOf(
                ItemTemplate("treadmill_walk", minutes(50), restSeconds = 0, notes = "Or an outdoor walk / hike at a comfortable brisk pace."),
            )),
            DayTemplate(7, "Rest", isRestDay = true),
        ),
    )

    /** NHS Couch to 5K run days (week 1 shown) plus two short strength sessions. */
    val couchTo5k = PlanTemplate(
        id = "couch_to_5k",
        name = "Couch to 5K + Strength",
        description = "NHS Couch to 5K: 3 runs a week with a rest day between, building to 30 minutes of running over 9 weeks. Week 1 is 60 s jog / 90 s walk × 8; follow the NHS plan to lengthen the runs each week. Two short strength days keep legs and core resilient.",
        totalWeeks = 9,
        goals = setOf(Goal.ENDURANCE, Goal.LOSE_FAT),
        references = listOf(
            Reference("NHS · Couch to 5K running plan", "https://www.nhs.uk/better-health/get-active/get-running-with-couch-to-5k/couch-to-5k-running-plan/"),
            cdcAdults,
        ),
        days = week(
            DayTemplate(1, "Run 1", items = runDay()),
            DayTemplate(2, "Strength", items = enduranceStrength()),
            DayTemplate(3, "Run 2", items = runDay()),
            DayTemplate(5, "Run 3", items = runDay()),
            DayTemplate(6, "Strength + Mobility", items = enduranceStrength() + listOf(ItemTemplate("hamstring_stretch", minutes(1), perSide = true, restSeconds = 0))),
        ),
    )

    /** Meets the CDC adult guideline: 150 min moderate cardio + 2 full-body strength days. */
    val healthyAdult = PlanTemplate(
        id = "cdc_healthy_adult",
        name = "Healthy Adult (CDC)",
        description = "Built straight from the adult guidelines: 150 minutes of moderate cardio (3 × 30 min here plus an active weekend) and muscle-strengthening work for all major muscle groups on 2 days.",
        totalWeeks = 8,
        goals = setOf(Goal.STAY_FIT, Goal.ENDURANCE),
        references = listOf(cdcAdults, pag),
        days = week(
            DayTemplate(1, "Full Body Strength", items = listOf(
                ItemTemplate("dumbbell_squat", sets(2, 12)),
                ItemTemplate("push_up", sets(2, 10), restSeconds = 60),
                ItemTemplate("lat_pulldown", sets(2, 12)),
                ItemTemplate("dumbbell_shoulder_press", sets(2, 12)),
                ItemTemplate("hip_thrust", sets(2, 12)),
                ItemTemplate("plank", sets(2, 30), restSeconds = 45),
            )),
            DayTemplate(2, "Brisk Walk", items = listOf(ItemTemplate("treadmill_walk", minutes(30), restSeconds = 0, notes = "Brisk: breathing harder, can still talk."))),
            DayTemplate(3, "Bike", items = listOf(ItemTemplate("stationary_bike", minutes(30), restSeconds = 0))),
            DayTemplate(4, "Full Body Strength", items = listOf(
                ItemTemplate("leg_press", sets(2, 12)),
                ItemTemplate("dumbbell_bench_press", sets(2, 12)),
                ItemTemplate("seated_close_grip_row", sets(2, 12)),
                ItemTemplate("dumbbell_lunges", sets(2, 10), perSide = true),
                ItemTemplate("dumbbell_bicep_curl", sets(2, 12), restSeconds = 60),
                ItemTemplate("dead_bug", sets(2, 10), restSeconds = 45),
            )),
            DayTemplate(5, "Brisk Walk", items = listOf(ItemTemplate("treadmill_walk", minutes(30), restSeconds = 0))),
            DayTemplate(6, "Active Weekend", items = listOf(
                ItemTemplate("elliptical", minutes(30), restSeconds = 0, notes = "Or any sport, hike or bike ride you enjoy."),
                ItemTemplate("cat_cow", minutes(1), restSeconds = 0),
                ItemTemplate("hip_flexor_stretch", minutes(1), perSide = true, restSeconds = 0),
            )),
            DayTemplate(7, "Rest", isRestDay = true),
        ),
    )

    /** All seven weekdays; days not listed become rest days. */
    private fun week(vararg days: DayTemplate) = (1..7).map { dow -> days.firstOrNull { it.dayOfWeek == dow } ?: DayTemplate(dow, "Rest", isRestDay = true) }

    private fun pullDay(main: String, mainSets: List<Int>) = listOf(
        ItemTemplate(main, mainSets, restSeconds = 180, notes = "Main lift · last set AMRAP."),
        ItemTemplate("lat_pulldown", sets(3, 10), restSeconds = 90, notes = "8–12 reps."),
        ItemTemplate("seated_close_grip_row", sets(3, 10), restSeconds = 90, notes = "8–12 reps."),
        ItemTemplate("face_pull", sets(5, 15), restSeconds = 60, notes = "15–20 reps."),
        ItemTemplate("hammer_curl", sets(4, 10), restSeconds = 60, notes = "8–12 reps."),
        ItemTemplate("barbell_curl", sets(4, 10), restSeconds = 60, notes = "8–12 reps."),
    )

    private fun pushDay(main: String, secondary: String) = listOf(
        ItemTemplate(main, sets(5, 5), restSeconds = 180, notes = "Main lift: 4×5, then 1×5+ (AMRAP)."),
        ItemTemplate(secondary, sets(3, 10), restSeconds = 120, notes = "8–12 reps."),
        ItemTemplate("incline_dumbbell_press", sets(3, 10), restSeconds = 90, notes = "8–12 reps."),
        ItemTemplate("tricep_rope_pushdown", sets(3, 10), restSeconds = 60, notes = "Superset with lateral raises."),
        ItemTemplate("dumbbell_lateral_raise", sets(3, 15), restSeconds = 60, notes = "15–20 reps."),
        ItemTemplate("overhead_triceps_extension", sets(3, 10), restSeconds = 60, notes = "Superset with lateral raises."),
    )

    private fun legDay() = listOf(
        ItemTemplate("barbell_squat", sets(3, 5), restSeconds = 180, notes = "2×5, then 1×5+ (AMRAP)."),
        ItemTemplate("romanian_deadlift", sets(3, 10), restSeconds = 120, notes = "8–12 reps."),
        ItemTemplate("leg_press", sets(3, 10), restSeconds = 120, notes = "8–12 reps."),
        ItemTemplate("leg_curl", sets(3, 10), restSeconds = 75, notes = "8–12 reps."),
        ItemTemplate("standing_calf_raise", sets(5, 10), restSeconds = 60, notes = "8–12 reps."),
    )

    private fun runDay() = listOf(
        ItemTemplate("treadmill_walk", minutes(5), restSeconds = 0, notes = "Warm-up walk."),
        ItemTemplate("treadmill_jog", List(8) { 60 }, restSeconds = 90, notes = "Week 1: jog 60 s, walk 90 s between. Extend each week per the NHS plan."),
        ItemTemplate("treadmill_walk", minutes(5), restSeconds = 0, notes = "Cool-down walk, then stretch."),
    )

    private fun enduranceStrength() = listOf(
        ItemTemplate("bodyweight_squat", sets(3, 15), restSeconds = 60),
        ItemTemplate("dumbbell_lunges", sets(2, 10), perSide = true, restSeconds = 60),
        ItemTemplate("standing_calf_raise", sets(3, 15), restSeconds = 45),
        ItemTemplate("plank", sets(3, 30), restSeconds = 45),
        ItemTemplate("dead_bug", sets(2, 10), restSeconds = 45),
    )

    val blank = PlanTemplate(
        id = "blank",
        name = "My Plan",
        description = "",
        totalWeeks = 6,
        days = (1..7).map { DayTemplate(it, "Rest", isRestDay = true) },
    )

    val programs = listOf(redditPpl, gzclp, fatLoss, couchTo5k, healthyAdult, basicBeginner, phul, foundation)
    val all = programs + blank

    /** Programs suited to [goal], recommended one first. */
    fun forGoal(goal: Goal?): List<PlanTemplate> = if (goal == null) programs else programs.filter { goal in it.goals }

    fun recommended(goal: Goal?): PlanTemplate = forGoal(goal).firstOrNull() ?: foundation
}
