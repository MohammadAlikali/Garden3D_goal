package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.calendar.SolarHijriCalendar
import com.example.core.ProgressEngine
import com.example.database.*
import com.example.localization.AppStrings
import com.example.localization.LocalAppStrings
import com.example.models.*
import com.example.ui.glass.GlassChartContainer
import com.example.ui.theme.LocalLifeGardenTokens
import kotlin.math.*

enum class StatsDateRange(val days: Int?) {
  RANGE_7D(7),
  RANGE_30D(30),
  RANGE_90D(90),
  RANGE_ALL(null);

  fun label(strings: AppStrings, language: AppLanguage): String = when (this) {
    RANGE_7D -> "${SolarHijriCalendar.formatNumber(7, language)}d"
    RANGE_30D -> "${SolarHijriCalendar.formatNumber(30, language)}d"
    RANGE_90D -> "${SolarHijriCalendar.formatNumber(90, language)}d"
    RANGE_ALL -> strings.rangeAllLabel
  }
}

data class GoalCompletionBreakdown(
  val completedGoals: Int,
  val inProgressGoals: Int,
  val seedGoals: Int,
  val totalGoals: Int,
  val averageProgressPercent: Float,
)

data class DailyTaskSeriesPoint(
  val startEpochDay: Long,
  val endEpochDay: Long,
  val completedCount: Int,
  val eligibleCount: Int,
  val completionRatePercent: Float,
  val focusMinutes: Int,
)

data class HabitActivitySeriesItem(
  val habitId: Long,
  val label: String,
  val completedCount: Int,
  val restCount: Int,
  val consistencyPercent: Float,
)

data class ActivityHeatmapCell(
  val epochDay: Long,
  val activityScore: Int,
  val completedTasks: Int,
  val habitCompletions: Int,
  val restDays: Int,
  val focusMinutes: Int,
  val intensityLevel: Int,
)

data class PeriodComparisonSummary(
  val currentCompletionRate: Float,
  val previousCompletionRate: Float,
  val rateDelta: Float,
  val currentCompletedTasks: Int,
  val previousCompletedTasks: Int,
  val currentFocusMinutes: Int,
  val previousFocusMinutes: Int,
  val currentHabitCompletions: Int,
  val previousHabitCompletions: Int,
)

object StatsChartDataBuilder {

  fun buildGoalCompletionBreakdown(
    goals: List<GoalEntity>,
    goalProgressMap: Map<Long, GoalProgressResult>,
  ): GoalCompletionBreakdown {
    val active = goals.filter { !it.isArchived }
    if (active.isEmpty()) {
      return GoalCompletionBreakdown(0, 0, 0, 0, 0f)
    }
    var completed = 0
    var growing = 0
    var seeds = 0
    var sum = 0.0
    for (g in active) {
      val pct = goalProgressMap[g.id]?.progressPercent
        ?: if (g.isCompleted) 100f else if (g.isManualProgress) g.manualProgressPercent else 0f
      sum += pct.coerceIn(0f, 100f)
      when {
        g.isCompleted || pct >= 100f -> completed++
        pct > 0f -> growing++
        else -> seeds++
      }
    }
    return GoalCompletionBreakdown(
      completedGoals = completed,
      inProgressGoals = growing,
      seedGoals = seeds,
      totalGoals = active.size,
      averageProgressPercent = (sum / active.size).toFloat().coerceIn(0f, 100f),
    )
  }

  fun buildDailyTrendSeries(
    tasks: List<TaskEntity>,
    focusSessions: List<FocusSessionEntity>,
    todayEpochDay: Long,
    range: StatsDateRange,
  ): List<DailyTaskSeriesPoint> {
    val window = resolveWindow(tasks, emptyList(), focusSessions, todayEpochDay, range)
    val totalDays = (window.second - window.first + 1L).coerceAtLeast(1L)
    val bucketSize = when (range) {
      StatsDateRange.RANGE_7D -> 1L
      StatsDateRange.RANGE_30D -> 3L
      StatsDateRange.RANGE_90D -> 9L
      StatsDateRange.RANGE_ALL -> max(1L, (totalDays + 9L) / 10L)
    }
    val out = mutableListOf<DailyTaskSeriesPoint>()
    var cursor = window.first
    while (cursor <= window.second) {
      val bucketEnd = min(cursor + bucketSize - 1L, window.second)
      val stats = ProgressEngine.computePeriodStats(tasks, focusSessions, cursor, bucketEnd, todayEpochDay)
      out.add(
        DailyTaskSeriesPoint(
          startEpochDay = cursor,
          endEpochDay = bucketEnd,
          completedCount = stats.completedTasks,
          eligibleCount = stats.eligibleTasks,
          completionRatePercent = stats.completionRatePercent,
          focusMinutes = stats.focusMinutes,
        ),
      )
      cursor = bucketEnd + 1L
    }
    return out
  }

  fun buildHabitActivitySeries(
    habits: List<HabitEntity>,
    habitLogs: List<HabitLogEntity>,
    todayEpochDay: Long,
    range: StatsDateRange,
  ): List<HabitActivitySeriesItem> {
    val activeHabits = habits.filter { !it.isArchived }
    if (activeHabits.isEmpty()) return emptyList()
    val startDay = when (val days = range.days) {
      null -> {
        val earliest = habitLogs.minOfOrNull { it.dateEpochDay } ?: (todayEpochDay - 29L)
        min(earliest, todayEpochDay)
      }
      else -> todayEpochDay - (days - 1L)
    }
    val spanDays = (todayEpochDay - startDay + 1L).coerceAtLeast(1L).toInt()
    return activeHabits.take(8).map { habit ->
      val logsInWindow = habitLogs.filter {
        it.habitId == habit.id && it.dateEpochDay in startDay..todayEpochDay
      }
      val completedDays = logsInWindow.count {
        it.completed || it.status == HabitLogStatus.COMPLETED
      }
      val restDays = logsInWindow.count {
        !it.completed && it.status == HabitLogStatus.REST_DAY
      }
      val activeDenom = (spanDays - restDays).coerceAtLeast(1)
      val consistency = (completedDays.toFloat() / activeDenom.toFloat() * 100f).coerceIn(0f, 100f)
      HabitActivitySeriesItem(
        habitId = habit.id,
        label = habit.title,
        completedCount = completedDays,
        restCount = restDays,
        consistencyPercent = consistency,
      )
    }
  }

  fun buildActivityHeatmap(
    tasks: List<TaskEntity>,
    habitLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    todayEpochDay: Long,
    weeks: Int = 12,
  ): List<ActivityHeatmapCell> {
    val totalDays = (weeks * 7).coerceAtLeast(7)
    val startDay = todayEpochDay - (totalDays - 1L)

    val completedByDay = hashMapOf<Long, Int>()
    for (task in tasks) {
      if (task.status == TaskStatus.COMPLETED) {
        val day = task.completedAtMillis?.let { SolarHijriCalendar.epochDayFromMillis(it) } ?: task.dateEpochDay
        if (day in startDay..todayEpochDay) {
          completedByDay[day] = (completedByDay[day] ?: 0) + 1
        }
      }
    }

    val habitsCompletedByDay = hashMapOf<Long, Int>()
    val habitsRestByDay = hashMapOf<Long, Int>()
    for (log in habitLogs) {
      if (log.dateEpochDay in startDay..todayEpochDay) {
        if (log.completed || log.status == HabitLogStatus.COMPLETED) {
          habitsCompletedByDay[log.dateEpochDay] = (habitsCompletedByDay[log.dateEpochDay] ?: 0) + 1
        } else if (log.status == HabitLogStatus.REST_DAY) {
          habitsRestByDay[log.dateEpochDay] = (habitsRestByDay[log.dateEpochDay] ?: 0) + 1
        }
      }
    }

    val focusSecondsByDay = hashMapOf<Long, Int>()
    for (session in focusSessions) {
      if (session.dateEpochDay in startDay..todayEpochDay) {
        focusSecondsByDay[session.dateEpochDay] = (focusSecondsByDay[session.dateEpochDay] ?: 0) + session.actualSeconds
      }
    }

    return (0 until totalDays).map { offset ->
      val day = startDay + offset
      val tCount = completedByDay[day] ?: 0
      val hCount = habitsCompletedByDay[day] ?: 0
      val rCount = habitsRestByDay[day] ?: 0
      val fMins = (focusSecondsByDay[day] ?: 0) / 60
      val score = tCount + hCount + (fMins / 15)
      val level = when {
        score <= 0 -> 0
        score == 1 -> 1
        score <= 3 -> 2
        score <= 5 -> 3
        else -> 4
      }
      ActivityHeatmapCell(
        epochDay = day,
        activityScore = score,
        completedTasks = tCount,
        habitCompletions = hCount,
        restDays = rCount,
        focusMinutes = fMins,
        intensityLevel = level,
      )
    }
  }

  fun buildPeriodComparison(
    tasks: List<TaskEntity>,
    habitLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    todayEpochDay: Long,
    range: StatsDateRange,
  ): PeriodComparisonSummary {
    val span = (range.days ?: 30).toLong()
    val curStart = todayEpochDay - (span - 1L)
    val prevEnd = curStart - 1L
    val prevStart = prevEnd - (span - 1L)

    val curStats = ProgressEngine.computePeriodStats(tasks, focusSessions, curStart, todayEpochDay, todayEpochDay)
    val prevStats = ProgressEngine.computePeriodStats(tasks, focusSessions, prevStart, prevEnd, todayEpochDay)

    val curHabits = habitLogs.count {
      it.dateEpochDay in curStart..todayEpochDay && (it.completed || it.status == HabitLogStatus.COMPLETED)
    }
    val prevHabits = habitLogs.count {
      it.dateEpochDay in prevStart..prevEnd && (it.completed || it.status == HabitLogStatus.COMPLETED)
    }

    return PeriodComparisonSummary(
      currentCompletionRate = curStats.completionRatePercent,
      previousCompletionRate = prevStats.completionRatePercent,
      rateDelta = curStats.completionRatePercent - prevStats.completionRatePercent,
      currentCompletedTasks = curStats.completedTasks,
      previousCompletedTasks = prevStats.completedTasks,
      currentFocusMinutes = curStats.focusMinutes,
      previousFocusMinutes = prevStats.focusMinutes,
      currentHabitCompletions = curHabits,
      previousHabitCompletions = prevHabits,
    )
  }

  private fun resolveWindow(
    tasks: List<TaskEntity>,
    habitLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    todayEpochDay: Long,
    range: StatsDateRange,
  ): Pair<Long, Long> {
    val days = range.days
    if (days != null) {
      return (todayEpochDay - (days - 1L)) to todayEpochDay
    }
    val candidates = buildList {
      tasks.minOfOrNull { it.dateEpochDay }?.let { add(it) }
      habitLogs.minOfOrNull { it.dateEpochDay }?.let { add(it) }
      focusSessions.minOfOrNull { it.dateEpochDay }?.let { add(it) }
    }
    val earliest = candidates.minOrNull() ?: (todayEpochDay - 29L)
    val cappedEarliest = max(earliest, todayEpochDay - 365L)
    return min(cappedEarliest, todayEpochDay - 6L) to todayEpochDay
  }
}

@Composable
fun GoalCompletionDonutChart(
  breakdown: GoalCompletionBreakdown,
  language: AppLanguage,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalLifeGardenTokens.current
  val slices = remember(breakdown, strings, tokens) {
    listOf(
      Triple(strings.goalsCompletedSlice, breakdown.completedGoals, tokens.charts.seriesPrimary to Icons.Rounded.CheckCircle),
      Triple(strings.goalsGrowingSlice, breakdown.inProgressGoals, tokens.charts.seriesSecondary to Icons.AutoMirrored.Rounded.TrendingUp),
      Triple(strings.goalsSeedSlice, breakdown.seedGoals, tokens.charts.seriesTertiary to Icons.Rounded.Spa),
    )
  }
  var selectedIndex by remember { mutableStateOf<Int?>(null) }

  GlassChartContainer(
    title = strings.goalCompletionStats,
    subtitle = "${SolarHijriCalendar.formatNumber(breakdown.totalGoals, language)} ${strings.activeGoals} • ${strings.tapChartHint}",
    explanation = strings.progressLabel + ": " + SolarHijriCalendar.formatPercent(breakdown.averageProgressPercent, language),
    modifier = modifier.testTag("goal_donut_chart"),
  ) {
    if (breakdown.totalGoals == 0) {
      ChartEmptyState(strings.chartNoDataTip)
    } else {
      val nonZeroRanges = remember(breakdown) {
        val total = breakdown.totalGoals.toFloat().coerceAtLeast(1f)
        var accAngle = 0f
        slices.mapIndexed { idx, (_, count, _) ->
          val sweep = (count / total) * 360f
          val start = accAngle
          accAngle += sweep
          Triple(idx, start, sweep)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier.size(144.dp),
          contentAlignment = Alignment.Center,
        ) {
          val trackColor = tokens.charts.gridLine
          Canvas(
            modifier = Modifier
              .fillMaxSize()
              .semantics {
                contentDescription = "${strings.goalCompletionStats}: ${SolarHijriCalendar.formatPercent(breakdown.averageProgressPercent, language)}"
              }
              .pointerInput(nonZeroRanges) {
                detectTapGestures { offset ->
                  val cx = size.width * 0.5f
                  val cy = size.height * 0.5f
                  val dx = offset.x - cx
                  val dy = offset.y - cy
                  val dist = hypot(dx, dy)
                  val maxR = min(cx, cy)
                  if (dist in (maxR * 0.35f)..maxR) {
                    var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                    if (deg < 0f) deg += 360f
                    val hit = nonZeroRanges.firstOrNull { (_, start, sweep) ->
                      sweep > 0f && deg >= start && deg <= start + sweep
                    }?.first
                    selectedIndex = if (selectedIndex == hit) null else hit
                  } else {
                    selectedIndex = null
                  }
                }
              },
          ) {
            val diameter = min(size.width, size.height) - 20f
            val topLeft = Offset((size.width - diameter) * 0.5f, (size.height - diameter) * 0.5f)
            val arcSize = Size(diameter, diameter)

            drawArc(
              color = trackColor,
              startAngle = 0f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = 22f),
            )

            nonZeroRanges.forEach { (idx, start, sweep) ->
              if (sweep > 0.5f) {
                val color = slices[idx].third.first
                val isSelected = selectedIndex == idx
                val strokeWidth = if (isSelected) 28f else 22f
                val gap = if (nonZeroRanges.count { it.third > 0.5f } > 1) 3f else 0f
                drawArc(
                  color = color,
                  startAngle = -90f + start + gap * 0.5f,
                  sweepAngle = (sweep - gap).coerceAtLeast(1f),
                  useCenter = false,
                  topLeft = topLeft,
                  size = arcSize,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
              }
            }
          }

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val activeSlice = selectedIndex?.let { slices.getOrNull(it) }
            if (activeSlice != null) {
              Text(
                text = SolarHijriCalendar.formatNumber(activeSlice.second, language),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = activeSlice.third.first,
              )
              Text(
                text = activeSlice.first,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            } else {
              Text(
                text = SolarHijriCalendar.formatPercent(breakdown.averageProgressPercent, language),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = strings.progressLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          slices.forEachIndexed { idx, (label, count, colorAndIcon) ->
            val (color, icon) = colorAndIcon
            val isSelected = selectedIndex == idx
            val pct = if (breakdown.totalGoals > 0) (count * 100f / breakdown.totalGoals) else 0f
            Surface(
              onClick = { selectedIndex = if (selectedIndex == idx) null else idx },
              shape = MaterialTheme.shapes.small,
              color = if (isSelected) color.copy(alpha = 0.16f) else Color.Transparent,
              border = if (isSelected) BorderStroke(1.dp, color) else null,
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                  text = "${SolarHijriCalendar.formatNumber(count, language)} (${SolarHijriCalendar.formatPercent(pct, language)})",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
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
fun CompletionRateLineChart(
  points: List<DailyTaskSeriesPoint>,
  calendarSystem: CalendarSystem,
  language: AppLanguage,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalLifeGardenTokens.current
  val hasAnyData = remember(points) { points.any { it.eligibleCount > 0 || it.completedCount > 0 || it.focusMinutes > 0 } }
  var selectedIndex by remember(points) { mutableStateOf<Int?>(null) }

  GlassChartContainer(
    title = strings.weeklyTrendChart,
    subtitle = "0% – 100% • ${strings.tapChartHint}",
    explanation = strings.dailyCompletionChart,
    modifier = modifier.testTag("weekly_trend_line_chart"),
  ) {
    if (!hasAnyData || points.isEmpty()) {
      ChartEmptyState(strings.chartNoDataTip)
    } else {
      val lineColor = tokens.charts.seriesPrimary
      val focusAccent = tokens.charts.seriesSecondary
      val gridColor = tokens.charts.gridLine

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.height(140.dp).padding(end = 8.dp),
          verticalArrangement = Arrangement.SpaceBetween,
          horizontalAlignment = Alignment.End,
        ) {
          Text(SolarHijriCalendar.formatPercent(100f, language), style = MaterialTheme.typography.labelSmall, color = tokens.charts.axisLabel)
          Text(SolarHijriCalendar.formatPercent(50f, language), style = MaterialTheme.typography.labelSmall, color = tokens.charts.axisLabel)
          Text(SolarHijriCalendar.formatPercent(0f, language), style = MaterialTheme.typography.labelSmall, color = tokens.charts.axisLabel)
        }

        Canvas(
          modifier = Modifier
            .weight(1f)
            .height(140.dp)
            .semantics {
              contentDescription = "${strings.weeklyTrendChart}: ${points.size} intervals"
            }
            .pointerInput(points) {
              detectTapGestures { tap ->
                val padX = 16f
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val step = if (points.size > 1) usableW / (points.size - 1) else usableW
                val idx = if (points.size <= 1) 0 else ((tap.x - padX) / step).roundToInt().coerceIn(0, points.lastIndex)
                selectedIndex = if (selectedIndex == idx) null else idx
              }
            },
        ) {
          val padX = 16f
          val padY = 14f
          val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
          val usableH = (size.height - padY * 2f).coerceAtLeast(1f)

          // Grid lines (0%, 50%, 100%)
          val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
          listOf(0f, 0.5f, 1f).forEach { frac ->
            val y = padY + usableH * frac
            drawLine(
              color = gridColor,
              start = Offset(padX, y),
              end = Offset(size.width - padX, y),
              strokeWidth = 1.5f,
              pathEffect = dash,
            )
          }

          val coords = points.mapIndexed { idx, pt ->
            val x = if (points.size > 1) padX + (idx.toFloat() / (points.size - 1)) * usableW else padX + usableW * 0.5f
            val y = padY + usableH * (1f - (pt.completionRatePercent.coerceIn(0f, 100f) / 100f))
            Offset(x, y)
          }

          if (coords.size >= 2) {
            val areaPath = Path().apply {
              moveTo(coords.first().x, padY + usableH)
              coords.forEach { lineTo(it.x, it.y) }
              lineTo(coords.last().x, padY + usableH)
              close()
            }
            drawPath(
              path = areaPath,
              brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f)),
                startY = padY,
                endY = padY + usableH,
              ),
            )

            val linePath = Path().apply {
              moveTo(coords.first().x, coords.first().y)
              for (i in 1 until coords.size) lineTo(coords[i].x, coords[i].y)
            }
            drawPath(
              path = linePath,
              color = lineColor,
              style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
          }

          coords.forEachIndexed { idx, center ->
            val isSel = selectedIndex == idx
            if (isSel) {
              drawLine(
                color = focusAccent.copy(alpha = 0.55f),
                start = Offset(center.x, padY),
                end = Offset(center.x, padY + usableH),
                strokeWidth = 2f,
              )
              drawCircle(color = focusAccent.copy(alpha = 0.30f), radius = 16f, center = center)
            }
            drawCircle(color = if (isSel) focusAccent else lineColor, radius = if (isSel) 9f else 6f, center = center)
          }
        }
      }

      // X-Axis Labels
      Row(
        modifier = Modifier.fillMaxWidth().padding(start = 40.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        val first = points.first()
        val mid = points[points.size / 2]
        val last = points.last()
        Text(
          SolarHijriCalendar.formatDate(first.startEpochDay, calendarSystem, language),
          style = MaterialTheme.typography.labelSmall,
          color = tokens.charts.axisLabel,
          maxLines = 1,
        )
        if (points.size > 2) {
          Text(
            SolarHijriCalendar.formatDate(mid.endEpochDay, calendarSystem, language),
            style = MaterialTheme.typography.labelSmall,
            color = tokens.charts.axisLabel,
            maxLines = 1,
          )
        }
        Text(
          SolarHijriCalendar.formatDate(last.endEpochDay, calendarSystem, language),
          style = MaterialTheme.typography.labelSmall,
          color = tokens.charts.axisLabel,
          maxLines = 1,
        )
      }

      selectedIndex?.let { idx ->
        val pt = points[idx]
        val dateText = if (pt.startEpochDay == pt.endEpochDay) {
          SolarHijriCalendar.formatDate(pt.startEpochDay, calendarSystem, language)
        } else {
          "${SolarHijriCalendar.formatDate(pt.startEpochDay, calendarSystem, language)} – ${SolarHijriCalendar.formatDate(pt.endEpochDay, calendarSystem, language)}"
        }
        ChartInspectorBanner(
          title = dateText,
          detail = "${SolarHijriCalendar.formatPercent(pt.completionRatePercent, language)} • " +
            "${SolarHijriCalendar.formatNumber(pt.completedCount, language)}/${SolarHijriCalendar.formatNumber(pt.eligibleCount, language)} ${strings.completedTasksLabel} • " +
            "${SolarHijriCalendar.formatNumber(pt.focusMinutes, language)} ${strings.minutesUnit}",
        )
      }
    }
  }
}

@Composable
fun HabitActivityBarChart(
  items: List<HabitActivitySeriesItem>,
  language: AppLanguage,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalLifeGardenTokens.current
  var selectedIndex by remember(items) { mutableStateOf<Int?>(null) }
  val palette = listOf(
    tokens.charts.seriesPrimary,
    tokens.charts.seriesSecondary,
    tokens.charts.seriesTertiary,
    tokens.charts.seriesQuaternary,
  )

  GlassChartContainer(
    title = strings.habitConsistencyBarTitle,
    subtitle = "0% – 100% • ${strings.tapChartHint}",
    explanation = strings.gentleConsistencyNote,
    modifier = modifier.testTag("habit_activity_bar_chart"),
  ) {
    if (items.isEmpty()) {
      ChartEmptyState(strings.chartNoDataTip)
    } else {
      val gridColor = tokens.charts.gridLine
      val restColor = tokens.status.restDay
      Canvas(
        modifier = Modifier
          .fillMaxWidth()
          .height(146.dp)
          .semantics {
            contentDescription = "${strings.habitConsistencyBarTitle}: ${items.size} habits"
          }
          .pointerInput(items) {
            detectTapGestures { tap ->
              val slotW = size.width / items.size.coerceAtLeast(1)
              val idx = (tap.x / slotW).toInt().coerceIn(0, items.lastIndex)
              selectedIndex = if (selectedIndex == idx) null else idx
            }
          },
      ) {
        val barSlot = size.width / items.size
        val barW = min(barSlot * 0.56f, 54f)
        val topPad = 10f
        val bottomPad = 6f
        val maxBarH = (size.height - topPad - bottomPad).coerceAtLeast(10f)

        listOf(0f, 0.5f, 1f).forEach { f ->
          val y = topPad + maxBarH * f
          drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
        }

        items.forEachIndexed { idx, item ->
          val x = idx * barSlot + (barSlot - barW) * 0.5f
          val barColor = palette[idx % palette.size]
          val isSelected = selectedIndex == idx
          val frac = (item.consistencyPercent / 100f).coerceIn(0f, 1f)
          val fillH = (maxBarH * frac).coerceAtLeast(if (item.completedCount > 0) 10f else 4f)
          val topY = topPad + maxBarH - fillH

          // Background slot track
          drawRoundRect(
            color = gridColor.copy(alpha = 0.45f),
            topLeft = Offset(x, topPad),
            size = Size(barW, maxBarH),
            cornerRadius = CornerRadius(10f, 10f),
          )

          // Bar body
          drawRoundRect(
            color = if (item.completedCount > 0) barColor else gridColor,
            topLeft = Offset(x, topY),
            size = Size(barW, fillH),
            cornerRadius = CornerRadius(10f, 10f),
          )

          // Non-color pattern overlay for accessibility
          if (item.completedCount > 0) {
            drawNonColorBarPattern(
              patternType = idx % 4,
              left = x,
              top = topY,
              width = barW,
              height = fillH,
              inkColor = Color.White.copy(alpha = 0.38f),
            )
          }

          // Planned rest day top cap indicator
          if (item.restCount > 0) {
            drawCircle(
              color = restColor,
              radius = 5f,
              center = Offset(x + barW * 0.5f, (topY - 7f).coerceAtLeast(5f)),
            )
          }

          if (isSelected) {
            drawRoundRect(
              color = tokens.garden2d.selectionHalo,
              topLeft = Offset(x - 3f, topPad - 2f),
              size = Size(barW + 6f, maxBarH + 4f),
              cornerRadius = CornerRadius(12f, 12f),
              style = Stroke(width = 3f),
            )
          }
        }
      }

      // Bar labels
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
      ) {
        items.forEachIndexed { idx, item ->
          Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selectedIndex == idx) MaterialTheme.colorScheme.primary else tokens.charts.axisLabel,
            fontWeight = if (selectedIndex == idx) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 2.dp),
          )
        }
      }

      selectedIndex?.let { idx ->
        val item = items[idx]
        ChartInspectorBanner(
          title = item.label,
          detail = "${SolarHijriCalendar.formatPercent(item.consistencyPercent, language)} • " +
            "${SolarHijriCalendar.formatNumber(item.completedCount, language)} ${strings.legendCompleted} • " +
            "${SolarHijriCalendar.formatNumber(item.restCount, language)} ${strings.restDayLabel}",
        )
      }
    }
  }
}

private fun DrawScope.drawNonColorBarPattern(
  patternType: Int,
  left: Float,
  top: Float,
  width: Float,
  height: Float,
  inkColor: Color,
) {
  val step = 12f
  when (patternType) {
    0 -> Unit // solid
    1 -> {
      // Diagonal stripes
      var y = top + 6f
      while (y < top + height - 4f) {
        val xEnd = min(left + width - 3f, left + width * 0.9f)
        val yEnd = max(top + 3f, y - (xEnd - left) * 0.45f)
        drawLine(inkColor, Offset(left + 3f, y), Offset(xEnd, yEnd), strokeWidth = 2f)
        y += step
      }
    }
    2 -> {
      // Horizontal ribs
      var y = top + 8f
      while (y < top + height - 4f) {
        drawLine(inkColor, Offset(left + 4f, y), Offset(left + width - 4f, y), strokeWidth = 2f)
        y += step
      }
    }
    else -> {
      // Dots grid
      var y = top + 9f
      while (y < top + height - 5f) {
        drawCircle(inkColor, radius = 2.5f, center = Offset(left + width * 0.35f, y))
        drawCircle(inkColor, radius = 2.5f, center = Offset(left + width * 0.68f, y))
        y += step
      }
    }
  }
}

@Composable
fun MultiWeekActivityHeatmap(
  cells: List<ActivityHeatmapCell>,
  calendarSystem: CalendarSystem,
  language: AppLanguage,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalLifeGardenTokens.current
  val weeks = remember(cells) { cells.chunked(7) }
  var selectedCell by remember(cells) { mutableStateOf<ActivityHeatmapCell?>(null) }
  val hasAnyActivity = remember(cells) { cells.any { it.activityScore > 0 || it.restDays > 0 } }

  GlassChartContainer(
    title = strings.habitHeatmapTitle,
    subtitle = "${SolarHijriCalendar.formatNumber(weeks.size, language)}w • ${strings.tapChartHint}",
    explanation = strings.gentleConsistencyNote,
    modifier = modifier.testTag("multi_week_heatmap"),
  ) {
    if (!hasAnyActivity) {
      ChartEmptyState(strings.chartNoDataTip)
    } else {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        weeks.forEach { weekCells ->
          Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            weekCells.forEach { cell ->
              val levelColor = tokens.charts.heatmapLevels[cell.intensityLevel.coerceIn(0, tokens.charts.heatmapLevels.lastIndex)]
              val isSelected = selectedCell?.epochDay == cell.epochDay
              val dateLabel = SolarHijriCalendar.formatDate(cell.epochDay, calendarSystem, language)
              Box(
                modifier = Modifier
                  .size(18.dp)
                  .clip(RoundedCornerShape(4.dp))
                  .background(levelColor)
                  .border(
                    width = if (isSelected) 2.dp else 0.5.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else tokens.glass.borderSubtle,
                    shape = RoundedCornerShape(4.dp),
                  )
                  .semantics {
                    contentDescription = "$dateLabel: ${cell.completedTasks} tasks, ${cell.habitCompletions} habits, ${cell.restDays} rest, ${cell.focusMinutes}m"
                  }
                  .clickable { selectedCell = if (isSelected) null else cell },
                contentAlignment = Alignment.Center,
              ) {
                // Non-color symbol cues for rest days and peak days
                if (cell.restDays > 0) {
                  Box(
                    modifier = Modifier
                      .size(6.dp)
                      .clip(CircleShape)
                      .background(tokens.status.restDay),
                  )
                } else if (cell.intensityLevel >= 3) {
                  Box(
                    modifier = Modifier
                      .size(4.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)),
                  )
                }
              }
            }
          }
        }
      }

      // Legend Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(strings.heatmapLess, style = MaterialTheme.typography.labelSmall, color = tokens.charts.axisLabel)
        Spacer(Modifier.width(6.dp))
        tokens.charts.heatmapLevels.forEach { color ->
          Box(
            modifier = Modifier
              .padding(horizontal = 2.dp)
              .size(12.dp)
              .clip(RoundedCornerShape(3.dp))
              .background(color),
          )
        }
        Spacer(Modifier.width(6.dp))
        Text(strings.heatmapMore, style = MaterialTheme.typography.labelSmall, color = tokens.charts.axisLabel)
      }

      selectedCell?.let { cell ->
        ChartInspectorBanner(
          title = SolarHijriCalendar.formatDate(cell.epochDay, calendarSystem, language),
          detail = "${SolarHijriCalendar.formatNumber(cell.completedTasks, language)} ${strings.completedTasksLabel} • " +
            "${SolarHijriCalendar.formatNumber(cell.habitCompletions, language)} ${strings.navHabits} • " +
            "${SolarHijriCalendar.formatNumber(cell.restDays, language)} ${strings.restDayLabel} • " +
            "${SolarHijriCalendar.formatNumber(cell.focusMinutes, language)} ${strings.minutesUnit}",
        )
      }
    }
  }
}

@Composable
private fun ChartEmptyState(message: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(Icons.Rounded.QueryStats, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(
      text = message,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun ChartInspectorBanner(
  title: String,
  detail: String,
) {
  val tokens = LocalLifeGardenTokens.current
  Surface(
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, tokens.glass.borderSubtle),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
  }
}
