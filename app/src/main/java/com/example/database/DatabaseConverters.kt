package com.example.database

import androidx.room.TypeConverter
import com.example.models.*

class DatabaseConverters {
  @TypeConverter fun fromGoalPeriod(v: GoalPeriod): String = v.name
  @TypeConverter fun toGoalPeriod(v: String): GoalPeriod = runCatching { GoalPeriod.valueOf(v) }.getOrDefault(GoalPeriod.YEARLY)

  @TypeConverter fun fromGoalSpecies(v: GoalSpecies): String = v.name
  @TypeConverter fun toGoalSpecies(v: String): GoalSpecies = runCatching { GoalSpecies.valueOf(v) }.getOrDefault(GoalSpecies.OAK)

  @TypeConverter fun fromTaskPriority(v: TaskPriority): String = v.name
  @TypeConverter fun toTaskPriority(v: String): TaskPriority = runCatching { TaskPriority.valueOf(v) }.getOrDefault(TaskPriority.MEDIUM)

  @TypeConverter fun fromTaskStatus(v: TaskStatus): String = v.name
  @TypeConverter fun toTaskStatus(v: String): TaskStatus = runCatching { TaskStatus.valueOf(v) }.getOrDefault(TaskStatus.NOT_STARTED)

  @TypeConverter fun fromRepeatSchedule(v: RepeatSchedule): String = v.name
  @TypeConverter fun toRepeatSchedule(v: String): RepeatSchedule = runCatching { RepeatSchedule.valueOf(v) }.getOrDefault(RepeatSchedule.NONE)

  @TypeConverter fun fromHabitFrequency(v: HabitFrequency): String = v.name
  @TypeConverter fun toHabitFrequency(v: String): HabitFrequency = runCatching { HabitFrequency.valueOf(v) }.getOrDefault(HabitFrequency.DAILY)

  @TypeConverter fun fromHabitLogStatus(v: HabitLogStatus): String = v.name
  @TypeConverter fun toHabitLogStatus(v: String): HabitLogStatus = runCatching { HabitLogStatus.valueOf(v) }.getOrDefault(HabitLogStatus.COMPLETED)

  @TypeConverter fun fromJournalEntryType(v: JournalEntryType): String = v.name
  @TypeConverter fun toJournalEntryType(v: String): JournalEntryType = runCatching { JournalEntryType.valueOf(v) }.getOrDefault(JournalEntryType.DAILY_REFLECTION)
}
