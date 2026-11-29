package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.calendar.SolarHijriCalendar
import com.example.core.MainUiState
import com.example.database.GoalEntity
import com.example.database.LifeCompassEntity
import com.example.database.MilestoneEntity
import com.example.database.TaskEntity
import com.example.localization.LocalAppStrings
import com.example.models.GoalCategory
import com.example.models.TaskStatus
import com.example.ui.components.*
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassDialog

@Composable
fun GoalsScreen(
  uiState: MainUiState,
  onSaveCompass: (LifeCompassEntity) -> Unit,
  onOpenWizard: () -> Unit,
  onOpenGoalDetail: (Long) -> Unit,
) {
  val strings = LocalAppStrings.current
  val settings = uiState.settings
  var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
  var showArchived by remember { mutableStateOf(false) }
  var showCompassEditor by remember { mutableStateOf(false) }

  val filteredGoals = remember(uiState.goals, selectedCategoryFilter, showArchived) {
    uiState.goals.filter { g ->
      g.isArchived == showArchived &&
        (selectedCategoryFilter == null || g.categoryKey == selectedCategoryFilter || g.customCategoryName == selectedCategoryFilter)
    }
  }

  Scaffold(
    containerColor = Color.Transparent,
    floatingActionButton = {
      FloatingActionButton(
        onClick = onOpenWizard,
        modifier = Modifier.testTag("goals_add_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = strings.newGoal)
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
      // Personal Life Compass Card
      item {
        GlassCard(
          elevated = true,
          reducedMotion = settings.reducedMotion,
          shape = MaterialTheme.shapes.large,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(strings.lifeCompassTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              TextButton(onClick = { showCompassEditor = true }, modifier = Modifier.testTag("edit_compass_btn")) {
                Text(strings.editCompass)
              }
            }
            if (uiState.compass.longTermVision.isNotBlank()) {
              Text(uiState.compass.longTermVision, style = MaterialTheme.typography.bodyMedium)
            }
            if (uiState.compass.coreValuesCsv.isNotBlank()) {
              Text(
                text = "${strings.valuesLabel}: ${uiState.compass.coreValuesCsv}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Active / Archived toggle + Category Filter
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = !showArchived,
            onClick = { showArchived = false },
            label = { Text(strings.activeGoals) },
          )
          FilterChip(
            selected = showArchived,
            onClick = { showArchived = true },
            label = { Text(strings.archivedGoals) },
          )
        }
      }

      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = selectedCategoryFilter == null,
              onClick = { selectedCategoryFilter = null },
              label = { Text(strings.allCategories) },
            )
          }
          items(GoalCategory.entries.filter { it != GoalCategory.CUSTOM }) { cat ->
            FilterChip(
              selected = selectedCategoryFilter == cat.key,
              onClick = { selectedCategoryFilter = if (selectedCategoryFilter == cat.key) null else cat.key },
              label = { Text(strings.categoryName(cat)) },
            )
          }
          items(uiState.customCategories) { custom ->
            FilterChip(
              selected = selectedCategoryFilter == custom.name,
              onClick = { selectedCategoryFilter = if (selectedCategoryFilter == custom.name) null else custom.name },
              label = { Text(custom.name) },
            )
          }
        }
      }

      if (filteredGoals.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.Park,
            title = strings.emptyGardenTitle,
            body = strings.emptyGardenBody,
            actionLabel = strings.newGoal,
            actionTestTag = "goals_empty_add",
            onAction = onOpenWizard,
          )
        }
      } else {
        items(filteredGoals, key = { it.id }) { goal ->
          val prog = uiState.goalProgressMap[goal.id]
          val childCount = uiState.goals.count { it.parentGoalId == goal.id }
          GlassCard(
            onClick = { onOpenGoalDetail(goal.id) },
            reducedMotion = settings.reducedMotion,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("goal_card_${goal.id}"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = iconForSpecies(goal.species),
                    contentDescription = strings.speciesName(goal.species),
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = goal.title,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${strings.categoryName(GoalCategory.fromKey(goal.categoryKey), goal.customCategoryName)} • ${strings.periodName(goal.period)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Text(
                  text = SolarHijriCalendar.formatPercent(prog?.progressPercent ?: 0f, settings.language),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }

              LinearProgressIndicator(
                progress = { ((prog?.progressPercent ?: 0f) / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(7.dp),
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (prog != null) GrowthStageChip(stage = prog.growthStage)
                if (goal.isManualProgress) {
                  AssistChip(onClick = {}, label = { Text(strings.manualEstimateBadge) })
                }
                if (childCount > 0) {
                  AssistChip(
                    onClick = {},
                    label = { Text("${strings.childGoalsCount}: ${SolarHijriCalendar.formatNumber(childCount, settings.language)}") },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCompassEditor) {
    CompassEditorDialog(
      compass = uiState.compass,
      onDismiss = { showCompassEditor = false },
      onSave = {
        onSaveCompass(it)
        showCompassEditor = false
      },
    )
  }
}

@Composable
private fun CompassEditorDialog(
  compass: LifeCompassEntity,
  onDismiss: () -> Unit,
  onSave: (LifeCompassEntity) -> Unit,
) {
  val strings = LocalAppStrings.current
  var vision by remember { mutableStateOf(compass.longTermVision) }
  var priorities by remember { mutableStateOf(compass.prioritiesCsv) }
  var values by remember { mutableStateOf(compass.coreValuesCsv) }
  var improvements by remember { mutableStateOf(compass.improvementAreasCsv) }
  var ambitions by remember { mutableStateOf(compass.yearlyAmbitionsCsv) }

  GlassDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.lifeCompassTitle) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = vision, onValueChange = { vision = it }, label = { Text(strings.visionLabel) })
        OutlinedTextField(value = priorities, onValueChange = { priorities = it }, label = { Text(strings.prioritiesLabel) })
        OutlinedTextField(value = values, onValueChange = { values = it }, label = { Text(strings.valuesLabel) })
        OutlinedTextField(value = improvements, onValueChange = { improvements = it }, label = { Text(strings.improvementAreasLabel) })
        OutlinedTextField(value = ambitions, onValueChange = { ambitions = it }, label = { Text(strings.yearlyAmbitionsLabel) })
      }
    },
    confirmButton = {
      Button(onClick = {
        onSave(
          compass.copy(
            longTermVision = vision.trim(),
            prioritiesCsv = priorities.trim(),
            coreValuesCsv = values.trim(),
            improvementAreasCsv = improvements.trim(),
            yearlyAmbitionsCsv = ambitions.trim(),
          ),
        )
      }) { Text(strings.save) }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(strings.cancel) }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailScreen(
  goalId: Long,
  uiState: MainUiState,
  onBack: () -> Unit,
  onUpdateGoal: (GoalEntity) -> Unit,
  onArchiveGoal: (Long, Boolean) -> Unit,
  onDeleteGoal: (Long) -> Unit,
  onAddMilestone: (Long, String, Float) -> Unit,
  onToggleMilestone: (MilestoneEntity) -> Unit,
  onDeleteMilestone: (Long) -> Unit,
  onToggleTaskComplete: (TaskEntity) -> Unit,
  onAddTaskForGoal: (Long) -> Unit,
  onOpenChildGoal: (Long) -> Unit,
) {
  val strings = LocalAppStrings.current
  val settings = uiState.settings
  val goal = uiState.goals.find { it.id == goalId }

  if (goal == null) {
    LaunchedEffect(Unit) { onBack() }
    return
  }

  val progress = uiState.goalProgressMap[goal.id]
  val milestones = uiState.milestones.filter { it.goalId == goal.id }.sortedBy { it.sortOrder }
  val tasks = uiState.tasks.filter { it.goalId == goal.id }
  val childGoals = uiState.goals.filter { it.parentGoalId == goal.id }

  var newMilestoneTitle by remember { mutableStateOf("") }
  var newMilestoneWeight by remember { mutableStateOf("25") }
  var showDeleteDialog by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text(goal.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
          }
        },
        actions = {
          IconButton(
            onClick = { onArchiveGoal(goal.id, !goal.isArchived) },
            modifier = Modifier.size(48.dp),
          ) {
            Icon(
              if (goal.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
              contentDescription = strings.archiveGoal,
            )
          }
          IconButton(
            onClick = { showDeleteDialog = true },
            modifier = Modifier.size(48.dp),
          ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteGoal)
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(vertical = 12.dp),
    ) {
      item {
        GlassCard(elevated = true, reducedMotion = settings.reducedMotion, shape = MaterialTheme.shapes.large) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (progress != null) GrowthStageChip(stage = progress.growthStage)
              Text(
                text = SolarHijriCalendar.formatPercent(progress?.progressPercent ?: 0f, settings.language),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            LinearProgressIndicator(
              progress = { ((progress?.progressPercent ?: 0f) / 100f).coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(8.dp),
            )
            if (goal.description.isNotBlank()) {
              Text(goal.description, style = MaterialTheme.typography.bodyMedium)
            }
            if (goal.implementationIntention.isNotBlank()) {
              Text(
                text = goal.implementationIntention,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            if (goal.isManualProgress) {
              Text(strings.manualEstimateBadge, style = MaterialTheme.typography.labelMedium)
              Slider(
                value = goal.manualProgressPercent,
                onValueChange = { v -> onUpdateGoal(goal.copy(manualProgressPercent = v, isCompleted = v >= 100f)) },
                valueRange = 0f..100f,
              )
            }
          }
        }
      }

      // Milestones Section
      item {
        Text(strings.addMilestone, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = newMilestoneTitle,
            onValueChange = { newMilestoneTitle = it },
            label = { Text(strings.milestoneTitleHint) },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = newMilestoneWeight,
            onValueChange = { newMilestoneWeight = it.filter { c -> c.isDigit() } },
            label = { Text("W") },
            singleLine = true,
            modifier = Modifier.width(68.dp),
          )
          FilledTonalIconButton(
            onClick = {
              if (newMilestoneTitle.isNotBlank()) {
                onAddMilestone(goal.id, newMilestoneTitle, newMilestoneWeight.toFloatOrNull() ?: 25f)
                newMilestoneTitle = ""
              }
            },
            modifier = Modifier.size(48.dp),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.addMilestone)
          }
        }
      }

      items(milestones, key = { "m_${it.id}" }) { m ->
        GlassCard(reducedMotion = settings.reducedMotion, shape = MaterialTheme.shapes.medium) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(checked = m.isCompleted, onCheckedChange = { onToggleMilestone(m) })
            Column(modifier = Modifier.weight(1f)) {
              Text(m.title, style = MaterialTheme.typography.bodyLarge)
              Text("Weight: ${m.weight.toInt()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { onDeleteMilestone(m.id) }, modifier = Modifier.size(48.dp)) {
              Icon(Icons.Rounded.Close, contentDescription = strings.delete)
            }
          }
        }
      }

      // Linked Child Goals
      if (childGoals.isNotEmpty()) {
        item {
          Text(strings.childGoalsCount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(childGoals, key = { "cg_${it.id}" }) { child ->
          val cp = uiState.goalProgressMap[child.id]
          ListItem(
            headlineContent = { Text(child.title) },
            supportingContent = { Text(SolarHijriCalendar.formatPercent(cp?.progressPercent ?: 0f, settings.language)) },
            leadingContent = { Icon(iconForSpecies(child.species), contentDescription = null) },
            modifier = Modifier.testTag("child_goal_${child.id}"),
            trailingContent = {
              IconButton(onClick = { onOpenChildGoal(child.id) }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = strings.openGoalDetails)
              }
            },
          )
        }
      }

      // Linked Tasks
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.allTasksToday, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          FilledTonalButton(onClick = { onAddTaskForGoal(goal.id) }) {
            Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.quickAddTask)
          }
        }
      }

      items(tasks, key = { "gt_${it.id}" }) { t ->
        GlassCard(reducedMotion = settings.reducedMotion, shape = MaterialTheme.shapes.medium) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = t.status == TaskStatus.COMPLETED,
              onCheckedChange = { onToggleTaskComplete(t) },
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(t.title, style = MaterialTheme.typography.bodyLarge)
              Text(
                "${strings.taskStatusName(t.status)} • W:${t.weight.toInt()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }

  if (showDeleteDialog) {
    ConfirmDestructiveDialog(
      title = strings.confirmDeleteTitle,
      body = strings.confirmDeleteBody,
      confirmLabel = strings.delete,
      onConfirm = {
        showDeleteDialog = false
        onDeleteGoal(goal.id)
        onBack()
      },
      onDismiss = { showDeleteDialog = false },
    )
  }
}
