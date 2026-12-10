package com.gymfreak.app.ui.library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.navigation.toRoute
import coil3.compose.AsyncImage
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.domain.Metric
import com.gymfreak.app.domain.Metrics
import com.gymfreak.app.ui.ExerciseEditRoute
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.ExerciseAnimatedGuide
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.PillChip
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.components.brush
import com.gymfreak.app.ui.components.emoji
import com.gymfreak.app.ui.components.glassFieldColors
import com.gymfreak.app.ui.theme.Brand
import kotlinx.coroutines.launch

class ExerciseEditViewModel(private val c: AppContainer, handle: SavedStateHandle) : ViewModel() {
    val id = handle.toRoute<ExerciseEditRoute>().exerciseId
    suspend fun load(): ExerciseEntity? = if (id.isBlank()) null else c.exercises.get(id)

    suspend fun save(base: ExerciseEntity?, edited: ExerciseEntity, newPhoto: Uri?) {
        val savedId = c.exercises.save(base?.let { edited.copy(id = it.id, isCustom = it.isCustom, builtInImages = it.builtInImages, userImage = it.userImage) } ?: edited.copy(id = ""))
        if (newPhoto != null) c.exercises.setUserImage(savedId, newPhoto)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseEditScreen(onDone: () -> Unit) {
    val vm = appViewModel { c, h -> ExerciseEditViewModel(c, h) }
    val scope = rememberCoroutineScope()
    var original by remember { mutableStateOf<ExerciseEntity?>(null) }
    var loaded by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var muscle by rememberSaveable { mutableStateOf(MuscleGroup.CHEST) }
    var tracking by rememberSaveable { mutableStateOf(TrackingType.WEIGHT_REPS) }
    var equipment by rememberSaveable { mutableStateOf("") }
    var instructions by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var customMetrics by remember { mutableStateOf(false) }
    var metricKeys by remember { mutableStateOf(setOf<String>()) }
    var photo by rememberSaveable { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) photo = it }
    val pick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    LaunchedEffect(Unit) {
        val e = vm.load()
        original = e
        if (!loaded && e != null) {
            name = e.name; muscle = e.muscleGroup; tracking = e.trackingType; equipment = e.equipment
            instructions = e.instructions.joinToString("\n"); notes = e.notes
            customMetrics = e.metrics.isNotEmpty()
            metricKeys = e.metrics.toSet()
        }
        loaded = true
    }

    val save: () -> Unit = {
        scope.launch {
            vm.save(
                original,
                ExerciseEntity(
                    id = "", name = name.trim(), muscleGroup = muscle, trackingType = tracking, equipment = equipment.trim(),
                    instructions = instructions.lines().map { it.trim() }.filter { it.isNotEmpty() }, notes = notes.trim(),
                    metrics = if (customMetrics) metricKeys.toList() else emptyList(),
                ),
                photo,
            )
            onDone()
        }
    }

    Column(Modifier.verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(bottom = 24.dp)) {
        ScreenHeader(
            title = if (vm.id.isBlank()) "New exercise" else "Edit exercise",
            eyebrow = if (vm.id.isBlank()) "Create your own" else "Make it yours",
            onBack = onDone,
        )
        Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val o = original
            Box(
                Modifier.fillMaxWidth().aspectRatio(1.6f).clip(MaterialTheme.shapes.large)
                    .border(1.dp, Brand.glassStroke, MaterialTheme.shapes.large).clickable(onClick = pick),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    photo != null -> AsyncImage(photo, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    o != null && (o.userImage != null || o.builtInImages.isNotEmpty()) -> ExerciseAnimatedGuide(o, Modifier.fillMaxSize())
                    else -> GlassCard(Modifier.fillMaxSize(), shape = MaterialTheme.shapes.large) {
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Glyph("📸", 42.dp, tint = Brand.TextDim)
                            Text("Tap to add a photo", style = MaterialTheme.typography.titleMedium)
                            Text("A screenshot or picture of the movement", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                        }
                    }
                }
            }
            OutlinedTextField(name, { name = it }, label = { Text("Exercise name") }, singleLine = true, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            Text("Muscle group", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MuscleGroup.entries.forEach { m -> PillChip(m.label, muscle == m, { muscle = m }, emoji = m.emoji, brush = m.brush) }
            }
            Text("Track by", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip("Weight × reps", tracking == TrackingType.WEIGHT_REPS, { tracking = TrackingType.WEIGHT_REPS }, emoji = "🏋️")
                PillChip("Reps only", tracking == TrackingType.REPS, { tracking = TrackingType.REPS }, emoji = "🔁")
                PillChip("Time", tracking == TrackingType.DURATION, { tracking = TrackingType.DURATION }, emoji = "⏱️")
            }
            if (tracking == TrackingType.DURATION) {
                val draft = ExerciseEntity(
                    id = original?.id.orEmpty(), name = name, muscleGroup = muscle,
                    trackingType = tracking, equipment = equipment,
                )
                val suggested = Metrics.defaultsFor(Metrics.kindOf(draft))
                Text("Machine data to track", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (customMetrics) "Choose the controls you want to see in every set."
                    else "Auto-selected from the exercise name, muscle group and equipment.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Brand.TextDim,
                )
                if (suggested.isNotEmpty()) PillChip(
                    "Use suggested",
                    !customMetrics,
                    { customMetrics = false },
                    emoji = "✨",
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Metric.entries.forEach { metric ->
                        val selected = if (customMetrics) metric.key in metricKeys else metric in suggested
                        PillChip(
                            "${metric.label}${metric.unit.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()}",
                            selected,
                            {
                                val base = if (customMetrics) metricKeys else suggested.map { it.key }.toSet()
                                val next = if (metric.key in base) base - metric.key else base + metric.key
                                metricKeys = next
                                customMetrics = next.isNotEmpty()
                            },
                        )
                    }
                }
            }
            OutlinedTextField(equipment, { equipment = it }, label = { Text("Equipment (dumbbell, cable, machine…)") }, singleLine = true, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(instructions, { instructions = it }, label = { Text("Steps (one per line)") }, minLines = 4, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(notes, { notes = it }, label = { Text("Personal notes / form cues") }, minLines = 2, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
            GradientButton("Save exercise", save, Modifier.fillMaxWidth(), icon = Icons.Rounded.Check, enabled = name.isNotBlank())
        }
    }
}
