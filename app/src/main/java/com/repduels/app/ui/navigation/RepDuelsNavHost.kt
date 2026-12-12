package com.repduels.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.ui.screens.AuthScreen
import com.repduels.app.ui.screens.DashboardScreen
import com.repduels.app.ui.screens.DuelArenaScreen
import com.repduels.app.ui.screens.LandingScreen
import com.repduels.app.ui.screens.LeaderboardScreen
import com.repduels.app.ui.screens.MatchmakingScreen
import com.repduels.app.ui.screens.ProfileScreen
import com.repduels.app.ui.screens.ResultsScreen
import com.repduels.app.ui.screens.SettingsScreen

object Routes {
    const val LANDING = "landing"
    const val AUTH = "auth"
    const val DASHBOARD = "dashboard"
    const val MATCHMAKING = "matchmaking"
    const val DUEL = "duel/{roomId}"
    const val RESULTS = "results/{roomId}"
    const val LEADERBOARD = "leaderboard"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"

    fun duel(roomId: String) = "duel/$roomId"
    fun results(roomId: String) = "results/$roomId"
}

@Composable
fun RepDuelsNavHost(
    isDarkTheme: Boolean = false,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    navController: NavHostController = rememberNavController()
) {
    val startDestination = if (FirebaseRepository.currentUser != null) {
        Routes.DASHBOARD
    } else {
        Routes.LANDING
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.LANDING) {
            LandingScreen(
                onStartDuelling = {
                    val target = if (FirebaseRepository.currentUser != null) {
                        Routes.MATCHMAKING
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
                }
            )
        }

        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onQuickMatchClick = { navController.navigate(Routes.MATCHMAKING) },
                onViewLeaderboardClick = {
                    navController.navigate(Routes.LEADERBOARD) { launchSingleTop = true }
                },
                onViewProfileClick = {
                    navController.navigate(Routes.PROFILE) { launchSingleTop = true }
                }
            )
        }

        composable(Routes.MATCHMAKING) {
            MatchmakingScreen(
                onNavigateBack = { navController.popBackStack() },
                onMatchFound = { roomId ->
                    navController.navigate(Routes.duel(roomId)) {
                        popUpTo(Routes.MATCHMAKING) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.DUEL,
            arguments = listOf(navArgument("roomId") { type = NavType.StringType })
        ) { backStackEntry ->
            val roomId = backStackEntry.arguments?.getString("roomId").orEmpty()
            DuelArenaScreen(
                roomId = roomId,
                onMatchFinished = { finishedRoomId ->
                    navController.navigate(Routes.results(finishedRoomId)) {
                        popUpTo(Routes.duel(finishedRoomId)) { inclusive = true }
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
                }
            )
        }

        composable(Routes.LEADERBOARD) {
            LeaderboardScreen()
        }

        composable(Routes.PROFILE) {
            ProfileScreen()
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = onToggleDarkTheme,
                onSignOut = {
                    FirebaseRepository.signOut()
                    navController.navigate(Routes.LANDING) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
