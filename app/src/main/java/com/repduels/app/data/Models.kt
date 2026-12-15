package com.repduels.app.data

import com.google.firebase.database.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import java.util.UUID

enum class ExerciseType(val label: String, val shortLabel: String) {
    PUSH_UPS("Push-Ups", "Push-Ups"),
    KNEE_PUSH_UPS("Knee Push-Ups", "Knee Push"),
    SQUATS("Squats", "Squats"),
    LUNGES("Lunges", "Lunges"),
    JUMPING_JACKS("Jumping Jacks", "Jacks");

    companion object {
        fun fromName(value: String?): ExerciseType {
            if (value.isNullOrBlank()) return PUSH_UPS
            val normalized = value.trim().uppercase().replace("-", "_").replace(" ", "_")
            return entries.firstOrNull {
                it.name == normalized ||
                    it.label.uppercase().replace("-", "_").replace(" ", "_") == normalized
            } ?: when (normalized) {
                "PUSHUPS", "PUSHUP", "PUSH_UP" -> PUSH_UPS
                "KNEE_PUSHUPS", "KNEE_PUSHUP" -> KNEE_PUSH_UPS
                "SQUAT" -> SQUATS
                "LUNGE" -> LUNGES
                "JUMPING_JACK", "JACKS" -> JUMPING_JACKS
                else -> PUSH_UPS
            }
        }
    }
}

enum class PushupState {
    UP,
    DESCENDING,
    BOTTOM,
    ASCENDING
}

enum class DuelMode(
    val id: String,
    val title: String,
    val subtitle: String,
    val durationSeconds: Int,
    val durationLabel: String
) {
    RANKED(
        id = "ranked",
        title = "Ranked Duel",
        subtitle = "90s 1v1 pushup battle. ELO rating on the line.",
        durationSeconds = 90,
        durationLabel = "90s • ELO"
    ),
    CASUAL(
        id = "casual",
        title = "Casual Spar",
        subtitle = "60s unrated match. Warm up or test your form.",
        durationSeconds = 60,
        durationLabel = "60s • Unrated"
    ),
    BLITZ(
        id = "blitz",
        title = "Blitz Sprint",
        subtitle = "30s all-out rep sprint. Pure speed and endurance.",
        durationSeconds = 30,
        durationLabel = "30s • Sprint"
    );

    companion object {
        fun fromId(id: String?): DuelMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: RANKED
    }
}

@IgnoreExtraProperties
data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    @get:PropertyName("photoURL")
    @set:PropertyName("photoURL")
    var photoURL: String = "",
    val country: String = "Global",
    val elo: Int = 1000,
    val wins: Int = 0,
    val losses: Int = 0,
    val draws: Int = 0,
    val totalReps: Int = 0,
    val bestSet: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val xp: Int = 0,
    val rankTitle: String = "Silver",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun resolvedPhotoUrl(): String = photoURL.ifBlank { photoUrl }
}

@IgnoreExtraProperties
data class DuelParticipant(
    val uid: String = "",
    val displayName: String = "",
    val username: String = "",
    val photoUrl: String = "",
    @get:PropertyName("photoURL")
    @set:PropertyName("photoURL")
    var photoURL: String = "",
    val country: String = "Global",
    val elo: Int = 1000,
    val reps: Int = 0,
    val formScore: Int = 100,
    val ready: Boolean = false,
    val connected: Boolean = true,
    val lastUpdate: Long = System.currentTimeMillis()
) {
    fun resolvedName(): String = displayName.ifBlank { username }.ifBlank { "Athlete" }
    fun resolvedPhotoUrl(): String = photoURL.ifBlank { photoUrl }
}

typealias MatchParticipant = DuelParticipant

@IgnoreExtraProperties
data class DuelRoom(
    val roomId: String = "",
    val id: String = "",
    val code: String = "",
    val exercise: String = "pushups",
    val mode: String = "ranked",
    val status: String = "waiting", // waiting, countdown, active, finished
    val durationSeconds: Int = 0,
    val duration: Int = 0,
    val targetReps: Int = 50,
    val createdAt: Long = System.currentTimeMillis(),
    val startedAt: Long? = null,
    val startTime: Long? = null,
    val endedAt: Long? = null,
    val hostUid: String = "",
    val participants: Map<String, DuelParticipant> = emptyMap(),
    val winnerUid: String? = null,
    val exerciseType: String = ExerciseType.PUSH_UPS.name
) {
    fun resolvedRoomId(): String = roomId.ifBlank { id }
    fun resolvedDurationSeconds(): Int = when {
        durationSeconds > 0 -> durationSeconds
        duration > 0 -> duration
        else -> DuelMode.fromId(mode).durationSeconds
    }
    fun resolvedStartTimeMs(): Long? = startTime ?: startedAt
}

typealias MatchRoom = DuelRoom

@IgnoreExtraProperties
data class MatchResult(
    val matchId: String = "",
    val roomId: String = "",
    val exercise: String = "pushups",
    val mode: String = "ranked",
    val playerUid: String = "",
    val opponentUid: String = "",
    val opponentName: String = "",
    val playerReps: Int = 0,
    val opponentReps: Int = 0,
    val won: Boolean = false,
    val isDraw: Boolean = false,
    val eloDelta: Int = 0,
    val durationSeconds: Int = 90,
    val formScore: Int = 100,
    val avgElbowAngle: Float = 90f,
    val lockoutPercent: Int = 100,
    val rejectedReps: Int = 0,
    val peakPaceRpm: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@IgnoreExtraProperties
data class WorkoutSession(
    val id: String = "",
    val uid: String = "",
    val exercise: String = "pushups",
    val reps: Int = 0,
    val avgFormScore: Int = 100,
    val durationSeconds: Int = 90,
    val aiVerdict: String = "",
    val avgElbowAngle: Float = 90f,
    val rejectedReps: Int = 0,
    val synced: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@IgnoreExtraProperties
data class LeaderboardEntry(
    val uid: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    @get:PropertyName("photoURL")
    @set:PropertyName("photoURL")
    var photoURL: String = "",
    val country: String = "Global",
    val elo: Int = 1000,
    val wins: Int = 0,
    val losses: Int = 0,
    val draws: Int = 0,
    val totalReps: Int = 0,
    val rankTitle: String = "Silver",
    val rank: Int = 0
) {
    fun resolvedPhotoUrl(): String = photoURL.ifBlank { photoUrl }
}

@IgnoreExtraProperties
data class QueueEntry(
    val uid: String = "",
    val displayName: String = "",
    val elo: Int = 1000,
    val exercise: String = "pushups",
    val mode: String = "ranked",
    val country: String = "Global",
    val joinedAt: Long = System.currentTimeMillis(),
    val status: String = "searching", // searching, matched
    val matchedRoomId: String? = null,
    val exerciseType: String = ExerciseType.PUSH_UPS.name
)

data class CoachFeedback(
    val exerciseRecognized: String = "Push-Up",
    val formVerdict: String = "",
    val coachingTips: List<String> = emptyList()
)

data class CoachChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String = "user", // "user" or "assistant"
    val content: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class QuestItem(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val progress: Int = 0,
    val target: Int = 1,
    val xpReward: Int = 100,
    val claimed: Boolean = false
) {
    val isCompleted: Boolean get() = progress >= target
}

