package com.example

import com.example.database.*
import com.example.models.*
import com.example.ui.screens.StatsChartDataBuilder
import com.example.ui.screens.StatsDateRange
import org.junit.Assert.*
import org.junit.Test

class StatsChartDataBuilderTest {

  private val today = 20_000L

  @Test
  fun `goal completion breakdown categorizes completed growing and seed goals accurately`() {
    val gDone = GoalEntity(id = 1L, title = "Done", isCompleted = true, startDateEpochDay = today)
    val gGrow = GoalEntity(id = 2L, title = "Growing", startDateEpochDay = today)
    val gSeed = GoalEntity(id = 3L, title = "Seed", startDateEpochDay = today)
    val gArch = GoalEntity(id = 4L, title = "Archived", isArchived = true, startDateEpochDay = today)

    val progress = mapOf(
      1L to GoalProgressResult(1L, 100f, GrowthStage.FLOWERING_TREE, false, 1, 1, 1, 0, 0, 0, 0, null, false),
      2L to GoalProgressResult(2L, 50f, GrowthStage.SAPLING, false, 1, 2, 2, 0, 0, 0, 0, null, false),
      3L to GoalProgressResult(3L, 0f, GrowthStage.SEED, false, 0, 1, 1, 0, 0, 0, 0, null, false),
      4L to GoalProgressResult(4L, 100f, GrowthStage.FLOWERING_TREE, false, 1, 1, 1, 0, 0, 0, 0, null, false),
    )

    val breakdown = StatsChartDataBuilder.buildGoalCompletionBreakdown(
      listOf(gDone, gGrow, gSeed, gArch),
      progress,
    )

    assertEquals(3, breakdown.totalGoals)
    assertEquals(1, breakdown.completedGoals)
    assertEquals(1, breakdown.inProgressGoals)
    assertEquals(1, breakdown.seedGoals)
    assertEquals(50f, breakdown.averageProgressPercent, 0.1f)
  }

  @Test
  fun `daily trend series and period comparison aggregate real tasks and focus sessions`() {
    val tasks = listOf(
      TaskEntity(id = 1L, title = "Cur 1", dateEpochDay = today, status = TaskStatus.COMPLETED),
      TaskEntity(id = 2L, title = "Cur 2", dateEpochDay = today - 1, status = TaskStatus.NOT_STARTED),
      TaskEntity(id = 3L, title = "Prev 1", dateEpochDay = today - 8, status = TaskStatus.COMPLETED),
      TaskEntity(id = 4L, title = "Prev 2", dateEpochDay = today - 9, status = TaskStatus.COMPLETED),
    )
    val focus = listOf(
      FocusSessionEntity(id = 1L, dateEpochDay = today, plannedMinutes = 25, actualSeconds = 1500, completed = true, startedAtMillis = 1_000_000L),
      FocusSessionEntity(id = 2L, dateEpochDay = today - 8, plannedMinutes = 15, actualSeconds = 600, completed = true, startedAtMillis = 900_000L),
    )
    val habitLogs = listOf(
      HabitLogEntity(id = 1L, habitId = 10L, dateEpochDay = today, status = HabitLogStatus.COMPLETED, completed = true),
      HabitLogEntity(id = 2L, habitId = 10L, dateEpochDay = today - 1, status = HabitLogStatus.REST_DAY, completed = false),
    )

    val trend7d = StatsChartDataBuilder.buildDailyTrendSeries(tasks, focus, today, StatsDateRange.RANGE_7D)
    assertEquals(7, trend7d.size)
    assertEquals(1, trend7d.last().completedCount)
    assertEquals(25, trend7d.last().focusMinutes)

    val cmp = StatsChartDataBuilder.buildPeriodComparison(tasks, habitLogs, focus, today, StatsDateRange.RANGE_7D)
    assertEquals(1, cmp.currentCompletedTasks)
    assertEquals(2, cmp.previousCompletedTasks)
    assertEquals(50f, cmp.currentCompletionRate, 0.1f)
    assertEquals(100f, cmp.previousCompletionRate, 0.1f)
    assertEquals(-50f, cmp.rateDelta, 0.1f)
    assertEquals(25, cmp.currentFocusMinutes)
    assertEquals(10, cmp.previousFocusMinutes)
    assertEquals(1, cmp.currentHabitCompletions)
  }

  @Test
  fun `activity heatmap reflects tasks habits rest days and focus intensities`() {
    val tasks = listOf(
      TaskEntity(id = 1L, title = "T1", dateEpochDay = today, status = TaskStatus.COMPLETED),
      TaskEntity(id = 2L, title = "T2", dateEpochDay = today, status = TaskStatus.COMPLETED),
    )
    val habitLogs = listOf(
      HabitLogEntity(id = 1L, habitId = 1L, dateEpochDay = today, status = HabitLogStatus.COMPLETED, completed = true),
      HabitLogEntity(id = 2L, habitId = 2L, dateEpochDay = today - 1, status = HabitLogStatus.REST_DAY, completed = false),
    )
    val focus = listOf(
      FocusSessionEntity(id = 1L, dateEpochDay = today, plannedMinutes = 45, actualSeconds = 2700, completed = true, startedAtMillis = 1_000_000L), // +3 from 45/15
    )

    val cells = StatsChartDataBuilder.buildActivityHeatmap(tasks, habitLogs, focus, today, weeks = 12)
    assertEquals(84, cells.size)
    val todayCell = cells.last()
    assertEquals(today, todayCell.epochDay)
    assertEquals(2, todayCell.completedTasks)
    assertEquals(1, todayCell.habitCompletions)
    assertEquals(45, todayCell.focusMinutes)
    assertEquals(4, todayCell.intensityLevel) // score = 2 + 1 + 3 = 6 -> level 4

    val yesterdayCell = cells[cells.size - 2]
    assertEquals(1, yesterdayCell.restDays)
    assertEquals(0, yesterdayCell.intensityLevel)
  }
}
