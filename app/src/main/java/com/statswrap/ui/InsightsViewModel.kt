package com.statswrap.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.statswrap.data.BestWorstDay
import com.statswrap.data.Category
import com.statswrap.data.DataPoint
import com.statswrap.data.InsightsUiState
import com.statswrap.data.Period
import com.statswrap.data.Repository
import com.statswrap.data.StatsWrapDatabase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.util.Calendar
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
class InsightsViewModel(
    application: Application,
    private val repository: Repository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(InsightsUiState(isLoading = true))
    val uiState: StateFlow<InsightsUiState> = _uiState.asStateFlow()

    // Tracks the selected period; changing it triggers a reload.
    private val _selectedPeriod = MutableStateFlow<Period>(Period.Last7Days)

    init {
        viewModelScope.launch {
            _selectedPeriod
                .flatMapLatest { period ->
                    val (currentStart, currentEnd) = periodBounds(period)
                    val (prevStart, prevEnd) = previousPeriodBounds(period)

                    combine(
                        repository.allCategories,
                        repository.getLogsInRange(currentStart, currentEnd),
                        repository.getLogsInRange(prevStart, prevEnd)
                    ) { categories, currentLogs, prevLogs ->
                        Triple(categories, currentLogs, prevLogs)
                    }
                }
                .catch { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.message) }
                }
                .collect { (categories, currentLogs, prevLogs) ->
                    val period = _selectedPeriod.value

                    // Group current period logs into DataPoint lists by category
                    val trendsByCategory: Map<String, List<DataPoint>> = currentLogs
                        .groupBy { it.categoryId }
                        .mapValues { (_, entries) ->
                            entries
                                .sortedBy { it.timestamp }
                                .map { DataPoint(timestamp = it.timestamp, value = it.value) }
                        }

                    // Only keep categories that have actual data, sorted by category sort order
                    val categoryById: Map<String, Category> = categories.associateBy { it.id }

                    // Build insight strings comparing current vs previous period
                    val insights = buildInsights(
                        trendsByCategory = trendsByCategory,
                        categoryById = categoryById,
                        prevLogs = prevLogs.groupBy { it.categoryId },
                        period = period
                    )

                    // Per-category totals (sorted desc, top 5) for the bar chart.
                    val categoryTotals: List<Pair<Category, Double>> = trendsByCategory
                        .mapNotNull { (id, points) ->
                            val cat = categoryById[id] ?: return@mapNotNull null
                            cat to points.sumOf { it.value }
                        }
                        .sortedByDescending { it.second }
                        .take(TOP_CATEGORY_COUNT)

                    // Best / worst single-day across all categories.
                    val bestWorstDay = computeBestWorstDay(currentLogs)

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            selectedPeriod = period,
                            trendsByCategory = trendsByCategory,
                            insights = insights,
                            categoryById = categoryById,
                            categoryTotals = categoryTotals,
                            bestWorstDay = bestWorstDay,
                            error = null
                        )
                    }
                }
        }
    }

    fun selectPeriod(period: Period) {
        _uiState.update { it.copy(isLoading = true) }
        _selectedPeriod.value = period
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /**
     * Returns [start, end] epoch-millis for the given period, ending now.
     */
    private fun periodBounds(period: Period): Pair<Long, Long> {
        val end = System.currentTimeMillis()
        val start = when (period) {
            is Period.Last7Days  -> end - 7L * 24 * 60 * 60 * 1000
            is Period.Last30Days -> end - 30L * 24 * 60 * 60 * 1000
            is Period.AllTime    -> 0L
        }
        return start to end
    }

    /**
     * Returns the immediately preceding equivalent window so we can compute
     * percentage change. For AllTime there is no previous window — returns
     * (0, 0) which yields no previous logs.
     */
    private fun previousPeriodBounds(period: Period): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        return when (period) {
            is Period.Last7Days -> {
                val end = now - 7L * 24 * 60 * 60 * 1000
                val start = end - 7L * 24 * 60 * 60 * 1000
                start to end
            }
            is Period.Last30Days -> {
                val end = now - 30L * 24 * 60 * 60 * 1000
                val start = end - 30L * 24 * 60 * 60 * 1000
                start to end
            }
            is Period.AllTime -> 0L to 0L
        }
    }

    /**
     * Generates 2–3 human-readable insight strings from the current and
     * previous period data.
     */
    private fun buildInsights(
        trendsByCategory: Map<String, List<DataPoint>>,
        categoryById: Map<String, Category>,
        prevLogs: Map<String, List<com.statswrap.data.LogEntry>>,
        period: Period
    ): List<String> {
        val insights = mutableListOf<String>()
        val numFmt = DecimalFormat("#,##0.##")

        // Sort categories by number of entries descending so the busiest ones
        // appear first, giving more interesting insights.
        val sortedCategoryIds = trendsByCategory.keys
            .sortedByDescending { trendsByCategory[it]?.size ?: 0 }

        for (categoryId in sortedCategoryIds) {
            if (insights.size >= 3) break
            val points = trendsByCategory[categoryId] ?: continue
            if (points.isEmpty()) continue
            val category = categoryById[categoryId] ?: continue

            val currentAvg = points.map { it.value }.average()
            val prevEntries = prevLogs[categoryId]
            val periodLabel = when (period) {
                is Period.Last7Days  -> "this week"
                is Period.Last30Days -> "this month"
                is Period.AllTime    -> "overall"
            }

            if (prevEntries != null && prevEntries.isNotEmpty()) {
                val prevAvg = prevEntries.map { it.value }.average()
                val pctChange = ((currentAvg - prevAvg) / prevAvg) * 100.0

                val direction = when {
                    pctChange > 0  -> "up"
                    pctChange < 0  -> "down"
                    else           -> "flat"
                }
                val absPct = numFmt.format(abs(pctChange))
                val avgStr = numFmt.format(currentAvg)

                if (direction == "flat") {
                    insights.add(
                        "Your ${category.name.lowercase()} average is ${avgStr} ${category.unit} " +
                        "$periodLabel — same as the previous period."
                    )
                } else {
                    insights.add(
                        "Your ${category.name.lowercase()} average is ${avgStr} ${category.unit} " +
                        "$periodLabel — $direction $absPct% vs the previous period."
                    )
                }
            } else {
                // No prior period data — just summarise
                val avgStr = numFmt.format(currentAvg)
                insights.add(
                    "Your ${category.name.lowercase()} average is ${avgStr} ${category.unit} $periodLabel."
                )
            }
        }

        // If no categories had data at all
        if (insights.isEmpty() && trendsByCategory.isEmpty()) {
            insights.add("No data logged yet — start tracking to see insights here.")
        }

        return insights
    }

    // ── Factory ───────────────────────────────────────────────────────────────

    companion object {
        private const val TOP_CATEGORY_COUNT = 5

        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = StatsWrapDatabase.getInstance(application)
                    val repo = Repository(db)
                    return InsightsViewModel(application, repo) as T
                }
            }
    }

    /**
     * Find the day (start-of-day millis) whose total value across all
     * categories is highest, and the day with the lowest non-zero total.
     * Returns an empty [BestWorstDay] when there is no data.
     */
    private fun computeBestWorstDay(entries: List<com.statswrap.data.LogEntry>): BestWorstDay {
        if (entries.isEmpty()) return BestWorstDay()

        val dailyTotals: Map<Long, Double> = entries
            .groupBy { startOfDay(it.timestamp) }
            .mapValues { (_, list) -> list.sumOf { it.value } }

        val best = dailyTotals.maxByOrNull { it.value } ?: return BestWorstDay()
        // Worst: smallest positive total so a 0-day isn't picked.
        val worst = dailyTotals
            .filter { it.value > 0.0 }
            .minByOrNull { it.value }
            ?: return BestWorstDay(bestDay = best.key, bestValue = best.value)

        return BestWorstDay(
            bestDay = best.key,
            bestValue = best.value,
            worstDay = worst.key,
            worstValue = worst.value
        )
    }

    private fun startOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timestamp
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
