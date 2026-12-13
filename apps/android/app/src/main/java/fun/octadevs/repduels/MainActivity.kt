package `fun`.octadevs.repduels

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import `fun`.octadevs.repduels.cv.ExerciseType
import `fun`.octadevs.repduels.cv.PushUpType
import `fun`.octadevs.repduels.data.DuelConnectionState
import `fun`.octadevs.repduels.data.OnlineMatchSummary
import `fun`.octadevs.repduels.data.RepDuelsRepository
import `fun`.octadevs.repduels.notifications.WorkoutReminderScheduler
import `fun`.octadevs.repduels.ui.components.BodyProfileDialog
import `fun`.octadevs.repduels.ui.components.FloatingNavDock
import `fun`.octadevs.repduels.ui.components.NavTab
import `fun`.octadevs.repduels.ui.screens.AuthScreen
import `fun`.octadevs.repduels.ui.screens.CameraDuelScreen
import `fun`.octadevs.repduels.ui.screens.CoachChatScreen
import `fun`.octadevs.repduels.ui.screens.DuelsScreen
import `fun`.octadevs.repduels.ui.screens.HomeScreen
import `fun`.octadevs.repduels.ui.screens.LeaderboardScreen
import `fun`.octadevs.repduels.ui.screens.ProfileScreen
import `fun`.octadevs.repduels.ui.screens.ResultsScreen
import `fun`.octadevs.repduels.ui.screens.SessionResultData
import `fun`.octadevs.repduels.ui.screens.SettingsScreen
import `fun`.octadevs.repduels.ui.screens.SplashScreen
import `fun`.octadevs.repduels.ui.screens.TrackerScreen
import `fun`.octadevs.repduels.ui.screens.WelcomeScreen
import `fun`.octadevs.repduels.ui.screens.WorkoutsScreen
import `fun`.octadevs.repduels.ui.theme.RepDuelsColors
import `fun`.octadevs.repduels.ui.theme.RepDuelsTheme

private object Routes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val HOME = "home"
    const val WORKOUTS = "workouts"
    const val TRACKER = "tracker"
    const val COACH = "coach"
    const val DUELS = "duels"
    const val PROFILE = "profile"
    const val CAMERA = "camera/{type}/{duration}"
    const val DUEL = "duel"
    const val RESULTS = "results"
    const val BOARD = "board"
    const val SETTINGS = "settings"
    const val AUTH = "auth"

    fun cameraExercise(type: ExerciseType, durationSeconds: Int) = "camera/${type.name}/$durationSeconds"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(RepDuelsColors.Espresso.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(RepDuelsColors.Espresso.toArgb())
        )
        val repository = RepDuelsRepository(applicationContext)

        setContent {
            val appSettings by repository.settings.collectAsState()
            RepDuelsTheme(themeMode = appSettings.themeMode) {
                RepDuelsApp(repository = repository)
            }
        }
    }
}

@Composable
private fun RepDuelsApp(repository: RepDuelsRepository) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val settings by repository.settings.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(settings.remindersEnabled, settings.reminderHour) {
        WorkoutReminderScheduler.scheduleDaily(
            context = context,
            enabled = settings.remindersEnabled,
            hourOfDay = settings.reminderHour
        )
    }
    val bodyProfile by repository.bodyProfile.collectAsState()
    val weightLogs by repository.weightLogs.collectAsState()
    val savedDietPlan by repository.dietPlan.collectAsState()
    val practiceLogs by repository.practiceLogs.collectAsState()
    val practiceStats by repository.practiceStats.collectAsState()
    val currentUser by repository.currentUser.collectAsState()
    val duelConnectionState by repository.duelConnectionState.collectAsState()
    val activeMatch by repository.activeMatch.collectAsState()
    val duelError by repository.duelError.collectAsState()

    var selectedPushUpType by remember { mutableStateOf(settings.preferredPushUpType) }
    var selectedExerciseType by remember { mutableStateOf(settings.preferredExerciseType) }
    var selectedDurationSeconds by remember { mutableIntStateOf(settings.preferredDurationSeconds) }
    var recentOnlineMatches by remember { mutableStateOf<List<OnlineMatchSummary>>(emptyList()) }
    var lastSessionResult by remember { mutableStateOf<SessionResultData?>(null) }
    var showBodyProfileDialog by remember { mutableStateOf(false) }

    LaunchedEffect(settings.preferredDurationSeconds) {
        selectedDurationSeconds = settings.preferredDurationSeconds
    }

    LaunchedEffect(currentUser?.id) {
        if (currentUser != null) {
            repository.fetchMe()
            repository.fetchRecentMatches().onSuccess { recentOnlineMatches = it }
        } else {
            recentOnlineMatches = emptyList()
        }
    }

    // Automatically enter CameraDuelScreen when matchmaking finds an active 1v1 match
    LaunchedEffect(activeMatch?.matchId, duelConnectionState) {
        if (activeMatch != null &&
            duelConnectionState == DuelConnectionState.IN_MATCH &&
            currentRoute != Routes.DUEL &&
            currentRoute != Routes.RESULTS
        ) {
            navController.navigate(Routes.DUEL) {
                launchSingleTop = true
            }
        }
    }

    val showDock = currentRoute == Routes.HOME ||
        currentRoute == Routes.WORKOUTS ||
        currentRoute == Routes.TRACKER ||
        currentRoute == Routes.COACH ||
        currentRoute == Routes.DUELS ||
        currentRoute == Routes.BOARD ||
        currentRoute == Routes.PROFILE ||
        currentRoute == Routes.SETTINGS

    val selectedTab = when (currentRoute) {
        Routes.WORKOUTS -> NavTab.WORKOUTS
        Routes.TRACKER -> NavTab.TRACKER
        Routes.COACH -> NavTab.COACH
        Routes.DUELS, Routes.BOARD -> NavTab.DUELS
        Routes.PROFILE -> NavTab.PROFILE
        Routes.SETTINGS -> NavTab.SETTINGS
        else -> NavTab.HOME
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            enterTransition = {
                fadeIn(animationSpec = tween(240)) + slideInHorizontally(animationSpec = tween(240)) { it / 14 }
            },
            exitTransition = {
                fadeOut(animationSpec = tween(180)) + slideOutHorizontally(animationSpec = tween(180)) { -it / 14 }
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(240)) + slideInHorizontally(animationSpec = tween(240)) { -it / 14 }
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(180)) + slideOutHorizontally(animationSpec = tween(180)) { it / 14 }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    onFinished = {
                        val dest = if (settings.hasSeenWelcome) Routes.HOME else Routes.WELCOME
                        navController.navigate(dest) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.WELCOME) {
                WelcomeScreen(
                    onGetStarted = {
                        repository.updateSettings { it.copy(hasSeenWelcome = true) }
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.WELCOME) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.HOME) {
                HomeScreen(
                    currentUser = currentUser,
                    bodyProfile = bodyProfile,
                    onEditBodyProfile = { showBodyProfileDialog = true },
                    practiceStats = practiceStats,
                    practiceLogs = practiceLogs,
                    recentOnlineMatches = recentOnlineMatches,
                    onOpenWorkouts = {
                        navController.navigate(Routes.WORKOUTS) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                    },
                    onOpenDuels = {
                        navController.navigate(Routes.DUELS) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                    },
                    onStartExercise = { exercise ->
                        selectedExerciseType = exercise
                        selectedPushUpType = exercise.toPushUpType()
                        navController.navigate(Routes.cameraExercise(exercise, selectedDurationSeconds))
                    },
                    onOpenAuth = { navController.navigate(Routes.AUTH) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }

            composable(Routes.WORKOUTS) {
                WorkoutsScreen(
                    selectedDurationSeconds = selectedDurationSeconds,
                    onSelectDuration = { selectedDurationSeconds = it },
                    practiceStats = practiceStats,
                    onStartExercise = { exercise, duration ->
                        selectedExerciseType = exercise
                        selectedPushUpType = exercise.toPushUpType()
                        navController.navigate(Routes.cameraExercise(exercise, duration))
                    }
                )
            }

            composable(Routes.TRACKER) {
                TrackerScreen(
                    bodyProfile = bodyProfile,
                    weightLogs = weightLogs,
                    savedDietPlan = savedDietPlan,
                    dietPreference = settings.dietPreference,
                    nvidiaApiKey = settings.nvidiaApiKey,
                    onEditBodyProfile = { showBodyProfileDialog = true },
                    onUpdateAthleteName = { name -> repository.updateAthleteName(name) },
                    onUpdateDietPreference = { pref -> repository.updateSettings { it.copy(dietPreference = pref) } },
                    onLogWeight = { weightKg -> repository.logWeight(weightKg) },
                    onSaveDietPlan = { plan -> repository.saveDietPlan(plan) }
                )
            }

            composable(Routes.PROFILE) {
                ProfileScreen(
                    currentUser = currentUser,
                    bodyProfile = bodyProfile,
                    practiceStats = practiceStats,
                    practiceLogs = practiceLogs,
                    recentOnlineMatches = recentOnlineMatches,
                    onEditBodyProfile = { showBodyProfileDialog = true },
                    onOpenAuth = { navController.navigate(Routes.AUTH) },
                    onOpenSettings = {
                        navController.navigate(Routes.SETTINGS) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                    },
                    onOpenLeaderboard = { navController.navigate(Routes.BOARD) }
                )
            }

            composable(Routes.COACH) {
                CoachChatScreen(
                    bodyProfile = bodyProfile,
                    savedDietPlan = savedDietPlan,
                    nvidiaApiKey = settings.nvidiaApiKey
                )
            }

            composable(Routes.DUELS) {
                DuelsScreen(
                    currentUser = currentUser,
                    selectedDurationSeconds = selectedDurationSeconds,
                    onSelectDuration = { selectedDurationSeconds = it },
                    duelConnectionState = duelConnectionState,
                    duelError = duelError,
                    recentOnlineMatches = recentOnlineMatches,
                    onStartOnlineQueue = { duration ->
                        repository.connectSocket()
                        repository.joinQueue(duration)
                    },
                    onCancelOnlineQueue = { repository.leaveQueue() },
                    onOpenAuth = { navController.navigate(Routes.AUTH) },
                    onOpenLeaderboard = { navController.navigate(Routes.BOARD) }
                )
            }

            composable(
                route = Routes.CAMERA,
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType },
                    navArgument("duration") { type = NavType.IntType }
                )
            ) { entry ->
                val typeArg = entry.arguments?.getString("type") ?: ExerciseType.NORMAL_PUSHUP.name
                val durationArg = entry.arguments?.getInt("duration") ?: 60
                val exerciseType = runCatching { ExerciseType.valueOf(typeArg) }.getOrElse {
                    val legacy = runCatching { PushUpType.valueOf(typeArg) }.getOrDefault(PushUpType.NORMAL)
                    ExerciseType.fromPushUpType(legacy)
                }
                val pushUpType = exerciseType.toPushUpType()

                CameraDuelScreen(
                    isOnlineDuel = false,
                    initialPushUpType = pushUpType,
                    initialExerciseType = exerciseType,
                    durationSeconds = durationArg,
                    settings = settings,
                    currentUser = currentUser,
                    activeMatch = null,
                    onFinishSolo = { finishedType, reps, elapsed, avgAlignment ->
                        repository.savePracticeSession(
                            pushupType = finishedType,
                            reps = reps,
                            durationSeconds = elapsed,
                            avgAlignment = avgAlignment
                        )
                        lastSessionResult = SessionResultData(
                            isOnline = false,
                            pushupType = finishedType,
                            exerciseType = ExerciseType.fromPushUpType(finishedType),
                            myReps = reps,
                            durationSeconds = elapsed,
                            avgAlignment = avgAlignment
                        )
                        navController.navigate(Routes.RESULTS) {
                            popUpTo(Routes.HOME)
                        }
                    },
                    onFinishSoloExercise = { finishedExercise, reps, elapsed, avgAlignment ->
                        repository.savePracticeSession(
                            pushupType = finishedExercise.toPushUpType(),
                            reps = reps,
                            durationSeconds = elapsed,
                            avgAlignment = avgAlignment,
                            exerciseType = finishedExercise
                        )
                        lastSessionResult = SessionResultData(
                            isOnline = false,
                            pushupType = finishedExercise.toPushUpType(),
                            exerciseType = finishedExercise,
                            myReps = reps,
                            durationSeconds = elapsed,
                            avgAlignment = avgAlignment
                        )
                        navController.navigate(Routes.RESULTS) {
                            popUpTo(Routes.HOME)
                        }
                    },
                    onOnlineReady = { _, _ -> },
                    onOnlineTelemetry = { _, _, _, _ -> },
                    onOnlineSubmitRep = { _, _ -> },
                    onOnlineForfeit = {},
                    onOnlineFinished = {},
                    onCancelExit = { navController.popBackStack() }
                )
            }

            composable(Routes.DUEL) {
                CameraDuelScreen(
                    isOnlineDuel = true,
                    initialPushUpType = PushUpType.NORMAL,
                    durationSeconds = activeMatch?.durationSeconds ?: selectedDurationSeconds,
                    settings = settings,
                    currentUser = currentUser,
                    activeMatch = activeMatch,
                    onFinishSolo = { _, _, _, _ -> },
                    onOnlineReady = { matchId, camReady ->
                        repository.setMatchReady(matchId, camReady)
                    },
                    onOnlineTelemetry = { matchId, poseState, conf, camReady ->
                        repository.sendTelemetry(matchId, poseState, conf, camReady)
                    },
                    onOnlineSubmitRep = { matchId, rep ->
                        repository.submitRep(matchId, rep)
                    },
                    onOnlineForfeit = { matchId ->
                        repository.forfeitMatch(matchId)
                        navController.popBackStack(Routes.HOME, inclusive = false)
                    },
                    onOnlineFinished = { resultData ->
                        lastSessionResult = resultData
                        navController.navigate(Routes.RESULTS) {
                            popUpTo(Routes.HOME)
                        }
                    },
                    onCancelExit = {
                        navController.popBackStack(Routes.HOME, inclusive = false)
                    }
                )
            }

            composable(Routes.RESULTS) {
                val result = lastSessionResult ?: SessionResultData(
                    isOnline = false,
                    pushupType = selectedPushUpType,
                    myReps = 0,
                    durationSeconds = selectedDurationSeconds,
                    avgAlignment = 1f
                )
                ResultsScreen(
                    result = result,
                    aiCoachEnabled = settings.aiCoachEnabled,
                    nvidiaApiKey = settings.nvidiaApiKey,
                    onDoneToArena = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.HOME) { inclusive = true }
                        }
                    },
                    onTrainAgain = {
                        navController.navigate(Routes.cameraExercise(result.exerciseType, selectedDurationSeconds)) {
                            popUpTo(Routes.HOME)
                        }
                    },
                    onViewLeaderboard = {
                        navController.navigate(Routes.BOARD) {
                            popUpTo(Routes.HOME)
                        }
                    }
                )
            }

            composable(Routes.BOARD) {
                LeaderboardScreen(
                    onFetchLeaderboard = { period -> repository.fetchLeaderboard(period = period, limit = 50) },
                    currentUserId = currentUser?.id
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    settings = settings,
                    currentUser = currentUser,
                    onUpdateSettings = { updater -> repository.updateSettings(updater) },
                    onClearPracticeLogs = { repository.clearPracticeLogs() },
                    onLogout = { repository.logout() },
                    onOpenAuth = { navController.navigate(Routes.AUTH) }
                )
            }

            composable(Routes.AUTH) {
                AuthScreen(
                    onLogin = { email, password -> repository.login(email, password) },
                    onRegister = { email, password, username, country ->
                        repository.register(email, password, username, country)
                    },
                    onSuccess = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        if (showDock) {
            FloatingNavDock(
                selectedTab = selectedTab,
                onSelectTab = { tab ->
                    when (tab) {
                        NavTab.HOME -> navController.navigate(Routes.HOME) {
                            popUpTo(Routes.HOME) { inclusive = true }
                            launchSingleTop = true
                        }
                        NavTab.WORKOUTS -> navController.navigate(Routes.WORKOUTS) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                        NavTab.TRACKER -> navController.navigate(Routes.TRACKER) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                        NavTab.COACH -> navController.navigate(Routes.COACH) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                        NavTab.DUELS -> navController.navigate(Routes.DUELS) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                        NavTab.PROFILE -> navController.navigate(Routes.PROFILE) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                        NavTab.SETTINGS -> navController.navigate(Routes.SETTINGS) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        if ((currentRoute == Routes.HOME || currentRoute == Routes.TRACKER) &&
            (bodyProfile == null || showBodyProfileDialog)
        ) {
            BodyProfileDialog(
                initialProfile = bodyProfile,
                canDismiss = bodyProfile != null,
                onDismiss = { showBodyProfileDialog = false },
                onSave = { name, age, weightKg, heightCm, gender ->
                    repository.saveBodyProfile(age, weightKg, heightCm, gender, name = name)
                    showBodyProfileDialog = false
                }
            )
        }
    }
}
