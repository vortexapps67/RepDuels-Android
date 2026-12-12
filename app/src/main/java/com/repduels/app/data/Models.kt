package com.repduels.app.data

enum class PushupState {
    UP,
    DESCENDING,
    BOTTOM,
    ASCENDING
}

data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val elo: Int = 1000,
    val wins: Int = 0,
    val losses: Int = 0,
    val totalReps: Int = 0,
    val bestSet: Int = 0,
    val streak: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class MatchParticipant(
    val uid: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val elo: Int = 1000,
    val reps: Int = 0,
    val ready: Boolean = false,
    val connected: Boolean = true
)

data class MatchRoom(
    val roomId: String = "",
    val code: String = "",
    val status: String = "waiting", // waiting, countdown, active, finished
    val durationSeconds: Int = 60,
    val createdAt: Long = System.currentTimeMillis(),
    val startedAt: Long? = null,
    val endedAt: Long? = null,
    val hostUid: String = "",
    val participants: Map<String, MatchParticipant> = emptyMap(),
    val winnerUid: String? = null
)

data class MatchResult(
    val matchId: String = "",
    val roomId: String = "",
    val playerUid: String = "",
    val opponentUid: String = "",
    val opponentName: String = "",
    val playerReps: Int = 0,
    val opponentReps: Int = 0,
    val won: Boolean = false,
    val eloDelta: Int = 0,
    val durationSeconds: Int = 60,
    val timestamp: Long = System.currentTimeMillis()
)

data class LeaderboardEntry(
    val uid: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val elo: Int = 1000,
    val wins: Int = 0,
    val losses: Int = 0,
    val totalReps: Int = 0,
    val rank: Int = 0
)

data class QueueEntry(
    val uid: String = "",
    val displayName: String = "",
    val elo: Int = 1000,
    val joinedAt: Long = System.currentTimeMillis(),
    val status: String = "searching", // searching, matched
    val matchedRoomId: String? = null
)
