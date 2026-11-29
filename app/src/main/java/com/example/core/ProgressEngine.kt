package com.example.core

import com.example.database.*
import com.example.models.*
import kotlin.math.roundToInt

/**
 * Deterministic, single-source-of-truth progress and statistics calculator.
 * All progress percentages, growth stages, habit consistency, and time-period stats
 * are strictly derived from persisted Room entities.
 */
object ProgressEngine {

  fun computeGoalProgress(
    goal: GoalEntity,
    allGoals: List<GoalEntity>,
    allMilestones: List<MilestoneEntity>,
    allTasks: List<TaskEntity>,
    todayEpochDay: Long,
  ): GoalProgressResult {
    val directMilestones = allMilestones.filter { it.goalId == goal.id }.sortedBy { it.sortOrder }
    val childGoals = allGoals.filter { it.parentGoalId == goal.id }

    val subtreeTaskMap = linkedMapOf<Long, TaskEntity>()
    val visitedGoalIds = hashSetOf<Long>()
    collectSubtreeTasks(goal.id, allGoals, allTasks, visitedGoalIds, subtreeTaskMap)
    val subtreeTasks = subtreeTaskMap.values.toList()

    val plannedCount = subtreeTasks.size
    val cancelledCount = subtreeTasks.count { it.status == TaskStatus.CANCELLED }
    val eligibleTasks = subtreeTasks.filter { it.status != TaskStatus.CANCELLED }
    val completedTasks = eligibleTasks.filter { it.status == TaskStatus.COMPLETED }
    val overdueTasks = eligibleTasks.filter {
      it.dateEpochDay < todayEpochDay &&
        (it.status == TaskStatus.NOT_STARTED || it.status == TaskStatus.IN_PROGRESS)
    }

    val completedMilestonesCount = directMilestones.count { it.isCompleted }
    val nextMilestone = directMilestones.firstOrNull { !it.isCompleted }?.title

    var derivedFromChildren = false
    val progressPercent: Float = when {
      goal.isCompleted -> 100f
      goal.isManualProgress -> goal.manualProgressPercent.coerceIn(0f, 100f)
      childGoals.isNotEmpty() -> {
        derivedFromChildren = true
        if (eligibleTasks.isNotEmpty()) {
          weightedTaskRatio(eligibleTasks) * 100f
        } else {
          val activeChildren = childGoals.filter { !it.isArchived }.ifEmpty { childGoals }
          val childSum = activeChildren.sumOf { child ->
            computeGoalProgress(child, allGoals, allMilestones, allTasks, todayEpochDay).progressPercent.toDouble()
          }
          (childSum / activeChildren.size).toFloat().coerceIn(0f, 100f)
        }
      }
      directMilestones.isNotEmpty() && eligibleTasks.isNotEmpty() -> {
        val mRatio = weightedMilestoneRatio(directMilestones, eligibleTasks)
        val unlinkedTasks = eligibleTasks.filter { it.milestoneId == null }
        if (unlinkedTasks.isEmpty()) {
          (mRatio * 100f).coerceIn(0f, 100f)
        } else {
          val tRatio = weightedTaskRatio(unlinkedTasks)
          ((mRatio * 0.5f + tRatio * 0.5f) * 100f).coerceIn(0f, 100f)
        }
      }
      directMilestones.isNotEmpty() -> {
        (weightedMilestoneRatio(directMilestones, emptyList()) * 100f).coerceIn(0f, 100f)
      }
      eligibleTasks.isNotEmpty() -> {
        (weightedTaskRatio(eligibleTasks) * 100f).coerceIn(0f, 100f)
      }
      else -> 0f
    }

    val stage = GrowthStage.fromProgress(progressPercent, goal.isCompleted)

    return GoalProgressResult(
      goalId = goal.id,
      progressPercent = progressPercent,
      growthStage = stage,
      isManualEstimate = goal.isManualProgress,
      completedTasksCount = completedTasks.size,
      eligibleTasksCount = eligibleTasks.size,
      plannedTasksCount = plannedCount,
      cancelledTasksCount = cancelledCount,
      overdueTasksCount = overdueTasks.size,
      completedMilestonesCount = completedMilestonesCount,
      totalMilestonesCount = directMilestones.size,
      nextMilestoneTitle = nextMilestone,
      derivedFromChildren = derivedFromChildren,
    )
  }

  private fun collectSubtreeTasks(
    goalId: Long,
    allGoals: List<GoalEntity>,
    allTasks: List<TaskEntity>,
    visitedGoalIds: MutableSet<Long>,
    outTasks: MutableMap<Long, TaskEntity>,
  ) {
    if (!visitedGoalIds.add(goalId)) return
    for (task in allTasks) {
      if (task.goalId == goalId) {
        outTasks[task.id] = task
      }
    }
    for (child in allGoals) {
      if (child.parentGoalId == goalId) {
        collectSubtreeTasks(child.id, allGoals, allTasks, visitedGoalIds, outTasks)
      }
    }
  }

  private fun weightedTaskRatio(eligibleTasks: List<TaskEntity>): Float {
    if (eligibleTasks.isEmpty()) return 0f
    val totalWeight = eligibleTasks.sumOf { it.weight.coerceAtLeast(0.01f).toDouble() }
    if (totalWeight <= 0.0) return 0f
    val completedWeight = eligibleTasks
      .filter { it.status == TaskStatus.COMPLETED }
      .sumOf { it.weight.coerceAtLeast(0.01f).toDouble() }
    return (completedWeight / totalWeight).toFloat().coerceIn(0f, 1f)
  }

  private fun weightedMilestoneRatio(
    milestones: List<MilestoneEntity>,
    tasks: List<TaskEntity>,
  ): Float {
    if (milestones.isEmpty()) return 0f
    val totalWeight = milestones.sumOf { it.weight.coerceAtLeast(0.01f).toDouble() }
    if (totalWeight <= 0.0) return 0f
    val completedWeight = milestones.sumOf { milestone ->
      val w = milestone.weight.coerceAtLeast(0.01f).toDouble()
      val fraction = if (milestone.isCompleted) {
        1.0
      } else {
        val linked = tasks.filter { it.milestoneId == milestone.id && it.status != TaskStatus.CANCELLED }
        if (linked.isNotEmpty()) weightedTaskRatio(linked).toDouble() else 0.0
      }
      w * fraction
    }
    return (completedWeight / totalWeight).toFloat().coerceIn(0f, 1f)
  }

  fun computePeriodStats(
    tasks: List<TaskEntity>,
    focusSessions: List<FocusSessionEntity>,
    startEpochDay: Long,
    endEpochDayInclusive: Long,
    todayEpochDay: Long,
  ): PeriodStats {
    val periodTasks = tasks.filter { it.dateEpochDay in startEpochDay..endEpochDayInclusive }
    val planned = periodTasks.size
    val cancelled = periodTasks.count { it.status == TaskStatus.CANCELLED }
    val eligible = periodTasks.filter { it.status != TaskStatus.CANCELLED }
    val completed = eligible.filter { it.status == TaskStatus.COMPLETED }
    val overdue = eligible.filter {
      it.dateEpochDay < todayEpochDay &&
        (it.status == TaskStatus.NOT_STARTED || it.status == TaskStatus.IN_PROGRESS)
    }

    val totalWeight = eligible.sumOf { it.weight.coerceAtLeast(0.01f).toDouble() }
    val completedWeight = completed.sumOf { it.weight.coerceAtLeast(0.01f).toDouble() }
    val rate = if (totalWeight > 0.0) ((completedWeight / totalWeight) * 100.0).toFloat() else 0f

    val focusSeconds = focusSessions
      .filter { it.dateEpochDay in startEpochDay..endEpochDayInclusive }
      .sumOf { it.actualSeconds }

    return PeriodStats(
      plannedTasks = planned,
      eligibleTasks = eligible.size,
      completedTasks = completed.size,
      overdueTasks = overdue.size,
      cancelledTasks = cancelled,
      completionRatePercent = rate.coerceIn(0f, 100f),
      focusMinutes = (focusSeconds / 60f).roundToInt(),
    )
  }

  /**
   * Computes habit statistics while respecting planned [HabitLogStatus.REST_DAY]:
   * - Rest days preserve active streaks instead of breaking them.
   * - Consistency over 30 days divides completed days by active (non-rest) days in the window.
   */
  fun computeHabitStats(
    habit: HabitEntity,
    logs: List<HabitLogEntity>,
    todayEpochDay: Long,
  ): HabitStats {
    val habitLogs = logs.filter { it.habitId == habit.id }
    val statusByDay = habitLogs.associate { log ->
      val effectiveStatus = if (log.completed) HabitLogStatus.COMPLETED else log.status
      log.dateEpochDay to effectiveStatus
    }
    val completedDays = statusByDay.filterValues { it == HabitLogStatus.COMPLETED }.keys
    val restDays = statusByDay.filterValues { it == HabitLogStatus.REST_DAY }.keys

    val last7 = (0..6).count { offset -> completedDays.contains(todayEpochDay - offset) }
    val last30Completed = (0..29).count { offset -> completedDays.contains(todayEpochDay - offset) }
    val last30Rest = (0..29).count { offset -> restDays.contains(todayEpochDay - offset) }
    val activeDenominator = (30 - last30Rest).coerceAtLeast(1)
    val consistency = (last30Completed.toFloat() / activeDenominator.toFloat() * 100f).coerceIn(0f, 100f)

    // Current rhythm: consecutive completed days bridged by planned rest days
    var currentStreak = 0
    var cursor = if (statusByDay.containsKey(todayEpochDay)) todayEpochDay else todayEpochDay - 1
    var safety = 0
    while (safety < 3650) {
      safety++
      when (statusByDay[cursor]) {
        HabitLogStatus.COMPLETED -> {
          currentStreak++
          cursor--
        }
        HabitLogStatus.REST_DAY -> {
          cursor--
        }
        else -> break
      }
    }

    // Best rhythm across history (rest days bridge, completed days increment)
    val allOrderedDays = statusByDay.keys.sorted()
    var longest = 0
    var run = 0
    var prevDay: Long? = null
    for (day in allOrderedDays) {
      val st = statusByDay[day]
      if (prevDay != null && day != prevDay + 1) {
        run = 0
      }
      when (st) {
        HabitLogStatus.COMPLETED -> {
          run++
          if (run > longest) longest = run
        }
        HabitLogStatus.REST_DAY -> Unit // bridge streak cleanly
        else -> run = 0
      }
      prevDay = day
    }

    return HabitStats(
      habitId = habit.id,
      completedLast7Days = last7,
      completedLast30Days = last30Completed,
      consistencyPercent30d = consistency,
      currentStreak = currentStreak,
      longestStreak = longest,
      completedToday = completedDays.contains(todayEpochDay),
      restDayToday = restDays.contains(todayEpochDay),
      restDaysLast30Days = last30Rest,
    )
  }

  fun computeOverallProgress(
    goals: List<GoalEntity>,
    milestones: List<MilestoneEntity>,
    tasks: List<TaskEntity>,
    todayEpochDay: Long,
  ): Float {
    val rootGoals = goals.filter { !it.isArchived && it.parentGoalId == null }
    if (rootGoals.isEmpty()) {
      val allActive = goals.filter { !it.isArchived }
      if (allActive.isEmpty()) return 0f
      return allActive.map {
        computeGoalProgress(it, goals, milestones, tasks, todayEpochDay).progressPercent
      }.average().toFloat()
    }
    return rootGoals.map {
      computeGoalProgress(it, goals, milestones, tasks, todayEpochDay).progressPercent
    }.average().toFloat()
  }
}
