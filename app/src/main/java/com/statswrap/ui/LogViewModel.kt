package com.statswrap.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.statswrap.data.Category
import com.statswrap.data.LogUiState
import com.statswrap.data.Repository
import com.statswrap.data.StatsWrapDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LogViewModel(
    private val repository: Repository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LogUiState(isLoading = true))
    val uiState: StateFlow<LogUiState> = _uiState.asStateFlow()

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.allCategories,
                repository.allLogEntries
            ) { categories, entries ->
                _categories.value = categories
                val currentSelected = _uiState.value.selectedCategory
                // Keep the selected category in sync if it still exists
                val refreshedSelected = when {
                    currentSelected != null -> {
                        categories.find { it.id == currentSelected.id } ?: currentSelected
                    }
                    categories.isNotEmpty() -> {
                        // Auto-select the first category on first load so the
                        // entry form is immediately visible to the user.
                        categories.first()
                    }
                    else -> null
                }
                LogUiState(
                    isLoading = false,
                    entries = entries.sortedByDescending { it.timestamp }.take(20),
                    selectedCategory = refreshedSelected,
                    error = null
                )
            }
                .catch { e ->
                    _uiState.update { it.copy(isLoading = false, error = e.message) }
                }
                .collect { state -> _uiState.value = state }
        }
    }

    fun selectCategory(category: Category) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun logEntry(value: Double, note: String?) {
        val category = _uiState.value.selectedCategory ?: return
        val categoryId = category.id
        val formattedValue = if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            "%.2f".format(value).trimEnd('0').trimEnd('.')
        }
        val message = "Logged $formattedValue ${category.unit} of ${category.name}"
        viewModelScope.launch {
            try {
                repository.logStat(categoryId, value, note?.takeIf { it.isNotBlank() })
                _uiState.update { it.copy(successMessage = message) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun deleteEntry(id: String) {
        viewModelScope.launch {
            try {
                repository.deleteLog(id)
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun clearSuccessMessage() {
        _uiState.update { it.copy(successMessage = null) }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val db = StatsWrapDatabase.getInstance(application)
                    return LogViewModel(Repository(db)) as T
                }
            }
    }
}
