package com.gymfreak.app.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.DayWithExercises
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.data.db.OverrideMode
import com.gymfreak.app.domain.Replacement
import com.gymfreak.app.ui.components.ExerciseAnimatedGuide
import com.gymfreak.app.ui.components.ExerciseThumb
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.PillChip
import com.gymfreak.app.ui.components.SectionTitle
import com.gymfreak.app.ui.components.Tag
import com.gymfreak.app.ui.components.dominantGroup
import com.gymfreak.app.ui.components.emoji
import com.gymfreak.app.ui.components.equipmentLabel
import com.gymfreak.app.ui.components.isTraining
import com.gymfreak.app.ui.library.AnimatedDemo
import com.gymfreak.app.ui.library.Directions
import com.gymfreak.app.ui.library.FormSections
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.Tokens

/** Muscle groups offered when picking exercises, in gym order. */
val pickerMuscles = listOf(
    MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.SHOULDERS, MuscleGroup.BICEPS, MuscleGroup.TRICEPS,
    MuscleGroup.LEGS, MuscleGroup.CORE, MuscleGroup.CARDIO, MuscleGroup.MOBILITY, MuscleGroup.OTHER,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) { content() }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Brand.Glass).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = Brand.TextDim)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = Brand.TextDim)
            BasicTextField(query, onChange, singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(color = Brand.Text), cursorBrush = SolidColor(Tokens.Orange), modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ExercisePickRow(e: ExerciseEntity, selected: Boolean, badge: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
            .background(if (selected) Tokens.Orange.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExerciseThumb(e, size = 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(e.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull("${e.muscleGroup.emoji} ${e.muscleGroup.label}", equipmentLabel(e.equipment).takeIf { it.isNotBlank() }, badge).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier.size(28.dp).clip(CircleShape).background(if (selected) Tokens.Orange else Color.Transparent)
                .border(1.5.dp, if (selected) Tokens.Orange else Brand.TextDim.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (selected) Icon(Icons.Rounded.Check, "Selected", tint = Color.White, modifier = Modifier.size(18.dp)) }
    }
}

/**
 * Pick one or more exercises without leaving the workout: muscle chips first, recent exercises on top.
 * Also used by Today's "Log extra workout".
 */
@Composable
fun ExercisePickerSheet(
    title: String,
    subtitle: String,
    all: List<ExerciseEntity>,
    recentIds: List<String>,
    inSession: Set<String>,
    initialMuscle: MuscleGroup?,
    confirmLabel: (Int) -> String,
    onDismiss: () -> Unit,
    onConfirm: (List<String>) -> Unit,
    requireMuscle: Boolean = false,
) {
    var muscle by rememberSaveable { mutableStateOf(initialMuscle) }
    var query by rememberSaveable { mutableStateOf("") }
    val picked = remember { mutableStateListOf<String>() }
    val terms = query.trim().lowercase()
    val awaitingMuscle = requireMuscle && muscle == null && terms.isEmpty()
    val selectedMuscle = muscle
    val filtered = all.filter { e ->
        (selectedMuscle == null || e.muscleGroup == selectedMuscle || selectedMuscle.label.lowercase() in e.secondaryMuscles) &&
            (terms.isEmpty() || e.name.lowercase().contains(terms) || e.equipment.lowercase().contains(terms))
    }
    val rank = recentIds.withIndex().associate { it.value to it.index }
    val recent = filtered.filter { it.id in rank }.sortedBy { rank[it.id] }.take(6)
    val rest = filtered.filterNot { it.id in rank && it in recent }

    SessionSheet(onDismiss) {
        Column(Modifier.padding(horizontal = 18.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim)
            Spacer(Modifier.height(12.dp))
            SearchField(query, { query = it }, "Search exercises or equipment")
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pickerMuscles.forEach { m -> PillChip(m.label, muscle == m, { muscle = if (muscle == m) null else m }, emoji = m.emoji) }
        }
        LazyColumn(Modifier.heightIn(max = 460.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
            if (awaitingMuscle) {
                item {
                    Text(
                        "Choose a muscle group to see matching exercises.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Brand.TextDim,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else if (recent.isNotEmpty()) {
                item { SectionTitle("Recent", Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) }
                items(recent, key = { "r_${it.id}" }) { e -> ExercisePickRow(e, e.id in picked, if (e.id in inSession) "in workout" else null) { if (e.id in picked) picked.remove(e.id) else picked.add(e.id) } }
                item { SectionTitle(muscle?.label ?: "All exercises", Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) }
            }
            if (!awaitingMuscle) items(rest, key = { it.id }) { e -> ExercisePickRow(e, e.id in picked, if (e.id in inSession) "in workout" else null) { if (e.id in picked) picked.remove(e.id) else picked.add(e.id) } }
            if (filtered.isEmpty()) item { Text("No exercises match.", color = Brand.TextDim, modifier = Modifier.padding(16.dp)) }
        }
        GradientButton(
            confirmLabel(picked.size),
            { onConfirm(picked.toList()) },
            Modifier.fillMaxWidth().navigationBarsPadding().padding(18.dp),
            enabled = picked.isNotEmpty(),
            height = 54.dp,
        )
    }
}

/** Changes only the selected date unless the user explicitly chooses to move this week's schedule too. */
@Composable
fun WorkoutSwapSheet(
    days: List<DayWithExercises>,
    currentDayId: Long?,
    isSwapped: Boolean,
    onDismiss: () -> Unit,
    onPick: (Long?, OverrideMode) -> Unit,
    onReset: () -> Unit,
) {
    var mode by rememberSaveable { mutableStateOf(OverrideMode.TODAY_ONLY) }
    val workouts = days.filter { it.isTraining() }
    SessionSheet(onDismiss) {
        Column(Modifier.padding(horizontal = 18.dp)) {
            Text("Change today's workout", style = MaterialTheme.typography.titleLarge)
            Text(
                "Your training plan stays untouched. Choose how far this swap should reach.",
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.TextDim,
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PillChip("Today only", mode == OverrideMode.TODAY_ONLY, { mode = OverrideMode.TODAY_ONLY }, emoji = "📌")
                PillChip("Swap days this week", mode == OverrideMode.SWAP_WEEK, { mode = OverrideMode.SWAP_WEEK }, emoji = "↔️")
            }
            Text(
                if (mode == OverrideMode.TODAY_ONLY) "Only today's session changes."
                else "Today and the chosen workout's original day trade places this week.",
                style = MaterialTheme.typography.bodySmall,
                color = Brand.TextDim,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        LazyColumn(Modifier.heightIn(max = 430.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)) {
            items(workouts, key = { it.day.id }) { day ->
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                        .clickable { onPick(day.day.id, mode) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    day.sorted.firstOrNull()?.let { ExerciseThumb(it.exercise, size = 52.dp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(day.day.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${day.exercises.size} exercises · ${day.dominantGroup()?.label ?: "Mixed"}", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                    }
                    if (day.day.id == currentDayId) Tag("Today", emoji = "✅")
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                        .clickable { onPick(null, mode) }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Glyph("😴", 28.dp, tint = Brand.TextDim)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Rest day", style = MaterialTheme.typography.titleSmall)
                        Text("Take today off; your plan stays saved.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                    }
                }
            }
        }
        if (isSwapped) {
            TextButton(
                onClick = onReset,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            ) { Text("Use the scheduled workout", color = Brand.Ember) }
        }
    }
}

/** Equipment busy? Ranked alternatives first, then search the whole library. */
@Composable
fun ReplaceSheet(
    exerciseName: String,
    suggestions: List<Replacement>,
    all: List<ExerciseEntity>,
    excludeId: String,
    onDismiss: () -> Unit,
    onPick: (ExerciseEntity) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val terms = query.trim().lowercase()
    val results = if (terms.isEmpty()) emptyList() else all.filter { it.id != excludeId && (it.name.lowercase().contains(terms) || it.equipment.lowercase().contains(terms)) }
    SessionSheet(onDismiss) {
        Column(Modifier.padding(horizontal = 18.dp)) {
            Text("Replace $exerciseName", style = MaterialTheme.typography.titleLarge)
            Text("Sets you already logged stay in your history.", style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim)
            Spacer(Modifier.height(12.dp))
            SearchField(query, { query = it }, "Search the library")
        }
        LazyColumn(Modifier.heightIn(max = 520.dp).navigationBarsPadding(), contentPadding = PaddingValues(10.dp)) {
            if (terms.isEmpty()) {
                item { SectionTitle("Suggested", Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) }
                items(suggestions, key = { it.exercise.id }) { r -> ExercisePickRow(r.exercise, false, r.reason.takeIf { it.isNotBlank() }) { onPick(r.exercise) } }
                if (suggestions.isEmpty()) item { Text("No close match — search the library above.", color = Brand.TextDim, modifier = Modifier.padding(16.dp)) }
            } else items(results, key = { it.id }) { e -> ExercisePickRow(e, false, null) { onPick(e) } }
        }
    }
}

/** Quick form refresher without leaving the workout. */
@Composable
fun HowToSheet(exercise: ExerciseEntity, library: Map<String, ExerciseEntity>, animated: Boolean, onDismiss: () -> Unit, openFullGuide: () -> Unit) {
    SessionSheet(onDismiss) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = 18.dp).padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(exercise.name, style = MaterialTheme.typography.titleLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph(exercise.muscleGroup.emoji, 16.dp, Modifier.padding(end = 6.dp), tint = Brand.TextDim)
                Text(
                    listOfNotNull(exercise.muscleGroup.label, equipmentLabel(exercise.equipment).takeIf { it.isNotBlank() }).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim,
                )
            }
            Box(Modifier.fillMaxWidth().aspectRatio(1.3f).clip(MaterialTheme.shapes.large).background(Color.White)) {
                if (animated && exercise.gifUrl != null && exercise.userImage == null) AnimatedDemo(exercise)
                else ExerciseAnimatedGuide(exercise, Modifier.fillMaxWidth().aspectRatio(1.3f))
            }
            Directions(exercise)
            exercise.form?.let { FormSections(it, library, openExercise = {}) }
            GradientButton("Open full guide", openFullGuide, Modifier.fillMaxWidth(), brush = Brand.hero)
        }
    }
}
