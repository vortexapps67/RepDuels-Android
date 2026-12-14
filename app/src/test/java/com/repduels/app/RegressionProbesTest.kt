package com.repduels.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.repduels.app.cv.PushupState
import com.repduels.app.cv.PushupStateMachine
import com.repduels.app.cv.PushupTelemetry
import com.repduels.app.data.CoachChatMessage
import com.repduels.app.data.DuelParticipant
import com.repduels.app.data.DuelRoom
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.HttpTransport
import com.repduels.app.data.MatchResult
import com.repduels.app.data.NvidiaCoachClient
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.ui.screens.DashboardScreen
import com.repduels.app.ui.screens.DuelHistoryScreen
import com.repduels.app.ui.screens.ProfileScreen
import com.repduels.app.ui.theme.RepDuelsTheme
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RegressionProbesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("repduels_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PreferencesRepository.resetForTesting()
        FirebaseRepository.resetForTesting()
        NvidiaCoachClient.resetTransport()
        PreferencesRepository.initialize(context)
        FirebaseRepository.initialize(context)
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("repduels_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        PreferencesRepository.resetForTesting()
        FirebaseRepository.resetForTesting()
        NvidiaCoachClient.resetTransport()
    }

    private fun feedFrames(
        sm: PushupStateMachine,
        elbowAngle: Float,
        bodyAngle: Float = 175f,
        frames: Int = 6,
        timestampMs: Long = 1000L,
        stepMs: Long = 0L
    ): Pair<PushupTelemetry, Long> {
        var t = timestampMs
        var last = PushupTelemetry()
        repeat(frames) {
            last = sm.evaluate(
                rawElbowAngle = elbowAngle,
                rawBodyAngle = bodyAngle,
                timestampMs = t
            )
            t += stepMs
        }
        return last to t
    }

    private fun performRepAtCompletionTime(
        sm: PushupStateMachine,
        completionTimestampMs: Long,
        bottomElbow: Float = 75f,
        upElbow: Float = 175f
    ): PushupTelemetry {
        feedFrames(sm, upElbow, frames = 4, timestampMs = completionTimestampMs)
        feedFrames(sm, 115f, frames = 5, timestampMs = completionTimestampMs)
        feedFrames(sm, bottomElbow, frames = 6, timestampMs = completionTimestampMs)
        feedFrames(sm, 130f, frames = 5, timestampMs = completionTimestampMs)
        return feedFrames(sm, upElbow, frames = 6, timestampMs = completionTimestampMs).first
    }

    // =========================================================================
    // 1. PushupStateMachine Boundary & Degenerate Input Probes
    // =========================================================================

    @Test
    fun pushupStateMachine_zeroAnd180Angles_andReset_workCleanly() {
        val sm = PushupStateMachine(depthGateAngle = 90f)

        feedFrames(sm, elbowAngle = 180f, bodyAngle = 180f, frames = 5, timestampMs = 100L, stepMs = 40L)
        feedFrames(sm, elbowAngle = 100f, bodyAngle = 180f, frames = 5, timestampMs = 400L, stepMs = 40L)
        feedFrames(sm, elbowAngle = 0f, bodyAngle = 180f, frames = 6, timestampMs = 700L, stepMs = 40L)
        assertEquals(PushupState.BOTTOM_POSITION, sm.currentState)

        feedFrames(sm, elbowAngle = 135f, bodyAngle = 180f, frames = 5, timestampMs = 1000L, stepMs = 40L)
        val (done, _) = feedFrames(sm, elbowAngle = 180f, bodyAngle = 180f, frames = 6, timestampMs = 1300L, stepMs = 40L)
        assertEquals(1, done.repCount)
        assertEquals(0, done.rejectedReps)
        assertEquals(100, done.formScore)

        sm.reset()
        assertEquals(0, sm.repCount)
        assertEquals(0, sm.rejectedReps)
        assertEquals(PushupState.UP_POSITION, sm.currentState)
        assertEquals(0f, sm.avgBottomElbowAngle, 0.001f)
        assertEquals(100, sm.lockoutPercent)
        assertEquals(100, sm.formScore)

        // Fresh cycle after reset counts accurately
        performRepAtCompletionTime(sm, completionTimestampMs = 2000L)
        assertEquals(1, sm.repCount)
    }

    @Test
    fun pushupStateMachine_rapidJitterAround95Threshold_doesNotFlapOrDoubleCount() {
        val sm = PushupStateMachine(depthGateAngle = 90f)
        var t = 1000L
        t = feedFrames(sm, elbowAngle = 172f, frames = 4, timestampMs = t, stepMs = 40L).second
        t = feedFrames(sm, elbowAngle = 110f, frames = 5, timestampMs = t, stepMs = 40L).second
        assertEquals(PushupState.DESCENDING, sm.currentState)

        // Jittering 94.9f / 95.1f right around STRICT_BOTTOM_THRESHOLD (95f)
        repeat(10) { idx ->
            val angle = if (idx % 2 == 0) 94.9f else 95.1f
            sm.evaluate(rawElbowAngle = angle, rawBodyAngle = 175f, timestampMs = t)
            t += 40L
        }
        assertEquals(0, sm.repCount)

        // Push deep into bottom (84f) then jitter around 95f; 105f hysteresis prevents flapping
        t = feedFrames(sm, elbowAngle = 84f, frames = 5, timestampMs = t, stepMs = 40L).second
        assertEquals(PushupState.BOTTOM_POSITION, sm.currentState)

        repeat(10) { idx ->
            val angle = if (idx % 2 == 0) 94.9f else 95.1f
            val tel = sm.evaluate(rawElbowAngle = angle, rawBodyAngle = 175f, timestampMs = t)
            assertEquals(PushupState.BOTTOM_POSITION, tel.state)
            t += 40L
        }

        // Complete the single rep cleanly
        t = feedFrames(sm, elbowAngle = 130f, frames = 5, timestampMs = t, stepMs = 40L).second
        val (finalTel, _) = feedFrames(sm, elbowAngle = 172f, frames = 6, timestampMs = t, stepMs = 40L)
        assertEquals(1, finalTel.repCount)
        assertEquals(0, finalTel.rejectedReps)
    }

    @Test
    fun pushupStateMachine_elapsedTimeBoundaries_0ms_449ms_450ms() {
        val sm = PushupStateMachine(depthGateAngle = 90f)

        // First rep completes at timestampMs = 0L (must succeed because lastRepTimestampMs < 0)
        val first = performRepAtCompletionTime(sm, completionTimestampMs = 0L)
        assertEquals(1, first.repCount)

        // Second rep at 449ms (< 450ms MIN_REP_INTERVAL_MS) must NOT increment repCount
        val tooFast = performRepAtCompletionTime(sm, completionTimestampMs = 449L)
        assertEquals(1, tooFast.repCount)
        assertEquals("Tempo too fast — control each rep", tooFast.feedback)

        // Third rep at 450ms (== 450ms MIN_REP_INTERVAL_MS from rep 1 at 0ms) MUST increment
        val onBoundary = performRepAtCompletionTime(sm, completionTimestampMs = 450L)
        assertEquals(2, onBoundary.repCount)
    }

    @Test
    fun pushupStateMachine_depthGate85vs90Boundary_at89Degrees() {
        val strictSm = PushupStateMachine(depthGateAngle = 90f)
        val proSm = PushupStateMachine(depthGateAngle = 85f)

        // 89f is <= 95f (STRICT) and > 88f (PRO)
        performRepAtCompletionTime(strictSm, completionTimestampMs = 1000L, bottomElbow = 89f)
        performRepAtCompletionTime(proSm, completionTimestampMs = 1000L, bottomElbow = 89f)

        assertEquals(1, strictSm.repCount)
        assertEquals(0, strictSm.rejectedReps)
        assertEquals(0, proSm.repCount)
        assertEquals(1, proSm.rejectedReps)
    }

    @Test
    fun pushupStateMachine_nanInput_doesNotPoisonSubsequentValidFrames() {
        val sm = PushupStateMachine(depthGateAngle = 90f)

        // Inject a degenerate NaN frame (e.g. missing/invalid pose geometry)
        sm.evaluate(rawElbowAngle = Float.NaN, rawBodyAngle = 175f, timestampMs = 500L)

        // Subsequent valid frames must recover cleanly and count a valid rep
        val telemetry = performRepAtCompletionTime(sm, completionTimestampMs = 1000L)
        assertTrue("EMA elbowAngle poisoned with NaN", telemetry.elbowAngle.isFinite())
        assertTrue("EMA bodyAngle poisoned with NaN", telemetry.bodyAlignmentAngle.isFinite())
        assertEquals(1, sm.repCount)
    }

    // =========================================================================
    // 2. NvidiaCoachClient Edge-Case Probes
    // =========================================================================

    @Test
    fun nvidiaCoachClient_markdownFencedJsonWithEscapedQuotesAndNoUsage_parsesCorrectly() = runTest {
        val fencedContent = """
            ```json
            {
              "exerciseRecognized": "Push-Up",
              "formVerdict": "Clean \"90-degree\" depth throughout.",
              "coachingTips": [
                "Keep \"elbows\" tucked 45 degrees.",
                "Exhale cleanly at top lockout."
              ]
            }
            ```
        """.trimIndent()

        // Intentionally omit "usage" block to verify no dependence on optional fields
        val responseJson = JSONObject().apply {
            put(
                "choices",
                JSONArray().put(
                    JSONObject().put("message", JSONObject().put("content", fencedContent))
                )
            )
        }.toString()

        NvidiaCoachClient.transport = HttpTransport { _, _, _ -> 200 to responseJson }

        val res = NvidiaCoachClient.analyzeDuel(
            apiKey = "nvapi-valid",
            exercise = "Push-Up",
            reps = 36,
            opponentReps = 30,
            formScore = 95,
            durationSec = 90,
            outcome = "Victory"
        )

        assertTrue(res.isSuccess)
        val fb = res.getOrThrow()
        assertEquals("Push-Up", fb.exerciseRecognized)
        assertEquals("Clean \"90-degree\" depth throughout.", fb.formVerdict)
        assertEquals(2, fb.coachingTips.size)
        assertEquals("Keep \"elbows\" tucked 45 degrees.", fb.coachingTips[0])
    }

    @Test
    fun nvidiaCoachClient_emptyChoicesAndMissingMessageAndHttp500_failSafely() = runTest {
        // Empty choices
        NvidiaCoachClient.transport = HttpTransport { _, _, _ -> 200 to """{"choices":[]}""" }
        assertTrue(
            NvidiaCoachClient.analyzeDuel(
                apiKey = "nvapi-k",
                reps = 10,
                opponentReps = 12,
                formScore = 80,
                durationSec = 60,
                outcome = "Defeat"
            ).isFailure
        )

        // Missing message object
        NvidiaCoachClient.transport = HttpTransport { _, _, _ -> 200 to """{"choices":[{}]}""" }
        assertTrue(
            NvidiaCoachClient.chatWithCoach(
                apiKey = "nvapi-k",
                message = "Give me a tip"
            ).isFailure
        )

        // Missing content string in chatWithCoach -> fails with empty response error
        NvidiaCoachClient.transport = HttpTransport { _, _, _ ->
            200 to """{"choices":[{"message":{}}]}"""
        }
        assertTrue(
            NvidiaCoachClient.chatWithCoach(
                apiKey = "nvapi-k",
                message = "Give me a tip"
            ).isFailure
        )

        // Missing content string in analyzeDuel -> safe fallback CoachFeedback
        val analyzeFallback = NvidiaCoachClient.analyzeDuel(
            apiKey = "nvapi-k",
            reps = 22,
            opponentReps = 20,
            formScore = 90,
            durationSec = 90,
            outcome = "Victory"
        )
        assertTrue(analyzeFallback.isSuccess)
        assertTrue(analyzeFallback.getOrThrow().formVerdict.isNotBlank())

        // HTTP 500
        NvidiaCoachClient.transport = HttpTransport { _, _, _ -> 500 to "Internal Server Error" }
        val http500 = NvidiaCoachClient.chatWithCoach(apiKey = "nvapi-k", message = "Pacing?")
        assertTrue(http500.isFailure)
        assertTrue(http500.exceptionOrNull()?.message?.contains("500") == true)
    }

    @Test
    fun nvidiaCoachClient_chatWithCoach_longHistoryNullProfileAndBlankMessage() = runTest {
        var capturedBody = ""
        var calls = 0
        NvidiaCoachClient.transport = HttpTransport { _, _, body ->
            calls++
            capturedBody = body
            200 to """{"choices":[{"message":{"content":"Hold 1.5s cadence."}}]}"""
        }

        // Whitespace API key & blank message never touch transport
        assertTrue(
            NvidiaCoachClient.chatWithCoach(apiKey = " \t\n ", message = "Hello").isFailure
        )
        assertTrue(
            NvidiaCoachClient.chatWithCoach(apiKey = "nvapi-k", message = "   ").isFailure
        )
        assertEquals(0, calls)

        // 25-message history -> truncated to last 10, null profile handled gracefully
        val longHistory = (1..25).map { idx ->
            CoachChatMessage(
                role = if (idx % 2 == 0) "assistant" else "user",
                content = "Message $idx"
            )
        }
        val res = NvidiaCoachClient.chatWithCoach(
            apiKey = "nvapi-k",
            message = "Final question",
            history = longHistory,
            profile = null
        )

        assertTrue(res.isSuccess)
        assertEquals("Hold 1.5s cadence.", res.getOrThrow())
        val req = JSONObject(capturedBody)
        val msgs = req.getJSONArray("messages")
        // 1 system + 10 latest history (16..25) + 1 current user = 12
        assertEquals(12, msgs.length())
        assertTrue(msgs.getJSONObject(0).getString("content").contains("Athlete context unavailable."))
        assertEquals("Message 16", msgs.getJSONObject(1).getString("content"))
        assertEquals("Message 25", msgs.getJSONObject(10).getString("content"))
        assertEquals("Final question", msgs.getJSONObject(11).getString("content"))
    }

    // =========================================================================
    // 3. PreferencesRepository Boundary & Corruption Probes
    // =========================================================================

    @Test
    fun preferencesRepository_repeatSoloMatchesWithDistinctMatchIds_doNotOverwriteEachOther() {
        val solo1 = MatchResult(
            matchId = "offline_solo_1000",
            roomId = "solo",
            playerReps = 31,
            opponentReps = 30,
            won = true,
            timestamp = 1000L
        )
        val solo2 = MatchResult(
            matchId = "offline_solo_2000",
            roomId = "solo",
            playerReps = 42,
            opponentReps = 40,
            won = true,
            timestamp = 2000L
        )

        PreferencesRepository.saveLocalMatch(solo1)
        PreferencesRepository.saveLocalMatch(solo2)

        val local = PreferencesRepository.getLocalMatches()
        assertEquals(2, local.size)
        assertEquals("offline_solo_2000", local[0].matchId)
        assertEquals("offline_solo_1000", local[1].matchId)

        // Verify persistence round-trip preserves both solo matches
        PreferencesRepository.resetForTesting()
        PreferencesRepository.initialize(context)
        val reloaded = PreferencesRepository.getLocalMatches()
        assertEquals(2, reloaded.size)
        assertEquals(42, reloaded[0].playerReps)
        assertEquals(31, reloaded[1].playerReps)
    }

    @Test
    fun preferencesRepository_cycleTargetRepsWrapAround_andQuestIdempotency_andJsonCorruption() {
        // Wrap-around: 30 -> 50 -> 75 -> 30
        PreferencesRepository.setTargetReps(30)
        assertEquals(30, PreferencesRepository.preferences.value.targetReps)
        PreferencesRepository.cycleTargetReps()
        assertEquals(50, PreferencesRepository.preferences.value.targetReps)
        PreferencesRepository.cycleTargetReps()
        assertEquals(75, PreferencesRepository.preferences.value.targetReps)
        PreferencesRepository.cycleTargetReps()
        assertEquals(30, PreferencesRepository.preferences.value.targetReps)

        // Bounds clamping & non-preset fallback
        PreferencesRepository.setTargetReps(1)
        assertEquals(5, PreferencesRepository.preferences.value.targetReps)
        PreferencesRepository.setTargetReps(999)
        assertEquals(500, PreferencesRepository.preferences.value.targetReps)
        PreferencesRepository.cycleTargetReps()
        assertEquals(50, PreferencesRepository.preferences.value.targetReps)

        // Claim quest idempotency + blank/negative guard
        PreferencesRepository.claimQuest("   ", 100)
        assertEquals(0, PreferencesRepository.preferences.value.xp)
        PreferencesRepository.claimQuest("q_neg", -50)
        assertEquals(0, PreferencesRepository.preferences.value.xp)
        PreferencesRepository.claimQuest("q_1", 75)
        PreferencesRepository.claimQuest("q_1", 75)
        assertEquals(75, PreferencesRepository.preferences.value.xp)

        // Corrupt JSON in SharedPreferences must recover gracefully without throwing
        context.getSharedPreferences("repduels_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("local_matches_json", "{not-valid-json!!")
            .putString("local_workouts_json", "[123, null, \"bad\"]")
            .commit()

        PreferencesRepository.resetForTesting()
        PreferencesRepository.initialize(context)
        assertTrue(PreferencesRepository.getLocalMatches().isEmpty())
        assertTrue(PreferencesRepository.getLocalWorkouts().isEmpty())
    }

    // =========================================================================
    // 4. FirebaseRepository & Models Boundary Probes
    // =========================================================================

    @Test
    fun calculateRankTitle_exactBoundaryValues() {
        assertEquals("Bronze", FirebaseRepository.calculateRankTitle(-50))
        assertEquals("Bronze", FirebaseRepository.calculateRankTitle(0))
        assertEquals("Bronze", FirebaseRepository.calculateRankTitle(999))
        assertEquals("Silver", FirebaseRepository.calculateRankTitle(1000))
        assertEquals("Silver", FirebaseRepository.calculateRankTitle(1199))
        assertEquals("Gold", FirebaseRepository.calculateRankTitle(1200))
        assertEquals("Gold", FirebaseRepository.calculateRankTitle(1449))
        assertEquals("Platinum", FirebaseRepository.calculateRankTitle(1450))
        assertEquals("Platinum", FirebaseRepository.calculateRankTitle(1699))
        assertEquals("Diamond", FirebaseRepository.calculateRankTitle(1700))
        assertEquals("Diamond", FirebaseRepository.calculateRankTitle(1999))
        assertEquals("Grandmaster", FirebaseRepository.calculateRankTitle(2000))
        assertEquals("Grandmaster", FirebaseRepository.calculateRankTitle(3200))
    }

    @Test
    fun duelRoomAndParticipant_deserializationParityHelpers() {
        val roomFromWebFields = DuelRoom(
            roomId = "",
            id = "web-room-99",
            mode = "casual",
            durationSeconds = 0,
            duration = 60,
            startTime = null,
            startedAt = 123456L
        )
        assertEquals("web-room-99", roomFromWebFields.resolvedRoomId())
        assertEquals(60, roomFromWebFields.resolvedDurationSeconds())
        assertEquals(123456L, roomFromWebFields.resolvedStartTimeMs())

        val roomModeFallback = DuelRoom(
            roomId = "r2",
            mode = "blitz",
            durationSeconds = 0,
            duration = 0,
            startTime = 999L,
            startedAt = 888L
        )
        assertEquals(30, roomModeFallback.resolvedDurationSeconds())
        assertEquals(999L, roomModeFallback.resolvedStartTimeMs())

        val participant = DuelParticipant(
            uid = "u1",
            displayName = "",
            username = "@WEB_ATHLETE",
            photoUrl = "https://example.com/a.jpg",
            photoURL = ""
        )
        assertEquals("@WEB_ATHLETE", participant.resolvedName())
        assertEquals("https://example.com/a.jpg", participant.resolvedPhotoUrl())

        val blankParticipant = DuelParticipant(uid = "u2")
        assertEquals("Athlete", blankParticipant.resolvedName())
        assertEquals("", blankParticipant.resolvedPhotoUrl())
        assertNull(DuelRoom().resolvedStartTimeMs())
    }

    @Test
    fun duelRoom_webPayloadWithoutDurationSeconds_usesDurationField() {
        // Simulates Firebase RTDB deserialization of a Web room JSON:
        // { "id": "web-casual-1", "mode": "casual", "duration": 60 }
        // where "durationSeconds" is absent and remains at its Kotlin default.
        val rtdbDeserialized = DuelRoom(
            id = "web-casual-1",
            mode = "casual",
            duration = 60
        )
        assertEquals(60, rtdbDeserialized.resolvedDurationSeconds())
    }

    // =========================================================================
    // 5. UI LazyColumn Duplicate Key Probes for Multiple Solo Duels
    // =========================================================================

    private fun seedTwoSoloMatches() {
        val now = System.currentTimeMillis()
        PreferencesRepository.saveLocalMatch(
            MatchResult(
                matchId = "offline_solo_1000",
                roomId = "solo",
                mode = "ranked",
                opponentName = "Ghost Pace",
                playerReps = 28,
                opponentReps = 30,
                won = false,
                durationSeconds = 90,
                formScore = 92,
                timestamp = now - 60_000L
            )
        )
        PreferencesRepository.saveLocalMatch(
            MatchResult(
                matchId = "offline_solo_2000",
                roomId = "solo",
                mode = "ranked",
                opponentName = "Ghost Pace",
                playerReps = 35,
                opponentReps = 30,
                won = true,
                durationSeconds = 90,
                formScore = 96,
                timestamp = now
            )
        )
    }

    @Test
    fun dashboardScreen_multipleSoloMatchesWithSharedRoomId_doesNotCrashLazyColumn() {
        seedTwoSoloMatches()

        composeRule.setContent {
            RepDuelsTheme(darkTheme = false) {
                DashboardScreen(
                    onQuickMatchClick = {},
                    onStartSoloDuel = {},
                    onChallengeInviteClick = {},
                    onQuestsClick = {},
                    onViewLeaderboardClick = {},
                    onViewProfileClick = {},
                    onOpenAiCoach = {}
                )
            }
        }
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("28–30", substring = true))
        composeRule.onNodeWithText("28–30 · 92% FORM · RANKED").assertIsDisplayed()
        assertFalse(FirebaseRepository.isConfigured)
    }

    @Test
    fun duelHistoryScreen_multipleSoloMatchesWithSharedRoomId_doesNotCrashLazyColumn() {
        seedTwoSoloMatches()

        composeRule.setContent {
            RepDuelsTheme(darkTheme = true) {
                DuelHistoryScreen(onQueueDuel = {}, onRematch = {})
            }
        }
        composeRule.onNodeWithText("63 Reps").assertIsDisplayed()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("28–30", substring = true))
        composeRule.onNodeWithText("28–30", substring = true).assertIsDisplayed()
    }

    @Test
    fun profileScreen_multipleSoloMatchesWithSharedRoomId_doesNotCrashLazyColumn() {
        seedTwoSoloMatches()

        composeRule.setContent {
            RepDuelsTheme(darkTheme = false) {
                ProfileScreen(
                    onOpenSettings = {},
                    onOpenQuests = {},
                    onOpenAiCoach = {}
                )
            }
        }
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("28–30", substring = true))
        composeRule.onNodeWithText("28–30", substring = true).assertIsDisplayed()
    }
}
