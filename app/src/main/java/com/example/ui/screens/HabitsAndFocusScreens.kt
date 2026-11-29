package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calendar.SolarHijriCalendar
import com.example.core.FocusTimerState
import com.example.core.MainUiState
import com.example.database.HabitEntity
import com.example.localization.LocalAppStrings
import com.example.ui.garden2d.Garden2DIllustratedCanvas
import com.example.models.HabitFrequency
import com.example.models.HabitLogStatus
import com.example.models.UserSettings
import com.example.ui.components.EmptyStateCard
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassDialog
import com.example.ui.theme.LocalLifeGardenTokens

@Composable
fun HabitsScreen(
  uiState: MainUiState,
  onAddHabit: (HabitEntity) -> Unit,
  onToggleHabitForDay: (Long, Long) -> Unit,
  onSetHabitDayStatus: (Long, Long, HabitLogStatus?) -> Unit = { _, _, _ -> },
  onDeleteHabit: (Long) -> Unit,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalLifeGardenTokens.current
  val settings = uiState.settings
  val today = uiState.todayEpochDay
  val haptics = LocalHapticFeedback.current
  var showNewHabit by remember { mutableStateOf(false) }

  val statusByHabitAndDay = remember(uiState.habitLogs) {
    uiState.habitLogs.groupBy { it.habitId }.mapValues { (_, list) ->
      list.associate { log ->
        val eff = if (log.completed) HabitLogStatus.COMPLETED else log.status
        log.dateEpochDay to eff
      }
    }
  }

  Scaffold(
    containerColor = Color.Transparent,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showNewHabit = true },
        modifier = Modifier.testTag("habits_add_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = strings.newHabit)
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
      item {
        GlassCard(
          elevated = true,
          reducedMotion = settings.reducedMotion,
          shape = MaterialTheme.shapes.large,
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Nightlight, contentDescription = null, tint = tokens.status.restDay)
            Text(
              text = strings.gentleConsistencyNote,
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }

      if (uiState.habits.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.Spa,
            title = strings.emptyHabitsTitle,
            body = strings.emptyHabitsBody,
            actionLabel = strings.newHabit,
            actionTestTag = "habits_empty_add",
            onAction = { showNewHabit = true },
          )
        }
      } else {
        items(uiState.habits, key = { it.id }) { habit ->
          val stats = uiState.habitStatsMap[habit.id]
          val dayStatuses = statusByHabitAndDay[habit.id] ?: emptyMap()
          val completedToday = stats?.completedToday == true
          val restToday = stats?.restDayToday == true

          GlassCard(
            reducedMotion = settings.reducedMotion,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().testTag("habit_card_${habit.id}"),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(habit.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text(
                    text = "${strings.consistency30d}: ${SolarHijriCalendar.formatPercent(stats?.consistencyPercent30d ?: 0f, settings.language)} • ${strings.currentStreak}: ${SolarHijriCalendar.formatNumber(stats?.currentStreak ?: 0, settings.language)} • ${strings.longestStreak}: ${SolarHijriCalendar.formatNumber(stats?.longestStreak ?: 0, settings.language)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (restToday) {
                      Surface(
                        color = tokens.status.restDay.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                          Icon(Icons.Rounded.Nightlight, contentDescription = null, tint = tokens.status.restDay, modifier = Modifier.size(12.dp))
                          Text(strings.restDayLabel, style = MaterialTheme.typography.labelSmall, color = tokens.status.restDay)
                        }
                      }
                    }
                    habit.reminderMinutes?.let { rm ->
                      val hh = rm / 60
                      val mm = rm % 60
                      Text(
                        text = "%02d:%02d".format(hh, mm),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }
                IconButton(
                  onClick = {
                    if (settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSetHabitDayStatus(habit.id, today, if (restToday) null else HabitLogStatus.REST_DAY)
                  },
                  modifier = Modifier.size(48.dp).testTag("habit_rest_${habit.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Nightlight,
                    contentDescription = strings.markRestDay,
                    tint = if (restToday) tokens.status.restDay else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  onClick = {
                    if (settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleHabitForDay(habit.id, today)
                  },
                  modifier = Modifier.size(48.dp).testTag("habit_toggle_${habit.id}"),
                ) {
                  Icon(
                    imageVector = if (completedToday) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = habit.title,
                    tint = if (completedToday) tokens.status.completed else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  onClick = { onDeleteHabit(habit.id) },
                  modifier = Modifier.size(48.dp),
                ) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete)
                }
              }

              // 30-day activity mini-heatmap with color + non-color icon/border markers
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                for (offset in 29 downTo 0) {
                  val day = today - offset
                  val status = dayStatuses[day]
                  val isCompleted = status == HabitLogStatus.COMPLETED
                  val isRest = status == HabitLogStatus.REST_DAY
                  val cellLabel = "${SolarHijriCalendar.formatDate(day, settings.calendarSystem, settings.language)}: " + when {
                    isCompleted -> strings.legendCompleted
                    isRest -> strings.legendRestDay
                    else -> strings.noneLabel
                  }
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .height(16.dp)
                      .clip(MaterialTheme.shapes.small)
                      .background(
                        when {
                          isCompleted -> tokens.status.completed
                          isRest -> tokens.status.restDay.copy(alpha = 0.25f)
                          else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        },
                      )
                      .then(
                        if (isRest) Modifier.border(1.dp, tokens.status.restDay, MaterialTheme.shapes.small) else Modifier,
                      )
                      .semantics { contentDescription = cellLabel },
                    contentAlignment = Alignment.Center,
                  ) {
                    if (isCompleted) {
                      Box(
                        modifier = Modifier
                          .size(4.dp)
                          .clip(CircleShape)
                          .background(Color.White.copy(alpha = 0.9f)),
                      )
                    } else if (isRest) {
                      Box(
                        modifier = Modifier
                          .width(6.dp)
                          .height(2.dp)
                          .background(tokens.status.restDay),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showNewHabit) {
    var title by remember { mutableStateOf("") }
    var freq by remember { mutableStateOf(HabitFrequency.DAILY) }
    var linkedGoalId by remember { mutableStateOf<Long?>(null) }
    var enableReminder by remember { mutableStateOf(false) }
    var reminderMinutes by remember { mutableIntStateOf(8 * 60) }

    GlassDialog(
      onDismissRequest = { showNewHabit = false },
      title = { Text(strings.newHabit) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(strings.habitTitleHint) },
            singleLine = true,
            modifier = Modifier.testTag("habit_title_input"),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HabitFrequency.entries.forEach { f ->
              FilterChip(selected = freq == f, onClick = { freq = f }, label = { Text(f.name) })
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(strings.notificationsLabel, style = MaterialTheme.typography.bodySmall)
            Switch(checked = enableReminder, onCheckedChange = { enableReminder = it })
          }
          if (enableReminder) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(8 * 60 to "08:00", 12 * 60 to "12:00", 20 * 60 to "20:00").forEach { (minVal, label) ->
                FilterChip(
                  selected = reminderMinutes == minVal,
                  onClick = { reminderMinutes = minVal },
                  label = { Text(label) },
                )
              }
            }
          }
          if (uiState.goals.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              item {
                FilterChip(selected = linkedGoalId == null, onClick = { linkedGoalId = null }, label = { Text(strings.noneLabel) })
              }
              items(uiState.goals.filter { !it.isArchived }) { g ->
                FilterChip(selected = linkedGoalId == g.id, onClick = { linkedGoalId = g.id }, label = { Text(g.title) })
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (title.isNotBlank()) {
              onAddHabit(
                HabitEntity(
                  title = title.trim(),
                  frequency = freq,
                  goalId = linkedGoalId,
                  reminderMinutes = if (enableReminder) reminderMinutes else null,
                ),
              )
              showNewHabit = false
            }
          },
          enabled = title.isNotBlank(),
          modifier = Modifier.testTag("save_habit_btn"),
        ) { Text(strings.save) }
      },
      dismissButton = {
        TextButton(onClick = { showNewHabit = false }) { Text(strings.cancel) }
      },
    )
  }
}

@Composable
fun FocusScreen(
  uiState: MainUiState,
  focusState: FocusTimerState,
  preselectedGoalId: Long? = null,
  onClearPreselectedGoal: () -> Unit = {},
  onConfigureFocus: (Int, Boolean, Long?, Long?) -> Unit,
  onStart: () -> Unit,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onFinish: () -> Unit,
  onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
) {
  val strings = LocalAppStrings.current
  val settings = uiState.settings

  LaunchedEffect(preselectedGoalId) {
    if (preselectedGoalId != null) {
      onConfigureFocus(focusState.plannedMinutes, focusState.isPomodoro, null, preselectedGoalId)
      onClearPreselectedGoal()
    }
  }

  val mins = focusState.remainingSeconds / 60
  val secs = focusState.remainingSeconds % 60
  val timeFormatted = SolarHijriCalendar.localizeDigits(
    "%02d:%02d".format(mins, secs),
    settings.language,
  )

  Box(modifier = Modifier.fillMaxSize()) {
    // Peaceful garden backdrop
    Garden2DIllustratedCanvas(
      sceneState = uiState.gardenSceneState,
      selectedGoalId = focusState.linkedGoalId,
      cameraResetSignal = 0,
      onSelectPlant = {},
      showAreaFilters = false,
      modifier = Modifier.fillMaxSize(),
    )

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(vertical = 16.dp),
    ) {
      item {
        GlassCard(
          elevated = true,
          reducedMotion = settings.reducedMotion,
          shape = MaterialTheme.shapes.large,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(strings.focusTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = focusState.isPomodoro && focusState.plannedMinutes == 25,
                onClick = { onConfigureFocus(25, true, focusState.linkedTaskId, focusState.linkedGoalId) },
                label = { Text(strings.pomodoroMode) },
              )
              FilterChip(
                selected = !focusState.isPomodoro && focusState.plannedMinutes == 45,
                onClick = { onConfigureFocus(45, false, focusState.linkedTaskId, focusState.linkedGoalId) },
                label = { Text("45 ${strings.minutesUnit}") },
              )
              FilterChip(
                selected = !focusState.isPomodoro && focusState.plannedMinutes == 15,
                onClick = { onConfigureFocus(15, false, focusState.linkedTaskId, focusState.linkedGoalId) },
                label = { Text("15 ${strings.minutesUnit}") },
              )
            }

            Box(
              modifier = Modifier
                .size(168.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
              contentAlignment = Alignment.Center,
            ) {
              val fraction = if (focusState.plannedMinutes > 0) {
                1f - (focusState.remainingSeconds.toFloat() / (focusState.plannedMinutes * 60f))
              } else 0f
              CircularProgressIndicator(
                progress = { fraction.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxSize().padding(8.dp),
                strokeWidth = 8.dp,
              )
              Text(
                text = timeFormatted,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              if (!focusState.isRunning) {
                Button(
                  onClick = onStart,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("focus_start_btn"),
                ) {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text(strings.startSession)
                }
              } else {
                if (focusState.isPaused) {
                  Button(onClick = onResume, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.resumeSession)
                  }
                } else {
                  OutlinedButton(onClick = onPause, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Rounded.Pause, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.pauseSession)
                  }
                }
                Button(onClick = onFinish, modifier = Modifier.minimumInteractiveComponentSize()) {
                  Icon(Icons.Rounded.Check, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text(strings.finishSession)
                }
              }
            }

            // Optional Task Picker
            if (uiState.tasks.isNotEmpty() && !focusState.isRunning) {
              Text(strings.selectTaskOptional, style = MaterialTheme.typography.titleSmall)
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                  FilterChip(
                    selected = focusState.linkedTaskId == null,
                    onClick = { onConfigureFocus(focusState.plannedMinutes, focusState.isPomodoro, null, focusState.linkedGoalId) },
                    label = { Text(strings.noneLabel) },
                  )
                }
                items(uiState.tasks.filter { it.status != com.example.models.TaskStatus.COMPLETED }.take(10)) { t ->
                  FilterChip(
                    selected = focusState.linkedTaskId == t.id,
                    onClick = { onConfigureFocus(focusState.plannedMinutes, focusState.isPomodoro, t.id, t.goalId) },
                    label = { Text(t.title) },
                  )
                }
              }
            }
          }
        }
      }

      // Nature Soundscape Mixer
      item {
        GlassCard(
          elevated = true,
          reducedMotion = settings.reducedMotion,
          shape = MaterialTheme.shapes.large,
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(strings.natureSoundsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Switch(
                checked = settings.soundEnabled,
                onCheckedChange = { on -> onUpdateSettings { it.copy(soundEnabled = on) } },
              )
            }
            SoundSliderRow(strings.windLabel, settings.windVolume) { v -> onUpdateSettings { it.copy(windVolume = v) } }
            SoundSliderRow(strings.birdsLabel, settings.birdsVolume) { v -> onUpdateSettings { it.copy(birdsVolume = v) } }
            SoundSliderRow(strings.waterLabel, settings.waterVolume) { v -> onUpdateSettings { it.copy(waterVolume = v) } }
            SoundSliderRow(strings.rainLabel, settings.rainVolume) { v -> onUpdateSettings { it.copy(rainVolume = v) } }
            SoundSliderRow(strings.insectsLabel, settings.insectsVolume) { v -> onUpdateSettings { it.copy(insectsVolume = v) } }
          }
        }
      }

      // Recent Focus Sessions
      if (uiState.focusSessions.isNotEmpty()) {
        item {
          GlassCard(
            elevated = true,
            reducedMotion = settings.reducedMotion,
            shape = MaterialTheme.shapes.large,
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(strings.recentSessionsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              uiState.focusSessions.take(5).forEach { s ->
                Text(
                  text = "${SolarHijriCalendar.formatDate(s.dateEpochDay, settings.calendarSystem, settings.language)} • ${SolarHijriCalendar.formatNumber((s.actualSeconds / 60).coerceAtLeast(1), settings.language)} ${strings.minutesUnit}",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun SoundSliderRow(label: String, value: Float, onValueChange: (Float) -> Unit) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(105.dp))
    Slider(value = value, onValueChange = onValueChange, modifier = Modifier.weight(1f))
  }
}
