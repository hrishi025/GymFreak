package com.gymfreak.app.ui.plan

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.PlanExerciseEntity
import com.gymfreak.app.data.db.PlanExerciseWithExercise
import com.gymfreak.app.data.db.TrainingEntity
import com.gymfreak.app.data.db.TrainingWithExercises
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.domain.formatSeconds
import com.gymfreak.app.domain.formatTargets
import com.gymfreak.app.domain.formatWeight
import com.gymfreak.app.domain.plural
import com.gymfreak.app.ui.TrainingEditorRoute
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.EmojiBadge
import com.gymfreak.app.ui.components.EmptyState
import com.gymfreak.app.ui.components.ExerciseThumb
import com.gymfreak.app.ui.components.FormDialog
import com.gymfreak.app.ui.components.GlassButton
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.GlassIconButton
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.NumberField
import com.gymfreak.app.ui.components.PillChip
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.components.Stepper
import com.gymfreak.app.ui.components.Tag
import com.gymfreak.app.ui.components.brush
import com.gymfreak.app.ui.components.emoji
import com.gymfreak.app.ui.components.estimatedMinutes
import com.gymfreak.app.ui.components.glassFieldColors
import com.gymfreak.app.ui.components.isTraining
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import kotlinx.coroutines.launch

class TrainingEditorViewModel(private val c: AppContainer, handle: SavedStateHandle) : ViewModel() {
    val trainingId = handle.toRoute<TrainingEditorRoute>().trainingId
    val training = c.plans.observeTraining(trainingId).stateIn(this, null)

    private fun launch(block: suspend () -> Unit) { viewModelScope.launch { block() } }
    fun updateTraining(training: TrainingEntity) = launch { c.plans.updateTraining(training) }
    fun update(item: PlanExerciseEntity) = launch { c.plans.updatePlanExercise(item) }
    fun remove(item: PlanExerciseEntity) = launch { c.plans.removePlanExercise(item) }
    fun move(index: Int, delta: Int) = launch {
        val items = training.value?.sorted?.map { it.item }?.toMutableList() ?: return@launch
        val target = index + delta
        if (target !in items.indices) return@launch
        items.add(target, items.removeAt(index))
        c.plans.reorder(items)
    }
}

@Composable
fun switchColors() = SwitchDefaults.colors(checkedTrackColor = Brand.Ember, checkedThumbColor = androidx.compose.ui.graphics.Color.White, uncheckedTrackColor = Brand.Glass, uncheckedBorderColor = Brand.Stroke)

@Composable
fun TrainingEditorScreen(onBack: () -> Unit, addExercises: (Long) -> Unit, openExercise: (String) -> Unit) {
    val vm = appViewModel { c, h -> TrainingEditorViewModel(c, h) }
    val training by vm.training.collectAsStateWithLifecycle()
    var editingTraining by rememberSaveable { mutableStateOf(false) }
    var editingItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    val trainingData = training ?: return
    val items = trainingData.sorted
    val inset = Modifier.padding(horizontal = 18.dp)

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                ScreenHeader(
                    title = trainingData.training.name,
                    eyebrow = "Training",
                    onBack = onBack,
                    actions = { GlassIconButton(Icons.Rounded.Edit, "Edit training", { editingTraining = true }) },
                )
            }
            item {
                GlassCard(inset.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiBadge("🏋️", brush = Brand.ember, size = 52.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${plural(items.size, "exercise")} · ~${trainingData.estimatedMinutes()} min", style = MaterialTheme.typography.titleMedium)
                            Text("Reusable workout · assign it to any weekday in your plan", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                        }
                    }
                    if (trainingData.training.notes.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Row {
                            Glyph("💡", 18.dp, tint = Brand.Ember)
                            Spacer(Modifier.width(10.dp))
                            Text(trainingData.training.notes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            if (items.isEmpty()) item {
                EmptyState("🏗️", "Build this training", "Add exercises, choose sets and targets, then assign it to weekdays.")
            }
            itemsIndexed(items, key = { _, it -> it.item.id }) { index, pe ->
                PlanExerciseRow(
                    pe = pe, index = index, count = items.size,
                    onClick = { editingItemId = pe.item.id },
                    onGuide = { openExercise(pe.exercise.id) },
                    onMove = { vm.move(index, it) },
                    onRemove = { vm.remove(pe.item) },
                    modifier = inset.animateItem(),
                )
            }
        }
        GradientButton(
            "Add exercises", { addExercises(vm.trainingId) },
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 18.dp, vertical = 16.dp).fillMaxWidth(),
            icon = Icons.Rounded.Add,
        )
    }

    if (editingTraining) TrainingDetailsDialog(trainingData.training, onSave = vm::updateTraining, onDismiss = { editingTraining = false })
    items.firstOrNull { it.item.id == editingItemId }?.let { pe ->
        PlanExerciseSheet(pe, onSave = { vm.update(it); editingItemId = null }, onDismiss = { editingItemId = null })
    }
}

@Composable
private fun PlanExerciseRow(
    pe: PlanExerciseWithExercise, index: Int, count: Int,
    onClick: () -> Unit, onGuide: () -> Unit, onMove: (Int) -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier,
) {
    val timed = pe.exercise.trackingType == TrackingType.DURATION
    GlassCard(modifier.fillMaxWidth(), onClick = onClick, contentPadding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ExerciseThumb(pe.exercise, size = 76.dp, shape = MaterialTheme.shapes.medium, modifier = Modifier.padding(end = 14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(pe.exercise.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    formatTargets(pe.item.targets, timed) + (if (timed) "" else " reps") + (pe.item.targetWeightKg?.let { " · ${formatWeight(it)} kg" } ?: ""),
                    style = MaterialTheme.typography.titleSmall.copy(brush = pe.exercise.muscleGroup.brush),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag(if (pe.item.restSeconds > 0) formatSeconds(pe.item.restSeconds) else "No rest", emoji = "⏱️")
                    if (pe.item.perSide) Tag("Each side", emoji = "↔️")
                }
                if (pe.item.notes.isNotBlank()) Text(pe.item.notes, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("View guide", style = MaterialTheme.typography.labelLarge.copy(brush = Brand.ember), modifier = Modifier.padding(top = 2.dp).clickable(onClick = onGuide))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassIconButton(Icons.Rounded.KeyboardArrowUp, "Move up", { onMove(-1) }, size = 34.dp, enabled = index > 0)
                GlassIconButton(Icons.Rounded.DeleteOutline, "Remove", onRemove, size = 34.dp, tint = MaterialTheme.colorScheme.error)
                GlassIconButton(Icons.Rounded.KeyboardArrowDown, "Move down", { onMove(1) }, size = 34.dp, enabled = index < count - 1)
            }
        }
    }
}

@Composable
private fun TrainingDetailsDialog(training: TrainingEntity, onSave: (TrainingEntity) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable(training.id) { mutableStateOf(training.name) }
    var notes by rememberSaveable(training.id) { mutableStateOf(training.notes) }
    FormDialog("Edit training", confirmEnabled = name.isNotBlank(), onConfirm = {
        onSave(training.copy(name = name.trim(), notes = notes.trim()))
    }, onDismiss = onDismiss) {
        OutlinedTextField(name, { name = it }, label = { Text("Training name") }, singleLine = true, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, minLines = 2, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
    }
}

private val repPresets = listOf("3 × 10" to List(3) { 10 }, "3 × 12" to List(3) { 12 }, "15 / 12 / 10" to listOf(15, 12, 10), "4 × 8" to List(4) { 8 }, "5 × 5" to List(5) { 5 })
private val restPresets = listOf(0, 30, 45, 60, 90, 120, 180)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PlanExerciseSheet(pe: PlanExerciseWithExercise, onSave: (PlanExerciseEntity) -> Unit, onDismiss: () -> Unit) {
    val timed = pe.exercise.trackingType == TrackingType.DURATION
    val weighted = pe.exercise.trackingType == TrackingType.WEIGHT_REPS
    val targets = remember(pe.item.id) { mutableStateListOf<Int>().apply { addAll(pe.item.targets.ifEmpty { listOf(if (timed) 60 else 10) }) } }
    var weight by remember(pe.item.id) { mutableStateOf(formatWeight(pe.item.targetWeightKg)) }
    var rest by remember(pe.item.id) { mutableStateOf(pe.item.restSeconds) }
    var perSide by remember(pe.item.id) { mutableStateOf(pe.item.perSide) }
    var notes by remember(pe.item.id) { mutableStateOf(pe.item.notes) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExerciseThumb(pe.exercise, size = 56.dp, shape = MaterialTheme.shapes.medium)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Glyph(pe.exercise.muscleGroup.emoji, 14.dp, Modifier.padding(end = 5.dp), tint = Brand.TextDim)
                        Text(pe.exercise.muscleGroup.label.uppercase(), style = MaterialTheme.typography.labelMedium.copy(brush = pe.exercise.muscleGroup.brush))
                    }
                    Text(pe.exercise.name, style = MaterialTheme.typography.headlineSmall)
                }
            }
            Text(if (timed) "Sets & time" else "Sets & reps", style = MaterialTheme.typography.titleMedium)
            if (!timed) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                repPresets.forEach { (label, value) -> PillChip(label, targets.toList() == value, { targets.clear(); targets.addAll(value) }) }
            }
            GlassCard(Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                targets.forEachIndexed { i, value ->
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Set ${i + 1}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        if (timed) Stepper(value, { targets[i] = it }, step = 15, min = 15, max = 7200, label = ::formatSeconds)
                        else Stepper(value, { targets[i] = it }, min = 1, max = 100, label = { "$it reps" })
                        Spacer(Modifier.width(6.dp))
                        GlassIconButton(Icons.Rounded.Close, "Remove set", { targets.removeAt(i) }, size = 32.dp, enabled = targets.size > 1)
                    }
                }
                GlassButton("Add set", { targets.add(targets.last()) }, Modifier.padding(top = 8.dp), icon = Icons.Rounded.Add, color = Brand.Ember)
            }
            if (weighted) NumberField(weight, { weight = it }, "Target weight (kg, optional)", Modifier.fillMaxWidth(), decimal = true)
            Text("Rest between sets", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                restPresets.forEach { s -> PillChip(if (s == 0) "Off" else formatSeconds(s), rest == s, { rest = s }) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Each side", style = MaterialTheme.typography.titleMedium)
                    Text("Single arm / single leg movement", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                }
                Switch(perSide, { perSide = it }, colors = switchColors())
            }
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes / cues") }, minLines = 2, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            GradientButton(
                "Save changes",
                { onSave(pe.item.copy(targets = targets.toList(), targetWeightKg = weight.toDoubleOrNull(), restSeconds = rest, perSide = perSide, notes = notes.trim())) },
                Modifier.fillMaxWidth(),
            )
        }
    }
}
