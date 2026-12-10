package com.gymfreak.app.ui.library

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.FormGuide
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.data.db.TrackingType
import com.gymfreak.app.data.repo.AppSettings
import com.gymfreak.app.data.repo.QuickLog
import com.gymfreak.app.ui.ExerciseDetailRoute
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.ConfirmDialog
import com.gymfreak.app.ui.components.ExerciseAnimatedGuide
import com.gymfreak.app.ui.components.ExerciseThumb
import com.gymfreak.app.ui.components.GlassButton
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.PillChip
import com.gymfreak.app.ui.components.SectionTitle
import com.gymfreak.app.ui.components.SegmentedTabs
import com.gymfreak.app.ui.components.Tag
import com.gymfreak.app.ui.components.areaEmoji
import com.gymfreak.app.ui.components.emoji
import com.gymfreak.app.ui.components.entrance
import com.gymfreak.app.ui.components.equipmentLabel
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.components.ScallopShape
import com.gymfreak.app.ui.theme.Pop
import com.gymfreak.app.ui.theme.Tokens
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

class ExerciseDetailViewModel(private val c: AppContainer, handle: SavedStateHandle) : ViewModel() {
    private val id = handle.toRoute<ExerciseDetailRoute>().exerciseId
    val exercise = c.exercises.observe(id).stateIn(this, null)
    val library = c.exercises.observeAll().map { list -> list.associateBy { it.id } }.stateIn(this, emptyMap())
    val settings = c.settings.settings.stateIn(this, AppSettings())
    val previousSets = flow { emit(c.sessions.lastSetsFor(id)) }.stateIn(this, emptyList())

    fun setPhoto(uri: Uri?) = viewModelScope.launch { c.exercises.setUserImage(id, uri) }
    fun delete() = viewModelScope.launch { exercise.value?.let { c.exercises.delete(it) } }
    suspend fun quickLog(exercise: ExerciseEntity, log: QuickLog) = c.sessions.quickLog(exercise, log)
}

private fun MuscleGroup.why(): String = when (this) {
    MuscleGroup.CARDIO -> "Good posture keeps cardio efficient and easy on your joints, so you can go longer with less fatigue."
    MuscleGroup.MOBILITY -> "Gentle, well-aligned stretching improves range of motion without straining joints. Never force a stretch."
    MuscleGroup.CORE -> "A braced, neutral spine makes the core do the work and protects your lower back."
    else -> "Proper form targets the right muscles, lets you lift more over time and reduces the risk of strains and joint pain."
}

/** Sandow "Correct Your Form" layout for every exercise. */
@Composable
fun ExerciseDetailScreen(
    onBack: () -> Unit,
    edit: (String) -> Unit,
    openProgress: (String, String) -> Unit,
    openExercise: (String) -> Unit,
    onQuickLog: (Long) -> Unit,
) {
    val vm = appViewModel { c, h -> ExerciseDetailViewModel(c, h) }
    val exercise by vm.exercise.collectAsStateWithLifecycle()
    val library by vm.library.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val previousSets by vm.previousSets.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var showQuickLog by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) vm.setPhoto(uri) }
    val e = exercise ?: return
    var tab by rememberSaveable(e.id) { mutableIntStateOf(0) }
    val inset = Modifier.padding(horizontal = 18.dp)

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 84.dp)) {
            Hero(e, onBack, { edit(e.id) }, { confirmDelete = true })
            SegmentedTabs(listOf("Overview", "Directions"), tab, { tab = it }, inset.padding(top = 18.dp).clip(RoundedCornerShape(16.dp)).background(Brand.Glass))
            Column(inset.navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (tab == 0) {
                    Overview(e, settings, library, openExercise, onPickPhoto = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }, onRemovePhoto = { vm.setPhoto(null) })
                    RewardCard(e) { openProgress(e.id, e.name) }
                } else Directions(e)
                Text(
                    "Form guidance is general information, not medical advice. Stop if you feel sharp pain.",
                    style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        GradientButton(
            "Quick log this exercise",
            onClick = { showQuickLog = true },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
            icon = Icons.Rounded.Add,
        )
    }

    if (showQuickLog) ExerciseQuickLogSheet(
        exercise = e,
        previous = previousSets,
        onDismiss = { showQuickLog = false },
        onSubmit = { log ->
            scope.launch {
                val sessionId = vm.quickLog(e, log)
                showQuickLog = false
                onQuickLog(sessionId)
            }
        },
    )

    if (confirmDelete) ConfirmDialog(
        "Remove ${e.name}?",
        "It will be removed from the library and from any plan days that use it. Workout history is kept.",
        "Remove",
        onConfirm = { vm.delete(); onBack() },
        onDismiss = { confirmDelete = false },
    )
}

@Composable
private fun Hero(e: ExerciseEntity, onBack: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)).background(Tokens.Gray100),
    ) {
        ExerciseThumb(e, size = null, modifier = Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.85f)))))
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeroButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
            Spacer(Modifier.weight(1f))
            HeroButton(Icons.Rounded.Edit, "Edit", onEdit)
            HeroButton(Icons.Rounded.DeleteOutline, "Delete", onDelete)
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Tokens.Blue).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Glyph(e.muscleGroup.emoji, 16.dp, Modifier.padding(end = 6.dp), tint = Color.White)
                Text(e.muscleGroup.label, style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
            Spacer(Modifier.height(10.dp))
            Text(e.name, style = MaterialTheme.typography.headlineLarge, color = Color.White, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                listOfNotNull(
                    equipmentLabel(e.equipment).takeIf { it.isNotBlank() },
                    e.trackingType.label,
                    "Custom".takeIf { e.isCustom },
                ).joinToString("  •  "),
                style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
private fun HeroButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.16f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = Color.White) }
}

private enum class Media { Animation, Photos }

@Composable
private fun Overview(
    e: ExerciseEntity, settings: AppSettings, library: Map<String, ExerciseEntity>, openExercise: (String) -> Unit,
    onPickPhoto: () -> Unit, onRemovePhoto: () -> Unit,
) {
    SectionTitle("Why correct my form?")
    Text(e.muscleGroup.why(), style = MaterialTheme.typography.bodyLarge, color = Brand.TextDim)

    val canAnimate = e.gifUrl != null && settings.animatedGuides && e.userImage == null
    var media by rememberSaveable(canAnimate) { mutableStateOf(if (canAnimate) Media.Animation else Media.Photos) }
    SectionTitle("Watch the movement", trailing = {
        if (e.gifUrl != null && e.userImage == null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PillChip("Animation", media == Media.Animation, { media = Media.Animation })
            PillChip("Photos", media == Media.Photos, { media = Media.Photos })
        }
    })
    Box(Modifier.fillMaxWidth().aspectRatio(1.15f).clip(MaterialTheme.shapes.large).background(Color.White)) {
        if (media == Media.Animation && e.gifUrl != null) AnimatedDemo(e) else ExerciseAnimatedGuide(e, Modifier.fillMaxSize())
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassButton(if (e.userImage == null) "Add my photo" else "Change photo", onPickPhoto, icon = Icons.Rounded.AddAPhoto)
        if (e.userImage != null) GlassButton("Remove", onRemovePhoto, icon = Icons.Rounded.HideImage)
    }

    if (e.builtInImages.size >= 2 && e.userImage == null) {
        SectionTitle("Start & finish position")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("Start" to e.builtInImages[0], "Finish" to e.builtInImages[1]).forEach { (label, image) ->
                Box(Modifier.weight(1f).aspectRatio(0.85f).clip(MaterialTheme.shapes.large).background(Brand.Glass)) {
                    AsyncImage("file:///android_asset/$image", label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Row(
                        Modifier.padding(10.dp).clip(RoundedCornerShape(8.dp)).background(Color.White).padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(Tokens.Orange), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Check, null, tint = Brand.OnEmber, modifier = Modifier.size(10.dp))
                        }
                        Text(" $label", style = MaterialTheme.typography.labelMedium, color = Tokens.Gray100)
                    }
                }
            }
        }
    }
    e.form?.let { FormSections(it, library, openExercise) }
    if (e.notes.isNotBlank()) {
        SectionTitle("My notes")
        InfoCard("📝", "Personal cue", e.notes)
    }
}

@Composable
internal fun FormSections(form: FormGuide, library: Map<String, ExerciseEntity>, openExercise: (String) -> Unit) {
    if (form.mistakes.isNotEmpty()) {
        SectionTitle("What to avoid")
        form.mistakes.forEach { InfoCard("🚫", "Avoid", it, accent = Tokens.Red) }
    }
    if (form.checkpoints.isNotEmpty()) {
        SectionTitle("How to do it right")
        Column {
            form.checkpoints.forEachIndexed { i, cue ->
                val last = i == form.checkpoints.lastIndex
                Row(Modifier.fillMaxWidth().entrance(i).height(IntrinsicSize.Min)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(28.dp)) {
                        Box(Modifier.size(24.dp).clip(CircleShape).background(Tokens.Green), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        if (!last) Box(Modifier.width(2.dp).weight(1f).background(Tokens.Green.copy(alpha = 0.35f)))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).padding(bottom = if (last) 0.dp else 16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glyph(areaEmoji(cue.area), 16.dp, Modifier.padding(end = 6.dp), tint = Brand.Ember)
                            Text(cue.area, style = MaterialTheme.typography.titleSmall)
                        }
                        Text(cue.cue, style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim)
                    }
                }
            }
        }
    }
    if (form.breathing.isNotBlank()) {
        SectionTitle("Breathing")
        InfoCard("🌬️", "Breathe", form.breathing, accent = Tokens.Blue)
    }
    if (form.variations.isNotEmpty()) {
        SectionTitle("Alternative postures")
        form.variations.forEach { v ->
            val linked = v.exerciseId?.let { library[it] }
            val (label, color) = when (v.level) {
                "easier" -> "Easier" to Tokens.Green
                "harder" -> "Harder" to Tokens.Orange
                else -> "Alternative" to Tokens.Blue
            }
            Row(
                Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Brand.Glass)
                    .then(if (linked != null) Modifier.clickable { openExercise(linked.id) } else Modifier).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (linked != null) ExerciseThumb(linked, size = 52.dp, modifier = Modifier.padding(end = 12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        label, style = MaterialTheme.typography.labelSmall, color = Color.White,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(color).padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                    Text(v.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
                    Text(v.note, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                }
                if (linked != null) Icon(Icons.Rounded.ChevronRight, "Open ${linked.name}", tint = Brand.TextDim)
            }
        }
    }
}

/** Sandow benefit-style card: bold title with an accent icon on the right, body text below. */
@Composable
private fun InfoCard(emoji: String, title: String, body: String, accent: Color = Tokens.Orange) {
    Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Brand.Glass).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(accent.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Glyph(emoji, 16.dp, tint = accent)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim)
    }
}

@Composable
internal fun Directions(e: ExerciseEntity) {
    SectionTitle("Step by step")
    if (e.instructions.isEmpty()) Text("No steps yet. Tap edit to add your own.", color = Brand.TextDim)
    e.instructions.forEachIndexed { i, step ->
        Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Brand.Glass).padding(14.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(Tokens.Orange), contentAlignment = Alignment.Center) {
                Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = Brand.OnEmber)
            }
            Spacer(Modifier.width(12.dp))
            Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(top = 4.dp))
        }
    }
}

/** Orange "Score Reward" style card leading to progress + a black full-width action like Sandow's "Analyze My Form". */
@Composable
private fun RewardCard(e: ExerciseEntity, openProgress: () -> Unit) {
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(Tokens.Orange).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Track your PRs", style = MaterialTheme.typography.titleLarge, color = Brand.OnEmber)
            Text("Log ${e.name} in a workout and beat your best to earn badges.", style = MaterialTheme.typography.bodyMedium, color = Brand.OnEmber.copy(alpha = 0.85f))
        }
        Spacer(Modifier.width(12.dp))
        Box(Modifier.size(56.dp).clip(ScallopShape).background(Pop.Cream), contentAlignment = Alignment.Center) {
            Glyph("🏆", 30.dp, tint = Pop.Maroon)
        }
    }
    GradientButton("View my progress", openProgress, Modifier.fillMaxWidth(), icon = Icons.Rounded.Insights, brush = Brand.hero)
}

/** ExerciseDB's free GIFs are 180p; keep their display bounded instead of stretching them across the whole screen. */
@Composable
internal fun AnimatedDemo(e: ExerciseEntity) {
    var state by remember(e.gifUrl) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
    Box(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
        if (state !is AsyncImagePainter.State.Success) ExerciseAnimatedGuide(e, Modifier.fillMaxSize())
        AsyncImage(
            model = e.gifUrl, contentDescription = "${e.name} animation", contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.High,
            onState = { state = it },
            modifier = Modifier.size(224.dp).padding(4.dp),
        )
        when (state) {
            is AsyncImagePainter.State.Error -> Tag("Offline · showing photos", Modifier.align(Alignment.TopCenter).padding(top = 12.dp), emoji = "📶")
            is AsyncImagePainter.State.Success -> Tag("Free animation · 180p", Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp), emoji = "🎬")
            else -> Unit
        }
    }
}
