package com.repduels.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

internal fun interface HttpTransport {
    fun postJson(url: String, headers: Map<String, String>, body: String): Pair<Int, String>
}

data class ExerciseLogEntry(
    val exercise: ExerciseType,
    val reps: Int,
    val sets: Int
)

data class CoachResult(
    val summary: String,
    val formTips: List<String> = emptyList(),
    val recoveryTip: String = "",
    val progressionTip: String = "",
    val modelUsed: String = "",
    val isFallback: Boolean = false
)

object NvidiaCoachClient {
    const val ENDPOINT = "https://integrate.api.nvidia.com/v1/chat/completions"
    const val MODEL = "nvidia/nemotron-3.5-lightning-30b-a3b"

    val FALLBACK_MODELS = listOf(
        "nvidia/nemotron-3.5-lightning-30b-a3b",
        "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning",
        "mistralai/mistral-large-4-1t-a52b"
    )

    private val defaultTransport = HttpTransport { urlString, headers, body ->
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            connectTimeout = 10_000
            readTimeout = 20_000
            doOutput = true
        }
        try {
            OutputStreamWriter(conn.outputStream).use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            code to text
        } finally {
            conn.disconnect()
        }
    }

    internal var transport: HttpTransport = defaultTransport

    internal fun resetTransport() {
        transport = defaultTransport
    }

    suspend fun analyzeDuel(
        apiKey: String,
        exercise: String = "Push-Up",
        reps: Int,
        opponentReps: Int,
        formScore: Int,
        durationSec: Int,
        outcome: String
    ): Result<CoachFeedback> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("NVIDIA API key not configured"))
        }
        runCatching {
            val messages = JSONArray().apply {
                put(
                    JSONObject().apply {
                        put("role", "system")
                        put(
                            "content",
                            "You are REPDUELS's concise athletic form coach. Respond ONLY with JSON containing: exerciseRecognized (string), formVerdict (string, max 12 words), coachingTips (array of 2 short actionable strings)."
                        )
                    }
                )
                put(
                    JSONObject().apply {
                        put("role", "user")
                        put(
                            "content",
                            "Exercise: $exercise. Outcome: $outcome. Reps: $reps vs $opponentReps in ${durationSec}s. Pose form score: $formScore%."
                        )
                    }
                )
            }

            val (_, responseText) = postWithModelFallback(
                apiKey = apiKey,
                temperature = 0.3,
                maxTokens = 240,
                messages = messages
            ).getOrThrow()

            val content = extractAssistantContent(responseText)
            parseCoachFeedback(content, exercise)
        }
    }

    suspend fun chatWithCoach(
        apiKey: String,
        message: String,
        history: List<CoachChatMessage> = emptyList(),
        profile: UserProfile? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("NVIDIA API key not configured"))
        }
        if (message.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Message must not be blank"))
        }
        runCatching {
            val profileContext = if (profile != null) {
                "Athlete: ${profile.displayName.ifBlank { "Athlete" }}, " +
                    "ELO ${profile.elo} (${profile.rankTitle}), " +
                    "Record ${profile.wins}W-${profile.losses}L-${profile.draws}D, " +
                    "Total Reps ${profile.totalReps}, Best Set ${profile.bestSet}, Streak ${profile.streak}."
            } else {
                "Athlete context unavailable."
            }

            val messages = JSONArray().apply {
                put(
                    JSONObject().apply {
                        put("role", "system")
                        put(
                            "content",
                            "You are REPDUELS AI Coach — a direct, technical calisthenics & bodyweight biomechanics coach. " +
                                "Give concise, practical advice on strict depth, alignment, pacing, and recovery. " +
                                profileContext
                        )
                    }
                )
                history.takeLast(10).forEach { msg ->
                    val normalizedRole = if (msg.role == "assistant") "assistant" else "user"
                    if (msg.content.isNotBlank()) {
                        put(
                            JSONObject().apply {
                                put("role", normalizedRole)
                                put("content", msg.content)
                            }
                        )
                    }
                }
                put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", message)
                    }
                )
            }

            val (_, responseText) = postWithModelFallback(
                apiKey = apiKey,
                temperature = 0.5,
                maxTokens = 320,
                messages = messages
            ).getOrThrow()

            val content = extractAssistantContent(responseText).trim()
            if (content.isBlank()) {
                error("Empty response from AI Coach")
            }
            content
        }
    }

    suspend fun reviewExercises(
        apiKey: String,
        entries: List<ExerciseLogEntry>,
        notes: String = ""
    ): CoachResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank() || entries.isEmpty()) {
            return@withContext fallbackReview(entries)
        }

        val summaryLines = entries.joinToString("; ") { entry ->
            "${entry.exercise.label}: ${entry.sets} sets x ${entry.reps} reps"
        }
        val notesSuffix = if (notes.isNotBlank()) " Athlete notes: ${notes.trim()}" else ""

        val messages = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("role", "system")
                    put(
                        "content",
                        "You are REPDUELS AI Coach. Review the athlete's completed exercises and respond ONLY with JSON containing: " +
                            "summary (string, concise 1-2 sentence overview), " +
                            "formTips (array of 2-3 short actionable form cues), " +
                            "recoveryTip (string, 1 concise recovery tip), " +
                            "progressionTip (string, 1 concise next-session progression tip)."
                    )
                }
            )
            put(
                JSONObject().apply {
                    put("role", "user")
                    put("content", "Completed session: $summaryLines.$notesSuffix")
                }
            )
        }

        val apiResult = postWithModelFallback(
            apiKey = apiKey,
            temperature = 0.4,
            maxTokens = 360,
            messages = messages
        )

        val (modelUsed, responseText) = apiResult.getOrElse {
            return@withContext fallbackReview(entries)
        }

        val content = runCatching { extractAssistantContent(responseText).trim() }.getOrNull().orEmpty()
        if (content.isBlank()) {
            return@withContext fallbackReview(entries)
        }

        parseCoachResult(content, modelUsed, entries)
    }

    private fun postWithModelFallback(
        apiKey: String,
        temperature: Double,
        maxTokens: Int,
        messages: JSONArray
    ): Result<Pair<String, String>> {
        val headers = mapOf(
            "Authorization" to "Bearer $apiKey",
            "Content-Type" to "application/json"
        )
        var lastError: Throwable = IllegalStateException("All NVIDIA coach models failed")

        for (model in FALLBACK_MODELS) {
            val payload = JSONObject().apply {
                put("model", model)
                put("temperature", temperature)
                put("max_tokens", maxTokens)
                put("messages", messages)
            }

            val outcome = runCatching {
                transport.postJson(ENDPOINT, headers, payload.toString())
            }
            if (outcome.isFailure) {
                lastError = outcome.exceptionOrNull() ?: lastError
                continue
            }

            val (code, responseText) = outcome.getOrThrow()
            if (code in 200..299) {
                return Result.success(model to responseText)
            }

            lastError = IllegalStateException("NVIDIA API error ($code)")
            if (!shouldRetryWithNextModel(code)) {
                return Result.failure(lastError)
            }
        }

        return Result.failure(lastError)
    }

    private fun shouldRetryWithNextModel(httpCode: Int): Boolean =
        httpCode == 400 || httpCode == 404 || httpCode == 410 || httpCode in 500..599

    private fun extractAssistantContent(responseText: String): String {
        val root = JSONObject(responseText)
        val choices = root.optJSONArray("choices")
            ?: error("Malformed NVIDIA response: missing choices")
        if (choices.length() == 0) {
            error("Malformed NVIDIA response: empty choices")
        }
        val first = choices.getJSONObject(0)
        val messageObj = first.optJSONObject("message")
            ?: error("Malformed NVIDIA response: missing message")
        return messageObj.optStringSafe("content", "")
    }

    private fun parseCoachFeedback(content: String, fallbackExercise: String): CoachFeedback {
        val jsonStart = content.indexOf('{')
        val jsonEnd = content.lastIndexOf('}')
        if (jsonStart >= 0 && jsonEnd > jsonStart) {
            val parsed = runCatching {
                JSONObject(content.substring(jsonStart, jsonEnd + 1))
            }.getOrNull()

            if (parsed != null) {
                val tipsJson = parsed.optJSONArray("coachingTips") ?: JSONArray()
                val tips = buildList {
                    for (i in 0 until minOf(tipsJson.length(), 3)) {
                        val tip = if (tipsJson.isNull(i)) "" else tipsJson.optString(i, "").trim()
                        if (tip.isNotEmpty()) add(tip)
                    }
                }
                return CoachFeedback(
                    exerciseRecognized = parsed.optStringSafe("exerciseRecognized", fallbackExercise)
                        .ifBlank { fallbackExercise },
                    formVerdict = parsed.optStringSafe("formVerdict", "")
                        .ifBlank { "Solid effort — keep core braced." },
                    coachingTips = tips.ifEmpty {
                        listOf("Maintain a straight plank line from shoulders to ankles.")
                    }
                )
            }
        }

        val trimmed = content.trim()
        val looksLikeRawJson = trimmed.startsWith("{") || trimmed.startsWith("[")
        val cleanedVerdict = if (looksLikeRawJson || trimmed.isBlank()) {
            "Solid effort — keep core braced."
        } else {
            trimmed.take(120)
        }
        return CoachFeedback(
            exerciseRecognized = fallbackExercise,
            formVerdict = cleanedVerdict,
            coachingTips = listOf("Lower until elbows reach ~90 degrees before pressing up.")
        )
    }

    private fun parseCoachResult(
        content: String,
        modelUsed: String,
        entries: List<ExerciseLogEntry>
    ): CoachResult {
        val fallback = fallbackReview(entries)
        val jsonStart = content.indexOf('{')
        val jsonEnd = content.lastIndexOf('}')
        if (jsonStart >= 0 && jsonEnd > jsonStart) {
            val parsed = runCatching {
                JSONObject(content.substring(jsonStart, jsonEnd + 1))
            }.getOrNull()

            if (parsed != null) {
                val tipsJson = parsed.optJSONArray("formTips") ?: JSONArray()
                val tips = buildList {
                    for (i in 0 until minOf(tipsJson.length(), 4)) {
                        val tip = if (tipsJson.isNull(i)) "" else tipsJson.optString(i, "").trim()
                        if (tip.isNotEmpty()) add(tip)
                    }
                }
                return CoachResult(
                    summary = parsed.optStringSafe("summary", "").ifBlank { fallback.summary },
                    formTips = tips.ifEmpty { fallback.formTips },
                    recoveryTip = parsed.optStringSafe("recoveryTip", "").ifBlank { fallback.recoveryTip },
                    progressionTip = parsed.optStringSafe("progressionTip", "").ifBlank { fallback.progressionTip },
                    modelUsed = modelUsed,
                    isFallback = false
                )
            }
        }

        val trimmed = content.trim()
        val looksLikeRawJson = trimmed.startsWith("{") || trimmed.startsWith("[")
        return if (looksLikeRawJson || trimmed.isBlank()) {
            fallback
        } else {
            CoachResult(
                summary = trimmed.take(220),
                formTips = fallback.formTips,
                recoveryTip = fallback.recoveryTip,
                progressionTip = fallback.progressionTip,
                modelUsed = modelUsed,
                isFallback = false
            )
        }
    }

    private fun fallbackReview(entries: List<ExerciseLogEntry>): CoachResult {
        val totalReps = entries.sumOf { (it.reps * it.sets).coerceAtLeast(0) }
        val primary = entries.firstOrNull()?.exercise ?: ExerciseType.PUSH_UPS
        val formTips = when (primary) {
            ExerciseType.PUSH_UPS, ExerciseType.KNEE_PUSH_UPS -> listOf(
                "Keep your core braced and maintain a straight torso line throughout each rep.",
                "Lower with control to 90 degrees of elbow flexion before pressing to full lockout."
            )
            ExerciseType.SQUATS -> listOf(
                "Track knees over mid-foot and keep chest tall as you descend below parallel.",
                "Drive evenly through your heels and mid-foot to full hip extension."
            )
            ExerciseType.LUNGES -> listOf(
                "Keep your torso upright and lower your back knee smoothly toward the floor.",
                "Push through the front heel to return to a balanced standing stance."
            )
            ExerciseType.JUMPING_JACKS -> listOf(
                "Touch hands cleanly overhead while landing softly on the balls of your feet.",
                "Keep a steady breathing rhythm to sustain pace without shoulder tension."
            )
        }

        val summary = if (entries.isEmpty()) {
            "Complete at least one logged set to receive personalized form and progression feedback."
        } else {
            "Strong session totaling $totalReps reps across ${entries.size} exercise${if (entries.size == 1) "" else "s"} — focus on crisp depth and controlled tempo."
        }

        return CoachResult(
            summary = summary,
            formTips = formTips,
            recoveryTip = "Hydrate, shake out tension for 60 seconds, and prioritize 7-9 hours of sleep for muscle recovery.",
            progressionTip = "Next session, aim for 1-2 extra clean reps per set or slow the lowering phase to 2 seconds.",
            modelUsed = "",
            isFallback = true
        )
    }

    private fun JSONObject.optStringSafe(key: String, fallback: String = ""): String =
        if (isNull(key)) fallback else optString(key, fallback)
}

