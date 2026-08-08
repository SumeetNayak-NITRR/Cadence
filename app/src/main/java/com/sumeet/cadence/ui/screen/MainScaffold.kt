package com.sumeet.cadence.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.*
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.sumeet.cadence.ui.theme.*
import com.sumeet.cadence.data.FocusState

// ─────────────────────────────────────────────────────────────────────────────
// Screen destinations
// ─────────────────────────────────────────────────────────────────────────────

data class NavTab(
    val route:        String,
    val label:        String,
    val iconFilled:   ImageVector,
    val iconOutlined: ImageVector,
)

val navTabs = listOf(
    NavTab("home",     "Home",     Icons.Filled.Home,          Icons.Outlined.Home),
    NavTab("schedule", "Schedule", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavTab("stats",    "Stats",    Icons.Filled.BarChart,      Icons.Outlined.BarChart),
)

sealed class Screen(val route: String) {
    object Home     : Screen("home")
    object Schedule : Screen("schedule")
    object Stats    : Screen("stats")
    object Focus    : Screen("focus")
    object Profile  : Screen("profile")
    // Extra screens (no bottom nav)
    object Briefing  : Screen("briefing")
    object Goals     : Screen("goals")
    object Timetable : Screen("timetable")   // legacy alias
    object Settings  : Screen("settings")   // legacy alias → Profile
    object AppWhitelist : Screen("appWhitelist")
    object GoalDetail : Screen("goal_detail/{goalId}") {
        fun createRoute(goalId: String) = "goal_detail/$goalId"
    }
    object Onboarding : Screen("onboarding")
}

// ─────────────────────────────────────────────────────────────────────────────
// AppBottomNavigation — sliding pill indicator
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun AppBottomNavigation(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val colors    = LocalAppColors.current
    val typo      = LocalAppTypography.current
    val isNeum    = LocalIsNeumorphic.current

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route

    val selectedIndex = navTabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isNeum) Modifier.background(colors.background)
                else Modifier.background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            androidx.compose.ui.graphics.Color(0xFF111113),
                            androidx.compose.ui.graphics.Color(0xFF0A0A0C)
                        )
                    )
                )
            )
            .navigationBarsPadding()
    ) {
        // Top divider
        androidx.compose.foundation.Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
        ) {
            drawLine(
                color = if (isNeum) androidx.compose.ui.graphics.Color(0xFFD0D0D4)
                        else androidx.compose.ui.graphics.Color(0xFF2C2C2E),
                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                strokeWidth = 1f
            )
        }

        Row(
            modifier              = Modifier
                .fillMaxWidth()
                .height(68.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            navTabs.forEachIndexed { index, tab ->
                val isSelected = tab.route == currentRoute
                val iconColor by animateColorAsState(
                    targetValue   = if (isSelected) colors.primary else colors.textMuted,
                    animationSpec = tween(220),
                    label         = "navIconColor"
                )
                val icon = if (isSelected) tab.iconFilled else tab.iconOutlined

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) {
                            if (currentRoute != tab.route) {
                                navController.navigate(tab.route) {
                                    if (tab.route == Screen.Home.route) {
                                        popUpTo(Screen.Home.route) { inclusive = false }
                                        launchSingleTop = true
                                    } else {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Active pill highlight
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(Radius.full))
                                .background(colors.primary.copy(alpha = if (isNeum) 0.12f else 0.15f))
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector        = icon,
                            contentDescription = tab.label,
                            tint               = iconColor,
                            modifier           = Modifier.size(22.dp)
                        )
                        if (isSelected) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text     = tab.label,
                                style    = typo.caption.copy(color = colors.primary, fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
// MainScaffold — wires NavHost + AppBottomNavigation
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun MainScaffold() {
    val navController = rememberNavController()
    val colors        = LocalAppColors.current
    val context       = androidx.compose.ui.platform.LocalContext.current
    val prefs         = remember { com.sumeet.cadence.data.AppPreferences(context) }
    
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Content area
            Box(modifier = Modifier.weight(1f)) {
                NavHost(
                    navController    = navController,
                    startDestination = if (prefs.hasSeenOnboarding) Screen.Home.route else Screen.Onboarding.route,
                    modifier         = Modifier.fillMaxSize()
                ) {
                    composable(Screen.Onboarding.route) { 
                        OnboardingScreen(
                            navController = navController,
                            onComplete = {
                                prefs.hasSeenOnboarding = true
                                navController.navigate(Screen.Home.route) {
                                    popUpTo(Screen.Onboarding.route) { inclusive = true }
                                }
                            }
                        ) 
                    }
                    composable(Screen.Home.route)     { HomeScreen(navController) }
                    composable(Screen.Schedule.route) { TimetableScreen() }
                    // Alias for legacy routes
                    composable(Screen.Timetable.route) { TimetableScreen() }
                    composable(Screen.Stats.route)    { StatsScreen(navController) }
                    composable(Screen.Focus.route)    { FocusScreen(navController) }
                    composable(Screen.Profile.route)  { ProfileScreen(navController) }
                    // Legacy / extra screens
                    composable(Screen.Goals.route)    { 
                        GoalsScreen(
                            onBack = { navController.popBackStack() },
                            onGoalClick = { goalId ->
                                navController.navigate(Screen.GoalDetail.createRoute(goalId))
                            },
                            onFocusNow = { goalId ->
                                FocusState.setLinkedGoalId(goalId)
                                FocusState.setTimeLeft(25 * 60)
                                navController.navigate(Screen.Focus.route)
                            }
                        ) 
                    }
                    composable(Screen.Briefing.route) {
                        MorningBriefingScreen(onStartDay = {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Briefing.route) { inclusive = true }
                            }
                        })
                    }
                    composable(Screen.AppWhitelist.route) { AppWhitelistScreen(navController) }
                    composable(Screen.GoalDetail.route) { GoalDetailScreen(navController) }
                }
            }

            // Bottom Nav (Hidden on Onboarding)
            if (currentRoute != Screen.Onboarding.route) {
                AppBottomNavigation(navController = navController)
            }
        }
    }
}
