package com.example.quotes

import android.content.Context
import com.example.calendar.SolarHijriCalendar
import com.example.database.QuoteStateEntity
import com.example.models.MotivationalQuote
import com.example.models.QuoteTopic
import com.example.repositories.LifeGardenRepository
import kotlinx.serialization.json.Json
import java.io.InputStream

object QuoteCatalogParser {
  private val json = Json { ignoreUnknownKeys = true }

  fun parse(rawJson: String): List<MotivationalQuote> =
    json.decodeFromString<List<MotivationalQuote>>(rawJson)

  fun loadFromStream(stream: InputStream): List<MotivationalQuote> =
    stream.bufferedReader().use { parse(it.readText()) }
}

/**
 * Pure non-repeating cycle selection engine so quotes never repeat until the full visible pool
 * is exhausted, even across app restarts or cycle boundaries.
 */
object QuoteSelectionEngine {

  fun selectNextQuote(
    allQuotes: List<MotivationalQuote>,
    states: List<QuoteStateEntity>,
    allowedTopics: Set<QuoteTopic> = emptySet(),
    avoidQuoteId: String? = null,
    seed: Long = System.currentTimeMillis(),
  ): Pair<MotivationalQuote, Int>? {
    if (allQuotes.isEmpty()) return null
    val stateById = states.associateBy { it.quoteId }

    val visible = allQuotes.filter { stateById[it.id]?.isHidden != true }
    val activePool = visible.ifEmpty { allQuotes }
    val topicFiltered = if (allowedTopics.isEmpty()) {
      activePool
    } else {
      activePool.filter { it.topic in allowedTopics }.ifEmpty { activePool }
    }

    val currentCycle = (states.maxOfOrNull { it.shownInCycle } ?: 1).coerceAtLeast(1)
    val lastShownOverallId = avoidQuoteId ?: states.maxByOrNull { it.lastShownAtMillis ?: 0L }?.quoteId

    // Unseen in current cycle within active visible pool
    val unseenInPool = activePool.filter { (stateById[it.id]?.shownInCycle ?: 0) < currentCycle }

    val candidatePool: List<MotivationalQuote>
    val nextCycle: Int
    if (unseenInPool.isNotEmpty()) {
      val unseenInTopics = if (allowedTopics.isEmpty()) emptyList() else unseenInPool.filter { it.topic in allowedTopics }
      candidatePool = unseenInTopics.ifEmpty { unseenInPool }
      nextCycle = currentCycle
    } else {
      // Full pool exhausted -> advance cycle and avoid back-to-back repeat across boundary
      nextCycle = currentCycle + 1
      val nonImmediate = topicFiltered.filter { it.id != lastShownOverallId }
      candidatePool = nonImmediate.ifEmpty { topicFiltered }
    }

    val withoutAvoid = if (candidatePool.size > 1 && lastShownOverallId != null) {
      candidatePool.filter { it.id != lastShownOverallId }.ifEmpty { candidatePool }
    } else {
      candidatePool
    }

    val index = kotlin.math.abs((seed xor (nextCycle * 7919L)).toInt()) % withoutAvoid.size
    return withoutAvoid[index] to nextCycle
  }
}

class QuoteRepository(
  private val context: Context,
  private val repository: LifeGardenRepository,
) {
  @Volatile
  private var cachedQuotes: List<MotivationalQuote>? = null

  fun loadQuotes(): List<MotivationalQuote> {
    cachedQuotes?.let { return it }
    val loaded = runCatching {
      context.assets.open("quotes_bilingual.json").use { QuoteCatalogParser.loadFromStream(it) }
    }.getOrDefault(emptyList())
    cachedQuotes = loaded
    return loaded
  }

  suspend fun getOrPickDailyQuote(
    allowedTopics: Set<QuoteTopic>,
    todayEpochDay: Long = SolarHijriCalendar.todayEpochDay(),
  ): MotivationalQuote? {
    val quotes = loadQuotes()
    if (quotes.isEmpty()) return null
    val states = repository.getQuoteStatesOnce()
    val stateById = states.associateBy { it.quoteId }

    val existingTodayState = states
      .filter { it.lastShownEpochDay == todayEpochDay }
      .maxByOrNull { it.lastShownAtMillis ?: 0L }
    if (existingTodayState != null && !existingTodayState.isHidden) {
      quotes.find { it.id == existingTodayState.quoteId }?.let { return it }
    }

    val picked = QuoteSelectionEngine.selectNextQuote(
      allQuotes = quotes,
      states = states,
      allowedTopics = allowedTopics,
      avoidQuoteId = states.maxByOrNull { it.lastShownAtMillis ?: 0L }?.quoteId,
      seed = todayEpochDay * 31337L + states.sumOf { it.shownCount },
    ) ?: return null

    repository.markQuoteShown(
      quoteId = picked.first.id,
      cycle = picked.second,
      epochDay = todayEpochDay,
      nowMillis = System.currentTimeMillis(),
    )
    return picked.first
  }

  suspend fun pickFreshQuote(
    allowedTopics: Set<QuoteTopic>,
    currentQuoteId: String? = null,
    todayEpochDay: Long = SolarHijriCalendar.todayEpochDay(),
  ): MotivationalQuote? {
    val quotes = loadQuotes()
    if (quotes.isEmpty()) return null
    val states = repository.getQuoteStatesOnce()
    val picked = QuoteSelectionEngine.selectNextQuote(
      allQuotes = quotes,
      states = states,
      allowedTopics = allowedTopics,
      avoidQuoteId = currentQuoteId,
      seed = System.nanoTime(),
    ) ?: return null

    repository.markQuoteShown(
      quoteId = picked.first.id,
      cycle = picked.second,
      epochDay = todayEpochDay,
      nowMillis = System.currentTimeMillis(),
    )
    return picked.first
  }
}
