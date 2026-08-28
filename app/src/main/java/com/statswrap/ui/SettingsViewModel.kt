package com.statswrap.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.statswrap.data.Repository
import com.statswrap.data.SettingsUiState
import com.statswrap.data.StatsWrapDatabase
import com.statswrap.data.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(private val repository: Repository) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = repository.getSettings() ?: UserSettings()
            _uiState.update { it.copy(settings = settings) }
        }
    }

    fun toggleNotifications() {
        viewModelScope.launch {
            val current = _uiState.value.settings
            val updated = current.copy(notificationsEnabled = !current.notificationsEnabled)
            repository.saveSettings(updated)
            _uiState.update { it.copy(settings = updated) }
        }
    }

    fun toggleCloudSync() {
        viewModelScope.launch {
            val current = _uiState.value.settings
            val updated = current.copy(cloudSyncEnabled = !current.cloudSyncEnabled)
            repository.saveSettings(updated)
            _uiState.update { it.copy(settings = updated) }
        }
    }

    fun setTheme(theme: String) {
        viewModelScope.launch {
            val current = _uiState.value.settings
            val updated = current.copy(theme = theme)
            repository.saveSettings(updated)
            _uiState.update { it.copy(settings = updated) }
        }
    }

    fun setReminderTime(time: String) {
        viewModelScope.launch {
            val current = _uiState.value.settings
            val updated = current.copy(reminderTime = time)
            repository.saveSettings(updated)
            _uiState.update { it.copy(settings = updated) }
        }
    }

    fun exportData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val result = repository.exportAll()
                _uiState.update { it.copy(isExporting = false, exportResult = result) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isExporting = false, error = e.message) }
            }
        }
    }

    fun importData(json: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            try {
                repository.importAll(json)
                _uiState.update { it.copy(isImporting = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isImporting = false, error = e.message) }
            }
        }
    }

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val db = StatsWrapDatabase.getInstance(application.applicationContext)
                return SettingsViewModel(Repository(db)) as T
            }
        }
    }
}
