package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
import com.example.garden3d.Garden3DViewport
import com.example.localization.LocalAppStrings
import com.example.models.*
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GrowthStageChip
import com.example.ui.components.iconForSpecies
import com.example.ui.garden2d.Garden2DIllustratedCanvas
import com.example.ui.glass.GlassBottomSheet
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassDialog

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GardenScreen(
  uiState: MainUiState,
  onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
  onOpenGoalDetail: (Long) -> Unit,
  onOpenNewGoalWizard: () -> Unit,
  onQuickAddTask: (Long) -> Unit,
  onStartFocusForGoal: (Long) -> Unit,
) {
  val strings = LocalAppStrings.current
  val settings = uiState.settings
  val sceneState = uiState.gardenSceneState

  var selectedPlant by remember { mutableStateOf<GardenPlantNode?>(null) }
  var showEnvironmentSheet by remember { mutableStateOf(false) }
  var showGrowthExplainer by remember { mutableStateOf(false) }
  var rendererFailed by remember { mutableStateOf(false) }
  var cameraResetSignal by remember { mutableIntStateOf(0) }
  var focusSignal by remember { mutableStateOf<Pair<Int, GardenPlantNode?>>(0 to null) }

  // Keep selected plant synced when progress updates
  val activeSelectedPlant = remember(selectedPlant?.goalId, sceneState.plants) {
    selectedPlant?.let { sel -> sceneState.plants.find { it.goalId == sel.goalId } }
  }

  val use2D = settings.use2DFallback || rendererFailed

  Box(modifier = Modifier.fillMaxSize()) {
    if (use2D) {
      Garden2DIllustratedCanvas(
        sceneState = sceneState,
        selectedGoalId = activeSelectedPlant?.goalId,
        cameraResetSignal = cameraResetSignal,
        onSelectPlant = { selectedPlant = it },
        modifier = Modifier
          .fillMaxSize()
          .testTag("garden_2d_canvas"),
      )
    } else {
      Garden3DViewport(
        sceneState = sceneState,
        selectedGoalId = activeSelectedPlant?.goalId,
        cameraResetSignal = cameraResetSignal,
        focusPlantSignal = focusSignal,
        onSelectPlant = { selectedPlant = it },
        onRendererError = { rendererFailed = true },
        modifier = Modifier
          .fillMaxSize()
          .testTag("garden_3d_viewport"),
      )
    }

    // Top Floating Controls HUD
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        GlassCard(
          onClick = { showEnvironmentSheet = true },
          elevated = true,
          reducedMotion = settings.reducedMotion,
          shape = MaterialTheme.shapes.large,
          modifier = Modifier
            .weight(1f, fill = false)
            .testTag("garden_atmosphere_pill"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = when (sceneState.season) {
                Season.SPRING -> Icons.Rounded.LocalFlorist
                Season.SUMMER -> Icons.Rounded.WbSunny
                Season.AUTUMN -> Icons.Rounded.Eco
                Season.WINTER -> Icons.Rounded.AcUnit
              },
              contentDescription = strings.environmentControls,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Column {
              Text(
                text = "${strings.seasonName(sceneState.season)} • ${strings.weatherName(sceneState.weatherMode)}",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = strings.timePresetName(settings.timeOfDayPreset),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          FilledTonalIconButton(
            onClick = { onUpdateSettings { it.copy(soundEnabled = !it.soundEnabled) } },
            modifier = Modifier
              .size(48.dp)
              .testTag("garden_sound_toggle"),
          ) {
            Icon(
              imageVector = if (settings.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
              contentDescription = strings.soundMasterLabel,
            )
          }

          FilledTonalIconButton(
            onClick = {
              if (rendererFailed) {
                rendererFailed = false
                onUpdateSettings { it.copy(use2DFallback = false) }
              } else {
                onUpdateSettings { it.copy(use2DFallback = !it.use2DFallback) }
              }
            },
            modifier = Modifier
              .size(48.dp)
              .testTag("garden_mode_toggle"),
          ) {
            Icon(
              imageVector = if (use2D) Icons.Rounded.ViewInAr else Icons.Rounded.Map,
              contentDescription = if (use2D) strings.switch3D else strings.switch2D,
            )
          }

          FilledTonalIconButton(
            onClick = {
              selectedPlant = null
              cameraResetSignal++
            },
            modifier = Modifier
              .size(48.dp)
              .testTag("garden_reset_camera"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Home,
              contentDescription = strings.resetView,
            )
          }

          FilledTonalIconButton(
            onClick = { showGrowthExplainer = true },
            modifier = Modifier
              .size(48.dp)
              .testTag("garden_growth_info_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = strings.growthExplainerTitle,
            )
          }
        }
      }

      if (sceneState.plants.isNotEmpty() && activeSelectedPlant == null) {
        GlassCard(
          elevated = false,
          reducedMotion = settings.reducedMotion,
          shape = MaterialTheme.shapes.medium,
        ) {
          Text(
            text = strings.tapTreeHint,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }
    }

    // Empty Garden Guidance Card
    if (sceneState.plants.isEmpty()) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(16.dp)
          .widthIn(max = 520.dp),
      ) {
        EmptyStateCard(
          icon = Icons.Rounded.Park,
          title = strings.emptyGardenTitle,
          body = strings.emptyGardenBody,
          actionLabel = strings.plantFirstGoal,
          actionTestTag = "garden_plant_first_goal",
          onAction = onOpenNewGoalWizard,
        )
      }
    } else if (activeSelectedPlant == null) {
      FloatingActionButton(
        onClick = onOpenNewGoalWizard,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(16.dp)
          .testTag("garden_add_goal_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = strings.newGoal)
      }
    }

    // Selected Goal Plant Inspector Panel
    AnimatedVisibility(
      visible = activeSelectedPlant != null,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(12.dp)
        .widthIn(max = 580.dp),
    ) {
      activeSelectedPlant?.let { plant ->
        GlassCard(
          elevated = true,
          reducedMotion = settings.reducedMotion,
          shape = MaterialTheme.shapes.large,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("garden_plant_inspector"),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Surface(
                  shape = MaterialTheme.shapes.medium,
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.size(44.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = iconForSpecies(plant.species),
                      contentDescription = strings.speciesName(plant.species),
                      tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = plant.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${strings.categoryName(GoalCategory.fromKey(plant.categoryKey), plant.customCategoryName)} • ${strings.speciesName(plant.species)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              IconButton(
                onClick = { focusSignal = (focusSignal.first + 1) to plant },
                modifier = Modifier.size(48.dp),
              ) {
                Icon(Icons.Rounded.CenterFocusStrong, contentDescription = strings.focusPlant)
              }
              IconButton(
                onClick = { selectedPlant = null },
                modifier = Modifier.size(48.dp),
              ) {
                Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              GrowthStageChip(stage = plant.growthStage)
              Text(
                text = SolarHijriCalendar.formatPercent(plant.progressPercent, settings.language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }

            LinearProgressIndicator(
              progress = { (plant.progressPercent / 100f).coerceIn(0f, 1f) },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "${strings.completedTasksLabel}: ${SolarHijriCalendar.formatNumber(plant.completedTasks, settings.language)} | ${strings.remainingTasksLabel}: ${SolarHijriCalendar.formatNumber(plant.remainingTasks, settings.language)}",
                style = MaterialTheme.typography.bodySmall,
              )
              Text(
                text = plant.targetDateEpochDay?.let {
                  SolarHijriCalendar.formatDate(it, settings.calendarSystem, settings.language)
                } ?: strings.noDeadline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Text(
              text = "${strings.nextMilestoneLabel}: ${plant.nextMilestoneTitle ?: strings.noMilestonesYet}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { onQuickAddTask(plant.goalId) },
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.quickAddTask, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              OutlinedButton(
                onClick = { onStartFocusForGoal(plant.goalId) },
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.startFocus, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              Button(
                onClick = { onOpenGoalDetail(plant.goalId) },
                modifier = Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("inspector_open_goal"),
              ) {
                Text(strings.openGoalDetails, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      }
    }
  }

  // Atmosphere & Seasons Modal Sheet
  if (showEnvironmentSheet) {
    GlassBottomSheet(onDismissRequest = { showEnvironmentSheet = false }) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.environmentControls, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          AssistChip(
            onClick = {},
            label = { Text(strings.simulatedAmbienceBadge) },
            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp)) },
          )
        }

        // Auto season switch + manual season
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.autoSeason, style = MaterialTheme.typography.titleSmall)
          Switch(
            checked = settings.autoSeason,
            onCheckedChange = { auto -> onUpdateSettings { it.copy(autoSeason = auto) } },
          )
        }

        if (!settings.autoSeason) {
          Text(strings.seasonLabel, style = MaterialTheme.typography.titleSmall)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Season.entries) { season ->
              FilterChip(
                selected = settings.manualSeason == season,
                onClick = { onUpdateSettings { it.copy(manualSeason = season) } },
                label = { Text(strings.seasonName(season)) },
              )
            }
          }
        }

        // Time of day exploration
        Text(strings.timeOfDayLabel, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TimeOfDayPreset.entries.forEach { preset ->
            FilterChip(
              selected = settings.timeOfDayPreset == preset,
              onClick = { onUpdateSettings { it.copy(timeOfDayPreset = preset) } },
              label = { Text(strings.timePresetName(preset)) },
            )
          }
        }

        // Simulated Weather Ambience
        Text(strings.weatherLabel, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          WeatherMode.entries.forEach { mode ->
            FilterChip(
              selected = settings.weatherMode == mode,
              onClick = { onUpdateSettings { it.copy(weatherMode = mode) } },
              label = { Text(strings.weatherName(mode)) },
            )
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }

  // Action-to-Growth Explainer Dialog
  if (showGrowthExplainer) {
    GlassDialog(
      onDismissRequest = { showGrowthExplainer = false },
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Rounded.Park, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(strings.growthExplainerTitle)
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(strings.growthExplainerBody, style = MaterialTheme.typography.bodyMedium)
          Text(
            text = GrowthStage.entries.joinToString(" → ") { strings.growthStageName(it) },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      },
      confirmButton = {
        Button(onClick = { showGrowthExplainer = false }) {
          Text(strings.cancel)
        }
      },
    )
  }
}
