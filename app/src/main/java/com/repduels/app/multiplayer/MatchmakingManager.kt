package com.repduels.app.multiplayer

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.MatchParticipant
import com.repduels.app.data.MatchRoom
import com.repduels.app.data.QueueEntry
import com.repduels.app.data.UserProfile
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

sealed class MatchmakingState {
    data object Idle : MatchmakingState()
    data object Searching : MatchmakingState()
    data class Matched(val roomId: String) : MatchmakingState()
    data class Error(val message: String) : MatchmakingState()
}

class MatchmakingManager {

    private val db = FirebaseRepository.database
    private val queueRef = db.getReference("matchmaking/queue")
    private val duelsRef = db.getReference("duels")

    fun joinQueueAndObserveMatch(profile: UserProfile): Flow<MatchmakingState> = callbackFlow {
        val uid = profile.uid
        val myQueueRef = queueRef.child(uid)

        val entry = QueueEntry(
            uid = uid,
            displayName = profile.displayName.ifBlank { "Athlete" },
            elo = profile.elo,
            joinedAt = System.currentTimeMillis(),
            status = "searching",
            matchedRoomId = null
        )

        try {
            myQueueRef.onDisconnect().removeValue().await()
            myQueueRef.setValue(entry).await()
            trySend(MatchmakingState.Searching)
        } catch (t: Throwable) {
            trySend(MatchmakingState.Error(t.message ?: "Failed to join matchmaking queue"))
            close(t)
            return@callbackFlow
        }

        val myListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val current = snapshot.getValue(QueueEntry::class.java) ?: return
                if (current.status == "matched" && !current.matchedRoomId.isNullOrBlank()) {
                    trySend(MatchmakingState.Matched(current.matchedRoomId))
                }
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(MatchmakingState.Error(error.message))
            }
        }
        myQueueRef.addValueEventListener(myListener)

        val queueListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val candidates = snapshot.children.mapNotNull { it.getValue(QueueEntry::class.java) }
                val opponent = candidates.firstOrNull {
                    it.uid != uid && it.status == "searching"
                } ?: return

                // Deterministic tie-breaker so only one client initiates the pairing transaction
                if (uid < opponent.uid) {
                    attemptPair(profile, opponent)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(MatchmakingState.Error(error.message))
            }
        }
        queueRef.addValueEventListener(queueListener)

        awaitClose {
            myQueueRef.removeEventListener(myListener)
            queueRef.removeEventListener(queueListener)
            myQueueRef.removeValue()
        }
    }

    private fun attemptPair(me: UserProfile, opponent: QueueEntry) {
        val roomId = UUID.randomUUID().toString().take(8).uppercase()
        queueRef.runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result {
                val myNode = currentData.child(me.uid)
                val oppNode = currentData.child(opponent.uid)

                val myEntry = myNode.getValue(QueueEntry::class.java)
                val oppEntry = oppNode.getValue(QueueEntry::class.java)

                if (myEntry == null || oppEntry == null) {
                    return Transaction.abort()
                }
                if (myEntry.status != "searching" || oppEntry.status != "searching") {
                    return Transaction.abort()
                }

                myNode.child("status").value = "matched"
                myNode.child("matchedRoomId").value = roomId
                oppNode.child("status").value = "matched"
                oppNode.child("matchedRoomId").value = roomId

                return Transaction.success(currentData)
            }

            override fun onComplete(
                error: DatabaseError?,
                committed: Boolean,
                currentData: DataSnapshot?
            ) {
                if (error != null || !committed) return

                val room = MatchRoom(
                    roomId = roomId,
                    code = roomId,
                    status = "countdown",
                    durationSeconds = 60,
                    createdAt = System.currentTimeMillis(),
                    startedAt = System.currentTimeMillis() + 5_000L,
                    hostUid = me.uid,
                    participants = mapOf(
                        me.uid to MatchParticipant(
                            uid = me.uid,
                            displayName = me.displayName.ifBlank { "Athlete" },
                            photoUrl = me.photoUrl,
                            elo = me.elo,
                            reps = 0,
                            ready = true,
                            connected = true
                        ),
                        opponent.uid to MatchParticipant(
                            uid = opponent.uid,
                            displayName = opponent.displayName.ifBlank { "Opponent" },
                            elo = opponent.elo,
                            reps = 0,
                            ready = true,
                            connected = true
                        )
                    )
                )
                duelsRef.child(roomId).setValue(room)
            }
        })
    }

    suspend fun leaveQueue(uid: String) {
        runCatching {
            queueRef.child(uid).removeValue().await()
        }
    }
}
