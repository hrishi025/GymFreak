package com.gymfreak.app.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.gymfreak.app.GymFreakApp
import com.gymfreak.app.data.db.ExerciseEntity
import com.gymfreak.app.ui.theme.Brand

/** Human-friendly equipment name; hides placeholder values from the dataset. */
fun equipmentLabel(raw: String): String = when (raw.trim().lowercase()) {
    "", "none", "other" -> ""
    "body only" -> "Bodyweight"
    "e-z curl bar" -> "EZ bar"
    else -> raw.trim().replaceFirstChar { it.uppercase() }
}

/** All images for an exercise: the user's own photo first, then the bundled guide frames. */
@Composable
fun exerciseImageModels(exercise: ExerciseEntity): List<Any> {
    val app = LocalContext.current.applicationContext as GymFreakApp
    return remember(exercise.userImage, exercise.builtInImages) {
        listOfNotNull(exercise.userImage?.let { app.container.images.file(it) }) +
            exercise.builtInImages.map { "file:///android_asset/$it" }
    }
}

@Composable
fun ExerciseThumb(exercise: ExerciseEntity, modifier: Modifier = Modifier, size: Dp? = 56.dp, shape: Shape = MaterialTheme.shapes.small) {
    val model = exerciseImageModels(exercise).firstOrNull()
    Box(
        modifier.then(if (size != null) Modifier.size(size) else Modifier).clip(shape)
            .background(if (model == null) exercise.muscleGroup.brush else androidx.compose.ui.graphics.SolidColor(Brand.GlassStrong)),
        contentAlignment = Alignment.Center,
    ) {
        if (model != null) {
            AsyncImage(model = model, contentDescription = exercise.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Glyph(exercise.muscleGroup.emoji, (size ?: 64.dp) * 0.44f, tint = androidx.compose.ui.graphics.Color.White)
        }
    }
}

/**
 * Alternates between the start and end positions of an exercise so the user sees
 * the movement, like a lightweight GIF.
 */
@Composable
fun ExerciseAnimatedGuide(exercise: ExerciseEntity, modifier: Modifier = Modifier, frameMillis: Long = 1100) {
    val models = exerciseImageModels(exercise)
    val frames = exercise.builtInImages.takeIf { exercise.userImage == null && it.size > 1 }?.let { models } ?: models.take(1)
    var index by remember(frames) { mutableIntStateOf(0) }
    if (frames.size > 1) LaunchedEffect(frames) {
        while (true) { kotlinx.coroutines.delay(frameMillis); index = (index + 1) % frames.size }
    }
    Box(modifier.background(if (frames.isEmpty()) exercise.muscleGroup.brush else androidx.compose.ui.graphics.SolidColor(Brand.Ink)), contentAlignment = Alignment.Center) {
        if (frames.isEmpty()) {
            Glyph(exercise.muscleGroup.emoji, 72.dp, tint = androidx.compose.ui.graphics.Color.White)
        } else {
            Crossfade(targetState = frames[index.coerceIn(frames.indices)], animationSpec = tween(450), label = "guide") { model ->
                AsyncImage(model = model, contentDescription = exercise.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
fun EmptyState(emoji: String, title: String, body: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(
        modifier.fillMaxWidth().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        EmojiBadge(emoji, size = 76.dp, brush = Brand.aurora)
        Spacer(Modifier.height(6.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(6.dp))
            action()
        }
    }
}
