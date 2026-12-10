package com.gymfreak.app.ui.session

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.data.db.SessionKind
import com.gymfreak.app.data.db.SetOrigin
import com.gymfreak.app.data.db.SetLogEntity
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.domain.formatSeconds
import com.gymfreak.app.domain.formatWeight
import com.gymfreak.app.domain.Metric
import com.gymfreak.app.domain.Metrics
import com.gymfreak.app.domain.plural
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.ConfirmDialog
import com.gymfreak.app.ui.components.ExerciseThumb
import com.gymfreak.app.ui.components.GlassButton
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.GlassIconButton
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.ProgressRing
import com.gymfreak.app.ui.components.Tag
import com.gymfreak.app.ui.components.popOn
import com.gymfreak.app.ui.components.success
import com.gymfreak.app.ui.components.tick
import androidx.compose.ui.platform.LocalHapticFeedback
import com.gymfreak.app.ui.components.brush
import com.gymfreak.app.ui.components.emoji
import com.gymfreak.app.ui.components.glassFieldColors
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.Pop
import com.gymfreak.app.ui.components.ScallopButton
import com.gymfreak.app.ui.components.StickerPill
import com.gymfreak.app.ui.components.CloverShape
import com.gymfreak.app.ui.components.color
import androidx.compose.material.icons.rounded.Info
import com.gymfreak.app.ui.theme.Tokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SessionScreen(onBack: () -> Unit, onFinished: (Long) -> Unit, openExercise: (String) -> Unit) {
    val vm = appViewModel { c, h -> SessionViewModel(c, h) }
    val data by vm.session.collectAsStateWithLifecycle()
    val exercises by vm.exercises.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val timer by vm.timer.collectAsStateWithLifecycle()
    val recentIds by vm.recentIds.collectAsStateWithLifecycle()
    val adsReady by com.gymfreak.app.ads.Ads.ready.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var finishDialog by rememberSaveable { mutableStateOf(false) }
    var deleteDialog by rememberSaveable { mutableStateOf(false) }
    var picker by rememberSaveable { mutableStateOf<SetOrigin?>(null) }
    var howTo by rememberSaveable { mutableStateOf<String?>(null) }
    var replaceOrder by rememberSaveable { mutableStateOf<Int?>(null) }
    val d = data ?: return
    val finished = d.session.finishedAt != null
    val groups = d.sets.groupBy { it.exerciseOrder }.toSortedMap().values.map { sets -> sets.sortedBy { it.setIndex } }
    val planned = groups.filter { it.first().origin == SetOrigin.PLANNED }
    val main = groups.filter { it.first().origin != SetOrigin.EXTRA }
    val extras = groups.filter { it.first().origin == SetOrigin.EXTRA }
    val countable = d.sets.filterNot { it.skipped }
    val doneSets = countable.count { it.completed }
    val volume = countable.filter { it.completed }.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) }
    val plannedDone = planned.isNotEmpty() && planned.all { block -> block.all { it.completed || it.skipped } }
    val extraMuscles = extras.mapNotNull { it.first().muscleGroup }.distinct()
    val showRestAd = timer?.isRest == true &&
        com.gymfreak.app.ui.premium.LocalTier.current == com.gymfreak.app.data.premium.Tier.BASIC &&
        adsReady

    val view = LocalView.current
    DisposableEffect(finished, settings.keepScreenOn) {
        view.keepScreenOn = !finished && settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(finished) { while (!finished) { now = System.currentTimeMillis(); delay(1000) } }
    BackHandler(enabled = timer != null) { vm.stopTimer() }

    val blockContent: @Composable (List<SetLogEntity>, Modifier) -> Unit = { sets, modifier ->
        val order = sets.first().exerciseOrder
        ExerciseBlock(
            sets = sets,
            exercise = exercises[sets.first().exerciseId],
            finished = finished,
            onUpdate = vm::update,
            onToggle = vm::toggle,
            onStartWork = vm::startWork,
            onAddSet = { vm.addSet(sets.last()) },
            onDeleteSet = vm::deleteSet,
            onRemove = { vm.removeExercise(order) },
            onSkip = { vm.setSkipped(order, it) },
            onRepeat = { vm.repeat(order) },
            onReplace = { replaceOrder = order },
            onGuide = { howTo = sets.first().exerciseId },
            modifier = modifier,
        )
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = when {
                    showRestAd -> 380.dp
                    timer != null -> 220.dp
                    else -> 40.dp
                },
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                val focus = groups.firstOrNull { group -> group.any { !it.completed && !it.skipped } } ?: groups.lastOrNull()
                val focusExercise = focus?.firstOrNull()?.let { exercises[it.exerciseId] }
                val focusIndex = focus?.firstOrNull()?.exerciseOrder?.let { order -> groups.indexOfFirst { it.first().exerciseOrder == order } } ?: 0
                SessionHero(
                    title = d.session.title,
                    exercise = focusExercise,
                    exerciseIndex = focusIndex + 1,
                    exerciseCount = groups.size,
                    doneSets = doneSets,
                    totalSets = countable.size,
                    weekNumber = d.session.weekNumber,
                    dateLabel = if (finished) ProgramCalendar.format(d.session.epochDay, "EEEE, d MMM yyyy") else null,
                    elapsedSeconds = ((now - d.session.startedAt) / 1000).toInt(),
                    finished = finished,
                    menu = menu,
                    onBack = onBack,
                    onGuide = { focusExercise?.let { howTo = it.id } },
                    onMenu = { menu = it },
                    onDelete = { menu = false; deleteDialog = true },
                    onDismissMenu = { menu = false },
                )
            }
            item {
                SummaryCard(doneSets, d.sets.size, volume)
                if (d.session.avgHr != null || d.session.kcal != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    d.session.avgHr?.let { Tag("$it bpm avg", emoji = "❤️") }
                    d.session.maxHr?.let { Tag("max $it", emoji = "📈") }
                    d.session.kcal?.let { Tag("${it.toInt()} kcal", emoji = "🔥") }
                }
            }
            items(main, key = { it.first().exerciseOrder }) { sets ->
                blockContent(sets, Modifier.animateItem())
            }
            if (!finished && plannedDone && extras.isEmpty() && d.session.kind != SessionKind.EXTRA) item {
                ExtraPrompt(onClick = { picker = SetOrigin.EXTRA })
            }
            if (extras.isNotEmpty()) {
                item {
                    Text(
                        "EXTRA · " + extraMuscles.joinToString(" & ") { it.label }.ifEmpty { "Bonus work" },
                        style = MaterialTheme.typography.labelLarge,
                        color = Tokens.Orange,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                    )
                }
                items(extras, key = { it.first().exerciseOrder }) { sets ->
                    blockContent(
                        sets,
                        Modifier.animateItem().border(1.dp, Tokens.Orange.copy(alpha = 0.45f), MaterialTheme.shapes.large),
                    )
                }
            }
            if (!finished) item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton(
                        "Add exercise",
                        { picker = if (d.session.kind == SessionKind.EXTRA) SetOrigin.EXTRA else SetOrigin.ADDED },
                        Modifier.weight(1f),
                        icon = Icons.Rounded.Add,
                        color = Brand.Ember,
                    )
                    if (d.session.kind != SessionKind.EXTRA) GlassButton(
                        "Extra muscle",
                        { picker = SetOrigin.EXTRA },
                        Modifier.weight(1f),
                        icon = Icons.Rounded.Add,
                        color = Tokens.Orange,
                    )
                }
            }
            if (!finished) item {
                GradientButton(
                    "Finish workout",
                    { if (doneSets == 0) deleteDialog = true else finishDialog = true },
                    Modifier.fillMaxWidth(),
                    emoji = "🏁",
                    height = 62.dp,
                )
            } else if (d.session.notes.isNotBlank()) item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glyph("📝", 16.dp, Modifier.padding(end = 8.dp), tint = Brand.TextDim)
                        Text(d.session.notes, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = timer != null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(140)) { it } + fadeIn(tween(120)),
            exit = slideOutVertically(tween(120)) { it } + fadeOut(tween(90)),
        ) {
            timer?.let {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (it.isRest) {
                        com.gymfreak.app.ui.premium.AdBanner(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        )
                    }
                    TimerPanel(
                        it,
                        onAdjust = vm::adjustTimer,
                        onPause = vm::togglePause,
                        onSkip = vm::stopTimer,
                    )
                }
            }
        }
    }

    picker?.let { origin ->
        val extra = origin == SetOrigin.EXTRA
        ExercisePickerSheet(
            title = if (extra) "Add an extra muscle" else "Add exercise",
            subtitle = if (extra) "Choose a muscle group, then pick the exercises." else "Recent exercises first. Pick one or more.",
            all = exercises.values.sortedBy { it.name },
            recentIds = recentIds,
            inSession = d.sets.mapTo(HashSet()) { it.exerciseId },
            initialMuscle = if (extra) null else groups.lastOrNull()?.first()?.muscleGroup,
            requireMuscle = extra,
            confirmLabel = { n -> if (n == 0) "Select exercises" else "Add ${plural(n, "exercise")}" },
            onDismiss = { picker = null },
            onConfirm = { ids -> vm.addExercises(ids, origin); picker = null },
        )
    }
    howTo?.let { id ->
        exercises[id]?.let { exercise ->
            HowToSheet(
                exercise = exercise,
                library = exercises,
                animated = settings.animatedGuides,
                onDismiss = { howTo = null },
                openFullGuide = { howTo = null; openExercise(id) },
            )
        }
    }
    replaceOrder?.let { order ->
        groups.firstOrNull { it.first().exerciseOrder == order }?.first()?.let { first ->
            ReplaceSheet(
                exerciseName = first.exerciseName,
                suggestions = remember(first.exerciseId) { vm.replacementsFor(first.exerciseId) },
                all = exercises.values.sortedBy { it.name },
                excludeId = first.exerciseId,
                onDismiss = { replaceOrder = null },
                onPick = { vm.replace(order, it); replaceOrder = null },
            )
        }
    }

    if (finishDialog) {
        var notes by rememberSaveable { mutableStateOf("") }
        val skipped = d.sets.count { it.skipped }
        AlertDialog(
            onDismissRequest = { finishDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.extraLarge,
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Glyph("🏆", 46.dp, tint = Brand.Ember)
                    Text("Finish workout?", style = MaterialTheme.typography.headlineSmall)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Tag(formatClock(((System.currentTimeMillis() - d.session.startedAt) / 1000).toInt()), emoji = "⏱️")
                        Tag(plural(doneSets, "set"), emoji = "✅")
                        if (volume > 0) Tag("${formatWeight(volume)} kg", emoji = "🏋️")
                    }
                    val open = countable.size - doneSets
                    if (open > 0) Text("${plural(open, "set")} not ticked won't count in your progress.", style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim)
                    if (skipped > 0) Text("${plural(skipped, "set")} skipped.", style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim)
                    OutlinedTextField(notes, { notes = it }, label = { Text("How did it feel?") }, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                GradientButton("Finish", { scope.launch { vm.finish(notes.trim()); finishDialog = false; onFinished(vm.sessionId) } }, height = 46.dp)
            },
            dismissButton = { TextButton(onClick = { finishDialog = false }) { Text("Keep going", color = Brand.TextDim) } },
        )
    }
    if (deleteDialog) ConfirmDialog(
        if (finished) "Delete this workout?" else if (doneSets == 0) "Nothing logged yet" else "Discard this workout?",
        if (finished) "All sets and the points this workout earned will be removed."
        else if (doneSets == 0) "No set is ticked, so there is nothing to save. Discard this workout?"
        else "All sets logged in this session will be removed.",
        if (finished) "Delete" else "Discard",
        onConfirm = { scope.launch { vm.delete(); onBack() } },
        onDismiss = { deleteDialog = false },
    )
}

@Composable
private fun ExtraPrompt(onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Tokens.Orange.copy(alpha = 0.12f))
            .border(1.dp, Tokens.Orange.copy(alpha = 0.5f), MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph("✨", 28.dp, tint = Tokens.Orange)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Planned work wrapped", style = MaterialTheme.typography.titleMedium)
            Text("Got more in the tank? Add an extra muscle group.", style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim)
        }
        Icon(Icons.Rounded.Add, "Add extra muscle", tint = Tokens.Orange)
    }
}

/** Feel Strong live-training stage: timer bar, clover-masked exercise photo and a lime metric pill. */
@Composable
private fun SessionHero(
    title: String,
    exercise: ExerciseEntity?,
    exerciseIndex: Int,
    exerciseCount: Int,
    doneSets: Int,
    totalSets: Int,
    weekNumber: Int?,
    dateLabel: String?,
    elapsedSeconds: Int,
    finished: Boolean,
    menu: Boolean,
    onBack: () -> Unit,
    onGuide: () -> Unit,
    onMenu: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onDismissMenu: () -> Unit,
) {
    val progress = if (totalSets == 0) 0f else doneSets.toFloat() / totalSets
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            ScallopButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (finished) dateLabel ?: "Workout complete" else formatClock(elapsedSeconds),
                    style = if (finished) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleLarge, maxLines = 1,
                )
                Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(Brand.Stroke)) {
                    Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(6.dp).clip(CircleShape).background(Pop.Lime))
                }
            }
            Box {
                ScallopButton(Icons.Rounded.MoreHoriz, "More", { onMenu(true) })
                DropdownMenu(menu, onDismissRequest = onDismissMenu, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    DropdownMenuItem(
                        text = { Text(if (finished) "Delete workout" else "Discard workout") },
                        onClick = onDelete,
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (finished) title else "Workout In Progress",
                style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            val tag = exercise?.muscleGroup?.label ?: weekNumber?.let { "Week $it" }
            if (tag != null) StickerPill(tag.uppercase(), exercise?.muscleGroup?.color ?: Pop.Teal, style = MaterialTheme.typography.labelMedium, horizontal = 12.dp, vertical = 4.dp)
        }
        Box(Modifier.fillMaxWidth().height(250.dp).clip(CloverShape).background(Color(0xFF1A1314))) {
            exercise?.let { ExerciseThumb(it, size = null, modifier = Modifier.fillMaxSize(), shape = CloverShape) }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.7f)))
                )
            )
            Column(Modifier.align(Alignment.TopCenter).padding(top = 16.dp, start = 48.dp, end = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (finished) "$doneSets sets completed" else exercise?.name ?: title,
                    style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                if (!finished && exerciseCount > 0) StickerPill(
                    "EXERCISE $exerciseIndex OF $exerciseCount", Pop.Tangerine, Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.labelMedium, horizontal = 12.dp, vertical = 2.dp,
                )
            }
            if (!finished && exercise != null) Box(
                Modifier.align(Alignment.TopStart).padding(14.dp).size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))
                    .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape).clickable(onClick = onGuide),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Info, "How to do this exercise", tint = Color.White, modifier = Modifier.size(18.dp)) }
            Box(
                Modifier.align(Alignment.Center).size(46.dp).clip(CircleShape).background(Pop.Cream),
                contentAlignment = Alignment.Center,
            ) {
                if (finished) Icon(Icons.Rounded.Check, null, tint = Pop.Maroon)
                else Text("$exerciseIndex", style = MaterialTheme.typography.headlineSmall, color = Pop.Maroon)
            }
        }
        if (!finished) Row(
            Modifier.fillMaxWidth().clip(CircleShape).background(Pop.Lime).padding(vertical = 9.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$doneSets / $totalSets sets", style = MaterialTheme.typography.labelMedium, color = Pop.Maroon)
            Box(Modifier.width(1.dp).height(14.dp).background(Pop.Maroon.copy(alpha = 0.3f)))
            Text("${(progress * 100).toInt()}% done", style = MaterialTheme.typography.labelMedium, color = Pop.Maroon)
            if (weekNumber != null) {
                Box(Modifier.width(1.dp).height(14.dp).background(Pop.Maroon.copy(alpha = 0.3f)))
                Text("Week $weekNumber", style = MaterialTheme.typography.labelMedium, color = Pop.Maroon)
            }
        }
    }
}

@Composable
private fun LiveClock(seconds: Int) {
    val pulse by rememberInfiniteTransition(label = "live").animateFloat(0.3f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "p")
    Row(
        Modifier.height(44.dp).clip(CircleShape).background(Brand.Mint.copy(alpha = 0.12f)).border(1.dp, Brand.mint, CircleShape).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).alpha(pulse).clip(CircleShape).background(Brand.Mint))
        Spacer(Modifier.width(8.dp))
        Text(formatClock(seconds), style = MaterialTheme.typography.titleMedium, color = Brand.Mint)
    }
}

@Composable
private fun SummaryCard(done: Int, total: Int, volume: Double) {
    val progress = if (total == 0) 0f else done.toFloat() / total
    GlassCard(Modifier.fillMaxWidth(), contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progress, size = 72.dp, stroke = 8.dp, brush = Brush.sweepGradient(listOf(Brand.Flame, Brand.Magenta, Brand.Violet, Brand.Flame)), track = Brand.GlassStrong) {
                Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("$done / $total sets", style = MaterialTheme.typography.titleLarge)
                Text(
                    when {
                        total > 0 && done == total -> "All sets complete"
                        progress >= 0.5f -> "Over halfway"
                        done > 0 -> "Good start"
                        else -> "Complete each set as you go"
                    },
                    style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim,
                )
            }
            if (volume > 0) Column(horizontalAlignment = Alignment.End) {
                Text(formatWeight(volume), style = MaterialTheme.typography.titleLarge.copy(brush = Brand.ember))
                Text("kg lifted", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
            }
        }
    }
}

@Composable
private fun ExerciseBlock(
    sets: List<SetLogEntity>,
    exercise: ExerciseEntity?,
    finished: Boolean,
    onUpdate: (SetLogEntity) -> Unit,
    onToggle: (SetLogEntity) -> Unit,
    onStartWork: (SetLogEntity) -> Unit,
    onAddSet: () -> Unit,
    onDeleteSet: (SetLogEntity) -> Unit,
    onRemove: () -> Unit,
    onSkip: (Boolean) -> Unit,
    onRepeat: () -> Unit,
    onReplace: () -> Unit,
    onGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val first = sets.first()
    val group = exercise?.muscleGroup ?: MuscleGroup.OTHER
    val allDone = sets.all { it.completed || it.skipped }
    val allSkipped = sets.all { it.skipped }
    var menu by remember { mutableStateOf(false) }
    GlassCard(
        modifier.fillMaxWidth(),
        contentPadding = 12.dp,
        border = if (allDone && !allSkipped) Brand.mint else Brand.glassStroke,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (exercise != null) ExerciseThumb(exercise, size = 54.dp, shape = MaterialTheme.shapes.small, modifier = Modifier.padding(end = 12.dp).clickable(onClick = onGuide))
            Column(Modifier.weight(1f)) {
                Text(first.exerciseName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Glyph(group.emoji, 14.dp, tint = Brand.TextDim)
                    Text(group.label, style = MaterialTheme.typography.labelMedium.copy(brush = group.brush))
                    if (first.perSide) Text("· each side", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
                    if (first.restSeconds > 0) Text("· ${formatSeconds(first.restSeconds)} rest", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
                }
            }
            GlassIconButton(Icons.Outlined.Info, "How to", onGuide, size = 36.dp)
            if (!finished) {
                Spacer(Modifier.width(6.dp))
                Box {
                    GlassIconButton(Icons.Rounded.MoreHoriz, "Exercise options", { menu = true }, size = 36.dp)
                    DropdownMenu(menu, onDismissRequest = { menu = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        if (sets.any { !it.completed && !it.skipped }) {
                            DropdownMenuItem(
                                text = { Text("Skip remaining sets") },
                                onClick = { menu = false; onSkip(true) },
                            )
                        }
                        if (sets.any { it.skipped && !it.completed }) {
                            DropdownMenuItem(
                                text = { Text("Resume skipped sets") },
                                onClick = { menu = false; onSkip(false) },
                            )
                        }
                        if (sets.any { !it.completed && !it.skipped }) {
                            DropdownMenuItem(
                                text = { Text("Replace exercise") },
                                onClick = { menu = false; onReplace() },
                            )
                        }
                        if (sets.any { it.completed }) {
                            DropdownMenuItem(
                                text = { Text("Repeat exercise") },
                                onClick = { menu = false; onRepeat() },
                            )
                        }
                        if (sets.any { !it.completed }) {
                            DropdownMenuItem(
                                text = { Text(if (sets.any { it.completed }) "Skip or remove exercise" else "Remove exercise") },
                                onClick = { menu = false; onRemove() },
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            sets.forEach { set -> SetRow(set, exercise, enabled = !finished, onUpdate, onToggle, onStartWork) }
        }
        if (!finished) {
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Add set", onAddSet, icon = Icons.Rounded.Add, color = Brand.Ember)
                if (sets.size > 1 && !sets.last().completed) {
                    GlassButton("Remove set", { onDeleteSet(sets.last()) }, icon = Icons.Rounded.Remove, color = Brand.TextDim)
                }
            }
        }
    }
}

@Composable
private fun SetRow(
    set: SetLogEntity,
    exercise: ExerciseEntity?,
    enabled: Boolean,
    onUpdate: (SetLogEntity) -> Unit,
    onToggle: (SetLogEntity) -> Unit,
    onStartWork: (SetLogEntity) -> Unit,
) {
    val bg by animateColorAsState(
        when {
            set.completed -> Pop.Lime.copy(alpha = 0.18f)
            set.skipped -> Brand.GlassStrong.copy(alpha = 0.45f)
            else -> Brand.Glass
        },
        label = "row",
    )
    val timed = set.trackingType == TrackingType.DURATION
    val metricTypes = Metrics.forExercise(exercise)
    val inMinutes = timed && (set.target ?: 0) >= 120
    var weight by remember(set.id) { mutableStateOf(formatWeight(set.weightKg)) }
    var weightFocused by remember(set.id) { mutableStateOf(false) }
    var amount by remember(set.id) {
        mutableStateOf(
            when {
                !timed -> set.reps?.toString() ?: ""
                inMinutes -> set.durationSeconds?.let { formatWeight(it / 60.0) } ?: ""
                else -> set.durationSeconds?.toString() ?: ""
            }
        )
    }
    var amountFocused by remember(set.id) { mutableStateOf(false) }
    LaunchedEffect(set.weightKg, set.reps, set.durationSeconds) {
        if (!weightFocused) weight = formatWeight(set.weightKg)
        if (!amountFocused) {
            amount = when {
                !timed -> set.reps?.toString() ?: ""
                inMinutes -> set.durationSeconds?.let { formatWeight(it / 60.0) } ?: ""
                else -> set.durationSeconds?.toString() ?: ""
            }
        }
    }

    fun updateWeight(value: String) {
        weight = value
        onUpdate(set.copy(weightKg = value.toDoubleOrNull()))
    }

    fun updateAmount(value: String) {
        amount = value
        onUpdate(
            when {
                !timed -> set.copy(reps = value.toIntOrNull())
                inMinutes -> set.copy(durationSeconds = value.toDoubleOrNull()?.let { (it * 60).toInt() })
                else -> set.copy(durationSeconds = value.toIntOrNull())
            }
        )
    }

    fun adjust(value: String, delta: Double, decimal: Boolean): String {
        val next = ((value.toDoubleOrNull() ?: 0.0) + delta).coerceAtLeast(0.0)
        return if (decimal) formatWeight(next) else next.toInt().toString()
    }

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(bg)
            .border(1.5.dp, if (set.completed) Pop.Lime else Brand.Stroke, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(
                    when {
                        set.completed -> SolidColor(Pop.Maroon)
                        set.skipped -> SolidColor(Brand.GlassStrong.copy(alpha = 0.6f))
                        else -> SolidColor(Brand.GlassStrong)
                    }
                ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${set.setIndex + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (set.completed) Pop.Lime else Brand.Text,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    set.target?.let { if (timed) formatSeconds(it) else "× $it reps" } ?: "Target not set",
                    style = MaterialTheme.typography.titleSmall,
                    color = Brand.Text,
                )
                val previous = when {
                    timed -> set.prevDurationSeconds?.let(::formatSeconds)
                    set.trackingType == TrackingType.WEIGHT_REPS && set.prevWeightKg != null ->
                        "${formatWeight(set.prevWeightKg)} kg × ${set.prevReps ?: "—"}"
                    else -> set.prevReps?.let { "$it reps" }
                }
                if (previous != null) {
                    Text("Last time · $previous", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim, maxLines = 1)
                }
            }
            if (set.skipped) {
                Tag("Skipped", color = Brand.TextDim)
            } else if (set.completed) {
                Tag("Done", emoji = "✅", color = Pop.Teal)
            }
        }

        if (!set.skipped) Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            if (set.trackingType == TrackingType.WEIGHT_REPS) {
                StepperField(
                    label = "KG",
                    value = weight,
                    decimal = true,
                    enabled = enabled,
                    onChange = ::updateWeight,
                    onDecrease = { updateWeight(adjust(weight, -2.5, decimal = true)) },
                    onIncrease = { updateWeight(adjust(weight, 2.5, decimal = true)) },
                    onFocusChange = { weightFocused = it },
                    modifier = Modifier.weight(1f),
                )
            }
            StepperField(
                label = if (!timed) "REPS" else "TIME",
                value = amount,
                decimal = inMinutes,
                enabled = enabled,
                onChange = ::updateAmount,
                onDecrease = { updateAmount(adjust(amount, if (inMinutes) -0.5 else if (timed) -5.0 else -1.0, inMinutes)) },
                onIncrease = { updateAmount(adjust(amount, if (inMinutes) 0.5 else if (timed) 5.0 else 1.0, inMinutes)) },
                onFocusChange = { amountFocused = it },
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (timed && enabled && !set.completed) {
                    GlassIconButton(Icons.Rounded.PlayArrow, "Start timer", { onStartWork(set) }, size = 40.dp, tint = Brand.Ember)
                }
                val haptics = LocalHapticFeedback.current
                Box(
                    Modifier.size(42.dp).popOn(set.completed).clip(CircleShape)
                        .background(if (set.completed) Pop.Maroon else Color.Transparent)
                        .border(2.dp, if (set.completed) Color.Transparent else Brand.TextDim.copy(alpha = 0.6f), CircleShape)
                        .clickable(enabled = enabled) {
                            if (set.completed) haptics.tick() else haptics.success()
                            onToggle(set)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Check, if (set.completed) "Undo set" else "Complete set", tint = if (set.completed) Pop.Lime else Brand.TextDim.copy(alpha = 0.5f))
                }
            }
        }
        if (!set.skipped && metricTypes.isNotEmpty()) {
            CardioMetricRow(set, metricTypes, enabled, onUpdate)
        }
    }
}

@Composable
private fun CardioMetricRow(
    set: SetLogEntity,
    metrics: List<Metric>,
    enabled: Boolean,
    onUpdate: (SetLogEntity) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        metrics.forEach { metric ->
            var value by remember(set.id, metric.key) {
                mutableStateOf(set.metrics[metric.key]?.let(metric::format).orEmpty())
            }
            var focused by remember(set.id, metric.key) { mutableStateOf(false) }
            LaunchedEffect(set.metrics[metric.key]) {
                if (!focused) value = set.metrics[metric.key]?.let(metric::format).orEmpty()
            }
            fun change(input: String) {
                value = input
                val number = input.toDoubleOrNull()
                val next = set.metrics.toMutableMap().apply {
                    if (number == null) remove(metric.key) else put(metric.key, metric.clamp(number))
                }
                onUpdate(set.copy(metrics = next))
            }
            Column(
                Modifier.width(124.dp).clip(RoundedCornerShape(12.dp)).background(Brand.GlassStrong).padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    "${metric.label}${metric.unit.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Brand.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassIconButton(
                        Icons.Rounded.Remove,
                        "Decrease ${metric.label}",
                        { change(formatWeight(((value.toDoubleOrNull() ?: 0.0) - metric.step).coerceAtLeast(0.0))) },
                        size = 32.dp,
                        enabled = enabled,
                        tint = Brand.TextDim,
                    )
                    CompactNumberField(
                        value,
                        ::change,
                        "0",
                        metric.decimal,
                        Modifier.weight(1f),
                        enabled,
                        { focused = it },
                    )
                    GlassIconButton(
                        Icons.Rounded.Add,
                        "Increase ${metric.label}",
                        { change(formatWeight(metric.clamp((value.toDoubleOrNull() ?: 0.0) + metric.step))) },
                        size = 32.dp,
                        enabled = enabled,
                        tint = Brand.Ember,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperField(
    label: String,
    value: String,
    decimal: Boolean,
    enabled: Boolean,
    onChange: (String) -> Unit,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
        CompactNumberField(
            value,
            onChange,
            when {
                label == "KG" -> "kg"
                label == "REPS" -> "reps"
                decimal -> "min"
                else -> "sec"
            },
            decimal,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            onFocusChange = onFocusChange,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                Icons.Rounded.Remove,
                "Decrease $label",
                onDecrease,
                size = 42.dp,
                tint = Brand.TextDim,
                enabled = enabled,
            )
            Spacer(Modifier.weight(1f))
            GlassIconButton(
                Icons.Rounded.Add,
                "Increase $label",
                onIncrease,
                size = 42.dp,
                tint = Brand.Ember,
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun CompactNumberField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    decimal: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onFocusChange: (Boolean) -> Unit = {},
) {
    val pattern = if (decimal) Regex("""\d{0,4}([.,]\d{0,2})?""") else Regex("""\d{0,4}""")
    BasicTextField(
        value = value,
        onValueChange = { if (enabled && it.matches(pattern)) onChange(it.replace(',', '.')) },
        singleLine = true,
        enabled = enabled,
        textStyle = MaterialTheme.typography.titleMedium.copy(color = if (enabled) Brand.Text else Brand.TextDim, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(Brand.Ember),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier.padding(horizontal = 3.dp).onFocusChanged { onFocusChange(it.isFocused) },
        decorationBox = { inner ->
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(Brand.Night.copy(alpha = 0.55f))
                    .border(1.dp, Brand.glassStroke, RoundedCornerShape(12.dp)).padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim.copy(alpha = 0.6f))
                inner()
            }
        },
    )
}

@Composable
private fun TimerPanel(timer: ActiveTimer, onAdjust: (Int) -> Unit, onPause: () -> Unit, onSkip: () -> Unit) {
    var remaining by remember(timer) {
        mutableLongStateOf(timer.pausedRemainingMs ?: (timer.endsAt - System.currentTimeMillis()))
    }
    LaunchedEffect(timer) {
        while (!timer.paused && remaining > 0) {
            delay(1000)
            remaining = timer.endsAt - System.currentTimeMillis()
        }
    }
    val seconds = ((remaining + 999) / 1000).toInt().coerceAtLeast(0)
    val brush = if (timer.isRest) Brand.lime else Brand.pink
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
        Column(
            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).background(Pop.Maroon)
                .border(2.dp, brush, MaterialTheme.shapes.extraLarge).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(
                    (remaining.toFloat() / (timer.totalSeconds.coerceAtLeast(1) * 1000f)).coerceIn(0f, 1f),
                    size = 76.dp, stroke = 8.dp,
                    brush = brush,
                    track = Pop.Cream.copy(alpha = 0.15f),
                ) { Glyph(if (timer.isRest) "⏱️" else "🔥", 28.dp, tint = Pop.Cream) }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            timer.isRest && timer.paused -> "REST PAUSED"
                            timer.isRest -> "REST UP"
                            else -> timer.label.uppercase()
                        },
                        style = MaterialTheme.typography.labelLarge.copy(brush = brush), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(formatClock(seconds), style = MaterialTheme.typography.displaySmall, color = Pop.Cream)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("−15s", { onAdjust(-15) }, Modifier.weight(1f))
                GlassButton("+15s", { onAdjust(15) }, Modifier.weight(1f))
                if (timer.isRest) {
                    GlassIconButton(
                        if (timer.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        if (timer.paused) "Resume rest timer" else "Pause rest timer",
                        onPause,
                        size = 44.dp,
                        tint = Brand.Text,
                    )
                } else {
                    Spacer(Modifier.size(44.dp))
                }
                GradientButton(if (timer.isRest) "Skip" else "Stop", onSkip, Modifier.weight(1.2f), brush = brush, height = 48.dp)
            }
        }
    }
}

private fun formatClock(totalSeconds: Int): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
