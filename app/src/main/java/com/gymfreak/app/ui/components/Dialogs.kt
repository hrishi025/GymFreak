package com.gymfreak.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.Pop
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Feel Strong dialog shell: paper card, display title, scrollable body and pill actions. */
@Composable
private fun AppDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String,
    confirmEnabled: Boolean,
    destructive: Boolean,
    onConfirm: () -> Unit,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(horizontal = 22.dp).fillMaxWidth().widthIn(max = 460.dp).heightIn(max = 640.dp)
                .clip(RoundedCornerShape(28.dp)).background(Brand.Night).border(1.5.dp, Brand.Stroke, RoundedCornerShape(28.dp))
                .imePadding(),
        ) {
            Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 6.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(top = 4.dp))
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
            Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton("Cancel", onDismiss, Modifier.weight(1f))
                GradientButton(
                    confirmLabel, { onConfirm(); onDismiss() }, Modifier.weight(1f),
                    brush = SolidColor(if (destructive) Pop.Red else Brand.Ember), enabled = confirmEnabled, height = 48.dp,
                )
            }
        }
    }
}

private fun isDestructive(label: String) = label.split(' ').firstOrNull() in setOf("Delete", "Discard", "Remove", "Reset")

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String = "Confirm",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppDialog(title, onDismiss, confirmLabel, true, isDestructive(confirmLabel), onConfirm) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim)
    }
}

/** "– value +" control used for sets, reps, seconds and weeks. */
@Composable
fun Stepper(value: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier, step: Int = 1, min: Int = 0, max: Int = 9999, label: (Int) -> String = { it.toString() }) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        GlassIconButton(Icons.Filled.Remove, "Decrease", { onChange((value - step).coerceAtLeast(min)) }, size = 40.dp, enabled = value > min)
        Text(label(value), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.width(72.dp))
        GlassIconButton(Icons.Filled.Add, "Increase", { onChange((value + step).coerceAtMost(max)) }, size = 40.dp, enabled = value < max, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun glassFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Brand.Glass,
    unfocusedContainerColor = Brand.Glass,
    unfocusedBorderColor = Brand.Stroke,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
)

@Composable
fun NumberField(value: String, onChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, decimal: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> if (v.isEmpty() || v.matches(if (decimal) Regex("""\d{0,4}([.,]\d{0,2})?""") else Regex("""\d{0,4}"""))) onChange(v.replace(',', '.')) },
        label = { Text(label) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = glassFieldColors(),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier,
    )
}

@Composable
fun FormDialog(
    title: String,
    confirmEnabled: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = "Save",
    subtitle: String? = null,
    content: @Composable () -> Unit,
) {
    AppDialog(title, onDismiss, confirmLabel, confirmEnabled, isDestructive(confirmLabel), onConfirm, subtitle) { content() }
}

/** Drag handle for [AppBottomSheet]: a short maroon pill. */
@Composable
fun SheetHandle() {
    Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(width = 44.dp, height = 5.dp).clip(CircleShape).background(Brand.TextDim.copy(alpha = 0.45f)))
}

/**
 * App-wide bottom sheet: always fully expanded, warm background, rounded top and a consistent handle,
 * so sheets scroll their own content instead of half-opening.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    @Suppress("UNUSED_PARAMETER") containerColor: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = Brand.Night,
        contentColor = Brand.Text,
        scrimColor = Pop.Maroon.copy(alpha = 0.45f),
        dragHandle = { SheetHandle() },
        content = content,
    )
}

/** Title block used at the top of sheets. */
@Composable
fun SheetTitle(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(top = 2.dp))
    }
}
