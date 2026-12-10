package com.gymfreak.app.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.toRoute
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.ui.LibraryRoute
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.EmptyState
import com.gymfreak.app.ui.components.PillAction
import com.gymfreak.app.ui.components.ExerciseThumb
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.LocalDockPadding
import com.gymfreak.app.ui.components.PillChip
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.components.brush
import com.gymfreak.app.ui.components.emoji
import com.gymfreak.app.ui.components.equipmentLabel
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryState(
    val query: String = "",
    val muscle: MuscleGroup? = null,
    val exercises: List<ExerciseEntity> = emptyList(),
    val total: Int = 0,
    val selected: Set<String> = emptySet(),
)

class LibraryViewModel(private val c: AppContainer, handle: SavedStateHandle) : ViewModel() {
    private val route = handle.toRoute<LibraryRoute>()
    val pickForTraining = route.pickForTraining.takeIf { it > 0 }
    val pickForSession = route.pickForSession.takeIf { it > 0 }
    val isPicker = pickForTraining != null || pickForSession != null

    private val query = MutableStateFlow("")
    private val muscle = MutableStateFlow<MuscleGroup?>(null)
    private val selected = MutableStateFlow<List<String>>(emptyList())

    val state = combine(c.exercises.observeAll(), query, muscle, selected) { all, q, m, sel ->
        val terms = q.trim().lowercase()
        LibraryState(
            query = q, muscle = m, selected = sel.toSet(), total = all.size,
            exercises = all.filter { e ->
                (m == null || e.muscleGroup == m) &&
                    (terms.isEmpty() || e.name.lowercase().contains(terms) || e.equipment.lowercase().contains(terms) || e.muscleGroup.label.lowercase().contains(terms))
            },
        )
    }.stateIn(this, LibraryState())

    fun setQuery(q: String) { query.value = q }
    fun setMuscle(m: MuscleGroup?) { muscle.value = m }
    fun toggle(id: String) = selected.update { if (id in it) it - id else it + id }

    /** Adds the selected exercises (in tap order) to the target day / session. */
    suspend fun commit() {
        val all = c.exercises.observeAll().first().associateBy { it.id }
        val picked = selected.value.mapNotNull { all[it] }
        val rest = c.settings.settings.first().defaultRestSeconds
        pickForTraining?.let { trainingId -> picked.forEach { c.plans.addExercise(trainingId, it, rest) } }
        pickForSession?.let { c.sessions.addExercises(it, picked, rest) }
    }
}

@Composable
fun LibraryScreen(onBack: () -> Unit, openExercise: (String) -> Unit, onCreate: () -> Unit = {}) {
    val vm = appViewModel { c, h -> LibraryViewModel(c, h) }
    val state by vm.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val dock = LocalDockPadding.current

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(158.dp),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = dock + 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ScreenHeader(
                        title = if (vm.isPicker) "Add exercises" else "Exercise Library",
                        eyebrow = if (vm.isPicker) "Tap to select" else "${state.total} moves",
                        onBack = onBack,
                        horizontalPadding = 0.dp,
                        actions = { if (!vm.isPicker) PillAction("+ New", onCreate) },
                    )
                    SearchBar(state.query, vm::setQuery)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { PillChip("All", state.muscle == null, { vm.setMuscle(null) }, emoji = "✨") }
                        items(MuscleGroup.entries.filter { it != MuscleGroup.OTHER }) { m ->
                            PillChip(m.label, state.muscle == m, { vm.setMuscle(if (state.muscle == m) null else m) }, emoji = m.emoji, brush = m.brush)
                        }
                    }
                }
            }
            if (state.exercises.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState("🔍", "No exercises found", "Try another search, or create your own custom exercise.")
            }
            items(state.exercises, key = { it.id }) { e ->
                ExerciseCard(e, e.id in state.selected) { if (vm.isPicker) vm.toggle(e.id) else openExercise(e.id) }
            }
        }

        if (vm.isPicker) {
            if (state.selected.isNotEmpty()) GradientButton(
                "Add ${state.selected.size} to ${if (vm.pickForSession != null) "workout" else "day"}",
                { scope.launch { vm.commit(); onBack() } },
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 18.dp, vertical = 12.dp).fillMaxWidth(),
                icon = Icons.Rounded.Check,
            )
        }
    }
}

@Composable
private fun SearchBar(query: String, onChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(54.dp).clip(CircleShape).background(Brand.Glass).border(1.dp, Brand.glassStroke, CircleShape).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = Brand.TextDim)
        Box(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            if (query.isEmpty()) Text("Search exercises, equipment…", style = MaterialTheme.typography.bodyLarge, color = Brand.TextDim)
            BasicTextField(
                query, onChange, singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Brand.Text),
                cursorBrush = SolidColor(Brand.Ember),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) Icon(Icons.Rounded.Close, "Clear", tint = Brand.TextDim, modifier = Modifier.clip(CircleShape).clickable { onChange("") })
    }
}

@Composable
private fun ExerciseCard(e: ExerciseEntity, picked: Boolean, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.large
    Box(
        Modifier.fillMaxWidth().aspectRatio(0.82f).clip(shape)
            .border(if (picked) 2.5.dp else 1.dp, if (picked) Brand.ember else Brand.glassStroke, shape)
            .clickable(onClick = onClick),
    ) {
        ExerciseThumb(e, size = null, modifier = Modifier.fillMaxSize(), shape = shape)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Brand.Night.copy(alpha = 0.95f))))
        Row(
            Modifier.padding(10.dp).clip(CircleShape).background(Brand.Night.copy(alpha = 0.6f)).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Glyph(e.muscleGroup.emoji, 14.dp, tint = Color.White)
            Text(" ${e.muscleGroup.label}", style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
        if (picked) Box(
            Modifier.align(Alignment.TopEnd).padding(10.dp).size(30.dp).clip(CircleShape).background(Brand.ember),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = Brand.OnEmber) }
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(e.name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val sub = listOf(equipmentLabel(e.equipment), "Custom".takeIf { e.isCustom } ?: "").filter { it.isNotBlank() }.joinToString(" · ")
            if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f), maxLines = 1)
        }
    }
}
