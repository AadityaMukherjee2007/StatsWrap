package com.statswrap.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.statswrap.data.Repository
import com.statswrap.data.StatsWrapDatabase
import com.statswrap.data.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * Exposes the saved user settings (especially the theme) as a hot StateFlow so
 * MainActivity can pass the value to StatsWrapTheme before the first frame.
 */
class ThemeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: Repository =
        Repository(StatsWrapDatabase.getInstance(application.applicationContext))

    val settings: StateFlow<UserSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings()
    )

    companion object {
        fun factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ThemeViewModel(application) as T
                }
            }
    }
}
