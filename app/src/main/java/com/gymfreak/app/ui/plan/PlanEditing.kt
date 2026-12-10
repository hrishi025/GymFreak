@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.gymfreak.app.ui.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.PlanEntity
import com.gymfreak.app.data.db.TrainingWithExercises
import com.gymfreak.app.data.seed.DayTemplate
import com.gymfreak.app.data.seed.PlanTemplate
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.domain.plural
import com.gymfreak.app.ui.PlanEditorRoute
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.AppBottomSheet
import com.gymfreak.app.ui.components.ConfirmDialog
import com.gymfreak.app.ui.components.FormDialog
import com.gymfreak.app.ui.components.GlassButton
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.PillCta
import com.gymfreak.app.ui.components.ScallopButton
import com.gymfreak.app.ui.components.ScallopShape
import com.gymfreak.app.ui.components.ScallopThumb
import com.gymfreak.app.ui.components.SheetTitle
import com.gymfreak.app.ui.components.Stepper
import com.gymfreak.app.ui.components.StickerPill
import com.gymfreak.app.ui.components.estimatedMinutes
import com.gymfreak.app.ui.components.glassFieldColors
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.theme.Pop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// Customize a library program before creating it
// ---------------------------------------------------------------------------------------------

/** Template with its own name/length, the week shifted to start on [startDow] and only the [kept] training days. */
fun PlanTemplate.customized(name: String, weeks: Int, startDow: Int, kept: Set<Int>): PlanTemplate {
    val offset = startDow - 1
    val moved = days.filter { it.dayOfWeek in kept && !it.isRestDay && it.items.isNotEmpty() }
        .map { it.copy(dayOfWeek = (it.dayOfWeek - 1 + offset) % 7 + 1) }
    val week = (1..7).map { dow -> moved.firstOrNull { it.dayOfWeek == dow } ?: DayTemplate(dow, "Rest", isRestDay = true) }
    return copy(name = name, totalWeeks = weeks, days = week)
}

/**
 * Sheet to tailor a program: name, program length, which weekday the week starts on and which training days to keep.
 * Shows the resulting week before creating it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeProgramSheet(template: PlanTemplate, onCreate: (PlanTemplate, Boolean) -> Unit, onDismiss: () -> Unit) {
    val trainingDays = template.days.filter { !it.isRestDay && it.items.isNotEmpty() }
    var name by rememberSaveable(template.id) { mutableStateOf(template.name) }
    var weeks by rememberSaveable(template.id) { mutableIntStateOf(template.totalWeeks) }
    var start by rememberSaveable(template.id) { mutableIntStateOf(1) }
    var kept by rememberSaveable(template.id) { mutableStateOf(trainingDays.map { it.dayOfWeek }.toSet().toList()) }
    var activate by rememberSaveable(template.id) { mutableStateOf(true) }
    val preview = template.customized(name.trim().ifBlank { template.name }, weeks, start, kept.toSet())

    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.navigationBarsPadding().imePadding().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SheetTitle("Customize ${template.name}", "Make it fit your week. You can still edit any day or exercise afterwards.")
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(40) }, label = { Text("Plan name") }, singleLine = true,
                    colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth(),
                )
                Label("Program length")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Stepper(weeks, { weeks = it }, min = 1, max = 52, label = { plural(it, "week") })
                    Spacer(Modifier.weight(1f))
                    if (weeks != template.totalWeeks) Text("Original: ${template.totalWeeks}", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
                }
                Label("Start the program week on")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { d -> Chip(ProgramCalendar.dayName(d).take(3), start == d) { start = d } }
                }
                Label("Training days to include")
                trainingDays.forEach { day ->
                    val on = day.dayOfWeek in kept
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.Glass)
                            .border(1.5.dp, Brand.Stroke, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(day.title, style = MaterialTheme.typography.titleSmall)
                            Text("${plural(day.items.size, "exercise")} · ${plural(day.items.sumOf { it.targets.size }, "set")}", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                        }
                        Switch(on, { kept = if (on) kept - day.dayOfWeek else kept + day.dayOfWeek }, colors = switchColors(), enabled = !on || kept.size > 1)
                    }
                }
                Label("Your week")
                WeekStrip(preview)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Make it my active plan", style = MaterialTheme.typography.titleSmall)
                        Text("Today and the weekly goal will follow it.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                    }
                    Switch(activate, { activate = it }, colors = switchColors())
                }
            }
            PillCta("Create plan", { onCreate(preview, activate) }, Modifier.fillMaxWidth().padding(top = 12.dp), enabled = name.isNotBlank() && kept.isNotEmpty())
        }
    }
}

@Composable
private fun Label(text: String) = Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = Pop.Teal)

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text, style = MaterialTheme.typography.labelMedium, color = if (selected) Brand.OnEmber else Brand.Text,
        modifier = Modifier.clip(CircleShape).background(if (selected) Brand.Ember else Brand.Glass)
            .border(1.5.dp, if (selected) Color.Transparent else Brand.Stroke, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
private fun WeekStrip(t: PlanTemplate) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (1..7).forEach { d ->
            val day = t.days.firstOrNull { it.dayOfWeek == d }?.takeIf { !it.isRestDay && it.items.isNotEmpty() }
            Column(
                Modifier.weight(1f).height(62.dp).clip(RoundedCornerShape(12.dp)).background(if (day != null) Pop.Lime else Brand.GlassStrong).padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(ProgramCalendar.dayName(d).take(1), style = MaterialTheme.typography.labelSmall, color = if (day != null) Pop.Maroon else Brand.TextDim)
                Text(
                    day?.title ?: "Rest", style = MaterialTheme.typography.labelSmall.copy(fontSize = androidx.compose.ui.unit.TextUnit(8f, androidx.compose.ui.unit.TextUnitType.Sp)),
                    color = if (day != null) Pop.Maroon else Brand.TextDim, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Duplicate
// ---------------------------------------------------------------------------------------------

@Composable
fun DuplicatePlanDialog(plan: PlanEntity, onDuplicate: (name: String, independent: Boolean, activate: Boolean) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable(plan.id) { mutableStateOf("${plan.name} (copy)".take(40)) }
    var independent by rememberSaveable(plan.id) { mutableStateOf(true) }
    var activate by rememberSaveable(plan.id) { mutableStateOf(false) }
    FormDialog(
        title = "Duplicate plan",
        subtitle = "Make a copy you can change freely, e.g. a harder version or a different split.",
        confirmLabel = "Duplicate",
        confirmEnabled = name.isNotBlank(),
        onConfirm = { onDuplicate(name.trim(), independent, activate) },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(name, { name = it.take(40) }, label = { Text("New plan name") }, singleLine = true, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
        ToggleRow("Copy the trainings too", if (independent) "Edits to the copy won't change the original plan." else "Both plans share the same trainings; editing one edits both.", independent) { independent = it }
        ToggleRow("Make it my active plan", "Switch to the copy right away.", activate) { activate = it }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
        }
        Switch(checked, onChange, colors = switchColors())
    }
}

// ---------------------------------------------------------------------------------------------
// Plan editor
// ---------------------------------------------------------------------------------------------

class PlanEditorViewModel(private val c: AppContainer, val planId: Long) : ViewModel() {
    val plan = c.plans.observePlans().map { list -> list.firstOrNull { it.id == planId } }.stateIn(this, null)
    val allDays = c.plans.observeAllDays().stateIn(this, emptyList())
    val trainings = c.plans.observeTrainings().stateIn(this, emptyList())
    val plans = c.plans.observePlans().stateIn(this, emptyList())

    fun update(p: PlanEntity) = viewModelScope.launch { c.plans.updatePlan(p) }
    fun extend(p: PlanEntity, weeks: Int) = viewModelScope.launch { c.plans.extend(p, weeks) }
    fun restart(p: PlanEntity) = viewModelScope.launch { c.plans.restartProgram(p) }
    fun activate() = viewModelScope.launch { c.plans.setActive(planId) }
    fun delete(p: PlanEntity, then: () -> Unit) = viewModelScope.launch { c.plans.deletePlan(p); then() }
    fun duplicate(p: PlanEntity, name: String, independent: Boolean, activate: Boolean, then: (Long) -> Unit) =
        viewModelScope.launch { then(c.plans.duplicate(p, name, independent, activate)) }
    fun assign(dow: Int, trainingId: Long?) = viewModelScope.launch { c.plans.assign(planId, dow, trainingId) }
    fun makeUnique(dow: Int, then: (Long) -> Unit) = viewModelScope.launch { c.plans.makeDayUnique(planId, dow)?.let(then) }
    fun swap(a: Int, b: Int) = viewModelScope.launch { c.plans.swapDays(planId, a, b) }
    fun createTraining(name: String, then: (Long) -> Unit) = viewModelScope.launch { then(c.plans.createTraining(name)) }
}

private sealed interface EditorDialog {
    data object Details : EditorDialog
    data object Duplicate : EditorDialog
    data object Delete : EditorDialog
    data object NewTraining : EditorDialog
    data class Assign(val dow: Int) : EditorDialog
    data class Move(val dow: Int) : EditorDialog
}

/** Edit any plan: details, length (extend), restart, duplicate, activate, and every weekday's training. */
@Composable
fun PlanEditorScreen(onBack: () -> Unit, openTraining: (Long) -> Unit, openPlan: (Long) -> Unit) {
    val vm = appViewModel { c, h -> PlanEditorViewModel(c, h.toRoute<PlanEditorRoute>().planId) }
    val plan by vm.plan.collectAsStateWithLifecycle()
    val allDays by vm.allDays.collectAsStateWithLifecycle()
    val trainings by vm.trainings.collectAsStateWithLifecycle()
    val plans by vm.plans.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<EditorDialog?>(null) }
    val p = plan ?: run {
        if (plans.isNotEmpty()) androidx.compose.runtime.LaunchedEffect(Unit) { onBack() }
        return
    }
    val days = allDays.filter { it.planId == p.id }
    val byId = trainings.associateBy { it.training.id }
    val sharedCount = { trainingId: Long, dow: Int -> allDays.count { it.trainingId == trainingId && !(it.planId == p.id && it.dayOfWeek == dow) } }
    val week = ProgramCalendar.weekNumber(p)
    val gate = com.gymfreak.app.ui.premium.rememberPremiumGate()
    val premium = com.gymfreak.app.ui.premium.LocalTier.current == com.gymfreak.app.data.premium.Tier.PREMIUM

    LazyColumn(contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                ScallopButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack, size = 42.dp)
                Spacer(Modifier.weight(1f))
                Text("EDIT PLAN", style = MaterialTheme.typography.labelMedium, color = Brand.TextDim)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.size(42.dp))
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(p.name, style = MaterialTheme.typography.displaySmall)
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (p.isActive) StickerPill("ACTIVE", Pop.Lime, tilt = -2f, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
                    StickerPill(plural(p.totalWeeks, "week"), Pop.Pink, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
                    StickerPill("${days.count { it.trainingId != null }} days/wk", Pop.Tangerine, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
                    if (week != null) StickerPill(if (week > p.totalWeeks) "Complete" else "Week $week", Pop.Lavender, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
                }
                if (p.description.isNotBlank()) Text(p.description, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(top = 8.dp))
            }
        }
        item { ActionGrid(p, premium, onDetails = { dialog = EditorDialog.Details }, onDuplicate = { gate { dialog = EditorDialog.Duplicate } }, onDelete = { dialog = EditorDialog.Delete }, vm = vm) }
        item {
            GlassCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp), contentPadding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Program length", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    if (!premium) com.gymfreak.app.ui.premium.PremiumBadge()
                }
                Text(
                    if (week == null) "Starts next week." else if (week > p.totalWeeks) "Finished. Extend it or restart from this week."
                    else "You're in week $week of ${p.totalWeeks}.",
                    style = MaterialTheme.typography.bodySmall, color = Brand.TextDim,
                )
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton("+1 week", { gate { vm.extend(p, 1) } }, Modifier.weight(1f))
                    GlassButton("+4 weeks", { gate { vm.extend(p, 4) } }, Modifier.weight(1f))
                    GlassButton("−1", { gate { vm.extend(p, -1) } }, Modifier.weight(0.6f))
                }
                GlassButton("Restart from this week", { vm.restart(p) }, Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
        item {
            Text("Weekly Schedule", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 20.dp, top = 6.dp))
            Text("Assign, swap or edit any day. Trainings marked “shared” are also used by another plan.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(horizontal = 20.dp))
        }
        (1..7).forEach { dow ->
            val day = days.firstOrNull { it.dayOfWeek == dow }
            val training = day?.trainingId?.let(byId::get)
            item(key = "dow_$dow") {
                DayRow(
                    dow = dow,
                    training = training,
                    shared = training?.let { sharedCount(it.training.id, dow) } ?: 0,
                    onAssign = { dialog = EditorDialog.Assign(dow) },
                    onEdit = training?.let { t -> { openTraining(t.training.id) } },
                    onMakeUnique = training?.let { { gate { vm.makeUnique(dow) { id -> openTraining(id) } } } },
                    onMove = { gate { dialog = EditorDialog.Move(dow) } },
                    premium = premium,
                    onClear = training?.let { { vm.assign(dow, null) } },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
    }

    when (val d = dialog) {
        EditorDialog.Details -> EditPlanDialog(p, onSave = { vm.update(it); dialog = null }, onDismiss = { dialog = null })
        EditorDialog.Duplicate -> DuplicatePlanDialog(
            p,
            onDuplicate = { name, independent, activate -> vm.duplicate(p, name, independent, activate) { openPlan(it) } },
            onDismiss = { dialog = null },
        )
        EditorDialog.Delete -> ConfirmDialog(
            "Delete ${p.name}?", "The weekly schedule is removed. Trainings and workout history stay intact.", "Delete",
            onConfirm = { vm.delete(p, onBack) }, onDismiss = { dialog = null },
        )
        EditorDialog.NewTraining -> CreateTrainingDialog(
            onCreate = { name -> vm.createTraining(name) { id -> dialog = null; openTraining(id) } },
            onDismiss = { dialog = null },
        )
        is EditorDialog.Assign -> AssignTrainingSheet(
            weekday = d.dow,
            trainings = trainings,
            selectedId = days.firstOrNull { it.dayOfWeek == d.dow }?.trainingId,
            onAssign = { vm.assign(d.dow, it); dialog = null },
            onCreate = { dialog = EditorDialog.NewTraining },
            onDismiss = { dialog = null },
        )
        is EditorDialog.Move -> MoveDaySheet(d.dow, days.associate { it.dayOfWeek to (it.trainingId?.let(byId::get)?.training?.name ?: "Rest") }, onPick = { vm.swap(d.dow, it); dialog = null }, onDismiss = { dialog = null })
        null -> Unit
    }
}

@Composable
private fun ActionGrid(p: PlanEntity, premium: Boolean, onDetails: () -> Unit, onDuplicate: () -> Unit, onDelete: () -> Unit, vm: PlanEditorViewModel) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Action("✏️", "Details", Pop.Lime, Modifier.weight(1f), onDetails)
        Action(if (premium) "📄" else "🔒", "Duplicate", Pop.Tangerine, Modifier.weight(1f), onDuplicate)
        if (p.isActive) Action("✓", "Active", Pop.Teal, Modifier.weight(1f)) {}
        else Action("⚡", "Set active", Pop.Teal, Modifier.weight(1f)) { vm.activate() }
        Action("🗑", "Delete", Pop.Pink, Modifier.weight(1f), onDelete)
    }
}

@Composable
private fun Action(emoji: String, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(color).clickable(onClick = onClick).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(emoji, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.labelSmall, color = com.gymfreak.app.ui.components.contentFor(color))
    }
}

@Composable
private fun DayRow(
    dow: Int,
    training: TrainingWithExercises?,
    shared: Int,
    onAssign: () -> Unit,
    onEdit: (() -> Unit)?,
    onMakeUnique: (() -> Unit)?,
    onMove: () -> Unit,
    onClear: (() -> Unit)?,
    premium: Boolean,
    modifier: Modifier,
) {
    val lock = if (premium) "" else "  ★"
    var menu by remember { mutableStateOf(false) }
    GlassCard(modifier.fillMaxWidth(), onClick = onEdit ?: onAssign, contentPadding = 12.dp, shape = MaterialTheme.shapes.medium) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (training == null) Box(Modifier.size(48.dp).clip(ScallopShape).background(Pop.Lavender), contentAlignment = Alignment.Center) { Glyph("😴", 20.dp, tint = Color.White) }
            else ScallopThumb(training.sorted.firstOrNull()?.exercise, 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(ProgramCalendar.dayName(dow).uppercase(), style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
                Text(training?.training?.name ?: "Rest day", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    training?.let { "${plural(it.exercises.size, "exercise")} · ~${it.estimatedMinutes()} min" } ?: "Tap to assign a training",
                    style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, maxLines = 1,
                )
                if (shared > 0) Text("Shared · used on ${plural(shared, "other day")}", style = MaterialTheme.typography.labelSmall, color = Pop.Teal)
            }
            Text(
                if (training == null) "Assign" else "Change", style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.clip(CircleShape).background(Brand.GlassStrong).border(1.dp, Brand.Stroke, CircleShape).clickable(onClick = onAssign).padding(horizontal = 11.dp, vertical = 6.dp),
            )
            Box {
                Box(Modifier.padding(start = 4.dp).size(34.dp).clip(CircleShape).clickable { menu = true }, contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(Icons.Rounded.MoreHoriz, "Day options", tint = Brand.TextDim)
                }
                DropdownMenu(menu, onDismissRequest = { menu = false }, containerColor = Brand.Night) {
                    if (onEdit != null) DropdownMenuItem(text = { Text("Edit exercises") }, onClick = { menu = false; onEdit() })
                    if (onMakeUnique != null) DropdownMenuItem(
                        text = { Text((if (shared > 0) "Make a unique copy to edit" else "Duplicate this training") + lock) },
                        onClick = { menu = false; onMakeUnique() },
                    )
                    DropdownMenuItem(text = { Text("Move / swap with another day$lock") }, onClick = { menu = false; onMove() })
                    if (onClear != null) DropdownMenuItem(text = { Text("Make it a rest day") }, onClick = { menu = false; onClear() })
                }
            }
        }
    }
}

@Composable
private fun MoveDaySheet(from: Int, names: Map<Int, String>, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetTitle("Swap ${ProgramCalendar.dayName(from)}", "Pick the day to swap with; both days trade their trainings.")
            (1..7).filter { it != from }.forEach { d ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brand.Glass).border(1.5.dp, Brand.Stroke, RoundedCornerShape(18.dp))
                        .clickable { onPick(d) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(ProgramCalendar.dayName(d), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), modifier = Modifier.width(110.dp))
                    Text(names[d] ?: "Rest", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("⇄", style = MaterialTheme.typography.titleMedium, color = Pop.Teal)
                }
            }
        }
    }
}
