package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.calendar.SolarHijriCalendar
import com.example.core.MainUiState
import com.example.core.ProgressEngine
import com.example.localization.LocalAppStrings
import com.example.models.*
import com.example.navigation.AppRoute
import com.example.ui.glass.GlassBottomSheet
import com.example.ui.glass.GlassButton
import com.example.ui.glass.GlassCard
import com.example.ui.theme.LocalLifeGardenTokens

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  uiState: MainUiState,
  onNavigate: (AppRoute) -> Unit,
  onCompleteTask: (com.example.database.TaskEntity) -> Unit,
  onOpenNewGoalWizard: () -> Unit,
  onRefreshQuote: () -> Unit,
  onToggleQuoteFavorite: (String) -> Unit,
  onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
) {
  val strings = LocalAppStrings.current
  val tokens = LocalLifeGardenTokens.current
  val haptics = LocalHapticFeedback.current
  val settings = uiState.settings
  val today = uiState.todayEpochDay
  var showCustomizeSheet by remember { mutableStateOf(false) }

  fun haptic() {
    if (settings.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
  }

  val orderedCards = remember(settings.homeCardsOrderCsv, settings.hiddenHomeCardsCsv) {
    val hidden = settings.hiddenHomeCardsCsv.split(",").mapNotNull {
      val t = it.trim()
      HomeDashboardCard.entries.find { card -> card.name == t }
    }.toSet()
    val explicit = settings.homeCardsOrderCsv.split(",").mapNotNull {
      val t = it.trim()
      HomeDashboardCard.entries.find { card -> card.name == t }
    }
    val complete = (explicit + HomeDashboardCard.entries).distinct()
    complete.filter { it !in hidden }
  }

  val todayTasks = remember(uiState.tasks, today) {
    uiState.tasks.filter { it.dateEpochDay == today }
  }
  val todayDone = todayTasks.count { it.status == TaskStatus.COMPLETED }
  val todayEligible = todayTasks.count { it.status != TaskStatus.CANCELLED && it.status != TaskStatus.SKIPPED }
  val nextActionTask = remember(uiState.tasks, today) {
    uiState.tasks
      .filter {
        (it.status == TaskStatus.NOT_STARTED || it.status == TaskStatus.IN_PROGRESS || it.status == TaskStatus.POSTPONED) &&
          it.dateEpochDay <= today
      }
      .sortedWith(
        compareByDescending<com.example.database.TaskEntity> { it.isMostImportant }
          .thenBy { it.dateEpochDay }
          .thenByDescending { it.priority.weightOrder },
      )
      .firstOrNull()
  }

  val overallProgress = remember(uiState.goals, uiState.milestones, uiState.tasks, today) {
    ProgressEngine.computeOverallProgress(uiState.goals, uiState.milestones, uiState.tasks, today)
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    contentPadding = PaddingValues(vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.homeGreeting,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = SolarHijriCalendar.formatDate(today, settings.calendarSystem, settings.language),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = { showCustomizeSheet = true },
          modifier = Modifier.size(48.dp).testTag("home_customize_btn"),
        ) {
          Icon(Icons.Rounded.Tune, contentDescription = strings.homeCustomizeCards)
        }
      }
    }

    items(orderedCards, key = { it.name }) { card ->
      when (card) {
        HomeDashboardCard.DAILY_PROGRESS -> {
          GlassCard(
            reducedMotion = settings.reducedMotion,
            elevated = true,
            modifier = Modifier.fillMaxWidth().testTag("home_card_daily_progress"),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Rounded.TrackChanges, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Text(strings.todayTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                  text = "$todayDone / ${todayEligible.coerceAtLeast(todayDone)}",
                  style = MaterialTheme.typography.titleSmall,
                  color = tokens.status.completed,
                  fontWeight = FontWeight.Bold,
                )
              }
              val ratio = if (todayEligible == 0) 0f else (todayDone.toFloat() / todayEligible.toFloat()).coerceIn(0f, 1f)
              LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier.fillMaxWidth().height(8.dp),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "${strings.activeGoals}: ${uiState.goals.count { !it.isArchived }}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "${strings.progressLabel}: ${overallProgress.toInt()}%",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        HomeDashboardCard.NEXT_ACTION -> {
          GlassCard(
            reducedMotion = settings.reducedMotion,
            modifier = Modifier.fillMaxWidth().testTag("home_card_next_action"),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(strings.homeNextActionTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              if (nextActionTask == null) {
                Text(
                  text = strings.homeNoPendingAction,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  GlassButton(
                    onClick = { onNavigate(AppRoute.Planner) },
                    primary = true,
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.newTask, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  GlassButton(
                    onClick = onOpenNewGoalWizard,
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(Icons.Rounded.Park, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.newGoal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              } else {
                Text(
                  text = nextActionTask.title,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  GlassButton(
                    onClick = {
                      haptic()
                      onCompleteTask(nextActionTask)
                    },
                    primary = true,
                    modifier = Modifier.weight(1f).testTag("home_complete_next_task"),
                  ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.completeTask)
                  }
                  GlassButton(
                    onClick = { onNavigate(AppRoute.Focus) },
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.startFocus)
                  }
                }
              }
            }
          }
        }

        HomeDashboardCard.DAILY_QUOTE -> {
          val quote = uiState.dailyQuote
          if (quote != null) {
            val isFav = uiState.quoteStates.find { it.quoteId == quote.id }?.isFavorite == true
            val quoteText = resolveDisplayQuoteText(quote, settings)
            val quoteAuthor = resolveDisplayQuoteAuthor(quote, settings, strings.quoteUnattributedLabel)
            GlassCard(
              reducedMotion = settings.reducedMotion,
              onClick = { onNavigate(AppRoute.Quotes) },
              modifier = Modifier.fillMaxWidth().testTag("home_card_daily_quote"),
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FormatQuote, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Text(strings.homeDailyQuoteTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  }
                  Row {
                    IconButton(
                      onClick = {
                        haptic()
                        onToggleQuoteFavorite(quote.id)
                      },
                      modifier = Modifier.size(48.dp),
                    ) {
                      Icon(
                        imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = strings.favoriteQuotesTab,
                        tint = if (isFav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    IconButton(
                      onClick = {
                        haptic()
                        onRefreshQuote()
                      },
                      modifier = Modifier.size(48.dp),
                    ) {
                      Icon(Icons.Rounded.Refresh, contentDescription = strings.nextQuoteAction)
                    }
                  }
                }
                Text(text = quoteText, style = MaterialTheme.typography.bodyMedium)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = quoteAuthor,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  TextButton(onClick = { onNavigate(AppRoute.Quotes) }) {
                    Text(strings.navQuotes)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                  }
                }
              }
            }
          }
        }

        HomeDashboardCard.GARDEN_PREVIEW -> {
          GlassCard(
            reducedMotion = settings.reducedMotion,
            onClick = { onNavigate(AppRoute.Garden) },
            modifier = Modifier.fillMaxWidth().testTag("home_card_garden_preview"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(strings.homeGardenSummaryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  text = "${uiState.gardenSceneState.plants.size} ${strings.navGoals} • ${strings.seasonName(uiState.gardenSceneState.season)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              GlassButton(onClick = { onNavigate(AppRoute.Garden) }, primary = true) {
                Icon(Icons.Rounded.Park, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.navGarden)
              }
            }
          }
        }

        HomeDashboardCard.QUICK_ACCESS -> {
          GlassCard(
            reducedMotion = settings.reducedMotion,
            modifier = Modifier.fillMaxWidth().testTag("home_card_quick_access"),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(strings.homeQuickAccessTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                QuickNavChip(strings.navGoals, Icons.Rounded.Flag) { onNavigate(AppRoute.Goals) }
                QuickNavChip(strings.navHabits, Icons.Rounded.Spa) { onNavigate(AppRoute.Habits) }
                QuickNavChip(strings.navFocus, Icons.Rounded.Timer) { onNavigate(AppRoute.Focus) }
                QuickNavChip(strings.navJournal, Icons.Rounded.MenuBook) { onNavigate(AppRoute.Journal) }
                QuickNavChip(strings.navStats, Icons.Rounded.Insights) { onNavigate(AppRoute.Statistics) }
                QuickNavChip(strings.navQuotes, Icons.Rounded.FormatQuote) { onNavigate(AppRoute.Quotes) }
              }
            }
          }
        }
      }
    }
  }

  if (showCustomizeSheet) {
    GlassBottomSheet(onDismissRequest = { showCustomizeSheet = false }) {
      val currentOrder = settings.homeCardsOrderCsv.split(",").mapNotNull { t ->
        HomeDashboardCard.entries.find { it.name == t.trim() }
      }.let { (it + HomeDashboardCard.entries).distinct() }
      val hiddenSet = settings.hiddenHomeCardsCsv.split(",").mapNotNull { t ->
        HomeDashboardCard.entries.find { it.name == t.trim() }
      }.toSet()

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(strings.homeCustomizeCards, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        currentOrder.forEachIndexed { idx, card ->
          val label = when (card) {
            HomeDashboardCard.DAILY_PROGRESS -> strings.todayTitle
            HomeDashboardCard.NEXT_ACTION -> strings.homeNextActionTitle
            HomeDashboardCard.DAILY_QUOTE -> strings.homeDailyQuoteTitle
            HomeDashboardCard.GARDEN_PREVIEW -> strings.homeGardenSummaryTitle
            HomeDashboardCard.QUICK_ACCESS -> strings.homeQuickAccessTitle
          }
          val isVisible = card !in hiddenSet
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(label, modifier = Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = {
                  if (idx > 0) {
                    val mutable = currentOrder.toMutableList()
                    mutable[idx] = mutable[idx - 1].also { mutable[idx - 1] = mutable[idx] }
                    onUpdateSettings { it.copy(homeCardsOrderCsv = mutable.joinToString(",") { c -> c.name }) }
                  }
                },
                enabled = idx > 0,
                modifier = Modifier.size(48.dp),
              ) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
              }
              IconButton(
                onClick = {
                  if (idx < currentOrder.lastIndex) {
                    val mutable = currentOrder.toMutableList()
                    mutable[idx] = mutable[idx + 1].also { mutable[idx + 1] = mutable[idx] }
                    onUpdateSettings { it.copy(homeCardsOrderCsv = mutable.joinToString(",") { c -> c.name }) }
                  }
                },
                enabled = idx < currentOrder.lastIndex,
                modifier = Modifier.size(48.dp),
              ) {
                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
              }
              Switch(
                checked = isVisible,
                onCheckedChange = { checked ->
                  val nextHidden = hiddenSet.toMutableSet()
                  if (checked) nextHidden.remove(card) else nextHidden.add(card)
                  onUpdateSettings { it.copy(hiddenHomeCardsCsv = nextHidden.joinToString(",") { c -> c.name }) }
                },
              )
            }
          }
        }
        Spacer(Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun QuickNavChip(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
) {
  AssistChip(
    onClick = onClick,
    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
    label = { Text(label) },
  )
}

internal fun resolveDisplayQuoteText(quote: MotivationalQuote, settings: UserSettings): String {
  val mode = when (settings.quoteLanguageMode) {
    QuoteLanguageMode.MATCH_APP -> if (settings.language == AppLanguage.DARI) QuoteLanguageMode.DARI_ONLY else QuoteLanguageMode.ENGLISH_ONLY
    QuoteLanguageMode.ENGLISH_ONLY,
    QuoteLanguageMode.DARI_ONLY,
    QuoteLanguageMode.BILINGUAL -> settings.quoteLanguageMode
  }
  return when (mode) {
    QuoteLanguageMode.ENGLISH_ONLY, QuoteLanguageMode.MATCH_APP -> quote.textEn
    QuoteLanguageMode.DARI_ONLY -> quote.textFa
    QuoteLanguageMode.BILINGUAL -> "${quote.textEn}\n\n${quote.textFa}"
  }
}

internal fun resolveDisplayQuoteAuthor(
  quote: MotivationalQuote,
  settings: UserSettings,
  unattributedLabel: String,
): String {
  val mode = when (settings.quoteLanguageMode) {
    QuoteLanguageMode.MATCH_APP -> if (settings.language == AppLanguage.DARI) QuoteLanguageMode.DARI_ONLY else QuoteLanguageMode.ENGLISH_ONLY
    QuoteLanguageMode.ENGLISH_ONLY,
    QuoteLanguageMode.DARI_ONLY,
    QuoteLanguageMode.BILINGUAL -> settings.quoteLanguageMode
  }
  val author = when (mode) {
    QuoteLanguageMode.DARI_ONLY -> quote.authorFa
    QuoteLanguageMode.BILINGUAL -> "${quote.authorEn} / ${quote.authorFa}"
    else -> quote.authorEn
  }
  return if (quote.isAttributed) author else "$author ($unattributedLabel)"
}
