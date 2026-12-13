package `fun`.octadevs.repduels.data

import android.content.Context
import android.content.SharedPreferences
import `fun`.octadevs.repduels.cv.CompletedRep
import `fun`.octadevs.repduels.cv.ExerciseType
import `fun`.octadevs.repduels.cv.PushUpState
import `fun`.octadevs.repduels.cv.PushUpType
import `fun`.octadevs.repduels.cv.Sensitivity
import `fun`.octadevs.repduels.ui.theme.AppThemeMode
import io.socket.client.IO
import io.socket.client.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

enum class Gender(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other")
}

data class WeightEntry(
    val id: String = UUID.randomUUID().toString(),
    val weightKg: Float,
    val timestampMs: Long = System.currentTimeMillis()
)

data class BodyProfile(
    val name: String = "",
    val age: Int,
    val weightKg: Float,
    val heightCm: Float,
    val gender: Gender
) {
    fun bmi(): Float {
        val hM = (heightCm / 100f).coerceAtLeast(1.0f)
        return weightKg / (hM * hM)
    }

    fun targetLeanWeightKg(): Float {
        val hM = (heightCm / 100f).coerceAtLeast(1.0f)
        val targetBmi = when (gender) {
            Gender.MALE -> 22.0f
            Gender.FEMALE -> 21.0f
            Gender.OTHER -> 21.5f
        }
        return (targetBmi * hM * hM).coerceAtMost(weightKg)
    }

    fun dailyMaintenanceCalories(): Int {
        // Mifflin-St Jeor BMR * 1.45 (moderately active)
        val genderOffset = when (gender) {
            Gender.MALE -> 5f
            Gender.FEMALE -> -161f
            Gender.OTHER -> -78f
        }
        val bmr = 10f * weightKg + 6.25f * heightCm - 5f * age + genderOffset
        return (bmr * 1.45f).roundToInt().coerceAtLeast(1200)
    }

    fun estimatedSlimWeeks(): Int {
        val excessKg = (weightKg - targetLeanWeightKg()).coerceAtLeast(0f)
        if (excessKg < 0.8f) return 0
        // Safe sustainable pace ~0.55 kg/week with RepDuels workouts + 450 kcal daily deficit
        return ceil(excessKg / 0.55f).toInt().coerceIn(2, 52)
    }

    fun timelineHeadline(): String {
        val weeks = estimatedSlimWeeks()
        return if (weeks == 0) {
            "Lean Athletic Zone · Maintain & Build"
        } else {
            "~$weeks Weeks to Lean Target (${targetLeanWeightKg().roundToInt()} kg)"
        }
    }
}

enum class DietPreference(val label: String, val promptHint: String) {
    VEG_ONLY(
        label = "Veg Only",
        promptHint = "100% Vegetarian Indian-friendly high-protein meals (paneer, dal, chana, sprouts, curd, soy chunks, oats, nuts) — strictly NO meat, fish, or eggs"
    ),
    NON_VEG_AND_VEG(
        label = "Non-Veg + Veg",
        promptHint = "Balanced mix of Veg & Non-Veg meals (eggs, chicken, fish on some days alongside dal, paneer, curd, and whole grains)"
    ),
    EGGETARIAN(
        label = "Eggetarian",
        promptHint = "Vegetarian + Eggs (eggs, paneer, dal, curd, soy, oats) — NO meat or fish"
    )
}

data class AppSettings(
    val sensitivity: Sensitivity = Sensitivity.BALANCED,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val preferredDurationSeconds: Int = 60,
    val preferredPushUpType: PushUpType = PushUpType.NORMAL,
    val preferredExerciseType: ExerciseType = ExerciseType.NORMAL_PUSHUP,
    val serverUrl: String = DEFAULT_SERVER_URL,
    val aiCoachEnabled: Boolean = true,
    val nvidiaApiKey: String = "",
    val remindersEnabled: Boolean = true,
    val reminderHour: Int = 18,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val dietPreference: DietPreference = DietPreference.VEG_ONLY,
    val hasSeenWelcome: Boolean = false
) {
    companion object {
        const val DEFAULT_SERVER_URL = "https://api.repduels.octadevs.fun"
    }
}

data class PracticeSessionLog(
    val id: String = UUID.randomUUID().toString(),
    val pushupType: PushUpType,
    val exerciseType: ExerciseType = ExerciseType.fromPushUpType(pushupType),
    val reps: Int,
    val durationSeconds: Int,
    val avgAlignment: Float,
    val timestampMs: Long = System.currentTimeMillis()
)

data class PracticeStats(
    val totalNormalReps: Int = 0,
    val totalKneeReps: Int = 0,
    val totalSessions: Int = 0,
    val currentStreakDays: Int = 0,
    val bestNormalSet: Int = 0,
    val bestKneeSet: Int = 0,
    val totalRepsByExercise: Map<ExerciseType, Int> = emptyMap(),
    val bestSetByExercise: Map<ExerciseType, Int> = emptyMap()
)

data class AuthUser(
    val id: String,
    val email: String,
    val username: String,
    val country: String,
    val elo: Int,
    val rankTitle: String,
    val wins: Int,
    val losses: Int,
    val draws: Int,
    val totalMatches: Int,
    val totalReps: Int
)

data class LeaderboardEntry(
    val rank: Int,
    val userId: String,
    val username: String,
    val country: String,
    val elo: Int,
    val rankTitle: String,
    val wins: Int,
    val losses: Int,
    val totalMatches: Int,
    val winRate: Int,
    val verifiedReps: Int
)

data class OnlineMatchSummary(
    val matchId: String,
    val status: String,
    val durationSeconds: Int,
    val myReps: Int,
    val opponentUsername: String,
    val opponentReps: Int,
    val won: Boolean?,
    val createdAt: String
)

enum class DuelConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    QUEUING,
    IN_MATCH
}

data class DuelParticipant(
    val userId: String,
    val username: String,
    val country: String,
    val reps: Int,
    val rejectedReps: Int,
    val ready: Boolean,
    val cameraReady: Boolean,
    val connected: Boolean,
    val poseState: String,
    val confidence: Float
)

data class DuelMatchState(
    val matchId: String,
    val status: String,
    val countdownRemaining: Int,
    val timeRemaining: Int,
    val durationSeconds: Int,
    val participants: List<DuelParticipant>,
    val winnerId: String?,
    val isDraw: Boolean,
    val endReason: String?
)

class RepDuelsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private var socket: Socket? = null

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _bodyProfile = MutableStateFlow(loadBodyProfile())
    val bodyProfile: StateFlow<BodyProfile?> = _bodyProfile.asStateFlow()

    private val _weightLogs = MutableStateFlow(loadWeightLogs())
    val weightLogs: StateFlow<List<WeightEntry>> = _weightLogs.asStateFlow()

    private val _dietPlan = MutableStateFlow(prefs.getString(KEY_DIET_PLAN, null))
    val dietPlan: StateFlow<String?> = _dietPlan.asStateFlow()

    private val _practiceLogs = MutableStateFlow(loadPracticeLogs())
    val practiceLogs: StateFlow<List<PracticeSessionLog>> = _practiceLogs.asStateFlow()

    private val _practiceStats = MutableStateFlow(computeStats(_practiceLogs.value))
    val practiceStats: StateFlow<PracticeStats> = _practiceStats.asStateFlow()

    private val _currentUser = MutableStateFlow(loadUser())
    val currentUser: StateFlow<AuthUser?> = _currentUser.asStateFlow()

    private val _duelConnectionState = MutableStateFlow(DuelConnectionState.DISCONNECTED)
    val duelConnectionState: StateFlow<DuelConnectionState> = _duelConnectionState.asStateFlow()

    private val _activeMatch = MutableStateFlow<DuelMatchState?>(null)
    val activeMatch: StateFlow<DuelMatchState?> = _activeMatch.asStateFlow()

    private val _duelError = MutableStateFlow<String?>(null)
    val duelError: StateFlow<String?> = _duelError.asStateFlow()

    fun saveBodyProfile(
        age: Int,
        weightKg: Float,
        heightCm: Float,
        gender: Gender,
        name: String = _bodyProfile.value?.name ?: ""
    ): BodyProfile {
        val profile = BodyProfile(
            name = name.trim().take(32),
            age = age.coerceIn(13, 99),
            weightKg = weightKg.coerceIn(30f, 250f),
            heightCm = heightCm.coerceIn(120f, 230f),
            gender = gender
        )
        _bodyProfile.value = profile
        _dietPlan.value = null
        prefs.edit()
            .putString(KEY_BODY_NAME, profile.name)
            .putInt(KEY_BODY_AGE, profile.age)
            .putFloat(KEY_BODY_WEIGHT, profile.weightKg)
            .putFloat(KEY_BODY_HEIGHT, profile.heightCm)
            .putString(KEY_BODY_GENDER, profile.gender.name)
            .remove(KEY_DIET_PLAN)
            .apply()
        logWeight(profile.weightKg)
        return profile
    }

    fun updateAthleteName(name: String) {
        val trimmed = name.trim().take(32)
        prefs.edit().putString(KEY_BODY_NAME, trimmed).apply()
        val current = _bodyProfile.value
        if (current != null) {
            _bodyProfile.value = current.copy(name = trimmed)
        } else {
            _bodyProfile.value = BodyProfile(
                name = trimmed,
                age = 22,
                weightKg = 74f,
                heightCm = 175f,
                gender = Gender.MALE
            )
        }
    }

    fun saveDietPlan(plan: String) {
        _dietPlan.value = plan
        prefs.edit().putString(KEY_DIET_PLAN, plan).apply()
    }

    fun logWeight(weightKg: Float) {
        val clamped = weightKg.coerceIn(30f, 250f)
        val entry = WeightEntry(weightKg = clamped)
        val updated = (listOf(entry) + _weightLogs.value).take(60)
        _weightLogs.value = updated
        val arr = JSONArray()
        for (w in updated) {
            arr.put(
                JSONObject()
                    .put("id", w.id)
                    .put("weightKg", w.weightKg.toDouble())
                    .put("timestampMs", w.timestampMs)
            )
        }
        prefs.edit().putString(KEY_WEIGHT_LOGS, arr.toString()).apply()
        _bodyProfile.value?.let { current ->
            if (current.weightKg != clamped) {
                val updatedProf = current.copy(weightKg = clamped)
                _bodyProfile.value = updatedProf
                prefs.edit().putFloat(KEY_BODY_WEIGHT, clamped).apply()
            }
        }
    }

    private fun loadWeightLogs(): List<WeightEntry> {
        val raw = prefs.getString(KEY_WEIGHT_LOGS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        WeightEntry(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            weightKg = o.optDouble("weightKg", 70.0).toFloat(),
                            timestampMs = o.optLong("timestampMs", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun loadBodyProfile(): BodyProfile? {
        if (!prefs.contains(KEY_BODY_AGE)) return null
        val name = prefs.getString(KEY_BODY_NAME, "") ?: ""
        val age = prefs.getInt(KEY_BODY_AGE, 22)
        val weight = prefs.getFloat(KEY_BODY_WEIGHT, 72f)
        val height = prefs.getFloat(KEY_BODY_HEIGHT, 175f)
        val genderName = prefs.getString(KEY_BODY_GENDER, Gender.MALE.name)
        val gender = runCatching { Gender.valueOf(genderName ?: "") }.getOrDefault(Gender.MALE)
        return BodyProfile(name = name, age = age, weightKg = weight, heightCm = height, gender = gender)
    }

    fun getAuthToken(): String? = prefs.getString(KEY_AUTH_TOKEN, null)

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs.edit()
            .putString(KEY_SENSITIVITY, updated.sensitivity.name)
            .putBoolean(KEY_SOUND, updated.soundEnabled)
            .putBoolean(KEY_HAPTICS, updated.hapticsEnabled)
            .putInt(KEY_DURATION, updated.preferredDurationSeconds)
            .putString(KEY_PUSHUP_TYPE, updated.preferredPushUpType.name)
            .putString(KEY_EXERCISE_TYPE, updated.preferredExerciseType.name)
            .putString(KEY_SERVER_URL, updated.serverUrl.trim().trimEnd('/'))
            .putBoolean(KEY_AI_COACH, updated.aiCoachEnabled)
            .putString(KEY_NVIDIA_KEY, updated.nvidiaApiKey.trim())
            .putBoolean(KEY_REMINDERS_ENABLED, updated.remindersEnabled)
            .putInt(KEY_REMINDER_HOUR, updated.reminderHour.coerceIn(0, 23))
            .putString(KEY_THEME_MODE, updated.themeMode.name)
            .putString(KEY_DIET_PREFERENCE, updated.dietPreference.name)
            .putBoolean(KEY_HAS_SEEN_WELCOME, updated.hasSeenWelcome)
            .apply()
    }

    fun savePracticeSession(
        pushupType: PushUpType,
        reps: Int,
        durationSeconds: Int,
        avgAlignment: Float,
        exerciseType: ExerciseType = ExerciseType.fromPushUpType(pushupType)
    ): PracticeSessionLog {
        val entry = PracticeSessionLog(
            pushupType = pushupType,
            exerciseType = exerciseType,
            reps = reps,
            durationSeconds = durationSeconds,
            avgAlignment = avgAlignment
        )
        val updated = (listOf(entry) + _practiceLogs.value).take(100)
        _practiceLogs.value = updated
        _practiceStats.value = computeStats(updated)
        persistPracticeLogs(updated)
        return entry
    }

    fun clearPracticeLogs() {
        _practiceLogs.value = emptyList()
        _practiceStats.value = PracticeStats()
        prefs.edit().remove(KEY_PRACTICE_LOGS).apply()
    }

    fun logout() {
        disconnectSocket()
        _currentUser.value = null
        prefs.edit()
            .remove(KEY_AUTH_TOKEN)
            .remove(KEY_USER_JSON)
            .apply()
    }

    suspend fun login(email: String, password: String): Result<AuthUser> = withContext(Dispatchers.IO) {
        val baseUrl = _settings.value.serverUrl.trimEnd('/')
        val bodyJson = JSONObject()
            .put("email", email.trim())
            .put("password", password)

        val request = Request.Builder()
            .url("$baseUrl/api/auth/login")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
            .build()

        executeAuthRequest(request)
    }

    suspend fun register(
        email: String,
        password: String,
        username: String,
        country: String = "US"
    ): Result<AuthUser> = withContext(Dispatchers.IO) {
        val baseUrl = _settings.value.serverUrl.trimEnd('/')
        val bodyJson = JSONObject()
            .put("email", email.trim())
            .put("password", password)
            .put("username", username.trim())
            .put("country", country.uppercase().take(2).ifEmpty { "US" })

        val request = Request.Builder()
            .url("$baseUrl/api/auth/register")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
            .build()

        executeAuthRequest(request)
    }

    suspend fun fetchMe(): Result<AuthUser> = withContext(Dispatchers.IO) {
        val token = getAuthToken() ?: return@withContext Result.failure(IllegalStateException("Not signed in"))
        val baseUrl = _settings.value.serverUrl.trimEnd('/')
        val request = Request.Builder()
            .url("$baseUrl/api/auth/me")
            .header("Authorization", "Bearer $token")
            .get()
            .build()

        try {
            httpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception(parseErrorMessage(raw, "Failed to fetch profile")))
                }
                val json = JSONObject(raw)
                val userObj = json.getJSONObject("user")
                val user = parseAuthUser(userObj)
                saveUser(user, token)
                Result.success(user)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchLeaderboard(
        period: String = "GLOBAL",
        limit: Int = 50
    ): Result<List<LeaderboardEntry>> = withContext(Dispatchers.IO) {
        val baseUrl = _settings.value.serverUrl.trimEnd('/')
        val request = Request.Builder()
            .url("$baseUrl/api/leaderboard?period=$period&limit=$limit")
            .get()
            .build()

        try {
            httpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception(parseErrorMessage(raw, "Failed to load leaderboard")))
                }
                val json = JSONObject(raw)
                val arr = json.optJSONArray("entries") ?: JSONArray()
                val list = buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            LeaderboardEntry(
                                rank = o.optInt("rank", i + 1),
                                userId = o.optString("userId"),
                                username = o.optString("username", "Contender"),
                                country = o.optString("country", "US"),
                                elo = o.optInt("elo", 1000),
                                rankTitle = o.optString("rankTitle", "Contender"),
                                wins = o.optInt("wins", 0),
                                losses = o.optInt("losses", 0),
                                totalMatches = o.optInt("totalMatches", 0),
                                winRate = o.optInt("winRate", 0),
                                verifiedReps = o.optInt("verifiedReps", 0)
                            )
                        )
                    }
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchRecentMatches(): Result<List<OnlineMatchSummary>> = withContext(Dispatchers.IO) {
        val token = getAuthToken() ?: return@withContext Result.success(emptyList())
        val baseUrl = _settings.value.serverUrl.trimEnd('/')
        val myId = _currentUser.value?.id
        val request = Request.Builder()
            .url("$baseUrl/api/matches/recent")
            .header("Authorization", "Bearer $token")
            .get()
            .build()

        try {
            httpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(Exception(parseErrorMessage(raw, "Failed to load matches")))
                }
                val json = JSONObject(raw)
                val arr = json.optJSONArray("matches") ?: JSONArray()
                val list = buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val m = arr.getJSONObject(i)
                        val parts = m.optJSONArray("participants") ?: JSONArray()
                        var myReps = 0
                        var oppName = "Opponent"
                        var oppReps = 0
                        for (j in 0 until parts.length()) {
                            val p = parts.getJSONObject(j)
                            val uid = p.optString("userId")
                            val reps = p.optInt("verifiedReps", 0)
                            if (uid == myId) {
                                myReps = reps
                            } else {
                                oppReps = reps
                                oppName = p.optJSONObject("user")
                                    ?.optJSONObject("profile")
                                    ?.optString("username", "Opponent")
                                    ?: "Opponent"
                            }
                        }
                        val resultObj = m.optJSONObject("result")
                        val winnerId = resultObj?.optString("winnerId")?.takeIf { it.isNotEmpty() && it != "null" }
                        val won = when {
                            winnerId == null -> null
                            myId == null -> null
                            else -> winnerId == myId
                        }
                        add(
                            OnlineMatchSummary(
                                matchId = m.optString("id"),
                                status = m.optString("status", "COMPLETED"),
                                durationSeconds = m.optInt("durationSeconds", 60),
                                myReps = myReps,
                                opponentUsername = oppName,
                                opponentReps = oppReps,
                                won = won,
                                createdAt = m.optString("createdAt", "")
                            )
                        )
                    }
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Socket.IO Online 1v1 Duels ---

    fun connectSocket() {
        val token = getAuthToken()
        if (token.isNullOrBlank()) {
            _duelError.value = "Sign in required for Online 1v1 Duels"
            return
        }
        if (socket?.connected() == true) return

        disconnectSocket()
        _duelError.value = null
        _duelConnectionState.value = DuelConnectionState.CONNECTING

        try {
            val baseUrl = _settings.value.serverUrl.trimEnd('/')
            val opts = IO.Options.builder()
                .setAuth(mapOf("token" to token))
                .setReconnection(true)
                .setTransports(arrayOf("websocket", "polling"))
                .build()

            val sock = IO.socket(URI.create(baseUrl), opts)
            registerSocketListeners(sock)
            socket = sock
            sock.connect()
        } catch (e: Exception) {
            _duelConnectionState.value = DuelConnectionState.DISCONNECTED
            _duelError.value = e.message ?: "Failed to connect to duel server"
        }
    }

    fun disconnectSocket() {
        socket?.off()
        socket?.disconnect()
        socket = null
        _duelConnectionState.value = DuelConnectionState.DISCONNECTED
        _activeMatch.value = null
    }

    fun clearDuelError() {
        _duelError.value = null
    }

    fun joinQueue(durationSeconds: Int = _settings.value.preferredDurationSeconds) {
        val sock = socket ?: run {
            connectSocket()
            socket
        } ?: return

        val payload = JSONObject()
            .put("mode", "PUSH_UP_DUEL")
            .put("durationSeconds", durationSeconds)
        sock.emit("queue:join", payload)
        _duelConnectionState.value = DuelConnectionState.QUEUING
    }

    fun leaveQueue() {
        socket?.emit("queue:leave")
        if (_duelConnectionState.value == DuelConnectionState.QUEUING) {
            _duelConnectionState.value = DuelConnectionState.CONNECTED
        }
    }

    fun setMatchReady(matchId: String, cameraReady: Boolean = true) {
        val payload = JSONObject()
            .put("matchId", matchId)
            .put("cameraReady", cameraReady)
        socket?.emit("match:ready", payload)
    }

    fun sendTelemetry(
        matchId: String,
        poseState: PushUpState,
        confidence: Float,
        cameraReady: Boolean = true
    ) {
        sendTelemetry(matchId, poseState.name, confidence, cameraReady)
    }

    fun sendTelemetry(
        matchId: String,
        poseState: String,
        confidence: Float,
        cameraReady: Boolean = true
    ) {
        val payload = JSONObject()
            .put("matchId", matchId)
            .put("poseState", poseState)
            .put("confidence", confidence.toDouble())
            .put("cameraReady", cameraReady)
        socket?.emit("match:telemetry", payload)
    }

    fun submitRep(matchId: String, rep: CompletedRep) {
        val seqArr = JSONArray().apply {
            rep.stateSequence.forEach { put(it.name) }
        }
        val payload = JSONObject()
            .put("matchId", matchId)
            .put("repNumber", rep.repNumber)
            .put("timestampMs", rep.timestampMs)
            .put("durationMs", rep.durationMs)
            .put("minElbowAngle", rep.minElbowAngle)
            .put("maxElbowAngle", rep.maxElbowAngle)
            .put("avgVisibility", rep.avgVisibility.toDouble())
            .put("alignmentScore", rep.alignmentScore.toDouble())
            .put("stateSequence", seqArr)
        socket?.emit("match:rep", payload)
    }

    fun forfeitMatch(matchId: String) {
        socket?.emit("match:forfeit", JSONObject().put("matchId", matchId))
    }

    fun requestRematch(matchId: String) {
        socket?.emit("rematch:request", JSONObject().put("matchId", matchId))
    }

    fun acceptRematch(matchId: String) {
        socket?.emit("rematch:accept", JSONObject().put("matchId", matchId))
    }

    private fun registerSocketListeners(sock: Socket) {
        sock.on(Socket.EVENT_CONNECT) {
            _duelConnectionState.value = DuelConnectionState.CONNECTED
            _duelError.value = null
        }
        sock.on(Socket.EVENT_DISCONNECT) {
            _duelConnectionState.value = DuelConnectionState.DISCONNECTED
        }
        sock.on(Socket.EVENT_CONNECT_ERROR) { args ->
            _duelConnectionState.value = DuelConnectionState.DISCONNECTED
            val msg = args.firstOrNull()?.toString() ?: "Socket connection error"
            _duelError.value = msg
        }
        sock.on("queue:joined") {
            _duelConnectionState.value = DuelConnectionState.QUEUING
        }
        sock.on("queue:cancelled") {
            _duelConnectionState.value = DuelConnectionState.CONNECTED
        }
        sock.on("queue:error") { args ->
            val obj = args.firstOrNull() as? JSONObject
            _duelError.value = obj?.optString("message") ?: "Queue error"
            _duelConnectionState.value = DuelConnectionState.CONNECTED
        }
        sock.on("match:found") { args ->
            val obj = args.firstOrNull() as? JSONObject ?: return@on
            val matchId = obj.optString("matchId")
            _duelConnectionState.value = DuelConnectionState.IN_MATCH
            sock.emit("match:join", JSONObject().put("matchId", matchId))
        }
        sock.on("match:state") { args ->
            val obj = args.firstOrNull() as? JSONObject ?: return@on
            _activeMatch.value = parseMatchState(obj)
            _duelConnectionState.value = DuelConnectionState.IN_MATCH
        }
        sock.on("match:countdown") { args ->
            val obj = args.firstOrNull() as? JSONObject ?: return@on
            val rem = obj.optInt("secondsRemaining", 0)
            _activeMatch.value = _activeMatch.value?.copy(
                status = "COUNTDOWN",
                countdownRemaining = rem
            )
        }
        sock.on("match:tick") { args ->
            val obj = args.firstOrNull() as? JSONObject ?: return@on
            val rem = obj.optInt("secondsRemaining", 0)
            _activeMatch.value = _activeMatch.value?.copy(
                status = "ACTIVE",
                timeRemaining = rem
            )
        }
        sock.on("match:rep_accepted") { args ->
            val obj = args.firstOrNull() as? JSONObject ?: return@on
            val uid = obj.optString("userId")
            val totalReps = obj.optInt("totalReps", 0)
            _activeMatch.value = _activeMatch.value?.let { current ->
                current.copy(
                    participants = current.participants.map { p ->
                        if (p.userId == uid) p.copy(reps = totalReps) else p
                    }
                )
            }
        }
        sock.on("match:completed") { args ->
            val obj = args.firstOrNull() as? JSONObject ?: return@on
            _activeMatch.value = parseMatchState(obj)
        }
        sock.on("match:error") { args ->
            val obj = args.firstOrNull() as? JSONObject
            _duelError.value = obj?.optString("message") ?: "Match error"
        }
        sock.on("rematch:accepted") { args ->
            val obj = args.firstOrNull() as? JSONObject ?: return@on
            val newMatchId = obj.optString("newMatchId")
            if (newMatchId.isNotEmpty()) {
                sock.emit("match:join", JSONObject().put("matchId", newMatchId))
            }
        }
    }

    private fun parseMatchState(obj: JSONObject): DuelMatchState {
        val partsArr = obj.optJSONArray("participants") ?: JSONArray()
        val participants = buildList(partsArr.length()) {
            for (i in 0 until partsArr.length()) {
                val p = partsArr.getJSONObject(i)
                add(
                    DuelParticipant(
                        userId = p.optString("userId"),
                        username = p.optString("username", "Player"),
                        country = p.optString("country", "US"),
                        reps = p.optInt("reps", 0),
                        rejectedReps = p.optInt("rejectedReps", 0),
                        ready = p.optBoolean("ready", false),
                        cameraReady = p.optBoolean("cameraReady", false),
                        connected = p.optBoolean("connected", true),
                        poseState = p.optString("poseState", "UP_POSITION"),
                        confidence = p.optDouble("confidence", 0.0).toFloat()
                    )
                )
            }
        }
        return DuelMatchState(
            matchId = obj.optString("matchId"),
            status = obj.optString("status", "WAITING"),
            countdownRemaining = obj.optInt("countdownRemaining", 0),
            timeRemaining = obj.optInt("timeRemaining", 60),
            durationSeconds = obj.optInt("durationSeconds", 60),
            participants = participants,
            winnerId = obj.optString("winnerId").takeIf { it.isNotEmpty() && it != "null" },
            isDraw = obj.optBoolean("isDraw", false),
            endReason = obj.optString("endReason").takeIf { it.isNotEmpty() && it != "null" }
        )
    }

    private fun executeAuthRequest(request: Request): Result<AuthUser> {
        return try {
            httpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return Result.failure(Exception(parseErrorMessage(raw, "Authentication failed")))
                }
                val json = JSONObject(raw)
                val token = json.getString("token")
                val userObj = json.getJSONObject("user")
                val user = parseAuthUser(userObj)
                saveUser(user, token)
                Result.success(user)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseAuthUser(userObj: JSONObject): AuthUser {
        val profile = userObj.optJSONObject("profile")
        return AuthUser(
            id = userObj.optString("id"),
            email = userObj.optString("email"),
            username = profile?.optString("username", "Contender") ?: "Contender",
            country = profile?.optString("country", "US") ?: "US",
            elo = profile?.optInt("elo", 1000) ?: 1000,
            rankTitle = profile?.optString("rankTitle", "Contender") ?: "Contender",
            wins = profile?.optInt("wins", 0) ?: 0,
            losses = profile?.optInt("losses", 0) ?: 0,
            draws = profile?.optInt("draws", 0) ?: 0,
            totalMatches = profile?.optInt("totalMatches", 0) ?: 0,
            totalReps = profile?.optInt("totalReps", 0) ?: 0
        )
    }

    private fun saveUser(user: AuthUser, token: String) {
        _currentUser.value = user
        val json = JSONObject()
            .put("id", user.id)
            .put("email", user.email)
            .put(
                "profile",
                JSONObject()
                    .put("username", user.username)
                    .put("country", user.country)
                    .put("elo", user.elo)
                    .put("rankTitle", user.rankTitle)
                    .put("wins", user.wins)
                    .put("losses", user.losses)
                    .put("draws", user.draws)
                    .put("totalMatches", user.totalMatches)
                    .put("totalReps", user.totalReps)
            )
        prefs.edit()
            .putString(KEY_AUTH_TOKEN, token)
            .putString(KEY_USER_JSON, json.toString())
            .apply()
    }

    private fun loadUser(): AuthUser? {
        val raw = prefs.getString(KEY_USER_JSON, null) ?: return null
        return try {
            parseAuthUser(JSONObject(raw))
        } catch (_: Exception) {
            null
        }
    }

    private fun loadSettings(): AppSettings {
        val sensName = prefs.getString(KEY_SENSITIVITY, Sensitivity.BALANCED.name)
        val typeName = prefs.getString(KEY_PUSHUP_TYPE, PushUpType.NORMAL.name)
        val exName = prefs.getString(KEY_EXERCISE_TYPE, ExerciseType.NORMAL_PUSHUP.name)
        val themeName = prefs.getString(KEY_THEME_MODE, AppThemeMode.DARK.name)
        val dietName = prefs.getString(KEY_DIET_PREFERENCE, DietPreference.VEG_ONLY.name)
        return AppSettings(
            sensitivity = runCatching { Sensitivity.valueOf(sensName ?: "") }.getOrDefault(Sensitivity.BALANCED),
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            preferredDurationSeconds = prefs.getInt(KEY_DURATION, 60),
            preferredPushUpType = runCatching { PushUpType.valueOf(typeName ?: "") }.getOrDefault(PushUpType.NORMAL),
            preferredExerciseType = runCatching { ExerciseType.valueOf(exName ?: "") }.getOrDefault(ExerciseType.NORMAL_PUSHUP),
            serverUrl = AppSettings.DEFAULT_SERVER_URL,
            aiCoachEnabled = prefs.getBoolean(KEY_AI_COACH, true),
            nvidiaApiKey = prefs.getString(KEY_NVIDIA_KEY, "") ?: "",
            remindersEnabled = prefs.getBoolean(KEY_REMINDERS_ENABLED, true),
            reminderHour = prefs.getInt(KEY_REMINDER_HOUR, 18).coerceIn(0, 23),
            themeMode = runCatching { AppThemeMode.valueOf(themeName ?: "") }.getOrDefault(AppThemeMode.DARK),
            dietPreference = runCatching { DietPreference.valueOf(dietName ?: "") }.getOrDefault(DietPreference.VEG_ONLY),
            hasSeenWelcome = prefs.getBoolean(KEY_HAS_SEEN_WELCOME, false)
        )
    }

    private fun loadPracticeLogs(): List<PracticeSessionLog> {
        val raw = prefs.getString(KEY_PRACTICE_LOGS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val type = runCatching { PushUpType.valueOf(o.optString("pushupType")) }
                        .getOrDefault(PushUpType.NORMAL)
                    val exType = runCatching { ExerciseType.valueOf(o.optString("exerciseType")) }
                        .getOrDefault(ExerciseType.fromPushUpType(type))
                    add(
                        PracticeSessionLog(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            pushupType = type,
                            exerciseType = exType,
                            reps = o.optInt("reps", 0),
                            durationSeconds = o.optInt("durationSeconds", 60),
                            avgAlignment = o.optDouble("avgAlignment", 1.0).toFloat(),
                            timestampMs = o.optLong("timestampMs", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistPracticeLogs(logs: List<PracticeSessionLog>) {
        val arr = JSONArray()
        for (log in logs) {
            arr.put(
                JSONObject()
                    .put("id", log.id)
                    .put("pushupType", log.pushupType.name)
                    .put("exerciseType", log.exerciseType.name)
                    .put("reps", log.reps)
                    .put("durationSeconds", log.durationSeconds)
                    .put("avgAlignment", log.avgAlignment.toDouble())
                    .put("timestampMs", log.timestampMs)
            )
        }
        prefs.edit().putString(KEY_PRACTICE_LOGS, arr.toString()).apply()
    }

    private fun computeStats(logs: List<PracticeSessionLog>): PracticeStats {
        val normal = logs.filter { it.exerciseType == ExerciseType.NORMAL_PUSHUP }
        val knee = logs.filter { it.exerciseType == ExerciseType.KNEE_PUSHUP }
        val byEx = logs.groupBy { it.exerciseType }
        return PracticeStats(
            totalNormalReps = normal.sumOf { it.reps },
            totalKneeReps = knee.sumOf { it.reps },
            totalSessions = logs.size,
            currentStreakDays = computeStreakDays(logs),
            bestNormalSet = normal.maxOfOrNull { it.reps } ?: 0,
            bestKneeSet = knee.maxOfOrNull { it.reps } ?: 0,
            totalRepsByExercise = byEx.mapValues { (_, list) -> list.sumOf { it.reps } },
            bestSetByExercise = byEx.mapValues { (_, list) -> list.maxOfOrNull { it.reps } ?: 0 }
        )
    }

    private fun computeStreakDays(logs: List<PracticeSessionLog>): Int {
        if (logs.isEmpty()) return 0
        val dayKeys = logs.map { dayKey(it.timestampMs) }.toSortedSet(compareByDescending { it })
        val today = dayKey(System.currentTimeMillis())
        val yesterday = dayKey(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(1))
        var cursor = when {
            dayKeys.contains(today) -> today
            dayKeys.contains(yesterday) -> yesterday
            else -> return 0
        }
        var streak = 0
        val cal = Calendar.getInstance()
        while (dayKeys.contains(cursor)) {
            streak++
            cal.timeInMillis = cursor
            cal.add(Calendar.DAY_OF_YEAR, -1)
            cursor = cal.timeInMillis
        }
        return streak
    }

    fun hasTrainedToday(): Boolean {
        val today = dayKey(System.currentTimeMillis())
        return _practiceLogs.value.any { dayKey(it.timestampMs) == today }
    }

    private fun dayKey(ts: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = ts
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun parseErrorMessage(raw: String, fallback: String): String {
        return try {
            JSONObject(raw).optString("error").ifBlank { fallback }
        } catch (_: Exception) {
            fallback
        }
    }

    companion object {
        private const val PREFS_NAME = "repduels_prefs"
        private const val KEY_SENSITIVITY = "sensitivity"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_DURATION = "preferred_duration"
        private const val KEY_PUSHUP_TYPE = "preferred_pushup_type"
        private const val KEY_EXERCISE_TYPE = "preferred_exercise_type"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_AI_COACH = "ai_coach_enabled"
        private const val KEY_NVIDIA_KEY = "nvidia_api_key"
        private const val KEY_REMINDERS_ENABLED = "reminders_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DIET_PREFERENCE = "diet_preference"
        private const val KEY_HAS_SEEN_WELCOME = "has_seen_welcome"
        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_USER_JSON = "user_json"
        private const val KEY_PRACTICE_LOGS = "practice_logs"
        private const val KEY_BODY_NAME = "body_name"
        private const val KEY_BODY_AGE = "body_age"
        private const val KEY_BODY_WEIGHT = "body_weight_kg"
        private const val KEY_BODY_HEIGHT = "body_height_cm"
        private const val KEY_BODY_GENDER = "body_gender"
        private const val KEY_WEIGHT_LOGS = "weight_logs"
        private const val KEY_DIET_PLAN = "saved_diet_plan"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }
}
