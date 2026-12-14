package com.repduels.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class AppPreferences(
    val isDarkTheme: Boolean = false,
    val onlineMode: Boolean = true,
    val targetReps: Int = 50,
    val fpsCap: Int = 60,
    val depthGateAngle: Float = 90f,
    val autoClipHighlights: Boolean = true,
    val autoSync: Boolean = true,
    val lowBandwidthHud: Boolean = false,
    val hapticRepTick: Boolean = true,
    val rejectionAlertTone: Boolean = true,
    val countdownVoice: Boolean = true,
    val xp: Int = 0,
    val claimedQuestIds: Set<String> = emptySet()
)

object PreferencesRepository {

    private const val PREFS_NAME = "repduels_prefs"
    private const val KEY_DARK_THEME = "dark_theme"
    private const val KEY_ONLINE_MODE = "online_mode"
    private const val KEY_TARGET_REPS = "target_reps"
    private const val KEY_FPS_CAP = "fps_cap"
    private const val KEY_DEPTH_GATE_ANGLE = "depth_gate_angle"
    private const val KEY_AUTO_CLIP_HIGHLIGHTS = "auto_clip_highlights"
    private const val KEY_AUTO_SYNC = "auto_sync"
    private const val KEY_LOW_BANDWIDTH_HUD = "low_bandwidth_hud"
    private const val KEY_HAPTIC_REP_TICK = "haptic_rep_tick"
    private const val KEY_REJECTION_ALERT_TONE = "rejection_alert_tone"
    private const val KEY_COUNTDOWN_VOICE = "countdown_voice"
    private const val KEY_XP = "xp"
    private const val KEY_CLAIMED_QUEST_IDS = "claimed_quest_ids"
    private const val KEY_LOCAL_MATCHES = "local_matches_json"
    private const val KEY_LOCAL_WORKOUTS = "local_workouts_json"

    private const val MAX_LOCAL_HISTORY = 100
    private val TARGET_REP_PRESETS = listOf(30, 50, 75)

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _preferences = MutableStateFlow(AppPreferences())
    val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    private val memoryMatches = mutableListOf<MatchResult>()
    private val memoryWorkouts = mutableListOf<WorkoutSession>()
    private val lock = Any()

    fun initialize(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        synchronized(lock) {
            val claimed = sp.getStringSet(KEY_CLAIMED_QUEST_IDS, emptySet())?.toSet() ?: emptySet()
            _preferences.value = AppPreferences(
                isDarkTheme = sp.getBoolean(KEY_DARK_THEME, false),
                onlineMode = sp.getBoolean(KEY_ONLINE_MODE, true),
                targetReps = sp.getInt(KEY_TARGET_REPS, 50),
                fpsCap = sp.getInt(KEY_FPS_CAP, 60),
                depthGateAngle = sp.getFloat(KEY_DEPTH_GATE_ANGLE, 90f),
                autoClipHighlights = sp.getBoolean(KEY_AUTO_CLIP_HIGHLIGHTS, true),
                autoSync = sp.getBoolean(KEY_AUTO_SYNC, true),
                lowBandwidthHud = sp.getBoolean(KEY_LOW_BANDWIDTH_HUD, false),
                hapticRepTick = sp.getBoolean(KEY_HAPTIC_REP_TICK, true),
                rejectionAlertTone = sp.getBoolean(KEY_REJECTION_ALERT_TONE, true),
                countdownVoice = sp.getBoolean(KEY_COUNTDOWN_VOICE, true),
                xp = sp.getInt(KEY_XP, 0),
                claimedQuestIds = claimed
            )
            memoryMatches.clear()
            memoryMatches.addAll(decodeMatches(sp.getString(KEY_LOCAL_MATCHES, null)))
            memoryWorkouts.clear()
            memoryWorkouts.addAll(decodeWorkouts(sp.getString(KEY_LOCAL_WORKOUTS, null)))
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        update { copy(isDarkTheme = enabled) }
        prefs?.edit()?.putBoolean(KEY_DARK_THEME, enabled)?.apply()
    }

    fun setOnlineMode(enabled: Boolean) {
        update { copy(onlineMode = enabled) }
        prefs?.edit()?.putBoolean(KEY_ONLINE_MODE, enabled)?.apply()
    }

    fun cycleTargetReps() {
        val current = _preferences.value.targetReps
        val idx = TARGET_REP_PRESETS.indexOf(current)
        val next = if (idx >= 0) {
            TARGET_REP_PRESETS[(idx + 1) % TARGET_REP_PRESETS.size]
        } else {
            50
        }
        setTargetReps(next)
    }

    fun setTargetReps(reps: Int) {
        val sanitized = reps.coerceIn(5, 500)
        update { copy(targetReps = sanitized) }
        prefs?.edit()?.putInt(KEY_TARGET_REPS, sanitized)?.apply()
    }

    fun toggleFpsCap() {
        val next = if (_preferences.value.fpsCap <= 30) 60 else 30
        update { copy(fpsCap = next) }
        prefs?.edit()?.putInt(KEY_FPS_CAP, next)?.apply()
    }

    fun toggleDepthGate() {
        val next = if (_preferences.value.depthGateAngle <= 86f) 90f else 85f
        update { copy(depthGateAngle = next) }
        prefs?.edit()?.putFloat(KEY_DEPTH_GATE_ANGLE, next)?.apply()
    }

    fun setAutoClipHighlights(enabled: Boolean) {
        update { copy(autoClipHighlights = enabled) }
        prefs?.edit()?.putBoolean(KEY_AUTO_CLIP_HIGHLIGHTS, enabled)?.apply()
    }

    fun setAutoSync(enabled: Boolean) {
        update { copy(autoSync = enabled) }
        prefs?.edit()?.putBoolean(KEY_AUTO_SYNC, enabled)?.apply()
    }

    fun setLowBandwidthHud(enabled: Boolean) {
        update { copy(lowBandwidthHud = enabled) }
        prefs?.edit()?.putBoolean(KEY_LOW_BANDWIDTH_HUD, enabled)?.apply()
    }

    fun setHapticRepTick(enabled: Boolean) {
        update { copy(hapticRepTick = enabled) }
        prefs?.edit()?.putBoolean(KEY_HAPTIC_REP_TICK, enabled)?.apply()
    }

    fun setRejectionAlertTone(enabled: Boolean) {
        update { copy(rejectionAlertTone = enabled) }
        prefs?.edit()?.putBoolean(KEY_REJECTION_ALERT_TONE, enabled)?.apply()
    }

    fun setCountdownVoice(enabled: Boolean) {
        update { copy(countdownVoice = enabled) }
        prefs?.edit()?.putBoolean(KEY_COUNTDOWN_VOICE, enabled)?.apply()
    }

    fun claimQuest(questId: String, xpReward: Int) {
        if (questId.isBlank()) return
        synchronized(lock) {
            val current = _preferences.value
            if (questId in current.claimedQuestIds) return
            val updatedIds = current.claimedQuestIds + questId
            val updatedXp = current.xp + xpReward.coerceAtLeast(0)
            _preferences.value = current.copy(
                xp = updatedXp,
                claimedQuestIds = updatedIds
            )
            prefs?.edit()
                ?.putInt(KEY_XP, updatedXp)
                ?.putStringSet(KEY_CLAIMED_QUEST_IDS, updatedIds)
                ?.apply()
        }
    }

    fun saveLocalMatch(match: MatchResult) {
        synchronized(lock) {
            val key = match.roomId.ifBlank { match.matchId }
            if (key.isNotBlank()) {
                memoryMatches.removeAll { it.roomId == key || (it.matchId.isNotBlank() && it.matchId == key) }
            }
            memoryMatches.add(0, match)
            if (memoryMatches.size > MAX_LOCAL_HISTORY) {
                memoryMatches.subList(MAX_LOCAL_HISTORY, memoryMatches.size).clear()
            }
            prefs?.edit()?.putString(KEY_LOCAL_MATCHES, encodeMatches(memoryMatches))?.apply()
        }
    }

    fun getLocalMatches(): List<MatchResult> = synchronized(lock) {
        memoryMatches.toList()
    }

    fun saveLocalWorkout(session: WorkoutSession) {
        synchronized(lock) {
            if (session.id.isNotBlank()) {
                memoryWorkouts.removeAll { it.id == session.id }
            }
            memoryWorkouts.add(0, session)
            if (memoryWorkouts.size > MAX_LOCAL_HISTORY) {
                memoryWorkouts.subList(MAX_LOCAL_HISTORY, memoryWorkouts.size).clear()
            }
            prefs?.edit()?.putString(KEY_LOCAL_WORKOUTS, encodeWorkouts(memoryWorkouts))?.apply()
        }
    }

    fun getLocalWorkouts(): List<WorkoutSession> = synchronized(lock) {
        memoryWorkouts.toList()
    }

    fun getUnsyncedWorkouts(): List<WorkoutSession> = synchronized(lock) {
        memoryWorkouts.filter { !it.synced }
    }

    fun markWorkoutsSynced(ids: List<String>) {
        if (ids.isEmpty()) return
        val idSet = ids.toSet()
        synchronized(lock) {
            for (i in memoryWorkouts.indices) {
                if (memoryWorkouts[i].id in idSet) {
                    memoryWorkouts[i] = memoryWorkouts[i].copy(synced = true)
                }
            }
            prefs?.edit()?.putString(KEY_LOCAL_WORKOUTS, encodeWorkouts(memoryWorkouts))?.apply()
        }
    }

    internal fun resetForTesting() {
        synchronized(lock) {
            prefs = null
            _preferences.value = AppPreferences()
            memoryMatches.clear()
            memoryWorkouts.clear()
        }
    }

    private inline fun update(transform: AppPreferences.() -> AppPreferences) {
        synchronized(lock) {
            _preferences.value = _preferences.value.transform()
        }
    }

    private fun encodeMatches(list: List<MatchResult>): String {
        val arr = JSONArray()
        for (m in list) {
            arr.put(
                JSONObject().apply {
                    put("matchId", m.matchId)
                    put("roomId", m.roomId)
                    put("exercise", m.exercise)
                    put("mode", m.mode)
                    put("playerUid", m.playerUid)
                    put("opponentUid", m.opponentUid)
                    put("opponentName", m.opponentName)
                    put("playerReps", m.playerReps)
                    put("opponentReps", m.opponentReps)
                    put("won", m.won)
                    put("isDraw", m.isDraw)
                    put("eloDelta", m.eloDelta)
                    put("durationSeconds", m.durationSeconds)
                    put("formScore", m.formScore)
                    put("avgElbowAngle", m.avgElbowAngle.toDouble())
                    put("lockoutPercent", m.lockoutPercent)
                    put("rejectedReps", m.rejectedReps)
                    put("peakPaceRpm", m.peakPaceRpm)
                    put("timestamp", m.timestamp)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeMatches(raw: String?): List<MatchResult> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        MatchResult(
                            matchId = o.optString("matchId", ""),
                            roomId = o.optString("roomId", ""),
                            exercise = o.optString("exercise", "pushups"),
                            mode = o.optString("mode", "ranked"),
                            playerUid = o.optString("playerUid", ""),
                            opponentUid = o.optString("opponentUid", ""),
                            opponentName = o.optString("opponentName", ""),
                            playerReps = o.optInt("playerReps", 0),
                            opponentReps = o.optInt("opponentReps", 0),
                            won = o.optBoolean("won", false),
                            isDraw = o.optBoolean("isDraw", false),
                            eloDelta = o.optInt("eloDelta", 0),
                            durationSeconds = o.optInt("durationSeconds", 90),
                            formScore = o.optInt("formScore", 100),
                            avgElbowAngle = o.optDouble("avgElbowAngle", 90.0).toFloat(),
                            lockoutPercent = o.optInt("lockoutPercent", 100),
                            rejectedReps = o.optInt("rejectedReps", 0),
                            peakPaceRpm = o.optInt("peakPaceRpm", 0),
                            timestamp = o.optLong("timestamp", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeWorkouts(list: List<WorkoutSession>): String {
        val arr = JSONArray()
        for (w in list) {
            arr.put(
                JSONObject().apply {
                    put("id", w.id)
                    put("uid", w.uid)
                    put("exercise", w.exercise)
                    put("reps", w.reps)
                    put("avgFormScore", w.avgFormScore)
                    put("durationSeconds", w.durationSeconds)
                    put("aiVerdict", w.aiVerdict)
                    put("avgElbowAngle", w.avgElbowAngle.toDouble())
                    put("rejectedReps", w.rejectedReps)
                    put("synced", w.synced)
                    put("createdAt", w.createdAt)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeWorkouts(raw: String?): List<WorkoutSession> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        WorkoutSession(
                            id = o.optString("id", ""),
                            uid = o.optString("uid", ""),
                            exercise = o.optString("exercise", "pushups"),
                            reps = o.optInt("reps", 0),
                            avgFormScore = o.optInt("avgFormScore", 100),
                            durationSeconds = o.optInt("durationSeconds", 90),
                            aiVerdict = o.optString("aiVerdict", ""),
                            avgElbowAngle = o.optDouble("avgElbowAngle", 90.0).toFloat(),
                            rejectedReps = o.optInt("rejectedReps", 0),
                            synced = o.optBoolean("synced", true),
                            createdAt = o.optLong("createdAt", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
