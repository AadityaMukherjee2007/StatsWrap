package com.statswrap.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.statswrap.data.Repository
import com.statswrap.data.SettingsUiState
import com.statswrap.data.StatsWrapDatabase
import com.statswrap.data.UserSettings
import com.statswrap.notifications.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(private val repository: Repository) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = repository.getSettings() ?: UserSettings()
            _uiState.update { it.copy(settings = settings) }
        }
    }

    fun toggleNotifications(context: Context) {
        viewModelScope.launch {
            val current = _uiState.value.settings
            val updated = current.copy(notificationsEnabled = !current.notificationsEnabled)
            repository.saveSettings(updated)
            _uiState.update { it.copy(settings = updated) }
            if (updated.notificationsEnabled) {
                ReminderScheduler.schedule(context.applicationContext, updated.reminderTime)
            } else {
                ReminderScheduler.cancel(context.applicationContext)
            }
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

    fun setReminderTime(time: String, context: Context) {
        viewModelScope.launch {
            val current = _uiState.value.settings
            val updated = current.copy(reminderTime = time)
            repository.saveSettings(updated)
            _uiState.update { it.copy(settings = updated) }
            // If the alarm is currently on, re-schedule with the new time so
            // the next fire is at the new hour:minute.
            if (updated.notificationsEnabled) {
                ReminderScheduler.schedule(context.applicationContext, updated.reminderTime)
            }
        }
    }

    /**
     * Build the export JSON and store it in [SettingsUiState.exportResult].
     * The Composable reads this and writes it to a user-picked URI via SAF.
     */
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

    /** Clear the cached export JSON once the Composable has written it out. */
    fun clearExportResult() {
        _uiState.update { it.copy(exportResult = null) }
    }

    /**
     * Read JSON from the user-picked [uri] and import it.
     */
    fun importJson(uri: Uri, context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader().readText()
                    } ?: throw IllegalStateException("Could not open file")
                }
                repository.importAll(json)
                _uiState.update { it.copy(isImporting = false, successMessage = "Import complete") }
            } catch (e: Exception) {
                _uiState.update { it.copy(isImporting = false, error = e.message) }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(successMessage = null, error = null) }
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
