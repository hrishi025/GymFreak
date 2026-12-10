package com.gymfreak.app.data.repo

import android.net.Uri
import androidx.room.withTransaction
import com.gymfreak.app.data.ImageStore
import com.gymfreak.app.data.db.AppDatabase
import com.gymfreak.app.data.db.DayWithExercises
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.PlanDayEntity
import com.gymfreak.app.data.db.PlanEntity
import com.gymfreak.app.data.db.PlanExerciseEntity
import com.gymfreak.app.data.db.OverrideMode
import com.gymfreak.app.data.db.ScheduleOverrideEntity
import com.gymfreak.app.data.db.SettingEntity
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.data.db.TrainingEntity
import com.gymfreak.app.data.seed.PlanTemplate
import com.gymfreak.app.data.seed.Seeder
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.domain.Schedule
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

class ExerciseRepository(private val db: AppDatabase, private val images: ImageStore) {
    private val dao = db.exerciseDao()

    fun observeAll() = dao.observeAll()
    fun observe(id: String) = dao.observe(id)
    suspend fun get(id: String) = dao.get(id)

    suspend fun save(exercise: ExerciseEntity): String {
        val item = if (exercise.id.isBlank()) exercise.copy(id = "custom_${UUID.randomUUID()}", isCustom = true) else exercise
        dao.upsert(item)
        return item.id
    }

    suspend fun setUserImage(id: String, uri: Uri?) {
        val current = dao.get(id) ?: return
        val stored = uri?.let { images.import(it) }
        images.delete(current.userImage)
        dao.upsert(current.copy(userImage = stored))
    }

    /** Custom exercises are deleted; built-ins are hidden (archived) so the bundled library is not re-added. */
    suspend fun delete(exercise: ExerciseEntity) = db.withTransaction {
        images.delete(exercise.userImage)
        if (exercise.isCustom) dao.delete(exercise)
        else {
            db.planDao().deletePlanExercisesFor(exercise.id)
            dao.upsert(exercise.copy(isArchived = true, userImage = null))
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PlanRepository(private val db: AppDatabase) {
    private val dao = db.planDao()

    fun observePlans() = dao.observePlans()
    fun observeActivePlan() = dao.observeActivePlan()
    fun observeActiveDays(): Flow<List<DayWithExercises>> =
        dao.observeActivePlan().flatMapLatest { plan -> plan?.let { dao.observeDays(it.id) } ?: flowOf(emptyList()) }
    fun observeDay(dayId: Long) = dao.observeDay(dayId)

    /** This week's schedule with date-specific swaps applied. */
    fun observeWeek(): Flow<WeekSchedule> {
        val weekStart = ProgramCalendar.currentWeekStart()
        return combine(dao.observeActivePlan(), observeActiveDays(), db.gamificationDao().observeOverrides(weekStart, weekStart + 6)) { plan, days, overrides ->
            WeekSchedule.build(plan, days, overrides, weekStart)
        }
    }

    /** Train [chosenDayId] today (null = rest). SWAP_WEEK also moves today's workout to the chosen day's weekday. */
    suspend fun swapToday(chosenDayId: Long?, mode: OverrideMode) = db.withTransaction {
        val plan = dao.getActivePlan() ?: return@withTransaction
        val today = ProgramCalendar.todayEpochDay()
        clearSwaps(today)
        val scheduled = WeekSchedule.scheduledByDow(dao.getDays(plan.id))
        Schedule.swap(today, plan.id, scheduled, emptyList(), chosenDayId, mode).forEach { db.gamificationDao().upsertOverride(it) }
    }

    /** Back to the plan for today (and the day it was swapped with this week). */
    suspend fun resetToday() = db.withTransaction { clearSwaps(ProgramCalendar.todayEpochDay()) }

    private suspend fun clearSwaps(today: Long) {
        val weekStart = ProgramCalendar.weekStart(java.time.LocalDate.ofEpochDay(today))
        val overrides = db.gamificationDao().observeOverrides(weekStart, weekStart + 6).first()
        val todays = overrides.firstOrNull { it.epochDay == today }
        db.gamificationDao().deleteOverride(today)
        if (todays?.mode == OverrideMode.SWAP_WEEK) {
            overrides.filter { it.mode == OverrideMode.SWAP_WEEK && it.epochDay > today }.forEach { db.gamificationDao().deleteOverride(it.epochDay) }
        }
    }

    suspend fun updatePlan(plan: PlanEntity) = dao.updatePlan(plan)
    suspend fun setActive(planId: Long) = dao.setActive(planId)
    suspend fun restartProgram(plan: PlanEntity) = dao.updatePlan(plan.copy(startEpochDay = ProgramCalendar.currentWeekStart()))

    suspend fun createFromTemplate(template: PlanTemplate, name: String, activate: Boolean = true) =
        Seeder.createPlanFromTemplate(db, template, activate = activate, name = name)

    /** Adds (or removes, when negative) weeks to the program length. */
    suspend fun extend(plan: PlanEntity, weeks: Int) = dao.updatePlan(plan.copy(totalWeeks = (plan.totalWeeks + weeks).coerceIn(1, 52)))

    /** Blank plan: seven rest days the user fills by assigning trainings. */
    suspend fun createBlank(name: String, weeks: Int): Long = db.withTransaction {
        val planId = dao.insertPlan(PlanEntity(name = name.trim().ifBlank { "My plan" }, totalWeeks = weeks.coerceIn(1, 52), startEpochDay = ProgramCalendar.currentWeekStart()))
        (1..7).forEach { dow -> dao.insertDay(PlanDayEntity(planId = planId, dayOfWeek = dow, title = REST, isRestDay = true)) }
        dao.setActive(planId)
        planId
    }

    /**
     * Copies the weekly schedule. With [independent] every training is copied too, so editing the copy never changes
     * the original plan; otherwise the copy keeps pointing at the same (shared) trainings.
     */
    suspend fun duplicate(plan: PlanEntity, name: String, independent: Boolean = false, activate: Boolean = true): Long = db.withTransaction {
        val newId = dao.insertPlan(plan.copy(id = 0, name = name, isActive = false, createdAt = System.currentTimeMillis()))
        val copies = mutableMapOf<Long, Long>()
        dao.getDays(plan.id).forEach { d ->
            val trainingId = d.day.trainingId?.let { id -> if (independent) copies.getOrPut(id) { copyTraining(id, null) ?: id } else id }
            dao.insertDay(d.day.copy(id = 0, planId = newId, trainingId = trainingId))
        }
        if (activate) dao.setActive(newId)
        newId
    }

    /** Gives one weekday its own copy of its training, so edits there don't affect other days or plans. */
    suspend fun makeDayUnique(planId: Long, dayOfWeek: Int): Long? = db.withTransaction {
        val day = dao.dayFor(planId, dayOfWeek) ?: return@withTransaction null
        val source = day.trainingId ?: return@withTransaction null
        val copy = copyTraining(source, null) ?: return@withTransaction null
        dao.updateDay(day.copy(trainingId = copy))
        copy
    }

    /** Swaps two weekdays of a plan (training, title, notes and rest flag). */
    suspend fun swapDays(planId: Long, a: Int, b: Int) = db.withTransaction {
        if (a == b) return@withTransaction
        suspend fun row(dow: Int) = dao.dayFor(planId, dow)
            ?: PlanDayEntity(planId = planId, dayOfWeek = dow, title = REST, isRestDay = true).let { it.copy(id = dao.insertDay(it)) }
        val x = row(a)
        val y = row(b)
        dao.updateDays(
            listOf(
                x.copy(title = y.title, notes = y.notes, isRestDay = y.isRestDay, trainingId = y.trainingId),
                y.copy(title = x.title, notes = x.notes, isRestDay = x.isRestDay, trainingId = x.trainingId),
            )
        )
    }

    private suspend fun copyTraining(id: Long, name: String?): Long? {
        val source = dao.getTraining(id) ?: return null
        val newId = dao.insertTraining(source.training.copy(id = 0, name = name ?: source.training.name, createdAt = System.currentTimeMillis()))
        dao.insertPlanExercises(source.exercises.map { it.item.copy(id = 0, trainingId = newId) })
        return newId
    }

    suspend fun deletePlan(plan: PlanEntity) = db.withTransaction {
        dao.deletePlan(plan)
        if (plan.isActive) dao.allPlans().firstOrNull()?.let { dao.setActive(it.id) }
    }

    suspend fun updateDay(day: PlanDayEntity) = dao.updateDay(day)

    /** Puts [trainingId] on [dayOfWeek] of [planId] (null = rest). Missing weekday rows are created. */
    suspend fun assign(planId: Long, dayOfWeek: Int, trainingId: Long?) = db.withTransaction {
        val training = trainingId?.let { dao.getTraining(it)?.training }
        val existing = dao.dayFor(planId, dayOfWeek)
        val day = (existing ?: PlanDayEntity(planId = planId, dayOfWeek = dayOfWeek, title = REST)).copy(
            trainingId = training?.id,
            title = training?.name ?: REST,
            isRestDay = training == null,
        )
        if (existing == null) dao.insertDay(day) else dao.updateDay(day)
    }

    // ---- Trainings (reusable workouts) ----

    fun observeTrainings() = dao.observeTrainings()
    fun observeTraining(id: Long) = dao.observeTraining(id)
    fun observeAllDays() = dao.observeAllDays()

    suspend fun createTraining(name: String, notes: String = ""): Long =
        dao.insertTraining(TrainingEntity(name = name.trim().ifBlank { "New training" }, notes = notes.trim()))

    /** Renames everywhere: weekday titles mirror the training name. */
    suspend fun updateTraining(training: TrainingEntity) = db.withTransaction {
        val clean = training.copy(name = training.name.trim().ifBlank { "Training" }, notes = training.notes.trim())
        dao.updateTraining(clean)
        dao.updateDays(dao.daysUsing(clean.id).map { it.copy(title = clean.name, isRestDay = false) })
    }

    suspend fun duplicateTraining(id: Long): Long? = db.withTransaction {
        val source = dao.getTraining(id) ?: return@withTransaction null
        val newId = dao.insertTraining(source.training.copy(id = 0, name = "${source.training.name} (copy)", createdAt = System.currentTimeMillis()))
        dao.insertPlanExercises(source.exercises.map { it.item.copy(id = 0, trainingId = newId) })
        newId
    }

    /** Days that used it become rest days; logged workouts are untouched. */
    suspend fun deleteTraining(training: TrainingEntity) = db.withTransaction {
        val days = dao.daysUsing(training.id)
        dao.deleteTraining(training)
        dao.updateDays(days.map { it.copy(trainingId = null, title = REST, isRestDay = true) })
    }

    suspend fun addExercise(trainingId: Long, exercise: ExerciseEntity, defaultRest: Int) {
        val timed = exercise.trackingType == TrackingType.DURATION
        dao.insertPlanExercise(
            PlanExerciseEntity(
                trainingId = trainingId,
                exerciseId = exercise.id,
                position = dao.nextPosition(trainingId),
                targets = if (timed) listOf(60) else listOf(12, 12, 12),
                restSeconds = if (timed) 0 else defaultRest,
            )
        )
    }

    suspend fun updatePlanExercise(item: PlanExerciseEntity) = dao.updatePlanExercise(item)
    suspend fun removePlanExercise(item: PlanExerciseEntity) = dao.deletePlanExercise(item)

    suspend fun reorder(items: List<PlanExerciseEntity>) =
        dao.updatePlanExercises(items.mapIndexed { i, it -> it.copy(position = i) })

    private companion object { const val REST = "Rest" }
}

/** One date of the current week: what the plan says and what the user will actually train. */
data class PlannedSlot(val epochDay: Long, val dayOfWeek: Int, val day: DayWithExercises?, val scheduled: DayWithExercises?, val swapped: Boolean) {
    val isTraining get() = day != null && !day.day.isRestDay && day.exercises.isNotEmpty()
}

data class WeekSchedule(val plan: PlanEntity?, val days: List<DayWithExercises>, val slots: List<PlannedSlot>) {
    val today get() = slots.firstOrNull { it.epochDay == ProgramCalendar.todayEpochDay() }
    val trainingDays get() = days.count { it.day.trainingId != null || (!it.day.isRestDay && it.exercises.isNotEmpty()) }

    companion object {
        fun scheduledByDow(days: List<DayWithExercises>): Map<Int, Long?> =
            (1..7).associateWith { dow -> days.firstOrNull { it.day.dayOfWeek == dow && (it.day.trainingId != null || (!it.day.isRestDay && it.exercises.isNotEmpty())) }?.day?.id }

        fun build(plan: PlanEntity?, days: List<DayWithExercises>, overrides: List<ScheduleOverrideEntity>, weekStart: Long): WeekSchedule {
            if (plan == null) return WeekSchedule(null, days, emptyList())
            val scheduled = scheduledByDow(days)
            val byId = days.associateBy { it.day.id }
            val slots = (0 until 7).map { i ->
                val date = weekStart + i
                val r = Schedule.resolve(date, plan.id, scheduled, overrides)
                val planDay = days.firstOrNull { it.day.dayOfWeek == i + 1 }
                PlannedSlot(date, i + 1, r.dayId?.let(byId::get) ?: if (r.override == null) planDay else null, planDay, r.isSwapped)
            }
            return WeekSchedule(plan, days, slots)
        }
    }
}

data class AppSettings(
    val defaultRestSeconds: Int = 90,
    val vibrateOnRestEnd: Boolean = true,
    val keepScreenOn: Boolean = true,
    /** Stream animated exercise guides (needs internet the first time each one is viewed). */
    val animatedGuides: Boolean = true,
    /** "SYSTEM" | "LIGHT" | "DARK" */
    val themeMode: String = "LIGHT",
    /** Accent colour name (see AccentColor). */
    val accent: String = "ORANGE",
    /** Workouts per week to aim for; 0 = automatic (training days in the active plan). */
    val weeklyTarget: Int = 0,
    /** Notification + alarm when rest is over, also with the screen off. */
    val restAlerts: Boolean = true,
    /** The first-launch "getting started" flow has been completed (or skipped by an existing profile). */
    val onboardingDone: Boolean = false,
)

class SettingsRepository(private val db: AppDatabase) {
    private val dao = db.settingsDao()

    val settings: Flow<AppSettings> = dao.observeAll().map { list ->
        val m = list.associate { it.key to it.value }
        AppSettings(
            defaultRestSeconds = m[REST]?.toIntOrNull() ?: 90,
            vibrateOnRestEnd = m[VIBRATE]?.toBooleanStrictOrNull() ?: true,
            keepScreenOn = m[SCREEN_ON]?.toBooleanStrictOrNull() ?: true,
            animatedGuides = m[GUIDES]?.toBooleanStrictOrNull() ?: true,
            weeklyTarget = m[WEEKLY_TARGET]?.toIntOrNull()?.coerceIn(0, 7) ?: 0,
            restAlerts = m[REST_ALERTS]?.toBooleanStrictOrNull() ?: true,
            onboardingDone = m[ONBOARDING_DONE]?.toBooleanStrictOrNull() ?: false,
            accent = m[ACCENT]?.takeIf { it.isNotBlank() } ?: "ORANGE",
            themeMode = when (m[THEME]) {
                null, "SYSTEM" -> "LIGHT" // SYSTEM was the old default; Sandow's main reference is light mode.
                "FOLLOW_SYSTEM" -> "SYSTEM"
                else -> m[THEME] ?: "LIGHT"
            },
        )
    }

    suspend fun setDefaultRest(seconds: Int) = dao.put(SettingEntity(REST, seconds.toString()))
    suspend fun setVibrate(on: Boolean) = dao.put(SettingEntity(VIBRATE, on.toString()))
    suspend fun setKeepScreenOn(on: Boolean) = dao.put(SettingEntity(SCREEN_ON, on.toString()))
    suspend fun setAnimatedGuides(on: Boolean) = dao.put(SettingEntity(GUIDES, on.toString()))
    suspend fun setWeeklyTarget(target: Int) = dao.put(SettingEntity(WEEKLY_TARGET, target.coerceIn(0, 7).toString()))
    suspend fun setRestAlerts(on: Boolean) = dao.put(SettingEntity(REST_ALERTS, on.toString()))
    suspend fun setAccent(accent: String) = dao.put(SettingEntity(ACCENT, accent))
    suspend fun setOnboardingDone(done: Boolean = true) = dao.put(SettingEntity(ONBOARDING_DONE, done.toString()))
    suspend fun setThemeMode(mode: String) =
        dao.put(SettingEntity(THEME, if (mode == "SYSTEM") "FOLLOW_SYSTEM" else mode))

    private companion object {
        const val REST = "default_rest_seconds"
        const val VIBRATE = "vibrate_on_rest_end"
        const val SCREEN_ON = "keep_screen_on"
        const val GUIDES = "animated_guides"
        const val THEME = "theme_mode"
        const val ACCENT = "accent_color"
        const val WEEKLY_TARGET = "weekly_target"
        const val REST_ALERTS = "rest_alerts"
        const val ONBOARDING_DONE = "onboarding_done"
    }
}
