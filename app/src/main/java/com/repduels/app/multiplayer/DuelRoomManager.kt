package com.repduels.app.multiplayer

import android.os.SystemClock
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.MatchResult
import com.repduels.app.data.MatchRoom
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

class DuelRoomManager(private val roomId: String, private val uid: String) {

    companion object {
        private const val MIN_REP_DELTA_MS = 350L
    }

    private val db = FirebaseRepository.database
    private val roomRef = db.getReference("duels").child(roomId)
    private val participantRef = roomRef.child("participants").child(uid)
    private val serverOffsetRef = db.getReference(".info/serverTimeOffset")

    private var serverTimeOffsetMs: Long = 0L
    private var lastSyncedRep: Int = 0
    private var lastSyncElapsedMs: Long = 0L

    private var offsetListener: ValueEventListener? = null

    fun startServerTimeSync() {
        if (offsetListener != null) return
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                serverTimeOffsetMs = snapshot.getValue(Long::class.java) ?: 0L
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        offsetListener = listener
        serverOffsetRef.addValueEventListener(listener)
    }

    fun estimatedServerTimeMs(): Long = System.currentTimeMillis() + serverTimeOffsetMs

    fun computeCountdownRemainingSeconds(room: MatchRoom): Int {
        val startedAt = room.startedAt ?: return 5
        val diffMs = startedAt - estimatedServerTimeMs()
        return (diffMs / 1000.0).coerceIn(0.0, 5.0).roundToInt()
    }

    fun computeMatchRemainingSeconds(room: MatchRoom): Int {
        val startedAt = room.startedAt ?: return room.durationSeconds
        val endMs = startedAt + room.durationSeconds * 1000L
        val diffMs = endMs - estimatedServerTimeMs()
        return (diffMs / 1000.0).coerceIn(0.0, room.durationSeconds.toDouble()).roundToInt()
    }

    fun observeRoom(): Flow<MatchRoom?> = callbackFlow {
        participantRef.child("connected").onDisconnect().setValue(false)
        participantRef.child("connected").setValue(true)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(MatchRoom::class.java))
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        roomRef.addValueEventListener(listener)

        awaitClose {
            roomRef.removeEventListener(listener)
            participantRef.child("connected").setValue(false)
        }
    }

    fun syncRepCount(newRepCount: Int) {
        if (newRepCount <= lastSyncedRep) return
        val now = SystemClock.elapsedRealtime()
        if (lastSyncElapsedMs > 0L && (now - lastSyncElapsedMs) < MIN_REP_DELTA_MS) {
            return // Anti-cheat velocity check: ignore impossibly fast rep increments
        }
        lastSyncedRep = newRepCount
        lastSyncElapsedMs = now
        participantRef.child("reps").setValue(newRepCount)
    }

    suspend fun setRoomStatus(status: String) {
        roomRef.child("status").setValue(status).await()
    }

    suspend fun completeDuelAndPersist(room: MatchRoom): MatchResult? {
        val me = room.participants[uid] ?: return null
        val opponent = room.participants.values.firstOrNull { it.uid != uid } ?: return null

        val won = me.reps > opponent.reps
        val eloDelta = when {
            me.reps == opponent.reps -> 0
            won -> 24
            else -> -16
        }

        val winnerUid = when {
            me.reps > opponent.reps -> me.uid
            opponent.reps > me.reps -> opponent.uid
            else -> null
        }

        roomRef.child("status").setValue("finished").await()
        roomRef.child("endedAt").setValue(estimatedServerTimeMs()).await()
        if (winnerUid != null) {
            roomRef.child("winnerUid").setValue(winnerUid).await()
        }

        val result = MatchResult(
            roomId = room.roomId,
            playerUid = me.uid,
            opponentUid = opponent.uid,
            opponentName = opponent.displayName,
            playerReps = me.reps,
            opponentReps = opponent.reps,
            won = won,
            eloDelta = eloDelta,
            durationSeconds = room.durationSeconds,
            timestamp = System.currentTimeMillis()
        )
        FirebaseRepository.recordMatchResult(result)
        return result
    }

    fun stop() {
        offsetListener?.let { serverOffsetRef.removeEventListener(it) }
        offsetListener = null
    }
}
