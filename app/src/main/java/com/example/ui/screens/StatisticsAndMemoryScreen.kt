package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.calendar.SolarHijriCalendar
import com.example.core.MainUiState
import com.example.localization.LocalAppStrings
import com.example.models.AppLanguage
import com.example.ui.components.iconForSpecies
import com.example.ui.glass.GlassCard
import com.example.ui.theme.LocalLifeGardenTokens
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun StatisticsScreen(
  uiState: MainUiState,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalLifeGardenTokens.current
  val settings = uiState.settings
  val today = uiState.todayEpochDay
  var selectedRange by remember { mutableStateOf(StatsDateRange.RANGE_30D) }
  var memoryQuery by remember { mutableStateOf("") }

  val comparison = remember(uiState.tasks, uiState.habitLogs, uiState.focusSessions, today, selectedRange) {
    StatsChartDataBuilder.buildPeriodComparison(uiState.tasks, uiState.habitLogs, uiState.focusSessions, today, selectedRange)
  }

  val goalBreakdown = remember(uiState.goals, uiState.goalProgressMap) {
    StatsChartDataBuilder.buildGoalCompletionBreakdown(uiState.goals, uiState.goalProgressMap)
  }

  val trendSeries = remember(uiState.tasks, uiState.focusSessions, today, selectedRange) {
    StatsChartDataBuilder.buildDailyTrendSeries(uiState.tasks, uiState.focusSessions, today, selectedRange)
  }

  val habitSeries = remember(uiState.habits, uiState.habitLogs, today, selectedRange) {
    StatsChartDataBuilder.buildHabitActivitySeries(uiState.habits, uiState.habitLogs, today, selectedRange)
  }

  val heatmapCells = remember(uiState.tasks, uiState.habitLogs, uiState.focusSessions, today) {
    StatsChartDataBuilder.buildActivityHeatmap(uiState.tasks, uiState.habitLogs, uiState.focusSessions, today, weeks = 12)
  }

  val filteredMemories = remember(uiState.memoryMarkers, memoryQuery) {
    if (memoryQuery.isBlank()) uiState.memoryMarkers
    else uiState.memoryMarkers.filter {
      it.title.contains(memoryQuery, ignoreCase = true) ||
        (it.goalTitle?.contains(memoryQuery, ignoreCase = true) == true) ||
        it.note.contains(memoryQuery, ignoreCase = true)
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    contentPadding = PaddingValues(vertical = 12.dp),
  ) {
    // Date-Range Filter Chips
    item {
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag("stats_range_filters"),
      ) {
        items(StatsDateRange.entries) { range ->
          FilterChip(
            selected = selectedRange == range,
            onClick = { selectedRange = range },
            label = { Text(range.label(strings, settings.language)) },
            modifier = Modifier.testTag("stats_range_${range.name}"),
          )
        }
      }
    }

    // Period Comparison KPI Row
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "${strings.periodCompareTitle} (${selectedRange.label(strings, settings.language)})",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          val rateSign = if (comparison.rateDelta >= 0f) "+" else "-"
          val rateDeltaText = "$rateSign${SolarHijriCalendar.formatNumber(abs(comparison.rateDelta).roundToInt(), settings.language)}%"
          StatKpiCard(
            label = strings.navPlanner,
            value = SolarHijriCalendar.formatPercent(comparison.currentCompletionRate, settings.language),
            sub = "$rateDeltaText ${strings.vsPreviousPeriod}",
            deltaPositive = comparison.rateDelta >= 0f,
            reducedMotion = settings.reducedMotion,
            modifier = Modifier.weight(1f),
          )

          val taskDelta = comparison.currentCompletedTasks - comparison.previousCompletedTasks
          val taskSign = if (taskDelta >= 0) "+" else "-"
          StatKpiCard(
            label = strings.completedTasksLabel,
            value = SolarHijriCalendar.formatNumber(comparison.currentCompletedTasks, settings.language),
            sub = "$taskSign${SolarHijriCalendar.formatNumber(abs(taskDelta), settings.language)} ${strings.vsPreviousPeriod}",
            deltaPositive = taskDelta >= 0,
            reducedMotion = settings.reducedMotion,
            modifier = Modifier.weight(1f),
          )

          val focusDelta = comparison.currentFocusMinutes - comparison.previousFocusMinutes
          val focusSign = if (focusDelta >= 0) "+" else "-"
          StatKpiCard(
            label = strings.focusStatsLabel,
            value = "${SolarHijriCalendar.formatNumber(comparison.currentFocusMinutes, settings.language)} ${strings.minutesUnit}",
            sub = "$focusSign${SolarHijriCalendar.formatNumber(abs(focusDelta), settings.language)} ${strings.minutesUnit}",
            deltaPositive = focusDelta >= 0,
            reducedMotion = settings.reducedMotion,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // 1. Goal-Completion Donut Chart
    item {
      GoalCompletionDonutChart(
        breakdown = goalBreakdown,
        language = settings.language,
      )
    }

    // 2. Completion Rate & Focus Trend Line Chart
    item {
      CompletionRateLineChart(
        points = trendSeries,
        calendarSystem = settings.calendarSystem,
        language = settings.language,
      )
    }

    // 3. Habit & Activity Bar Chart (non-color patterns)
    item {
      HabitActivityBarChart(
        items = habitSeries,
        language = settings.language,
      )
    }

    // 4. Multi-Week Calendar Activity Heatmap
    item {
      MultiWeekActivityHeatmap(
        cells = heatmapCells,
        calendarSystem = settings.calendarSystem,
        language = settings.language,
      )
    }

    // Gentle Insights Section
    if (uiState.gentleInsights.isNotEmpty()) {
      item {
        Text(strings.gentleInsightsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
      items(uiState.gentleInsights, key = { it.id }) { insight ->
        GlassCard(
          elevated = false,
          reducedMotion = settings.reducedMotion,
          shape = MaterialTheme.shapes.medium,
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = if (settings.language == AppLanguage.DARI) insight.titleFa else insight.titleEn,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = if (settings.language == AppLanguage.DARI) insight.bodyFa else insight.bodyEn,
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }
      }
    }

    // Memory Path Section
    item {
      Spacer(Modifier.height(4.dp))
      Text(strings.memoryPathTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      OutlinedTextField(
        value = memoryQuery,
        onValueChange = { memoryQuery = it },
        label = { Text(strings.searchMemoryHint) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp),
      )
    }

    if (filteredMemories.isEmpty()) {
      item {
        GlassCard(reducedMotion = settings.reducedMotion, shape = MaterialTheme.shapes.medium) {
          Text(
            text = strings.noMilestonesYet,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(filteredMemories, key = { "mem_${it.id}" }) { mem ->
        GlassCard(reducedMotion = settings.reducedMotion, shape = MaterialTheme.shapes.medium) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(40.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(iconForSpecies(mem.species), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
              }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(mem.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(
                text = listOfNotNull(
                  SolarHijriCalendar.formatDate(mem.dateEpochDay, settings.calendarSystem, settings.language),
                  mem.goalTitle,
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
              )
              if (mem.note.isNotBlank()) {
                Text(mem.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatKpiCard(
  label: String,
  value: String,
  sub: String,
  deltaPositive: Boolean,
  reducedMotion: Boolean,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalLifeGardenTokens.current
  GlassCard(
    elevated = true,
    reducedMotion = reducedMotion,
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, maxLines = 1)
      Text(
        text = sub,
        style = MaterialTheme.typography.labelSmall,
        color = if (deltaPositive) tokens.status.completed else tokens.status.postponed,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
