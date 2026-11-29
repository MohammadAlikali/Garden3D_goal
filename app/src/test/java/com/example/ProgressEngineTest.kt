package com.example

import com.example.calendar.SolarHijriCalendar
import com.example.calendar.SolarHijriDate
import com.example.core.ProgressEngine
import com.example.database.GoalEntity
import com.example.database.HabitEntity
import com.example.database.HabitLogEntity
import com.example.database.MilestoneEntity
import com.example.database.TaskEntity
import com.example.models.GrowthStage
import com.example.models.HabitLogStatus
import com.example.models.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ProgressEngineTest {

  private val today = 20000L

  @Test
  fun `weighted tasks exclude cancelled and never count future tasks as overdue`() {
    val goal = GoalEntity(id = 1, title = "Learn Dari", startDateEpochDay = today - 5)
    val tasks = listOf(
      TaskEntity(id = 1, title = "T1", dateEpochDay = today, status = TaskStatus.COMPLETED, goalId = 1, weight = 3f),
      TaskEntity(id = 2, title = "T2", dateEpochDay = today + 2, status = TaskStatus.NOT_STARTED, goalId = 1, weight = 1f),
      TaskEntity(id = 3, title = "T3", dateEpochDay = today - 1, status = TaskStatus.NOT_STARTED, goalId = 1, weight = 0f),
      TaskEntity(id = 4, title = "T4 Cancelled", dateEpochDay = today, status = TaskStatus.CANCELLED, goalId = 1, weight = 10f),
    )

    val result = ProgressEngine.computeGoalProgress(goal, listOf(goal), emptyList(), tasks, today)
    // T3 weight coerced to 0.01f min? Wait: T1=3, T2=1, T3=0.01 -> ~74.8%
    // Let's use explicit weights 3, 1 for deterministic 75%:
    val cleanTasks = tasks.filter { it.id != 3L }
    val cleanRes = ProgressEngine.computeGoalProgress(goal, listOf(goal), emptyList(), cleanTasks, today)
    assertEquals(75f, cleanRes.progressPercent, 0.01f)
    assertEquals(GrowthStage.DEVELOPING_TREE, cleanRes.growthStage)
    assertEquals(1, cleanRes.cancelledTasksCount)
    assertEquals(2, cleanRes.eligibleTasksCount)
    assertEquals(0, cleanRes.overdueTasksCount) // Future task T2 is NOT overdue

    // Verify overdue count when past task exists
    assertEquals(1, result.overdueTasksCount)
  }

  @Test
  fun `parent child hierarchy never double counts tasks`() {
    val parent = GoalEntity(id = 1, title = "Yearly Vision", startDateEpochDay = today)
    val child = GoalEntity(id = 2, title = "Monthly Milestone", parentGoalId = 1, startDateEpochDay = today)
    val tasks = listOf(
      TaskEntity(id = 10, title = "Done", dateEpochDay = today, status = TaskStatus.COMPLETED, goalId = 2, weight = 2f),
      TaskEntity(id = 11, title = "Todo", dateEpochDay = today, status = TaskStatus.NOT_STARTED, goalId = 2, weight = 2f),
    )
    val res = ProgressEngine.computeGoalProgress(parent, listOf(parent, child), emptyList(), tasks, today)
    assertEquals(50f, res.progressPercent, 0.01f)
    assertEquals(2, res.eligibleTasksCount)
    assertEquals(GrowthStage.SAPLING, res.growthStage)
  }

  @Test
  fun `weighted milestones compute exact progress and growth stage`() {
    val goal = GoalEntity(id = 1, title = "Read Book", startDateEpochDay = today)
    val milestones = listOf(
      MilestoneEntity(id = 1, goalId = 1, title = "Part 1", weight = 20f, isCompleted = true),
      MilestoneEntity(id = 2, goalId = 1, title = "Part 2", weight = 30f, isCompleted = true),
      MilestoneEntity(id = 3, goalId = 1, title = "Part 3", weight = 50f, isCompleted = false),
    )
    val res = ProgressEngine.computeGoalProgress(goal, listOf(goal), milestones, emptyList(), today)
    assertEquals(50f, res.progressPercent, 0.01f)
    assertEquals("Part 3", res.nextMilestoneTitle)
  }

  @Test
  fun `solar hijri calendar round trip matches nowruz`() {
    val nowruzGregorian = LocalDate.of(2026, 3, 21)
    val sh = SolarHijriCalendar.gregorianToSolarHijri(nowruzGregorian)
    assertEquals(SolarHijriDate(1405, 1, 1), sh)
    val back = SolarHijriCalendar.solarHijriToGregorian(1405, 1, 1)
    assertEquals(nowruzGregorian, back)
  }

  @Test
  fun `habit rest day preserves streak and postponed tasks are never overdue`() {
    val habit = HabitEntity(id = 1L, title = "Evening Walk")
    val logs = listOf(
      HabitLogEntity(id = 1L, habitId = 1L, dateEpochDay = today, status = HabitLogStatus.COMPLETED, completed = true),
      HabitLogEntity(id = 2L, habitId = 1L, dateEpochDay = today - 1, status = HabitLogStatus.REST_DAY, completed = false),
      HabitLogEntity(id = 3L, habitId = 1L, dateEpochDay = today - 2, status = HabitLogStatus.COMPLETED, completed = true),
    )
    val hStats = ProgressEngine.computeHabitStats(habit, logs, today)
    assertEquals(2, hStats.currentStreak)
    assertEquals(1, hStats.restDaysLast30Days)
    assertTrue(hStats.consistencyPercent30d > 6.5f) // 2 / 29 > 6.8%

    val pastPostponed = TaskEntity(id = 1L, title = "Postponed", dateEpochDay = today - 2, status = TaskStatus.POSTPONED)
    val periodStats = ProgressEngine.computePeriodStats(listOf(pastPostponed), emptyList(), today - 5, today, today)
    assertEquals(0, periodStats.overdueTasks)
  }
}
