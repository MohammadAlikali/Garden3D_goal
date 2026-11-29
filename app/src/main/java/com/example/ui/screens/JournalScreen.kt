package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calendar.SolarHijriCalendar
import com.example.core.MainUiState
import com.example.database.JournalEntryEntity
import com.example.localization.LocalAppStrings
import com.example.models.AppLanguage
import com.example.models.JournalEntryType
import com.example.ui.components.EmptyStateCard
import com.example.ui.glass.GlassBottomSheet
import com.example.ui.glass.GlassCard

private data class JournalMoodOption(val key: String, val labelEn: String, val labelFa: String)

private val JOURNAL_MOODS = listOf(
  JournalMoodOption("Calm", "Calm", "آرام"),
  JournalMoodOption("Grateful", "Grateful", "سپاس‌گزار"),
  JournalMoodOption("Focused", "Focused", "متمرکز"),
  JournalMoodOption("Hopeful", "Hopeful", "امیدوار"),
  JournalMoodOption("Tired", "Tired", "خسته"),
  JournalMoodOption("Overwhelmed", "Overwhelmed", "تحت فشار"),
)

private fun localizedMoodLabel(moodKey: String, language: AppLanguage): String {
  val found = JOURNAL_MOODS.find { it.key.equals(moodKey, ignoreCase = true) }
  return when {
    found == null -> moodKey
    language == AppLanguage.DARI -> found.labelFa
    else -> found.labelEn
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun JournalScreen(
  uiState: MainUiState,
  onUpsertEntry: (JournalEntryEntity) -> Unit,
  onDeleteEntry: (Long) -> Unit,
  onExportJournalText: (String) -> Unit,
) {
  val strings = LocalAppStrings.current
  val settings = uiState.settings
  var query by remember { mutableStateOf("") }
  var selectedMoodFilter by remember { mutableStateOf<String?>(null) }
  var editingEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }

  val filtered = remember(uiState.journalEntries, query, selectedMoodFilter) {
    uiState.journalEntries.filter { entry ->
      val moodMatch = selectedMoodFilter == null || entry.moodTag.equals(selectedMoodFilter, ignoreCase = true)
      val qMatch = query.isBlank() ||
        entry.title.contains(query, ignoreCase = true) ||
        entry.content.contains(query, ignoreCase = true) ||
        entry.gratitudeText.contains(query, ignoreCase = true) ||
        entry.moodTag.contains(query, ignoreCase = true) ||
        entry.tagsCsv.contains(query, ignoreCase = true)
      moodMatch && qMatch
    }
  }

  Scaffold(
    containerColor = Color.Transparent,
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          editingEntry = JournalEntryEntity(
            dateEpochDay = uiState.todayEpochDay,
            content = "",
          )
        },
        modifier = Modifier.testTag("journal_add_fab"),
      ) {
        Icon(Icons.Rounded.EditNote, contentDescription = strings.newEntry)
      }
    },
  ) { padding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding)
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(vertical = 12.dp),
    ) {
      item {
        Image(
          painter = painterResource(id = R.drawable.img_journal_header_1795902215720),
          contentDescription = strings.journalTitle,
          modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(MaterialTheme.shapes.large),
          contentScale = ContentScale.Crop,
        )
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(strings.searchJournalHint) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("journal_search_input"),
          )
          FilledTonalButton(
            onClick = {
              val body = uiState.journalEntries.joinToString("\n\n---\n\n") { e ->
                "${SolarHijriCalendar.formatDate(e.dateEpochDay, settings.calendarSystem, settings.language)} | ${e.title} [${e.moodTag}]\n${e.content}\nGratitude: ${e.gratitudeText}\nTags: ${e.tagsCsv}"
              }
              onExportJournalText(body)
            },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(strings.exportJournal)
          }
        }
      }

      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            FilterChip(
              selected = selectedMoodFilter == null,
              onClick = { selectedMoodFilter = null },
              label = { Text(strings.allCategories) },
            )
          }
          items(JOURNAL_MOODS) { m ->
            FilterChip(
              selected = selectedMoodFilter.equals(m.key, ignoreCase = true),
              onClick = {
                selectedMoodFilter = if (selectedMoodFilter.equals(m.key, ignoreCase = true)) null else m.key
              },
              label = { Text(if (settings.language == AppLanguage.DARI) m.labelFa else m.labelEn) },
            )
          }
        }
      }

      if (filtered.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.MenuBook,
            title = strings.emptyJournalTitle,
            body = strings.emptyJournalBody,
            actionLabel = strings.newEntry,
            actionTestTag = "journal_empty_add",
            onAction = {
              editingEntry = JournalEntryEntity(dateEpochDay = uiState.todayEpochDay, content = "")
            },
          )
        }
      } else {
        items(filtered, key = { it.id }) { entry ->
          val tags = remember(entry.tagsCsv) {
            entry.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
          }
          GlassCard(
            onClick = { editingEntry = entry },
            reducedMotion = settings.reducedMotion,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().testTag("journal_entry_${entry.id}"),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = SolarHijriCalendar.formatDate(entry.dateEpochDay, settings.calendarSystem, settings.language),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  if (entry.moodTag.isNotBlank()) {
                    Surface(
                      color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                      shape = RoundedCornerShape(8.dp),
                    ) {
                      Text(
                        text = localizedMoodLabel(entry.moodTag, settings.language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                  }
                }
                IconButton(
                  onClick = { onDeleteEntry(entry.id) },
                  modifier = Modifier.size(48.dp),
                ) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete)
                }
              }
              if (entry.title.isNotBlank()) {
                Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              Text(entry.content, style = MaterialTheme.typography.bodyMedium)
              if (entry.gratitudeText.isNotBlank()) {
                Text(
                  text = entry.gratitudeText,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
              if (tags.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  tags.forEach { tag ->
                    Surface(
                      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                      shape = RoundedCornerShape(50),
                    ) {
                      Text(
                        text = "#$tag",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  editingEntry?.let { draft ->
    var title by remember(draft.id) { mutableStateOf(draft.title) }
    var content by remember(draft.id) { mutableStateOf(draft.content) }
    var gratitude by remember(draft.id) { mutableStateOf(draft.gratitudeText) }
    var moodTag by remember(draft.id) { mutableStateOf(draft.moodTag.ifBlank { "Calm" }) }
    var tagsCsv by remember(draft.id) { mutableStateOf(draft.tagsCsv) }
    var entryType by remember(draft.id) { mutableStateOf(draft.entryType) }

    GlassBottomSheet(onDismissRequest = { editingEntry = null }) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(strings.newEntry, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(JournalEntryType.entries) { t ->
            FilterChip(selected = entryType == t, onClick = { entryType = t }, label = { Text(t.name.replace('_', ' ')) })
          }
        }
        Text(strings.moodTagLabel, style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(JOURNAL_MOODS) { m ->
            FilterChip(
              selected = moodTag.equals(m.key, ignoreCase = true),
              onClick = { moodTag = m.key },
              label = { Text(if (settings.language == AppLanguage.DARI) m.labelFa else m.labelEn) },
            )
          }
        }
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text(strings.taskTitleHint) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = content,
          onValueChange = { content = it },
          label = { Text(strings.journalContentHint) },
          minLines = 4,
          modifier = Modifier.fillMaxWidth().testTag("journal_content_input"),
        )
        OutlinedTextField(
          value = gratitude,
          onValueChange = { gratitude = it },
          label = { Text(strings.gratitudeHint) },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = tagsCsv,
          onValueChange = { tagsCsv = it },
          label = { Text(strings.tagsHint) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("journal_tags_input"),
        )
        Button(
          onClick = {
            if (content.isNotBlank()) {
              onUpsertEntry(
                draft.copy(
                  title = title.trim(),
                  content = content.trim(),
                  moodTag = moodTag,
                  tagsCsv = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", "),
                  gratitudeText = gratitude.trim(),
                  entryType = entryType,
                ),
              )
              editingEntry = null
            }
          },
          enabled = content.isNotBlank(),
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("save_journal_btn"),
        ) {
          Text(strings.save)
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}
