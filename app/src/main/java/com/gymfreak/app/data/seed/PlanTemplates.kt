package com.gymfreak.app.data.seed

/**
 * Built-in program templates. Add new programs to [PlanTemplates.all] and they
 * become available from the "New plan" dialog.
 */
data class PlanTemplate(
    val id: String,
    val name: String,
    val description: String,
    val totalWeeks: Int,
    val days: List<DayTemplate>,
)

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

    val blank = PlanTemplate(
        id = "blank",
        name = "My Plan",
        description = "",
        totalWeeks = 6,
        days = (1..7).map { DayTemplate(it, "Rest", isRestDay = true) },
    )

    val all = listOf(foundation, blank)
}
