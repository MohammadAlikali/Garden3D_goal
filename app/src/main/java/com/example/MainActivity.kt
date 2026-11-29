package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.core.FocusTimerState
import com.example.core.LifeGardenBackupPayload
import com.example.core.LifeGardenViewModel
import com.example.core.MainUiState
import com.example.core.UserPreferencesRepository
import com.example.localization.LocalAppStrings
import com.example.localization.stringsFor
import com.example.models.ThemePreferenceMode
import com.example.models.UserSettings
import com.example.navigation.AppRoute
import com.example.quotes.QuoteNotificationWorker
import com.example.ui.glass.DrawerNavItem
import com.example.ui.glass.GlassNavigationBar
import com.example.ui.glass.GlassSideDrawer
import com.example.ui.glass.LifeGardenBackdrop
import com.example.ui.screens.*
import com.example.ui.theme.LifeGardenTheme
import com.example.ui.theme.LocalLifeGardenTokens
import com.example.ui.theme.rememberEffectiveThemeId
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private val pendingQuoteIdState = mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    pendingQuoteIdState.value = intent?.getStringExtra(QuoteNotificationWorker.EXTRA_OPEN_QUOTE_ID)

    setContent {
      val vm: LifeGardenViewModel = viewModel()
      val deepLinkQuoteId by pendingQuoteIdState
      LifeGardenRoot(
        vm = vm,
        pendingQuoteId = deepLinkQuoteId,
        onConsumePendingQuoteId = { pendingQuoteIdState.value = null },
      )
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    intent.getStringExtra(QuoteNotificationWorker.EXTRA_OPEN_QUOTE_ID)?.let { qid ->
      pendingQuoteIdState.value = qid
    }
  }
}

private data class NavDestinationItem(
  val route: AppRoute,
  val label: String,
  val icon: ImageVector,
  val testTag: String,
)

@Composable
fun LifeGardenRoot(
  vm: LifeGardenViewModel,
  pendingQuoteId: String? = null,
  onConsumePendingQuoteId: () -> Unit = {},
) {
  val context = LocalContext.current
  val startupCache = remember { UserPreferencesRepository(context).readStartupCache() }
  val uiState by vm.uiState.collectAsStateWithLifecycle()
  val focusState by vm.focusState.collectAsStateWithLifecycle()

  // Use synchronous startup cache before first DataStore emission to eliminate theme/language flash
  val effectiveSettings = if (uiState.isLoaded) {
    uiState.settings
  } else {
    uiState.settings.copy(
      themeMode = startupCache.themeMode,
      themeId = startupCache.themeId,
      systemLightThemeId = startupCache.systemLightThemeId,
      systemDarkThemeId = startupCache.systemDarkThemeId,
      language = startupCache.language,
    )
  }

  val appStrings = remember(effectiveSettings.language) { stringsFor(effectiveSettings.language) }
  val layoutDir = if (effectiveSettings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  val resolvedThemeId = rememberEffectiveThemeId(effectiveSettings)

  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  var showGoalWizard by remember { mutableStateOf(false) }
  var preselectedGoalForNewTask by remember { mutableStateOf<Long?>(null) }
  var preselectedGoalForFocus by remember { mutableStateOf<Long?>(null) }
  var pendingRestorePayload by remember { mutableStateOf<LifeGardenBackupPayload?>(null) }
  var pendingJournalExportText by remember { mutableStateOf("") }

  // Storage Access Framework Launchers (zero broad storage permissions needed)
  val exportJsonLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/json"),
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        runCatching {
          val content = vm.exportJsonBackup()
          context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
        }.onSuccess {
          snackbarHostState.showSnackbar("JSON backup saved")
        }.onFailure {
          snackbarHostState.showSnackbar("Backup failed")
        }
      }
    }
  }

  val exportCsvLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("text/csv"),
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        runCatching {
          val csv = vm.exportCsv()
          context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
        }.onSuccess {
          snackbarHostState.showSnackbar("CSV exported")
        }
      }
    }
  }

  val exportJournalLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("text/plain"),
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        runCatching {
          context.contentResolver.openOutputStream(uri)?.use {
            it.write(pendingJournalExportText.toByteArray())
          }
        }.onSuccess {
          snackbarHostState.showSnackbar("Journal exported")
        }
      }
    }
  }

  val importJsonLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument(),
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        val raw = runCatching {
          context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (raw != null) {
          vm.validateBackup(raw)
            .onSuccess { pendingRestorePayload = it }
            .onFailure { snackbarHostState.showSnackbar("Invalid backup file") }
        }
      }
    }
  }

  CompositionLocalProvider(
    LocalAppStrings provides appStrings,
    LocalLayoutDirection provides layoutDir,
  ) {
    LifeGardenTheme(themeId = resolvedThemeId, language = effectiveSettings.language) {
      if (!uiState.isLoaded) {
        LifeGardenBackdrop {
          Box(modifier = Modifier.fillMaxSize())
        }
        return@LifeGardenTheme
      }

      if (!effectiveSettings.onboardingCompleted) {
        OnboardingScreen(
          settings = effectiveSettings,
          onUpdateSettings = vm::updateSettings,
          onFinish = { cats, plantFirst ->
            vm.completeOnboarding(cats)
            if (plantFirst) showGoalWizard = true
          },
        )
        return@LifeGardenTheme
      }

      LifeGardenAppShell(
        uiState = uiState,
        focusState = focusState,
        snackbarHostState = snackbarHostState,
        pendingQuoteId = pendingQuoteId,
        onConsumePendingQuoteId = onConsumePendingQuoteId,
        preselectedGoalForNewTask = preselectedGoalForNewTask,
        onSetPreselectedGoalForNewTask = { preselectedGoalForNewTask = it },
        preselectedGoalForFocus = preselectedGoalForFocus,
        onSetPreselectedGoalForFocus = { preselectedGoalForFocus = it },
        onOpenGoalWizard = { showGoalWizard = true },
        onBackupJson = { exportJsonLauncher.launch("life_garden_backup.json") },
        onRestoreJsonRequest = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
        onExportCsv = { exportCsvLauncher.launch("life_garden_export.csv") },
        onExportJournalText = { txt ->
          pendingJournalExportText = txt
          exportJournalLauncher.launch("life_garden_journal.txt")
        },
        pendingRestorePayload = pendingRestorePayload,
        onConfirmRestore = {
          pendingRestorePayload?.let { vm.restoreBackup(it) }
          pendingRestorePayload = null
        },
        onDismissRestore = { pendingRestorePayload = null },
        vm = vm,
      )

      if (showGoalWizard) {
        GoalWizardDialog(
          existingGoals = uiState.goals,
          customCategories = uiState.customCategories,
          todayEpochDay = uiState.todayEpochDay,
          onDismiss = { showGoalWizard = false },
          onSave = { goal, milestones ->
            vm.createGoal(goal, milestones)
            showGoalWizard = false
          },
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LifeGardenAppShell(
  uiState: MainUiState,
  focusState: FocusTimerState,
  snackbarHostState: SnackbarHostState,
  pendingQuoteId: String? = null,
  onConsumePendingQuoteId: () -> Unit = {},
  preselectedGoalForNewTask: Long?,
  onSetPreselectedGoalForNewTask: (Long?) -> Unit,
  preselectedGoalForFocus: Long?,
  onSetPreselectedGoalForFocus: (Long?) -> Unit,
  onOpenGoalWizard: () -> Unit,
  onBackupJson: () -> Unit,
  onRestoreJsonRequest: () -> Unit,
  onExportCsv: () -> Unit,
  onExportJournalText: (String) -> Unit,
  pendingRestorePayload: LifeGardenBackupPayload?,
  onConfirmRestore: () -> Unit,
  onDismissRestore: () -> Unit,
  vm: LifeGardenViewModel,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalLifeGardenTokens.current
  val settings = uiState.settings
  val scope = rememberCoroutineScope()

  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDest = backStackEntry?.destination
  val drawerState = rememberDrawerState(DrawerValue.Closed)

  val primaryNavItems = remember(strings) {
    listOf(
      NavDestinationItem(AppRoute.Home, strings.navHome, Icons.Rounded.Home, "nav_home"),
      NavDestinationItem(AppRoute.Garden, strings.navGarden, Icons.Rounded.Park, "nav_garden"),
      NavDestinationItem(AppRoute.Planner, strings.navPlanner, Icons.Rounded.Today, "nav_planner"),
      NavDestinationItem(AppRoute.Goals, strings.navGoals, Icons.Rounded.Flag, "nav_goals"),
    )
  }

  val allDrawerItems = remember(strings) {
    listOf(
      DrawerNavItem(AppRoute.Home, strings.navHome, Icons.Rounded.Home, "drawer_home"),
      DrawerNavItem(AppRoute.Garden, strings.navGarden, Icons.Rounded.Park, "drawer_garden"),
      DrawerNavItem(AppRoute.Planner, strings.navPlanner, Icons.Rounded.Today, "drawer_planner"),
      DrawerNavItem(AppRoute.Goals, strings.navGoals, Icons.Rounded.Flag, "drawer_goals"),
      DrawerNavItem(AppRoute.Calendar, strings.navCalendar, Icons.Rounded.CalendarMonth, "drawer_calendar"),
      DrawerNavItem(AppRoute.Habits, strings.navHabits, Icons.Rounded.Spa, "drawer_habits"),
      DrawerNavItem(AppRoute.Focus, strings.navFocus, Icons.Rounded.Timer, "drawer_focus"),
      DrawerNavItem(AppRoute.Journal, strings.navJournal, Icons.Rounded.MenuBook, "drawer_journal"),
      DrawerNavItem(AppRoute.Statistics, strings.navStats, Icons.Rounded.Insights, "drawer_stats"),
      DrawerNavItem(AppRoute.Quotes, strings.navQuotes, Icons.Rounded.FormatQuote, "drawer_quotes"),
      DrawerNavItem(AppRoute.Settings, strings.navSettings, Icons.Rounded.Settings, "drawer_settings"),
    )
  }

  val isGardenScreen = currentDest?.hasRoute(AppRoute.Garden::class) == true
  val isGoalDetailScreen = currentDest?.hasRoute(AppRoute.GoalDetail::class) == true

  val navigateSingleTop: (AppRoute) -> Unit = { target ->
    navController.navigate(target) {
      popUpTo(AppRoute.Home) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  LaunchedEffect(pendingQuoteId) {
    if (pendingQuoteId != null) {
      vm.selectQuoteById(pendingQuoteId)
      navigateSingleTop(AppRoute.Quotes)
      onConsumePendingQuoteId()
    }
  }

  GlassSideDrawer(
    drawerState = drawerState,
    isGardenScreen = isGardenScreen,
    currentDestination = currentDest,
    navItems = allDrawerItems,
    settings = settings,
    onNavigate = navigateSingleTop,
    onToggleSystemDefaultTheme = {
      vm.updateSettings { prev ->
        val nextMode = if (prev.themeMode == ThemePreferenceMode.SYSTEM_DEFAULT) {
          ThemePreferenceMode.EXPLICIT
        } else {
          ThemePreferenceMode.SYSTEM_DEFAULT
        }
        prev.copy(themeMode = nextMode)
      }
    },
  ) {
    LifeGardenBackdrop {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
          if (isWide) {
            NavigationRail(
              containerColor = tokens.glass.tintColor.copy(alpha = tokens.glass.barAlpha),
              header = {
                IconButton(
                  onClick = { scope.launch { drawerState.open() } },
                  modifier = Modifier.size(48.dp).testTag("rail_open_drawer_btn"),
                ) {
                  Icon(Icons.Rounded.Menu, contentDescription = strings.openMenu)
                }
              },
            ) {
              primaryNavItems.forEach { item ->
                val selected = currentDest?.hasRoute(item.route::class) == true
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateSingleTop(item.route) },
                  icon = { Icon(item.icon, contentDescription = item.label) },
                  label = { Text(item.label, maxLines = 1) },
                )
              }
            }
          }

          Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
              if (!isGardenScreen && !isGoalDetailScreen) {
                val currentTitle = allDrawerItems
                  .firstOrNull { currentDest?.hasRoute(it.route::class) == true }
                  ?.label ?: strings.appName
                TopAppBar(
                  title = { Text(currentTitle, maxLines = 1) },
                  colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = tokens.glass.tintColor.copy(alpha = tokens.glass.barAlpha),
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                  ),
                  navigationIcon = {
                    IconButton(
                      onClick = { scope.launch { drawerState.open() } },
                      modifier = Modifier.size(48.dp).testTag("open_drawer_btn"),
                    ) {
                      Icon(Icons.Rounded.Menu, contentDescription = strings.openMenu)
                    }
                  },
                  actions = {
                    IconButton(
                      onClick = { navigateSingleTop(AppRoute.Quotes) },
                      modifier = Modifier.size(48.dp).testTag("topbar_quotes_btn"),
                    ) {
                      Icon(Icons.Rounded.FormatQuote, contentDescription = strings.navQuotes)
                    }
                    IconButton(
                      onClick = { navigateSingleTop(AppRoute.Settings) },
                      modifier = Modifier.size(48.dp).testTag("topbar_settings_btn"),
                    ) {
                      Icon(Icons.Rounded.Settings, contentDescription = strings.navSettings)
                    }
                  },
                )
              }
            },
            bottomBar = {
              if (!isWide && !isGoalDetailScreen) {
                GlassNavigationBar {
                  primaryNavItems.forEach { item ->
                    val selected = currentDest?.hasRoute(item.route::class) == true
                    NavigationBarItem(
                      selected = selected,
                      onClick = { navigateSingleTop(item.route) },
                      icon = { Icon(item.icon, contentDescription = item.label) },
                      label = { Text(item.label, maxLines = 1) },
                      modifier = Modifier.testTag(item.testTag),
                    )
                  }
                  NavigationBarItem(
                    selected = drawerState.isOpen,
                    onClick = { scope.launch { drawerState.open() } },
                    icon = { Icon(Icons.Rounded.Menu, contentDescription = strings.moreNav) },
                    label = { Text(strings.moreNav, maxLines = 1) },
                    modifier = Modifier.testTag("nav_more_drawer"),
                  )
                }
              }
            },
          ) { innerPadding ->
            NavHost(
              navController = navController,
              startDestination = AppRoute.Home,
              modifier = Modifier
                .fillMaxSize()
                .padding(if (isGardenScreen) PaddingValues(bottom = innerPadding.calculateBottomPadding()) else innerPadding),
            ) {
              composable<AppRoute.Home> {
                HomeScreen(
                  uiState = uiState,
                  onNavigate = navigateSingleTop,
                  onCompleteTask = { task -> vm.setTaskStatus(task, com.example.models.TaskStatus.COMPLETED) },
                  onOpenNewGoalWizard = onOpenGoalWizard,
                  onRefreshQuote = vm::refreshDailyQuote,
                  onToggleQuoteFavorite = vm::toggleQuoteFavorite,
                  onUpdateSettings = vm::updateSettings,
                )
              }
              composable<AppRoute.Garden> {
                GardenScreen(
                  uiState = uiState,
                  onUpdateSettings = vm::updateSettings,
                  onOpenGoalDetail = { gid -> navController.navigate(AppRoute.GoalDetail(gid)) },
                  onOpenNewGoalWizard = onOpenGoalWizard,
                  onQuickAddTask = { gid ->
                    onSetPreselectedGoalForNewTask(gid)
                    navigateSingleTop(AppRoute.Planner)
                  },
                  onStartFocusForGoal = { gid ->
                    onSetPreselectedGoalForFocus(gid)
                    navigateSingleTop(AppRoute.Focus)
                  },
                )
              }
              composable<AppRoute.Planner> {
                DailyPlannerScreen(
                  uiState = uiState,
                  preselectedGoalIdForNewTask = preselectedGoalForNewTask,
                  onClearPreselectedGoal = { onSetPreselectedGoalForNewTask(null) },
                  onUpsertTask = vm::upsertTask,
                  onSetTaskStatus = vm::setTaskStatus,
                  onRescheduleTask = vm::rescheduleTask,
                  onPostponeTask = vm::postponeTaskToTomorrow,
                  onDeleteTask = vm::deleteTask,
                )
              }
              composable<AppRoute.Goals> {
                GoalsScreen(
                  uiState = uiState,
                  onSaveCompass = vm::saveCompass,
                  onOpenWizard = onOpenGoalWizard,
                  onOpenGoalDetail = { gid -> navController.navigate(AppRoute.GoalDetail(gid)) },
                )
              }
              composable<AppRoute.GoalDetail> { entry ->
                val route = entry.toRoute<AppRoute.GoalDetail>()
                GoalDetailScreen(
                  goalId = route.goalId,
                  uiState = uiState,
                  onBack = { navController.popBackStack() },
                  onUpdateGoal = vm::updateGoal,
                  onArchiveGoal = vm::archiveGoal,
                  onDeleteGoal = vm::deleteGoal,
                  onAddMilestone = vm::addMilestone,
                  onToggleMilestone = vm::toggleMilestone,
                  onDeleteMilestone = vm::deleteMilestone,
                  onToggleTaskComplete = { task ->
                    val next = if (task.status == com.example.models.TaskStatus.COMPLETED) {
                      com.example.models.TaskStatus.NOT_STARTED
                    } else {
                      com.example.models.TaskStatus.COMPLETED
                    }
                    vm.setTaskStatus(task, next)
                  },
                  onAddTaskForGoal = { gid ->
                    onSetPreselectedGoalForNewTask(gid)
                    navigateSingleTop(AppRoute.Planner)
                  },
                  onOpenChildGoal = { childId ->
                    navController.navigate(AppRoute.GoalDetail(childId))
                  },
                )
              }
              composable<AppRoute.Calendar> {
                CalendarScreen(
                  uiState = uiState,
                  onUpsertTask = vm::upsertTask,
                  onSetTaskStatus = vm::setTaskStatus,
                  buildTimeMachineSnapshot = vm::buildTimeMachineSnapshot,
                )
              }
              composable<AppRoute.Habits> {
                HabitsScreen(
                  uiState = uiState,
                  onAddHabit = vm::addHabit,
                  onToggleHabitForDay = vm::toggleHabitForDay,
                  onSetHabitDayStatus = vm::setHabitDayStatus,
                  onDeleteHabit = vm::deleteHabit,
                )
              }
              composable<AppRoute.Focus> {
                FocusScreen(
                  uiState = uiState,
                  focusState = focusState,
                  preselectedGoalId = preselectedGoalForFocus,
                  onClearPreselectedGoal = { onSetPreselectedGoalForFocus(null) },
                  onConfigureFocus = vm::configureFocus,
                  onStart = vm::startFocus,
                  onPause = vm::pauseFocus,
                  onResume = vm::resumeFocus,
                  onFinish = { vm.finishFocus(false) },
                  onUpdateSettings = vm::updateSettings,
                )
              }
              composable<AppRoute.Journal> {
                JournalScreen(
                  uiState = uiState,
                  onUpsertEntry = vm::upsertJournalEntry,
                  onDeleteEntry = vm::deleteJournalEntry,
                  onExportJournalText = onExportJournalText,
                )
              }
              composable<AppRoute.Statistics> {
                StatisticsScreen(uiState = uiState)
              }
              composable<AppRoute.Quotes> {
                QuotesScreen(
                  uiState = uiState,
                  onRefreshDailyQuote = vm::refreshDailyQuote,
                  onToggleFavorite = vm::toggleQuoteFavorite,
                  onSetHidden = vm::setQuoteHidden,
                  onUpdateSettings = vm::updateSettings,
                  onOpenNotificationSettingsScreen = { navigateSingleTop(AppRoute.Settings) },
                )
              }
              composable<AppRoute.Settings> {
                SettingsScreen(
                  uiState = uiState,
                  onUpdateSettings = vm::updateSettings,
                  onAddCustomCategory = vm::addCustomCategory,
                  onDeleteCustomCategory = vm::deleteCustomCategory,
                  onBackupJson = onBackupJson,
                  onRestoreJsonRequest = onRestoreJsonRequest,
                  onExportCsv = onExportCsv,
                  pendingRestorePayload = pendingRestorePayload,
                  onConfirmRestore = onConfirmRestore,
                  onDismissRestore = onDismissRestore,
                )
              }
            }
          }
        }
      }
    }
  }
}
