package com.gymfreak.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.repo.Goal
import com.gymfreak.app.data.repo.Sex
import com.gymfreak.app.data.seed.PlanTemplates
import com.gymfreak.app.domain.Energy
import com.gymfreak.app.ui.components.paceLabel
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.components.ArchShape
import com.gymfreak.app.ui.components.CloverShape
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.ScallopButton
import com.gymfreak.app.ui.components.ScallopShape
import com.gymfreak.app.ui.components.Starburst
import com.gymfreak.app.ui.components.StickerPill
import com.gymfreak.app.ui.components.contentFor
import com.gymfreak.app.ui.components.tick
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.Pop
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Decides whether the first-launch flow is needed; existing users with a profile skip it. */
class OnboardingGateViewModel(private val c: AppContainer) : ViewModel() {
    /** null while loading, then true when the getting-started flow should be shown. */
    val needsOnboarding = combine(c.settings.settings, c.profile.profile) { s, p -> (!s.onboardingDone && p.isEmpty) as Boolean? }
        .stateIn(this, null)
    val exercises = c.exercises.observeAll().map { list -> list.associateBy { it.id } }.stateIn(this, emptyMap())

    suspend fun finish(answers: OnboardingAnswers) {
        val current = c.profile.profile.first()
        c.profile.save(
            name = answers.name,
            age = answers.age,
            sex = answers.sex ?: Sex.UNSPECIFIED,
            heightCm = answers.heightCm.toDouble(),
            goal = answers.goal,
            experience = current.experience,
            targetWeightKg = current.targetWeightKg,
        )
        c.profile.logWeight(answers.weightKg)
        answers.templateId?.let { id -> PlanTemplates.all.firstOrNull { it.id == id } }
            ?.takeIf { com.gymfreak.app.data.premium.Premium.isProgramFree(it) }
            ?.let { c.plans.createFromTemplate(it, it.name) }
        c.settings.setOnboardingDone()
    }

    suspend fun skip() = c.settings.setOnboardingDone()
}

data class OnboardingAnswers(
    val name: String,
    val age: Int,
    val heightCm: Int,
    val weightKg: Double,
    val sex: Sex?,
    val goal: Goal?,
    /** Program to create and activate; null keeps the starter plan. */
    val templateId: String?,
)

/** Shows the getting-started flow on first launch, otherwise [content]. */
@Composable
fun OnboardingGate(content: @Composable () -> Unit) {
    val vm = appViewModel { c, _ -> OnboardingGateViewModel(c) }
    val needs by vm.needsOnboarding.collectAsStateWithLifecycle()
    val exercises by vm.exercises.collectAsStateWithLifecycle()
    var finishedNow by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    when {
        needs == null -> Box(Modifier.fillMaxSize().background(Brand.Night))
        needs == true && !finishedNow -> OnboardingScreen(
            exercises = exercises,
            onFinish = { answers -> scope.launch { vm.finish(answers); finishedNow = true } },
            onSkip = { scope.launch { vm.skip(); finishedNow = true } },
        )
        else -> content()
    }
}

private enum class Step { Welcome, Name, Age, Height, Weight, Gender, Focus, Ready }

private fun frames(name: String) = listOf("file:///android_asset/exercises/img/${name}_0.webp", "file:///android_asset/exercises/img/${name}_1.webp")

@Composable
fun OnboardingScreen(exercises: Map<String, com.gymfreak.app.data.db.ExerciseEntity>, onFinish: (OnboardingAnswers) -> Unit, onSkip: () -> Unit) {
    var step by rememberSaveable { mutableStateOf(Step.Welcome) }
    var name by rememberSaveable { mutableStateOf("") }
    var age by rememberSaveable { mutableIntStateOf(25) }
    var height by rememberSaveable { mutableIntStateOf(170) }
    var weight by rememberSaveable { mutableFloatStateOf(70f) }
    var sex by rememberSaveable { mutableStateOf<Sex?>(null) }
    var goal by rememberSaveable { mutableStateOf<Goal?>(null) }
    // New users start on Basic, so the default is the best free program for the goal (null = keep the starter plan).
    var templateId by rememberSaveable(goal) {
        mutableStateOf<String?>(com.gymfreak.app.data.premium.Premium.bestAvailable(goal, com.gymfreak.app.data.premium.Tier.BASIC).id.takeIf { it != PlanTemplates.foundation.id })
    }
    var previewId by rememberSaveable { mutableStateOf<String?>(null) }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val questionSteps = Step.entries.filter { it != Step.Welcome && it != Step.Ready }
    val canContinue = when (step) {
        Step.Name -> name.isNotBlank()
        Step.Gender -> sex != null
        Step.Focus -> goal != null
        else -> true
    }
    fun next() {
        haptics.tick()
        if (step == Step.Ready) onFinish(OnboardingAnswers(name.trim(), age, height, (weight * 10).roundToInt() / 10.0, sex, goal, templateId))
        else step = Step.entries[step.ordinal + 1]
    }
    fun back() { if (step.ordinal > 0) step = Step.entries[step.ordinal - 1] }
    BackHandler(enabled = step != Step.Welcome) { back() }
    PlanTemplates.all.firstOrNull { it.id == previewId }?.let { preview ->
        BackHandler { previewId = null }
        com.gymfreak.app.ui.plan.ProgramDetailContent(
            template = preview,
            exercises = exercises,
            onBack = { previewId = null },
            useLabel = when {
                !com.gymfreak.app.data.premium.Premium.isProgramFree(preview) -> "★ Premium program · back"
                templateId == preview.id || (templateId == null && preview == PlanTemplates.foundation) -> "Keep this plan"
                else -> "Choose this plan"
            },
            onUse = {
                if (com.gymfreak.app.data.premium.Premium.isProgramFree(preview)) templateId = preview.id.takeIf { preview != PlanTemplates.foundation }
                previewId = null
            },
            openExercise = null,
        )
        return
    }

    Column(Modifier.fillMaxSize().background(Brand.Night).statusBarsPadding().navigationBarsPadding().imePadding()) {
        if (step != Step.Welcome) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                ScallopButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", ::back, size = 42.dp)
                Spacer(Modifier.width(14.dp))
                val index = questionSteps.indexOf(step)
                if (index >= 0) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        questionSteps.indices.forEach { i ->
                            val fill by animateColorAsState(if (i <= index) Brand.Ember else Brand.Stroke, tween(250), label = "seg")
                            Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(fill))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("${index + 1}/${questionSteps.size}", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
                } else Spacer(Modifier.weight(1f))
            }
        }
        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                (slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(260)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(180)))
            },
            label = "onboarding",
        ) { s ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
                when (s) {
                    Step.Welcome -> WelcomePage(onSkip)
                    Step.Name -> NamePage(name, { name = it.take(40) }, onDone = { if (name.isNotBlank()) next() })
                    Step.Age -> NumberPage(
                        eyebrow = "About you", title = "How old\nare you?", photo = "jump_rope", shape = ArchShape, sticker = "🎂 Age",
                        stickerColor = Pop.Pink, value = age.toFloat(), range = 10f..90f, step = 1f, unit = "years",
                        hint = "Shown on your profile. Stays on this phone.", format = { it.roundToInt().toString() },
                    ) { age = it.roundToInt() }
                    Step.Height -> NumberPage(
                        eyebrow = "Body", title = "How tall\nare you?", photo = "pull_up", shape = CloverShape, sticker = "📏 Height",
                        stickerColor = Pop.Tangerine, value = height.toFloat(), range = 120f..220f, step = 1f, unit = "cm",
                        hint = feetInches(height), format = { it.roundToInt().toString() },
                    ) { height = it.roundToInt() }
                    Step.Weight -> NumberPage(
                        eyebrow = "Body", title = "What's your\nweight?", photo = "deadlift", shape = ScallopShape, sticker = "⚖️ Weight",
                        stickerColor = Pop.Lime, value = weight, range = 35f..200f, step = 0.5f, unit = "kg",
                        hint = "≈ ${(weight * 2.20462f).roundToInt()} lb · logged as today's weigh-in",
                        format = { if (it % 1f == 0f) it.roundToInt().toString() else "%.1f".format(it) },
                    ) { weight = it }
                    Step.Gender -> GenderPage(sex) { sex = it }
                    Step.Focus -> FocusPage(goal) { goal = it }
                    Step.Ready -> ReadyPage(name.trim(), age, height, weight, sex, goal, templateId, onPreview = { previewId = it }) { templateId = it }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        GradientButton(
            when (step) {
                Step.Welcome -> "Get Started"
                Step.Ready -> "Let's Go"
                else -> "Continue"
            },
            ::next,
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
            enabled = canContinue,
            height = 56.dp,
        )
    }
}

private fun feetInches(cm: Int): String {
    val totalIn = (cm / 2.54).roundToInt()
    return "≈ ${totalIn / 12} ft ${totalIn % 12} in"
}

/** Two-frame exercise photo that loops like a GIF, clipped to an organic shape. */
@Composable
private fun LoopingPhoto(name: String, shape: Shape, modifier: Modifier, frameMillis: Long = 900) {
    val models = remember(name) { frames(name) }
    var index by remember(name) { mutableIntStateOf(0) }
    LaunchedEffect(name) { while (true) { delay(frameMillis); index = 1 - index } }
    Box(modifier.clip(shape).background(Pop.Maroon)) {
        Crossfade(models[index], animationSpec = tween(380), label = "frame") { model ->
            AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Pop.Maroon.copy(alpha = 0.25f)))))
    }
}

/** Gentle floating motion for stickers. */
@Composable
private fun Modifier.bob(delayMs: Int = 0, amount: Dp = 6.dp): Modifier {
    val t by rememberInfiniteTransition(label = "bob").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(1600, delayMillis = delayMs, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "y",
    )
    return this.offset(y = amount * t)
}

@Composable
private fun HeroArt(photo: String, shape: Shape, sticker: String, stickerColor: Color, modifier: Modifier = Modifier, burst: Color = Pop.Lime, extra: @Composable BoxScope.() -> Unit = {}) {
    val spin by rememberInfiniteTransition(label = "burst").animateFloat(0f, 360f, infiniteRepeatable(tween(40_000, easing = androidx.compose.animation.core.LinearEasing)), label = "r")
    Box(modifier.fillMaxWidth().height(250.dp), contentAlignment = Alignment.Center) {
        Starburst(burst, Modifier.size(220.dp).rotate(spin))
        LoopingPhoto(photo, shape, Modifier.size(width = 190.dp, height = 210.dp))
        StickerPill(sticker, stickerColor, Modifier.align(Alignment.TopStart).padding(top = 18.dp).bob(), tilt = -6f)
        extra()
    }
}

@Composable
private fun ColumnScope.Heading(eyebrow: String, title: String, subtitle: String? = null) {
    Text(eyebrow.uppercase(), style = MaterialTheme.typography.labelSmall, color = Pop.Teal, modifier = Modifier.padding(top = 8.dp))
    Text(title, style = MaterialTheme.typography.displaySmall.copy(lineHeight = 40.sp), modifier = Modifier.padding(top = 4.dp))
    if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim, modifier = Modifier.padding(top = 6.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.WelcomePage(onSkip: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
        Text(
            "Skip", style = MaterialTheme.typography.labelLarge, color = Brand.TextDim,
            modifier = Modifier.clip(CircleShape).clickable(onClick = onSkip).padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
    Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
        val spin by rememberInfiniteTransition(label = "burst").animateFloat(0f, 360f, infiniteRepeatable(tween(36_000, easing = androidx.compose.animation.core.LinearEasing)), label = "r")
        Starburst(Pop.Lime, Modifier.size(260.dp).rotate(spin))
        LoopingPhoto("barbell_squat", ArchShape, Modifier.size(width = 200.dp, height = 250.dp))
        StickerPill("🔥 Track every rep", Pop.Pink, Modifier.align(Alignment.TopStart).padding(top = 24.dp).bob(), tilt = -6f)
        StickerPill("⏱ Smart rest", Pop.Tangerine, Modifier.align(Alignment.CenterEnd).bob(400), tilt = 4f)
        StickerPill("💪 Your plan", Pop.Teal, Modifier.align(Alignment.BottomStart).padding(bottom = 24.dp).bob(800), tilt = -4f)
    }
    Text("Feel\nStrong", style = MaterialTheme.typography.displayLarge, modifier = Modifier.padding(top = 8.dp))
    FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Strength" to Pop.Teal, "Cardio" to Pop.Lime, "Muscle Gain" to Pop.Maroon, "Fat Loss" to Pop.Tangerine, "Mobility" to Pop.Lavender).forEach { (t, c) ->
            StickerPill(t.uppercase(), c)
        }
    }
    Text(
        "A quick setup so your plan, rest timers and stats fit you. Everything stays on your phone.",
        style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim, modifier = Modifier.padding(top = 16.dp),
    )
}

@Composable
private fun ColumnScope.NamePage(name: String, onChange: (String) -> Unit, onDone: () -> Unit) {
    HeroArt("push_up", CloverShape, "👋 Hello!", Pop.Pink, extra = {
        if (name.isNotBlank()) StickerPill(
            "Hi, ${name.trim().substringBefore(' ')}!", Pop.Tangerine,
            Modifier.align(Alignment.BottomEnd).padding(bottom = 22.dp).bob(300), tilt = 4f,
        )
    })
    Heading("Let's get to know you", "What should\nwe call you?")
    OutlinedTextField(
        value = name,
        onValueChange = onChange,
        placeholder = { Text("Your name", style = MaterialTheme.typography.headlineSmall, color = Brand.TextDim.copy(alpha = 0.6f)) },
        textStyle = MaterialTheme.typography.headlineSmall,
        singleLine = true,
        shape = RoundedCornerShape(20.dp),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { onDone() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Brand.Glass, unfocusedContainerColor = Brand.Glass,
            focusedBorderColor = Brand.Ember, unfocusedBorderColor = Brand.Stroke, cursorColor = Brand.Ember,
        ),
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
    )
}

@Composable
private fun ColumnScope.NumberPage(
    eyebrow: String,
    title: String,
    photo: String,
    shape: Shape,
    sticker: String,
    stickerColor: Color,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    unit: String,
    hint: String,
    format: (Float) -> String,
    onChange: (Float) -> Unit,
) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    fun set(v: Float) {
        val snapped = ((v / step).roundToInt() * step).coerceIn(range)
        if (snapped != value) { haptics.tick(); onChange(snapped) }
    }
    HeroArt(photo, shape, sticker, stickerColor)
    Heading(eyebrow, title)
    Column(
        Modifier.fillMaxWidth().padding(top = 18.dp).clip(RoundedCornerShape(24.dp)).background(Brand.Glass)
            .border(1.5.dp, Brand.Stroke, RoundedCornerShape(24.dp)).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton(Icons.Rounded.Remove, "Decrease") { set(value - step) }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
                AnimatedContent(format(value), label = "num") { text ->
                    Text(text, style = MaterialTheme.typography.displayLarge)
                }
                Text(" $unit", style = MaterialTheme.typography.titleLarge, color = Brand.TextDim, modifier = Modifier.padding(bottom = 10.dp))
            }
            StepButton(Icons.Rounded.Add, "Increase") { set(value + step) }
        }
        Slider(
            value = value,
            onValueChange = ::set,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Brand.Ember, activeTrackColor = Brand.Ember, inactiveTrackColor = Brand.GlassStrong,
                activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
        Text(hint, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, textAlign = TextAlign.Center)
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(46.dp).clip(ScallopShape).background(Pop.Pink).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = Pop.Maroon) }
}

@Composable
private fun ColumnScope.GenderPage(selected: Sex?, onSelect: (Sex) -> Unit) {
    HeroArt("dumbbell_bicep_curl", ArchShape, "✨ You", Pop.Lavender)
    Heading("About you", "What's your\ngender?", "Shown on your profile. Pick whatever you're comfortable with.")
    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChoiceCard("Male", "♂", Pop.Teal, selected == Sex.MALE, Modifier.weight(1f)) { onSelect(Sex.MALE) }
            ChoiceCard("Female", "♀", Pop.Pink, selected == Sex.FEMALE, Modifier.weight(1f)) { onSelect(Sex.FEMALE) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChoiceCard("Other", "⚧", Pop.Lavender, selected == Sex.OTHER, Modifier.weight(1f)) { onSelect(Sex.OTHER) }
            ChoiceCard("Prefer not\nto say", "🤐", Pop.Tangerine, selected == Sex.UNSPECIFIED, Modifier.weight(1f)) { onSelect(Sex.UNSPECIFIED) }
        }
    }
}

@Composable
private fun ChoiceCard(label: String, symbol: String, color: Color, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1.03f else 1f, label = "pick")
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier.scale(scale).height(118.dp).clip(shape).background(if (selected) color else Brand.Glass)
            .border(if (selected) 0.dp else 1.5.dp, Brand.Stroke, shape).clickable(onClick = onClick).padding(14.dp),
    ) {
        Box(
            Modifier.size(44.dp).clip(ScallopShape).background(if (selected) Pop.Cream else color),
            contentAlignment = Alignment.Center,
        ) { Text(symbol, style = MaterialTheme.typography.titleLarge, color = if (selected) Pop.Maroon else contentFor(color)) }
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(label.uppercase(), style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 21.sp), color = if (selected) contentFor(color) else Brand.Text, modifier = Modifier.weight(1f))
            if (selected) Icon(Icons.Rounded.Check, null, tint = contentFor(color), modifier = Modifier.size(20.dp))
        }
    }
}

private data class FocusOption(val goal: Goal, val title: String, val body: String, val photo: String, val color: Color)

private val focusOptions = listOf(
    FocusOption(Goal.BUILD_MUSCLE, "Build Muscle", "Hypertrophy splits, progressive volume", "barbell_bench_press", Pop.Lime),
    FocusOption(Goal.LOSE_FAT, "Lose Weight", "Burn more, keep strength, stay consistent", "treadmill_jog", Pop.Tangerine),
    FocusOption(Goal.GET_STRONGER, "Get Stronger", "Heavy compound lifts, lower reps", "deadlift", Pop.Pink),
    FocusOption(Goal.ENDURANCE, "Endurance", "Cardio engine and work capacity", "rowing_machine", Pop.Teal),
    FocusOption(Goal.STAY_FIT, "Stay Fit", "Balanced training for everyday health", "plank", Pop.Lavender),
)

@Composable
private fun ColumnScope.FocusPage(selected: Goal?, onSelect: (Goal) -> Unit) {
    Heading("Your goal", "What's your\nworkout focus?", "Pick the one that matters most right now. You can change it later.")
    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        focusOptions.forEach { o ->
            val active = selected == o.goal
            val shape = RoundedCornerShape(24.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape).background(if (active) o.color else Brand.Glass)
                    .border(if (active) 0.dp else 1.5.dp, Brand.Stroke, shape).clickable { onSelect(o.goal) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LoopingPhoto(o.photo, ScallopShape, Modifier.size(66.dp), frameMillis = if (active) 650 else 1300)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(o.title.uppercase(), style = MaterialTheme.typography.titleLarge, color = if (active) contentFor(o.color) else Brand.Text)
                    Text(o.body, style = MaterialTheme.typography.bodySmall, color = if (active) contentFor(o.color).copy(alpha = 0.8f) else Brand.TextDim)
                }
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(if (active) Pop.Maroon else Color.Transparent)
                        .border(2.dp, if (active) Color.Transparent else Brand.TextDim.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) { if (active) Icon(Icons.Rounded.Check, null, tint = Pop.Lime, modifier = Modifier.size(16.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.ReadyPage(name: String, age: Int, height: Int, weight: Float, sex: Sex?, goal: Goal?, templateId: String?, onPreview: (String) -> Unit, onPick: (String?) -> Unit) {
    val option = focusOptions.firstOrNull { it.goal == goal }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val pop by animateFloatAsState(if (shown) 1f else 0.6f, androidx.compose.animation.core.spring(dampingRatio = 0.45f), label = "pop")
    HeroArt(option?.photo ?: "barbell_squat", ArchShape, "🎉 All set", Pop.Pink, modifier = Modifier.scale(pop), burst = option?.color ?: Pop.Lime) {
        StickerPill("${option?.title ?: "Your plan"} mode", Pop.Teal, Modifier.align(Alignment.BottomEnd).padding(bottom = 22.dp).bob(300), tilt = 4f)
    }
    Heading("You're ready", "Let's get strong,\n${name.ifBlank { "athlete" }}!")
    FlowRow(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StickerPill("🎂 $age yrs", Pop.Pink, tilt = -2f)
        StickerPill("📏 $height cm", Pop.Tangerine, tilt = 2f)
        StickerPill("⚖️ ${if (weight % 1f == 0f) weight.roundToInt().toString() else "%.1f".format(weight)} kg", Pop.Lime, tilt = -3f)
        option?.let { StickerPill("🎯 ${it.title}", it.color, tilt = 3f) }
    }
    val picked = PlanTemplates.all.firstOrNull { it.id == templateId }
    val energy = Energy.plan(weight.toDouble(), height.toDouble(), age, sex ?: Sex.UNSPECIFIED, goal, picked?.trainingDays ?: 5)
    Column(
        Modifier.fillMaxWidth().padding(top = 18.dp).clip(RoundedCornerShape(24.dp)).background(Pop.Maroon).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("YOUR DAILY TARGETS", style = MaterialTheme.typography.labelSmall, color = Pop.Cream.copy(alpha = 0.75f))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                if (energy.intakeMin == energy.intakeMax) "${energy.intakeMin}" else "${energy.intakeMin}–${energy.intakeMax}",
                style = MaterialTheme.typography.displaySmall, color = Pop.Cream,
            )
            Text(" kcal to eat", style = MaterialTheme.typography.titleMedium, color = Pop.Cream.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 6.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StickerPill("🔥 Burn ~${energy.dailyBurnGoal} kcal/day", Pop.Tangerine, style = MaterialTheme.typography.labelMedium, horizontal = 10.dp, vertical = 3.dp)
            StickerPill("BMI ${"%.1f".format(energy.bmi)}", Pop.Lime, style = MaterialTheme.typography.labelMedium, horizontal = 10.dp, vertical = 3.dp)
        }
        Text(
            "${energy.strategy.label} · maintenance ${energy.maintenance} kcal",
            style = MaterialTheme.typography.labelMedium, color = Pop.Lime,
        )
        Text(energy.reason, style = MaterialTheme.typography.bodySmall, color = Pop.Cream.copy(alpha = 0.85f))
        energy.caution?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Pop.Pink) }
    }
    Text("YOUR PLAN", style = MaterialTheme.typography.labelSmall, color = Pop.Teal, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
    val bestFree = com.gymfreak.app.data.premium.Premium.bestAvailable(goal, com.gymfreak.app.data.premium.Tier.BASIC)
    val options = (PlanTemplates.forGoal(goal).take(3) + bestFree).distinct().filter { it != PlanTemplates.foundation }
        .sortedBy { if (com.gymfreak.app.data.premium.Premium.isProgramFree(it)) 0 else 1 }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { t ->
            val free = com.gymfreak.app.data.premium.Premium.isProgramFree(t)
            PlanOption(
                t.name, "${t.trainingDays} days/wk · ${t.totalWeeks} weeks · ${t.level}", best = t == bestFree, selected = templateId == t.id,
                locked = !free, onPreview = { onPreview(t.id) },
            ) { if (free) onPick(t.id) else onPreview(t.id) }
        }
        PlanOption("Keep the starter plan", "6 Week Foundation, 5 days/wk", best = bestFree == PlanTemplates.foundation, selected = templateId == null, onPreview = { onPreview(PlanTemplates.foundation.id) }) { onPick(null) }
    }
    Text(
        "★ Premium programs can be unlocked later from Plans. Plans are based on r/Fitness, NHS, CDC and coach-published programs; see the sources in Plans → Program Library. Calorie numbers are estimates, so adjust them as you go.",
        style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(top = 14.dp),
    )
}

@Composable
private fun PlanOption(title: String, subtitle: String, best: Boolean, selected: Boolean, onPreview: () -> Unit, locked: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (selected) Pop.Lime else Brand.Glass)
            .border(if (selected) 0.dp else 1.5.dp, Brand.Stroke, shape).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title.uppercase(), style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp), color = if (selected) Pop.Maroon else Brand.Text)
                if (best) StickerPill("BEST MATCH", if (selected) Pop.Maroon else Pop.Lime, Modifier.padding(start = 8.dp), tilt = 2f, style = MaterialTheme.typography.labelSmall, horizontal = 8.dp, vertical = 2.dp)
                if (locked) com.gymfreak.app.ui.premium.PremiumBadge(Modifier.padding(start = 8.dp))
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = if (selected) Pop.Maroon.copy(alpha = 0.8f) else Brand.TextDim)
            Text(
                "View plan ›", style = MaterialTheme.typography.labelMedium, color = if (selected) Pop.Maroon else Pop.Teal,
                modifier = Modifier.padding(top = 6.dp).clip(CircleShape).clickable(onClick = onPreview)
                    .background(if (selected) Pop.Cream.copy(alpha = 0.6f) else Pop.Teal.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(if (selected) Pop.Maroon else Color.Transparent)
                .border(2.dp, if (selected) Color.Transparent else Brand.TextDim.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (selected) Icon(Icons.Rounded.Check, null, tint = Pop.Lime, modifier = Modifier.size(14.dp)) }
    }
}
