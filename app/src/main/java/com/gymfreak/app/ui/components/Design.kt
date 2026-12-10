package com.gymfreak.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.Pop
import androidx.compose.ui.text.font.FontWeight

/** Readable content colour for a solid brush (maroon / cream); cream for gradients. */
fun brushContent(brush: Brush): Color = (brush as? SolidColor)?.value?.let(::contentFor) ?: Pop.Cream

/** Bottom space screens must leave free for the floating navigation dock. */
val LocalDockPadding = staticCompositionLocalOf { 0.dp }

val MuscleGroup.emoji: String
    get() = when (this) {
        MuscleGroup.CHEST -> "🏋️"
        MuscleGroup.BACK -> "🦾"
        MuscleGroup.SHOULDERS -> "🛡️"
        MuscleGroup.BICEPS -> "💪"
        MuscleGroup.TRICEPS -> "🔱"
        MuscleGroup.LEGS -> "🦵"
        MuscleGroup.CORE -> "🔥"
        MuscleGroup.CARDIO -> "🏃"
        MuscleGroup.MOBILITY -> "🧘"
        MuscleGroup.OTHER -> "⭐"
    }

val MuscleGroup.brush: Brush
    @androidx.compose.runtime.Composable get() = SolidColor(color)

/** Flat warm background (cream in light mode, espresso in dark mode). */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(Brand.Night), content = content)
}

/** Frosted glass surface with a hairline gradient border. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.large,
    tint: Color = Brand.Glass,
    border: Brush = Brand.glassStroke,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(shape)
            .background(tint)
            .border(1.5.dp, border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

/** Card filled with a brand gradient and decorative rings. */
@Composable
fun GradientCard(
    modifier: Modifier = Modifier,
    brush: Brush = Brand.aurora,
    onClick: (() -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier.clip(shape).background(brush)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.10f), size.minDimension * 0.55f, Offset(size.width * 0.95f, size.height * 0.05f))
                drawCircle(Color.White.copy(alpha = 0.07f), size.minDimension * 0.35f, Offset(size.width * 0.78f, size.height * 1.0f))
                drawCircle(Color.White.copy(alpha = 0.12f), size.minDimension * 0.42f, Offset(size.width * 0.95f, size.height * 0.05f), style = Stroke(2.dp.toPx()))
            },
    ) {
        CompositionLocalProvider(LocalContentColor provides brushContent(brush)) {
            Column(Modifier.padding(22.dp), content = content)
        }
    }
}

/** Big pill call-to-action with gradient fill and press-scale feedback. */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    emoji: String? = null,
    brush: Brush = Brand.ember,
    enabled: Boolean = true,
    height: Dp = 58.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    val content = brushContent(brush)
    Row(
        modifier.scale(scale).height(height).clip(CircleShape)
            .background(if (enabled) brush else SolidColor(Brand.GlassStrong))
            .clickable(interactionSource = interaction, indication = ripple(color = content), enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (emoji != null) Glyph(emoji, 20.dp, Modifier.padding(end = 10.dp), tint = content)
        if (icon != null) Icon(icon, null, tint = if (enabled) content else Brand.TextDim, modifier = Modifier.padding(end = 10.dp).size(20.dp))
        Text(
            text.uppercase(), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp),
            color = if (enabled) content else Brand.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Secondary pill: glass background, coloured label. */
@Composable
fun GlassButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = Brand.Text) {
    Row(
        modifier.height(48.dp).clip(CircleShape).background(Brand.Glass).border(1.5.dp, Brand.Stroke, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) Icon(icon, null, tint = color, modifier = Modifier.size(20.dp).padding(end = 0.dp))
        if (icon != null) Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun GlassIconButton(icon: ImageVector, contentDescription: String?, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Brand.Text, size: Dp = 44.dp, enabled: Boolean = true) {
    val iconTint = if (tint == Brand.Text || tint == Color.White) Pop.Maroon else tint
    Box(
        modifier.size(size).clip(ScallopShape).background(Pop.Pink)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription, tint = if (enabled) iconTint else iconTint.copy(alpha = 0.35f), modifier = Modifier.size(size * 0.46f)) }
}

/** Large editorial header used at the top of every screen. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    horizontalPadding: Dp = 18.dp,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = horizontalPadding).padding(top = 8.dp, bottom = 8.dp)) {
        if (onBack != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
            }
            Spacer(Modifier.height(14.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (eyebrow != null) Text(eyebrow.uppercase(), style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
                Text(title, style = MaterialTheme.typography.headlineLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim)
            }
            if (onBack == null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    }
}

/** Rounded gradient tile with an emoji, used for muscle groups and stats. */
@Composable
fun EmojiBadge(emoji: String, modifier: Modifier = Modifier, brush: Brush = Brand.ember, size: Dp = 44.dp, shape: Shape = RoundedCornerShape(size * 0.32f)) {
    Box(modifier.size(size).clip(shape).background(brush), contentAlignment = Alignment.Center) {
        Glyph(emoji, size * 0.48f, tint = brushContent(brush))
    }
}

/** Selectable pill chip: glass when idle, gradient when selected. */
@Composable
fun PillChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, emoji: String? = null, brush: Brush? = null) {
    val selectedBg = brush ?: SolidColor(Brand.Ember)
    val selectedText = brushContent(selectedBg)
    val text by animateColorAsState(if (selected) selectedText else Brand.Text, label = "chip")
    Row(
        modifier.height(38.dp).clip(CircleShape)
            .background(if (selected) selectedBg else SolidColor(Brand.Glass))
            .border(1.5.dp, if (selected) Color.Transparent else Brand.Stroke, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (emoji != null) Glyph(emoji, 16.dp, Modifier.padding(end = 6.dp), tint = text)
        Text(label, style = MaterialTheme.typography.labelLarge, color = text, maxLines = 1)
    }
}

/** Static tag pill. */
@Composable
fun Tag(text: String, modifier: Modifier = Modifier, emoji: String? = null, color: Color = Brand.Text) {
    Row(
        modifier.height(26.dp).clip(CircleShape).background(Brand.GlassStrong).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (emoji != null) Glyph(emoji, 14.dp, Modifier.padding(end = 4.dp), tint = color)
        Text(text, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Circular progress ring with gradient sweep. */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    stroke: Dp = 10.dp,
    brush: Brush = Brush.sweepGradient(listOf(Color.White, Color.White.copy(alpha = 0.7f), Color.White)),
    track: Color = Color.White.copy(alpha = 0.18f),
    content: @Composable BoxScope.() -> Unit = {},
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(450, easing = FastOutSlowInEasing), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            val inset = s / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - s, this.size.height - s)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(s))
            if (animated > 0f) drawArc(brush, -90f, 360f * animated, false, Offset(inset, inset), arcSize, style = Stroke(s, cap = StrokeCap.Round))
        }
        content()
    }
}

/** Gradient-coloured text. */
@Composable
fun GradientText(text: String, style: TextStyle, brush: Brush = Brand.ember, modifier: Modifier = Modifier) =
    Text(text, modifier, style = style.copy(brush = brush))

/** Section title with optional trailing action. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, emoji: String? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (emoji != null) Glyph(emoji, 22.dp, Modifier.padding(end = 8.dp), tint = Brand.Ember)
        Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Sandow metric card: solid colour tile with white numbers. */
@Composable
fun StatTile(value: String, label: String, emoji: String, modifier: Modifier = Modifier, brush: Brush = Brand.ember) {
    val content = brushContent(brush)
    Column(modifier.clip(MaterialTheme.shapes.large).background(brush).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.85f), modifier = Modifier.weight(1f), maxLines = 1)
            Glyph(emoji, 18.dp, tint = content)
        }
        Spacer(Modifier.height(18.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium, color = content, maxLines = 1)
    }
}

/** Sandow segmented control: options on a card, the selected one is a black (white in dark mode) pill. */
@Composable
fun SegmentedTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(CircleShape).background(Brand.GlassStrong).border(1.dp, Brand.Stroke, CircleShape).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                Modifier.weight(1f).height(34.dp).clip(CircleShape)
                    .background(if (active) Brand.Ember else Color.Transparent)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { Text(label, style = MaterialTheme.typography.labelMedium, color = if (active) Brand.OnEmber else Brand.TextDim) }
        }
    }
}

/** Sandow "Fitness Metrics" tile: coloured card, label + icon on top, mini chart and big value at the bottom. */
@Composable
fun MetricTile(
    label: String, value: String, unit: String, emoji: String, color: Color,
    modifier: Modifier = Modifier, bars: List<Float>? = null, line: List<Float>? = null, onClick: (() -> Unit)? = null,
) {
    val ink = contentFor(color)
    Column(
        modifier.width(150.dp).height(168.dp).clip(RoundedCornerShape(24.dp)).background(color)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = ink, modifier = Modifier.weight(1f), maxLines = 1)
            Glyph(emoji, 18.dp, tint = ink)
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)) {
            if (bars != null) Canvas(Modifier.fillMaxSize()) {
                val n = bars.size.coerceAtLeast(1)
                val slot = size.width / n
                val w = slot * 0.55f
                bars.forEachIndexed { i, v ->
                    val h = v.coerceIn(0.08f, 1f) * size.height
                    drawRoundRect(
                        ink.copy(alpha = if (v >= 0.99f) 1f else 0.45f),
                        Offset(i * slot + (slot - w) / 2, size.height - h), Size(w, h),
                        androidx.compose.ui.geometry.CornerRadius(w / 2),
                    )
                }
            }
            if (line != null && line.size > 1) Canvas(Modifier.fillMaxSize()) {
                val max = line.max().takeIf { it > 0 } ?: 1f
                val step = size.width / (line.size - 1)
                fun y(v: Float) = size.height - v / max * size.height * 0.9f
                val path = androidx.compose.ui.graphics.Path().apply {
                    line.forEachIndexed { i, v ->
                        val x = i * step
                        if (i == 0) moveTo(x, y(v)) else {
                            val px = (i - 1) * step
                            cubicTo((px + x) / 2, y(line[i - 1]), (px + x) / 2, y(v), x, y(v))
                        }
                    }
                }
                drawPath(path, ink, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = ink, maxLines = 1)
            if (unit.isNotEmpty()) Text(" $unit", style = MaterialTheme.typography.titleSmall, color = ink.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 3.dp))
        }
    }
}

/** Coloured rounded-square icon above a big number and a small label (Sandow "578 kcal / 7.5 km / 25 min"). */
@Composable
fun IconStat(emoji: String, value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(52.dp).clip(ScallopShape).background(color), contentAlignment = Alignment.Center) { Glyph(emoji, 24.dp, tint = contentFor(color)) }
        Spacer(Modifier.height(10.dp))
        Text(value, style = MaterialTheme.typography.headlineSmall, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim, maxLines = 1)
    }
}

/** Big centred metric: "heart 112 bpm". */
@Composable
fun BigMetric(emoji: String, value: String, unit: String, caption: String?, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom) {
            Glyph(emoji, 30.dp, Modifier.padding(bottom = 12.dp, end = 6.dp), tint = Brand.Ember)
            Text(value, style = MaterialTheme.typography.displayMedium)
            Text(" $unit", style = MaterialTheme.typography.headlineMedium, color = Brand.TextDim, modifier = Modifier.padding(bottom = 4.dp))
        }
        if (caption != null) Text(caption, style = MaterialTheme.typography.titleMedium)
    }
}

/** Sandow section header with an orange "See All" action. */
@Composable
fun SeeAllHeader(title: String, modifier: Modifier = Modifier, count: Int? = null, onSeeAll: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (count != null) Text(" ($count)", style = MaterialTheme.typography.titleLarge, color = Brand.TextDim)
        Spacer(Modifier.weight(1f))
        if (onSeeAll != null) Text(
            "See All", style = MaterialTheme.typography.labelLarge, color = Brand.TextDim,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onSeeAll).padding(4.dp),
        )
    }
}
