package com.gymfreak.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gymfreak.app.ui.theme.Brand
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Short confirm buzz for completed sets / toggles. */
fun HapticFeedback.success() = performHapticFeedback(HapticFeedbackType.Confirm)
fun HapticFeedback.tick() = performHapticFeedback(HapticFeedbackType.SegmentTick)

/** Number that counts up from zero the first time it appears, then animates between values. */
@Composable
fun AnimatedNumber(value: Double, style: TextStyle, modifier: Modifier = Modifier, format: (Double) -> String = { it.toInt().toString() }) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(value) { target = value.toFloat() }
    val animated by animateFloatAsState(target, tween(220, easing = FastOutSlowInEasing), label = "number")
    Text(format(animated.toDouble()), modifier, style = style, maxLines = 1)
}

/** Kept for existing call sites; list content appears immediately instead of waiting through stagger delays. */
@Suppress("UNUSED_PARAMETER")
fun Modifier.entrance(index: Int = 0): Modifier = this

/** Quick pop (scale up and back) whenever [key] changes to a "true-ish" state. */
fun Modifier.popOn(key: Boolean): Modifier = composed {
    val scale = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(key) {
        if (first) { first = false; return@LaunchedEffect }
        if (key) {
            scale.animateTo(1.12f, tween(80))
            scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
        }
    }
    graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

data class RingSpec(val progress: Float, val colors: List<Color>)

/** Sandow-style concentric rounded-square progress rings (the "Steps Taken" graphic). */
@Composable
fun ActivityRings(rings: List<RingSpec>, modifier: Modifier = Modifier, size: Dp = 150.dp, stroke: Dp = 16.dp, gap: Dp = 4.dp, content: @Composable () -> Unit = {}) {
    val animated = rings.mapIndexed { i, r ->
        var target by remember { mutableFloatStateOf(0f) }
        LaunchedEffect(r.progress) { target = r.progress }
        animateFloatAsState(target, tween(600, easing = FastOutSlowInEasing), label = "ring$i").value
    }
    val track = com.gymfreak.app.ui.theme.Brand.Glass
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            rings.forEachIndexed { i, ring ->
                val inset = s / 2 + i * (s + gap.toPx())
                val w = this.size.width - inset * 2
                if (w <= s) return@forEachIndexed
                val radius = (w * 0.28f).coerceAtLeast(s / 2)
                val l = inset
                val t = inset
                val r = inset + w
                val b = inset + w
                // Starts at top-centre and runs clockwise, so progress grows like the Sandow rings.
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo((l + r) / 2, t)
                    lineTo(r - radius, t)
                    arcTo(androidx.compose.ui.geometry.Rect(r - 2 * radius, t, r, t + 2 * radius), -90f, 90f, false)
                    lineTo(r, b - radius)
                    arcTo(androidx.compose.ui.geometry.Rect(r - 2 * radius, b - 2 * radius, r, b), 0f, 90f, false)
                    lineTo(l + radius, b)
                    arcTo(androidx.compose.ui.geometry.Rect(l, b - 2 * radius, l + 2 * radius, b), 90f, 90f, false)
                    lineTo(l, t + radius)
                    arcTo(androidx.compose.ui.geometry.Rect(l, t, l + 2 * radius, t + 2 * radius), 180f, 90f, false)
                    close()
                }
                drawPath(path, track, style = Stroke(s))
                val p = animated[i].coerceIn(0f, 1f)
                if (p > 0f) {
                    val measure = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, false) }
                    val segment = androidx.compose.ui.graphics.Path()
                    measure.getSegment(0f, measure.length * p, segment, true)
                    drawPath(segment, ring.colors.first(), style = Stroke(s))
                }
            }
        }
        content()
    }
}

private data class Particle(val x: Float, val delay: Float, val speed: Float, val drift: Float, val size: Float, val spin: Float, val color: Color, val round: Boolean)

/** Lightweight confetti burst drawn on a Canvas, ~4 seconds. */
@Composable
fun Confetti(modifier: Modifier = Modifier, count: Int = 90, durationMs: Int = 2600) {
    val colors = listOf(Brand.Ember, Brand.Magenta, Brand.Violet, Brand.Mint, Brand.Sun, Brand.Aqua, Color.White)
    val particles = remember {
        List(count) {
            Particle(
                x = Random.nextFloat(), delay = Random.nextFloat() * 0.35f, speed = 0.55f + Random.nextFloat() * 0.6f,
                drift = (Random.nextFloat() - 0.5f) * 0.25f, size = 6f + Random.nextFloat() * 10f, spin = Random.nextFloat() * 720f,
                color = colors.random(), round = Random.nextBoolean(),
            )
        }
    }
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (t < 1f) withFrameNanos { now -> t = ((now - start) / 1_000_000f / durationMs).coerceAtMost(1f) }
    }
    if (t >= 1f) return
    Canvas(modifier.fillMaxSize()) {
        particles.forEach { p ->
            val local = ((t - p.delay) / (1f - p.delay)).coerceIn(0f, 1f)
            if (local <= 0f) return@forEach
            val y = -40f + local * p.speed * size.height * 1.4f
            val x = (p.x + p.drift * local + 0.03f * sin(local * 6f * PI.toFloat() + p.x * 10f)) * size.width
            val alpha = if (local > 0.8f) (1f - local) / 0.2f else 1f
            rotate(p.spin * local, Offset(x, y)) {
                if (p.round) drawCircle(p.color.copy(alpha = alpha), p.size / 2, Offset(x, y))
                else drawRect(p.color.copy(alpha = alpha), Offset(x - p.size / 2, y - p.size / 4), Size(p.size, p.size / 2))
            }
        }
    }
}
