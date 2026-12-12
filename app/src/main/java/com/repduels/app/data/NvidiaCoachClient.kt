package com.repduels.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class CoachFeedback(
    val exerciseRecognized: String,
    val formVerdict: String,
    val coachingTips: List<String>
)

object NvidiaCoachClient {
    private const val ENDPOINT = "https://integrate.api.nvidia.com/v1/chat/completions"
    private const val MODEL = "meta/llama-3.1-8b-instruct"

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
            val url = URL(ENDPOINT)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json")
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
            }

            val payload = JSONObject().apply {
                put("model", MODEL)
                put("temperature", 0.3)
                put("max_tokens", 200)
                put(
                    "messages",
                    JSONArray().apply {
                        put(
                            JSONObject().apply {
                                put("role", "system")
                                put(
                                    "content",
                                    "You are REPDUEL's concise athletic form coach. Respond in JSON with keys: exerciseRecognized (string), formVerdict (string, max 12 words), coachingTips (array of 2 short strings)."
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

            OutputStreamWriter(conn.outputStream).use { it.write(payload.toString()) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) {
                error("NVIDIA API error ($code): $responseText")
            }

            val content = JSONObject(responseText)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")

            val jsonStart = content.indexOf('{')
            val jsonEnd = content.lastIndexOf('}')
            if (jsonStart >= 0 && jsonEnd > jsonStart) {
                val parsed = JSONObject(content.substring(jsonStart, jsonEnd + 1))
                val tipsJson = parsed.optJSONArray("coachingTips") ?: JSONArray()
                val tips = buildList {
                    for (i in 0 until minOf(tipsJson.length(), 3)) {
                        add(tipsJson.getString(i))
                    }
                }
                CoachFeedback(
                    exerciseRecognized = parsed.optString("exerciseRecognized", exercise),
                    formVerdict = parsed.optString("formVerdict", "Solid effort — keep core braced."),
                    coachingTips = tips.ifEmpty {
                        listOf("Maintain a straight plank line from shoulders to ankles.")
                    }
                )
            } else {
                CoachFeedback(
                    exerciseRecognized = exercise,
                    formVerdict = content.take(120),
                    coachingTips = listOf("Lower until elbows reach ~90 degrees before pressing up.")
                )
            }
        }
    }
}
