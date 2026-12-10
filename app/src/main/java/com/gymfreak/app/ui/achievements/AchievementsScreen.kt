package com.gymfreak.app.ui.achievements

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gymfreak.app.AppContainer
import com.gymfreak.app.domain.AchievementState
import com.gymfreak.app.domain.Achievements
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.EmojiBadge
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.GradientCard
import com.gymfreak.app.ui.components.ProgressRing
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.components.entrance
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import kotlinx.coroutines.flow.map

class AchievementsViewModel(c: AppContainer) : ViewModel() {
    val states = c.sessions.observeInsights().map { insights ->
        Achievements.evaluate(insights).sortedWith(compareByDescending<AchievementState> { it.unlocked }.thenByDescending { it.fraction })
    }.stateIn(this, Achievements.evaluate(emptyList()))
}

@Composable
fun AchievementsScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, _ -> AchievementsViewModel(c) }
    val states by vm.states.collectAsStateWithLifecycle()
    val unlocked = states.count { it.unlocked }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { ScreenHeader("Trophy Cabinet", eyebrow = "Achievements", onBack = onBack, horizontalPadding = 0.dp) }
        item(span = { GridItemSpan(maxLineSpan) }) {
            GradientCard(Modifier.fillMaxWidth(), brush = Brand.sunrise) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(unlocked.toFloat() / states.size, size = 86.dp, stroke = 9.dp) { Glyph("🏆", 38.dp, tint = Color.White) }
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Text("$unlocked / ${states.size}", style = MaterialTheme.typography.displaySmall)
                        Text("badges unlocked", style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.9f))
                        Text(
                            states.firstOrNull { !it.unlocked }?.let { "Next: ${it.achievement.title}" } ?: "All achievements unlocked",
                            style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
        itemsIndexed(states, key = { _, it -> it.achievement.id }) { i, s -> Badge(s, Modifier.entrance(i)) }
    }
}

@Composable
private fun Badge(s: AchievementState, modifier: Modifier) {
    val a = s.achievement
    GlassCard(modifier.fillMaxWidth(), border = if (s.unlocked) Brand.sunrise else Brand.glassStroke, contentPadding = 14.dp) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            EmojiBadge(
                if (s.unlocked) a.emoji else "🔒",
                Modifier.alpha(if (s.unlocked) 1f else 0.6f),
                brush = if (s.unlocked) Brand.aurora else Brush.linearGradient(listOf(Brand.GlassStrong, Brand.Glass)),
                size = 64.dp,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(a.title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(a.description, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), minLines = 2)
        Spacer(Modifier.height(10.dp))
        if (s.unlocked) {
            Text(
                ProgramCalendar.format(s.unlockedEpochDay!!, "d MMM yyyy"),
                style = MaterialTheme.typography.labelMedium.copy(brush = Brand.sunrise), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Brand.GlassStrong)) {
                Box(Modifier.fillMaxWidth(s.fraction).height(6.dp).clip(CircleShape).background(Brand.ember))
            }
            Text(
                "${s.progress.formatCompact()} / ${a.target.formatCompact()}",
                style = MaterialTheme.typography.labelSmall, color = Brand.TextDim, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
        }
    }
}

private fun Int.formatCompact() = if (this >= 10_000) "${this / 1000}k" else "%,d".format(this)
