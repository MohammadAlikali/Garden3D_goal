package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calendar.SolarHijriCalendar
import com.example.database.CustomCategoryEntity
import com.example.database.GoalEntity
import com.example.localization.LocalAppStrings
import com.example.models.*
import com.example.ui.components.iconForSpecies
import com.example.ui.glass.GlassBottomSheet

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoalWizardDialog(
  existingGoals: List<GoalEntity>,
  customCategories: List<CustomCategoryEntity>,
  todayEpochDay: Long,
  onDismiss: () -> Unit,
  onSave: (GoalEntity, List<Pair<String, Float>>) -> Unit,
) {
  val strings = LocalAppStrings.current

  var title by remember { mutableStateOf("") }
  var description by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(GoalCategory.PERSONAL_DEVELOPMENT) }
  var customCategoryName by remember { mutableStateOf<String?>(null) }
  var selectedPeriod by remember { mutableStateOf(GoalPeriod.YEARLY) }
  var selectedSpecies by remember { mutableStateOf(GoalSpecies.OAK) }
  var selectedPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }
  var parentGoalId by remember { mutableStateOf<Long?>(null) }
  var daysUntilTarget by remember { mutableStateOf("90") }
  var hasTargetDate by remember { mutableStateOf(true) }

  // 7 Optional Reflection Questions + Implementation Intention
  var showReflections by remember { mutableStateOf(false) }
  var motivation by remember { mutableStateOf("") }
  var successCriteria by remember { mutableStateOf("") }
  var nextAction by remember { mutableStateOf("") }
  var obstacle by remember { mutableStateOf("") }
  var alternativePlan by remember { mutableStateOf("") }
  var implementationIntention by remember { mutableStateOf("") }
  var isManualProgress by remember { mutableStateOf(false) }

  // Optional initial milestones
  var milestoneDraft by remember { mutableStateOf("") }
  var milestoneWeightDraft by remember { mutableStateOf("25") }
  val initialMilestones = remember { mutableStateListOf<Pair<String, Float>>() }

  GlassBottomSheet(
    onDismissRequest = onDismiss,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(strings.createGoalTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text(strings.goalNameHint) },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("goal_title_input"),
      )

      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text(strings.descriptionHint) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )

      // Species Picker
      Text(strings.selectSpecies, style = MaterialTheme.typography.titleSmall)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(GoalSpecies.entries) { species ->
          FilterChip(
            selected = selectedSpecies == species,
            onClick = { selectedSpecies = species },
            leadingIcon = { Icon(iconForSpecies(species), contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(strings.speciesName(species)) },
          )
        }
      }

      // Category Picker (built-in + custom)
      Text(strings.chooseCategories, style = MaterialTheme.typography.titleSmall)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(GoalCategory.entries.filter { it != GoalCategory.CUSTOM }) { cat ->
          FilterChip(
            selected = selectedCategory == cat && customCategoryName == null,
            onClick = {
              selectedCategory = cat
              customCategoryName = null
            },
            label = { Text(strings.categoryName(cat)) },
          )
        }
        items(customCategories) { custom ->
          FilterChip(
            selected = selectedCategory == GoalCategory.CUSTOM && customCategoryName == custom.name,
            onClick = {
              selectedCategory = GoalCategory.CUSTOM
              customCategoryName = custom.name
            },
            label = { Text(custom.name) },
          )
        }
      }

      // Period & Priority
      Text(strings.selectPeriod, style = MaterialTheme.typography.titleSmall)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GoalPeriod.entries.forEach { period ->
          FilterChip(
            selected = selectedPeriod == period,
            onClick = { selectedPeriod = period },
            label = { Text(strings.periodName(period)) },
          )
        }
      }

      // Parent Goal link
      if (existingGoals.isNotEmpty()) {
        Text(strings.parentGoalLabel, style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = parentGoalId == null,
              onClick = { parentGoalId = null },
              label = { Text(strings.noneLabel) },
            )
          }
          items(existingGoals.filter { !it.isArchived }) { g ->
            FilterChip(
              selected = parentGoalId == g.id,
              onClick = { parentGoalId = g.id },
              label = { Text(g.title) },
            )
          }
        }
      }

      // Target date offset
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Checkbox(checked = hasTargetDate, onCheckedChange = { hasTargetDate = it })
        Text(strings.targetDateLabel, modifier = Modifier.weight(1f))
        if (hasTargetDate) {
          OutlinedTextField(
            value = daysUntilTarget,
            onValueChange = { daysUntilTarget = it.filter { ch -> ch.isDigit() } },
            label = { Text("+Days") },
            singleLine = true,
            modifier = Modifier.width(100.dp),
          )
        }
      }

      // Milestones quick add
      Text(strings.addMilestone, style = MaterialTheme.typography.titleSmall)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
          value = milestoneDraft,
          onValueChange = { milestoneDraft = it },
          label = { Text(strings.milestoneTitleHint) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = milestoneWeightDraft,
          onValueChange = { milestoneWeightDraft = it.filter { c -> c.isDigit() } },
          label = { Text("%") },
          singleLine = true,
          modifier = Modifier.width(72.dp),
        )
        FilledTonalIconButton(
          onClick = {
            if (milestoneDraft.isNotBlank()) {
              initialMilestones.add(milestoneDraft.trim() to (milestoneWeightDraft.toFloatOrNull() ?: 25f))
              milestoneDraft = ""
            }
          },
          modifier = Modifier.size(48.dp),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = strings.addMilestone)
        }
      }
      if (initialMilestones.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          initialMilestones.forEachIndexed { idx, (mTitle, mW) ->
            InputChip(
              selected = true,
              onClick = { initialMilestones.removeAt(idx) },
              label = { Text("$mTitle (${mW.toInt()})") },
              trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp)) },
            )
          }
        }
      }

      // Optional 7 reflection questions + implementation intention
      TextButton(onClick = { showReflections = !showReflections }) {
        Text(strings.reflectionQuestionsTitle)
      }
      if (showReflections) {
        OutlinedTextField(value = motivation, onValueChange = { motivation = it }, label = { Text(strings.qWhyImportant) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = successCriteria, onValueChange = { successCriteria = it }, label = { Text(strings.qHowKnow) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = nextAction, onValueChange = { nextAction = it }, label = { Text(strings.qSmallestNext) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = obstacle, onValueChange = { obstacle = it }, label = { Text(strings.qObstacles) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = alternativePlan, onValueChange = { alternativePlan = it }, label = { Text(strings.qAltPlan) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = implementationIntention, onValueChange = { implementationIntention = it }, label = { Text(strings.implementationIntentionLabel) }, modifier = Modifier.fillMaxWidth())
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(strings.manualProgressToggle, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = isManualProgress, onCheckedChange = { isManualProgress = it })
      }

      Button(
        onClick = {
          if (title.isNotBlank()) {
            val offset = daysUntilTarget.toLongOrNull() ?: 90L
            onSave(
              GoalEntity(
                title = title.trim(),
                description = description.trim(),
                categoryKey = selectedCategory.key,
                customCategoryName = customCategoryName,
                period = selectedPeriod,
                parentGoalId = parentGoalId,
                species = selectedSpecies,
                startDateEpochDay = todayEpochDay,
                targetDateEpochDay = if (hasTargetDate) todayEpochDay + offset else null,
                priority = selectedPriority,
                successCriteria = successCriteria.trim(),
                motivation = motivation.trim(),
                nextAction = nextAction.trim(),
                obstacle = obstacle.trim(),
                alternativePlan = alternativePlan.trim(),
                implementationIntention = implementationIntention.trim(),
                isManualProgress = isManualProgress,
              ),
              initialMilestones.toList(),
            )
          }
        },
        enabled = title.isNotBlank(),
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("save_goal_button"),
      ) {
        Text(strings.saveGoal)
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}
