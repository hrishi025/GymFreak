package com.gymfreak.app.ui.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import com.gymfreak.app.ui.components.entrance
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.DayWithExercises
import com.gymfreak.app.data.db.PlanEntity
import com.gymfreak.app.data.db.PlanDayEntity
import com.gymfreak.app.data.seed.PlanTemplate
import com.gymfreak.app.data.seed.PlanTemplates
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.domain.plural
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.ConfirmDialog
import com.gymfreak.app.ui.components.EmojiBadge
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.FormDialog
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.GlassIconButton
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.LocalDockPadding
import com.gymfreak.app.ui.components.PillChip
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.components.Stepper
import com.gymfreak.app.ui.components.Tag
import com.gymfreak.app.ui.components.brush
import com.gymfreak.app.ui.components.emoji
import com.gymfreak.app.ui.components.estimatedMinutes
import com.gymfreak.app.ui.components.glassFieldColors
import com.gymfreak.app.ui.components.isTraining
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import kotlinx.coroutines.launch

class PlanViewModel(private val c: AppContainer) : ViewModel() {
    val plans = c.plans.observePlans().stateIn(this, emptyList())
    val plan = c.plans.observeActivePlan().stateIn(this, null)
    val days = c.plans.observeActiveDays().stateIn(this, emptyList())

    private fun launch(block: suspend () -> Unit) { viewModelScope.launch { block() } }
    fun activate(id: Long) = launch { c.plans.setActive(id) }
    fun update(plan: PlanEntity) = launch { c.plans.updatePlan(plan) }
    fun updateGroup(day: PlanDayEntity, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            c.plans.updateDay(day)
            onSaved(day.id)
        }
    }
    fun create(template: PlanTemplate, name: String) = launch { c.plans.createFromTemplate(template, name) }
    fun duplicate(plan: PlanEntity) = launch { c.plans.duplicate(plan, "${plan.name} (copy)") }
    fun restart(plan: PlanEntity) = launch { c.plans.restartProgram(plan) }
    fun delete(plan: PlanEntity) = launch { c.plans.deletePlan(plan) }
}

private enum class PlanDialog { Details, New, Restart, Delete }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanScreen(openDay: (Long) -> Unit) {
    val vm = appViewModel { c, _ -> PlanViewModel(c) }
    val plans by vm.plans.collectAsStateWithLifecycle()
    val plan by vm.plan.collectAsStateWithLifecycle()
    val days by vm.days.collectAsStateWithLifecycle()
    var menu by remember { mutableStateOf(false) }
    var switcher by rememberSaveable { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf<PlanDialog?>(null) }
    var createGroup by rememberSaveable { mutableStateOf(false) }
    val inset = Modifier.padding(horizontal = 18.dp)

    LazyColumn(contentPadding = PaddingValues(bottom = LocalDockPadding.current + 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ScreenHeader(
                title = "Weekly Split",
                eyebrow = "Your program",
                actions = {
                    Box {
                        GlassIconButton(Icons.Rounded.MoreHoriz, "More", { menu = true })
                        DropdownMenu(menu, onDismissRequest = { menu = false }, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            DropdownMenuItem(text = { Text("New plan") }, onClick = { menu = false; dialog = PlanDialog.New })
                            if (plan != null) {
                                DropdownMenuItem(text = { Text("Create exercise group") }, onClick = { menu = false; createGroup = true })
                                DropdownMenuItem(text = { Text("Edit plan details") }, onClick = { menu = false; dialog = PlanDialog.Details })
                                DropdownMenuItem(text = { Text("Duplicate plan") }, onClick = { menu = false; vm.duplicate(plan!!) })
                                DropdownMenuItem(text = { Text("Restart from this week") }, onClick = { menu = false; dialog = PlanDialog.Restart })
                                DropdownMenuItem(text = { Text("Delete plan") }, onClick = { menu = false; dialog = PlanDialog.Delete })
                            }
                        }
                    }
                },
            )
        }
        plan?.let { p ->
            item {
                val week = ProgramCalendar.weekNumber(p)
                GlassCard(inset.fillMaxWidth(), onClick = { switcher = true }, border = Brand.ember) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiBadge("🔥", size = 48.dp, brush = Brand.aurora)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${p.totalWeeks}-week program" + (week?.let { " · week ${it.coerceAtMost(p.totalWeeks)}" } ?: ""),
                                style = MaterialTheme.typography.bodySmall, color = Brand.TextDim,
                            )
                        }
                        Icon(Icons.Rounded.KeyboardArrowDown, "Switch plan", tint = Brand.TextDim)
                    }
                    if (p.description.isNotBlank()) {
                        Spacer(Modifier.size(10.dp))
                        Text(p.description, style = MaterialTheme.typography.bodyMedium, color = Brand.TextDim)
                    }
                }
            }
            item {
                GlassCard(inset.fillMaxWidth(), onClick = { createGroup = true }, contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiBadge("🗓️", size = 46.dp, brush = Brand.ember)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Create workout group", style = MaterialTheme.typography.titleMedium)
                            Text("Name a set of exercises and assign it to a day", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                        }
                        Icon(Icons.Rounded.Add, null, tint = Brand.Ember)
                    }
                }
            }
        }
        itemsIndexed(days, key = { _, it -> it.day.id }) { i, d -> DayCard(d, inset.entrance(i)) { openDay(d.day.id) } }
        if (plan == null) item {
            GradientButton("Create a plan", { dialog = PlanDialog.New }, inset.fillMaxWidth(), icon = Icons.Rounded.Add)
        }
    }

    if (switcher) {
        ModalBottomSheet(onDismissRequest = { switcher = false }, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Your plans", style = MaterialTheme.typography.headlineSmall)
                plans.forEach { p ->
                    GlassCard(
                        Modifier.fillMaxWidth(), onClick = { vm.activate(p.id); switcher = false },
                        border = if (p.isActive) Brand.ember else Brand.glassStroke, contentPadding = 14.dp,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Glyph(if (p.isActive) "✅" else "📋", 22.dp, tint = if (p.isActive) Brand.Mint else Brand.TextDim)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium)
                                Text(if (p.isActive) "Active · ${p.totalWeeks} weeks" else "${p.totalWeeks} weeks", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                            }
                        }
                    }
                }
                GradientButton("New plan", { switcher = false; dialog = PlanDialog.New }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add)
            }
        }
    }

    if (createGroup) {
        CreateWorkoutGroupDialog(
            days = days,
            onCreate = { day, name ->
                vm.updateGroup(day.copy(title = name, isRestDay = false)) { dayId ->
                    createGroup = false
                    openDay(dayId)
                }
            },
            onDismiss = { createGroup = false },
        )
    }

    val p = plan
    when (dialog) {
        PlanDialog.Details -> if (p != null) PlanDetailsDialog(p, onSave = vm::update, onDismiss = { dialog = null })
        PlanDialog.New -> NewPlanDialog(onCreate = vm::create, onDismiss = { dialog = null })
        PlanDialog.Restart -> if (p != null) ConfirmDialog(
            "Restart program?", "Week 1 will start this week. Your workout history is kept.", "Restart",
            onConfirm = { vm.restart(p) }, onDismiss = { dialog = null },
        )
        PlanDialog.Delete -> if (p != null) ConfirmDialog(
            "Delete \"${p.name}\"?", "The plan and its schedule will be removed. Logged workouts stay in your history.", "Delete",
            onConfirm = { vm.delete(p) }, onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateWorkoutGroupDialog(
    days: List<DayWithExercises>,
    onCreate: (PlanDayEntity, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val defaultDay = days.firstOrNull { it.day.isRestDay }?.day?.dayOfWeek
        ?: days.firstOrNull()?.day?.dayOfWeek ?: 1
    var name by rememberSaveable { mutableStateOf("") }
    var selectedDay by rememberSaveable { mutableIntStateOf(defaultDay) }
    val selected = days.firstOrNull { it.day.dayOfWeek == selectedDay }

    FormDialog(
        title = "Create workout group",
        confirmEnabled = name.isNotBlank() && selected != null,
        confirmLabel = "Create group",
        onConfirm = { selected?.let { onCreate(it.day, name.trim()) } },
        onDismiss = onDismiss,
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Group name") },
            placeholder = { Text("e.g. Upper body strength") },
            singleLine = true,
            colors = glassFieldColors(),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Assign to a day", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEach { day ->
                PillChip(
                    ProgramCalendar.dayName(day.day.dayOfWeek).take(3),
                    selected = day.day.dayOfWeek == selectedDay,
                    onClick = { selectedDay = day.day.dayOfWeek },
                )
            }
        }
        Text(
            selected?.let {
                val current = if (it.isTraining()) "${plural(it.exercises.size, "exercise")} already on this day; they will stay in the group." else "You can add exercises after creating the group."
                current
            } ?: "Choose a day from your weekly plan.",
            style = MaterialTheme.typography.bodySmall,
            color = Brand.TextDim,
        )
    }
}

@Composable
private fun DayCard(day: DayWithExercises, modifier: Modifier, onClick: () -> Unit) {
    val training = day.isTraining()
    val isToday = day.day.dayOfWeek == ProgramCalendar.today().dayOfWeek.value
    GlassCard(
        modifier.fillMaxWidth(), onClick = onClick, contentPadding = 14.dp,
        border = if (isToday) Brand.ember else Brand.glassStroke,
        tint = if (training) Brand.Glass else Brand.Glass.copy(alpha = 0.03f),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(day.emoji(), brush = day.brush(), size = 54.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        ProgramCalendar.dayName(day.day.dayOfWeek).uppercase(),
                        style = if (isToday) MaterialTheme.typography.labelMedium.copy(brush = Brand.ember) else MaterialTheme.typography.labelMedium,
                        color = Brand.TextDim,
                    )
                    if (isToday) {
                        Spacer(Modifier.width(6.dp))
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Brand.Ember))
                    }
                }
                Text(day.day.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (training) day.sorted.joinToString(" · ") { it.exercise.name } else "Rest, recover, come back stronger",
                    style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (training) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag(plural(day.exercises.size, "exercise"))
                    Tag("~${day.estimatedMinutes()} min", emoji = "⏱️")
                }
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = Brand.TextDim)
        }
    }
}

@Composable
private fun PlanDetailsDialog(plan: PlanEntity, onSave: (PlanEntity) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable(plan.id) { mutableStateOf(plan.name) }
    var description by rememberSaveable(plan.id) { mutableStateOf(plan.description) }
    var weeks by rememberSaveable(plan.id) { mutableStateOf(plan.totalWeeks) }
    FormDialog("Plan details", confirmEnabled = name.isNotBlank(), onConfirm = {
        onSave(plan.copy(name = name.trim(), description = description.trim(), totalWeeks = weeks))
    }, onDismiss = onDismiss) {
        OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(description, { description = it }, label = { Text("Description") }, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
        Text("Program length", style = MaterialTheme.typography.labelLarge)
        Stepper(weeks, { weeks = it }, min = 1, max = 52, label = { "$it wk" })
    }
}

@Composable
private fun NewPlanDialog(onCreate: (PlanTemplate, String) -> Unit, onDismiss: () -> Unit) {
    var templateId by rememberSaveable { mutableStateOf(PlanTemplates.blank.id) }
    var name by rememberSaveable { mutableStateOf("") }
    val template = PlanTemplates.all.first { it.id == templateId }
    FormDialog("New plan", onConfirm = { onCreate(template, name.ifBlank { template.name }) }, onDismiss = onDismiss) {
        OutlinedTextField(name, { name = it }, label = { Text("Name") }, placeholder = { Text(template.name) }, singleLine = true, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
        Text("Start from", style = MaterialTheme.typography.labelLarge)
        PlanTemplates.all.forEach { t ->
            Row(Modifier.clip(MaterialTheme.shapes.small).clickable { templateId = t.id }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = t.id == templateId, onClick = { templateId = t.id }, colors = RadioButtonDefaults.colors(selectedColor = Brand.Ember))
                Column {
                    Text(if (t.id == PlanTemplates.blank.id) "Blank week" else t.name, style = MaterialTheme.typography.bodyLarge)
                    if (t.description.isNotBlank()) Text(t.description, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                }
            }
        }
    }
}
