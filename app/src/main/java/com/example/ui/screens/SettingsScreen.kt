package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.core.LifeGardenBackupPayload
import com.example.core.MainUiState
import com.example.localization.LocalAppStrings
import com.example.models.*
import com.example.quotes.QuoteNotificationWorker
import com.example.ui.components.ConfirmDestructiveDialog
import com.example.ui.glass.GlassButton
import com.example.ui.glass.GlassCard
import com.example.ui.theme.colorSchemeForTheme
import com.example.ui.theme.designTokensForTheme
import com.example.ui.theme.resolveEffectiveThemeId

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  uiState: MainUiState,
  onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
  onAddCustomCategory: (String) -> Unit,
  onDeleteCustomCategory: (Long) -> Unit,
  onBackupJson: () -> Unit,
  onRestoreJsonRequest: () -> Unit,
  onExportCsv: () -> Unit,
  pendingRestorePayload: LifeGardenBackupPayload?,
  onConfirmRestore: () -> Unit,
  onDismissRestore: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val settings = uiState.settings
  val context = LocalContext.current
  val systemDark = isSystemInDarkTheme()
  var newCategoryDraft by remember { mutableStateOf("") }

  // Draft state for live preview-before-apply in the Theme Picker
  var draftThemeMode by remember(settings.themeMode) { mutableStateOf(settings.themeMode) }
  var draftThemeId by remember(settings.themeId) { mutableStateOf(settings.themeId) }
  var draftSystemLight by remember(settings.systemLightThemeId) { mutableStateOf(settings.systemLightThemeId) }
  var draftSystemDark by remember(settings.systemDarkThemeId) { mutableStateOf(settings.systemDarkThemeId) }

  val hasPendingThemeChanges = draftThemeMode != settings.themeMode ||
    draftThemeId != settings.themeId ||
    draftSystemLight != settings.systemLightThemeId ||
    draftSystemDark != settings.systemDarkThemeId

  val previewThemeId = resolveEffectiveThemeId(
    themeMode = draftThemeMode,
    explicitThemeId = draftThemeId,
    systemLightThemeId = draftSystemLight,
    systemDarkThemeId = draftSystemDark,
    systemIsDark = systemDark,
  )

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    onUpdateSettings { it.copy(notificationsEnabled = granted) }
  }

  val quoteNotificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      onUpdateSettings {
        it.copy(
          quoteNotificationFrequency = if (it.quoteNotificationFrequency == QuoteNotificationFrequency.OFF) {
            QuoteNotificationFrequency.DAILY
          } else {
            it.quoteNotificationFrequency
          },
        )
      }
    } else {
      onUpdateSettings { it.copy(quoteNotificationFrequency = QuoteNotificationFrequency.OFF) }
    }
  }

  val hasPostNotificationPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
  } else {
    true
  }
  val notificationsEnabledInOs = NotificationManagerCompat.from(context).areNotificationsEnabled()

  fun openAppNotificationSettings() {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
      putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }.onFailure {
      val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      runCatching { context.startActivity(fallback) }
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    contentPadding = PaddingValues(vertical = 12.dp),
  ) {
    // Offline assurance pill
    item {
      AssistChip(
        onClick = {},
        leadingIcon = { Icon(Icons.Rounded.CloudOff, contentDescription = null) },
        label = { Text(strings.offlineBadge) },
      )
    }

    // Language & Calendar
    item {
      GlassCard(reducedMotion = settings.reducedMotion) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = settings.language == AppLanguage.ENGLISH,
              onClick = { onUpdateSettings { it.copy(language = AppLanguage.ENGLISH) } },
              label = { Text("English") },
              modifier = Modifier.testTag("settings_lang_en"),
            )
            FilterChip(
              selected = settings.language == AppLanguage.DARI,
              onClick = { onUpdateSettings { it.copy(language = AppLanguage.DARI) } },
              label = { Text("دری (افغانستان)") },
              modifier = Modifier.testTag("settings_lang_fa"),
            )
          }

          Text(strings.calendarLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = settings.calendarSystem == CalendarSystem.GREGORIAN,
              onClick = { onUpdateSettings { it.copy(calendarSystem = CalendarSystem.GREGORIAN) } },
              label = { Text(if (settings.language == AppLanguage.DARI) "میلادی" else "Gregorian") },
            )
            FilterChip(
              selected = settings.calendarSystem == CalendarSystem.SOLAR_HIJRI,
              onClick = { onUpdateSettings { it.copy(calendarSystem = CalendarSystem.SOLAR_HIJRI) } },
              label = { Text(if (settings.language == AppLanguage.DARI) "هجری شمسی" else "Solar Hijri") },
            )
          }
        }
      }
    }

    // Upgraded Theme Picker: System Default + 4 Light + 4 Dark + Live Multi-Component Preview
    item {
      GlassCard(reducedMotion = settings.reducedMotion, elevated = true) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(strings.themeLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (hasPendingThemeChanges) {
              AssistChip(
                onClick = {},
                label = { Text(strings.previewingThemeBadge) },
                leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp)) },
              )
            }
          }

          // Separate System Default card
          val isSystemMode = draftThemeMode == ThemePreferenceMode.SYSTEM_DEFAULT
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = if (isSystemMode) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier
              .fillMaxWidth()
              .border(
                width = if (isSystemMode) 2.dp else 1.dp,
                color = if (isSystemMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                shape = MaterialTheme.shapes.medium,
              )
              .clickable {
                draftThemeMode = if (isSystemMode) ThemePreferenceMode.EXPLICIT else ThemePreferenceMode.SYSTEM_DEFAULT
              }
              .testTag("theme_option_SYSTEM_DEFAULT"),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Rounded.BrightnessAuto, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Text(strings.systemDefaultThemeTitle, fontWeight = FontWeight.SemiBold)
                }
                RadioButton(
                  selected = isSystemMode,
                  onClick = { draftThemeMode = ThemePreferenceMode.SYSTEM_DEFAULT },
                )
              }
              Text(
                text = strings.systemDefaultThemeDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (isSystemMode) {
                Text(
                  text = "${strings.lightThemesGroup}: ${strings.themeName(draftSystemLight)}  •  ${strings.darkThemesGroup}: ${strings.themeName(draftSystemDark)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          // Light Themes (Exact 4)
          Text(strings.lightThemesGroup, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(AppThemeId.lightThemes) { theme ->
              ThemeSwatchCard(
                theme = theme,
                label = strings.themeName(theme),
                isSelected = if (isSystemMode) draftSystemLight == theme else draftThemeId == theme,
                onClick = {
                  if (isSystemMode) {
                    draftSystemLight = theme
                  } else {
                    draftThemeMode = ThemePreferenceMode.EXPLICIT
                    draftThemeId = theme
                  }
                },
              )
            }
          }

          // Dark Themes (Exact 4)
          Text(strings.darkThemesGroup, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(AppThemeId.darkThemes) { theme ->
              ThemeSwatchCard(
                theme = theme,
                label = strings.themeName(theme),
                isSelected = if (isSystemMode) draftSystemDark == theme else draftThemeId == theme,
                onClick = {
                  if (isSystemMode) {
                    draftSystemDark = theme
                  } else {
                    draftThemeMode = ThemePreferenceMode.EXPLICIT
                    draftThemeId = theme
                  }
                },
              )
            }
          }

          // Live Multi-Component Theme Preview Card (Preview before Applying)
          ThemeMultiComponentPreview(
            themeId = previewThemeId,
            themeDisplayName = strings.themeName(previewThemeId),
            sampleTaskLabel = strings.topThreeTitle,
            sampleGoalLabel = strings.growthStageLabel,
          )

          if (hasPendingThemeChanges) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              GlassButton(
                onClick = {
                  draftThemeMode = settings.themeMode
                  draftThemeId = settings.themeId
                  draftSystemLight = settings.systemLightThemeId
                  draftSystemDark = settings.systemDarkThemeId
                },
                modifier = Modifier.weight(1f).testTag("theme_preview_cancel"),
              ) {
                Text(strings.cancel)
              }
              GlassButton(
                onClick = {
                  onUpdateSettings {
                    it.copy(
                      themeMode = draftThemeMode,
                      themeId = draftThemeId,
                      systemLightThemeId = draftSystemLight,
                      systemDarkThemeId = draftSystemDark,
                    )
                  }
                },
                primary = true,
                modifier = Modifier.weight(1f).testTag("theme_apply_btn"),
              ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.applyThemeAction)
              }
            }
          }
        }
      }
    }

    // Daily Motivational Quote Notifications
    item {
      val activeTopics = remember(settings.quoteTopicsCsv) { QuoteNotificationWorker.parseTopicsCsv(settings.quoteTopicsCsv) }
      GlassCard(reducedMotion = settings.reducedMotion) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(strings.quoteNotificationTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

          if (settings.quoteNotificationFrequency != QuoteNotificationFrequency.OFF && (!hasPostNotificationPerm || !notificationsEnabledInOs)) {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = strings.notificationDeniedWarning,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
                OutlinedButton(
                  onClick = ::openAppNotificationSettings,
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(strings.openNotificationSettings)
                }
              }
            }
          }

          Text(strings.quoteFrequencyLabel, style = MaterialTheme.typography.titleSmall)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuoteNotificationFrequency.entries.forEach { freq ->
              FilterChip(
                selected = settings.quoteNotificationFrequency == freq,
                onClick = {
                  if (freq == QuoteNotificationFrequency.OFF) {
                    onUpdateSettings { it.copy(quoteNotificationFrequency = QuoteNotificationFrequency.OFF) }
                  } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPostNotificationPerm) {
                    quoteNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  } else {
                    onUpdateSettings { it.copy(quoteNotificationFrequency = freq) }
                  }
                },
                label = { Text(strings.quoteFrequencyName(freq)) },
                modifier = Modifier.testTag("quote_freq_${freq.name}"),
              )
            }
          }

          Text(strings.quoteTimeLabel, style = MaterialTheme.typography.titleSmall)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val formattedTime = String.format("%02d:%02d", settings.quoteNotificationHour, settings.quoteNotificationMinute)
            AssistChip(
              onClick = {
                val nextHour = (settings.quoteNotificationHour + 1) % 24
                onUpdateSettings { it.copy(quoteNotificationHour = nextHour) }
              },
              leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text(formattedTime) },
              modifier = Modifier.testTag("quote_time_hour_chip"),
            )
            FilterChip(
              selected = settings.quoteNotificationHour == 8 && settings.quoteNotificationMinute == 30,
              onClick = { onUpdateSettings { it.copy(quoteNotificationHour = 8, quoteNotificationMinute = 30) } },
              label = { Text("08:30") },
            )
            FilterChip(
              selected = settings.quoteNotificationHour == 20 && settings.quoteNotificationMinute == 0,
              onClick = { onUpdateSettings { it.copy(quoteNotificationHour = 20, quoteNotificationMinute = 0) } },
              label = { Text("20:00") },
            )
          }

          Text(strings.quoteLanguageLabel, style = MaterialTheme.typography.titleSmall)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuoteLanguageMode.entries.forEach { mode ->
              FilterChip(
                selected = settings.quoteLanguageMode == mode,
                onClick = { onUpdateSettings { it.copy(quoteLanguageMode = mode) } },
                label = { Text(strings.quoteLanguageModeName(mode)) },
              )
            }
          }

          Text(strings.quoteTopicsLabel, style = MaterialTheme.typography.titleSmall)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            QuoteTopic.entries.forEach { topic ->
              val sel = topic in activeTopics
              FilterChip(
                selected = sel,
                onClick = {
                  val next = activeTopics.toMutableSet()
                  if (sel) next.remove(topic) else next.add(topic)
                  onUpdateSettings { it.copy(quoteTopicsCsv = next.joinToString(",") { t -> t.name }) }
                },
                label = { Text(strings.quoteTopicName(topic)) },
              )
            }
          }

          Text(
            text = strings.batteryDeliveryNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    // Graphics, 2D Illustrated Mode, Reduced Motion, Haptics & Hemisphere
    item {
      GlassCard(reducedMotion = settings.reducedMotion) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(strings.graphicsProfileLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GraphicsProfile.entries.forEach { profile ->
              FilterChip(
                selected = settings.graphicsProfile == profile,
                onClick = { onUpdateSettings { it.copy(graphicsProfile = profile) } },
                label = { Text(strings.graphicsName(profile)) },
              )
            }
          }

          Text(strings.hemisphereLabel, style = MaterialTheme.typography.titleSmall)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Hemisphere.entries.forEach { hemi ->
              FilterChip(
                selected = settings.hemisphere == hemi,
                onClick = { onUpdateSettings { it.copy(hemisphere = hemi) } },
                label = { Text(strings.hemisphereName(hemi)) },
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(strings.use2DFallbackLabel, modifier = Modifier.weight(1f))
            Switch(
              checked = settings.use2DFallback,
              onCheckedChange = { v -> onUpdateSettings { it.copy(use2DFallback = v) } },
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(strings.reducedMotionLabel, modifier = Modifier.weight(1f))
            Switch(
              checked = settings.reducedMotion,
              onCheckedChange = { v -> onUpdateSettings { it.copy(reducedMotion = v) } },
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(strings.hapticsLabel, modifier = Modifier.weight(1f))
            Switch(
              checked = settings.hapticsEnabled,
              onCheckedChange = { v -> onUpdateSettings { it.copy(hapticsEnabled = v) } },
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(strings.notificationsLabel, modifier = Modifier.weight(1f))
            Switch(
              checked = settings.notificationsEnabled,
              onCheckedChange = { enable ->
                if (!enable) {
                  onUpdateSettings { it.copy(notificationsEnabled = false) }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                  ) == PackageManager.PERMISSION_GRANTED
                  if (granted) {
                    onUpdateSettings { it.copy(notificationsEnabled = true) }
                  } else {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                } else {
                  onUpdateSettings { it.copy(notificationsEnabled = true) }
                }
              },
            )
          }
        }
      }
    }

    // Audio Master Volume
    item {
      GlassCard(reducedMotion = settings.reducedMotion) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(strings.soundMasterLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Switch(
              checked = settings.soundEnabled,
              onCheckedChange = { v -> onUpdateSettings { it.copy(soundEnabled = v) } },
            )
          }
          SoundSliderRow("Master", settings.masterVolume) { v -> onUpdateSettings { it.copy(masterVolume = v) } }
        }
      }
    }

    // Custom Categories Manager
    item {
      GlassCard(reducedMotion = settings.reducedMotion) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(strings.customCategoriesTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = newCategoryDraft,
              onValueChange = { newCategoryDraft = it },
              label = { Text(strings.addCustomCategory) },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            FilledTonalIconButton(
              onClick = {
                if (newCategoryDraft.isNotBlank()) {
                  onAddCustomCategory(newCategoryDraft)
                  newCategoryDraft = ""
                }
              },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = strings.addCustomCategory)
            }
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            uiState.customCategories.forEach { cat ->
              InputChip(
                selected = true,
                onClick = { onDeleteCustomCategory(cat.id) },
                label = { Text(cat.name) },
                trailingIcon = { Icon(Icons.Rounded.Close, contentDescription = strings.delete, modifier = Modifier.size(14.dp)) },
              )
            }
          }
        }
      }
    }

    // Backup & Restore via Storage Access Framework
    item {
      GlassCard(reducedMotion = settings.reducedMotion) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(strings.backupRestoreTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = onBackupJson,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("backup_json_btn"),
            ) {
              Text(strings.backupJsonButton)
            }
            OutlinedButton(
              onClick = onRestoreJsonRequest,
              modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("restore_json_btn"),
            ) {
              Text(strings.restoreJsonButton)
            }
          }
          FilledTonalButton(
            onClick = onExportCsv,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("export_csv_btn"),
          ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.exportCsvButton)
          }
        }
      }
    }
  }

  if (pendingRestorePayload != null) {
    ConfirmDestructiveDialog(
      title = strings.confirmRestoreTitle,
      body = strings.confirmRestoreBody,
      confirmLabel = strings.restoreConfirmAction,
      onConfirm = onConfirmRestore,
      onDismiss = onDismissRestore,
    )
  }
}

@Composable
private fun ThemeSwatchCard(
  theme: AppThemeId,
  label: String,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  val scheme = colorSchemeForTheme(theme)
  val tokens = designTokensForTheme(theme)
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = scheme.surface,
    tonalElevation = 0.dp,
    modifier = Modifier
      .width(142.dp)
      .border(
        width = if (isSelected) 2.5.dp else 1.dp,
        color = if (isSelected) scheme.primary else tokens.glass.borderSubtle,
        shape = MaterialTheme.shapes.medium,
      )
      .clickable(onClick = onClick)
      .testTag("theme_option_${theme.name}"),
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          Box(Modifier.size(16.dp).clip(CircleShape).background(scheme.primary))
          Box(Modifier.size(16.dp).clip(CircleShape).background(scheme.secondary))
          Box(Modifier.size(16.dp).clip(CircleShape).background(scheme.tertiary))
        }
        if (isSelected) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = scheme.primary,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = scheme.onSurface,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun ThemeMultiComponentPreview(
  themeId: AppThemeId,
  themeDisplayName: String,
  sampleTaskLabel: String,
  sampleGoalLabel: String,
) {
  val scheme = colorSchemeForTheme(themeId)
  val tokens = designTokensForTheme(themeId)
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.medium)
      .background(
        Brush.linearGradient(
          colors = listOf(tokens.glass.backdropGradientTop, scheme.background, tokens.glass.backdropGradientBottom),
        ),
      )
      .border(1.dp, tokens.glass.borderSubtle, MaterialTheme.shapes.medium)
      .padding(12.dp)
      .testTag("theme_live_preview_card"),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = themeDisplayName,
          style = MaterialTheme.typography.titleSmall,
          color = scheme.onBackground,
          fontWeight = FontWeight.Bold,
        )
        Surface(
          shape = MaterialTheme.shapes.small,
          color = scheme.primaryContainer,
        ) {
          Text(
            text = sampleGoalLabel,
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = tokens.glass.tintColor.copy(alpha = tokens.glass.cardAlpha),
        border = androidx.compose.foundation.BorderStroke(1.dp, tokens.glass.borderHighlight),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = sampleTaskLabel,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurface,
          )
          LinearProgressIndicator(
            progress = { 0.72f },
            color = scheme.primary,
            trackColor = scheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth().height(6.dp),
          )
        }
      }
    }
  }
}
