package com.statswrap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.statswrap.ui.CardsScreen
import com.statswrap.ui.HomeScreen
import com.statswrap.ui.InsightsScreen
import com.statswrap.ui.LogScreen
import com.statswrap.ui.SettingsScreen
import com.statswrap.ui.ThemeViewModel
import com.statswrap.ui.theme.StatsWrapTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Read the saved theme so the first frame already paints correctly
            // after the user picks "Light" / "Dark" in Settings.
            val application = applicationContext as android.app.Application
            val themeVm: ThemeViewModel = viewModel(
                factory = ThemeViewModel.factory(application)
            )
            val settings by themeVm.settings.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (settings.theme) {
                "light" -> false
                "dark"  -> true
                else    -> systemDark // "system" or anything unset
            }

            StatsWrapTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppRoot()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRoot() {
    var tab by remember { mutableStateOf(0) }
    // Bumped each time the user requests quick-log; LogScreen collects this
    // and runs a LaunchedEffect to focus the value field.
    var quickLogRequestTick by remember { mutableStateOf(0) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("StatsWrap") }) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Log") },
                    label = { Text("Log") }
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Default.Style, contentDescription = "Cards") },
                    label = { Text("Cards") }
                )
                NavigationBarItem(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    icon = { Icon(Icons.Default.Insights, contentDescription = "Insights") },
                    label = { Text("Insights") }
                )
                NavigationBarItem(
                    selected = tab == 4,
                    onClick = { tab = 4 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
                )
            }
        }
    ) { inner ->
        when (tab) {
            0 -> HomeScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner),
                onQuickLogClick = {
                    quickLogRequestTick += 1
                    tab = 1
                }
            )
            1 -> LogScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner),
                autoFocusToken = quickLogRequestTick
            )
            2 -> CardsScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
            )
            3 -> InsightsScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
            )
            4 -> SettingsScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(inner)
            )
        }
    }
}
