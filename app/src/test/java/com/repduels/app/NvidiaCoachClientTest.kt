package com.repduels.app

import com.repduels.app.data.CoachChatMessage
import com.repduels.app.data.ExerciseLogEntry
import com.repduels.app.data.ExerciseType
import com.repduels.app.data.HttpTransport
import com.repduels.app.data.NvidiaCoachClient
import com.repduels.app.data.UserProfile
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NvidiaCoachClientTest {

    @After
    fun tearDown() {
        NvidiaCoachClient.resetTransport()
    }

    @Test
    fun analyzeDuel_blankApiKeyFailsWithoutCallingTransport() = runTest {
        var transportCalled = false
        NvidiaCoachClient.transport = HttpTransport { _, _, _ ->
            transportCalled = true
            200 to "{}"
        }

        val result = NvidiaCoachClient.analyzeDuel(
            apiKey = "   ",
            exercise = "Push-Up",
            reps = 42,
            opponentReps = 38,
            formScore = 94,
            durationSec = 90,
            outcome = "Victory"
        )

        assertTrue(result.isFailure)
        assertFalse(transportCalled)
    }

    @Test
    fun analyzeDuel_http200_verifiesRequestAndParsesCoachFeedback() = runTest {
        var capturedUrl = ""
        var capturedHeaders: Map<String, String> = emptyMap()
        var capturedBody = ""

        val modelContent = """
            {
              "exerciseRecognized": "Push-Up",
              "formVerdict": "Crisp 90-degree lockouts under pressure.",
              "coachingTips": [
                "Keep elbows tucked 45 degrees on late reps.",
                "Breathe out smoothly during each press."
              ]
            }
        """.trimIndent()

        val apiResponse = JSONObject().apply {
            put(
                "choices",
                org.json.JSONArray().put(
                    JSONObject().put(
                        "message",
                        JSONObject().put("content", modelContent)
                    )
                )
            )
        }.toString()

        NvidiaCoachClient.transport = HttpTransport { url, headers, body ->
            capturedUrl = url
            capturedHeaders = headers
            capturedBody = body
            200 to apiResponse
        }

        val result = NvidiaCoachClient.analyzeDuel(
            apiKey = "nvapi-test-key",
            exercise = "Push-Up",
            reps = 45,
            opponentReps = 40,
            formScore = 96,
            durationSec = 90,
            outcome = "Victory"
        )

        assertTrue(result.isSuccess)
        assertEquals(NvidiaCoachClient.ENDPOINT, capturedUrl)
        assertEquals("Bearer nvapi-test-key", capturedHeaders["Authorization"])
        assertEquals("application/json", capturedHeaders["Content-Type"])

        val requestJson = JSONObject(capturedBody)
        assertEquals("nvidia/nemotron-3.5-lightning-30b-a3b", requestJson.getString("model"))
        assertEquals(NvidiaCoachClient.MODEL, requestJson.getString("model"))

        val feedback = result.getOrThrow()
        assertEquals("Push-Up", feedback.exerciseRecognized)
        assertEquals("Crisp 90-degree lockouts under pressure.", feedback.formVerdict)
        assertEquals(2, feedback.coachingTips.size)
        assertEquals("Keep elbows tucked 45 degrees on late reps.", feedback.coachingTips[0])
    }

    @Test
    fun analyzeDuel_non200HttpError_returnsFailureSafely() = runTest {
        NvidiaCoachClient.transport = HttpTransport { _, _, _ ->
            429 to """{"error":"rate_limited"}"""
        }

        val result = NvidiaCoachClient.analyzeDuel(
            apiKey = "nvapi-test-key",
            reps = 20,
            opponentReps = 22,
            formScore = 88,
            durationSec = 90,
            outcome = "Defeat"
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("429") == true)
    }

    @Test
    fun analyzeDuel_malformedEnvelope_returnsFailureSafely() = runTest {
        NvidiaCoachClient.transport = HttpTransport { _, _, _ ->
            200 to "not-valid-json-at-all"
        }

        val result = NvidiaCoachClient.analyzeDuel(
            apiKey = "nvapi-test-key",
            reps = 20,
            opponentReps = 18,
            formScore = 90,
            durationSec = 60,
            outcome = "Victory"
        )

        assertTrue(result.isFailure)
    }

    @Test
    fun analyzeDuel_nonJsonModelContent_fallsBackSafelyWithinSuccessOrHandledResult() = runTest {
        // When envelope is valid JSON 200 but model content is plain text (not JSON object),
        // client extracts clean verdict and default tip without throwing uncaught exceptions.
        val apiResponse = JSONObject().apply {
            put(
                "choices",
                org.json.JSONArray().put(
                    JSONObject().put(
                        "message",
                        JSONObject().put("content", "Strong chest depth and steady cadence.")
                    )
                )
            )
        }.toString()

        NvidiaCoachClient.transport = HttpTransport { _, _, _ ->
            200 to apiResponse
        }

        val result = NvidiaCoachClient.analyzeDuel(
            apiKey = "nvapi-test-key",
            exercise = "Push-Up",
            reps = 30,
            opponentReps = 25,
            formScore = 91,
            durationSec = 90,
            outcome = "Victory"
        )

        assertTrue(result.isSuccess)
        val fb = result.getOrThrow()
        assertEquals("Push-Up", fb.exerciseRecognized)
        assertEquals("Strong chest depth and steady cadence.", fb.formVerdict)
        assertTrue(fb.coachingTips.isNotEmpty())
    }

    @Test
    fun chatWithCoach_blankKeyFailsWithoutTransport() = runTest {
        var transportCalled = false
        NvidiaCoachClient.transport = HttpTransport { _, _, _ ->
            transportCalled = true
            200 to "{}"
        }

        val result = NvidiaCoachClient.chatWithCoach(
            apiKey = "",
            message = "How do I improve my 90-second push-up endurance?",
            history = emptyList(),
            profile = null
        )

        assertTrue(result.isFailure)
        assertFalse(transportCalled)
    }

    @Test
    fun chatWithCoach_sendsHistoryAndReturnsAssistantReply() = runTest {
        var capturedBody = ""
        val apiResponse = JSONObject().apply {
            put(
                "choices",
                org.json.JSONArray().put(
                    JSONObject().put(
                        "message",
                        JSONObject().put("content", "Pace sets of 10 with 2-second top holds.")
                    )
                )
            )
        }.toString()

        NvidiaCoachClient.transport = HttpTransport { url, headers, body ->
            assertEquals(NvidiaCoachClient.ENDPOINT, url)
            assertEquals("Bearer nvapi-chat-key", headers["Authorization"])
            capturedBody = body
            200 to apiResponse
        }

        val history = listOf(
            CoachChatMessage(role = "user", content = "I faded after 45s."),
            CoachChatMessage(role = "assistant", content = "Slow your first 20 reps slightly.")
        )
        val profile = UserProfile(uid = "u1", displayName = "@KAI", elo = 1320, wins = 5, losses = 2)

        val result = NvidiaCoachClient.chatWithCoach(
            apiKey = "nvapi-chat-key",
            message = "What cadence should I target?",
            history = history,
            profile = profile
        )

        assertTrue(result.isSuccess)
        assertEquals("Pace sets of 10 with 2-second top holds.", result.getOrThrow())

        val req = JSONObject(capturedBody)
        assertEquals("nvidia/nemotron-3.5-lightning-30b-a3b", req.getString("model"))
        val msgs = req.getJSONArray("messages")
        // system + 2 history + 1 current user message = 4
        assertEquals(4, msgs.length())
        assertEquals("system", msgs.getJSONObject(0).getString("role"))
        assertTrue(msgs.getJSONObject(0).getString("content").contains("@KAI"))
        assertEquals("I faded after 45s.", msgs.getJSONObject(1).getString("content"))
        assertEquals("Slow your first 20 reps slightly.", msgs.getJSONObject(2).getString("content"))
        assertEquals("What cadence should I target?", msgs.getJSONObject(3).getString("content"))
    }

    @Test
    fun reviewExercises_fallsBackAcrossModelsOn404And5xx_andReturnsCleanFallbackOnTotalFailure() = runTest {
        val attemptedModels = mutableListOf<String>()
        NvidiaCoachClient.transport = HttpTransport { _, _, body ->
            val model = JSONObject(body).getString("model")
            attemptedModels.add(model)
            when (attemptedModels.size) {
                1 -> 404 to """{"error":"model_not_found"}"""
                2 -> 503 to """{"error":"service_unavailable"}"""
                else -> 400 to """{"error":"bad_request"}"""
            }
        }

        val result = NvidiaCoachClient.reviewExercises(
            apiKey = "nvapi-test-key",
            entries = listOf(
                ExerciseLogEntry(ExerciseType.SQUATS, reps = 15, sets = 3),
                ExerciseLogEntry(ExerciseType.PUSH_UPS, reps = 20, sets = 3)
            ),
            notes = "Felt strong on squats"
        )

        assertEquals(NvidiaCoachClient.FALLBACK_MODELS, attemptedModels)
        assertTrue(result.isFallback)
        assertFalse(result.summary.contains("Fallback:"))
        assertFalse(result.summary.contains("NVIDIA API error"))
        assertFalse(result.summary.trim().startsWith("{"))
        assertTrue(result.formTips.isNotEmpty())
        assertTrue(result.recoveryTip.isNotBlank())
        assertTrue(result.progressionTip.isNotBlank())
    }

    @Test
    fun reviewExercises_succeedsOnFallbackModel_parsesStructuredCoachResult() = runTest {
        val attemptedModels = mutableListOf<String>()
        val contentJson = """
            {
              "summary": "Great lower and upper body balance.",
              "formTips": ["Drive knees out on squats.", "Lock elbows cleanly on push-ups."],
              "recoveryTip": "Stretch hip flexors for 5 minutes.",
              "progressionTip": "Add 2 reps per set next session."
            }
        """.trimIndent()
        val okEnvelope = JSONObject().apply {
            put(
                "choices",
                org.json.JSONArray().put(
                    JSONObject().put("message", JSONObject().put("content", contentJson))
                )
            )
        }.toString()

        NvidiaCoachClient.transport = HttpTransport { _, _, body ->
            val model = JSONObject(body).getString("model")
            attemptedModels.add(model)
            if (attemptedModels.size == 1) {
                410 to """{"error":"gone"}"""
            } else {
                200 to okEnvelope
            }
        }

        val result = NvidiaCoachClient.reviewExercises(
            apiKey = "nvapi-test-key",
            entries = listOf(ExerciseLogEntry(ExerciseType.LUNGES, reps = 12, sets = 3)),
            notes = ""
        )

        assertEquals(2, attemptedModels.size)
        assertEquals(NvidiaCoachClient.FALLBACK_MODELS[1], result.modelUsed)
        assertFalse(result.isFallback)
        assertEquals("Great lower and upper body balance.", result.summary)
        assertEquals(2, result.formTips.size)
        assertEquals("Stretch hip flexors for 5 minutes.", result.recoveryTip)
        assertEquals("Add 2 reps per set next session.", result.progressionTip)
    }
}
