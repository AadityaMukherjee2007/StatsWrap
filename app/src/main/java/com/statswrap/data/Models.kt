package com.statswrap.data

/** Represents a computed stat for display on a WrapCard. */
data class DataStat(
    val value: Double,
    val percentChange: Double, // positive = improvement, negative = decline
    val label: String
)

/** A single data point for trend charts. */
data class DataPoint(
    val timestamp: Long, // epoch millis
    val value: Double
)

/** Streak information for a category. */
data class StreakInfo(
    val currentStreak: Int,   // consecutive days logged
    val longestStreak: Int,   // all-time best streak
    val lastLoggedDate: Long? // epoch millis of last log entry
)

/** Time period for queries and card generation. */
sealed class Period {
    object Last7Days : Period()
    object Last30Days : Period()
    object AllTime : Period()

    fun days(): Long = when (this) {
        is Last7Days  -> 7L
        is Last30Days -> 30L
        is AllTime    -> Long.MAX_VALUE
    }
}

/** Classification of an insight's tone. */
enum class InsightType {
    INFO,    // neutral informational
    POSITIVE, // celebratory / encouraging
    NEUTRAL  // gentle nudge without guilt
}

/** UI state for the Home screen. */
data class HomeUiState(
    val isLoading: Boolean = false,
    val todaySummary: DailyWrap? = null,
    val categories: List<Category> = emptyList(),
    val stats: Map<String, Double?> = emptyMap(), // categoryId → latest value
    val streakInfo: Map<String, StreakInfo> = emptyMap(),
    val insights: List<String> = emptyList(),
    val error: String? = null
)

/** UI state for the Log screen. */
data class LogUiState(
    val isLoading: Boolean = false,
    val entries: List<LogEntry> = emptyList(),
    val selectedCategory: Category? = null,
    val successMessage: String? = null,
    val error: String? = null
)

/** UI state for the Cards screen. */
data class CardsUiState(
    val isLoading: Boolean = false,
    val cards: List<DailyWrap> = emptyList(),
    val categories: List<Category> = emptyList(),
    val categoryMap: Map<String, Category> = emptyMap(),
    val selectedCategory: Category? = null,
    val successMessage: String? = null,
    val error: String? = null
)

/** Best/worst single-day summary across all categories for a period. */
data class BestWorstDay(
    val bestDay: Long? = null,    // epoch millis (start of day)
    val bestValue: Double = 0.0,
    val worstDay: Long? = null,   // epoch millis (start of day)
    val worstValue: Double = 0.0
) {
    val hasData: Boolean get() = bestDay != null && worstDay != null
}

/** UI state for the Insights screen. */
data class InsightsUiState(
    val isLoading: Boolean = false,
    val selectedPeriod: Period = Period.Last7Days,
    val trendsByCategory: Map<String, List<DataPoint>> = emptyMap(), // categoryId → points
    val insights: List<String> = emptyList(),
    val categoryById: Map<String, Category> = emptyMap(),
    val categoryTotals: List<Pair<Category, Double>> = emptyList(),   // pre-sorted, top-N
    val bestWorstDay: BestWorstDay = BestWorstDay(),
    val error: String? = null
)

/** UI state for the Settings screen. */
data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val isExporting: Boolean = false,
    val isImporting: Boolean = false,
    val exportResult: String? = null,
    val successMessage: String? = null,
    val error: String? = null
)
