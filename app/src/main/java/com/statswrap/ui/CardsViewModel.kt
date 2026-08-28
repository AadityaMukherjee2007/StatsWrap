package com.statswrap.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.statswrap.data.CardsUiState
import com.statswrap.data.Category
import com.statswrap.data.DailyWrap
import com.statswrap.data.Repository
import com.statswrap.data.StatsWrapDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class CardsViewModel(
    application: Application,
    private val repository: Repository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CardsUiState(isLoading = true))
    val uiState: StateFlow<CardsUiState> = _uiState.asStateFlow()

    // All wraps from DB; filtered view is derived on state update
    private var allWraps: List<DailyWrap> = emptyList()

    // Live categories from DB (default + custom). Keyed by id for O(1) lookup.
    private var allCategories: List<Category> = emptyList()
    private var categoryMap: Map<String, Category> = emptyMap()

    init {
        viewModelScope.launch {
            repository.allCategories
                .catch { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.message) }
                }
                .collectLatest { categories ->
                    allCategories = categories
                    categoryMap = categories.associateBy { it.id }
                    _uiState.update { it.copy(categoryMap = categoryMap, categories = allCategories) }
                }
        }

        viewModelScope.launch {
            repository.allDailyWraps
                .catch { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.message) }
                }
                .collectLatest { wraps ->
                    allWraps = wraps
                    applyFilter(_uiState.value.selectedCategory)
                }
        }
    }

    fun filterByCategory(category: Category?) {
        _uiState.update { it.copy(selectedCategory = category) }
        applyFilter(category)
    }

    private fun applyFilter(category: Category?) {
        val filtered = if (category == null) {
            allWraps
        } else {
            allWraps.filter { it.categoryId == category.id }
        }
        _uiState.update { it.copy(isLoading = false, cards = filtered, error = null) }
    }

    fun generateCard(categoryId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val now = System.currentTimeMillis()
                val sevenDaysMillis = 7L * 24 * 60 * 60 * 1000
                val periodStart = now - sevenDaysMillis
                val periodEnd = now

                val avg = repository.getAverageByCategory(categoryId) ?: 0.0
                val category = categoryMap[categoryId]
                val tagline = buildTagline(category, avg)

                val wrap = DailyWrap(
                    id = UUID.randomUUID().toString(),
                    categoryId = categoryId,
                    periodStart = periodStart,
                    periodEnd = periodEnd,
                    value = avg,
                    tagline = tagline
                )
                repository.saveDailyWrap(wrap)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        successMessage = "Card created"
                    )
                }
                // allDailyWraps flow will update allWraps and re-apply filter automatically
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun clearSuccessMessage() {
        _uiState.update { it.copy(successMessage = null) }
    }

    /**
     * Builds a plain-text "share card" string for a wrap. Used by the share
     * intent on each card. Bitmap rendering is a follow-up.
     */
    fun buildShareText(wrap: DailyWrap): String {
        val category = categoryMap[wrap.categoryId]
        val categoryName = category?.name ?: wrap.categoryId.replaceFirstChar { it.uppercase() }
        val unit = category?.unit.orEmpty()
        val formattedValue = if (wrap.value == wrap.value.toLong().toDouble()) {
            wrap.value.toLong().toString()
        } else {
            "%.1f".format(wrap.value)
        }
        val valueAndUnit = if (unit.isBlank()) formattedValue else "$formattedValue$unit"
        val taglinePart = if (wrap.tagline.isNotBlank()) " — ${wrap.tagline}" else ""
        return "StatsWrap card: $categoryName $valueAndUnit$taglinePart"
    }

    private fun buildTagline(category: Category?, value: Double): String {
        if (category == null) return "Great work this week!"
        val formatted = if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            "%.1f".format(value)
        }
        return when (category.id) {
            "fitness"  -> "Averaged $formatted ${category.unit} — keep it up!"
            "money"    -> "Averaged ${category.unit}$formatted per day this week."
            "sleep"    -> "You averaged $formatted ${category.unit} of sleep."
            "screen"   -> "Screen time averaged $formatted ${category.unit} — stay mindful."
            "mood"     -> "Your mood averaged $formatted / 10 this week."
            "reading"  -> "Averaged $formatted ${category.unit} this week — nice habit!"
            "water"    -> "You drank $formatted ${category.unit} per day on average."
            "steps"    -> "You walked $formatted ${category.unit} per day on average."
            else       -> "Averaged $formatted ${category.unit} this week."
        }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = StatsWrapDatabase.getInstance(application)
                    val repo = Repository(db)
                    return CardsViewModel(application, repo) as T
                }
            }
    }
}
