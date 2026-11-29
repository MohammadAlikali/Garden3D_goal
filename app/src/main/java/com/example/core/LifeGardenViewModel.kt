package com.example.core

import android.app.Application
import android.content.res.Configuration
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LifeGardenApp
import com.example.calendar.SolarHijriCalendar
import com.example.database.*
import com.example.models.*
import com.example.quotes.QuoteNotificationWorker
import com.example.ui.theme.resolveEffectiveThemeId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalTime

data class FocusTimerState(
  val isRunning: Boolean = false,
  val isPaused: Boolean = false,
  val isPomodoro: Boolean = true,
  val plannedMinutes: Int = 25,
  val remainingSeconds: Int = 25 * 60,
  val elapsedSeconds: Int = 0,
  val linkedTaskId: Long? = null,
  val linkedGoalId: Long? = null,
  val sessionStartedWallMillis: Long = 0L,
  val lastResumedRealtimeMs: Long = 0L,
  val accumulatedActiveMs: Long = 0L,
)

data class MainUiState(
  val settings: UserSettings = UserSettings(),
  val compass: LifeCompassEntity = LifeCompassEntity(),
  val customCategories: List<CustomCategoryEntity> = emptyList(),
  val goals: List<GoalEntity> = emptyList(),
  val milestones: List<MilestoneEntity> = emptyList(),
  val tasks: List<TaskEntity> = emptyList(),
  val habits: List<HabitEntity> = emptyList(),
  val habitLogs: List<HabitLogEntity> = emptyList(),
  val journalEntries: List<JournalEntryEntity> = emptyList(),
  val focusSessions: List<FocusSessionEntity> = emptyList(),
  val completionRecords: List<CompletionRecordEntity> = emptyList(),
  val achievements: List<AchievementEntity> = emptyList(),
  val snapshots: List<GardenSnapshotEntity> = emptyList(),
  val quoteCatalog: List<MotivationalQuote> = emptyList(),
  val quoteStates: List<QuoteStateEntity> = emptyList(),
  val dailyQuote: MotivationalQuote? = null,
  val goalProgressMap: Map<Long, GoalProgressResult> = emptyMap(),
  val habitStatsMap: Map<Long, HabitStats> = emptyMap(),
  val gardenSceneState: GardenSceneState = GardenSceneState(),
  val gentleInsights: List<GentleInsight> = emptyList(),
  val memoryMarkers: List<MemoryMarker> = emptyList(),
  val todayEpochDay: Long = SolarHijriCalendar.todayEpochDay(),
  val isLoaded: Boolean = false,
)

class LifeGardenViewModel(application: Application) : AndroidViewModel(application) {

  private val app = application as LifeGardenApp
  private val repo = app.repository
  private val prefs = app.preferencesRepository
  private val quoteRepo = app.quoteRepository
  private val soundEngine = app.soundEngine

  private val _focusState = MutableStateFlow(FocusTimerState())
  val focusState: StateFlow<FocusTimerState> = _focusState.asStateFlow()

  private val _statusMessage = MutableStateFlow<String?>(null)
  val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

  private val _selectedDailyQuote = MutableStateFlow<MotivationalQuote?>(null)
  private val quoteCatalogCache: List<MotivationalQuote> by lazy { quoteRepo.loadQuotes() }

  // Combine reactive flows cleanly in two stages to avoid arity limits
  private val coreDataFlow = combine(
    prefs.settingsFlow,
    repo.compassFlow,
    repo.customCategoriesFlow,
    repo.goalsFlow,
    repo.milestonesFlow,
  ) { settings, compass, categories, goals, milestones ->
    CoreBundle(settings, compass ?: LifeCompassEntity(), categories, goals, milestones)
  }

  private val activityDataFlow = combine(
    repo.tasksFlow,
    repo.habitsFlow,
    repo.habitLogsFlow,
    repo.journalFlow,
    repo.focusSessionsFlow,
  ) { tasks, habits, logs, journal, focus ->
    ActivityBundle(tasks, habits, logs, journal, focus)
  }

  private val historyDataFlow = combine(
    repo.completionRecordsFlow,
    repo.achievementsFlow,
    repo.snapshotsFlow,
    repo.quoteStatesFlow,
    _selectedDailyQuote,
  ) { completions, achievements, snapshots, quoteStates, selectedQuote ->
    HistoryBundle(completions, achievements, snapshots, quoteStates, selectedQuote)
  }

  val uiState: StateFlow<MainUiState> = combine(
    coreDataFlow,
    activityDataFlow,
    historyDataFlow,
  ) { core, act, hist ->
    val today = SolarHijriCalendar.todayEpochDay()
    val progressMap = core.goals.associate { goal ->
      goal.id to ProgressEngine.computeGoalProgress(
        goal = goal,
        allGoals = core.goals,
        allMilestones = core.milestones,
        allTasks = act.tasks,
        todayEpochDay = today,
      )
    }

    val habitStats = act.habits.associate { h ->
      h.id to ProgressEngine.computeHabitStats(h, act.habitLogs, today)
    }

    val effectiveSeason = if (core.settings.autoSeason) {
      SolarHijriCalendar.currentSeasonForHemisphere(today, core.settings.hemisphere)
    } else {
      core.settings.manualSeason
    }

    val effectiveHour = core.settings.timeOfDayPreset.normalizedHour ?: run {
      val now = LocalTime.now()
      now.hour + now.minute / 60f
    }

    val plantNodes = core.goals
      .filter { !it.isArchived || it.isCompleted }
      .map { g ->
        val prog = progressMap[g.id]
        val completed = prog?.completedTasksCount ?: 0
        val eligible = prog?.eligibleTasksCount ?: 0
        GardenPlantNode(
          goalId = g.id,
          title = g.title,
          categoryKey = g.categoryKey,
          customCategoryName = g.customCategoryName,
          species = g.species,
          growthStage = prog?.growthStage ?: GrowthStage.SEED,
          progressPercent = prog?.progressPercent ?: 0f,
          isCompleted = g.isCompleted,
          isArchived = g.isArchived,
          targetDateEpochDay = g.targetDateEpochDay,
          completedTasks = completed,
          remainingTasks = (eligible - completed).coerceAtLeast(0),
          nextMilestoneTitle = prog?.nextMilestoneTitle,
          worldX = g.gardenX,
          worldZ = g.gardenZ,
        )
      }

    val goalById = core.goals.associateBy { it.id }
    val markers = hist.achievements.map { ach ->
      val g = ach.goalId?.let { goalById[it] }
      val note = act.journal.firstOrNull { it.goalId == ach.goalId }?.content ?: ach.description
      MemoryMarker(
        id = ach.id,
        title = ach.title,
        dateEpochDay = ach.dateEpochDay,
        goalId = ach.goalId,
        goalTitle = g?.title,
        milestoneTitle = ach.milestoneId?.let { mid -> core.milestones.find { it.id == mid }?.title },
        note = note,
        species = g?.species ?: GoalSpecies.OAK,
      )
    }

    val insights = GentleInsightEngine.generateInsights(
      goals = core.goals,
      tasks = act.tasks,
      habits = act.habits,
      habitLogs = act.habitLogs,
      focusSessions = act.focusSessions,
      todayEpochDay = today,
    )

    val resolvedGraphics = if (core.settings.graphicsProfile == GraphicsProfile.AUTO) {
      UserPreferencesRepository.resolveHardwareGraphicsProfile()
    } else {
      core.settings.graphicsProfile
    }

    val systemIsDark = (app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
      Configuration.UI_MODE_NIGHT_YES
    val resolvedTheme = resolveEffectiveThemeId(
      themeMode = core.settings.themeMode,
      explicitThemeId = core.settings.themeId,
      systemLightThemeId = core.settings.systemLightThemeId,
      systemDarkThemeId = core.settings.systemDarkThemeId,
      systemIsDark = systemIsDark,
    )

    val resolvedDailyQuote = hist.selectedQuote
      ?: hist.quoteStates
        .filter { it.lastShownEpochDay == today && !it.isHidden }
        .maxByOrNull { it.lastShownAtMillis ?: 0L }
        ?.let { st -> quoteCatalogCache.find { it.id == st.quoteId } }
      ?: quoteCatalogCache.firstOrNull()

    MainUiState(
      settings = core.settings,
      compass = core.compass,
      customCategories = core.categories,
      goals = core.goals,
      milestones = core.milestones,
      tasks = act.tasks,
      habits = act.habits,
      habitLogs = act.habitLogs,
      journalEntries = act.journal,
      focusSessions = act.focusSessions,
      completionRecords = hist.completions,
      achievements = hist.achievements,
      snapshots = hist.snapshots,
      quoteCatalog = quoteCatalogCache,
      quoteStates = hist.quoteStates,
      dailyQuote = resolvedDailyQuote,
      goalProgressMap = progressMap,
      habitStatsMap = habitStats,
      gardenSceneState = GardenSceneState(
        plants = plantNodes,
        memoryMarkerCount = markers.size,
        season = effectiveSeason,
        normalizedHour = effectiveHour,
        weatherMode = core.settings.weatherMode,
        graphicsProfile = resolvedGraphics,
        reducedMotion = core.settings.reducedMotion,
        effectiveThemeId = resolvedTheme,
      ),
      gentleInsights = insights,
      memoryMarkers = markers,
      todayEpochDay = today,
      isLoaded = true,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = MainUiState(),
  )

  init {
    viewModelScope.launch {
      prefs.settingsFlow.collect { s ->
        soundEngine.updateSettings(s)
        if (_selectedDailyQuote.value == null) {
          val topics = QuoteNotificationWorker.parseTopicsCsv(s.quoteTopicsCsv)
          _selectedDailyQuote.value = quoteRepo.getOrPickDailyQuote(topics)
        }
      }
    }
    viewModelScope.launch {
      while (true) {
        delay(500L)
        tickFocusTimer()
      }
    }
  }

  override fun onCleared() {
    soundEngine.stop()
    super.onCleared()
  }

  fun clearMessage() {
    _statusMessage.value = null
  }

  fun updateSettings(transform: (UserSettings) -> UserSettings) {
    viewModelScope.launch {
      var updatedSnapshot: UserSettings? = null
      prefs.updateSettings { prev ->
        transform(prev).also { updatedSnapshot = it }
      }
      updatedSnapshot?.let { QuoteNotificationWorker.scheduleNext(app, it) }
    }
  }

  fun completeOnboarding(initialCategories: List<String>) {
    viewModelScope.launch {
      prefs.updateSettings { it.copy(onboardingCompleted = true) }
      if (initialCategories.isNotEmpty()) {
        val current = uiState.value.compass
        repo.saveCompass(current.copy(prioritiesCsv = initialCategories.joinToString(", ")))
      }
    }
  }

  fun saveCompass(compass: LifeCompassEntity) {
    viewModelScope.launch { repo.saveCompass(compass) }
  }

  fun addCustomCategory(name: String) {
    viewModelScope.launch { repo.addCustomCategory(name) }
  }

  fun deleteCustomCategory(id: Long) {
    viewModelScope.launch { repo.deleteCustomCategory(id) }
  }

  fun createGoal(
    goal: GoalEntity,
    initialMilestones: List<Pair<String, Float>> = emptyList(),
    onCreated: ((Long) -> Unit)? = null,
  ) {
    viewModelScope.launch {
      val id = repo.createGoal(goal, initialMilestones)
      onCreated?.invoke(id)
    }
  }

  fun updateGoal(goal: GoalEntity) {
    viewModelScope.launch { repo.updateGoal(goal) }
  }

  fun archiveGoal(goalId: Long, archived: Boolean) {
    viewModelScope.launch { repo.archiveGoal(goalId, archived) }
  }

  fun deleteGoal(goalId: Long) {
    viewModelScope.launch { repo.deleteGoal(goalId) }
  }

  fun addMilestone(goalId: Long, title: String, weight: Float, targetDateEpochDay: Long? = null) {
    viewModelScope.launch { repo.addMilestone(goalId, title, weight, targetDateEpochDay) }
  }

  fun toggleMilestone(milestone: MilestoneEntity) {
    viewModelScope.launch { repo.toggleMilestoneCompleted(milestone) }
  }

  fun deleteMilestone(id: Long) {
    viewModelScope.launch { repo.deleteMilestone(id) }
  }

  fun upsertTask(task: TaskEntity) {
    viewModelScope.launch {
      val id = repo.upsertTask(task)
      if (uiState.value.settings.notificationsEnabled && task.reminderMinutesBefore != null) {
        val delayMin = (task.reminderMinutesBefore).coerceAtLeast(1).toLong()
        ReminderWorker.scheduleReminder(
          context = app,
          uniqueTag = "task_reminder_$id",
          delayMinutes = delayMin,
          title = task.title,
          body = "Life Garden reminder",
        )
      }
    }
  }

  fun setTaskStatus(task: TaskEntity, status: TaskStatus) {
    viewModelScope.launch { repo.setTaskStatus(task, status) }
  }

  fun rescheduleTask(task: TaskEntity, newEpochDay: Long) {
    viewModelScope.launch { repo.rescheduleTask(task, newEpochDay) }
  }

  fun postponeTaskToTomorrow(task: TaskEntity) {
    viewModelScope.launch {
      repo.postponeTaskToTomorrow(task, SolarHijriCalendar.todayEpochDay())
    }
  }

  fun deleteTask(task: TaskEntity) {
    viewModelScope.launch { repo.deleteTask(task) }
  }

  fun addHabit(habit: HabitEntity) {
    viewModelScope.launch {
      repo.addHabit(habit)
      val reminderMin = habit.reminderMinutes
      if (uiState.value.settings.notificationsEnabled && reminderMin != null) {
        val now = java.util.Calendar.getInstance()
        val nowMin = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE)
        val delayMin = if (reminderMin > nowMin) {
          (reminderMin - nowMin).toLong()
        } else {
          (24 * 60 - nowMin + reminderMin).toLong()
        }.coerceAtLeast(1L)
        ReminderWorker.scheduleReminder(
          context = app,
          uniqueTag = "habit_reminder_${habit.title.hashCode()}",
          delayMinutes = delayMin,
          title = habit.title,
          body = "Life Garden habit rhythm",
        )
      }
    }
  }

  fun toggleHabitForDay(habitId: Long, epochDay: Long) {
    viewModelScope.launch { repo.toggleHabitForDay(habitId, epochDay) }
  }

  fun setHabitDayStatus(habitId: Long, epochDay: Long, status: HabitLogStatus?) {
    viewModelScope.launch { repo.setHabitDayStatus(habitId, epochDay, status) }
  }

  fun deleteHabit(habitId: Long) {
    viewModelScope.launch { repo.deleteHabit(habitId) }
  }

  fun refreshDailyQuote() {
    viewModelScope.launch {
      val topics = QuoteNotificationWorker.parseTopicsCsv(uiState.value.settings.quoteTopicsCsv)
      val picked = quoteRepo.pickFreshQuote(topics, _selectedDailyQuote.value?.id)
      if (picked != null) _selectedDailyQuote.value = picked
    }
  }

  fun selectQuoteById(quoteId: String) {
    quoteCatalogCache.find { it.id == quoteId }?.let { found ->
      _selectedDailyQuote.value = found
    }
  }

  fun toggleQuoteFavorite(quoteId: String) {
    viewModelScope.launch { repo.toggleQuoteFavorite(quoteId) }
  }

  fun setQuoteHidden(quoteId: String, hidden: Boolean) {
    viewModelScope.launch {
      repo.setQuoteHidden(quoteId, hidden)
      if (hidden && _selectedDailyQuote.value?.id == quoteId) {
        val topics = QuoteNotificationWorker.parseTopicsCsv(uiState.value.settings.quoteTopicsCsv)
        _selectedDailyQuote.value = quoteRepo.pickFreshQuote(topics, quoteId)
      }
    }
  }

  fun upsertJournalEntry(entry: JournalEntryEntity) {
    viewModelScope.launch { repo.upsertJournalEntry(entry) }
  }

  fun deleteJournalEntry(id: Long) {
    viewModelScope.launch { repo.deleteJournalEntry(id) }
  }

  // Lifecycle-accurate Focus Timer
  fun configureFocus(plannedMinutes: Int, isPomodoro: Boolean, taskId: Long?, goalId: Long?) {
    val cur = _focusState.value
    if (cur.isRunning) return
    _focusState.value = FocusTimerState(
      isPomodoro = isPomodoro,
      plannedMinutes = plannedMinutes.coerceIn(1, 180),
      remainingSeconds = plannedMinutes.coerceIn(1, 180) * 60,
      linkedTaskId = taskId,
      linkedGoalId = goalId,
    )
  }

  fun startFocus() {
    val cur = _focusState.value
    val nowRt = SystemClock.elapsedRealtime()
    _focusState.value = cur.copy(
      isRunning = true,
      isPaused = false,
      sessionStartedWallMillis = if (cur.sessionStartedWallMillis == 0L) System.currentTimeMillis() else cur.sessionStartedWallMillis,
      lastResumedRealtimeMs = nowRt,
    )
  }

  fun pauseFocus() {
    val cur = _focusState.value
    if (!cur.isRunning || cur.isPaused) return
    val delta = (SystemClock.elapsedRealtime() - cur.lastResumedRealtimeMs).coerceAtLeast(0L)
    _focusState.value = cur.copy(
      isPaused = true,
      accumulatedActiveMs = cur.accumulatedActiveMs + delta,
    )
  }

  fun resumeFocus() {
    val cur = _focusState.value
    if (!cur.isRunning || !cur.isPaused) return
    _focusState.value = cur.copy(
      isPaused = false,
      lastResumedRealtimeMs = SystemClock.elapsedRealtime(),
    )
  }

  fun finishFocus(completedNaturally: Boolean = false) {
    val cur = _focusState.value
    if (!cur.isRunning && cur.elapsedSeconds == 0) return
    val totalMs = cur.accumulatedActiveMs +
      if (cur.isRunning && !cur.isPaused) (SystemClock.elapsedRealtime() - cur.lastResumedRealtimeMs).coerceAtLeast(0L) else 0L
    val seconds = (totalMs / 1000L).toInt().coerceAtLeast(cur.elapsedSeconds)
    if (seconds >= 10) {
      viewModelScope.launch {
        repo.recordFocusSession(
          FocusSessionEntity(
            taskId = cur.linkedTaskId,
            goalId = cur.linkedGoalId,
            plannedMinutes = cur.plannedMinutes,
            actualSeconds = seconds,
            isPomodoro = cur.isPomodoro,
            completed = completedNaturally || seconds >= cur.plannedMinutes * 60,
            startedAtMillis = cur.sessionStartedWallMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
            endedAtMillis = System.currentTimeMillis(),
            dateEpochDay = SolarHijriCalendar.todayEpochDay(),
          ),
        )
      }
    }
    _focusState.value = FocusTimerState(
      isPomodoro = cur.isPomodoro,
      plannedMinutes = cur.plannedMinutes,
      remainingSeconds = cur.plannedMinutes * 60,
      linkedTaskId = cur.linkedTaskId,
      linkedGoalId = cur.linkedGoalId,
    )
  }

  private fun tickFocusTimer() {
    val cur = _focusState.value
    if (!cur.isRunning || cur.isPaused) return
    val activeMs = cur.accumulatedActiveMs + (SystemClock.elapsedRealtime() - cur.lastResumedRealtimeMs).coerceAtLeast(0L)
    val elapsed = (activeMs / 1000L).toInt()
    val totalTarget = cur.plannedMinutes * 60
    val remaining = (totalTarget - elapsed).coerceAtLeast(0)
    if (remaining == 0) {
      _focusState.value = cur.copy(elapsedSeconds = totalTarget, remainingSeconds = 0)
      finishFocus(completedNaturally = true)
    } else {
      _focusState.value = cur.copy(elapsedSeconds = elapsed, remainingSeconds = remaining)
    }
  }

  fun buildTimeMachineSnapshot(epochDay: Long): TimeMachineSnapshot {
    val state = uiState.value
    val completedTasks = state.tasks.filter {
      it.status == TaskStatus.COMPLETED &&
        (it.completedAtMillis?.let { ms -> SolarHijriCalendar.epochDayFromMillis(ms) == epochDay } ?: (it.dateEpochDay == epochDay))
    }
    val activeGoals = state.goals.filter {
      it.startDateEpochDay <= epochDay && (!it.isCompleted || (it.completedAtMillis?.let { ms -> SolarHijriCalendar.epochDayFromMillis(ms) >= epochDay } ?: true))
    }
    val journal = state.journalEntries.filter { it.dateEpochDay == epochDay }
    val milestonesCount = state.milestones.count {
      it.isCompleted && it.completedAtMillis?.let { ms -> SolarHijriCalendar.epochDayFromMillis(ms) == epochDay } == true
    }
    val achievementsCount = state.achievements.count { it.dateEpochDay == epochDay }
    val snapshotProgress = state.snapshots.firstOrNull { it.dateEpochDay == epochDay }?.overallProgress
      ?: state.completionRecords.filter { it.dateEpochDay <= epochDay }.maxByOrNull { it.timestampMillis }?.progressSnapshot
      ?: 0f

    return TimeMachineSnapshot(
      dateEpochDay = epochDay,
      completedTasksCount = completedTasks.size,
      completedTaskTitles = completedTasks.map { it.title },
      activeGoalsCount = activeGoals.size,
      activeGoalTitles = activeGoals.map { it.title },
      journalEntriesCount = journal.size,
      journalHighlights = journal.map { if (it.title.isNotBlank()) "${it.title}: ${it.content}" else it.content },
      milestonesCompletedCount = milestonesCount,
      achievementsUnlockedCount = achievementsCount,
      overallProgressPercent = snapshotProgress,
    )
  }

  suspend fun exportJsonBackup(): String = repo.exportJsonBackup()

  suspend fun exportCsv(): String = repo.exportCsv()

  fun validateBackup(raw: String): Result<LifeGardenBackupPayload> = repo.validateJsonBackup(raw)

  fun restoreBackup(payload: LifeGardenBackupPayload) {
    viewModelScope.launch {
      repo.restoreJsonBackup(payload)
      _statusMessage.value = "Backup restored"
    }
  }

  private data class CoreBundle(
    val settings: UserSettings,
    val compass: LifeCompassEntity,
    val categories: List<CustomCategoryEntity>,
    val goals: List<GoalEntity>,
    val milestones: List<MilestoneEntity>,
  )

  private data class ActivityBundle(
    val tasks: List<TaskEntity>,
    val habits: List<HabitEntity>,
    val habitLogs: List<HabitLogEntity>,
    val journal: List<JournalEntryEntity>,
    val focusSessions: List<FocusSessionEntity>,
  )

  private data class HistoryBundle(
    val completions: List<CompletionRecordEntity>,
    val achievements: List<AchievementEntity>,
    val snapshots: List<GardenSnapshotEntity>,
    val quoteStates: List<QuoteStateEntity>,
    val selectedQuote: MotivationalQuote?,
  )
}
