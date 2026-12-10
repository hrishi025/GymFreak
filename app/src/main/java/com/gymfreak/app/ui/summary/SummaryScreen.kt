package com.gymfreak.app.ui.summary

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.toRoute
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.SessionEntity
import com.gymfreak.app.data.db.PointsEntryEntity
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.data.repo.GamificationSummary
import com.gymfreak.app.data.repo.Profile
import com.gymfreak.app.domain.AchievementState
import com.gymfreak.app.domain.Achievements
import com.gymfreak.app.domain.SessionInsight
import com.gymfreak.app.domain.Metrics
import com.gymfreak.app.domain.formatWeight
import com.gymfreak.app.domain.plural
import com.gymfreak.app.ui.SummaryRoute
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.AnimatedNumber
import com.gymfreak.app.ui.components.Confetti
import com.gymfreak.app.ui.components.EmojiBadge
import com.gymfreak.app.ui.components.GlassButton
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.GradientCard
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.SectionTitle
import com.gymfreak.app.ui.components.Tag
import com.gymfreak.app.ui.components.entrance
import com.gymfreak.app.ui.components.popOn
import com.gymfreak.app.ui.components.success
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.components.estimatedKcal
import kotlinx.coroutines.flow.combine

data class SummaryState(
    val session: SessionEntity? = null,
    val insight: SessionInsight? = null,
    val previous: SessionInsight? = null,
    val workoutNumber: Int = 0,
    val newBadges: List<AchievementState> = emptyList(),
    val cover: com.gymfreak.app.data.db.ExerciseEntity? = null,
    val points: List<PointsEntryEntity> = emptyList(),
    val rewards: GamificationSummary = GamificationSummary(),
)

class SummaryViewModel(c: AppContainer, handle: SavedStateHandle) : ViewModel() {
    private val id = handle.toRoute<SummaryRoute>().sessionId
    val profile = c.profile.profile.stateIn(this, Profile())
    val exercises = c.exercises.observeAll().stateIn(this, emptyList())
    val state = combine(
        c.sessions.observeSession(id),
        c.sessions.observeInsights(),
        c.exercises.observeAll(),
        c.gamification.observePointsForSession(id),
        c.gamification.observeSummary(),
    ) { session, insights, all, points, rewards ->
        val index = insights.indexOfFirst { it.data.session.id == id }
        val firstId = session?.sets?.minByOrNull { it.exerciseOrder }?.exerciseId
        val current = session?.session
        SummaryState(
            cover = all.firstOrNull { it.id == firstId },
            session = current,
            insight = insights.getOrNull(index),
            previous = if (index > 0 && current != null) {
                insights.take(index).lastOrNull { it.data.session.title == current.title }
            } else null,
            workoutNumber = index + 1,
            newBadges = Achievements.evaluate(insights).filter { it.unlockedSessionId == id },
            points = points,
            rewards = rewards,
        )
    }.stateIn(this, SummaryState())
}

@Composable
fun SummaryScreen(onDone: () -> Unit) {
    val vm = appViewModel { c, h -> SummaryViewModel(c, h) }
    val state by vm.state.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val exercises by vm.exercises.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    BackHandler(onBack = onDone)
    LaunchedEffect(Unit) { haptics.success() }
    val s = state.session
    val i = state.insight
    val completedSets = i?.data?.sets?.filter { it.completed && !it.skipped }.orEmpty()
    val exerciseMap = exercises.associateBy { it.id }
    val cardioSets = completedSets.filter { it.trackingType == TrackingType.DURATION }
    val cardioDistance = cardioSets.sumOf { it.metrics["distance"] ?: 0.0 }
    val cardioSpeed = cardioSets.mapNotNull { set ->
        set.metrics["speed"] ?: Metrics.averageSpeed(set.metrics["distance"], set.durationSeconds)
    }.average().takeIf { it.isFinite() && it > 0.0 }
    val maxIncline = cardioSets.mapNotNull { it.metrics["incline"] }.maxOrNull()
    val caloriesLogged = cardioSets.sumOf { it.metrics["kcal"] ?: 0.0 }
    val caloriesEstimated = cardioSets.sumOf { set ->
        if ((set.metrics["kcal"] ?: 0.0) > 0.0) 0.0
        else Metrics.calories(set, set.exerciseId.let(exerciseMap::get)?.let(Metrics::kindOf), profile.weightKg) ?: 0.0
    }
    val cardioCalories = caloriesLogged + caloriesEstimated

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 20.dp)) {
            // Sandow "Workout Complete": hero image fading into the page, big title, icon stats, orange pill.
            Box(Modifier.fillMaxWidth().height(360.dp)) {
                state.cover?.let { com.gymfreak.app.ui.components.ExerciseThumb(it, size = null, modifier = Modifier.fillMaxSize(), shape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp)) }
                Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0f to Brand.Night.copy(alpha = 0.2f), 0.55f to Color.Transparent, 1f to Brand.Night)))
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    com.gymfreak.app.ui.components.GlassIconButton(androidx.compose.material.icons.Icons.Rounded.Close, "Close", onDone)
                    Text("Workout Complete", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    Spacer(Modifier.size(44.dp))
                }
                Column(Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(s?.title ?: "", style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
                    Text(
                        s?.kcal?.let { "You burned ${it.toInt()} kcal" }
                            ?: profile.weightKg?.let { w -> i?.data?.estimatedKcal(w, exerciseMap)?.let { "You burned ~$it kcal (est.)" } }
                            ?: (if (state.workoutNumber > 0) "Workout #${state.workoutNumber} · great work" else "Great work"),
                        style = MaterialTheme.typography.titleMedium, color = Brand.TextDim,
                    )
                }
            }
            Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (i != null) {
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp).entrance(1), horizontalArrangement = Arrangement.SpaceEvenly) {
                        SmallStat("⏱️", i.minutes.toDouble(), "Minute", com.gymfreak.app.ui.theme.Tokens.Orange)
                        if (s?.kcal != null) SmallStat("🔥", s.kcal, "kcal", com.gymfreak.app.ui.theme.Tokens.Blue)
                        else SmallStat("✅", i.doneSets.toDouble(), "Sets", com.gymfreak.app.ui.theme.Tokens.Blue)
                        if (s?.avgHr != null) SmallStat("❤️", s.avgHr.toDouble(), "BPM", com.gymfreak.app.ui.theme.Tokens.Gray60)
                        else SmallStat("🏋️", i.volumeKg, "kg lifted", com.gymfreak.app.ui.theme.Tokens.Gray60)
                    }
                    val earned = state.points.sumOf { it.points }
                    GradientCard(Modifier.fillMaxWidth().entrance(2), brush = Brand.ember) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("WORKOUT REWARDS", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                                Text("+$earned points", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                                Text(
                                    "${state.rewards.totalPoints} total · ${state.rewards.streakWeeks} week consistency",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                            Glyph("✨", 34.dp, tint = Color.White)
                        }
                        if (state.points.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            state.points.forEach { award ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(award.type.label, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                        if (award.detail.isNotBlank()) {
                                            Text(award.detail, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.76f))
                                        }
                                    }
                                    Text("+${award.points}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                }
                            }
                        } else {
                            Text(
                                "Rewards are based on completed, valid sets. Check in points are shown on Today.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f),
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }

                    val muscles = completedSets.mapNotNull { it.muscleGroup?.label }.distinct()
                    val extraExercises = completedSets.filter { it.origin == com.gymfreak.app.data.db.SetOrigin.EXTRA }
                        .map { it.exerciseName }.distinct()
                    GlassCard(Modifier.fillMaxWidth().entrance(3)) {
                        Text("TRAINED THIS SESSION", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
                        Text(
                            muscles.joinToString(" · ").ifBlank { "No completed sets" },
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        if (extraExercises.isNotEmpty()) {
                            Text(
                                "Extra work",
                                style = MaterialTheme.typography.labelMedium,
                                color = com.gymfreak.app.ui.theme.Tokens.Orange,
                                modifier = Modifier.padding(top = 12.dp),
                            )
                            Text(extraExercises.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    if (cardioDistance > 0 || cardioCalories > 0 || cardioSpeed != null || maxIncline != null) {
                        GlassCard(Modifier.fillMaxWidth().entrance(4)) {
                            Text("CARDIO DETAILS", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
                            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                                if (cardioDistance > 0) SmallStat("📏", cardioDistance, "km", com.gymfreak.app.ui.theme.Tokens.Blue, ::formatWeight)
                                if (cardioSpeed != null) SmallStat("🏎", cardioSpeed, "km/h", com.gymfreak.app.ui.theme.Tokens.Gray60, ::formatWeight)
                                if (maxIncline != null) SmallStat("📐", maxIncline, "incline %", com.gymfreak.app.ui.theme.Tokens.Green, ::formatWeight)
                                if (cardioCalories > 0) SmallStat("🔥", cardioCalories, if (caloriesLogged > 0 && caloriesEstimated > 0) "kcal total" else if (caloriesLogged > 0) "kcal logged" else "kcal est.", com.gymfreak.app.ui.theme.Tokens.Orange)
                            }
                            if (caloriesEstimated > 0) {
                                Text("Calories are estimated from your body weight and logged machine data.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                            }
                        }
                    }

                    state.previous?.let { previous ->
                        val volumeDelta = i.volumeKg - previous.volumeKg
                        val volumeText = if (volumeDelta >= 0) "+${formatWeight(volumeDelta)} kg" else "${formatWeight(volumeDelta)} kg"
                        GlassCard(Modifier.fillMaxWidth().entrance(4)) {
                            Text("VS YOUR LAST ${s?.title?.uppercase() ?: "WORKOUT"}", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
                            Column(
                                Modifier.fillMaxWidth().padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Tag("$volumeText volume", emoji = if (volumeDelta >= 0) "📈" else "↘️")
                                    Tag("${previous.doneSets} → ${i.doneSets} sets", emoji = "🔁")
                                }
                                Tag("${previous.minutes} → ${i.minutes} min", emoji = "⏱️")
                            }
                        }
                    }

                    if (i.prs.isNotEmpty()) {
                        SectionTitle("New personal records", emoji = "⚡")
                        GradientCard(Modifier.fillMaxWidth().entrance(5), brush = Brand.ember) {
                            i.prs.forEachIndexed { idx, pr ->
                                if (idx > 0) Spacer(Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Glyph("🥇", 28.dp, tint = Color.White)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(pr.exerciseName, style = MaterialTheme.typography.titleMedium)
                                        Text("was ${pr.previousLabel}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                                    }
                                    Text(pr.label, style = MaterialTheme.typography.titleLarge)
                                }
                            }
                        }
                    }
                    if (state.newBadges.isNotEmpty()) {
                        SectionTitle("Badges unlocked", emoji = "🎖️")
                        state.newBadges.forEachIndexed { idx, b ->
                            GlassCard(Modifier.fillMaxWidth().entrance(6 + idx)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EmojiBadge(b.achievement.emoji, Modifier.popOn(true), brush = Brand.ember, size = 54.dp)
                                    Spacer(Modifier.width(14.dp))
                                    Column {
                                        Text(b.achievement.title, style = MaterialTheme.typography.titleMedium)
                                        Text(b.achievement.description, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                GradientButton("Complete", onDone, Modifier.fillMaxWidth(), icon = Icons.Rounded.Check, height = 58.dp)
                if (i != null && s != null) GlassButton("Share workout", {
                    val text = buildString {
                        appendLine("${s.title} · GymFreak")
                        appendLine("${i.minutes} min · ${plural(i.doneSets, "set")}" + if (i.volumeKg > 0) " · ${formatWeight(i.volumeKg)} kg lifted" else "")
                        s.avgHr?.let { appendLine("$it bpm average") }
                        i.prs.forEach { appendLine("New PR: ${it.exerciseName} ${it.label}") }
                        state.points.sumOf { it.points }.takeIf { it > 0 }?.let { appendLine("+$it points") }
                    }
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text.trim()), "Share workout"))
                }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Share)
                com.gymfreak.app.ui.premium.AdBanner(Modifier.fillMaxWidth())
            }
        }
    }
}

/** Sandow complete-screen stat: small coloured icon, big number, caption. */
@Composable
private fun SmallStat(emoji: String, value: Double, label: String, color: Color, format: (Double) -> String = { formatWeight(it.toInt().toDouble()) }) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(26.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp)).background(color), contentAlignment = Alignment.Center) { Glyph(emoji, 16.dp, tint = Color.White) }
        Spacer(Modifier.height(8.dp))
        AnimatedNumber(value, MaterialTheme.typography.headlineMedium, format = format)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim)
    }
}

@Composable
private fun BigStat(emoji: String, value: Double, label: String, modifier: Modifier) {
    GlassCard(modifier, contentPadding = 16.dp) {
        Glyph(emoji, 24.dp, tint = Brand.Ember)
        Spacer(Modifier.height(6.dp))
        AnimatedNumber(value, MaterialTheme.typography.headlineMedium.copy(brush = Brand.ember), format = { formatWeight(it.toInt().toDouble()) })
        Text(label, style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
    }
}
