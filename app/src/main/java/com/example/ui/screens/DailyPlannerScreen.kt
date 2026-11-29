package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.calendar.SolarHijriCalendar
import com.example.core.MainUiState
import com.example.core.ProgressEngine
import com.example.database.GoalEntity
import com.example.database.TaskEntity
import com.example.localization.LocalAppStrings
import com.example.models.*
import com.example.ui.components.EmptyStateCard
import com.example.ui.glass.GlassBottomSheet
import com.example.ui.glass.GlassCard
import com.example.ui.theme.LocalLifeGardenTokens
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private enum class PlannerStatusFilter { ALL, ACTIVE, POSTPONED, COMPLETED }

@Composable
fun DailyPlannerScreen(
  uiState: MainUiState,
  preselectedGoalIdForNewTask: Long? = null,
  onClearPreselectedGoal: () -> Unit = {},
  onUpsertTask: (TaskEntity) -> Unit,
  onSetTaskStatus: (TaskEntity, TaskStatus) -> Unit,
  onRescheduleTask: (TaskEntity, Long) -> Unit,
  onPostponeTask: (TaskEntity) -> Unit = {},
  onDeleteTask: (TaskEntity) -> Unit,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalLifeGardenTokens.current
  val settings = uiState.settings
  val today = uiState.todayEpochDay
  val haptics = LocalHapticFeedback.current

  var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
  var showTaskSheet by remember { mutableStateOf(false) }
  var statusFilter by remember { mutableStateOf(PlannerStatusFilter.ALL) }

  LaunchedEffect(preselectedGoalIdForNewTask) {
    if (preselectedGoalIdForNewTask != null) {
      editingTask = TaskEntity(
        title = "",
        dateEpochDay = today,
        goalId = preselectedGoalIdForNewTask,
      )
      showTaskSheet = true
      onClearPreselectedGoal()
    }
  }

  val todayTasks = remember(uiState.tasks, today) {
    uiState.tasks.filter { it.dateEpochDay == today }
  }
  val filteredTodayTasks = remember(todayTasks, statusFilter) {
    when (statusFilter) {
      PlannerStatusFilter.ALL -> todayTasks
      PlannerStatusFilter.ACTIVE -> todayTasks.filter {
        it.status == TaskStatus.NOT_STARTED || it.status == TaskStatus.IN_PROGRESS
      }
      PlannerStatusFilter.POSTPONED -> todayTasks.filter { it.status == TaskStatus.POSTPONED }
      PlannerStatusFilter.COMPLETED -> todayTasks.filter { it.status == TaskStatus.COMPLETED }
    }
  }
  val postponedTomorrowTasks = remember(uiState.tasks, today) {
    uiState.tasks.filter { it.status == TaskStatus.POSTPONED && it.dateEpochDay > today }
  }
  val topThree = remember(todayTasks) {
    todayTasks.filter { it.isMostImportant }.take(3)
  }
  val overdueTasks = remember(uiState.tasks, today) {
    uiState.tasks.filter {
      it.dateEpochDay < today &&
        (it.status == TaskStatus.NOT_STARTED || it.status == TaskStatus.IN_PROGRESS)
    }
  }
  val upcomingTasks = remember(uiState.tasks, today) {
    uiState.tasks.filter { it.dateEpochDay > today && it.status != TaskStatus.CANCELLED }.take(10)
  }

  val todayStats = remember(uiState.tasks, uiState.focusSessions, today) {
    ProgressEngine.computePeriodStats(uiState.tasks, uiState.focusSessions, today, today, today)
  }
  val totalPlannedMinutes = remember(todayTasks) {
    todayTasks.filter { it.status != TaskStatus.CANCELLED }.sumOf { it.estimatedMinutes }
  }
  val goalMap = remember(uiState.goals) { uiState.goals.associateBy { it.id } }

  val toggleComplete: (TaskEntity) -> Unit = { task ->
    val next = if (task.status == TaskStatus.COMPLETED) TaskStatus.NOT_STARTED else TaskStatus.COMPLETED
    if (settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    onSetTaskStatus(task, next)
  }

  Scaffold(
    containerColor = Color.Transparent,
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          editingTask = TaskEntity(title = "", dateEpochDay = today)
          showTaskSheet = true
        },
        modifier = Modifier.testTag("planner_add_task_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = strings.newTask)
      }
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(vertical = 12.dp),
    ) {
      // Today Header & Daily Progress
      item {
        GlassCard(
          elevated = true,
          reducedMotion = settings.reducedMotion,
          shape = MaterialTheme.shapes.large,
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = SolarHijriCalendar.formatDate(today, settings.calendarSystem, settings.language),
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "${strings.progressLabel}: ${SolarHijriCalendar.formatPercent(todayStats.completionRatePercent, settings.language)} (${SolarHijriCalendar.formatNumber(todayStats.completedTasks, settings.language)}/${SolarHijriCalendar.formatNumber(todayStats.eligibleTasks, settings.language)})",
                style = MaterialTheme.typography.bodyMedium,
              )
              Text(
                text = "${strings.availableTimeLabel}: ${SolarHijriCalendar.formatNumber(totalPlannedMinutes, settings.language)} ${strings.minutesUnit}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            LinearProgressIndicator(
              progress = { (todayStats.completionRatePercent / 100f).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(8.dp),
            )
          }
        }
      }

      // Three Most Important Tasks
      if (topThree.isNotEmpty()) {
        item {
          Text(strings.topThreeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(topThree, key = { "mit_${it.id}" }) { task ->
          TaskRowCard(
            task = task,
            linkedGoal = task.goalId?.let { goalMap[it] },
            reducedMotion = settings.reducedMotion,
            onToggleComplete = { toggleComplete(task) },
            onSetStatus = { onSetTaskStatus(task, it) },
            onPostpone = { onPostponeTask(task) },
            onEdit = {
              editingTask = task
              showTaskSheet = true
            },
            onDelete = { onDeleteTask(task) },
          )
        }
      }

      // Overdue Tasks with Reschedule or Postpone
      if (overdueTasks.isNotEmpty()) {
        item {
          Text(
            text = "${strings.overdueTitle} (${SolarHijriCalendar.formatNumber(overdueTasks.size, settings.language)})",
            style = MaterialTheme.typography.titleMedium,
            color = tokens.status.missed,
            fontWeight = FontWeight.Bold,
          )
        }
        items(overdueTasks, key = { "over_${it.id}" }) { task ->
          GlassCard(
            reducedMotion = settings.reducedMotion,
            shape = MaterialTheme.shapes.medium,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = tokens.status.missed,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(task.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                  SolarHijriCalendar.formatDate(task.dateEpochDay, settings.calendarSystem, settings.language),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                TextButton(
                  onClick = { onRescheduleTask(task, today) },
                  modifier = Modifier.testTag("overdue_move_today_${task.id}"),
                ) {
                  Text(strings.rescheduleToToday)
                }
                TextButton(
                  onClick = { onPostponeTask(task) },
                  modifier = Modifier.testTag("overdue_postpone_${task.id}"),
                ) {
                  Text(strings.postponeTask)
                }
              }
            }
          }
        }
      }

      // Today's Full Task List & Status Filters
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(strings.allTasksToday, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                selected = statusFilter == PlannerStatusFilter.ALL,
                onClick = { statusFilter = PlannerStatusFilter.ALL },
                label = { Text(strings.allCategories) },
                modifier = Modifier.testTag("planner_filter_all"),
              )
            }
            item {
              FilterChip(
                selected = statusFilter == PlannerStatusFilter.ACTIVE,
                onClick = { statusFilter = PlannerStatusFilter.ACTIVE },
                label = { Text(strings.activeGoals) },
                modifier = Modifier.testTag("planner_filter_active"),
              )
            }
            item {
              FilterChip(
                selected = statusFilter == PlannerStatusFilter.POSTPONED,
                onClick = { statusFilter = PlannerStatusFilter.POSTPONED },
                label = { Text(strings.taskStatusName(TaskStatus.POSTPONED)) },
                modifier = Modifier.testTag("planner_filter_postponed"),
              )
            }
            item {
              FilterChip(
                selected = statusFilter == PlannerStatusFilter.COMPLETED,
                onClick = { statusFilter = PlannerStatusFilter.COMPLETED },
                label = { Text(strings.taskStatusName(TaskStatus.COMPLETED)) },
                modifier = Modifier.testTag("planner_filter_completed"),
              )
            }
          }
        }
      }

      val displayedTasks = if (statusFilter == PlannerStatusFilter.POSTPONED && filteredTodayTasks.isEmpty()) {
        postponedTomorrowTasks
      } else {
        filteredTodayTasks
      }

      if (displayedTasks.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.CheckCircleOutline,
            title = strings.emptyTasksTitle,
            body = strings.emptyTasksBody,
            actionLabel = strings.newTask,
            actionTestTag = "planner_empty_add_task",
            onAction = {
              editingTask = TaskEntity(title = "", dateEpochDay = today)
              showTaskSheet = true
            },
          )
        }
      } else {
        items(displayedTasks, key = { "today_${it.id}" }) { task ->
          TaskRowCard(
            task = task,
            linkedGoal = task.goalId?.let { goalMap[it] },
            subtitleOverride = if (task.dateEpochDay != today) {
              SolarHijriCalendar.formatDate(task.dateEpochDay, settings.calendarSystem, settings.language)
            } else null,
            reducedMotion = settings.reducedMotion,
            onToggleComplete = { toggleComplete(task) },
            onSetStatus = { onSetTaskStatus(task, it) },
            onPostpone = { onPostponeTask(task) },
            onEdit = {
              editingTask = task
              showTaskSheet = true
            },
            onDelete = { onDeleteTask(task) },
          )
        }
      }

      // Upcoming Tasks
      if (upcomingTasks.isNotEmpty()) {
        item {
          Text(strings.upcomingTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(upcomingTasks, key = { "up_${it.id}" }) { task ->
          TaskRowCard(
            task = task,
            linkedGoal = task.goalId?.let { goalMap[it] },
            subtitleOverride = SolarHijriCalendar.formatDate(task.dateEpochDay, settings.calendarSystem, settings.language),
            reducedMotion = settings.reducedMotion,
            onToggleComplete = { toggleComplete(task) },
            onSetStatus = { onSetTaskStatus(task, it) },
            onPostpone = { onPostponeTask(task) },
            onEdit = {
              editingTask = task
              showTaskSheet = true
            },
            onDelete = { onDeleteTask(task) },
          )
        }
      }
    }
  }

  if (showTaskSheet && editingTask != null) {
    TaskEditorModalSheet(
      initialTask = editingTask!!,
      goals = uiState.goals.filter { !it.isArchived },
      onDismiss = { showTaskSheet = false },
      onSave = { saved ->
        onUpsertTask(saved)
        showTaskSheet = false
      },
    )
  }
}

@Composable
fun TaskRowCard(
  task: TaskEntity,
  linkedGoal: GoalEntity?,
  subtitleOverride: String? = null,
  reducedMotion: Boolean = false,
  onToggleComplete: () -> Unit,
  onSetStatus: (TaskStatus) -> Unit,
  onPostpone: (() -> Unit)? = null,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalLifeGardenTokens.current
  var showMenu by remember { mutableStateOf(false) }
  val isDone = task.status == TaskStatus.COMPLETED
  val isCancelled = task.status == TaskStatus.CANCELLED

  val statusBadgeMeta = when (task.status) {
    TaskStatus.IN_PROGRESS -> Triple(Icons.Rounded.PlayCircle, tokens.status.planned, strings.taskStatusName(TaskStatus.IN_PROGRESS))
    TaskStatus.POSTPONED -> Triple(Icons.Rounded.Schedule, tokens.status.postponed, strings.taskStatusName(TaskStatus.POSTPONED))
    TaskStatus.SKIPPED -> Triple(Icons.Rounded.SkipNext, tokens.status.skipped, strings.taskStatusName(TaskStatus.SKIPPED))
    TaskStatus.CANCELLED -> Triple(Icons.Rounded.Cancel, tokens.status.skipped, strings.taskStatusName(TaskStatus.CANCELLED))
    else -> null
  }

  GlassCard(
    onClick = onEdit,
    reducedMotion = reducedMotion,
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("task_row_${task.id}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onToggleComplete,
        modifier = Modifier
          .size(48.dp)
          .testTag("task_complete_btn_${task.id}"),
      ) {
        Icon(
          imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
          contentDescription = if (isDone) strings.reopenTask else strings.completeTask,
          tint = if (isDone) tokens.status.completed else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = task.title,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = if (task.isMostImportant) FontWeight.Bold else FontWeight.Medium,
          textDecoration = if (isDone || isCancelled) TextDecoration.LineThrough else TextDecoration.None,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        val metaParts = buildList {
          subtitleOverride?.let { add(it) }
          add("${task.estimatedMinutes}${strings.minutesUnit}")
          add(strings.priorityName(task.priority))
          linkedGoal?.let { add(it.title) }
        }
        Text(
          text = metaParts.joinToString(" • "),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        statusBadgeMeta?.let { (icon, color, label) ->
          Surface(
            color = color.copy(alpha = 0.16f),
            shape = RoundedCornerShape(8.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
              Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.SemiBold)
            }
          }
        }
      }

      Box {
        IconButton(
          onClick = { showMenu = true },
          modifier = Modifier.size(48.dp).testTag("task_menu_btn_${task.id}"),
        ) {
          Icon(Icons.Rounded.MoreVert, contentDescription = strings.moreNav)
        }
        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
          DropdownMenuItem(
            text = { Text(strings.taskStatusName(TaskStatus.IN_PROGRESS)) },
            leadingIcon = { Icon(Icons.Rounded.PlayCircle, contentDescription = null) },
            onClick = {
              showMenu = false
              onSetStatus(TaskStatus.IN_PROGRESS)
            },
          )
          if (onPostpone != null && !isDone) {
            DropdownMenuItem(
              text = { Text(strings.postponeToTomorrow) },
              leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
              modifier = Modifier.testTag("task_postpone_tomorrow_${task.id}"),
              onClick = {
                showMenu = false
                onPostpone()
              },
            )
          }
          DropdownMenuItem(
            text = { Text(strings.skipTask) },
            leadingIcon = { Icon(Icons.Rounded.SkipNext, contentDescription = null) },
            onClick = {
              showMenu = false
              onSetStatus(TaskStatus.SKIPPED)
            },
          )
          DropdownMenuItem(
            text = { Text(strings.cancelTask) },
            leadingIcon = { Icon(Icons.Rounded.Cancel, contentDescription = null) },
            onClick = {
              showMenu = false
              onSetStatus(TaskStatus.CANCELLED)
            },
          )
          DropdownMenuItem(
            text = { Text(strings.delete) },
            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
            onClick = {
              showMenu = false
              onDelete()
            },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorModalSheet(
  initialTask: TaskEntity,
  goals: List<GoalEntity>,
  onDismiss: () -> Unit,
  onSave: (TaskEntity) -> Unit,
) {
  val strings = LocalAppStrings.current
  var title by remember { mutableStateOf(initialTask.title) }
  var description by remember { mutableStateOf(initialTask.description) }
  var dateEpochDay by remember { mutableLongStateOf(initialTask.dateEpochDay) }
  var priority by remember { mutableStateOf(initialTask.priority) }
  var estimatedMin by remember { mutableStateOf(initialTask.estimatedMinutes.toString()) }
  var weight by remember { mutableStateOf(initialTask.weight.toInt().toString()) }
  var repeat by remember { mutableStateOf(initialTask.repeatSchedule) }
  var goalId by remember { mutableStateOf(initialTask.goalId) }
  var isMostImportant by remember { mutableStateOf(initialTask.isMostImportant) }
  var subtaskDraft by remember { mutableStateOf("") }
  val subtasks = remember {
    mutableStateListOf<SubtaskItem>().apply {
      runCatching { Json.decodeFromString<List<SubtaskItem>>(initialTask.subtasksJson) }
        .getOrNull()?.let { addAll(it) }
    }
  }

  GlassBottomSheet(
    onDismissRequest = onDismiss,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(strings.newTask, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text(strings.taskTitleHint) },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("task_title_input"),
      )
      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text(strings.descriptionHint) },
        modifier = Modifier.fillMaxWidth(),
      )

      // Quick day shift
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val today = SolarHijriCalendar.todayEpochDay()
        FilterChip(selected = dateEpochDay == today, onClick = { dateEpochDay = today }, label = { Text("Today") })
        FilterChip(selected = dateEpochDay == today + 1, onClick = { dateEpochDay = today + 1 }, label = { Text("+1d") })
        FilterChip(selected = dateEpochDay == today + 7, onClick = { dateEpochDay = today + 7 }, label = { Text("+7d") })
      }

      // Priority
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TaskPriority.entries.forEach { p ->
          FilterChip(
            selected = priority == p,
            onClick = { priority = p },
            label = { Text(strings.priorityName(p)) },
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = estimatedMin,
          onValueChange = { estimatedMin = it.filter { c -> c.isDigit() } },
          label = { Text(strings.estimatedMinutesLabel) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = weight,
          onValueChange = { weight = it.filter { c -> c.isDigit() } },
          label = { Text(strings.taskWeightLabel) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }

      // Link to Goal
      if (goals.isNotEmpty()) {
        Text(strings.linkGoalLabel, style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(selected = goalId == null, onClick = { goalId = null }, label = { Text(strings.noneLabel) })
          }
          items(goals) { g ->
            FilterChip(
              selected = goalId == g.id,
              onClick = { goalId = g.id },
              label = { Text(g.title) },
            )
          }
        }
      }

      // Repeat schedule
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RepeatSchedule.entries.forEach { rep ->
          FilterChip(selected = repeat == rep, onClick = { repeat = rep }, label = { Text(rep.name) })
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(strings.markMostImportant, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = isMostImportant, onCheckedChange = { isMostImportant = it })
      }

      // Subtasks
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
          value = subtaskDraft,
          onValueChange = { subtaskDraft = it },
          label = { Text(strings.addSubtaskHint) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        FilledTonalIconButton(
          onClick = {
            if (subtaskDraft.isNotBlank()) {
              subtasks.add(SubtaskItem(id = "${System.currentTimeMillis()}_${subtasks.size}", title = subtaskDraft.trim()))
              subtaskDraft = ""
            }
          },
          modifier = Modifier.size(48.dp),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = strings.addSubtaskHint)
        }
      }
      subtasks.forEachIndexed { idx, item ->
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(
            checked = item.isDone,
            onCheckedChange = { checked -> subtasks[idx] = item.copy(isDone = checked) },
          )
          Text(item.title, modifier = Modifier.weight(1f))
          IconButton(onClick = { subtasks.removeAt(idx) }) {
            Icon(Icons.Rounded.Close, contentDescription = strings.delete)
          }
        }
      }

      Button(
        onClick = {
          if (title.isNotBlank()) {
            onSave(
              initialTask.copy(
                title = title.trim(),
                description = description.trim(),
                dateEpochDay = dateEpochDay,
                priority = priority,
                estimatedMinutes = (estimatedMin.toIntOrNull() ?: 30).coerceIn(5, 600),
                weight = (weight.toFloatOrNull() ?: 1f).coerceAtLeast(1f),
                repeatSchedule = repeat,
                goalId = goalId,
                isMostImportant = isMostImportant,
                subtasksJson = Json.encodeToString(subtasks.toList()),
              ),
            )
          }
        },
        enabled = title.isNotBlank(),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("save_task_button"),
      ) {
        Text(strings.save)
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}
