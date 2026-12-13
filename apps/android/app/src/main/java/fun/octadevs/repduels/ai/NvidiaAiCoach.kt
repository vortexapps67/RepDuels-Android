package `fun`.octadevs.repduels.ai

import `fun`.octadevs.repduels.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

object NvidiaAiCoach {
    private const val NIM_ENDPOINT = "https://integrate.api.nvidia.com/v1/chat/completions"
    private const val DEFAULT_MODEL = "nvidia/nemotron-3.5-lightning-30b-a3b"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun resolveApiKey(userProvidedKey: String): String {
        val trimmed = userProvidedKey.trim()
        if (trimmed.isNotEmpty()) return trimmed
        val buildKey = BuildConfig.NVIDIA_API_KEY.trim()
        return buildKey.ifEmpty { KeyVault.getNvidiaKey() }
    }

    suspend fun getFormVerdict(
        exerciseName: String,
        reps: Int,
        durationSeconds: Int,
        formPct: Int,
        userApiKey: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val key = resolveApiKey(userApiKey)
        if (key.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Add your AI API key in Settings to enable AI Coach.")
            )
        }

        val prompt = buildString {
            append("You are RepDuels AI Fitness Coach. ")
            append("Athlete just finished $reps reps of $exerciseName in ${durationSeconds}s ")
            append("with ${formPct}% biomechanical form alignment. ")
            append("Give 1 punchy coaching insight (max 24 words) on rep efficiency and next target.")
        }

        callNim(prompt, key)
    }

    suspend fun getLiveCalibrationTip(
        exerciseName: String,
        reps: Int,
        currentAngle: Int,
        formPct: Int,
        userApiKey: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val key = resolveApiKey(userApiKey)
        if (key.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No AI API key configured"))
        }

        val prompt = "Athlete doing $exerciseName: $reps reps, joint angle ${currentAngle}deg, form ${formPct}%. " +
            "Reply with 1 ultra-short real-time form cue (max 10 words)."

        callNim(prompt, key)
    }

    suspend fun getPersonalizedDietPlan(
        age: Int,
        weightKg: Float,
        heightCm: Float,
        genderLabel: String,
        bmi: Float,
        targetWeightKg: Float,
        dailyCalories: Int,
        slimWeeks: Int,
        userApiKey: String,
        dietPreferenceHint: String = "100% Vegetarian Indian-friendly high-protein meals (paneer, dal, chana, sprouts, curd, soy chunks, oats, nuts) — strictly NO meat, fish, or eggs"
    ): Result<String> = withContext(Dispatchers.IO) {
        val key = resolveApiKey(userApiKey)
        if (key.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No AI API key configured"))
        }

        val targetCal = if (slimWeeks > 0) (dailyCalories - 420).coerceAtLeast(1200) else dailyCalories
        val proteinG = (weightKg * 1.6f).toInt().coerceIn(60, 220)

        val prompt = buildString {
            append("Create a practical, clean daily slim-trim diet plan for an athlete: ")
            append("Gender=$genderLabel, Age=$age, Weight=${weightKg.toInt()}kg, Height=${heightCm.toInt()}cm, ")
            append("BMI=${String.format(java.util.Locale.US, "%.1f", bmi)}, TargetWeight=${targetWeightKg.toInt()}kg (~$slimWeeks weeks), ")
            append("DailyCalories=${targetCal}kcal, ProteinTarget=${proteinG}g. ")
            append("Food Preference: $dietPreferenceHint. ")
            append("Format concisely with 5 short lines:\n")
            append("• Breakfast: ...\n• Lunch: ...\n• Snack: ...\n• Dinner: ...\n• Hydration & Tip: ...")
        }

        callNim(prompt, key, maxTokens = 260)
    }

    suspend fun askDietCoach(
        question: String,
        bodyProfileSummary: String,
        currentDietPlan: String?,
        history: List<Pair<String, String>>,
        userApiKey: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val key = resolveApiKey(userApiKey)
        if (key.isBlank()) {
            return@withContext Result.failure(IllegalStateException("No AI API key configured"))
        }

        val systemContext = buildString {
            append("You are RepDuels AI Diet & Fitness Coach. Answer the user's diet, nutrition, macro, and workout questions clearly and concisely (max 90 words). ")
            append("User Profile: $bodyProfileSummary. ")
            if (!currentDietPlan.isNullOrBlank()) {
                append("User's Current Diet Plan:\n$currentDietPlan")
            } else {
                append("User has not generated a diet plan yet; give practical high-protein, calorie-aware guidance.")
            }
        }

        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemContext))

        for ((role, text) in history.takeLast(6)) {
            messages.put(JSONObject().put("role", role).put("content", text))
        }
        messages.put(JSONObject().put("role", "user").put("content", question))

        callNimMessages(messages, key, maxTokens = 220)
    }

    private fun callNim(prompt: String, apiKey: String, maxTokens: Int = 80): Result<String> {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", "Be concise, motivating, and biomechanically accurate."))
            .put(JSONObject().put("role", "user").put("content", prompt))
        return callNimMessages(messages, apiKey, maxTokens)
    }

    private fun callNimMessages(messages: JSONArray, apiKey: String, maxTokens: Int): Result<String> {
        return try {
            val effectiveMaxTokens = maxTokens.coerceAtLeast(320)
            val bodyJson = JSONObject()
                .put("model", DEFAULT_MODEL)
                .put("messages", messages)
                .put("max_tokens", effectiveMaxTokens)
                .put("temperature", 0.45)
                .put("chat_template_kwargs", JSONObject().put("enable_thinking", false))

            val req = Request.Builder()
                .url(NIM_ENDPOINT)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val detail = extractErrorDetail(raw)
                    val reason = when (resp.code) {
                        401, 403 -> "Unauthorized AI API key (${resp.code})"
                        429 -> "AI rate limit reached (429)"
                        in 500..599 -> "AI service unavailable (${resp.code})"
                        else -> "AI service error (${resp.code})"
                    }
                    val message = if (detail.isNotBlank()) "$reason: $detail" else reason
                    return Result.failure(IllegalStateException(message))
                }
                val choices = JSONObject(raw).optJSONArray("choices")
                if (choices == null || choices.length() == 0) {
                    return Result.failure(IllegalStateException("AI service returned no choices"))
                }
                val content = choices
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .optString("content", "")
                    .trim()
                if (content.isEmpty()) {
                    return Result.failure(IllegalStateException("AI service returned an empty response"))
                }
                Result.success(content)
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(IOException("AI request timed out", e))
        } catch (e: IOException) {
            Result.failure(IOException("Network error contacting AI service: ${e.message ?: "unknown"}", e))
        } catch (e: JSONException) {
            Result.failure(IllegalStateException("Malformed AI response: ${e.message ?: "invalid JSON"}", e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractErrorDetail(rawBody: String): String {
        if (rawBody.isBlank()) return ""
        return try {
            val json = JSONObject(rawBody)
            val errObj = json.optJSONObject("error")
            errObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: json.optString("detail").takeIf { it.isNotBlank() }
                ?: json.optString("message").takeIf { it.isNotBlank() }
                ?: rawBody.take(160)
        } catch (_: Exception) {
            rawBody.take(160)
        }
    }
}
