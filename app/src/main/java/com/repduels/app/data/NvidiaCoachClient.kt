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

object NvidiaCoachClient {
    const val ENDPOINT = "https://integrate.api.nvidia.com/v1/chat/completions"
    const val MODEL = "nvidia/nemotron-3.5-bolt-e4b"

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
            val payload = JSONObject().apply {
                put("model", MODEL)
                put("temperature", 0.3)
                put("max_tokens", 240)
                put(
                    "messages",
                    JSONArray().apply {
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
                )
            }

            val headers = mapOf(
                "Authorization" to "Bearer $apiKey",
                "Content-Type" to "application/json"
            )
            val (code, responseText) = transport.postJson(ENDPOINT, headers, payload.toString())
            if (code !in 200..299) {
                error("NVIDIA API error ($code): $responseText")
            }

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
                            "You are REPDUELS AI Coach — a direct, technical calisthenics & push-up biomechanics coach. " +
                                "Give concise, practical advice on strict 90-degree elbow depth, plank alignment, pacing, and recovery. " +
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

            val payload = JSONObject().apply {
                put("model", MODEL)
                put("temperature", 0.5)
                put("max_tokens", 320)
                put("messages", messages)
            }

            val headers = mapOf(
                "Authorization" to "Bearer $apiKey",
                "Content-Type" to "application/json"
            )
            val (code, responseText) = transport.postJson(ENDPOINT, headers, payload.toString())
            if (code !in 200..299) {
                error("NVIDIA API error ($code): $responseText")
            }

            val content = extractAssistantContent(responseText).trim()
            if (content.isBlank()) {
                error("Empty response from AI Coach")
            }
            content
        }
    }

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

        val cleanedVerdict = content.trim().take(120).ifBlank {
            "Solid effort — keep core braced."
        }
        return CoachFeedback(
            exerciseRecognized = fallbackExercise,
            formVerdict = cleanedVerdict,
            coachingTips = listOf("Lower until elbows reach ~90 degrees before pressing up.")
        )
    }

    private fun JSONObject.optStringSafe(key: String, fallback: String = ""): String =
        if (isNull(key)) fallback else optString(key, fallback)
}
