package com.gymfreak.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gymfreak.app.ui.theme.Brand

/** Dependency-free smooth line chart with gradient stroke, glow fill and grow-in animation. */
@Composable
fun LineChart(values: List<Double>, modifier: Modifier = Modifier) {
    val reveal = remember(values) { Animatable(0f) }
    LaunchedEffect(values) { reveal.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    val dot = Brand.Night
    val emberColor = Brand.Ember
    val flameColor = Brand.Flame
    Canvas(modifier.fillMaxWidth().height(190.dp)) {
        if (values.isEmpty()) return@Canvas
        val max = values.max()
        val min = values.min().let { if (it == max) it - 1 else it }
        val padY = 14.dp.toPx()
        val h = size.height - padY * 2
        val stepX = if (values.size > 1) size.width / (values.size - 1) else 0f
        fun point(i: Int) = Offset(
            if (values.size > 1) i * stepX else size.width / 2,
            padY + h - ((values[i] - min) / (max - min) * h * reveal.value).toFloat(),
        )
        repeat(4) { i ->
            val y = padY + h * i / 3f
            drawLine(Color.White.copy(alpha = 0.07f), Offset(0f, y), Offset(size.width, y), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
        }
        val line = Path().apply {
            values.indices.forEach { i ->
                val p = point(i)
                if (i == 0) moveTo(p.x, p.y) else {
                    val prev = point(i - 1)
                    val mid = (prev.x + p.x) / 2
                    cubicTo(mid, prev.y, mid, p.y, p.x, p.y)
                }
            }
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(point(values.lastIndex).x, size.height)
            lineTo(point(0).x, size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(emberColor.copy(alpha = 0.30f), Color.Transparent)))
        drawPath(line, Brush.horizontalGradient(listOf(flameColor, emberColor)), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        values.indices.forEach {
            drawCircle(dot, 6.dp.toPx(), point(it))
            drawCircle(emberColor, 4.dp.toPx(), point(it))
        }
    }
}

/** Rounded gradient bar chart with labels below each bar. */
@Composable
fun BarChart(values: List<Double>, labels: List<String>, modifier: Modifier = Modifier, highlightLast: Boolean = true) {
    val reveal = remember(values) { Animatable(0f) }
    LaunchedEffect(values) { reveal.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    val flameColor = Brand.Flame
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(130.dp)) {
            if (values.isEmpty()) return@Canvas
            val max = values.max().takeIf { it > 0 } ?: 1.0
            val slot = size.width / values.size
            val barW = slot * 0.5f
            val r = CornerRadius(barW / 2)
            values.forEachIndexed { i, v ->
                val x = i * slot + (slot - barW) / 2
                drawRoundRect(Color.White.copy(alpha = 0.06f), Offset(x, 0f), Size(barW, size.height), r)
                val bh = (v / max * size.height * reveal.value).toFloat()
                if (bh > 0) drawRoundRect(
                    if (highlightLast && i == values.lastIndex) Brush.verticalGradient(listOf(flameColor, Brand.Magenta), startY = size.height - bh, endY = size.height)
                    else Brush.verticalGradient(listOf(Brand.Violet.copy(alpha = 0.8f), Brand.Violet.copy(alpha = 0.3f)), startY = size.height - bh, endY = size.height),
                    Offset(x, size.height - bh), Size(barW, bh), r,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            labels.forEach {
                Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = Brand.TextDim, textAlign = TextAlign.Center)
            }
        }
    }
}
