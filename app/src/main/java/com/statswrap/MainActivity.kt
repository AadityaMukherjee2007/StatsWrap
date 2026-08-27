package com.statswrap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHostNavigator
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.statswrap.ui.theme.StatsWrapTheme

class MainActivity : ComponentActivity() {

    private lateinit var navController: NavHostController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StatsWrapTheme {
                // Initialize navigation
                navController = rememberNavController(
                    startDestination = "home"
                )

                // Optional: init Hilt ViewModels here
                // HiltViewModel(MainViewModel::class.java)

                // Bottom navigation graph
                NavHost(
                    navController = navController,
                    startDestination = "home",
                    modifier = Modifier.fillMaxSize(),
                ) {
                    composable("home") { HomeScreen(navController = navController) }
                    composable("log") { LogScreen(navController = navController) }
                    composable("cards") { CardsScreen(navController = navController) }
                    composable("insights") { InsightsScreen(navController = navController) }
                    composable("settings") { SettingsScreen(navController = navController) }
                }
            }
        }
    }
}