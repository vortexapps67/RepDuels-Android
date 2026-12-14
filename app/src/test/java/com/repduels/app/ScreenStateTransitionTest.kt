package com.repduels.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.MatchResult
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.ui.screens.AuthScreen
import com.repduels.app.ui.screens.ChallengeInviteScreen
import com.repduels.app.ui.screens.DashboardScreen
import com.repduels.app.ui.screens.LandingScreen
import com.repduels.app.ui.screens.MatchmakingScreen
import com.repduels.app.ui.screens.QuestsScreen
import com.repduels.app.ui.screens.ResultsScreen
import com.repduels.app.ui.screens.SettingsScreen
import com.repduels.app.ui.theme.RepDuelsTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ScreenStateTransitionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("repduels_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PreferencesRepository.resetForTesting()
        FirebaseRepository.resetForTesting()
        PreferencesRepository.initialize(context)
        FirebaseRepository.initialize(context)
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("repduels_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PreferencesRepository.resetForTesting()
        FirebaseRepository.resetForTesting()
    }

    @Test
    fun landingScreen_lightTheme_invokesCtaCallbacks() {
        var startCount = 0
        var loginCount = 0

        composeRule.setContent {
            RepDuelsTheme(darkTheme = false) {
                LandingScreen(
                    onStartDuelling = { startCount++ },
                    onLoginClick = { loginCount++ }
                )
            }
        }

        composeRule.onNodeWithText("EXHIBITION 01").assertIsDisplayed()
        composeRule.onNodeWithText("CLAIM HANDLE & ENTER ARENA ↗")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.onNodeWithText("I ALREADY HAVE AN ACCOUNT")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        assertEquals(1, startCount)
        assertEquals(1, loginCount)
    }

    @Test
    fun landingScreen_darkTheme_rendersCleanly() {
        composeRule.setContent {
            RepDuelsTheme(darkTheme = true) {
                LandingScreen(
                    onStartDuelling = {},
                    onLoginClick = {}
                )
            }
        }
        composeRule.onNodeWithText("90° STRICT DEPTH").assertIsDisplayed()
    }

    @Test
    fun authScreen_modeToggleValidationAndGuestFallback() {
        var authSuccess = false
        var guestContinued = false

        composeRule.setContent {
            RepDuelsTheme(darkTheme = false) {
                AuthScreen(
                    onAuthSuccess = { authSuccess = true },
                    onGuestContinue = { guestContinued = true }
                )
            }
        }

        // Initial mode: CLAIM HANDLE
        composeRule.onNodeWithText("@HANDLE").assertIsDisplayed()
        composeRule.onNodeWithText("CLAIM YOUR HANDLE ↗").performScrollTo().assertIsDisplayed()

        // Switch to ENTER ARENA (sign in)
        composeRule.onNodeWithText("ENTER ARENA").performScrollTo().performClick()
        composeRule.onNodeWithText("@HANDLE").assertDoesNotExist()
        composeRule.onNodeWithText("ENTER THE ARENA ↗").performScrollTo().assertIsDisplayed()

        // Switch back to CLAIM HANDLE
        composeRule.onNodeWithText("CLAIM HANDLE").performScrollTo().performClick()
        composeRule.onNodeWithText("@HANDLE").performScrollTo().assertIsDisplayed()

        // Invalid email validation error
        composeRule.onNodeWithText("CLAIM YOUR HANDLE ↗").performScrollTo().performClick()
        composeRule.onNodeWithText("Enter a valid email address.").performScrollTo().assertIsDisplayed()

        // Short password validation error
        composeRule.onNodeWithText("athlete@repduels.io").performScrollTo().performTextInput("test@repduels.io")
        composeRule.onNodeWithText("••••••••").performScrollTo().performTextInput("123")
        composeRule.onNodeWithText("CLAIM YOUR HANDLE ↗").performScrollTo().performClick()
        composeRule.onNodeWithText("Password must be at least 6 characters.").performScrollTo().assertIsDisplayed()

        // Guest continue works cleanly when Firebase is unconfigured
        composeRule.onNodeWithText("Continue as Guest").performScrollTo().performClick()
        assertTrue(guestContinued)
        assertFalse(authSuccess)
    }

    @Test
    fun dashboardScreen_onlineOfflineToggleCyclesTargetRepsAndInvokesActions() {
        PreferencesRepository.setTargetReps(30)
        var quickMatchCount = 0
        var soloCount = 0
        var inviteCount = 0
        var questsCount = 0
        var coachCount = 0

        composeRule.setContent {
            RepDuelsTheme(darkTheme = true) {
                DashboardScreen(
                    onQuickMatchClick = { quickMatchCount++ },
                    onStartSoloDuel = { soloCount++ },
                    onChallengeInviteClick = { inviteCount++ },
                    onQuestsClick = { questsCount++ },
                    onViewLeaderboardClick = {},
                    onViewProfileClick = {},
                    onOpenAiCoach = { coachCount++ }
                )
            }
        }

        // Online mode initially -> FIND 1V1 OPPONENT
        composeRule.onNodeWithText("FIND 1V1 OPPONENT ↗").assertIsDisplayed().performClick()
        assertEquals(1, quickMatchCount)

        // Switch to OFFLINE · SOLO -> START SOLO 90S SESSION
        composeRule.onNodeWithText("OFFLINE · SOLO").performClick()
        composeRule.onNodeWithText("START SOLO 90S SESSION ↗").assertIsDisplayed().performClick()
        assertEquals(1, soloCount)
        assertFalse(PreferencesRepository.preferences.value.onlineMode)

        // Cycle Target Reps: 30 -> 50 -> 75
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("30 REPS"))
        composeRule.onNodeWithText("30 REPS").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("50 REPS").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("50 Target Reps"))
        composeRule.onNodeWithText("50 Target Reps").assertIsDisplayed()

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("50 REPS"))
        composeRule.onNodeWithText("50 REPS").performClick()
        composeRule.onNodeWithText("75 REPS").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("75 Target Reps"))
        composeRule.onNodeWithText("75 Target Reps").assertIsDisplayed()

        // Action callbacks
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("INVITE 1V1"))
        composeRule.onNodeWithText("INVITE 1V1").performClick()
        composeRule.onNodeWithText("QUESTS").performClick()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("AI COACH"))
        composeRule.onNodeWithText("AI COACH").performClick()
        assertEquals(1, inviteCount)
        assertEquals(1, questsCount)
        assertEquals(1, coachCount)
    }

    @Test
    fun matchmakingScreen_modeChipsAndOnlineOfflineSwitcherUpdateState() {
        var matchedRoom: String? = null

        composeRule.setContent {
            RepDuelsTheme(darkTheme = false) {
                MatchmakingScreen(
                    onNavigateBack = {},
                    onMatchFound = { room, _ -> matchedRoom = room }
                )
            }
        }

        // Camera permission is denied in Robolectric -> graceful fallback card shown
        composeRule.onNodeWithText("CAMERA REQUIRED").performScrollTo().assertIsDisplayed()

        // Mode chips update duration CTA
        composeRule.onNodeWithText("RANKED 90s").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("LOCK IN & START 90S DUEL ↗").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("CASUAL 60s").performScrollTo().performClick()
        composeRule.onNodeWithText("LOCK IN & START 60S DUEL ↗").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("BLITZ 30s").performScrollTo().performClick()
        composeRule.onNodeWithText("LOCK IN & START 30S DUEL ↗").performScrollTo().assertIsDisplayed()

        // Switch to OFFLINE GHOST
        composeRule.onNodeWithText("OFFLINE GHOST").performScrollTo().performClick()
        composeRule.onNodeWithText("GHOST PB").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("START OFFLINE GHOST DUEL ↗").performScrollTo().performClick()
        assertEquals("offline_blitz", matchedRoom)
    }

    @Test
    fun resultsScreen_rendersOutcomeTelemetryAndOfflineAiCoachFallback() {
        PreferencesRepository.saveLocalMatch(
            MatchResult(
                matchId = "rm_test_01",
                roomId = "rm_test_01",
                mode = "ranked",
                opponentName = "IRON_BOT",
                playerReps = 42,
                opponentReps = 35,
                won = true,
                eloDelta = 18,
                durationSeconds = 90,
                formScore = 95,
                avgElbowAngle = 88f,
                lockoutPercent = 98,
                rejectedReps = 1,
                peakPaceRpm = 32
            )
        )

        composeRule.setContent {
            RepDuelsTheme(darkTheme = true) {
                ResultsScreen(
                    roomId = "rm_test_01",
                    onRematch = {},
                    onReturnToDashboard = {},
                    onOpenAiCoach = {}
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("42 – 35").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("42 – 35").assertIsDisplayed()
        composeRule.onNodeWithText("Victory. +18 ELO").assertIsDisplayed()
        composeRule.onNodeWithText("32 RPM").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("01").performScrollTo().assertIsDisplayed()

        if (BuildConfig.NVIDIA_API_KEY.isBlank()) {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("AI Coach offline — set NVIDIA_API_KEY in CI/secrets")
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("AI Coach offline — set NVIDIA_API_KEY in CI/secrets")
                .performScrollTo()
                .assertIsDisplayed()
        }
    }

    @Test
    fun settingsScreen_darkThemeToggleUpdatesPreferencesAndCallback() {
        var toggledDark: Boolean? = null

        composeRule.setContent {
            RepDuelsTheme(darkTheme = false) {
                SettingsScreen(
                    isDarkTheme = false,
                    onToggleDarkTheme = { toggledDark = it },
                    onNavigateBack = {},
                    onOpenAbout = {},
                    onSignOut = {}
                )
            }
        }
        composeRule.onNodeWithText("LIGHT · ALABASTER").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("THEME MODE").performScrollTo().performClick()
        assertEquals(true, toggledDark)
        assertTrue(PreferencesRepository.preferences.value.isDarkTheme)
    }

    @Test
    fun questsScreen_claimRewardUpdatesXpAndClaimedState() {
        composeRule.setContent {
            RepDuelsTheme(darkTheme = false) {
                QuestsScreen(onNavigateBack = {})
            }
        }
        composeRule.onNodeWithText("0 XP").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("CLAIM +25 XP REWARD ↗"))
        composeRule.onNodeWithText("CLAIM +25 XP REWARD ↗").performClick()
        composeRule.onNodeWithText("CLAIMED +25 XP").assertIsDisplayed()
        composeRule.onNodeWithText("25 XP").assertIsDisplayed()
        assertEquals(25, PreferencesRepository.preferences.value.xp)
    }

    @Test
    fun challengeInviteScreen_modeAndRepTargetUpdateStateCleanly() {
        var enteredRoom: String? = null
        composeRule.setContent {
            RepDuelsTheme(darkTheme = true) {
                ChallengeInviteScreen(
                    onNavigateBack = {},
                    onEnterLobby = { enteredRoom = it }
                )
            }
        }
        composeRule.onNodeWithText("CASUAL").performScrollTo().performClick()
        composeRule.onNodeWithText("Set the 60-second target and share your private room code.")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithText("Max").performScrollTo().performClick()
        composeRule.onNodeWithText("60S CAP").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("ENTER LOBBY").performClick()
        assertTrue(enteredRoom?.startsWith("offline_inv_") == true)
    }
}
