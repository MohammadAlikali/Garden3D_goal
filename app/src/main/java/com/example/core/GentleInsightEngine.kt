package com.example.core

import com.example.database.*
import com.example.models.GentleInsight
import com.example.models.TaskStatus

/**
 * Local, deterministic, rules-based insight engine.
 * Never invents diagnoses or predictions; strictly summarizes stored records.
 */
object GentleInsightEngine {

  fun generateInsights(
    goals: List<GoalEntity>,
    tasks: List<TaskEntity>,
    habits: List<HabitEntity>,
    habitLogs: List<HabitLogEntity>,
    focusSessions: List<FocusSessionEntity>,
    todayEpochDay: Long,
  ): List<GentleInsight> {
    val insights = mutableListOf<GentleInsight>()

    // 1. Compare this week vs last week completed tasks
    val thisWeekDone = tasks.count {
      it.status == TaskStatus.COMPLETED && it.dateEpochDay in (todayEpochDay - 6)..todayEpochDay
    }
    val lastWeekDone = tasks.count {
      it.status == TaskStatus.COMPLETED && it.dateEpochDay in (todayEpochDay - 13)..(todayEpochDay - 7)
    }
    if (thisWeekDone > 0 || lastWeekDone > 0) {
      when {
        thisWeekDone > lastWeekDone -> insights.add(
          GentleInsight(
            id = "week_up",
            titleEn = "Steady Weekly Momentum",
            titleFa = "شتاب آرام این هفته",
            bodyEn = "You completed $thisWeekDone planned tasks in the last 7 days, compared to $lastWeekDone the week before.",
            bodyFa = "در ۷ روز گذشته $thisWeekDone کار برنامه‌ریزی‌شده را تکمیل کردید، در حالی که هفتهٔ قبل $lastWeekDone کار بود.",
            categoryTag = "tasks",
          ),
        )
        thisWeekDone == lastWeekDone && thisWeekDone > 0 -> insights.add(
          GentleInsight(
            id = "week_steady",
            titleEn = "Consistent Pace",
            titleFa = "ریتم منظم هفته‌وار",
            bodyEn = "You kept a steady pace with $thisWeekDone completed tasks this week, matching last week.",
            bodyFa = "این هفته نیز با تکمیل $thisWeekDone کار همانند هفتهٔ گذشته ریتم ثابتی داشتید.",
            categoryTag = "tasks",
          ),
        )
        else -> insights.add(
          GentleInsight(
            id = "week_gentle",
            titleEn = "Room to Breathe",
            titleFa = "فرصت برای قدم‌های کوچک",
            bodyEn = "You completed $thisWeekDone tasks this week ($lastWeekDone last week). Even one small step nourishes your goals.",
            bodyFa = "این هفته $thisWeekDone کار تکمیل شد (هفتهٔ قبل $lastWeekDone). حتی یک قدم کوچک هم اهدافتان را تغذیه می‌کند.",
            categoryTag = "tasks",
          ),
        )
      }
    }

    // 2. Quiet goal needing gentle attention (active goal with no completed tasks in 14 days)
    val activeGoals = goals.filter { !it.isArchived && !it.isCompleted }
    val quietGoal = activeGoals.firstOrNull { g ->
      val recentActivity = tasks.any { t ->
        t.goalId == g.id && t.status == TaskStatus.COMPLETED && t.dateEpochDay >= todayEpochDay - 14
      }
      !recentActivity
    }
    if (quietGoal != null) {
      insights.add(
        GentleInsight(
          id = "quiet_goal_${quietGoal.id}",
          titleEn = "Quiet Sapling in Your Meadow",
          titleFa = "نهال آرام در باغ شما",
          bodyEn = "Your goal \"${quietGoal.title}\" has not had recorded activity in the past two weeks.",
          bodyFa = "هدف «${quietGoal.title}» در دو هفتهٔ اخیر فعالیت ثبت‌شده‌ای نداشته است.",
          categoryTag = "goals",
        ),
      )
    }

    // 3. Yearly/overall goal-linked completions
    val goalLinkedCompleted = tasks.count { it.goalId != null && it.status == TaskStatus.COMPLETED }
    if (goalLinkedCompleted > 0) {
      insights.add(
        GentleInsight(
          id = "goal_linked_total",
          titleEn = "Actions Rooted in Purpose",
          titleFa = "اقدامات ریشه‌دار در هدف",
          bodyEn = "You have completed $goalLinkedCompleted tasks directly connected to your long-term goals.",
          bodyFa = "تا اکنون $goalLinkedCompleted کار را مستقیماً در راستای اهداف درازمدت خود تکمیل کرده‌اید.",
          categoryTag = "goals",
        ),
      )
    }

    // 4. Focus time insight
    val weekFocusMin = focusSessions
      .filter { it.dateEpochDay in (todayEpochDay - 6)..todayEpochDay }
      .sumOf { it.actualSeconds } / 60
    if (weekFocusMin > 0) {
      insights.add(
        GentleInsight(
          id = "focus_week",
          titleEn = "Mindful Focus Time",
          titleFa = "زمان تمرکز آگاهانه",
          bodyEn = "You dedicated $weekFocusMin minutes of distraction-free focus over the last 7 days.",
          bodyFa = "در ۷ روز گذشته $weekFocusMin دقیقه زمان تمرکز آرام ثبت کرده‌اید.",
          categoryTag = "focus",
        ),
      )
    }

    // 5. Habit highlight
    val topHabit = habits.mapNotNull { h ->
      val stats = ProgressEngine.computeHabitStats(h, habitLogs, todayEpochDay)
      if (stats.completedLast30Days > 0) h to stats else null
    }.maxByOrNull { it.second.consistencyPercent30d }

    if (topHabit != null) {
      val (habit, stats) = topHabit
      insights.add(
        GentleInsight(
          id = "habit_top_${habit.id}",
          titleEn = "Strongest Habit Rhythm",
          titleFa = "پایدارترین عادت شما",
          bodyEn = "\"${habit.title}\" was practiced ${stats.completedLast30Days} times in the last 30 days (${stats.consistencyPercent30d.toInt()}%).",
          bodyFa = "عادت «${habit.title}» در ۳۰ روز گذشته ${stats.completedLast30Days} بار انجام شده است (${stats.consistencyPercent30d.toInt()}٪).",
          categoryTag = "habits",
        ),
      )
    }

    return insights
  }
}
