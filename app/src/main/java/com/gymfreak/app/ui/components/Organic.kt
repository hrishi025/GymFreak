package com.gymfreak.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.data.db.MuscleGroup
import com.gymfreak.app.ui.theme.Pop

/** Readable content colour (maroon or cream) for a solid background. */
fun contentFor(background: Color): Color = if (background.luminance() > 0.4f) Pop.Maroon else Pop.Cream

/** Muscle colours from the Feel Strong prototype. */
val MuscleGroup.color: Color
    get() = when (this) {
        MuscleGroup.CHEST -> Pop.Lime
        MuscleGroup.BACK -> Pop.Teal
        MuscleGroup.SHOULDERS -> Pop.Tangerine
        MuscleGroup.BICEPS -> Pop.Lavender
        MuscleGroup.TRICEPS -> Pop.Pink
        MuscleGroup.LEGS -> Pop.Lavender
        MuscleGroup.CORE -> Pop.Pink
        MuscleGroup.CARDIO -> Pop.Teal
        MuscleGroup.MOBILITY -> Pop.Lime
        MuscleGroup.OTHER -> Pop.Tangerine
    }

/** Text colour on top of [color]. */
val MuscleGroup.ink: Color get() = contentFor(color)

/**
 * Shape from an SVG path in objectBoundingBox units (0..1). Supports absolute M, L, C and Z, which is all the
 * prototype's organic masks use.
 */
class UnitPathShape(private val d: String) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val tokens = Regex("[MLCZ]|-?\\d*\\.?\\d+").findAll(d).map { it.value }.toList()
        val path = Path()
        var i = 0
        var cmd = 'M'
        fun n() = tokens[i++].toFloat()
        while (i < tokens.size) {
            val t = tokens[i]
            if (t.length == 1 && t[0].isLetter()) { cmd = t[0]; i++; if (cmd == 'Z') { path.close(); continue } }
            when (cmd) {
                'M' -> { path.moveTo(n() * size.width, n() * size.height); cmd = 'L' }
                'L' -> path.lineTo(n() * size.width, n() * size.height)
                'C' -> path.cubicTo(n() * size.width, n() * size.height, n() * size.width, n() * size.height, n() * size.width, n() * size.height)
                else -> i++
            }
        }
        return Outline.Generic(path)
    }
}

/** 10-point scalloped badge (exercise thumbnails, round icon buttons). */
val ScallopShape = UnitPathShape(
    "M 0.50,0.02 C 0.56,0.02 0.60,0.09 0.66,0.11 C 0.72,0.13 0.79,0.09 0.84,0.14 C 0.89,0.19 0.86,0.27 0.89,0.33 " +
        "C 0.92,0.39 0.99,0.43 0.99,0.50 C 0.99,0.57 0.92,0.61 0.89,0.67 C 0.86,0.73 0.89,0.81 0.84,0.86 " +
        "C 0.79,0.91 0.72,0.87 0.66,0.89 C 0.60,0.91 0.56,0.98 0.50,0.98 C 0.44,0.98 0.40,0.91 0.34,0.89 " +
        "C 0.28,0.87 0.21,0.91 0.16,0.86 C 0.11,0.81 0.14,0.73 0.11,0.67 C 0.08,0.61 0.01,0.57 0.01,0.50 " +
        "C 0.01,0.43 0.08,0.39 0.11,0.33 C 0.14,0.27 0.11,0.19 0.16,0.14 C 0.21,0.09 0.28,0.13 0.34,0.11 " +
        "C 0.40,0.09 0.44,0.02 0.50,0.02 Z",
)

/** Notched clover mask used for the live workout photo card. */
val CloverShape = UnitPathShape(
    "M 0.22,0.02 L 0.78,0.02 C 0.92,0.02 0.98,0.12 0.98,0.24 C 0.98,0.34 0.92,0.42 0.84,0.46 C 0.79,0.48 0.79,0.52 0.84,0.54 " +
        "C 0.92,0.58 0.98,0.66 0.98,0.76 C 0.98,0.89 0.90,0.98 0.76,0.98 C 0.65,0.98 0.56,0.92 0.51,0.84 " +
        "C 0.49,0.80 0.45,0.80 0.43,0.84 C 0.39,0.92 0.30,0.98 0.20,0.98 C 0.08,0.98 0.02,0.88 0.02,0.75 " +
        "L 0.02,0.24 C 0.02,0.10 0.10,0.02 0.22,0.02 Z",
)

/** Sculpted arch portrait mask for the Today hero. */
val ArchShape = UnitPathShape(
    "M 0.5,0.02 C 0.78,0.02 0.94,0.22 0.94,0.52 C 0.94,0.78 0.84,0.97 0.5,0.99 C 0.16,0.97 0.06,0.78 0.06,0.52 " +
        "C 0.06,0.22 0.22,0.02 0.5,0.02 Z",
)

/** Bold six-arm asterisk drawn behind the Today hero portrait. */
@Composable
fun Starburst(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val armW = size.minDimension * 0.24f
        val armH = size.minDimension * 0.94f
        val tl = Offset(center.x - armW / 2, center.y - armH / 2)
        listOf(0f, 60f, 120f).forEach { deg ->
            rotate(deg) { drawRoundRect(color, tl, Size(armW, armH), CornerRadius(armW * 0.3f)) }
        }
    }
}

/** Tilted sticker pill ("🔥 320 kcal", "ACTIVE", "+50 PTS"). */
@Composable
fun StickerPill(
    text: String,
    background: Color,
    modifier: Modifier = Modifier,
    tilt: Float = 0f,
    content: Color = contentFor(background),
    style: TextStyle = MaterialTheme.typography.titleLarge.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize * 0.8f),
    horizontal: Dp = 14.dp,
    vertical: Dp = 5.dp,
) {
    Box(modifier.rotate(tilt).clip(CircleShape).background(background).padding(horizontal = horizontal, vertical = vertical)) {
        Text(text, style = style, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Pink scalloped round button (back, settings, pause, info). */
@Composable
fun ScallopButton(icon: ImageVector, contentDescription: String?, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 46.dp, color: Color = Pop.Pink) {
    Box(
        modifier.size(size).clip(ScallopShape).background(color).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription, tint = contentFor(color), modifier = Modifier.size(size * 0.46f)) }
}

/** Exercise photo clipped to a scallop. */
@Composable
fun ScallopThumb(exercise: ExerciseEntity?, size: Dp, modifier: Modifier = Modifier, muscle: MuscleGroup? = exercise?.muscleGroup) {
    if (exercise != null) ExerciseThumb(exercise, modifier, size = size, shape = ScallopShape)
    else Box(
        modifier.size(size).clip(ScallopShape).background((muscle ?: MuscleGroup.OTHER).color),
        contentAlignment = Alignment.Center,
    ) { Glyph((muscle ?: MuscleGroup.OTHER).emoji, size * 0.44f, tint = (muscle ?: MuscleGroup.OTHER).ink) }
}

/** Full-bleed maroon pill used for primary CTAs inside the redesigned screens. */
@Composable
fun PillCta(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, background: Color? = null, enabled: Boolean = true) =
    GradientButton(text, onClick, modifier, brush = androidx.compose.ui.graphics.SolidColor(background ?: com.gymfreak.app.ui.theme.Brand.Ember), enabled = enabled, height = 54.dp)

/** Small maroon pill action used in screen headers ("+ New", "+ New Plan"). */
@Composable
fun PillAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(CircleShape).background(com.gymfreak.app.ui.theme.Brand.Ember).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text.uppercase(), color = com.gymfreak.app.ui.theme.Brand.OnEmber, maxLines = 1,
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = androidx.compose.ui.unit.TextUnit(0.8f, androidx.compose.ui.unit.TextUnitType.Sp)),
        )
    }
}
