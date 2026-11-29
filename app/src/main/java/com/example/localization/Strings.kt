package com.example.localization

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.models.*

@Immutable
class AppStrings(
  val appName: String,
  val tagline: String,
  // Navigation & Drawer
  val navHome: String,
  val navGarden: String,
  val navPlanner: String,
  val navGoals: String,
  val navCalendar: String,
  val navHabits: String,
  val navJournal: String,
  val navStats: String,
  val navFocus: String,
  val navQuotes: String,
  val navSettings: String,
  val openMenu: String,
  val closeMenu: String,
  val moreNav: String,
  // Onboarding
  val welcomeTitle: String,
  val welcomeSubtitle: String,
  val chooseLanguage: String,
  val chooseCalendar: String,
  val chooseHemisphere: String,
  val chooseTheme: String,
  val chooseGraphics: String,
  val reducedMotionLabel: String,
  val chooseCategories: String,
  val getStarted: String,
  val plantFirstGoal: String,
  val next: String,
  val back: String,
  // Home / Today Hub
  val homeGreeting: String,
  val homeNextActionTitle: String,
  val homeNoPendingAction: String,
  val homeCustomizeCards: String,
  val homeQuickAccessTitle: String,
  val homeGardenSummaryTitle: String,
  val homeDailyQuoteTitle: String,
  // Garden HUD & 2D
  val gardenTitle: String,
  val resetView: String,
  val focusPlant: String,
  val switch2D: String,
  val switch3D: String,
  val environmentControls: String,
  val seasonLabel: String,
  val autoSeason: String,
  val timeOfDayLabel: String,
  val weatherLabel: String,
  val simulatedAmbienceBadge: String,
  val emptyGardenTitle: String,
  val emptyGardenBody: String,
  val tapTreeHint: String,
  val growthExplainerTitle: String,
  val growthExplainerBody: String,
  val garden2DAreaAll: String,
  val garden2DPlotsLabel: String,
  // Plant Inspector
  val progressLabel: String,
  val growthStageLabel: String,
  val deadlineLabel: String,
  val noDeadline: String,
  val completedTasksLabel: String,
  val remainingTasksLabel: String,
  val nextMilestoneLabel: String,
  val noMilestonesYet: String,
  val openGoalDetails: String,
  val quickAddTask: String,
  val startFocus: String,
  // Goals & Compass
  val lifeCompassTitle: String,
  val visionLabel: String,
  val prioritiesLabel: String,
  val valuesLabel: String,
  val improvementAreasLabel: String,
  val yearlyAmbitionsLabel: String,
  val editCompass: String,
  val newGoal: String,
  val allCategories: String,
  val activeGoals: String,
  val archivedGoals: String,
  val manualEstimateBadge: String,
  val childGoalsCount: String,
  val createGoalTitle: String,
  val goalNameHint: String,
  val descriptionHint: String,
  val selectSpecies: String,
  val selectPeriod: String,
  val parentGoalLabel: String,
  val noneLabel: String,
  val targetDateLabel: String,
  val reflectionQuestionsTitle: String,
  val qWhatAchieve: String,
  val qWhyImportant: String,
  val qHowKnow: String,
  val qWhenAchieve: String,
  val qSmallestNext: String,
  val qObstacles: String,
  val qAltPlan: String,
  val implementationIntentionLabel: String,
  val manualProgressToggle: String,
  val saveGoal: String,
  val deleteGoal: String,
  val archiveGoal: String,
  val addMilestone: String,
  val milestoneTitleHint: String,
  val milestoneWeightHint: String,
  val confirmDeleteTitle: String,
  val confirmDeleteBody: String,
  val cancel: String,
  val delete: String,
  val save: String,
  // Tasks & Daily Planner
  val todayTitle: String,
  val topThreeTitle: String,
  val overdueTitle: String,
  val rescheduleToToday: String,
  val postponeToTomorrow: String,
  val upcomingTitle: String,
  val allTasksToday: String,
  val availableTimeLabel: String,
  val newTask: String,
  val taskTitleHint: String,
  val estimatedMinutesLabel: String,
  val taskWeightLabel: String,
  val linkGoalLabel: String,
  val markMostImportant: String,
  val completeTask: String,
  val reopenTask: String,
  val skipTask: String,
  val postponeTask: String,
  val cancelTask: String,
  val emptyTasksTitle: String,
  val emptyTasksBody: String,
  val subtasksLabel: String,
  val addSubtaskHint: String,
  // Calendar & Time Machine
  val monthView: String,
  val weekView: String,
  val dayView: String,
  val yearView: String,
  val timeMachineTitle: String,
  val timeMachineSubtitle: String,
  val travelToDate: String,
  val createTaskForDate: String,
  val tasksCompletedOnDate: String,
  val activeGoalsOnDate: String,
  val journalOnDate: String,
  val legendCompleted: String,
  val legendRestDay: String,
  val legendPlanned: String,
  val legendMissed: String,
  // Habits
  val habitsTitle: String,
  val newHabit: String,
  val habitTitleHint: String,
  val currentStreak: String,
  val longestStreak: String,
  val consistency30d: String,
  val restDayLabel: String,
  val markRestDay: String,
  val gentleConsistencyNote: String,
  val emptyHabitsTitle: String,
  val emptyHabitsBody: String,
  // Focus Mode
  val focusTitle: String,
  val pomodoroMode: String,
  val customTimerMode: String,
  val startSession: String,
  val pauseSession: String,
  val resumeSession: String,
  val finishSession: String,
  val selectTaskOptional: String,
  val natureSoundsTitle: String,
  val recentSessionsTitle: String,
  val minutesUnit: String,
  // Journal
  val journalTitle: String,
  val newEntry: String,
  val searchJournalHint: String,
  val moodTagLabel: String,
  val tagsHint: String,
  val gratitudeHint: String,
  val journalContentHint: String,
  val emptyJournalTitle: String,
  val emptyJournalBody: String,
  val exportJournal: String,
  // Statistics & Memory Path
  val statisticsTitle: String,
  val gentleInsightsTitle: String,
  val memoryPathTitle: String,
  val dailyCompletionChart: String,
  val weeklyTrendChart: String,
  val goalCompletionStats: String,
  val habitHeatmapTitle: String,
  val focusStatsLabel: String,
  val searchMemoryHint: String,
  val chartNoDataTip: String,
  val rangeAllLabel: String,
  val periodCompareTitle: String,
  val vsPreviousPeriod: String,
  val tapChartHint: String,
  val goalsCompletedSlice: String,
  val goalsGrowingSlice: String,
  val goalsSeedSlice: String,
  val habitConsistencyBarTitle: String,
  val heatmapLess: String,
  val heatmapMore: String,
  // Quotes Library & Notifications
  val quotesTitle: String,
  val dailyQuoteCardTitle: String,
  val favoriteQuotesTab: String,
  val quoteHistoryTab: String,
  val browseQuotesTab: String,
  val hiddenQuotesLabel: String,
  val hideQuoteAction: String,
  val unhideQuoteAction: String,
  val nextQuoteAction: String,
  val quoteUnattributedLabel: String,
  val quoteNotificationTitle: String,
  val quoteLanguageLabel: String,
  val quoteFrequencyLabel: String,
  val quoteTimeLabel: String,
  val quoteTopicsLabel: String,
  val notificationDeniedWarning: String,
  val openNotificationSettings: String,
  val batteryDeliveryNote: String,
  // Settings & Theme Picker
  val settingsTitle: String,
  val languageLabel: String,
  val calendarLabel: String,
  val themeLabel: String,
  val systemDefaultThemeTitle: String,
  val systemDefaultThemeDesc: String,
  val lightThemesGroup: String,
  val darkThemesGroup: String,
  val applyThemeAction: String,
  val previewingThemeBadge: String,
  val graphicsProfileLabel: String,
  val hemisphereLabel: String,
  val use2DFallbackLabel: String,
  val notificationsLabel: String,
  val soundMasterLabel: String,
  val hapticsLabel: String,
  val customCategoriesTitle: String,
  val addCustomCategory: String,
  val backupRestoreTitle: String,
  val backupJsonButton: String,
  val restoreJsonButton: String,
  val exportCsvButton: String,
  val confirmRestoreTitle: String,
  val confirmRestoreBody: String,
  val restoreConfirmAction: String,
  val offlineBadge: String,
  // Labels helpers
  val windLabel: String,
  val birdsLabel: String,
  val waterLabel: String,
  val rainLabel: String,
  val insectsLabel: String,
) {
  fun categoryName(category: GoalCategory, customName: String? = null): String {
    if (category == GoalCategory.CUSTOM && !customName.isNullOrBlank()) return customName
    return when (this) {
      EnglishStrings -> when (category) {
        GoalCategory.EDUCATION -> "Education"
        GoalCategory.CAREER -> "Career"
        GoalCategory.HEALTH -> "Health"
        GoalCategory.FITNESS -> "Fitness"
        GoalCategory.PERSONAL_DEVELOPMENT -> "Personal Growth"
        GoalCategory.CREATIVITY -> "Creativity"
        GoalCategory.RELATIONSHIPS -> "Relationships"
        GoalCategory.SPIRITUAL -> "Spiritual"
        GoalCategory.FINANCE -> "Finance"
        GoalCategory.FAMILY -> "Family"
        GoalCategory.HOME -> "Home"
        GoalCategory.COMMUNITY -> "Community"
        GoalCategory.CUSTOM -> customName ?: "Custom"
      }
      else -> when (category) {
        GoalCategory.EDUCATION -> "آموزش و تحصیل"
        GoalCategory.CAREER -> "مسلک و کار"
        GoalCategory.HEALTH -> "صحت"
        GoalCategory.FITNESS -> "تناسب اندام"
        GoalCategory.PERSONAL_DEVELOPMENT -> "رشد فردی"
        GoalCategory.CREATIVITY -> "خلاقیت"
        GoalCategory.RELATIONSHIPS -> "روابط"
        GoalCategory.SPIRITUAL -> "معنویت"
        GoalCategory.FINANCE -> "امور مالی"
        GoalCategory.FAMILY -> "خانواده"
        GoalCategory.HOME -> "خانه"
        GoalCategory.COMMUNITY -> "جامعه"
        GoalCategory.CUSTOM -> customName ?: "سفارشی"
      }
    }
  }

  fun speciesName(species: GoalSpecies): String = when (this) {
    EnglishStrings -> when (species) {
      GoalSpecies.OAK -> "Oak"
      GoalSpecies.MAPLE -> "Maple"
      GoalSpecies.BIRCH -> "Birch"
      GoalSpecies.WILLOW -> "Willow"
      GoalSpecies.PINE -> "Pine"
      GoalSpecies.CEDAR -> "Cedar"
      GoalSpecies.CHERRY_BLOSSOM -> "Cherry Blossom"
      GoalSpecies.APPLE -> "Apple Tree"
    }
    else -> when (species) {
      GoalSpecies.OAK -> "بلوط"
      GoalSpecies.MAPLE -> "افرا"
      GoalSpecies.BIRCH -> "توس"
      GoalSpecies.WILLOW -> "بید مجنون"
      GoalSpecies.PINE -> "کاج"
      GoalSpecies.CEDAR -> "سدر"
      GoalSpecies.CHERRY_BLOSSOM -> "شگوفه گیلاس"
      GoalSpecies.APPLE -> "درخت سیب"
    }
  }

  fun growthStageName(stage: GrowthStage): String = when (this) {
    EnglishStrings -> when (stage) {
      GrowthStage.SEED -> "Seed"
      GrowthStage.SPROUT -> "Sprout"
      GrowthStage.YOUNG_PLANT -> "Young Plant"
      GrowthStage.SAPLING -> "Sapling"
      GrowthStage.DEVELOPING_TREE -> "Developing Tree"
      GrowthStage.MATURE_TREE -> "Mature Tree"
      GrowthStage.FLOWERING_TREE -> "Flowering Tree"
    }
    else -> when (stage) {
      GrowthStage.SEED -> "دانه"
      GrowthStage.SPROUT -> "جوانه"
      GrowthStage.YOUNG_PLANT -> "نهال کوچک"
      GrowthStage.SAPLING -> "نهال جوان"
      GrowthStage.DEVELOPING_TREE -> "درخت در حال رشد"
      GrowthStage.MATURE_TREE -> "درخت تنومند"
      GrowthStage.FLOWERING_TREE -> "درخت شگوفه‌دار"
    }
  }

  fun seasonName(season: Season): String = when (this) {
    EnglishStrings -> when (season) {
      Season.SPRING -> "Spring"
      Season.SUMMER -> "Summer"
      Season.AUTUMN -> "Autumn"
      Season.WINTER -> "Winter"
    }
    else -> when (season) {
      Season.SPRING -> "بهار"
      Season.SUMMER -> "تابستان"
      Season.AUTUMN -> "خزان"
      Season.WINTER -> "زمستان"
    }
  }

  fun weatherName(weather: WeatherMode): String = when (this) {
    EnglishStrings -> when (weather) {
      WeatherMode.CLEAR -> "Clear"
      WeatherMode.CLOUDY -> "Cloudy"
      WeatherMode.LIGHT_RAIN -> "Light Rain"
      WeatherMode.HEAVY_RAIN -> "Heavy Rain"
      WeatherMode.SNOW -> "Snow"
      WeatherMode.FOG -> "Fog"
      WeatherMode.WINDY -> "Windy"
    }
    else -> when (weather) {
      WeatherMode.CLEAR -> "صاف"
      WeatherMode.CLOUDY -> "ابری"
      WeatherMode.LIGHT_RAIN -> "باران ملایم"
      WeatherMode.HEAVY_RAIN -> "باران شدید"
      WeatherMode.SNOW -> "برف"
      WeatherMode.FOG -> "مه"
      WeatherMode.WINDY -> "باد"
    }
  }

  fun timePresetName(preset: TimeOfDayPreset): String = when (this) {
    EnglishStrings -> when (preset) {
      TimeOfDayPreset.AUTO -> "Device Time"
      TimeOfDayPreset.DAWN -> "Dawn"
      TimeOfDayPreset.MORNING -> "Morning"
      TimeOfDayPreset.NOON -> "Noon"
      TimeOfDayPreset.AFTERNOON -> "Afternoon"
      TimeOfDayPreset.GOLDEN_HOUR -> "Golden Hour"
      TimeOfDayPreset.SUNSET -> "Sunset"
      TimeOfDayPreset.NIGHT -> "Night"
    }
    else -> when (preset) {
      TimeOfDayPreset.AUTO -> "وقت دستگاه"
      TimeOfDayPreset.DAWN -> "سحر"
      TimeOfDayPreset.MORNING -> "صبح"
      TimeOfDayPreset.NOON -> "ظهر"
      TimeOfDayPreset.AFTERNOON -> "بعد از ظهر"
      TimeOfDayPreset.GOLDEN_HOUR -> "ساعت طلایی"
      TimeOfDayPreset.SUNSET -> "غروب"
      TimeOfDayPreset.NIGHT -> "شب"
    }
  }

  fun themeName(theme: AppThemeId): String = when (this) {
    EnglishStrings -> when (theme) {
      AppThemeId.MORNING_MIST -> "Morning Mist"
      AppThemeId.FOREST_SANCTUARY -> "Forest Sanctuary"
      AppThemeId.GOLDEN_HORIZON -> "Golden Horizon"
      AppThemeId.ARCTIC_BLOOM -> "Arctic Bloom"
      AppThemeId.MIDNIGHT_GARDEN -> "Midnight Garden"
      AppThemeId.EMERALD_ECLIPSE -> "Emerald Eclipse"
      AppThemeId.OBSIDIAN_AURORA -> "Obsidian Aurora"
      AppThemeId.TWILIGHT_EMBER -> "Twilight Ember"
    }
    else -> when (theme) {
      AppThemeId.MORNING_MIST -> "مه صبحگاهی"
      AppThemeId.FOREST_SANCTUARY -> "پناهگاه جنگل"
      AppThemeId.GOLDEN_HORIZON -> "افق طلایی"
      AppThemeId.ARCTIC_BLOOM -> "شگوفه قطبی"
      AppThemeId.MIDNIGHT_GARDEN -> "باغ نیمه‌شب"
      AppThemeId.EMERALD_ECLIPSE -> "خسوف زمردین"
      AppThemeId.OBSIDIAN_AURORA -> "شفق ابسیدین"
      AppThemeId.TWILIGHT_EMBER -> "اخگر گرگ‌ومیش"
    }
  }

  fun periodName(period: GoalPeriod): String = when (this) {
    EnglishStrings -> when (period) {
      GoalPeriod.VISION -> "Life Vision"
      GoalPeriod.YEARLY -> "Yearly"
      GoalPeriod.MONTHLY -> "Monthly"
      GoalPeriod.WEEKLY -> "Weekly"
      GoalPeriod.CUSTOM -> "Custom"
    }
    else -> when (period) {
      GoalPeriod.VISION -> "چشم‌انداز زندگی"
      GoalPeriod.YEARLY -> "سالانه"
      GoalPeriod.MONTHLY -> "ماهانه"
      GoalPeriod.WEEKLY -> "هفته‌وار"
      GoalPeriod.CUSTOM -> "سفارشی"
    }
  }

  fun taskStatusName(status: TaskStatus): String = when (this) {
    EnglishStrings -> when (status) {
      TaskStatus.NOT_STARTED -> "Not Started"
      TaskStatus.IN_PROGRESS -> "In Progress"
      TaskStatus.COMPLETED -> "Completed"
      TaskStatus.POSTPONED -> "Postponed"
      TaskStatus.SKIPPED -> "Skipped"
      TaskStatus.CANCELLED -> "Cancelled"
    }
    else -> when (status) {
      TaskStatus.NOT_STARTED -> "شروع نشده"
      TaskStatus.IN_PROGRESS -> "در جریان"
      TaskStatus.COMPLETED -> "تکمیل شده"
      TaskStatus.POSTPONED -> "موکول شده"
      TaskStatus.SKIPPED -> "رد شده"
      TaskStatus.CANCELLED -> "لغو شده"
    }
  }

  fun priorityName(priority: TaskPriority): String = when (this) {
    EnglishStrings -> when (priority) {
      TaskPriority.LOW -> "Low"
      TaskPriority.MEDIUM -> "Medium"
      TaskPriority.HIGH -> "High"
      TaskPriority.URGENT -> "Urgent"
    }
    else -> when (priority) {
      TaskPriority.LOW -> "کم"
      TaskPriority.MEDIUM -> "متوسط"
      TaskPriority.HIGH -> "زیاد"
      TaskPriority.URGENT -> "عاجل"
    }
  }

  fun graphicsName(profile: GraphicsProfile): String = when (this) {
    EnglishStrings -> when (profile) {
      GraphicsProfile.AUTO -> "Auto"
      GraphicsProfile.LOW -> "Low (Battery Saver)"
      GraphicsProfile.MEDIUM -> "Balanced"
      GraphicsProfile.HIGH -> "High (Lush)"
    }
    else -> when (profile) {
      GraphicsProfile.AUTO -> "خودکار"
      GraphicsProfile.LOW -> "کم (صرفه‌جویی بطری)"
      GraphicsProfile.MEDIUM -> "متعادل"
      GraphicsProfile.HIGH -> "بلند (پر جزئیات)"
    }
  }

  fun hemisphereName(hemisphere: Hemisphere): String = when (this) {
    EnglishStrings -> when (hemisphere) {
      Hemisphere.NORTHERN -> "Northern Hemisphere"
      Hemisphere.SOUTHERN -> "Southern Hemisphere"
      Hemisphere.TROPICAL -> "Tropical Climate"
    }
    else -> when (hemisphere) {
      Hemisphere.NORTHERN -> "نیم‌کره شمالی"
      Hemisphere.SOUTHERN -> "نیم‌کره جنوبی"
      Hemisphere.TROPICAL -> "اقلیم استوایی"
    }
  }

  fun quoteTopicName(topic: QuoteTopic): String = when (this) {
    EnglishStrings -> when (topic) {
      QuoteTopic.GROWTH -> "Growth"
      QuoteTopic.CONSISTENCY -> "Consistency"
      QuoteTopic.PATIENCE -> "Patience"
      QuoteTopic.FOCUS -> "Focus"
      QuoteTopic.GRATITUDE -> "Gratitude"
      QuoteTopic.COURAGE -> "Courage"
      QuoteTopic.MINDFULNESS -> "Mindfulness"
      QuoteTopic.PURPOSE -> "Purpose"
    }
    else -> when (topic) {
      QuoteTopic.GROWTH -> "رشد"
      QuoteTopic.CONSISTENCY -> "پایداری"
      QuoteTopic.PATIENCE -> "صبر"
      QuoteTopic.FOCUS -> "تمرکز"
      QuoteTopic.GRATITUDE -> "قدردانی"
      QuoteTopic.COURAGE -> "شجاعت"
      QuoteTopic.MINDFULNESS -> "حضور ذهن"
      QuoteTopic.PURPOSE -> "هدفمندی"
    }
  }

  fun quoteFrequencyName(freq: QuoteNotificationFrequency): String = when (this) {
    EnglishStrings -> when (freq) {
      QuoteNotificationFrequency.OFF -> "Off"
      QuoteNotificationFrequency.DAILY -> "Daily"
      QuoteNotificationFrequency.WEEKDAYS -> "Weekdays"
      QuoteNotificationFrequency.EVERY_OTHER_DAY -> "Every Other Day"
    }
    else -> when (freq) {
      QuoteNotificationFrequency.OFF -> "خاموش"
      QuoteNotificationFrequency.DAILY -> "روزانه"
      QuoteNotificationFrequency.WEEKDAYS -> "روزهای کاری"
      QuoteNotificationFrequency.EVERY_OTHER_DAY -> "یک روز در میان"
    }
  }

  fun quoteLanguageModeName(mode: QuoteLanguageMode): String = when (this) {
    EnglishStrings -> when (mode) {
      QuoteLanguageMode.MATCH_APP -> "Match App Language"
      QuoteLanguageMode.ENGLISH_ONLY -> "English"
      QuoteLanguageMode.DARI_ONLY -> "Dari / Persian"
      QuoteLanguageMode.BILINGUAL -> "Bilingual"
    }
    else -> when (mode) {
      QuoteLanguageMode.MATCH_APP -> "مطابق زبان برنامه"
      QuoteLanguageMode.ENGLISH_ONLY -> "انگلیسی"
      QuoteLanguageMode.DARI_ONLY -> "دری / فارسی"
      QuoteLanguageMode.BILINGUAL -> "دوزبانه"
    }
  }
}

val EnglishStrings = AppStrings(
  appName = "Life Garden",
  tagline = "Grow Your Goals. Shape Your World.",
  navHome = "Today",
  navGarden = "My Garden",
  navPlanner = "Tasks",
  navGoals = "Goals",
  navCalendar = "Calendar",
  navHabits = "Habits",
  navJournal = "Journal",
  navStats = "Insights",
  navFocus = "Focus",
  navQuotes = "Quotes",
  navSettings = "Settings",
  openMenu = "Open menu",
  closeMenu = "Close menu",
  moreNav = "Menu",
  welcomeTitle = "Welcome to Life Garden",
  welcomeSubtitle = "Every meaningful action plants something. Every milestone helps your living sanctuary grow.",
  chooseLanguage = "Preferred Language",
  chooseCalendar = "Calendar System",
  chooseHemisphere = "Seasonal Climate Profile",
  chooseTheme = "Visual Theme",
  chooseGraphics = "3D Graphics Quality",
  reducedMotionLabel = "Reduced Motion",
  chooseCategories = "Life Focus Areas",
  getStarted = "Enter My Garden",
  plantFirstGoal = "Plant First Goal",
  next = "Continue",
  back = "Back",
  homeGreeting = "Today in Your Sanctuary",
  homeNextActionTitle = "Clear Next Action",
  homeNoPendingAction = "All scheduled priorities are clear. Plant a goal or take a calm reflection.",
  homeCustomizeCards = "Customize Dashboard Cards",
  homeQuickAccessTitle = "Quick Access",
  homeGardenSummaryTitle = "Living Garden Pulse",
  homeDailyQuoteTitle = "Daily Reflection Quote",
  gardenTitle = "My Living Garden",
  resetView = "Home View",
  focusPlant = "Focus Plant",
  switch2D = "2D Illustrated",
  switch3D = "3D Living",
  environmentControls = "Atmosphere",
  seasonLabel = "Season",
  autoSeason = "Auto Season",
  timeOfDayLabel = "Time of Day",
  weatherLabel = "Weather Ambience",
  simulatedAmbienceBadge = "Simulated Ambience",
  emptyGardenTitle = "Your meadow awaits its first seed",
  emptyGardenBody = "Create a meaningful goal and choose a tree species to plant in this peaceful valley.",
  tapTreeHint = "Drag to orbit • Pinch to zoom • Tap a tree to inspect",
  growthExplainerTitle = "How Actions Shape Your Garden",
  growthExplainerBody = "Completed tasks and milestones advance each goal tree from Seed to Flowering Crown. Missed days never destroy your trees or erase completed growth.",
  garden2DAreaAll = "All Areas",
  garden2DPlotsLabel = "Garden Plots",
  progressLabel = "Progress",
  growthStageLabel = "Growth Stage",
  deadlineLabel = "Target Date",
  noDeadline = "No deadline",
  completedTasksLabel = "Completed Tasks",
  remainingTasksLabel = "Remaining Tasks",
  nextMilestoneLabel = "Next Milestone",
  noMilestonesYet = "No milestones yet",
  openGoalDetails = "Open Goal",
  quickAddTask = "Add Task",
  startFocus = "Focus",
  lifeCompassTitle = "Personal Life Compass",
  visionLabel = "Long-Term Vision",
  prioritiesLabel = "Top Life Priorities",
  valuesLabel = "Core Values",
  improvementAreasLabel = "Areas for Growth",
  yearlyAmbitionsLabel = "Yearly Ambitions",
  editCompass = "Edit Compass",
  newGoal = "Plant Goal",
  allCategories = "All",
  activeGoals = "Active",
  archivedGoals = "Archived",
  manualEstimateBadge = "Manual Estimate",
  childGoalsCount = "Sub-goals",
  createGoalTitle = "Plant a New Goal",
  goalNameHint = "What do you want to grow?",
  descriptionHint = "Describe the vision or outcome",
  selectSpecies = "Choose Botanical Species",
  selectPeriod = "Goal Horizon",
  parentGoalLabel = "Parent Goal (Optional)",
  noneLabel = "None",
  targetDateLabel = "Target Date",
  reflectionQuestionsTitle = "Intentional Clarity (Optional)",
  qWhatAchieve = "1. What do I want to achieve?",
  qWhyImportant = "2. Why is it important to me?",
  qHowKnow = "3. How will I know I achieved it?",
  qWhenAchieve = "4. When do I want to achieve it?",
  qSmallestNext = "5. What is the smallest next action?",
  qObstacles = "6. What might prevent me?",
  qAltPlan = "7. What is my alternative plan?",
  implementationIntentionLabel = "If [situation], then I will [action]",
  manualProgressToggle = "Track progress manually instead of via tasks",
  saveGoal = "Save Goal",
  deleteGoal = "Delete Goal",
  archiveGoal = "Archive Goal",
  addMilestone = "Add Milestone",
  milestoneTitleHint = "Milestone title",
  milestoneWeightHint = "Weight (e.g. 20)",
  confirmDeleteTitle = "Remove this item?",
  confirmDeleteBody = "Completed achievements and garden history are preserved safely.",
  cancel = "Cancel",
  delete = "Delete",
  save = "Save",
  todayTitle = "Daily Planner",
  topThreeTitle = "Three Most Important",
  overdueTitle = "Overdue Tasks",
  rescheduleToToday = "Move to Today",
  postponeToTomorrow = "Postpone to Tomorrow",
  upcomingTitle = "Upcoming",
  allTasksToday = "Today's Tasks",
  availableTimeLabel = "Planned Time",
  newTask = "New Task",
  taskTitleHint = "Task title",
  estimatedMinutesLabel = "Estimated minutes",
  taskWeightLabel = "Task weight",
  linkGoalLabel = "Link to Goal",
  markMostImportant = "Mark as Top 3 Priority",
  completeTask = "Complete",
  reopenTask = "Reopen",
  skipTask = "Skip",
  postponeTask = "Postpone",
  cancelTask = "Cancel",
  emptyTasksTitle = "Clear meadow for today",
  emptyTasksBody = "Plan up to three meaningful priorities or add a small step toward a goal.",
  subtasksLabel = "Subtasks",
  addSubtaskHint = "Add a subtask",
  monthView = "Month",
  weekView = "Week",
  dayView = "Day",
  yearView = "Year",
  timeMachineTitle = "The Time Machine",
  timeMachineSubtitle = "Revisit any date from your actual stored history",
  travelToDate = "Inspect Date",
  createTaskForDate = "Add Task on Date",
  tasksCompletedOnDate = "Tasks Completed",
  activeGoalsOnDate = "Active Goals",
  journalOnDate = "Journal Reflections",
  legendCompleted = "Completed",
  legendRestDay = "Planned Rest",
  legendPlanned = "Planned",
  legendMissed = "Overdue",
  habitsTitle = "Daily & Weekly Habits",
  newHabit = "New Habit",
  habitTitleHint = "Habit name",
  currentStreak = "Current Rhythm",
  longestStreak = "Best Rhythm",
  consistency30d = "30-Day Consistency",
  restDayLabel = "Rest Day",
  markRestDay = "Mark Rest Day",
  gentleConsistencyNote = "Planned rest days preserve your rhythm, and missed days never erase your garden.",
  emptyHabitsTitle = "Cultivate gentle rhythms",
  emptyHabitsBody = "Add a daily or weekly habit to track steady consistency over time.",
  focusTitle = "Focus Sanctuary",
  pomodoroMode = "Pomodoro (25m)",
  customTimerMode = "Custom Focus",
  startSession = "Begin Focus",
  pauseSession = "Pause",
  resumeSession = "Resume",
  finishSession = "Complete Session",
  selectTaskOptional = "Focus on a Task (Optional)",
  natureSoundsTitle = "Nature Soundscape",
  recentSessionsTitle = "Recent Focus Sessions",
  minutesUnit = "min",
  journalTitle = "Garden Journal",
  newEntry = "Write Reflection",
  searchJournalHint = "Search private entries...",
  moodTagLabel = "Mood",
  tagsHint = "Tags (comma-separated)",
  gratitudeHint = "Optional gratitude note",
  journalContentHint = "Write freely — stored privately on your device",
  emptyJournalTitle = "Your private journal is quiet",
  emptyJournalBody = "Record reflections, gratitude, or achievement memories offline.",
  exportJournal = "Export",
  statisticsTitle = "Insights & Memory Path",
  gentleInsightsTitle = "Gentle Insights",
  memoryPathTitle = "Memory Path",
  dailyCompletionChart = "Tasks Completed Over Time",
  weeklyTrendChart = "Completion Rate Trend (%)",
  goalCompletionStats = "Goal Progress Distribution",
  habitHeatmapTitle = "Habit & Activity Heatmap",
  focusStatsLabel = "Focus Time",
  searchMemoryHint = "Filter memories...",
  chartNoDataTip = "Complete tasks, habits, or focus sessions to see real patterns emerge.",
  rangeAllLabel = "All",
  periodCompareTitle = "Period Comparison",
  vsPreviousPeriod = "vs previous period",
  tapChartHint = "Tap chart elements to inspect details",
  goalsCompletedSlice = "Completed",
  goalsGrowingSlice = "Growing",
  goalsSeedSlice = "Seeds",
  habitConsistencyBarTitle = "Habit Consistency & Rhythm",
  heatmapLess = "Less",
  heatmapMore = "More",
  quotesTitle = "Daily Wisdom Library",
  dailyQuoteCardTitle = "Today's Quote",
  favoriteQuotesTab = "Favorites",
  quoteHistoryTab = "History",
  browseQuotesTab = "All Topics",
  hiddenQuotesLabel = "Hidden",
  hideQuoteAction = "Hide",
  unhideQuoteAction = "Restore",
  nextQuoteAction = "Fresh Quote",
  quoteUnattributedLabel = "Unattributed",
  quoteNotificationTitle = "Daily Quote Notifications",
  quoteLanguageLabel = "Quote Language",
  quoteFrequencyLabel = "Notification Schedule",
  quoteTimeLabel = "Delivery Time",
  quoteTopicsLabel = "Preferred Topics",
  notificationDeniedWarning = "Notifications are currently disabled or blocked in system settings.",
  openNotificationSettings = "System Settings",
  batteryDeliveryNote = "Android WorkManager schedules reminders gently to respect battery and Doze limits; exact minute delivery may vary slightly.",
  settingsTitle = "Sanctuary Settings",
  languageLabel = "Interface Language",
  calendarLabel = "Calendar Display",
  themeLabel = "Visual Theme",
  systemDefaultThemeTitle = "System Default",
  systemDefaultThemeDesc = "Automatically switches between your preferred Light and Dark sanctuary themes.",
  lightThemesGroup = "Light Themes",
  darkThemesGroup = "Dark Themes",
  applyThemeAction = "Apply Theme",
  previewingThemeBadge = "Live Preview",
  graphicsProfileLabel = "3D Graphics Quality",
  hemisphereLabel = "Climate & Hemisphere",
  use2DFallbackLabel = "Use 2D Illustrated Garden",
  notificationsLabel = "Task & Habit Reminders",
  soundMasterLabel = "Ambient Nature Audio",
  hapticsLabel = "Subtle Touch Haptics",
  customCategoriesTitle = "Custom Life Categories",
  addCustomCategory = "Add Category",
  backupRestoreTitle = "Offline Backup & Export",
  backupJsonButton = "Backup JSON",
  restoreJsonButton = "Restore JSON",
  exportCsvButton = "Export Goals & Tasks CSV",
  confirmRestoreTitle = "Restore from backup?",
  confirmRestoreBody = "This will replace current local data with the selected backup file.",
  restoreConfirmAction = "Restore",
  offlineBadge = "100% Offline • Local Storage",
  windLabel = "Gentle Wind",
  birdsLabel = "Songbirds",
  waterLabel = "Flowing Stream",
  rainLabel = "Light Rain",
  insectsLabel = "Night Crickets",
)

val DariStrings = AppStrings(
  appName = "باغ زندگی",
  tagline = "هدف‌های خود را بکارید، جهان خود را بسازید.",
  navHome = "امروز",
  navGarden = "باغ من",
  navPlanner = "کارها",
  navGoals = "اهداف",
  navCalendar = "تقویم",
  navHabits = "عادت‌ها",
  navJournal = "دفترچه",
  navStats = "آمار و مسیر",
  navFocus = "تمرکز",
  navQuotes = "نقل‌قول‌ها",
  navSettings = "تنظیمات",
  openMenu = "باز کردن مینو",
  closeMenu = "بستن مینو",
  moreNav = "مینو",
  welcomeTitle = "به باغ زندگی خوش آمدید",
  welcomeSubtitle = "هر عمل ارزشمند نهالی می‌کارد و هر دستاورد باغ زندهٔ شما را سرسبزتر می‌سازد.",
  chooseLanguage = "زبان مورد نظر",
  chooseCalendar = "نوع تقویم",
  chooseHemisphere = "اقلیم و فصل‌ها",
  chooseTheme = "تم ظاهری",
  chooseGraphics = "کیفیت گرافیک سه‌بعدی",
  reducedMotionLabel = "کاهش حرکت و انیمیشن",
  chooseCategories = "بخش‌های مهم زندگی",
  getStarted = "ورود به باغ",
  plantFirstGoal = "کاشتن اولین هدف",
  next = "ادامه",
  back = "بازگشت",
  homeGreeting = "امروز در باغ آرامش شما",
  homeNextActionTitle = "اقدام واضح بعدی",
  homeNoPendingAction = "همهٔ اولویت‌های امروز انجام شده است. هدف جدیدی بکارید یا یادداشتی بنویسید.",
  homeCustomizeCards = "سفارشی‌سازی کارت‌های خانه",
  homeQuickAccessTitle = "دسترسی سریع",
  homeGardenSummaryTitle = "وضعیت باغ زنده",
  homeDailyQuoteTitle = "نقل‌قول الهام‌بخش روز",
  gardenTitle = "باغ زندهٔ من",
  resetView = "نمای اصلی",
  focusPlant = "تمرکز روی گیاه",
  switch2D = "نمای دوبعدی",
  switch3D = "نمای سه‌بعدی",
  environmentControls = "فضاسازی محیط",
  seasonLabel = "فصل",
  autoSeason = "فصل خودکار",
  timeOfDayLabel = "زمان روز",
  weatherLabel = "هوای شبیه‌سازی‌شده",
  simulatedAmbienceBadge = "فضای شبیه‌سازی‌شده",
  emptyGardenTitle = "چمن‌زار منتظر اولین دانهٔ شماست",
  emptyGardenBody = "یک هدف بسازید و نوع درخت آن را انتخاب کنید تا در این درهٔ آرام ریشه بدواند.",
  tapTreeHint = "برای چرخش بکشید • برای بزرگ‌نمایی زوم کنید • روی درخت لمس کنید",
  growthExplainerTitle = "چگونه فعالیت‌ها باغ شما را می‌سازند",
  growthExplainerBody = "تکمیل کارها و مراحل، هر درخت هدف را از دانه تا تاج شگوفه‌دار رشد می‌دهد. روزهای جاافتاده هرگز باغ شما را خراب نمی‌کند.",
  garden2DAreaAll = "همهٔ بخش‌ها",
  garden2DPlotsLabel = "باغچه‌های موضوعی",
  progressLabel = "پیشرفت",
  growthStageLabel = "مرحلهٔ رشد",
  deadlineLabel = "تاریخ هدف",
  noDeadline = "بدون مهلت",
  completedTasksLabel = "کارهای تکمیل‌شده",
  remainingTasksLabel = "کارهای باقی‌مانده",
  nextMilestoneLabel = "مرحلهٔ بعدی",
  noMilestonesYet = "هنوز مرحله‌ای ثبت نشده",
  openGoalDetails = "جزئیات هدف",
  quickAddTask = "افزودن کار",
  startFocus = "تمرکز",
  lifeCompassTitle = "قطب‌نمای زندگی شخصی",
  visionLabel = "چشم‌انداز درازمدت",
  prioritiesLabel = "اولویت‌های اصلی زندگی",
  valuesLabel = "ارزش‌های بنیادین",
  improvementAreasLabel = "بخش‌های قابل بهبود",
  yearlyAmbitionsLabel = "اهداف سالانه",
  editCompass = "ویرایش قطب‌نما",
  newGoal = "کاشتن هدف",
  allCategories = "همه",
  activeGoals = "فعال",
  archivedGoals = "بایگانی‌شده",
  manualEstimateBadge = "تخمین دستی",
  childGoalsCount = "زیرهدف‌ها",
  createGoalTitle = "کاشتن هدف جدید",
  goalNameHint = "چه چیزی می‌خواهید بسازید؟",
  descriptionHint = "توضیح کوتاه دربارهٔ هدف",
  selectSpecies = "انتخاب نوع درخت یا گیاه",
  selectPeriod = "بازهٔ زمانی هدف",
  parentGoalLabel = "هدف مادر (اختیاری)",
  noneLabel = "هیچ‌کدام",
  targetDateLabel = "تاریخ هدف",
  reflectionQuestionsTitle = "سوال‌های شفاف‌سازی (اختیاری)",
  qWhatAchieve = "۱. چه چیزی می‌خواهم به دست بیاورم؟",
  qWhyImportant = "۲. چرا این هدف برایم مهم است؟",
  qHowKnow = "۳. چگونه بفهمم به آن رسیده‌ام؟",
  qWhenAchieve = "۴. چه وقت می‌خواهم به آن برسم؟",
  qSmallestNext = "۵. کوچک‌ترین قدم بعدی چیست؟",
  qObstacles = "۶. چه موانعی ممکن است پیش بیاید؟",
  qAltPlan = "۷. برنامهٔ جایگزین من چیست؟",
  implementationIntentionLabel = "اگر [موقعیت مشخص] پیش آمد، آنگاه [عمل مشخص] را انجام می‌دهم",
  manualProgressToggle = "ثبت پیشرفت به صورت دستی به جای کارها",
  saveGoal = "ذخیره هدف",
  deleteGoal = "حذف هدف",
  archiveGoal = "بایگانی هدف",
  addMilestone = "افزودن مرحله",
  milestoneTitleHint = "عنوان مرحله",
  milestoneWeightHint = "وزن (مثلاً ۲۰)",
  confirmDeleteTitle = "آیا این مورد حذف شود؟",
  confirmDeleteBody = "دستاوردهای تکمیل‌شده و تاریخچهٔ باغ به صورت مصون حفظ می‌شوند.",
  cancel = "انصراف",
  delete = "حذف",
  save = "ذخیره",
  todayTitle = "برنامهٔ روزانه",
  topThreeTitle = "سه کار بسیار مهم امروز",
  overdueTitle = "کارهای معوقه",
  rescheduleToToday = "انتقال به امروز",
  postponeToTomorrow = "موکول به فردا",
  upcomingTitle = "کارهای پیش‌رو",
  allTasksToday = "کارهای امروز",
  availableTimeLabel = "زمان برنامه‌ریزی‌شده",
  newTask = "کار جدید",
  taskTitleHint = "عنوان کار",
  estimatedMinutesLabel = "مدت تخمینی (دقیقه)",
  taskWeightLabel = "وزن کار",
  linkGoalLabel = "اتصال به هدف",
  markMostImportant = "علامت‌گذاری به عنوان اولویت سه‌گانه",
  completeTask = "تکمیل",
  reopenTask = "بازگشایی",
  skipTask = "رد کردن",
  postponeTask = "به تعویق انداختن",
  cancelTask = "لغو کردن",
  emptyTasksTitle = "برنامهٔ امروز آرام و آزاد است",
  emptyTasksBody = "حداکثر سه اولویت مهم تعیین کنید یا یک قدم کوچک برای هدف‌هایتان بردارید.",
  subtasksLabel = "زیرکارها",
  addSubtaskHint = "افزودن زیرکار",
  monthView = "ماه",
  weekView = "هفته",
  dayView = "روز",
  yearView = "سال",
  timeMachineTitle = "ماشین زمان",
  timeMachineSubtitle = "مرور هر تاریخ از تاریخچهٔ واقعی ذخیره‌شده",
  travelToDate = "مشاهدهٔ تاریخ",
  createTaskForDate = "افزودن کار در این تاریخ",
  tasksCompletedOnDate = "کارهای تکمیل‌شده",
  activeGoalsOnDate = "اهداف فعال",
  journalOnDate = "یادداشت‌های دفترچه",
  legendCompleted = "تکمیل‌شده",
  legendRestDay = "روز استراحت",
  legendPlanned = "برنامه‌ریزی‌شده",
  legendMissed = "معوقه",
  habitsTitle = "عادت‌های روزانه و هفته‌وار",
  newHabit = "عادت جدید",
  habitTitleHint = "نام عادت",
  currentStreak = "ریتم فعلی",
  longestStreak = "بهترین ریتم",
  consistency30d = "پایداری ۳۰ روزه",
  restDayLabel = "روز استراحت",
  markRestDay = "ثبت روز استراحت",
  gentleConsistencyNote = "روزهای استراحت برنامه‌ریزی‌شده زنجیرهٔ شما را حفظ می‌کنند و روزهای جاافتاده دستاوردتان را پاک نمی‌کند.",
  emptyHabitsTitle = "ریتم‌های آرام بسازید",
  emptyHabitsBody = "یک عادت روزانه یا هفته‌وار اضافه کنید تا تداوم خود را دنبال کنید.",
  focusTitle = "خلوت‌گاه تمرکز",
  pomodoroMode = "پومودورو (۲۵ دقیقه)",
  customTimerMode = "تایمر سفارشی",
  startSession = "شروع تمرکز",
  pauseSession = "توقف",
  resumeSession = "ادامه",
  finishSession = "تکمیل جلسه",
  selectTaskOptional = "انتخاب کار (اختیاری)",
  natureSoundsTitle = "صداهای طبیعت",
  recentSessionsTitle = "جلسه‌های اخیر تمرکز",
  minutesUnit = "دقیقه",
  journalTitle = "دفترچهٔ باغ",
  newEntry = "نوشتن یادداشت",
  searchJournalHint = "جستجو در یادداشت‌های خصوصی...",
  moodTagLabel = "حالت روحی",
  tagsHint = "برچسب‌ها (با کامه جدا کنید)",
  gratitudeHint = "یادداشت قدردانی (اختیاری)",
  journalContentHint = "آزادانه بنویسید — به صورت خصوصی در دستگاه شما ذخیره می‌شود",
  emptyJournalTitle = "دفترچهٔ خصوصی شما هنوز خالی است",
  emptyJournalBody = "تاملات، قدردانی‌ها یا خاطرات دستاوردهایتان را آفلاین ثبت کنید.",
  exportJournal = "خروجی",
  statisticsTitle = "آمار و مسیر خاطرات",
  gentleInsightsTitle = "بینش‌های ملایم",
  memoryPathTitle = "مسیر خاطرات",
  dailyCompletionChart = "روند کارهای تکمیل‌شده",
  weeklyTrendChart = "روند نرخ تکمیل (٪)",
  goalCompletionStats = "توزیع پیشرفت اهداف",
  habitHeatmapTitle = "نقشهٔ فعالیت و عادت‌ها",
  focusStatsLabel = "زمان تمرکز",
  searchMemoryHint = "فیلتر خاطرات...",
  chartNoDataTip = "با ثبت کارها، عادت‌ها یا تمرکز، الگوهای واقعی شما اینجا نمایش داده می‌شود.",
  rangeAllLabel = "همه",
  periodCompareTitle = "مقایسهٔ بازه‌ها",
  vsPreviousPeriod = "نسبت به دورهٔ قبل",
  tapChartHint = "برای مشاهدهٔ جزئیات روی نمودار لمس کنید",
  goalsCompletedSlice = "تکمیل‌شده",
  goalsGrowingSlice = "در حال رشد",
  goalsSeedSlice = "دانهٔ تازه",
  habitConsistencyBarTitle = "تداوم و ریتم عادت‌ها",
  heatmapLess = "کم",
  heatmapMore = "زیاد",
  quotesTitle = "کتابخانهٔ حکمت روزانه",
  dailyQuoteCardTitle = "نقل‌قول امروز",
  favoriteQuotesTab = "علاقه‌مندی‌ها",
  quoteHistoryTab = "تاریخچه",
  browseQuotesTab = "همهٔ موضوعات",
  hiddenQuotesLabel = "پنهان‌شده",
  hideQuoteAction = "پنهان کردن",
  unhideQuoteAction = "بازگرداندن",
  nextQuoteAction = "نقل‌قول تازه",
  quoteUnattributedLabel = "بدون منبع مشخص",
  quoteNotificationTitle = "اعلان نقل‌قول روزانه",
  quoteLanguageLabel = "زبان نقل‌قول",
  quoteFrequencyLabel = "زمان‌بندی اعلان",
  quoteTimeLabel = "ساعت ارسال",
  quoteTopicsLabel = "موضوعات مورد علاقه",
  notificationDeniedWarning = "اجازهٔ اعلان در تنظیمات سیستم غیرفعال است.",
  openNotificationSettings = "تنظیمات سیستم",
  batteryDeliveryNote = "اندروید ممکن است زمان دقیق اعلان‌های پس‌زمینه را برای حفظ بطری کمی جابه‌جا کند.",
  settingsTitle = "تنظیمات باغ",
  languageLabel = "زبان رابط کاربری",
  calendarLabel = "نمایش تقویم",
  themeLabel = "تم ظاهری",
  systemDefaultThemeTitle = "پیش‌فرض سیستم",
  systemDefaultThemeDesc = "به‌صورت خودکار بر اساس حالت روشن یا تاریک دستگاه تغییر می‌کند.",
  lightThemesGroup = "تم‌های روشن",
  darkThemesGroup = "تم‌های تاریک",
  applyThemeAction = "اعمال تم",
  previewingThemeBadge = "پیش‌نمایش زنده",
  graphicsProfileLabel = "کیفیت گرافیک سه‌بعدی",
  hemisphereLabel = "اقلیم و نیم‌کره",
  use2DFallbackLabel = "استفاده از باغ دوبعدی",
  notificationsLabel = "یادآور کارها و عادت‌ها",
  soundMasterLabel = "صدای محیطی طبیعت",
  hapticsLabel = "بازخورد لمسی ملایم",
  customCategoriesTitle = "بخش‌های سفارشی زندگی",
  addCustomCategory = "افزودن بخش",
  backupRestoreTitle = "پشتیبان‌گیری و بازیابی آفلاین",
  backupJsonButton = "پشتیبان JSON",
  restoreJsonButton = "بازیابی JSON",
  exportCsvButton = "خروجی CSV اهداف و کارها",
  confirmRestoreTitle = "بازیابی از نسخهٔ پشتیبان؟",
  confirmRestoreBody = "داده‌های فعلی دستگاه با فایل پشتیبان انتخاب‌شده جایگزین خواهد شد.",
  restoreConfirmAction = "بازیابی",
  offlineBadge = "کاملاً آفلاین • ذخیرهٔ محلی",
  windLabel = "نسیم ملایم",
  birdsLabel = "پرندگان آوازخوان",
  waterLabel = "جویبار روان",
  rainLabel = "باران ملایم",
  insectsLabel = "جیرجیرک شب",
)

val LocalAppStrings = staticCompositionLocalOf { EnglishStrings }

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
  AppLanguage.ENGLISH -> EnglishStrings
  AppLanguage.DARI -> DariStrings
}
