package com.repduels.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.repduels.app.data.ExerciseType
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.data.UserProfile
import com.repduels.app.ui.components.AiCoachSheet
import com.repduels.app.ui.components.AiCoachTab
import com.repduels.app.ui.components.NavDock
import com.repduels.app.ui.components.NavTab
import com.repduels.app.ui.components.RepDuelsBackground
import com.repduels.app.ui.screens.AboutScreen
import com.repduels.app.ui.screens.AuthScreen
import com.repduels.app.ui.screens.ChallengeInviteScreen
import com.repduels.app.ui.screens.DashboardScreen
import com.repduels.app.ui.screens.DuelArenaScreen
import com.repduels.app.ui.screens.DuelHistoryScreen
import com.repduels.app.ui.screens.LandingScreen
import com.repduels.app.ui.screens.LeaderboardScreen
import com.repduels.app.ui.screens.MatchmakingScreen
import com.repduels.app.ui.screens.ProfileScreen
import com.repduels.app.ui.screens.QuestsScreen
import com.repduels.app.ui.screens.ResultsScreen
import com.repduels.app.ui.screens.SettingsScreen
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsTheme

object Routes {
    const val LANDING = "landing"
    const val AUTH = "auth"
    const val DASHBOARD = "dashboard"
    const val MATCHMAKING = "matchmaking"
    const val DUEL = "duel/{roomId}?exercise={exercise}"
    const val RESULTS = "results/{roomId}"
    const val DUEL_HISTORY = "duel_history"
    const val LEADERBOARD = "leaderboard"
    const val PROFILE = "profile"
    const val QUESTS = "quests"
    const val CHALLENGE_INVITE = "challenge_invite"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    fun duel(roomId: String, exerciseType: ExerciseType = ExerciseType.PUSH_UPS) =
        "duel/$roomId?exercise=${exerciseType.name}"
    fun results(roomId: String) = "results/$roomId"
}

@Composable
fun RepDuelsNavHost(
    isDarkTheme: Boolean = false,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    navController: NavHostController = rememberNavController()
) {
    val colors = RepDuelsColors()
    val prefs by PreferencesRepository.preferences.collectAsState()

    var lastObservedPrefDark by remember { mutableStateOf(prefs.isDarkTheme) }
    LaunchedEffect(prefs.isDarkTheme) {
        if (prefs.isDarkTheme != lastObservedPrefDark) {
            lastObservedPrefDark = prefs.isDarkTheme
            onToggleDarkTheme(prefs.isDarkTheme)
        }
    }

    var showAiCoach by remember { mutableStateOf(false) }
    var aiCoachInitialTab by remember { mutableStateOf(AiCoachTab.CHAT) }
    var coachProfile by remember { mutableStateOf<UserProfile?>(null) }

    LaunchedEffect(showAiCoach, FirebaseRepository.currentUser?.uid) {
        if (showAiCoach) {
            val uid = FirebaseRepository.currentUser?.uid
            if (!uid.isNullOrBlank()) {
                runCatching { FirebaseRepository.getUserProfile(uid) }.getOrNull()?.let {
                    coachProfile = it
                }
            }
        }
    }

    val startDestination = remember {
        if (FirebaseRepository.currentUser != null) Routes.DASHBOARD else Routes.LANDING
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val selectedDockTab = remember(currentRoute) {
        NavTab.entries.firstOrNull { it.route == currentRoute }
    }

    RepDuelsBackground(
        modifier = Modifier.fillMaxSize()
    ) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Routes.LANDING) {
                LandingScreen(
                    onStartDuelling = {
                        val target = if (FirebaseRepository.currentUser != null) {
                            Routes.DASHBOARD
                        } else {
                            Routes.AUTH
                        }
                        navController.navigate(target)
                    },
                    onLoginClick = {
                        navController.navigate(Routes.AUTH)
                    }
                )
            }

            composable(Routes.AUTH) {
                AuthScreen(
                    onAuthSuccess = {
                        navController.navigate(Routes.DASHBOARD) {
                            popUpTo(Routes.LANDING) { inclusive = true }
                        }
                    },
                    onGuestContinue = {
                        navController.navigate(Routes.DASHBOARD) {
                            popUpTo(Routes.LANDING) { inclusive = true }
                        }
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    onQuickMatchClick = {
                        navController.navigate(Routes.MATCHMAKING)
                    },
                    onStartSoloDuel = {
                        navController.navigate(Routes.duel("solo"))
                    },
                    onChallengeInviteClick = {
                        navController.navigate(Routes.CHALLENGE_INVITE)
                    },
                    onQuestsClick = {
                        navController.navigate(Routes.QUESTS)
                    },
                    onViewLeaderboardClick = {
                        navController.navigate(Routes.LEADERBOARD) {
                            popUpTo(Routes.DASHBOARD) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onViewProfileClick = {
                        navController.navigate(Routes.PROFILE) {
                            popUpTo(Routes.DASHBOARD) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenAiCoach = {
                        aiCoachInitialTab = AiCoachTab.CHAT
                        showAiCoach = true
                    },
                    onOpenExerciseReviewer = {
                        aiCoachInitialTab = AiCoachTab.REVIEWER
                        showAiCoach = true
                    }
                )
            }

            composable(Routes.MATCHMAKING) {
                MatchmakingScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onMatchFound = { roomId, exerciseType ->
                        navController.navigate(Routes.duel(roomId, exerciseType)) {
                            popUpTo(Routes.MATCHMAKING) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Routes.DUEL,
                arguments = listOf(
                    navArgument("roomId") { type = NavType.StringType },
                    navArgument("exercise") {
                        type = NavType.StringType
                        defaultValue = ExerciseType.PUSH_UPS.name
                    }
                )
            ) { backStackEntry ->
                val roomId = backStackEntry.arguments?.getString("roomId").orEmpty()
                val exerciseType = ExerciseType.fromName(backStackEntry.arguments?.getString("exercise"))
                DuelArenaScreen(
                    roomId = roomId,
                    initialExerciseType = exerciseType,
                    onMatchFinished = { finishedRoomId ->
                        navController.navigate(Routes.results(finishedRoomId)) {
                            popUpTo(Routes.DUEL) { inclusive = true }
                        }
                    },
                    onExitDuel = {
                        navController.navigate(Routes.DASHBOARD) {
                            popUpTo(Routes.DASHBOARD) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Routes.RESULTS,
                arguments = listOf(navArgument("roomId") { type = NavType.StringType })
            ) { backStackEntry ->
                val roomId = backStackEntry.arguments?.getString("roomId").orEmpty()
                ResultsScreen(
                    roomId = roomId,
                    onRematch = {
                        navController.navigate(Routes.MATCHMAKING) {
                            popUpTo(Routes.DASHBOARD) { inclusive = false }
                        }
                    },
                    onReturnToDashboard = {
                        navController.navigate(Routes.DASHBOARD) {
                            popUpTo(Routes.DASHBOARD) { inclusive = true }
                        }
                    },
                    onOpenAiCoach = {
                        aiCoachInitialTab = AiCoachTab.CHAT
                        showAiCoach = true
                    }
                )
            }

            composable(Routes.DUEL_HISTORY) {
                DuelHistoryScreen(
                    onQueueDuel = {
                        navController.navigate(Routes.MATCHMAKING)
                    },
                    onRematch = {
                        navController.navigate(Routes.MATCHMAKING)
                    }
                )
            }

            composable(Routes.LEADERBOARD) {
                LeaderboardScreen()
            }

            composable(Routes.PROFILE) {
                ProfileScreen(
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenQuests = { navController.navigate(Routes.QUESTS) },
                    onOpenAiCoach = {
                        aiCoachInitialTab = AiCoachTab.CHAT
                        showAiCoach = true
                    }
                )
            }

            composable(Routes.QUESTS) {
                QuestsScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Routes.CHALLENGE_INVITE) {
                ChallengeInviteScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onEnterLobby = { roomId ->
                        navController.navigate(Routes.duel(roomId)) {
                            popUpTo(Routes.CHALLENGE_INVITE) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = onToggleDarkTheme,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    onSignOut = {
                        coachProfile = null
                        navController.navigate(Routes.LANDING) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.ABOUT) {
                AboutScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onReturnToArena = {
                        navController.navigate(Routes.DASHBOARD) {
                            popUpTo(Routes.DASHBOARD) { inclusive = true }
                        }
                    }
                )
            }
        }

        if (selectedDockTab != null) {
            NavDock(
                selectedTab = selectedDockTab,
                onSelectTab = { tab ->
                    navController.navigate(tab.route) {
                        popUpTo(Routes.DASHBOARD) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        AiCoachSheet(
            visible = showAiCoach,
            onDismiss = { showAiCoach = false },
            userProfile = coachProfile,
            initialTab = aiCoachInitialTab
        )
    }
}

