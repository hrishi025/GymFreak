package com.gymfreak.app.ui.plan

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.toRoute
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.data.repo.Goal
import com.gymfreak.app.data.seed.DayTemplate
import com.gymfreak.app.data.seed.ItemTemplate
import com.gymfreak.app.data.seed.PlanTemplate
import com.gymfreak.app.data.seed.PlanTemplates
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.domain.formatSeconds
import com.gymfreak.app.domain.formatTargets
import com.gymfreak.app.domain.formatWeight
import com.gymfreak.app.domain.plural
import com.gymfreak.app.ui.ProgramDetailRoute
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.ArchShape
import com.gymfreak.app.ui.components.ExerciseAnimatedGuide
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.PillCta
import com.gymfreak.app.ui.components.ReferenceList
import com.gymfreak.app.ui.components.ScallopButton
import com.gymfreak.app.ui.components.ScallopShape
import com.gymfreak.app.ui.components.ScallopThumb
import com.gymfreak.app.ui.components.Starburst
import com.gymfreak.app.ui.components.StickerPill
import com.gymfreak.app.ui.components.color
import com.gymfreak.app.ui.components.contentFor
import com.gymfreak.app.ui.components.emoji
import com.gymfreak.app.ui.components.equipmentLabel
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.Pop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class ProgramDetailViewModel(private val c: AppContainer, templateId: String) : ViewModel() {
    val template: PlanTemplate? = PlanTemplates.all.firstOrNull { it.id == templateId }
    val exercises = c.exercises.observeAll().map { list -> list.associateBy { it.id } }.stateIn(this, emptyMap())
    val plans = c.plans.observePlans().stateIn(this, emptyList())
    suspend fun use(t: PlanTemplate, activate: Boolean, customized: Boolean = false) {
        if (!customized && t.id == PlanTemplates.foundation.id && t.name == PlanTemplates.foundation.name) {
            plans.value.firstOrNull { it.name == t.name }?.let { existing ->
                if (activate) c.plans.setActive(existing.id)
                return
            }
        }
        c.plans.createFromTemplate(t, t.name, activate)
    }
}

/** Full-screen program review reached from the Program Library. */
@Composable
fun ProgramDetailScreen(onBack: () -> Unit, onUsed: () -> Unit, openExercise: (String) -> Unit) {
    val vm = appViewModel { c, h -> ProgramDetailViewModel(c, h.toRoute<ProgramDetailRoute>().templateId) }
    val exercises by vm.exercises.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val template = vm.template ?: run {
        androidx.compose.runtime.LaunchedEffect(Unit) { onBack() }
        return
    }
    var customizing by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val plans by vm.plans.collectAsStateWithLifecycle()
    val tier = com.gymfreak.app.ui.premium.LocalTier.current
    val openPremium = com.gymfreak.app.ui.premium.LocalOpenPremium.current
    val allowed = com.gymfreak.app.data.premium.Premium.canUseProgram(template, tier)
    ProgramDetailContent(
        template = template,
        exercises = exercises,
        onBack = onBack,
        useLabel = if (allowed) "Use this program" else "★ Unlock with Premium",
        onUse = {
            when {
                !allowed -> openPremium()
                tier == com.gymfreak.app.data.premium.Tier.BASIC &&
                    template.id == PlanTemplates.foundation.id &&
                    plans.any { it.name == template.name } -> scope.launch { vm.use(template, true); onUsed() }
                !com.gymfreak.app.data.premium.Premium.canAddPlan(plans.size, tier) -> openPremium()
                tier == com.gymfreak.app.data.premium.Tier.PREMIUM -> customizing = true
                else -> scope.launch { vm.use(template, true); onUsed() }
            }
        },
        openExercise = openExercise,
    )
    if (customizing) CustomizeProgramSheet(
        template,
        onCreate = { custom, activate -> scope.launch { vm.use(custom, activate, customized = true); customizing = false; onUsed() } },
        onDismiss = { customizing = false },
    )
}

private val PlanTemplate.accent get() = when (goals.firstOrNull()) {
    Goal.BUILD_MUSCLE -> Pop.Lime
    Goal.LOSE_FAT -> Pop.Tangerine
    Goal.GET_STRONGER -> Pop.Pink
    Goal.ENDURANCE -> Pop.Teal
    else -> Pop.Lavender
}

private val DayTemplate.isTraining get() = !isRestDay && items.isNotEmpty()

/** ~40 s per working set plus the planned rest; timed sets use their target. */
private fun DayTemplate.estimatedMinutes(exercises: Map<String, ExerciseEntity>): Int {
    val seconds = items.sumOf { item ->
        val timed = exercises[item.exerciseId]?.trackingType == TrackingType.DURATION
        val work = if (timed) item.targets.sum() else item.targets.size * 40
        val sides = if (item.perSide) 2 else 1
        work * sides + item.restSeconds * (item.targets.size - if (timed) 1 else 0).coerceAtLeast(0)
    }
    return ((seconds + 59) / 60).coerceAtLeast(if (items.isEmpty()) 0 else 5)
}

/**
 * Program review: hero, key numbers, muscle focus, a day picker with every exercise shown as an animated photo
 * with sets, reps, rest and form cues, the whole week at a glance, and the sources.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgramDetailContent(
    template: PlanTemplate,
    exercises: Map<String, ExerciseEntity>,
    onBack: () -> Unit,
    useLabel: String,
    onUse: () -> Unit,
    openExercise: ((String) -> Unit)?,
) {
    val trainingDays = template.days.filter { it.isTraining }
    var selectedDow by rememberSaveable(template.id) { mutableIntStateOf(trainingDays.firstOrNull()?.dayOfWeek ?: 1) }
    val selected = template.days.firstOrNull { it.dayOfWeek == selectedDow }
    val weekSets = trainingDays.sumOf { d -> d.items.sumOf { it.targets.size } }
    val avgMinutes = trainingDays.map { it.estimatedMinutes(exercises) }.average().takeIf { !it.isNaN() }?.toInt() ?: 0
    val muscleSets = remember(template, exercises) {
        trainingDays.flatMap { it.items }.groupBy { exercises[it.exerciseId]?.muscleGroup ?: MuscleGroup.OTHER }
            .mapValues { (_, v) -> v.sumOf { it.targets.size } }
    }
    val cover = trainingDays.flatMap { it.items }.firstNotNullOfOrNull { exercises[it.exerciseId] }

    Box(Modifier.fillMaxSize().background(Brand.Night)) {
        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ScallopButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, size = 42.dp)
                    Spacer(Modifier.weight(1f))
                    Text("PROGRAM", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.size(42.dp))
                }
            }
            item { Hero(template, cover, avgMinutes) }
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(template.name, style = MaterialTheme.typography.displaySmall)
                    FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        template.goals.forEach { StickerPill("🎯 ${it.label}", Brand.GlassStrong, content = Brand.Text, style = MaterialTheme.typography.labelMedium, horizontal = 10.dp, vertical = 3.dp) }
                    }
                    Text(template.description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KeyStat("${trainingDays.size}", "days / wk", Pop.Lime, Modifier.weight(1f))
                    KeyStat("${template.totalWeeks}", "weeks", Pop.Pink, Modifier.weight(1f))
                    KeyStat("$weekSets", "sets / wk", Pop.Tangerine, Modifier.weight(1f))
                    KeyStat("~$avgMinutes", "min / day", Pop.Lavender, Modifier.weight(1f))
                }
            }
            if (muscleSets.isNotEmpty()) item { MuscleFocus(muscleSets, Modifier.padding(horizontal = 20.dp)) }
            item {
                Text("The Week", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 20.dp, top = 6.dp))
                Text("Tap a day to review every exercise.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(start = 20.dp))
            }
            item { DayPicker(template.days, selectedDow) { selectedDow = it } }
            item {
                AnimatedContent(selected, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) }, label = "day") { day ->
                    if (day == null || !day.isTraining) RestDayCard(Modifier.padding(horizontal = 20.dp))
                    else DayDetail(day, exercises, openExercise, Modifier.padding(horizontal = 20.dp))
                }
            }
            item { WeekAtAGlance(template.days, exercises, Modifier.padding(horizontal = 20.dp)) { selectedDow = it } }
            if (template.references.isNotEmpty()) item {
                GlassCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp), contentPadding = 16.dp) {
                    Text("Sources", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp))
                    Text("Where this program comes from. Tap to read the original.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(bottom = 6.dp))
                    ReferenceList(template.references)
                }
            }
        }
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Brand.Night.copy(alpha = 0.95f), Brand.Night)))
                .navigationBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp),
        ) { PillCta(useLabel, onUse, Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun Hero(template: PlanTemplate, cover: ExerciseEntity?, avgMinutes: Int) {
    val spin by rememberInfiniteTransition(label = "burst").animateFloat(0f, 360f, infiniteRepeatable(tween(40_000, easing = LinearEasing)), label = "r")
    Box(Modifier.fillMaxWidth().height(260.dp).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
        Starburst(template.accent, Modifier.size(232.dp).rotate(spin))
        Box(Modifier.size(width = 186.dp, height = 226.dp).clip(ArchShape).background(Pop.Maroon)) {
            if (cover != null) ExerciseAnimatedGuide(cover, Modifier.fillMaxSize(), frameMillis = 900)
        }
        StickerPill("📅 ${template.trainingDays} days/wk", Pop.Pink, Modifier.align(Alignment.TopStart).padding(top = 14.dp), tilt = -6f)
        StickerPill("⏱ ~$avgMinutes min", Pop.Tangerine, Modifier.align(Alignment.CenterEnd), tilt = 4f)
        StickerPill("💪 ${template.level}", Pop.Teal, Modifier.align(Alignment.BottomStart).padding(bottom = 16.dp), tilt = -4f)
    }
}

@Composable
private fun KeyStat(value: String, label: String, color: Color, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(color).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = contentFor(color), maxLines = 1)
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = contentFor(color).copy(alpha = 0.8f), maxLines = 1)
    }
}

@Composable
private fun MuscleFocus(sets: Map<MuscleGroup, Int>, modifier: Modifier) {
    val total = sets.values.sum().coerceAtLeast(1)
    GlassCard(modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Text("Muscle Focus", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp))
        Text("Share of weekly sets per muscle group.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(bottom = 8.dp))
        Row(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape)) {
            sets.entries.sortedByDescending { it.value }.forEach { (g, n) -> Box(Modifier.weight(n.toFloat()).height(14.dp).background(g.color)) }
        }
        sets.entries.sortedByDescending { it.value }.forEach { (g, n) ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(g.color))
                Spacer(Modifier.width(8.dp))
                Text("${g.emoji} ${g.label}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                Text("$n sets · ${n * 100 / total}%", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
            }
        }
    }
}

@Composable
private fun DayPicker(days: List<DayTemplate>, selected: Int, onSelect: (Int) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed((1..7).toList()) { _, dow ->
            val day = days.firstOrNull { it.dayOfWeek == dow }
            val training = day?.isTraining == true
            val active = dow == selected
            val shape = RoundedCornerShape(18.dp)
            Column(
                Modifier.width(78.dp).height(80.dp).clip(shape)
                    .background(if (active) Brand.Ember else if (training) Brand.Glass else Brand.GlassStrong)
                    .border(1.5.dp, if (active) Color.Transparent else Brand.Stroke, shape)
                    .clickable { onSelect(dow) }.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(ProgramCalendar.dayName(dow).take(3).uppercase(), style = MaterialTheme.typography.labelSmall, color = if (active) Brand.OnEmber else Brand.TextDim)
                Text(
                    if (training) day!!.title else "Rest",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = if (active) Brand.OnEmber else if (training) Brand.Text else Brand.TextDim,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 2.dp),
                )
                if (training) Text("${day!!.items.size} ex", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = if (active) Brand.OnEmber.copy(alpha = 0.8f) else Brand.TextDim)
            }
        }
    }
}

@Composable
private fun RestDayCard(modifier: Modifier) {
    GlassCard(modifier.fillMaxWidth(), contentPadding = 22.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            StickerPill("REST & RECOVERY", Pop.Lavender, tilt = -2f)
            Text("Recovery is where you adapt", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 10.dp))
            Text(
                "Sleep, eat enough protein and keep moving lightly (a walk or mobility work). Rest days keep the weekly streak safe.",
                style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun DayDetail(day: DayTemplate, exercises: Map<String, ExerciseEntity>, openExercise: ((String) -> Unit)?, modifier: Modifier) {
    val sets = day.items.sumOf { it.targets.size }
    val muscles = day.items.mapNotNull { exercises[it.exerciseId]?.muscleGroup }.distinct()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Pop.Maroon).padding(18.dp)) {
            Text(ProgramCalendar.dayName(day.dayOfWeek).uppercase(), style = MaterialTheme.typography.labelSmall, color = Pop.Cream.copy(alpha = 0.7f))
            Text(day.title, style = MaterialTheme.typography.headlineMedium, color = Pop.Cream)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StickerPill(plural(day.items.size, "exercise"), Pop.Lime, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
                StickerPill(plural(sets, "set"), Pop.Pink, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
                StickerPill("~${day.estimatedMinutes(exercises)} min", Pop.Tangerine, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
            }
            if (muscles.isNotEmpty()) Text(
                "Works: " + muscles.joinToString(" · ") { it.label }, style = MaterialTheme.typography.bodySmall,
                color = Pop.Cream.copy(alpha = 0.85f), modifier = Modifier.padding(top = 8.dp),
            )
            if (day.notes.isNotBlank()) Text("💡 ${day.notes}", style = MaterialTheme.typography.bodySmall, color = Pop.Cream, modifier = Modifier.padding(top = 6.dp))
        }
        day.items.forEachIndexed { i, item -> ExerciseCard(i + 1, item, exercises[item.exerciseId], openExercise) }
    }
}

@Composable
private fun ExerciseCard(index: Int, item: ItemTemplate, exercise: ExerciseEntity?, openExercise: ((String) -> Unit)?) {
    val timed = exercise?.trackingType == TrackingType.DURATION
    val group = exercise?.muscleGroup ?: MuscleGroup.OTHER
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Brand.Glass).border(1.5.dp, Brand.Stroke, shape)
            .then(if (openExercise != null && exercise != null) Modifier.clickable { openExercise(exercise.id) } else Modifier),
    ) {
        Box(Modifier.fillMaxWidth().height(190.dp).background(Pop.Maroon)) {
            if (exercise != null) ExerciseAnimatedGuide(exercise, Modifier.fillMaxSize(), frameMillis = 1000)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.55f)))))
            Box(
                Modifier.align(Alignment.TopStart).padding(12.dp).size(38.dp).clip(ScallopShape).background(Pop.Cream),
                contentAlignment = Alignment.Center,
            ) { Text("$index", style = MaterialTheme.typography.titleLarge, color = Pop.Maroon) }
            StickerPill(group.label.uppercase(), group.color, Modifier.align(Alignment.TopEnd).padding(12.dp), tilt = 3f, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
            Text(
                "▶ Start ↔ end position", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
            )
        }
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(exercise?.name ?: item.exerciseId, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (openExercise != null && exercise != null) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Full guide", tint = Brand.TextDim)
            }
            exercise?.let { e -> equipmentLabel(e.equipment).takeIf { it.isNotEmpty() }?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim) } }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Metric(formatTargets(item.targets, timed), if (timed) "time" else "sets × reps", Modifier.weight(1.3f))
                Metric(if (item.restSeconds > 0) formatSeconds(item.restSeconds) else "—", "rest", Modifier.weight(1f))
                Metric(item.targetWeightKg?.let { "${formatWeight(it)} kg" } ?: if (item.perSide) "Each side" else "Your pick", if (item.targetWeightKg != null) "weight" else "load", Modifier.weight(1f))
            }
            if (item.notes.isNotBlank()) Text(
                "📝 ${item.notes}", style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Pop.Lime.copy(alpha = 0.25f)).padding(10.dp),
            )
            val cues = exercise?.form?.checkpoints.orEmpty().take(2)
            if (cues.isNotEmpty()) {
                Text("FORM CUES", style = MaterialTheme.typography.labelSmall, color = Pop.Teal, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                cues.forEach { cue ->
                    Row(Modifier.padding(vertical = 2.dp)) {
                        Text("✓ ", style = MaterialTheme.typography.bodySmall, color = Pop.Teal)
                        Text("${cue.area}: ${cue.cue}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            exercise?.form?.mistakes?.firstOrNull()?.let {
                Row(Modifier.padding(top = 4.dp)) {
                    Text("✕ ", style = MaterialTheme.typography.bodySmall, color = Pop.Red)
                    Text("Avoid: $it", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                }
            }
            if (openExercise != null && exercise != null) Text(
                "Tap for the full guide, alternatives and breathing →", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun Metric(value: String, label: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Brand.GlassStrong).padding(vertical = 10.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = Brand.TextDim, maxLines = 1)
    }
}

@Composable
private fun WeekAtAGlance(days: List<DayTemplate>, exercises: Map<String, ExerciseEntity>, modifier: Modifier, onSelect: (Int) -> Unit) {
    GlassCard(modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Text("Week at a Glance", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp), modifier = Modifier.padding(bottom = 6.dp))
        (1..7).forEach { dow ->
            val day = days.firstOrNull { it.dayOfWeek == dow }?.takeIf { it.isTraining }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onSelect(dow) }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(ProgramCalendar.dayName(dow).take(3).uppercase(), style = MaterialTheme.typography.labelMedium, color = Brand.TextDim, modifier = Modifier.width(42.dp))
                if (day == null) {
                    Box(Modifier.size(34.dp).clip(ScallopShape).background(Pop.Lavender), contentAlignment = Alignment.Center) { Glyph("😴", 16.dp, tint = Color.White) }
                    Spacer(Modifier.width(10.dp))
                    Text("Rest", style = MaterialTheme.typography.labelLarge, color = Brand.TextDim)
                } else {
                    ScallopThumb(exercises[day.items.first().exerciseId], 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(day.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold))
                        Text(
                            day.items.joinToString(" • ") { exercises[it.exerciseId]?.name ?: it.exerciseId },
                            style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
