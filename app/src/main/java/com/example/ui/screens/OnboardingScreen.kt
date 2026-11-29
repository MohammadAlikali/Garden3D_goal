package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.localization.LocalAppStrings
import com.example.models.*
import com.example.ui.glass.GlassButton
import com.example.ui.glass.GlassCard
import com.example.ui.glass.LifeGardenBackdrop
import com.example.ui.theme.colorSchemeForTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
  settings: UserSettings,
  onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
  onFinish: (initialCategories: List<String>, plantFirstGoal: Boolean) -> Unit,
) {
  val strings = LocalAppStrings.current
  val scrollState = rememberScrollState()
  val selectedCategories = remember {
    mutableStateListOf(
      GoalCategory.PERSONAL_DEVELOPMENT.key,
      GoalCategory.HEALTH.key,
      GoalCategory.EDUCATION.key,
    )
  }

  LifeGardenBackdrop {
    Scaffold(
      containerColor = androidx.compose.ui.graphics.Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        Column(
          modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_onboarding_sanctuary_1795902214292),
            contentDescription = strings.welcomeTitle,
            modifier = Modifier
              .fillMaxWidth()
              .height(180.dp)
              .clip(MaterialTheme.shapes.large),
            contentScale = ContentScale.Crop,
          )

          Text(
            text = strings.welcomeTitle,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = strings.welcomeSubtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          // Language & Calendar
          GlassCard(reducedMotion = settings.reducedMotion) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(strings.chooseLanguage, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                  selected = settings.language == AppLanguage.ENGLISH,
                  onClick = { onUpdateSettings { it.copy(language = AppLanguage.ENGLISH) } },
                  label = { Text("English") },
                  modifier = Modifier.testTag("onboard_lang_en"),
                )
                FilterChip(
                  selected = settings.language == AppLanguage.DARI,
                  onClick = { onUpdateSettings { it.copy(language = AppLanguage.DARI) } },
                  label = { Text("دری (افغانستان)") },
                  modifier = Modifier.testTag("onboard_lang_fa"),
                )
              }

              Text(strings.chooseCalendar, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

          // Theme selector: System Default + 8 themes
          GlassCard(reducedMotion = settings.reducedMotion) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(strings.chooseTheme, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              FilterChip(
                selected = settings.themeMode == ThemePreferenceMode.SYSTEM_DEFAULT,
                onClick = {
                  onUpdateSettings {
                    val toggled = if (it.themeMode == ThemePreferenceMode.SYSTEM_DEFAULT) {
                      ThemePreferenceMode.EXPLICIT
                    } else {
                      ThemePreferenceMode.SYSTEM_DEFAULT
                    }
                    it.copy(themeMode = toggled)
                  }
                },
                leadingIcon = { Icon(Icons.Rounded.BrightnessAuto, contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = { Text(strings.systemDefaultThemeTitle) },
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AppThemeId.entries) { theme ->
                  val scheme = colorSchemeForTheme(theme)
                  val isSelected = settings.themeMode == ThemePreferenceMode.EXPLICIT && settings.themeId == theme
                  Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = scheme.surface,
                    modifier = Modifier
                      .width(128.dp)
                      .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) scheme.primary else scheme.outline,
                        shape = MaterialTheme.shapes.medium,
                      )
                      .clickable {
                        onUpdateSettings {
                          it.copy(themeMode = ThemePreferenceMode.EXPLICIT, themeId = theme)
                        }
                      },
                  ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(14.dp).clip(CircleShape).background(scheme.primary))
                        Box(Modifier.size(14.dp).clip(CircleShape).background(scheme.secondary))
                        Box(Modifier.size(14.dp).clip(CircleShape).background(scheme.tertiary))
                      }
                      Text(
                        text = strings.themeName(theme),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurface,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            }
          }

          // Hemisphere, Graphics & Reduced Motion
          GlassCard(reducedMotion = settings.reducedMotion) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(strings.chooseHemisphere, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Hemisphere.entries.forEach { hemi ->
                  FilterChip(
                    selected = settings.hemisphere == hemi,
                    onClick = { onUpdateSettings { it.copy(hemisphere = hemi) } },
                    label = { Text(strings.hemisphereName(hemi)) },
                  )
                }
              }

              Text(strings.chooseGraphics, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GraphicsProfile.entries.forEach { profile ->
                  FilterChip(
                    selected = settings.graphicsProfile == profile,
                    onClick = { onUpdateSettings { it.copy(graphicsProfile = profile) } },
                    label = { Text(strings.graphicsName(profile)) },
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(strings.reducedMotionLabel, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(
                  checked = settings.reducedMotion,
                  onCheckedChange = { v -> onUpdateSettings { it.copy(reducedMotion = v) } },
                )
              }
            }
          }

          // Focus areas
          GlassCard(reducedMotion = settings.reducedMotion) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(strings.chooseCategories, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                GoalCategory.entries.filter { it != GoalCategory.CUSTOM }.forEach { cat ->
                  val isSel = selectedCategories.contains(cat.key)
                  FilterChip(
                    selected = isSel,
                    onClick = {
                      if (isSel) selectedCategories.remove(cat.key) else selectedCategories.add(cat.key)
                    },
                    label = { Text(strings.categoryName(cat)) },
                  )
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            GlassButton(
              onClick = { onFinish(selectedCategories.toList(), false) },
              modifier = Modifier
                .weight(1f)
                .testTag("onboard_enter_garden"),
            ) {
              Text(strings.getStarted)
            }
            GlassButton(
              onClick = { onFinish(selectedCategories.toList(), true) },
              primary = true,
              modifier = Modifier
                .weight(1f)
                .testTag("onboard_plant_goal"),
            ) {
              Icon(Icons.Rounded.Park, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(strings.plantFirstGoal)
            }
          }
        }
      }
    }
  }
}
