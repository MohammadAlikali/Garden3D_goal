package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.calendar.SolarHijriCalendar
import com.example.calendar.SolarHijriDate
import com.example.core.MainUiState
import com.example.database.TaskEntity
import com.example.localization.LocalAppStrings
import com.example.models.CalendarSystem
import com.example.models.HabitLogStatus
import com.example.models.TaskStatus
import com.example.models.TimeMachineSnapshot
import com.example.ui.glass.GlassCard
import com.example.ui.theme.LocalLifeGardenTokens
import java.time.LocalDate

private enum class CalendarViewMode { DAY, WEEK, MONTH, YEAR }

private data class DayMarkerState(
  val hasCompleted: Boolean = false,
  val hasRestDay: Boolean = false,
  val hasPlanned: Boolean = false,
  val hasOverdue: Boolean = false,
  val hasDeadline: Boolean = false,
)

@Composable
fun CalendarScreen(
  uiState: MainUiState,
  onUpsertTask: (TaskEntity) -> Unit,
  onSetTaskStatus: (TaskEntity, TaskStatus) -> Unit,
  buildTimeMachineSnapshot: (Long) -> TimeMachineSnapshot,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalLifeGardenTokens.current
  val settings = uiState.settings
  val today = uiState.todayEpochDay

  var selectedEpochDay by remember { mutableLongStateOf(today) }
  var viewMode by remember { mutableStateOf(CalendarViewMode.MONTH) }
  var showTimeMachine by remember { mutableStateOf(false) }
  var showNewTaskForDate by remember { mutableStateOf(false) }

  val dayMarkers = remember(uiState.tasks, uiState.habitLogs, uiState.goals, today) {
    val map = hashMapOf<Long, DayMarkerState>()
    uiState.tasks.forEach { task ->
      if (task.status == TaskStatus.CANCELLED) return@forEach
      val prev = map[task.dateEpochDay] ?: DayMarkerState()
      map[task.dateEpochDay] = when {
        task.status == TaskStatus.COMPLETED -> prev.copy(hasCompleted = true)
        task.dateEpochDay < today && (task.status == TaskStatus.NOT_STARTED || task.status == TaskStatus.IN_PROGRESS) ->
          prev.copy(hasOverdue = true)
        else -> prev.copy(hasPlanned = true)
      }
    }
    uiState.habitLogs.forEach { log ->
      val prev = map[log.dateEpochDay] ?: DayMarkerState()
      when {
        log.completed || log.status == HabitLogStatus.COMPLETED ->
          map[log.dateEpochDay] = prev.copy(hasCompleted = true)
        log.status == HabitLogStatus.REST_DAY ->
          map[log.dateEpochDay] = prev.copy(hasRestDay = true)
        else -> Unit
      }
    }
    uiState.goals.mapNotNull { it.targetDateEpochDay }.forEach { dl ->
      val prev = map[dl] ?: DayMarkerState()
      map[dl] = prev.copy(hasDeadline = true, hasPlanned = true)
    }
    map
  }

  val selectedDayTasks = remember(uiState.tasks, selectedEpochDay) {
    uiState.tasks.filter { it.dateEpochDay == selectedEpochDay }
  }
  val selectedDayDeadlines = remember(uiState.goals, selectedEpochDay) {
    uiState.goals.filter { it.targetDateEpochDay == selectedEpochDay }
  }
  val selectedDayMilestones = remember(uiState.milestones, selectedEpochDay) {
    uiState.milestones.filter { it.targetDateEpochDay == selectedEpochDay }
  }
  val selectedDayFocusMin = remember(uiState.focusSessions, selectedEpochDay) {
    uiState.focusSessions.filter { it.dateEpochDay == selectedEpochDay }.sumOf { it.actualSeconds } / 60
  }

  val timeMachineSnapshot = remember(selectedEpochDay, showTimeMachine, uiState.tasks, uiState.goals, uiState.journalEntries) {
    if (showTimeMachine) buildTimeMachineSnapshot(selectedEpochDay) else null
  }

  Scaffold(
    containerColor = Color.Transparent,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showNewTaskForDate = true },
        modifier = Modifier.testTag("calendar_add_task_fab"),
      ) {
        Icon(Icons.Rounded.AddTask, contentDescription = strings.createTaskForDate)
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
      // View Mode & Time Machine Toggle
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
              CalendarViewMode.DAY to strings.dayView,
              CalendarViewMode.WEEK to strings.weekView,
              CalendarViewMode.MONTH to strings.monthView,
              CalendarViewMode.YEAR to strings.yearView,
            ).forEach { (mode, label) ->
              FilterChip(
                selected = viewMode == mode,
                onClick = { viewMode = mode },
                label = { Text(label) },
              )
            }
          }
          IconToggleButton(
            checked = showTimeMachine,
            onCheckedChange = { showTimeMachine = it },
            modifier = Modifier.size(48.dp).testTag("time_machine_toggle"),
          ) {
            Icon(
              Icons.Rounded.History,
              contentDescription = strings.timeMachineTitle,
              tint = if (showTimeMachine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Header navigator
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = {
              selectedEpochDay -= when (viewMode) {
                CalendarViewMode.DAY -> 1
                CalendarViewMode.WEEK -> 7
                CalendarViewMode.MONTH -> 30
                CalendarViewMode.YEAR -> 365
              }
            },
            modifier = Modifier.size(48.dp),
          ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = strings.back)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = SolarHijriCalendar.formatMonthYear(selectedEpochDay, settings.calendarSystem, settings.language),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = SolarHijriCalendar.formatDate(selectedEpochDay, settings.calendarSystem, settings.language),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = {
              selectedEpochDay += when (viewMode) {
                CalendarViewMode.DAY -> 1
                CalendarViewMode.WEEK -> 7
                CalendarViewMode.MONTH -> 30
                CalendarViewMode.YEAR -> 365
              }
            },
            modifier = Modifier.size(48.dp),
          ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = strings.next)
          }
        }
      }

      // Calendar Grid according to viewMode
      item {
        when (viewMode) {
          CalendarViewMode.MONTH -> MonthGridCard(
            anchorEpochDay = selectedEpochDay,
            selectedEpochDay = selectedEpochDay,
            todayEpochDay = today,
            calendarSystem = settings.calendarSystem,
            language = settings.language,
            reducedMotion = settings.reducedMotion,
            dayMarkers = dayMarkers,
            onSelectDay = { selectedEpochDay = it },
          )
          CalendarViewMode.WEEK -> WeekStripCard(
            anchorEpochDay = selectedEpochDay,
            selectedEpochDay = selectedEpochDay,
            calendarSystem = settings.calendarSystem,
            language = settings.language,
            reducedMotion = settings.reducedMotion,
            dayMarkers = dayMarkers,
            onSelectDay = { selectedEpochDay = it },
          )
          CalendarViewMode.YEAR -> YearOverviewCard(
            anchorEpochDay = selectedEpochDay,
            calendarSystem = settings.calendarSystem,
            language = settings.language,
            reducedMotion = settings.reducedMotion,
            onJumpToMonthEpoch = {
              selectedEpochDay = it
              viewMode = CalendarViewMode.MONTH
            },
          )
          CalendarViewMode.DAY -> Unit
        }
      }

      // Semantic Status Legend (non-color shape + semantic color)
      item {
        GlassCard(reducedMotion = settings.reducedMotion, shape = MaterialTheme.shapes.medium) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            LegendItem(icon = Icons.Rounded.CheckCircle, color = tokens.status.completed, label = strings.legendCompleted)
            LegendItem(icon = Icons.Rounded.Nightlight, color = tokens.status.restDay, label = strings.legendRestDay)
            LegendItem(icon = Icons.Rounded.RadioButtonUnchecked, color = tokens.status.planned, label = strings.legendPlanned)
            LegendItem(icon = Icons.Rounded.WarningAmber, color = tokens.status.missed, label = strings.legendMissed)
          }
        }
      }

      // THE TIME MACHINE Card
      if (showTimeMachine && timeMachineSnapshot != null) {
        item {
          GlassCard(
            elevated = true,
            reducedMotion = settings.reducedMotion,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.testTag("time_machine_card"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.HistoryToggleOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                  Text(strings.timeMachineTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text(strings.timeMachineSubtitle, style = MaterialTheme.typography.bodySmall)
                }
              }
              Text(
                text = "${strings.progressLabel}: ${SolarHijriCalendar.formatPercent(timeMachineSnapshot.overallProgressPercent, settings.language)}",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = "${strings.tasksCompletedOnDate}: ${SolarHijriCalendar.formatNumber(timeMachineSnapshot.completedTasksCount, settings.language)} • ${strings.activeGoalsOnDate}: ${SolarHijriCalendar.formatNumber(timeMachineSnapshot.activeGoalsCount, settings.language)} • ${strings.journalOnDate}: ${SolarHijriCalendar.formatNumber(timeMachineSnapshot.journalEntriesCount, settings.language)}",
                style = MaterialTheme.typography.bodySmall,
              )
              if (timeMachineSnapshot.completedTaskTitles.isNotEmpty()) {
                Text(
                  text = timeMachineSnapshot.completedTaskTitles.joinToString(", "),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              if (timeMachineSnapshot.journalHighlights.isNotEmpty()) {
                Text(
                  text = timeMachineSnapshot.journalHighlights.first(),
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }
        }
      }

      // Selected Date Details
      item {
        Text(
          text = "${SolarHijriCalendar.formatDate(selectedEpochDay, settings.calendarSystem, settings.language)} • ${SolarHijriCalendar.formatNumber(selectedDayFocusMin, settings.language)} ${strings.minutesUnit}",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      items(selectedDayDeadlines, key = { "cal_g_${it.id}" }) { goal ->
        GlassCard(reducedMotion = settings.reducedMotion) {
          ListItem(
            headlineContent = { Text(goal.title) },
            supportingContent = { Text(strings.deadlineLabel) },
            leadingContent = { Icon(Icons.Rounded.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
          )
        }
      }

      items(selectedDayMilestones, key = { "cal_m_${it.id}" }) { ms ->
        GlassCard(reducedMotion = settings.reducedMotion) {
          ListItem(
            headlineContent = { Text(ms.title) },
            supportingContent = { Text(strings.nextMilestoneLabel) },
            leadingContent = { Icon(Icons.Rounded.Stars, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
          )
        }
      }

      if (selectedDayTasks.isEmpty() && selectedDayDeadlines.isEmpty()) {
        item {
          OutlinedButton(
            onClick = { showNewTaskForDate = true },
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(strings.createTaskForDate)
          }
        }
      } else {
        items(selectedDayTasks, key = { "cal_t_${it.id}" }) { t ->
          GlassCard(reducedMotion = settings.reducedMotion) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Checkbox(
                checked = t.status == TaskStatus.COMPLETED,
                onCheckedChange = {
                  onSetTaskStatus(
                    t,
                    if (t.status == TaskStatus.COMPLETED) TaskStatus.NOT_STARTED else TaskStatus.COMPLETED,
                  )
                },
              )
              Text(t.title, modifier = Modifier.weight(1f))
              Text(strings.taskStatusName(t.status), style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }
  }

  if (showNewTaskForDate) {
    TaskEditorModalSheet(
      initialTask = TaskEntity(title = "", dateEpochDay = selectedEpochDay),
      goals = uiState.goals.filter { !it.isArchived },
      onDismiss = { showNewTaskForDate = false },
      onSave = {
        onUpsertTask(it)
        showNewTaskForDate = false
      },
    )
  }
}

@Composable
private fun LegendItem(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  color: Color,
  label: String,
) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
private fun DayIndicatorBadges(marker: DayMarkerState) {
  val tokens = LocalLifeGardenTokens.current
  Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
    if (marker.hasCompleted) {
      Box(Modifier.size(5.dp).clip(CircleShape).background(tokens.status.completed))
    }
    if (marker.hasRestDay) {
      Box(Modifier.width(7.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(tokens.status.restDay))
    }
    if (marker.hasPlanned) {
      Box(
        Modifier.size(5.dp).clip(CircleShape)
          .border(1.2.dp, if (marker.hasDeadline) MaterialTheme.colorScheme.tertiary else tokens.status.planned, CircleShape),
      )
    }
    if (marker.hasOverdue) {
      Box(Modifier.size(5.dp).background(tokens.status.missed))
    }
  }
}

@Composable
private fun MonthGridCard(
  anchorEpochDay: Long,
  selectedEpochDay: Long,
  todayEpochDay: Long,
  calendarSystem: CalendarSystem,
  language: com.example.models.AppLanguage,
  reducedMotion: Boolean,
  dayMarkers: Map<Long, DayMarkerState>,
  onSelectDay: (Long) -> Unit,
) {
  val strings = LocalAppStrings.current
  val (firstDayEpoch, daysInMonth) = remember(anchorEpochDay, calendarSystem) {
    when (calendarSystem) {
      CalendarSystem.GREGORIAN -> {
        val d = LocalDate.ofEpochDay(anchorEpochDay).withDayOfMonth(1)
        d.toEpochDay() to d.lengthOfMonth()
      }
      CalendarSystem.SOLAR_HIJRI -> {
        val sh = SolarHijriCalendar.epochDayToSolarHijri(anchorEpochDay)
        val first = SolarHijriCalendar.solarHijriToEpochDay(SolarHijriDate(sh.year, sh.month, 1))
        val len = SolarHijriCalendar.daysInSolarHijriMonth(sh.year, sh.month)
        first to len
      }
    }
  }
  val leadingEmpty = SolarHijriCalendar.dayOfWeekIndexMon0(firstDayEpoch)
  val weekdays = SolarHijriCalendar.weekdayShortLabels(language)
  val cells = leadingEmpty + daysInMonth
  val rows = (cells + 6) / 7

  GlassCard(reducedMotion = reducedMotion, shape = MaterialTheme.shapes.large) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(modifier = Modifier.fillMaxWidth()) {
        weekdays.forEach { w ->
          Text(
            text = w,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      for (r in 0 until rows) {
        Row(modifier = Modifier.fillMaxWidth()) {
          for (c in 0..6) {
            val idx = r * 7 + c - leadingEmpty
            if (idx in 0 until daysInMonth) {
              val epoch = firstDayEpoch + idx
              val dayNum = idx + 1
              val isSelected = epoch == selectedEpochDay
              val isToday = epoch == todayEpochDay
              val marker = dayMarkers[epoch] ?: DayMarkerState()
              val a11ySummary = buildList {
                add(SolarHijriCalendar.formatDate(epoch, calendarSystem, language))
                if (marker.hasCompleted) add(strings.legendCompleted)
                if (marker.hasRestDay) add(strings.legendRestDay)
                if (marker.hasPlanned) add(strings.legendPlanned)
                if (marker.hasOverdue) add(strings.legendMissed)
              }.joinToString(", ")

              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(48.dp)
                  .clip(MaterialTheme.shapes.small)
                  .background(
                    when {
                      isSelected -> MaterialTheme.colorScheme.primary
                      isToday -> MaterialTheme.colorScheme.primaryContainer
                      else -> Color.Transparent
                    },
                  )
                  .semantics { contentDescription = a11ySummary }
                  .clickable { onSelectDay(epoch) },
                contentAlignment = Alignment.Center,
              ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = SolarHijriCalendar.formatNumber(dayNum, language),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                  )
                  DayIndicatorBadges(marker)
                }
              }
            } else {
              Spacer(Modifier.weight(1f))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WeekStripCard(
  anchorEpochDay: Long,
  selectedEpochDay: Long,
  calendarSystem: CalendarSystem,
  language: com.example.models.AppLanguage,
  reducedMotion: Boolean,
  dayMarkers: Map<Long, DayMarkerState>,
  onSelectDay: (Long) -> Unit,
) {
  val startOfWeek = anchorEpochDay - SolarHijriCalendar.dayOfWeekIndexMon0(anchorEpochDay)
  val weekdays = SolarHijriCalendar.weekdayShortLabels(language)
  GlassCard(reducedMotion = reducedMotion, shape = MaterialTheme.shapes.large) {
    Row(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
      for (i in 0..6) {
        val epoch = startOfWeek + i
        val dayNum = when (calendarSystem) {
          CalendarSystem.GREGORIAN -> LocalDate.ofEpochDay(epoch).dayOfMonth
          CalendarSystem.SOLAR_HIJRI -> SolarHijriCalendar.epochDayToSolarHijri(epoch).day
        }
        val selected = epoch == selectedEpochDay
        val marker = dayMarkers[epoch] ?: DayMarkerState()
        Column(
          modifier = Modifier
            .weight(1f)
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .clickable { onSelectDay(epoch) }
            .padding(vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = weekdays[i],
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = SolarHijriCalendar.formatNumber(dayNum, language),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
          )
          DayIndicatorBadges(marker)
        }
      }
    }
  }
}

@Composable
private fun YearOverviewCard(
  anchorEpochDay: Long,
  calendarSystem: CalendarSystem,
  language: com.example.models.AppLanguage,
  reducedMotion: Boolean,
  onJumpToMonthEpoch: (Long) -> Unit,
) {
  val year = when (calendarSystem) {
    CalendarSystem.GREGORIAN -> LocalDate.ofEpochDay(anchorEpochDay).year
    CalendarSystem.SOLAR_HIJRI -> SolarHijriCalendar.epochDayToSolarHijri(anchorEpochDay).year
  }
  GlassCard(reducedMotion = reducedMotion, shape = MaterialTheme.shapes.large) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      for (row in 0..2) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          for (col in 0..3) {
            val month = row * 4 + col + 1
            val firstEpoch = when (calendarSystem) {
              CalendarSystem.GREGORIAN -> LocalDate.of(year, month, 1).toEpochDay()
              CalendarSystem.SOLAR_HIJRI -> SolarHijriCalendar.solarHijriToEpochDay(SolarHijriDate(year, month, 1))
            }
            OutlinedButton(
              onClick = { onJumpToMonthEpoch(firstEpoch) },
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
              contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
            ) {
              Text(
                text = SolarHijriCalendar.formatMonthYear(firstEpoch, calendarSystem, language).substringBefore(" "),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}
