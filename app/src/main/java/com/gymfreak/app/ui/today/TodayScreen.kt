package com.gymfreak.app.ui.today

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import com.gymfreak.app.ui.components.dominantGroup
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.CheckInSource
import com.gymfreak.app.data.db.DayWithExercises
import com.gymfreak.app.data.db.OverrideMode
import com.gymfreak.app.data.db.PlanEntity
import com.gymfreak.app.data.db.PlanExerciseWithExercise
import com.gymfreak.app.data.db.SessionKind
import com.gymfreak.app.data.db.SessionEntity
import com.gymfreak.app.data.db.SetOrigin
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.data.repo.GamificationSummary
import com.gymfreak.app.data.repo.Profile
import com.gymfreak.app.data.repo.WeekSchedule
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.domain.formatTargets
import com.gymfreak.app.domain.formatWeight
import com.gymfreak.app.domain.plural
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.session.ExercisePickerSheet
import com.gymfreak.app.ui.session.WorkoutSwapSheet
import com.gymfreak.app.ui.components.EmojiBadge
import com.gymfreak.app.ui.components.EmptyState
import com.gymfreak.app.ui.components.ExerciseThumb
import com.gymfreak.app.ui.components.GlassButton
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.GlassIconButton
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.GradientCard
import com.gymfreak.app.ui.components.LocalDockPadding
import com.gymfreak.app.ui.components.ProgressRing
import com.gymfreak.app.ui.components.ActivityRings
import com.gymfreak.app.ui.components.entrance
import com.gymfreak.app.ui.components.MetricTile
import com.gymfreak.app.ui.components.SeeAllHeader
import com.gymfreak.app.ui.components.RingSpec
import com.gymfreak.app.data.health.DayHealth
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.components.Tag
import com.gymfreak.app.ui.components.brush
import com.gymfreak.app.ui.components.emoji
import com.gymfreak.app.ui.components.estimatedMinutes
import com.gymfreak.app.ui.components.greeting
import com.gymfreak.app.ui.components.isTraining
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.Pop
import com.gymfreak.app.ui.components.ArchShape
import com.gymfreak.app.ui.components.PillCta
import com.gymfreak.app.ui.components.ScallopButton
import com.gymfreak.app.ui.components.ScallopThumb
import com.gymfreak.app.ui.components.Starburst
import com.gymfreak.app.ui.components.StickerPill
import com.gymfreak.app.ui.components.EnergySheet
import com.gymfreak.app.ui.components.color as bmiColor
import com.gymfreak.app.ui.components.energyPlan
import com.gymfreak.app.ui.components.paceLabel
import com.gymfreak.app.ui.components.color as stratColor
import com.gymfreak.app.ui.components.estimatedKcal
import com.gymfreak.app.ui.components.color
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.style.TextAlign
import com.gymfreak.app.ui.theme.Tokens
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.format.TextStyle

data class TodayState(
    val loading: Boolean = true,
    val plan: PlanEntity? = null,
    val days: List<DayWithExercises> = emptyList(),
    val weekSchedule: WeekSchedule? = null,
    val activeSession: SessionEntity? = null,
    val gamification: GamificationSummary = GamificationSummary(),
    /** Days of the current week (1..7) that have a finished workout. */
    val doneThisWeek: Set<Int> = emptySet(),
    val totalWorkouts: Int = 0,
    val setsToday: Int = 0,
    val minutesToday: Int = 0,
    val health: DayHealth? = null,
    val steps7: List<Float> = emptyList(),
    /** Training volume (kg) per day for the last 30 days, oldest first. */
    val volume30: List<Double> = emptyList(),
    val finishedToday: List<com.gymfreak.app.data.db.SessionWithSets> = emptyList(),
    /** Finished workouts in the last 28 days, used to estimate the real activity level. */
    val recentSessions: Int = 0,
    val energy: com.gymfreak.app.domain.EnergyPlan? = null,
    /** Estimated workout calories burned today (finished sessions + the running one). */
    val kcalToday: Int = 0,
)

class TodayViewModel(private val c: AppContainer) : ViewModel() {
    private val today = ProgramCalendar.todayEpochDay()
    val exercises = c.exercises.observeAll().stateIn(this, emptyList())
    val recentIds = c.sessions.observeRecentExerciseIds().stateIn(this, emptyList())
    val profile = c.profile.profile.stateIn(this, Profile())
    private val activity = combine(
        c.sessions.observeCompletedSetsOn(today), c.sessions.observeSessionsOn(today), c.health.observeDays(today - 6),
    ) { sets, sessions, health ->
        Triple(sets, sessions.sumOf { (((it.finishedAt ?: System.currentTimeMillis()) - it.startedAt) / 60000).toInt() }, health)
    }
    private val base = combine(c.plans.observeWeek(), c.sessions.observeActive(), c.sessions.observeFinished(), c.gamification.observeSummary()) { week, active, finished, gamification ->
        TodayState(
            loading = false, plan = week.plan, days = week.days, weekSchedule = week,
            activeSession = active, gamification = gamification,
            doneThisWeek = gamification.trainedDays,
            totalWorkouts = finished.size,
            finishedToday = finished.filter { it.session.epochDay == today },
            recentSessions = finished.count { it.session.epochDay > today - 28 },
            volume30 = (29 downTo 0).map { back ->
                finished.filter { it.session.epochDay == today - back }
                    .sumOf { s -> s.sets.filter { it.completed }.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) } }
            },
        )
    }
    val state = combine(base, activity, c.profile.profile, c.exercises.observeAll()) { s, (sets, minutes, health), profile, all ->
        val byId = all.associateBy { it.id }
        val weight = profile.weightKg
        val activeKcal = s.activeSession?.takeIf { weight != null }?.let {
            com.gymfreak.app.domain.Energy.kcal(
                com.gymfreak.app.domain.Energy.MET_RESISTANCE, weight!!, ((System.currentTimeMillis() - it.startedAt) / 60000.0).coerceIn(0.0, 300.0),
            ).toInt()
        } ?: 0
        s.copy(
            setsToday = sets, minutesToday = minutes, health = health.firstOrNull { it.epochDay == today },
            steps7 = (6 downTo 0).map { back -> (health.firstOrNull { it.epochDay == today - back }?.steps ?: 0L).toFloat() },
            energy = profile.energyPlan(s.days.count { it.isTraining() }, s.recentSessions),
            kcalToday = if (weight == null) 0 else s.finishedToday.sumOf { it.estimatedKcal(weight, byId) } + activeKcal,
        )
    }
        .stateIn(this, TodayState())

    suspend fun checkIn() = c.gamification.checkIn(CheckInSource.MANUAL)
    suspend fun swapToday(dayId: Long?, mode: OverrideMode) = c.plans.swapToday(dayId, mode)
    suspend fun resetTodaySwap() = c.plans.resetToday()

    suspend fun start(day: DayWithExercises?): Long =
        c.sessions.start(state.value.plan, day, defaultRest = c.settings.settings.first().defaultRestSeconds)

    suspend fun startToday(): Long {
        val current = state.value
        val slot = current.weekSchedule?.today
        val day = slot?.day?.takeIf { it.isTraining() }
        val scheduledDayId = slot?.scheduled?.takeIf { it.isTraining() }?.day?.id
        val kind = when {
            slot?.swapped == true && day != null -> SessionKind.SWAPPED
            day != null -> SessionKind.PLANNED
            else -> SessionKind.QUICK
        }
        return c.sessions.start(
            plan = current.plan,
            day = day,
            kind = kind,
            scheduledDayId = scheduledDayId,
            defaultRest = c.settings.settings.first().defaultRestSeconds,
        )
    }

    suspend fun startExtra(exerciseIds: List<String>): Long? {
        val byId = exercises.value.associateBy { it.id }
        val selected = exerciseIds.distinct().mapNotNull(byId::get)
        if (selected.isEmpty()) return null
        val muscles = selected.map { it.muscleGroup.label }.distinct()
        val title = "Extra · " + muscles.take(2).joinToString(" & ").ifBlank { "Workout" }
        return c.sessions.start(
            plan = null,
            day = null,
            kind = SessionKind.EXTRA,
            title = title,
            extras = selected,
            defaultRest = c.settings.settings.first().defaultRestSeconds,
        )
    }
}

@Composable
fun TodayScreen(
    openSession: (Long) -> Unit,
    openHealth: () -> Unit,
    openStats: () -> Unit,
    openSettings: () -> Unit,
    openProfile: () -> Unit,
    openExercise: (String) -> Unit,
    openPlan: () -> Unit,
    openLibrary: () -> Unit,
) {
    val vm = appViewModel { c, _ -> TodayViewModel(c) }
    val state by vm.state.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val exercises by vm.exercises.collectAsStateWithLifecycle()
    val recentIds by vm.recentIds.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val todayDow = ProgramCalendar.today().dayOfWeek.value
    var selectedDow by rememberSaveable { mutableIntStateOf(todayDow) }
    var showExtraPicker by rememberSaveable { mutableStateOf(false) }
    var showSwapSheet by rememberSaveable { mutableStateOf(false) }
    var showEnergy by rememberSaveable { mutableStateOf(false) }
    val todaySlot = state.weekSchedule?.today
    val todayDay = todaySlot?.day
    val plan = state.plan
    val isToday = selectedDow == todayDow
    val selected = if (isToday) todayDay else state.days.firstOrNull { it.day.dayOfWeek == selectedDow }
    val active = state.activeSession
    val (hello, _) = greeting()
    val inset = Modifier.padding(horizontal = 20.dp)
    val start: (DayWithExercises?) -> Unit = { day ->
        if (active != null) openSession(active.id)
        else scope.launch { openSession(if (day == null || day.day.dayOfWeek == todayDow) vm.startToday() else vm.start(day)) }
    }
    val openExtra = { if (active != null) openSession(active.id) else showExtraPicker = true }

    LazyColumn(
        contentPadding = PaddingValues(bottom = LocalDockPadding.current + 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            GreetingHeader(
                hello = hello,
                name = profile.firstName,
                checkedIn = state.gamification.checkedInToday,
                modifier = inset,
                onCheckIn = { scope.launch { vm.checkIn() } },
                openProfile = openProfile,
                openSettings = openSettings,
            )
        }
        if (state.loading) return@LazyColumn
        if (plan == null) {
            item { NoPlanCard(inset, openPlan, onQuick = { start(null) }, hasActive = active != null) }
            item { CaloriesCard(state, profile.goal?.label, inset, onOpen = { showEnergy = true }, onSetup = openProfile) }
            item { ExtraWorkoutCard(prominent = false, modifier = inset, onClick = openExtra) }
            item { WeeklyGoalCard(state.gamification, inset, openStats) }
            item { com.gymfreak.app.ui.premium.AdBanner(inset) }
            return@LazyColumn
        }
        item { WeekStrip(state.days, todayDow, selectedDow, state.doneThisWeek, inset) { selectedDow = it } }

        val doneToday = isToday && todayDow in state.doneThisWeek && active == null
        val workout = selected?.takeIf { it.isTraining() }
        item {
            Row(inset.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when {
                        doneToday -> "Today's Summary"
                        isToday -> "Today's Workout"
                        else -> "${ProgramCalendar.dayName(selectedDow)}'s Workout"
                    },
                    style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                when {
                    doneToday -> StickerPill("✓ DONE", Pop.Lime, tilt = 2f, style = MaterialTheme.typography.labelMedium, horizontal = 12.dp)
                    isToday && active == null -> OutlinePill(if (todaySlot?.swapped == true) "Change ⇄" else "Swap ⇄") { showSwapSheet = true }
                }
            }
        }
        when {
            doneToday -> item { SummaryCard(todayDay?.day?.title ?: "Workout", state, inset) }
            workout == null -> item {
                RestCard(
                    isToday = isToday,
                    modifier = inset,
                    onTrainAnyway = { if (isToday && active == null) showSwapSheet = true else start(null) },
                )
            }
            else -> {
                item { WorkoutHero(workout, plan, inset) }
                item {
                    PillCta(
                        if (active != null) "Resume Workout" else "Start Workout",
                        { start(workout) },
                        inset.fillMaxWidth(),
                    )
                }
                item { GroupPreview(workout, inset, openExercise) }
            }
        }
        item { CaloriesCard(state, profile.goal?.label, inset, onOpen = { showEnergy = true }, onSetup = openProfile) }
        item { ExtraWorkoutCard(prominent = doneToday, modifier = inset, onClick = openExtra) }
        item { WeeklyGoalCard(state.gamification, inset, openStats) }
        item { com.gymfreak.app.ui.premium.AdBanner(inset) }
    }

    state.energy?.let { plan ->
        if (showEnergy) EnergySheet(plan, state.kcalToday, profile.goal?.label, com.gymfreak.app.ui.components.usesLoggedActivity(state.recentSessions)) { showEnergy = false }
    }

    if (showExtraPicker && active == null) {
        ExercisePickerSheet(
            title = "Log an extra workout",
            subtitle = "Choose a muscle group, then select the exercises you did.",
            all = exercises.sortedBy { it.name },
            recentIds = recentIds,
            inSession = emptySet(),
            initialMuscle = null,
            requireMuscle = true,
            confirmLabel = { n -> if (n == 0) "Start extra workout" else "Start with ${plural(n, "exercise")}" },
            onDismiss = { showExtraPicker = false },
            onConfirm = { ids ->
                scope.launch {
                    val sessionId = vm.startExtra(ids)
                    showExtraPicker = false
                    if (sessionId != null) openSession(sessionId)
                }
            },
        )
    }
    if (showSwapSheet && active == null && plan != null) {
        WorkoutSwapSheet(
            days = state.days,
            currentDayId = todayDay?.takeIf { it.isTraining() }?.day?.id,
            isSwapped = todaySlot?.swapped == true,
            onDismiss = { showSwapSheet = false },
            onPick = { dayId, mode ->
                scope.launch {
                    vm.swapToday(dayId, mode)
                    showSwapSheet = false
                }
            },
            onReset = {
                scope.launch {
                    vm.resetTodaySwap()
                    showSwapSheet = false
                }
            },
        )
    }
}

@Composable
private fun OutlinePill(text: String, onClick: () -> Unit) {
    Text(
        text, style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.clip(CircleShape).background(Brand.Glass).border(1.5.dp, Brand.Stroke, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 7.dp),
    )
}

@Composable
private fun GreetingHeader(
    hello: String,
    name: String,
    checkedIn: Boolean,
    modifier: Modifier,
    onCheckIn: () -> Unit,
    openProfile: () -> Unit,
    openSettings: () -> Unit,
) {
    Row(modifier.fillMaxWidth().statusBarsPadding().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(54.dp).clip(CircleShape).clickable(onClick = openProfile), contentAlignment = Alignment.Center) {
            Box(Modifier.size(54.dp).clip(ArchShape).background(Pop.Tangerine))
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Pop.Maroon).border(2.dp, Brand.Night, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(name.take(1).uppercase().ifEmpty { "🙂" }, style = MaterialTheme.typography.titleLarge, color = Pop.Cream)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("$hello!", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    (name.ifBlank { "Athlete" }) + " 👋", style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(8.dp))
                if (checkedIn) StickerPill("✓ Checked In", Pop.Lime, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
                else StickerPill(
                    "Check In +${com.gymfreak.app.domain.PointsRules.CHECK_IN} pts", Pop.Lime,
                    Modifier.clip(CircleShape).clickable(onClick = onCheckIn), tilt = -2f,
                    style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp,
                )
            }
        }
        ScallopButton(Icons.Rounded.Settings, "Settings", openSettings)
    }
}

@Composable
private fun WeekStrip(days: List<DayWithExercises>, today: Int, selected: Int, done: Set<Int>, modifier: Modifier, onSelect: (Int) -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (1..7).forEach { dow ->
            val day = days.firstOrNull { it.day.dayOfWeek == dow }
            val isSelected = dow == selected
            val shape = RoundedCornerShape(16.dp)
            Column(
                Modifier.weight(1f).height(54.dp).clip(shape)
                    .background(if (isSelected) Brand.Ember else Brand.Glass)
                    .border(1.5.dp, if (isSelected) Color.Transparent else Brand.Stroke, shape)
                    .clickable { onSelect(dow) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    ProgramCalendar.dayName(dow, TextStyle.SHORT).take(1),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold),
                    color = when {
                        isSelected -> Brand.OnEmber
                        dow == today -> Pop.Teal
                        else -> Brand.Text
                    },
                )
                Spacer(Modifier.height(5.dp))
                if (dow in done) Text("✓", style = MaterialTheme.typography.labelSmall, color = if (isSelected) Brand.OnEmber else Pop.Teal)
                else Box(Modifier.size(6.dp).clip(CircleShape).background(if (day?.isTraining() == true) Pop.Lime else Color.Transparent))
            }
        }
    }
}

@Composable
private fun NoPlanCard(modifier: Modifier, openPlan: () -> Unit, onQuick: () -> Unit, hasActive: Boolean) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Pop.Tangerine).padding(20.dp)) {
            StickerPill("ACTION NEEDED", Pop.Maroon, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
            Spacer(Modifier.height(8.dp))
            Text("No Active Plan", style = MaterialTheme.typography.headlineMedium, color = Pop.Maroon)
            Text(
                "Pick a weekly plan to activate your daily gym dashboard, or jump straight into a quick session.",
                style = MaterialTheme.typography.bodySmall, color = Pop.Maroon.copy(alpha = 0.8f), modifier = Modifier.padding(top = 4.dp),
            )
        }
        PillCta("Choose a Plan", openPlan, Modifier.fillMaxWidth())
        GlassButton(if (hasActive) "Resume workout" else "Quick workout", onQuick, Modifier.fillMaxWidth(), icon = Icons.Rounded.PlayArrow)
    }
}

@Composable
private fun RestCard(isToday: Boolean, modifier: Modifier, onTrainAnyway: () -> Unit) {
    GlassCard(modifier.fillMaxWidth(), contentPadding = 24.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            StickerPill("REST & RECOVERY", Pop.Lavender, tilt = -2f)
            Spacer(Modifier.height(12.dp))
            Text("NO TRAINING SCHEDULED", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Text(
                "Planned rest days keep your weekly streak safe. Feeling energetic anyway?",
                style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 18.dp),
            )
            PillCta(if (isToday) "Train Anyway (Pick Workout)" else "Start a Quick Workout", onTrainAnyway, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun WorkoutHero(day: DayWithExercises, plan: PlanEntity, modifier: Modifier) {
    val cover = day.sorted.firstOrNull()?.exercise
    val muscles = day.sorted.map { it.exercise.muscleGroup }.distinct().take(2).joinToString(" & ") { it.label }
    val sets = day.exercises.sumOf { it.item.targets.size }
    val week = ProgramCalendar.weekNumber(plan)
    Box(modifier.fillMaxWidth().height(250.dp), contentAlignment = Alignment.Center) {
        Starburst(Pop.Lime, Modifier.size(230.dp))
        Box(Modifier.size(width = 168.dp, height = 210.dp).clip(ArchShape).background(Pop.Maroon)) {
            if (cover != null) ExerciseThumb(cover, Modifier.fillMaxSize(), size = null, shape = ArchShape)
        }
        StickerPill(
            "🔥 ${plural(sets, "set")} · +${com.gymfreak.app.domain.PointsRules.WORKOUT + com.gymfreak.app.domain.PointsRules.ALL_PLANNED} pts",
            Pop.Pink, Modifier.align(Alignment.TopStart).padding(top = 10.dp), tilt = -6f,
        )
        StickerPill("⏱ ~${day.estimatedMinutes()} min", Pop.Tangerine, Modifier.align(Alignment.CenterEnd).padding(top = 10.dp), tilt = 3f)
        StickerPill(
            "💪 " + muscles.ifBlank { "Full body" }, Pop.Teal,
            Modifier.align(Alignment.BottomStart).padding(bottom = 14.dp, start = 4.dp), tilt = -5f,
        )
        if (week != null && week <= plan.totalWeeks) StickerPill(
            "WEEK $week/${plan.totalWeeks}", Brand.Ember, Modifier.align(Alignment.BottomEnd).padding(bottom = 30.dp), tilt = 4f,
            style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 4.dp,
        )
    }
}

@Composable
private fun GroupPreview(day: DayWithExercises, modifier: Modifier, openExercise: (String) -> Unit) {
    val groups = day.sorted.groupBy { it.exercise.muscleGroup }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(day.day.title.uppercase(), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(plural(day.exercises.size, "exercise"), style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
        }
        groups.entries.forEachIndexed { i, (group, items) ->
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Brand.Glass)
                    .border(1.5.dp, Brand.Stroke, MaterialTheme.shapes.medium)
                    .clickable { openExercise(items.first().exercise.id) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScallopThumb(items.first().exercise, 42.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("${i + 1}. ${group.label}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold))
                    Text(items.joinToString(" • ") { it.exercise.name }, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                StickerPill("${items.sumOf { it.item.targets.size }} sets", group.color, style = MaterialTheme.typography.labelSmall, horizontal = 8.dp, vertical = 2.dp)
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, state: TodayState, modifier: Modifier) {
    GlassCard(modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text("COMPLETED TRAINING", style = MaterialTheme.typography.labelSmall, color = Pop.Teal)
                Text(title.uppercase(), style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            StickerPill("+${state.gamification.todayPoints} PTS", Pop.Pink, tilt = -3f)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryStat("${state.minutesToday.coerceAtLeast(1)}m", "Duration", Modifier.weight(1f))
            SummaryStat("${state.setsToday}", "Sets", Modifier.weight(1f))
            SummaryStat(formatWeight(state.volume30.lastOrNull() ?: 0.0).ifEmpty { "0" }, "Vol (kg)", Modifier.weight(1f))
        }
    }
}

@Composable
private fun SummaryStat(value: String, label: String, modifier: Modifier) {
    Column(modifier.clip(MaterialTheme.shapes.medium).background(Brand.GlassStrong).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
    }
}

@Composable
private fun ExtraWorkoutCard(prominent: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val maxPts = com.gymfreak.app.domain.PointsRules.EXTRA_GROUP +
        com.gymfreak.app.domain.PointsRules.EXTRA_EXERCISE * com.gymfreak.app.domain.PointsRules.EXTRA_EXERCISE_CAP_PER_DAY
    Box(modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Pop.Teal)
                .then(if (prominent) Modifier.border(2.dp, Pop.Lime, MaterialTheme.shapes.large) else Modifier)
                .clickable(onClick = onClick).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(48.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Pop.Paper, Color(0xFFE5F2EE), Color(0xFFA9CFC4))))
                    .border(2.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    Modifier.size(width = 28.dp, height = 16.dp).clip(CircleShape).background(Pop.Maroon),
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(Pop.Lime))
                    Box(Modifier.size(5.dp).clip(CircleShape).background(Pop.Pink))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("+ Log Extra Workout", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp), color = Pop.Cream)
                Text("Pick extra muscles & earn up to +$maxPts pts", style = MaterialTheme.typography.bodySmall, color = Pop.Cream.copy(alpha = 0.8f))
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = Pop.Cream)
        }
        StickerPill(
            "NEW", Pop.Lime, Modifier.align(Alignment.TopEnd).padding(end = 16.dp).offset(y = (-10).dp), tilt = -3f,
            style = MaterialTheme.typography.labelMedium, horizontal = 12.dp, vertical = 2.dp,
        )
    }
}

@Composable
private fun WeeklyGoalCard(summary: GamificationSummary, modifier: Modifier, openStats: () -> Unit) {
    val target = summary.weeklyTarget.coerceAtLeast(1)
    val done = summary.workoutsThisWeek
    Column(modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Weekly Goal", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Text("🔥 ${plural(summary.streakWeeks, "week")} streak", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
        }
        GlassCard(Modifier.fillMaxWidth(), onClick = openStats, contentPadding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(width = 132.dp, height = 74.dp), contentAlignment = Alignment.BottomCenter) {
                    GoalArc(done, target, Modifier.fillMaxSize())
                    Text("${done.coerceAtMost(target)}/$target", style = MaterialTheme.typography.headlineSmall)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("${done.coerceAtMost(target)} OF ${plural(target, "WORKOUT").uppercase()}", style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp))
                    Text(
                        if (done >= target) "Target hit! Your weekly bonus is unlocked."
                        else "Hit $target sessions this week to unlock a +${com.gymfreak.app.domain.PointsRules.WEEKLY_TARGET} pts bonus.",
                        style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(top = 2.dp),
                    )
                    Text("${summary.totalPoints} total pts", style = MaterialTheme.typography.labelMedium, color = Pop.Teal, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

/** Thick semicircular arc split into one segment per weekly workout; finished ones take the sticker colours. */
@Composable
private fun GoalArc(done: Int, target: Int, modifier: Modifier) {
    val colors = listOf(Brand.Text, Pop.Pink, Pop.Lime, Pop.Tangerine, Pop.Teal, Pop.Lavender)
    val track = Brand.GlassStrong
    androidx.compose.foundation.Canvas(modifier) {
        val stroke = 14.dp.toPx()
        val r = (size.width - stroke) / 2
        val topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, size.height - r - stroke / 2 + 2.dp.toPx())
        val arc = androidx.compose.ui.geometry.Size(r * 2, r * 2)
        val gap = if (target > 1) 9f else 0f
        val sweep = (180f - gap * (target - 1)) / target
        repeat(target) { i ->
            drawArc(
                if (i < done) colors[i % colors.size] else track,
                180f + i * (sweep + gap), sweep, false, topLeft, arc,
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
        }
    }
}

/** Today's burn vs the goal-based daily burn target, plus the suggested intake. */
@Composable
private fun CaloriesCard(state: TodayState, goalLabel: String?, modifier: Modifier, onOpen: () -> Unit, onSetup: () -> Unit) {
    val plan = state.energy
    Column(modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Calories", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            if (plan != null) StickerPill(
                "BMI ${"%.1f".format(plan.bmi)}", plan.bmiCategory.bmiColor, tilt = 2f,
                style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp,
            )
        }
        if (plan == null) {
            GlassCard(Modifier.fillMaxWidth(), onClick = onSetup, contentPadding = 16.dp) {
                Text("Add your age, height and weight", style = MaterialTheme.typography.titleMedium)
                Text("We'll suggest a daily calorie target and burn goal for your focus.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
            }
            return
        }
        val watch = state.health?.activeKcal?.toInt()
            ?.takeIf { com.gymfreak.app.ui.premium.LocalTier.current == com.gymfreak.app.data.premium.Tier.PREMIUM }
        val progress = (state.kcalToday.toFloat() / plan.dailyBurnGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
        GlassCard(Modifier.fillMaxWidth(), onClick = onOpen, contentPadding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(progress, size = 92.dp, stroke = 11.dp, brush = androidx.compose.ui.graphics.SolidColor(Pop.Tangerine), track = Brand.GlassStrong) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${state.kcalToday}", style = MaterialTheme.typography.headlineSmall)
                        Text("kcal", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("BURNED IN WORKOUTS", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
                    Text("${state.kcalToday} / ${plan.dailyBurnGoal} kcal", style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp))
                    if (watch != null) Text("⌚ $watch kcal active (watch)", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                    Text(
                        "EAT ${if (plan.intakeMin == plan.intakeMax) "${plan.intakeMin}" else "${plan.intakeMin}–${plan.intakeMax}"} KCAL",
                        style = MaterialTheme.typography.labelMedium, color = Pop.Teal, modifier = Modifier.padding(top = 4.dp),
                    )
                    Text(
                        if (com.gymfreak.app.ui.premium.LocalTier.current == com.gymfreak.app.data.premium.Tier.PREMIUM) "Maintenance ${plan.maintenance} · ${plan.paceLabel()}" else "Maintenance ${plan.maintenance} kcal",
                        style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StickerPill(plan.strategy.label.uppercase(), plan.strategy.stratColor, tilt = -2f, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
                Text(plan.headline + (goalLabel?.let { " · $it" } ?: ""), style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text("Details ›", style = MaterialTheme.typography.labelMedium, color = Pop.Teal)
            }
        }
    }
}
