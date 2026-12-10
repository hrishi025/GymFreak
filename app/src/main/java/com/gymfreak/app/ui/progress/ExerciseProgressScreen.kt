package com.gymfreak.app.ui.progress

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.toRoute
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.ExerciseProgressPoint
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.domain.formatSeconds
import com.gymfreak.app.domain.formatWeight
import com.gymfreak.app.ui.ExerciseProgressRoute
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.EmptyState
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.GradientCard
import com.gymfreak.app.ui.components.LineChart
import com.gymfreak.app.ui.components.PillChip
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.components.SectionTitle
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand

class ExerciseProgressViewModel(c: AppContainer, handle: SavedStateHandle) : ViewModel() {
    val route = handle.toRoute<ExerciseProgressRoute>()
    val points = c.sessions.observeProgress(route.exerciseId).stateIn(this, emptyList())
}

private enum class Metric(val label: String, val emoji: String, val pick: (ExerciseProgressPoint) -> Double?, val format: (Double) -> String) {
    Weight("Best weight", "🏋️", { it.maxWeightKg }, { "${formatWeight(it)} kg" }),
    Reps("Best reps", "🔁", { it.maxReps?.toDouble() }, { "${it.toInt()} reps" }),
    Volume("Volume", "📦", { it.volumeKg?.takeIf { v -> v > 0 } }, { "${formatWeight(it)} kg" }),
    Time("Total time", "⏱️", { it.totalSeconds?.toDouble() }, { formatSeconds(it.toInt()) }),
}

@Composable
fun ExerciseProgressScreen(onBack: () -> Unit, openSession: (Long) -> Unit) {
    val vm = appViewModel { c, h -> ExerciseProgressViewModel(c, h) }
    val points by vm.points.collectAsStateWithLifecycle()
    val available = Metric.entries.filter { m -> points.any { (m.pick(it) ?: 0.0) > 0 } }
    var selected by rememberSaveable { mutableStateOf<Metric?>(null) }
    val metric = selected?.takeIf { it in available } ?: available.firstOrNull()
    val inset = Modifier.padding(horizontal = 18.dp)
    // Derived here (not inside the lazy DSL) so a deleted workout can't leave a stale metric with an empty series.
    val series = metric?.let { m -> points.mapNotNull { p -> m.pick(p)?.let { p to it } } }.orEmpty()
    val best = series.maxByOrNull { it.second }

    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
        item { ScreenHeader(vm.route.name, eyebrow = "Exercise progress", onBack = onBack) }
        if (metric == null || best == null) {
            item { EmptyState("📉", "No data yet", "Complete sets of this exercise in a workout to see your progress.") }
            return@LazyColumn
        }
        val first = series.firstOrNull()?.second
        val last = series.lastOrNull()?.second
        item {
            Row(inset.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                available.forEach { m -> PillChip(m.label, m == metric, { selected = m }, emoji = m.emoji) }
            }
        }
        item {
            GradientCard(inset.fillMaxWidth().padding(top = 8.dp), brush = Brand.aurora) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Glyph("🏆", 42.dp, tint = Color.White)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("PERSONAL BEST", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                        Text(metric.format(best.second), style = MaterialTheme.typography.displaySmall)
                        Text(ProgramCalendar.format(best.first.epochDay, "d MMM yyyy"), style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                    }
                }
                if (series.size > 1 && first != null && last != null && first > 0) {
                    val change = (last - first) / first * 100
                    Spacer(Modifier.width(1.dp))
                    Text(
                        (if (change >= 0) "+" else "") + "%.0f%% since your first session".format(change),
                        style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
        }
        item {
            SectionTitle(metric.label, inset, emoji = metric.emoji)
            GlassCard(inset.fillMaxWidth()) { LineChart(series.map { it.second }) }
        }
        item { SectionTitle("Sessions", inset, emoji = "🗓️") }
        items(series.reversed(), key = { it.first.sessionId }) { (p, v) ->
            GlassCard(inset.fillMaxWidth().padding(bottom = 8.dp), onClick = { openSession(p.sessionId) }, contentPadding = 14.dp, shape = MaterialTheme.shapes.medium) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ProgramCalendar.format(p.epochDay, "EEE, d MMM yyyy"), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    if (p == best.first) Glyph("🏆", 18.dp, Modifier.padding(end = 4.dp), tint = Brand.Ember)
                    Text(metric.format(v), style = MaterialTheme.typography.titleMedium.copy(brush = Brand.ember))
                }
            }
        }
    }
}
