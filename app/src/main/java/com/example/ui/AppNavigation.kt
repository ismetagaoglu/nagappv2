package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppDatabase
import com.example.data.local.AlarmRepository
import com.example.data.local.SettingsRepository
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current
    
    val database = remember { AppDatabase.getDatabase(context) }
    val alarmRepository = remember { AlarmRepository(database.alarmDao()) }
    val settingsRepository = remember { SettingsRepository(context) }
    
    val settings by settingsRepository.settingsFlow.collectAsState(initial = null)

    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                navController = navController,
                alarmRepository = alarmRepository,
                settings = settings
            )
        }
        composable("settings") {
            SettingsScreen(
                navController = navController,
                settingsRepository = settingsRepository,
                settings = settings
            )
        }
    }
}
