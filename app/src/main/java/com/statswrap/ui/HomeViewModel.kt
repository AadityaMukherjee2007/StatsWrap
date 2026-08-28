package com.statswrap.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.statswrap.data.Category
import com.statswrap.data.HomeUiState
import com.statswrap.data.Repository
import com.statswrap.data.StreakInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

class HomeViewModel(private val repository: Repository) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            try {
                // Combine categories and all log entries into one reactive stream
                combine(
                    repository.allCategories,
                    repository.allLogEntries
                ) { categories, allEntries ->
                    // Start-of-today in epoch millis
                    val todayStart = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis

                    // Latest value per category (most recent log entry regardless of date)
                    val latestStats: Map<String, Double?> = categories.associate { cat ->
                        val latest = allEntries
                            .filter { it.categoryId == cat.id }
                            .maxByOrNull { it.timestamp }
                        cat.id to latest?.value
                    }

                    // Entries logged today
                    val todayEntries = allEntries.filter { it.timestamp >= todayStart }
                    val loggedTodayCount = todayEntries
                        .map { it.categoryId }
                        .distinct()
                        .size

                    // Simple streak info: count consecutive days with at least one entry,
                    // working backwards from today
                    val streakInfo: Map<String, StreakInfo> = categories.associate { cat ->
                        cat.id to computeStreak(
                            timestamps = allEntries
                                .filter { it.categoryId == cat.id }
                                .map { it.timestamp }
                        )
                    }

                    // Insight string
                    val insight = buildInsight(loggedTodayCount, categories.size)

                    HomeUiState(
                        isLoading = false,
                        categories = categories.sortedWith(
                            compareByDescending<Category> { it.isFavorite }
                                .thenBy { it.sortOrder }
                        ),
                        stats = latestStats,
                        streakInfo = streakInfo,
                        insights = listOf(insight),
                        error = null
                    )
                }.collect { state ->
                    _uiState.value = state
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    /**
     * Computes current and longest streaks from a list of entry timestamps.
     * A "day" boundary is midnight local time.
     */
    private fun computeStreak(timestamps: List<Long>): StreakInfo {
        if (timestamps.isEmpty()) {
            return StreakInfo(currentStreak = 0, longestStreak = 0, lastLoggedDate = null)
        }

        // Reduce timestamps to a sorted set of unique calendar day numbers
        // (days since epoch in local timezone)
        val msPerDay = 24 * 60 * 60 * 1000L
        val tzOffset = Calendar.getInstance().timeZone.getOffset(System.currentTimeMillis()).toLong()
        val uniqueDays = timestamps
            .map { ((it + tzOffset) / msPerDay).toInt() }
            .toSortedSet()
            .toList() // ascending

        val todayDay = ((System.currentTimeMillis() + tzOffset) / msPerDay).toInt()
        val lastDay = uniqueDays.last()

        // Current streak: consecutive days ending at today or yesterday
        var current = 0
        if (lastDay == todayDay || lastDay == todayDay - 1) {
            var prev = lastDay
            for (i in uniqueDays.indices.reversed()) {
                if (uniqueDays[i] == prev) {
                    current++
                    prev--
                } else {
                    break
                }
            }
        }

        // Longest streak across all time
        var longest = 1
        var run = 1
        for (i in 1 until uniqueDays.size) {
            run = if (uniqueDays[i] == uniqueDays[i - 1] + 1) run + 1 else 1
            if (run > longest) longest = run
        }

        return StreakInfo(
            currentStreak = current,
            longestStreak = longest,
            lastLoggedDate = timestamps.max()
        )
    }

    private fun buildInsight(loggedToday: Int, totalCategories: Int): String {
        return when {
            loggedToday == 0 -> "Nothing logged yet today — tap a category to get started"
            loggedToday == 1 -> "You logged 1 stat today, keep it going"
            loggedToday == totalCategories && totalCategories > 0 ->
                "You logged all $loggedToday stats today — great consistency"
            else -> "You logged $loggedToday stat${if (loggedToday != 1) "s" else ""} today"
        }
    }

    // Factory so screens can create this ViewModel without Hilt
    class Factory(private val repository: Repository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
                return HomeViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
