package com.gymfreak.app.ui.plan

import com.gymfreak.app.ui.components.AppBottomSheet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.gymfreak.app.AppContainer
import com.gymfreak.app.data.db.DayWithExercises
import com.gymfreak.app.data.db.PlanEntity
import com.gymfreak.app.data.db.TrainingEntity
import com.gymfreak.app.data.db.TrainingWithExercises
import com.gymfreak.app.data.seed.PlanTemplate
import com.gymfreak.app.data.seed.PlanTemplates
import com.gymfreak.app.domain.ProgramCalendar
import com.gymfreak.app.domain.plural
import com.gymfreak.app.ui.appViewModel
import com.gymfreak.app.ui.components.ConfirmDialog
import com.gymfreak.app.ui.components.EmojiBadge
import com.gymfreak.app.ui.components.FormDialog
import com.gymfreak.app.ui.components.GlassCard
import com.gymfreak.app.ui.components.GlassIconButton
import com.gymfreak.app.ui.components.GradientButton
import com.gymfreak.app.ui.components.LocalDockPadding
import com.gymfreak.app.ui.components.PillChip
import com.gymfreak.app.ui.components.ScreenHeader
import com.gymfreak.app.ui.components.Tag
import com.gymfreak.app.ui.components.estimatedMinutes
import com.gymfreak.app.ui.components.emoji
import com.gymfreak.app.ui.components.glassFieldColors
import com.gymfreak.app.ui.stateIn
import com.gymfreak.app.ui.theme.Brand
import com.gymfreak.app.ui.components.GlassButton
import kotlinx.coroutines.flow.map
import com.gymfreak.app.ui.theme.Pop
import com.gymfreak.app.ui.components.Glyph
import com.gymfreak.app.ui.components.PillAction
import com.gymfreak.app.ui.components.PillCta
import com.gymfreak.app.ui.components.ScallopShape
import com.gymfreak.app.ui.components.ScallopThumb
import com.gymfreak.app.ui.components.StickerPill
import com.gymfreak.app.ui.components.color
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import kotlinx.coroutines.launch

private class PlanBuilderViewModel(private val c: AppContainer) : ViewModel() {
    val plans = c.plans.observePlans().stateIn(this, emptyList())
    val activePlan = c.plans.observeActivePlan().stateIn(this, null)
    val days = c.plans.observeActiveDays().stateIn(this, emptyList())
    val allDays = c.plans.observeAllDays().stateIn(this, emptyList())
    val trainings = c.plans.observeTrainings().stateIn(this, emptyList())
    val goal = c.profile.profile.map { it.goal }.stateIn(this, null)

    fun activate(id: Long) = viewModelScope.launch { c.plans.setActive(id) }
    fun assign(planId: Long, weekday: Int, trainingId: Long?) = viewModelScope.launch { c.plans.assign(planId, weekday, trainingId) }
    fun createPlan(template: PlanTemplate, name: String) = viewModelScope.launch { c.plans.createFromTemplate(template, name) }
    fun createBlank(name: String, weeks: Int) = viewModelScope.launch { c.plans.createBlank(name, weeks) }
    fun createTraining(name: String, onCreated: (Long) -> Unit) = viewModelScope.launch {
        onCreated(c.plans.createTraining(name))
    }
    fun duplicateTraining(id: Long) = viewModelScope.launch { c.plans.duplicateTraining(id) }
    fun deleteTraining(training: TrainingEntity) = viewModelScope.launch { c.plans.deleteTraining(training) }
    fun duplicatePlan(plan: PlanEntity, name: String, independent: Boolean, activate: Boolean, then: (Long) -> Unit) =
        viewModelScope.launch { then(c.plans.duplicate(plan, name, independent, activate)) }
    fun createCustom(template: PlanTemplate, activate: Boolean, then: (Long) -> Unit) =
        viewModelScope.launch { then(c.plans.createFromTemplate(template, template.name, activate)) }
    fun updatePlan(plan: PlanEntity) = viewModelScope.launch { c.plans.updatePlan(plan) }
    fun deletePlan(plan: PlanEntity) = viewModelScope.launch { c.plans.deletePlan(plan) }
}

/** Which bottom tab the builder is shown in. */
enum class BuilderMode { Trainings, Plans }

private enum class BuilderDialog { New, Library, Details, DeletePlan }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanBuilderScreen(mode: BuilderMode, openTraining: (Long) -> Unit, openLibrary: () -> Unit, openProgram: (String) -> Unit = {}, openPlanEditor: (Long) -> Unit = {}) {
    val vm = appViewModel { c, _ -> PlanBuilderViewModel(c) }
    val plans by vm.plans.collectAsStateWithLifecycle()
    val plan by vm.activePlan.collectAsStateWithLifecycle()
    val days by vm.days.collectAsStateWithLifecycle()
    val allDays by vm.allDays.collectAsStateWithLifecycle()
    val trainings by vm.trainings.collectAsStateWithLifecycle()
    val goal by vm.goal.collectAsStateWithLifecycle()
    val trainingById = remember(trainings) { trainings.associateBy { it.training.id } }
    val daysByPlan = remember(allDays) { allDays.groupBy { it.planId } }
    val inset = Modifier.padding(horizontal = 20.dp)

    var assignWeekday by rememberSaveable { mutableIntStateOf(0) }
    var dialog by rememberSaveable { mutableStateOf<BuilderDialog?>(null) }
    var targetPlanId by rememberSaveable { mutableStateOf<Long?>(null) }
    var customizing by rememberSaveable { mutableStateOf<String?>(null) }
    var duplicating by rememberSaveable { mutableStateOf<Long?>(null) }
    var creatingTraining by rememberSaveable { mutableStateOf(false) }
    var deletingTraining by remember { mutableStateOf<TrainingEntity?>(null) }
    var editingTrainingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val targetPlan = plans.firstOrNull { it.id == targetPlanId }
    val tier = com.gymfreak.app.ui.premium.LocalTier.current
    val openPremium = com.gymfreak.app.ui.premium.LocalOpenPremium.current
    val canAddPlan = com.gymfreak.app.data.premium.Premium.canAddPlan(plans.size, tier)
    /** Runs [create] when another plan fits the tier's limit, otherwise opens the Premium screen. */
    val withPlanRoom: (() -> Unit) -> Unit = { create -> if (canAddPlan) create() else { dialog = null; openPremium() } }

    LazyColumn(
        contentPadding = PaddingValues(bottom = LocalDockPadding.current + 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                title = if (mode == BuilderMode.Trainings) "My Trainings" else "Weekly Plans",
                horizontalPadding = 20.dp,
                actions = {
                    if (mode == BuilderMode.Trainings) PillAction("+ New", { creatingTraining = true })
                    else PillAction("+ New Plan", { dialog = BuilderDialog.Library })
                },
            )
        }

        if (mode == BuilderMode.Trainings) {
            item { LibraryShortcut(openLibrary, inset.fillMaxWidth()) }
            item { com.gymfreak.app.ui.premium.AdBanner(inset) }
            if (trainings.isEmpty()) {
                item { EmptyPlanNote("No trainings yet", "Create your first custom workout template above.", inset) }
            } else {
                items(trainings, key = { it.training.id }) { training ->
                    TrainingLibraryCard(
                        training = training,
                        usedWeekdays = days.filter { it.day.trainingId == training.training.id }.map { it.day.dayOfWeek },
                        onEdit = { openTraining(training.training.id) },
                        onDuplicate = { vm.duplicateTraining(training.training.id) },
                        onDelete = { deletingTraining = training.training },
                        modifier = inset.fillMaxWidth(),
                    )
                }
            }
        } else {
            if (plans.isEmpty()) {
                item { EmptyPlanNote("No weekly plans yet", "Map your trainings to Monday–Sunday. Start blank or from a template.", inset) }
            }
            item { ProgramLibraryBanner(goal, inset.fillMaxWidth()) { dialog = BuilderDialog.Library } }
            if (tier == com.gymfreak.app.data.premium.Tier.BASIC) item {
                Row(inset.fillMaxWidth().clip(CircleShape).background(Brand.GlassStrong).clickable(onClick = openPremium).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Basic · ${plans.size} of ${com.gymfreak.app.data.premium.Premium.BASIC_PLAN_LIMIT} total plans", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                    Text("Unlimited with Premium ›", style = MaterialTheme.typography.labelSmall, color = Pop.Teal)
                }
            }
            item { com.gymfreak.app.ui.premium.AdBanner(inset) }
            items(plans, key = { "plan_${it.id}" }) { candidate ->
                PlanCard(
                    plan = candidate,
                    trainingDays = daysByPlan[candidate.id].orEmpty().filter { it.trainingId != null && trainingById.containsKey(it.trainingId) }.map { it.dayOfWeek }.toSet(),
                    onActivate = { vm.activate(candidate.id) },
                    onEdit = { openPlanEditor(candidate.id) },
                    onDuplicate = { if (tier == com.gymfreak.app.data.premium.Tier.PREMIUM) duplicating = candidate.id else openPremium() },
                    onDelete = { targetPlanId = candidate.id; dialog = BuilderDialog.DeletePlan },
                    modifier = inset.fillMaxWidth(),
                )
            }
            if (plan != null) {
                item {
                    Text(
                        "This Week · ${plan!!.name}", style = MaterialTheme.typography.headlineSmall,
                        modifier = inset.fillMaxWidth().padding(top = 10.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                (1..7).forEach { weekday ->
                    val day = days.firstOrNull { it.day.dayOfWeek == weekday }
                    val training = day?.day?.trainingId?.let(trainingById::get)
                    item(key = "weekday_$weekday") {
                        WeekdayAssignmentCard(
                            weekday = weekday,
                            day = day,
                            training = training,
                            onAssign = { assignWeekday = weekday },
                            onEdit = training?.let { ({ openTraining(it.training.id) }) },
                            modifier = inset.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    if (assignWeekday in 1..7 && plan != null) {
        AssignTrainingSheet(
            weekday = assignWeekday,
            trainings = trainings,
            selectedId = days.firstOrNull { it.day.dayOfWeek == assignWeekday }?.day?.trainingId,
            onAssign = { id ->
                vm.assign(plan!!.id, assignWeekday, id)
                assignWeekday = 0
            },
            onCreate = {
                assignWeekday = 0
                creatingTraining = true
            },
            onDismiss = { assignWeekday = 0 },
        )
    }

    when (dialog) {
        BuilderDialog.Library -> ProgramLibrarySheet(
            goal = goal,
            tier = tier,
            onUse = { template ->
                dialog = null
                when {
                    !com.gymfreak.app.data.premium.Premium.canUseProgram(template, tier) -> openPremium()
                    tier == com.gymfreak.app.data.premium.Tier.BASIC && template.id == PlanTemplates.foundation.id ->
                        plans.firstOrNull { it.name == template.name }?.let { existing ->
                            vm.activate(existing.id)
                            openPlanEditor(existing.id)
                        } ?: withPlanRoom { vm.createCustom(template, true) { id -> openPlanEditor(id) } }
                    tier == com.gymfreak.app.data.premium.Tier.PREMIUM -> withPlanRoom { customizing = template.id }
                    // Basic: free programs are added as they are; customizing is a Premium tool.
                    else -> withPlanRoom { vm.createCustom(template, true) { id -> openPlanEditor(id) } }
                }
            },
            onDetails = { id -> dialog = null; openProgram(id) },
            onBlank = { withPlanRoom { dialog = BuilderDialog.New } },
            onDismiss = { dialog = null },
        )
        BuilderDialog.New -> CreatePlanDialog(
            onCreate = { name, weeks -> vm.createBlank(name, weeks); dialog = null },
            onDismiss = { dialog = null },
        )
        BuilderDialog.Details -> targetPlan?.let { current ->
            EditPlanDialog(current, onSave = { vm.updatePlan(it); dialog = null }, onDismiss = { dialog = null })
        }
        BuilderDialog.DeletePlan -> targetPlan?.let { current ->
            ConfirmDialog(
                "Delete ${current.name}?",
                "The weekly assignments will be removed. Reusable trainings and workout history stay intact.",
                "Delete",
                onConfirm = { vm.deletePlan(current); dialog = null },
                onDismiss = { dialog = null },
            )
        }
        null -> Unit
    }

    if (creatingTraining) {
        CreateTrainingDialog(
            onCreate = { name ->
                vm.createTraining(name) { id ->
                    creatingTraining = false
                    editingTrainingId = id
                }
            },
            onDismiss = { creatingTraining = false },
        )
    }
    deletingTraining?.let { training ->
        ConfirmDialog(
            "Delete ${training.name}?",
            "It will be removed from assigned weekdays. Past workout history is not changed.",
            "Delete",
            onConfirm = { vm.deleteTraining(training); deletingTraining = null },
            onDismiss = { deletingTraining = null },
        )
    }
    PlanTemplates.all.firstOrNull { it.id == customizing }?.let { template ->
        CustomizeProgramSheet(
            template,
            onCreate = { custom, activate -> vm.createCustom(custom, activate) { id -> customizing = null; openPlanEditor(id) } },
            onDismiss = { customizing = null },
        )
    }
    plans.firstOrNull { it.id == duplicating }?.let { plan ->
        DuplicatePlanDialog(
            plan,
            onDuplicate = { name, independent, activate -> vm.duplicatePlan(plan, name, independent, activate) { id -> duplicating = null; openPlanEditor(id) } },
            onDismiss = { duplicating = null },
        )
    }
    editingTrainingId?.let { id ->
        androidx.compose.runtime.LaunchedEffect(id) {
            openTraining(id)
            editingTrainingId = null
        }
    }
}

/** Small outlined pill ("Edit", "Copy") used on cards. */
@Composable
private fun CardPill(text: String, onClick: () -> Unit, danger: Boolean = false) {
    Box(
        Modifier.clip(CircleShape)
            .background(if (danger) Pop.Pink.copy(alpha = 0.45f) else Brand.GlassStrong)
            .border(1.dp, if (danger) Color.Transparent else Brand.Stroke, CircleShape)
            .clickable(onClick = onClick).padding(horizontal = 11.dp, vertical = 6.dp),
    ) { Text(text, style = MaterialTheme.typography.labelSmall, color = if (danger) Pop.Maroon else Brand.Text) }
}

@Composable
private fun LibraryShortcut(onClick: () -> Unit, modifier: Modifier) {
    Row(
        modifier.clip(MaterialTheme.shapes.large).background(Pop.Teal).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(46.dp).clip(ScallopShape).background(Pop.Lime), contentAlignment = Alignment.Center) { Glyph("📚", 22.dp, tint = Pop.Maroon) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Exercise Library", style = MaterialTheme.typography.titleLarge, color = Pop.Cream)
            Text("Browse moves, form guides & create your own", style = MaterialTheme.typography.bodySmall, color = Pop.Cream.copy(alpha = 0.8f))
        }
        Text("›", style = MaterialTheme.typography.titleLarge, color = Pop.Cream)
    }
}

@Composable
private fun PlanCard(
    plan: PlanEntity,
    trainingDays: Set<Int>,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier,
) {
    GlassCard(modifier, onClick = onEdit, border = SolidColor(if (plan.isActive) Brand.Text else Brand.Stroke), contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(plan.name.uppercase(), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (plan.isActive) StickerPill("ACTIVE", Pop.Lime, Modifier.padding(start = 8.dp), tilt = 2f, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CardPill("Edit", onEdit)
                CardPill("Copy", onDuplicate)
                CardPill("✕", onDelete, danger = true)
            }
        }
        Text(
            "${plural(trainingDays.size, "training day")} · ${7 - trainingDays.size} rest · ${plan.totalWeeks} wk",
            style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.padding(top = 2.dp),
        )
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (1..7).forEach { d ->
                val on = d in trainingDays
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(if (on) Pop.Lime else Brand.GlassStrong).padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(ProgramCalendar.dayName(d).take(1), style = MaterialTheme.typography.labelSmall, color = if (on) Pop.Maroon else Brand.TextDim) }
            }
        }
        if (!plan.isActive) PillCta("Set Active Plan", onActivate, Modifier.fillMaxWidth().padding(top = 12.dp))
    }
}

@Composable
private fun WeekdayAssignmentCard(
    weekday: Int,
    day: DayWithExercises?,
    training: TrainingWithExercises?,
    onAssign: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier, contentPadding = 12.dp, shape = MaterialTheme.shapes.medium) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val cover = training?.sorted?.firstOrNull()?.exercise
            if (training == null) {
                Box(Modifier.size(44.dp).clip(ScallopShape).background(Pop.Lavender), contentAlignment = Alignment.Center) { Glyph("😴", 20.dp, tint = Color.White) }
            } else ScallopThumb(cover, 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(ProgramCalendar.dayName(weekday).uppercase(), style = MaterialTheme.typography.labelSmall, color = Brand.TextDim)
                Text(training?.training?.name ?: "Rest day", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when {
                        training != null -> "${plural(training.exercises.size, "exercise")} · ~${training.estimatedMinutes()} min"
                        day?.day?.notes?.isNotBlank() == true -> day.day.notes
                        else -> "No workout assigned"
                    },
                    style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onEdit != null) CardPill("Edit", onEdit)
                CardPill(if (training == null) "Assign" else "Change", onAssign)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrainingLibraryCard(
    training: TrainingWithExercises,
    usedWeekdays: List<Int>,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val groups = training.sorted.map { it.exercise.muscleGroup }.distinct()
    GlassCard(modifier, onClick = onEdit, contentPadding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScallopThumb(training.sorted.firstOrNull()?.exercise, 50.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(training.training.name.uppercase(), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${plural(groups.size, "group")} · ${plural(training.exercises.size, "exercise")} · ~${training.estimatedMinutes()} min",
                    style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, maxLines = 1,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CardPill("Edit", onEdit)
                CardPill("Copy", onDuplicate)
                CardPill("✕", onDelete, danger = true)
            }
        }
        if (groups.isNotEmpty() || usedWeekdays.isNotEmpty()) {
            FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                groups.forEach { g ->
                    StickerPill(g.label.uppercase(), g.color, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp)
                }
                if (usedWeekdays.isNotEmpty()) StickerPill(
                    usedWeekdays.sorted().joinToString(" · ") { ProgramCalendar.dayName(it).take(3) },
                    Brand.GlassStrong, content = Brand.TextDim, style = MaterialTheme.typography.labelSmall, horizontal = 10.dp, vertical = 3.dp,
                )
            }
        }
    }
}

/** Pick a saved training (or rest) for one weekday. The list scrolls inside the sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AssignTrainingSheet(
    weekday: Int,
    trainings: List<TrainingWithExercises>,
    selectedId: Long?,
    onAssign: (Long?) -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            com.gymfreak.app.ui.components.SheetTitle("Assign ${ProgramCalendar.dayName(weekday)}", "Choose a saved training or keep this as a rest day.")
            LazyColumn(
                Modifier.weight(1f, fill = false),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { AssignmentOption(null, "Rest day", "Recovery · leave this weekday open", selectedId == null) { onAssign(null) } }
                items(trainings, key = { it.training.id }) { training ->
                    AssignmentOption(
                        training,
                        training.training.name,
                        "${plural(training.exercises.size, "exercise")} · ~${training.estimatedMinutes()} min",
                        selectedId == training.training.id,
                    ) { onAssign(training.training.id) }
                }
            }
            GlassButton("Create a new training", onCreate, Modifier.fillMaxWidth().padding(top = 8.dp), icon = Icons.Rounded.Add)
        }
    }
}

@Composable
private fun AssignmentOption(training: TrainingWithExercises?, title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (selected) Pop.Lime else Brand.Glass)
            .border(if (selected) 0.dp else 1.5.dp, Brand.Stroke, shape).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (training == null) Box(Modifier.size(42.dp).clip(ScallopShape).background(Pop.Lavender), contentAlignment = Alignment.Center) { Glyph("😴", 18.dp, tint = Color.White) }
        else ScallopThumb(training.sorted.firstOrNull()?.exercise, 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = if (selected) Pop.Maroon else Brand.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = if (selected) Pop.Maroon.copy(alpha = 0.8f) else Brand.TextDim, maxLines = 1)
        }
        if (selected) Box(Modifier.size(24.dp).clip(CircleShape).background(Pop.Maroon), contentAlignment = Alignment.Center) {
            Text("✓", style = MaterialTheme.typography.labelMedium, color = Pop.Lime)
        }
    }
}

@Composable
private fun EmptyPlanNote(title: String, body: String, modifier: Modifier = Modifier) {
    GlassCard(modifier.fillMaxWidth(), contentPadding = 24.dp) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.align(Alignment.CenterHorizontally))
        Text(body, style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp))
    }
}

/** Blank week: just a name and a length; trainings are assigned afterwards. */
@Composable
private fun CreatePlanDialog(onCreate: (String, Int) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var weeks by rememberSaveable { mutableIntStateOf(6) }
    val premium = com.gymfreak.app.ui.premium.LocalTier.current == com.gymfreak.app.data.premium.Tier.PREMIUM
    FormDialog(
        title = "Blank plan",
        subtitle = "Your week starts empty. Add trainings to whichever weekdays suit you.",
        confirmLabel = "Create",
        confirmEnabled = name.isNotBlank(),
        onConfirm = { onCreate(name.trim(), weeks) },
        onDismiss = onDismiss,
    ) {
        androidx.compose.material3.OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(40) },
            label = { Text("Plan name") },
            placeholder = { Text("e.g. Summer Cut") },
            singleLine = true,
            colors = glassFieldColors(),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("Program length", style = MaterialTheme.typography.labelLarge)
        if (premium) {
            com.gymfreak.app.ui.components.Stepper(weeks, { weeks = it }, min = 1, max = 52, label = { plural(it, "week") })
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("6 weeks", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                com.gymfreak.app.ui.premium.PremiumBadge()
            }
            Text("Choose a custom length with Premium.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
        }
    }
}

@Composable
internal fun EditPlanDialog(plan: PlanEntity, onSave: (PlanEntity) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable(plan.id) { mutableStateOf(plan.name) }
    var description by rememberSaveable(plan.id) { mutableStateOf(plan.description) }
    var weeks by rememberSaveable(plan.id) { mutableIntStateOf(plan.totalWeeks) }
    FormDialog(
        title = "Plan details",
        confirmEnabled = name.isNotBlank(),
        onConfirm = { onSave(plan.copy(name = name.trim(), description = description.trim(), totalWeeks = weeks.coerceIn(1, 52))) },
        onDismiss = onDismiss,
    ) {
        androidx.compose.material3.OutlinedTextField(name, { name = it.take(40) }, label = { Text("Plan name") }, singleLine = true, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
        androidx.compose.material3.OutlinedTextField(description, { description = it.take(200) }, label = { Text("Description") }, minLines = 2, colors = glassFieldColors(), shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth())
        Text("Program length", style = MaterialTheme.typography.labelLarge)
        if (com.gymfreak.app.ui.premium.LocalTier.current == com.gymfreak.app.data.premium.Tier.PREMIUM) {
            com.gymfreak.app.ui.components.Stepper(weeks, { weeks = it }, min = 1, max = 52, label = { plural(it, "week") })
        } else Row(verticalAlignment = Alignment.CenterVertically) {
            Text(plural(weeks, "week"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            com.gymfreak.app.ui.premium.PremiumBadge()
        }
    }
}

@Composable
internal fun CreateTrainingDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    FormDialog(
        title = "Create training",
        confirmLabel = "Create training",
        confirmEnabled = name.isNotBlank(),
        onConfirm = { onCreate(name.trim()) },
        onDismiss = onDismiss,
    ) {
        androidx.compose.material3.OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(40) },
            label = { Text("Training name") },
            placeholder = { Text("e.g. Push, Pull, Legs") },
            singleLine = true,
            colors = glassFieldColors(),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Browse built-in programs; the ones that fit the user's goal come first. Tap a card for the full program. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProgramLibrarySheet(
    goal: com.gymfreak.app.data.repo.Goal?,
    tier: com.gymfreak.app.data.premium.Tier,
    onUse: (PlanTemplate) -> Unit,
    onDetails: (String) -> Unit,
    onBlank: () -> Unit,
    onDismiss: () -> Unit,
) {
    val recommended = PlanTemplates.forGoal(goal).takeIf { goal != null }.orEmpty()
    val others = PlanTemplates.programs - recommended.toSet()
    AppBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Brand.Night) {
        LazyColumn(
            Modifier.navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("CREATE A PLAN", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Start with your own blank week, or use one of the programs below as a base. Premium members can also customize a program before adding it.",
                        style = MaterialTheme.typography.bodySmall, color = Brand.TextDim,
                    )
                }
            }
            item {
                GlassCard(
                    Modifier.fillMaxWidth(),
                    onClick = onBlank,
                    border = SolidColor(Pop.Lime),
                    contentPadding = 14.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp).clip(ScallopShape).background(Pop.Lime), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = Pop.Maroon)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("START FROM SCRATCH", style = MaterialTheme.typography.labelSmall, color = Pop.Teal)
                            Text("Start with a blank week", style = MaterialTheme.typography.titleMedium)
                            Text("Name your plan, then add trainings to any day.", style = MaterialTheme.typography.bodySmall, color = Brand.TextDim)
                        }
                        Text("Create ›", style = MaterialTheme.typography.labelMedium, color = Pop.Lime)
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Text("OR · USE A PROGRAM AS YOUR BASE", style = MaterialTheme.typography.labelSmall, color = Pop.Teal)
                    Text(
                        "Browse these routines for ideas, then adjust the name, length and training days to fit you.",
                        style = MaterialTheme.typography.bodySmall, color = Brand.TextDim,
                    )
                }
            }
            if (recommended.isNotEmpty()) item {
                Text("RECOMMENDED FOR ${goal!!.label.uppercase()}", style = MaterialTheme.typography.labelSmall, color = Pop.Teal, modifier = Modifier.padding(top = 6.dp))
            }
            items(recommended, key = { "r_${it.id}" }) { t -> ProgramCard(t, best = t == recommended.first(), locked = !com.gymfreak.app.data.premium.Premium.canUseProgram(t, tier), onDetails = { onDetails(t.id) }, onUse = { onUse(t) }) }
            item { Text(if (recommended.isEmpty()) "ALL PROGRAMS" else "MORE PROGRAMS", style = MaterialTheme.typography.labelSmall, color = Brand.TextDim, modifier = Modifier.padding(top = 6.dp)) }
            items(others, key = { "o_${it.id}" }) { t -> ProgramCard(t, best = false, locked = !com.gymfreak.app.data.premium.Premium.canUseProgram(t, tier), onDetails = { onDetails(t.id) }, onUse = { onUse(t) }) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgramCard(t: PlanTemplate, best: Boolean, locked: Boolean, onDetails: () -> Unit, onUse: () -> Unit) {
    val cover = t.days.firstOrNull { !it.isRestDay && it.items.isNotEmpty() }?.items?.firstOrNull()?.exerciseId
    GlassCard(Modifier.fillMaxWidth(), onClick = onDetails, border = SolidColor(if (best) Brand.Text else Brand.Stroke), contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(ScallopShape).background(Pop.Maroon)) {
                if (cover != null) coil3.compose.AsyncImage(
                    model = "file:///android_asset/exercises/img/${cover}_0.webp", contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.matchParentSize(),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.name.uppercase(), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (best) StickerPill("BEST", Pop.Lime, Modifier.padding(start = 6.dp), tilt = 2f, style = MaterialTheme.typography.labelSmall, horizontal = 8.dp, vertical = 2.dp)
                    if (locked) com.gymfreak.app.ui.premium.PremiumBadge(Modifier.padding(start = 6.dp))
                }
                Text(
                    t.days.filter { !it.isRestDay && it.items.isNotEmpty() }.map { it.title }.distinct().joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = Brand.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StickerPill("${t.trainingDays} days/wk", Pop.Tangerine, style = MaterialTheme.typography.labelSmall, horizontal = 8.dp, vertical = 2.dp)
            StickerPill("${t.totalWeeks} wk", Pop.Pink, style = MaterialTheme.typography.labelSmall, horizontal = 8.dp, vertical = 2.dp)
            StickerPill(t.level, Pop.Lavender, style = MaterialTheme.typography.labelSmall, horizontal = 8.dp, vertical = 2.dp)
            if (t.references.isNotEmpty()) StickerPill("📚 ${plural(t.references.size, "source")}", Brand.GlassStrong, content = Brand.TextDim, style = MaterialTheme.typography.labelSmall, horizontal = 8.dp, vertical = 2.dp)
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("View details", onDetails, Modifier.weight(1f))
            PillCta(if (locked) "★ Unlock" else "Use", onUse, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProgramLibraryBanner(goal: com.gymfreak.app.data.repo.Goal?, modifier: Modifier, onClick: () -> Unit) {
    val best = PlanTemplates.recommended(goal)
    Row(
        modifier.clip(MaterialTheme.shapes.large).background(Pop.Teal).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(46.dp).clip(ScallopShape).background(Pop.Lime), contentAlignment = Alignment.Center) { Glyph("📖", 22.dp, tint = Pop.Maroon) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Program Library", style = MaterialTheme.typography.titleLarge, color = Pop.Cream)
            Text(
                if (goal != null) "Best for ${goal.label.lowercase()}: ${best.name}" else "${PlanTemplates.programs.size} proven programs with sources",
                style = MaterialTheme.typography.bodySmall, color = Pop.Cream.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Text("›", style = MaterialTheme.typography.titleLarge, color = Pop.Cream)
    }
}
