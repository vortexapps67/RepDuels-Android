package com.repduels.app.multiplayer

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import com.repduels.app.data.DuelMode
import com.repduels.app.data.DuelParticipant
import com.repduels.app.data.DuelRoom
import com.repduels.app.data.FirebaseRepository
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
    data class Matched(
        val roomId: String,
        val opponentName: String = "",
        val opponentElo: Int = 1000
    ) : MatchmakingState()
    data class Error(val message: String) : MatchmakingState()
}

class MatchmakingManager {

    private val databaseOrNull: FirebaseDatabase?
        get() = FirebaseRepository.databaseOrNull

    fun joinQueueAndObserveMatch(
        profile: UserProfile,
        mode: DuelMode = DuelMode.RANKED,
        exercise: String = "pushups"
    ): Flow<MatchmakingState> = callbackFlow {
        val db = databaseOrNull
        if (db == null || !FirebaseRepository.isConfigured) {
            trySend(MatchmakingState.Error("Firebase is not configured — switch to Offline Solo/Ghost mode."))
            close()
            return@callbackFlow
        }

        val uid = profile.uid
        if (uid.isBlank()) {
            trySend(MatchmakingState.Error("Sign in before entering online matchmaking."))
            close()
            return@callbackFlow
        }

        val queueRef = db.getReference("matchmaking/queue")
        val matchedRef = db.getReference("matchmaking/matched")
        val myQueueRef = queueRef.child(uid)
        val myMatchedRef = matchedRef.child(uid)

        val entry = QueueEntry(
            uid = uid,
            displayName = profile.displayName.ifBlank { "Athlete" },
            elo = profile.elo,
            exercise = exercise,
            mode = mode.id,
            country = profile.country.ifBlank { "Global" },
            joinedAt = System.currentTimeMillis(),
            status = "searching",
            matchedRoomId = null
        )

        try {
            runCatching { myMatchedRef.removeValue().await() }
            myQueueRef.onDisconnect().removeValue().await()
            myQueueRef.setValue(entry).await()
            trySend(MatchmakingState.Searching)
        } catch (t: Throwable) {
            trySend(MatchmakingState.Error(t.message ?: "Failed to join matchmaking queue"))
            close()
            return@callbackFlow
        }

        var deliveredMatch = false

        val matchedListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists() || deliveredMatch) return
                val roomId = snapshot.child("roomId").getValue(String::class.java) ?: return
                val oppName = snapshot.child("opponentName").getValue(String::class.java).orEmpty()
                deliveredMatch = true
                runCatching { myMatchedRef.removeValue() }
                trySend(MatchmakingState.Matched(roomId = roomId, opponentName = oppName))
            }

            override fun onCancelled(error: DatabaseError) {
                if (!deliveredMatch) {
                    trySend(MatchmakingState.Error(error.message))
                }
            }
        }
        myMatchedRef.addValueEventListener(matchedListener)

        val myQueueListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (deliveredMatch) return
                val current = snapshot.getValue(QueueEntry::class.java) ?: return
                if (current.status == "matched" && !current.matchedRoomId.isNullOrBlank()) {
                    deliveredMatch = true
                    trySend(MatchmakingState.Matched(roomId = current.matchedRoomId))
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        myQueueRef.addValueEventListener(myQueueListener)

        val queueListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (deliveredMatch) return
                val candidates = snapshot.children
                    .mapNotNull { it.getValue(QueueEntry::class.java) }
                    .filter { c ->
                        c.uid.isNotBlank() &&
                            c.uid != uid &&
                            (c.status.isBlank() || c.status == "searching") &&
                            (c.mode.isBlank() || c.mode == mode.id) &&
                            (c.exercise.isBlank() || c.exercise == exercise)
                    }
                    .sortedWith(
                        compareBy<QueueEntry> { kotlin.math.abs(it.elo - profile.elo) }
                            .thenBy { it.joinedAt }
                    )

                val opponent = candidates.firstOrNull() ?: return
                if (uid < opponent.uid || (System.currentTimeMillis() - opponent.joinedAt) > 2_500L) {
                    attemptPair(db, profile, opponent, mode, exercise)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                if (!deliveredMatch) {
                    trySend(MatchmakingState.Error(error.message))
                }
            }
        }
        queueRef.addValueEventListener(queueListener)

        awaitClose {
            myMatchedRef.removeEventListener(matchedListener)
            myQueueRef.removeEventListener(myQueueListener)
            queueRef.removeEventListener(queueListener)
            runCatching {
                myQueueRef.onDisconnect().cancel()
                myQueueRef.removeValue()
            }
        }
    }

    private fun attemptPair(
        db: FirebaseDatabase,
        me: UserProfile,
        opponent: QueueEntry,
        mode: DuelMode,
        exercise: String
    ) {
        val queueRef = db.getReference("matchmaking/queue")
        val matchedRef = db.getReference("matchmaking/matched")
        val duelsRef = db.getReference("duels")
        val roomId = UUID.randomUUID().toString().replace("-", "").take(10).uppercase()

        queueRef.runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result {
                val myNode = currentData.child(me.uid)
                val oppNode = currentData.child(opponent.uid)

                val myEntry = myNode.getValue(QueueEntry::class.java)
                val oppEntry = oppNode.getValue(QueueEntry::class.java)

                if (myEntry == null || oppEntry == null) {
                    return Transaction.abort()
                }
                if (myEntry.status == "matched" || oppEntry.status == "matched") {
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

                val now = System.currentTimeMillis()
                val myName = me.displayName.ifBlank { "Athlete" }
                val oppName = opponent.displayName.ifBlank { "Opponent" }
                val myPhoto = me.resolvedPhotoUrl()

                val room = DuelRoom(
                    roomId = roomId,
                    id = roomId,
                    code = "RD-${roomId.take(4)}",
                    exercise = exercise,
                    mode = mode.id,
                    status = "waiting",
                    durationSeconds = mode.durationSeconds,
                    duration = mode.durationSeconds,
                    createdAt = now,
                    hostUid = me.uid,
                    participants = mapOf(
                        me.uid to DuelParticipant(
                            uid = me.uid,
                            displayName = myName,
                            username = myName,
                            photoUrl = myPhoto,
                            photoURL = myPhoto,
                            country = me.country.ifBlank { "Global" },
                            elo = me.elo,
                            reps = 0,
                            formScore = 100,
                            ready = false,
                            connected = true,
                            lastUpdate = now
                        ),
                        opponent.uid to DuelParticipant(
                            uid = opponent.uid,
                            displayName = oppName,
                            username = oppName,
                            country = opponent.country.ifBlank { "Global" },
                            elo = opponent.elo,
                            reps = 0,
                            formScore = 100,
                            ready = false,
                            connected = true,
                            lastUpdate = now
                        )
                    )
                )

                duelsRef.child(roomId).setValue(room).addOnSuccessListener {
                    val payloadForSelf = mapOf(
                        "roomId" to roomId,
                        "exercise" to exercise,
                        "mode" to mode.id,
                        "opponentUid" to opponent.uid,
                        "opponentName" to oppName,
                        "createdAt" to now
                    )
                    val payloadForOpp = mapOf(
                        "roomId" to roomId,
                        "exercise" to exercise,
                        "mode" to mode.id,
                        "opponentUid" to me.uid,
                        "opponentName" to myName,
                        "createdAt" to now
                    )
                    matchedRef.child(me.uid).setValue(payloadForSelf)
                    matchedRef.child(opponent.uid).setValue(payloadForOpp)
                }
            }
        })
    }

    suspend fun createPrivateRoom(
        host: UserProfile,
        mode: DuelMode = DuelMode.RANKED,
        targetReps: Int = 50
    ): Result<DuelRoom> {
        val db = databaseOrNull
            ?: return Result.failure(IllegalStateException("Firebase RTDB is not configured"))
        if (host.uid.isBlank()) {
            return Result.failure(IllegalArgumentException("Host UID is required"))
        }

        return runCatching {
            val suffix = generateInviteSuffix()
            val code = "RD-$suffix"
            val roomId = "INV_${suffix}_${System.currentTimeMillis() % 10_000}"
            val now = System.currentTimeMillis()
            val hostName = host.displayName.ifBlank { "Athlete" }
            val hostPhoto = host.resolvedPhotoUrl()

            val room = DuelRoom(
                roomId = roomId,
                id = roomId,
                code = code,
                exercise = "pushups",
                mode = mode.id,
                status = "waiting",
                durationSeconds = mode.durationSeconds,
                duration = mode.durationSeconds,
                targetReps = targetReps,
                createdAt = now,
                hostUid = host.uid,
                participants = mapOf(
                    host.uid to DuelParticipant(
                        uid = host.uid,
                        displayName = hostName,
                        username = hostName,
                        photoUrl = hostPhoto,
                        photoURL = hostPhoto,
                        country = host.country.ifBlank { "Global" },
                        elo = host.elo,
                        reps = 0,
                        formScore = 100,
                        ready = false,
                        connected = true,
                        lastUpdate = now
                    )
                )
            )

            db.getReference("duels").child(roomId).setValue(room).await()
            db.getReference("duels/codes").child(code).setValue(roomId).await()
            db.getReference("duels/codes").child(suffix).setValue(roomId).await()
            room
        }
    }

    suspend fun joinRoomByCode(code: String, joiner: UserProfile): Result<String> {
        val db = databaseOrNull
            ?: return Result.failure(IllegalStateException("Firebase RTDB is not configured"))
        if (joiner.uid.isBlank()) {
            return Result.failure(IllegalArgumentException("Sign in before joining a duel room"))
        }
        val normalized = code.trim().uppercase()
        if (normalized.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a valid duel code"))
        }

        return runCatching {
            val codesRef = db.getReference("duels/codes")
            val candidates = listOf(
                normalized,
                if (normalized.startsWith("RD-")) normalized.removePrefix("RD-") else "RD-$normalized"
            ).distinct()

            var resolvedRoomId: String? = null
            for (candidate in candidates) {
                val snap = codesRef.child(candidate).get().await()
                val found = snap.getValue(String::class.java)
                if (!found.isNullOrBlank()) {
                    resolvedRoomId = found
                    break
                }
            }

            val roomId = resolvedRoomId ?: error("No duel found for code $normalized")
            val roomRef = db.getReference("duels").child(roomId)
            val roomSnap = roomRef.get().await()
            val room = roomSnap.getValue(DuelRoom::class.java)
                ?: error("Duel room no longer exists")

            if (room.status == "finished") {
                error("This duel has already finished")
            }

            val now = System.currentTimeMillis()
            val joinerName = joiner.displayName.ifBlank { "Athlete" }
            val joinerPhoto = joiner.resolvedPhotoUrl()
            val participant = DuelParticipant(
                uid = joiner.uid,
                displayName = joinerName,
                username = joinerName,
                photoUrl = joinerPhoto,
                photoURL = joinerPhoto,
                country = joiner.country.ifBlank { "Global" },
                elo = joiner.elo,
                reps = 0,
                formScore = 100,
                ready = false,
                connected = true,
                lastUpdate = now
            )

            roomRef.child("participants").child(joiner.uid).setValue(participant).await()
            roomId
        }
    }

    suspend fun leaveQueue(uid: String) {
        if (uid.isBlank()) return
        val db = databaseOrNull ?: return
        runCatching {
            val myQueue = db.getReference("matchmaking/queue").child(uid)
            myQueue.onDisconnect().cancel()
            myQueue.removeValue().await()
            db.getReference("matchmaking/matched").child(uid).removeValue().await()
        }
    }

    private fun generateInviteSuffix(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(4) {
            repeat(4) {
                append(chars.random())
            }
        }
    }
}

