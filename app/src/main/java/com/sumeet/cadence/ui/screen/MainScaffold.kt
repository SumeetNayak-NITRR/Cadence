package com.sumeet.cadence.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sumeet.cadence.ui.theme.ColBackground
import com.sumeet.cadence.ui.theme.ColPrimaryAccent
import com.sumeet.cadence.ui.theme.ColSurface
import com.sumeet.cadence.ui.theme.TextSecondary

sealed class Screen(val route: String, val icon: String, val label: String) {
    object Home : Screen("home", "🏠", "Home")
    object Timetable : Screen("timetable", "🗓️", "Schedule")
    object Stats : Screen("stats", "📊", "Stats")
    
    // Hidden from Bottom Nav
    object Briefing : Screen("briefing", "", "")
    object Settings : Screen("settings", "", "")
    object Goals : Screen("goals", "", "")
}

val bottomNavItems = listOf(Screen.Home, Screen.Timetable, Screen.Stats)

@Composable
fun MainScaffold() {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            Column {
                Divider(color = ColSurface, thickness = 1.dp)
                NavigationBar(
                    containerColor = ColBackground,
                    contentColor = ColPrimaryAccent,
                    tonalElevation = 0.dp
                ) {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination

                    bottomNavItems.forEach { screen ->
                        val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                        NavigationBarItem(
                            icon = { Text(screen.icon, color = if (selected) Color.White else TextSecondary) },
                            label = { 
                                Text(
                                    text = screen.label, 
                                    color = if (selected) ColPrimaryAccent else TextSecondary 
                                ) 
                            },
                            selected = selected,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                unselectedIconColor = TextSecondary,
                                selectedTextColor = ColPrimaryAccent,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = ColSurface
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Briefing.route, // Start with briefing for demo purposes
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(ColBackground)
        ) {
            composable(Screen.Briefing.route) { 
                MorningBriefingScreen(onStartDay = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Briefing.route) { inclusive = true }
                    }
                }) 
            }
            composable(Screen.Home.route) { HomeScreen(navController) }
            composable(Screen.Timetable.route) { TimetableScreen() }
            composable(Screen.Stats.route) { StatsScreen() }
            composable(Screen.Settings.route) { SettingsScreen(onBack = { navController.popBackStack() }) }
            composable(Screen.Goals.route) { GoalsScreen(onBack = { navController.popBackStack() }) }
        }
    }
}
