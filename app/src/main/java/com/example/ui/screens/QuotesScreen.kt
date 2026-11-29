package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.MainUiState
import com.example.localization.LocalAppStrings
import com.example.models.*
import com.example.ui.glass.GlassButton
import com.example.ui.glass.GlassCard

private enum class QuoteTab {
  BROWSE,
  FAVORITES,
  HISTORY,
  HIDDEN,
}

@Composable
fun QuotesScreen(
  uiState: MainUiState,
  onRefreshDailyQuote: () -> Unit,
  onToggleFavorite: (String) -> Unit,
  onSetHidden: (String, Boolean) -> Unit,
  onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
  onOpenNotificationSettingsScreen: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val settings = uiState.settings
  val stateById = remember(uiState.quoteStates) { uiState.quoteStates.associateBy { it.quoteId } }

  var selectedTab by remember { mutableStateOf(QuoteTab.BROWSE) }
  var selectedTopic by remember { mutableStateOf<QuoteTopic?>(null) }
  var searchQuery by remember { mutableStateOf("") }

  val filteredQuotes = remember(uiState.quoteCatalog, stateById, selectedTab, selectedTopic, searchQuery) {
    val qLower = searchQuery.trim().lowercase()
    val base = when (selectedTab) {
      QuoteTab.BROWSE -> uiState.quoteCatalog.filter { stateById[it.id]?.isHidden != true }
      QuoteTab.FAVORITES -> uiState.quoteCatalog.filter { stateById[it.id]?.isFavorite == true }
      QuoteTab.HISTORY -> uiState.quoteCatalog
        .filter { (stateById[it.id]?.shownCount ?: 0) > 0 }
        .sortedByDescending { stateById[it.id]?.lastShownAtMillis ?: 0L }
      QuoteTab.HIDDEN -> uiState.quoteCatalog.filter { stateById[it.id]?.isHidden == true }
    }
    base.filter { quote ->
      (selectedTopic == null || quote.topic == selectedTopic) &&
        (qLower.isEmpty() ||
          quote.textEn.lowercase().contains(qLower) ||
          quote.textFa.lowercase().contains(qLower) ||
          quote.authorEn.lowercase().contains(qLower) ||
          quote.authorFa.lowercase().contains(qLower))
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    contentPadding = PaddingValues(vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Today's Spotlight Quote Card
    uiState.dailyQuote?.let { daily ->
      val dailyState = stateById[daily.id]
      val isFav = dailyState?.isFavorite == true
      item {
        GlassCard(
          elevated = true,
          reducedMotion = settings.reducedMotion,
          modifier = Modifier.fillMaxWidth().testTag("daily_quote_spotlight"),
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AssistChip(
                onClick = {},
                label = { Text(strings.dailyQuoteCardTitle) },
                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
              )
              Row {
                IconButton(onClick = { onToggleFavorite(daily.id) }, modifier = Modifier.size(48.dp)) {
                  Icon(
                    imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = strings.favoriteQuotesTab,
                    tint = if (isFav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(onClick = { onSetHidden(daily.id, true) }, modifier = Modifier.size(48.dp)) {
                  Icon(Icons.Rounded.VisibilityOff, contentDescription = strings.hideQuoteAction)
                }
              }
            }

            Text(
              text = resolveDisplayQuoteText(daily, settings),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Medium,
            )
            Text(
              text = resolveDisplayQuoteAuthor(daily, settings, strings.quoteUnattributedLabel),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              GlassButton(
                onClick = onRefreshDailyQuote,
                primary = true,
                modifier = Modifier.testTag("fresh_quote_btn"),
              ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.nextQuoteAction)
              }
              OutlinedButton(
                onClick = onOpenNotificationSettingsScreen,
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.quoteFrequencyName(settings.quoteNotificationFrequency))
              }
            }
          }
        }
      }
    }

    // Quote Language Display Toggle
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(QuoteLanguageMode.entries) { mode ->
          FilterChip(
            selected = settings.quoteLanguageMode == mode,
            onClick = { onUpdateSettings { it.copy(quoteLanguageMode = mode) } },
            label = { Text(strings.quoteLanguageModeName(mode)) },
            modifier = Modifier.testTag("quote_lang_${mode.name}"),
          )
        }
      }
    }

    // Search + Tabs + Topic Chips
    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        placeholder = { Text(strings.searchJournalHint.replace("...", "")) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("quotes_search_input"),
      )
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = selectedTab == QuoteTab.BROWSE,
            onClick = { selectedTab = QuoteTab.BROWSE },
            label = { Text("${strings.browseQuotesTab} (${uiState.quoteCatalog.size})") },
          )
        }
        item {
          val favCount = uiState.quoteStates.count { it.isFavorite }
          FilterChip(
            selected = selectedTab == QuoteTab.FAVORITES,
            onClick = { selectedTab = QuoteTab.FAVORITES },
            label = { Text("${strings.favoriteQuotesTab} ($favCount)") },
          )
        }
        item {
          val histCount = uiState.quoteStates.count { it.shownCount > 0 }
          FilterChip(
            selected = selectedTab == QuoteTab.HISTORY,
            onClick = { selectedTab = QuoteTab.HISTORY },
            label = { Text("${strings.quoteHistoryTab} ($histCount)") },
          )
        }
        item {
          val hiddenCount = uiState.quoteStates.count { it.isHidden }
          FilterChip(
            selected = selectedTab == QuoteTab.HIDDEN,
            onClick = { selectedTab = QuoteTab.HIDDEN },
            label = { Text("${strings.hiddenQuotesLabel} ($hiddenCount)") },
          )
        }
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = selectedTopic == null,
            onClick = { selectedTopic = null },
            label = { Text(strings.allCategories) },
          )
        }
        items(QuoteTopic.entries) { topic ->
          FilterChip(
            selected = selectedTopic == topic,
            onClick = { selectedTopic = if (selectedTopic == topic) null else topic },
            label = { Text(strings.quoteTopicName(topic)) },
          )
        }
      }
    }

    items(filteredQuotes.take(120), key = { it.id }) { quote ->
      val st = stateById[quote.id]
      val isFav = st?.isFavorite == true
      val isHidden = st?.isHidden == true
      GlassCard(
        reducedMotion = settings.reducedMotion,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            AssistChip(onClick = {}, label = { Text(strings.quoteTopicName(quote.topic)) })
            Row {
              IconButton(onClick = { onToggleFavorite(quote.id) }, modifier = Modifier.size(48.dp)) {
                Icon(
                  imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                  contentDescription = strings.favoriteQuotesTab,
                  tint = if (isFav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(onClick = { onSetHidden(quote.id, !isHidden) }, modifier = Modifier.size(48.dp)) {
                Icon(
                  imageVector = if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                  contentDescription = if (isHidden) strings.unhideQuoteAction else strings.hideQuoteAction,
                )
              }
            }
          }
          Text(resolveDisplayQuoteText(quote, settings), style = MaterialTheme.typography.bodyMedium)
          Text(
            text = resolveDisplayQuoteAuthor(quote, settings, strings.quoteUnattributedLabel),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
