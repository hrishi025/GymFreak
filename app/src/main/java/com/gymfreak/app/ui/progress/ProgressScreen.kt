package com.gymfreak.app.ui.progress

import com.gymfreak.app.ui.components.AppBottomSheet
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.DayWithExercises
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.LoggedExercise
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.data.db.PlanEntity
import com.gymfreak.app.data.db.SessionWithSets
import com.gymfreak.app.domain.AchievementState
import com.gymfreak.app.domain.Achievements
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.domain.formatWeight
import com.gymfreak.app.domain.plural
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.BarChart
import com.gymfreak.app.ui.components.EmojiBadge
import com.gymfreak.app.ui.components.EmptyState
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.LocalDockPadding
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.components.SectionTitle
import com.gymfreak.app.ui.components.StatTile
import com.gymfreak.app.ui.components.Tag
import com.gymfreak.app.ui.components.brush
import com.gymfreak.app.ui.components.emoji
import com.gymfreak.app.ui.components.isTraining
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.Pop
import com.gymfreak.app.ui.components.ScallopButton
import com.gymfreak.app.ui.components.ScallopShape
import com.gymfreak.app.ui.components.ScallopThumb
import com.gymfreak.app.ui.components.StickerPill
import com.gymfreak.app.ui.components.color
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Info
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.format.TextStyle

data class ProgressState(
    val plan: PlanEntity? = null,
    val days: List<DayWithExercises> = emptyList(),
    val sessions: List<SessionWithSets> = emptyList(),
    val logged: List<LoggedExercise> = emptyList(),
    val exercises: Map<String, ExerciseEntity> = emptyMap(),
)

class ProgressViewModel(c: AppContainer) : ViewModel() {
    val achievements = c.sessions.observeInsights().map { Achievements.evaluate(it) }.stateIn(this, emptyList())
    val watchWorkouts = c.health.observeWorkouts().stateIn(this, emptyList())
    val summary = c.gamification.observeSummary().stateIn(this, com.gymfreak.app.data.repo.GamificationSummary())
    val checkIns = c.db.gamificationDao().observeCheckIns(ProgramCalendar.currentWeekStart() - 21).stateIn(this, emptyList())
    val state = combine(
        c.plans.observeActivePlan(), c.plans.observeActiveDays(), c.sessions.observeFinished(),
        c.sessions.observeLoggedExercises(), c.exercises.observeAll(),
    ) { plan, days, sessions, logged, exercises ->
        ProgressState(plan, days, sessions, logged, exercises.associateBy { it.id })
    }.stateIn(this, ProgressState())
}

private fun SessionWithSets.volume() = sets.filter { it.completed }.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) }

/** Consecutive weeks (ending this week or last week) with at least one finished workout. */
private fun weekStreak(sessions: List<SessionWithSets>): Int {
    val weeks = sessions.map { ProgramCalendar.weekStart(java.time.LocalDate.ofEpochDay(it.session.epochDay)) }.toSet()
    var week = ProgramCalendar.currentWeekStart().let { if (it in weeks) it else it - 7 }
    var streak = 0
    while (week in weeks) { streak++; week -= 7 }
    return streak
}

private data class Level(val number: Int, val title: String, val min: Int, val max: Int)

private val levels = listOf(
    Level(1, "Rookie Lifter", 0, 300), Level(2, "Gym Regular", 300, 700), Level(3, "Iron Builder", 700, 1100),
    Level(4, "Iron Regular", 1100, 1500), Level(5, "Heavy Hitter", 1500, 2100), Level(6, "Peak Athlete", 2100, 3000),
    Level(7, "Gym Legend", 3000, 5000),
)

private enum class DayType { Workout, Extra, CheckIn, Rest }

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ProgressScreen(openTrophies: () -> Unit, openHealth: () -> Unit, openSession: (Long) -> Unit, openExercise: (String, String) -> Unit) {
    val vm = appViewModel { c, _ -> ProgressViewModel(c) }
    val state by vm.state.collectAsStateWithLifecycle()
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val watch by vm.watchWorkouts.collectAsStateWithLifecycle()
    val summary by vm.summary.collectAsStateWithLifecycle()
    val checkIns by vm.checkIns.collectAsStateWithLifecycle()
    var allTime by rememberSaveable { mutableStateOf(false) }
    var showGuide by rememberSaveable { mutableStateOf(false) }
    val inset = Modifier.padding(horizontal = 20.dp)
    val premium = com.gymfreak.app.ui.premium.LocalTier.current == com.gymfreak.app.data.premium.Tier.PREMIUM
    val sessionPoints = remember(summary.recent) { summary.recent.filter { it.sessionId != null }.groupBy { it.sessionId }.mapValues { (_, v) -> v.sumOf { it.points } } }
    LaunchedEffect(premium) { if (!premium) allTime = false }

    LazyColumn(contentPadding = PaddingValues(bottom = LocalDockPadding.current + 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            ScreenHeader("Your Stats", horizontalPadding = 20.dp, actions = {
                ScallopButton(Icons.Rounded.Info, "How points work", { showGuide = true })
            })
        }
        item { XpHero(summary.totalPoints, summary.streakWeeks, state.sessions.size, inset) }
        item {
            Row(inset.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(state.sessions.size.toString(), "Workouts", "🏆", Modifier.weight(1f), Brand.lime)
                StatTile("${weekStreak(state.sessions)} wk", "Streak", "🔥", Modifier.weight(1f), Brand.pink)
                StatTile(formatVolume(state.sessions.sumOf { it.volume() }), "Kg lifted", "🏋️", Modifier.weight(1f), Brand.sunrise)
            }
        }
        item { ConsistencyCard(state.sessions, checkIns.map { it.epochDay }.toSet(), inset) }
        item {
            val from = if (allTime) Long.MIN_VALUE else ProgramCalendar.currentWeekStart()
            val counts = state.sessions.filter { it.session.epochDay >= from }.flatMap { s -> s.sets.filter { it.completed } }
                .groupingBy { state.exercises[it.exerciseId]?.muscleGroup ?: MuscleGroup.OTHER }.eachCount()
            val gate = com.gymfreak.app.ui.premium.rememberPremiumGate()
            MuscleFocusCard(counts, allTime, { wanted -> if (wanted) gate { allTime = true } else allTime = false }, inset, allTimeLabel = if (premium) "All Time" else "All Time ★")
        }
        item { PersonalRecordsCard(state, inset) { id, name -> openExercise(id, name) } }
        item { TrophyCard(achievements, inset, openTrophies) }
        item { com.gymfreak.app.ui.premium.AdBanner(inset) }
        state.plan?.let { plan -> item { ProgramGrid(plan, state.days, state.sessions, inset) } }
        if (state.sessions.isNotEmpty()) item {
            StatsCard("Weekly Volume", inset) {
                val thisWeek = ProgramCalendar.currentWeekStart()
                val weeks = (5 downTo 0).map { thisWeek - it * 7 }
                BarChart(
                    weeks.map { ws -> state.sessions.filter { it.session.epochDay in ws until ws + 7 }.sumOf { it.volume() } },
                    weeks.map { ProgramCalendar.format(it, "d/M") },
                )
            }
        }
        item {
            if (premium) {
                StatsCard("Watch & Health", inset, onClick = openHealth) {
                    if (watch.isEmpty()) {
                        Text("Connect Health Connect or import Apple Health to see heart rate and watch workouts here.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                    } else watch.take(3).forEach { w ->
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Glyph(if (w.source == com.gymfreak.app.data.db.HealthSource.APPLE_HEALTH) "🍎" else "⌚", 18.dp, tint = Brand.TextDim)
                            Spacer(Modifier.width(10.dp))
                            Text(w.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(ProgramCalendar.format(java.time.Instant.ofEpochMilli(w.startMs).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()), style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                        }
                    }
                }
            } else com.gymfreak.app.ui.premium.LockedFeatureCard(
                "Health & Watch sync",
                "Connect Health Connect or import Apple Health with Premium.",
                inset,
            )
        }
        if (state.sessions.isEmpty()) {
            item { EmptyState("🚀", "No workouts logged yet", "Finish your first workout and your stats, personal bests and history light up here.") }
            return@LazyColumn
        }
        item {
            StatsCard("Recent History", inset) {
                state.sessions.take(6).forEachIndexed { i, s ->
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Brand.Stroke))
                    HistoryRow(s, sessionPoints[s.session.id], state.exercises) { openSession(s.session.id) }
                }
            }
        }
        item { Text("Exercises", style = MaterialTheme.typography.headlineSmall, modifier = inset.padding(top = 4.dp)) }
        items(state.logged, key = { "e_${it.exerciseId}" }) { e ->
            val exercise = state.exercises[e.exerciseId]
            GlassCard(inset.fillMaxWidth(), onClick = { openExercise(e.exerciseId, e.exerciseName) }, contentPadding = 12.dp, shape = MaterialTheme.shapes.medium) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScallopThumb(exercise, 42.dp, muscle = exercise?.muscleGroup ?: MuscleGroup.OTHER)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.exerciseName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${plural(e.sessions, "session")} · last ${ProgramCalendar.format(e.lastEpochDay)}", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = Brand.TextDim)
                }
            }
        }
    }

    if (showGuide) {
        AppBottomSheet(onDismissRequest = { showGuide = false }, containerColor = Brand.Night) {
            PointsGuide(Modifier.navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp))
        }
    }
}

@Composable
private fun StatsCard(title: String, modifier: Modifier, onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    GlassCard(modifier.fillMaxWidth(), onClick = onClick, contentPadding = 16.dp) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp), modifier = Modifier.weight(1f))
            trailing()
        }
        content()
    }
}

@Composable
private fun XpHero(points: Int, streakWeeks: Int, workouts: Int, modifier: Modifier) {
    val level = levels.lastOrNull { points >= it.min } ?: levels.first()
    val pct = ((points - level.min).toFloat() / (level.max - level.min)).coerceIn(0f, 1f)
    Box(modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Pop.Maroon).padding(20.dp)) {
            Text("LEVEL ${level.number} · ${level.title.uppercase()}", style = MaterialTheme.typography.labelSmall, color = Pop.Cream.copy(alpha = 0.75f))
            Text("%,d PTS".format(points), style = MaterialTheme.typography.displayMedium, color = Pop.Cream, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(Pop.Cream.copy(alpha = 0.2f))) {
                Box(Modifier.fillMaxWidth(pct).height(10.dp).clip(CircleShape).background(Pop.Lime))
            }
            Text(
                if (points >= levels.last().max) "Max level reached. Legendary." else "${(level.max - points).coerceAtLeast(0)} pts to Level ${level.number + 1}",
                style = MaterialTheme.typography.bodySmall, color = Pop.Cream.copy(alpha = 0.75f), modifier = Modifier.padding(top = 6.dp),
            )
        }
        Column(Modifier.align(Alignment.TopEnd).padding(end = 12.dp).offset(y = (-8).dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            StickerPill("🔥 ${plural(streakWeeks, "week")} streak", Pop.Tangerine, tilt = 3f, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
            StickerPill("★ ${plural(workouts, "workout")}", Pop.Pink, tilt = -2f, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
        }
    }
}

@Composable
private fun ConsistencyCard(sessions: List<SessionWithSets>, checkIns: Set<Long>, modifier: Modifier) {
    val today = ProgramCalendar.todayEpochDay()
    val start = ProgramCalendar.currentWeekStart() - 21
    val byDay = sessions.groupBy { it.session.epochDay }
    val colors = mapOf(DayType.Workout to Pop.Lime, DayType.Extra to Pop.Teal, DayType.CheckIn to Pop.Pink, DayType.Rest to Brand.GlassStrong)
    StatsCard("Consistency", modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..7).forEach { d ->
                Text(ProgramCalendar.dayName(d, TextStyle.SHORT).take(3), style = MaterialTheme.typography.labelSmall, color = Brand.TextDim, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(6.dp))
        (0 until 4).forEach { week ->
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0 until 7).forEach { d ->
                    val day = start + week * 7 + d
                    val list = byDay[day].orEmpty()
                    val type = when {
                        list.any { it.session.kind != com.gymfreak.app.data.db.SessionKind.EXTRA } -> DayType.Workout
                        list.isNotEmpty() -> DayType.Extra
                        day in checkIns -> DayType.CheckIn
                        else -> DayType.Rest
                    }
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(9.dp))
                            .background(if (day > today) Brand.GlassStrong.copy(alpha = 0.4f) else colors.getValue(type))
                            .then(if (day == today) Modifier.border(2.dp, Brand.Text, RoundedCornerShape(9.dp)) else Modifier),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("Workout" to Pop.Lime, "Extra" to Pop.Teal, "Check-In" to Pop.Pink, "Rest" to Brand.GlassStrong).forEach { (label, color) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
                    Text(" $label", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
                }
            }
        }
    }
}

@Composable
private fun MuscleFocusCard(counts: Map<MuscleGroup, Int>, allTime: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier, allTimeLabel: String = "All Time") {
    val total = counts.values.sum().coerceAtLeast(1)
    StatsCard("Muscle Focus", modifier, trailing = {
        Row(Modifier.clip(CircleShape).background(Brand.GlassStrong).border(1.dp, Brand.Stroke, CircleShape).padding(2.dp)) {
            listOf(false to "Week", true to allTimeLabel).forEach { (value, label) ->
                Text(
                    label, style = MaterialTheme.typography.labelSmall, color = if (allTime == value) Brand.OnEmber else Brand.TextDim,
                    modifier = Modifier.clip(CircleShape).background(if (allTime == value) Brand.Ember else Color.Transparent)
                        .clickable { onToggle(value) }.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }) {
        if (counts.isEmpty()) Text("No sets logged ${if (allTime) "yet" else "this week"}.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
        counts.entries.sortedByDescending { it.value }.take(5).forEach { (group, n) ->
            val pct = n * 100 / total
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(group.label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(76.dp), maxLines = 1)
                Box(Modifier.weight(1f).height(12.dp).clip(CircleShape).background(Brand.GlassStrong)) {
                    Box(Modifier.fillMaxWidth(pct / 100f).height(12.dp).clip(CircleShape).background(group.color))
                }
                Text("$pct% · $n sets", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim, textAlign = TextAlign.End, modifier = Modifier.width(86.dp))
            }
        }
    }
}

@Composable
private fun PersonalRecordsCard(state: ProgressState, modifier: Modifier, openExercise: (String, String) -> Unit) {
    val best = remember(state.sessions) {
        state.sessions.flatMap { it.sets }.filter { it.completed && (it.weightKg ?: 0.0) > 0 }
            .groupBy { it.exerciseId }.mapValues { (_, v) -> v.maxOf { it.weightKg ?: 0.0 } }
    }
    val rows = state.logged.sortedByDescending { it.lastEpochDay }.filter { it.exerciseId in best }.take(4)
    StatsCard("Personal Records", modifier) {
        if (rows.isEmpty()) Text("Complete weighted sets to set PRs.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
        rows.forEachIndexed { i, e ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Brand.Stroke))
            Row(Modifier.fillMaxWidth().clickable { openExercise(e.exerciseId, e.exerciseName) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                ScallopThumb(state.exercises[e.exerciseId], 34.dp, muscle = state.exercises[e.exerciseId]?.muscleGroup ?: MuscleGroup.OTHER)
                Spacer(Modifier.width(10.dp))
                Text(e.exerciseName, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                StickerPill("${formatWeight(best.getValue(e.exerciseId))} kg", Pop.Tangerine, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
            }
        }
    }
}

@Composable
private fun HistoryRow(s: SessionWithSets, points: Int?, exercises: Map<String, ExerciseEntity>, onClick: () -> Unit) {
    val first = s.sets.firstOrNull()?.exerciseId?.let(exercises::get)
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        ScallopThumb(first, 40.dp, muscle = first?.muscleGroup ?: MuscleGroup.OTHER)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.session.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (s.session.kind == com.gymfreak.app.data.db.SessionKind.SWAPPED) StickerPill("SWAPPED", Pop.Pink, Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), horizontal = 6.dp, vertical = 1.dp)
            }
            Text(
                "${ProgramCalendar.format(s.session.epochDay)} · ${plural(s.sets.count { it.completed }, "set")} · ${formatVolume(s.volume())} kg",
                style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, maxLines = 1,
            )
        }
        if (points != null && points > 0) StickerPill("+$points PTS", Pop.Lime, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
    }
}

@Composable
private fun PointsGuide(modifier: Modifier) {
    val r = com.gymfreak.app.domain.PointsRules
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("HOW POINTS WORK", style = MaterialTheme.typography.headlineSmall)
        GlassCard(Modifier.fillMaxWidth(), contentPadding = 14.dp) {
            listOf(
                "Daily gym check-in" to r.CHECK_IN,
                "Complete an exercise" to r.EXERCISE,
                "Finish a workout" to r.WORKOUT,
                "All planned exercises" to r.ALL_PLANNED,
                "Extra muscle group (per day)" to r.EXTRA_GROUP,
                "Extra exercise (max ${r.EXTRA_EXERCISE_CAP_PER_DAY}/day)" to r.EXTRA_EXERCISE,
                "New personal record" to r.PR,
                "Hit your weekly target" to r.WEEKLY_TARGET,
                "Weekly streak bonus" to r.WEEKLY_STREAK,
            ).forEach { (label, pts) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text("+$pts pts", style = MaterialTheme.typography.labelMedium, color = Pop.Teal)
                }
            }
        }
    }
}

@Composable
private fun TrophyCard(states: List<AchievementState>, modifier: Modifier, onClick: () -> Unit) {
    val unlocked = states.filter { it.unlocked }.sortedByDescending { it.unlockedEpochDay }
    Column(modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Pop.Tangerine).clickable(onClick = onClick).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(ScallopShape).background(Pop.Maroon), contentAlignment = Alignment.Center) { Glyph("🏆", 22.dp, tint = Pop.Cream) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Trophy Cabinet", style = MaterialTheme.typography.titleLarge, color = Pop.Maroon)
                Text("${unlocked.size} of ${states.size} badges unlocked", style = MaterialTheme.typography.bodySmall, color = Pop.Maroon.copy(alpha = 0.8f))
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = Pop.Maroon)
        }
        if (unlocked.isNotEmpty()) Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            unlocked.take(5).forEach { EmojiBadge(it.achievement.emoji, brush = SolidColor(Pop.Cream.copy(alpha = 0.6f)), size = 40.dp, shape = ScallopShape) }
        }
    }
}

/** A weeks × days heatmap for the active program. */
@Composable
private fun ProgramGrid(plan: PlanEntity, days: List<DayWithExercises>, sessions: List<SessionWithSets>, modifier: Modifier) {
    val start = plan.startEpochDay ?: return
    val doneDays = sessions.map { it.session.epochDay }.toSet()
    val today = ProgramCalendar.todayEpochDay()
    val trainingDays = days.filter { it.isTraining() }.map { it.day.dayOfWeek }.toSet()
    val currentWeek = ProgramCalendar.weekNumber(plan)
    val created = java.time.Instant.ofEpochMilli(plan.createdAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
    val missed = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
    val planned = Brand.Ember.copy(alpha = 0.16f)
    SectionTitle(plan.name, modifier, emoji = "🗺️")
    GlassCard(modifier.fillMaxWidth()) {
        val total = plan.totalWeeks * trainingDays.size
        val done = doneDays.count { it in start until start + plan.totalWeeks * 7 }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$done", style = MaterialTheme.typography.headlineMedium.copy(brush = Brand.mint))
            Text(" / $total workouts", style = MaterialTheme.typography.titleMedium, color = Brand.TextDim)
        }
        Spacer(Modifier.size(12.dp))
        Row {
            Box(Modifier.width(34.dp))
            (1..7).forEach { dow ->
                Text(ProgramCalendar.dayName(dow, TextStyle.NARROW), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = Brand.TextDim)
            }
        }
        (1..plan.totalWeeks).forEach { week ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "W$week", Modifier.width(34.dp),
                    style = if (week == currentWeek) MaterialTheme.typography.labelMedium.copy(brush = Brand.ember) else MaterialTheme.typography.labelMedium,
                    color = Brand.TextDim,
                )
                (1..7).forEach { dow ->
                    val epoch = start + (week - 1) * 7 + (dow - 1)
                    val fill: Brush = when {
                        epoch in doneDays -> Brand.mint
                        dow in trainingDays && epoch < today && epoch >= created -> SolidColor(missed)
                        dow in trainingDays -> SolidColor(planned)
                        else -> SolidColor(Color.White.copy(alpha = 0.03f))
                    }
                    Box(
                        Modifier.weight(1f).padding(3.dp).aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(fill)
                            .then(if (epoch == today) Modifier.border(2.dp, Brand.ember, RoundedCornerShape(10.dp)) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) { if (epoch in doneDays) Text("✓", style = MaterialTheme.typography.labelMedium, color = Brand.Night) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(top = 10.dp)) {
            Legend(Brand.mint, "Done")
            Legend(SolidColor(planned), "Planned")
            Legend(SolidColor(missed), "Missed")
        }
    }
}

@Composable
private fun Legend(fill: Brush, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(fill))
        Text(" $label", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
    }
}

private fun formatVolume(kg: Double) = when {
    kg >= 1_000_000 -> "%.1fM".format(kg / 1_000_000)
    kg >= 10_000 -> "%.1fk".format(kg / 1000)
    else -> formatWeight(kg).ifEmpty { "0" }
}
