package com.repduels.app.multiplayer

import android.os.SystemClock
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.SetOptions
import com.repduels.app.data.DuelMode
import com.repduels.app.data.DuelParticipant
import com.repduels.app.data.DuelRoom
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.MatchResult
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.data.UserProfile
import com.repduels.app.data.WorkoutSession
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import java.util.Collections
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

class DuelRoomManager(private val roomId: String, private val uid: String) {

    companion object {
        const val COUNTDOWN_SECONDS = 5
        private const val MIN_REP_DELTA_MS = 250L
        private val persistedRooms: MutableSet<String> =
            Collections.synchronizedSet(mutableSetOf())
    }

    private val databaseOrNull: FirebaseDatabase?
        get() = FirebaseRepository.databaseOrNull

    val isOfflineOrSolo: Boolean
        get() = roomId == "solo" ||
            roomId.startsWith("offline_") ||
            !FirebaseRepository.isConfigured ||
            databaseOrNull == null

    private var serverTimeOffsetMs: Long = 0L
    private var lastSyncedRep: Int = 0
    private var lastSyncElapsedMs: Long = 0L
    private var offsetListener: ValueEventListener? = null

    @Volatile
    private var offlinePersisted: Boolean = false

    @Volatile
    private var offlinePersistedResult: MatchResult? = null

    private val offlineRoomFlow = MutableStateFlow<DuelRoom?>(null)

    private fun resolvedOfflineMode(): DuelMode = when {
        roomId.contains("blitz", ignoreCase = true) -> DuelMode.BLITZ
        roomId.contains("casual", ignoreCase = true) -> DuelMode.CASUAL
        else -> DuelMode.RANKED
    }

    fun startServerTimeSync() {
        val db = databaseOrNull ?: return
        if (offsetListener != null || isOfflineOrSolo) return
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                serverTimeOffsetMs = snapshot.getValue(Long::class.java) ?: 0L
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        offsetListener = listener
        db.getReference(".info/serverTimeOffset").addValueEventListener(listener)
    }

    fun estimatedServerTimeMs(): Long = System.currentTimeMillis() + serverTimeOffsetMs

    fun computeCountdownRemainingSeconds(room: DuelRoom): Int {
        val start = room.resolvedStartTimeMs() ?: return COUNTDOWN_SECONDS
        val now = estimatedServerTimeMs()
        val countdownEnd = start + COUNTDOWN_SECONDS * 1000L
        val diffMs = countdownEnd - now
        return ceil(diffMs / 1000.0).toInt().coerceIn(0, COUNTDOWN_SECONDS)
    }

    fun computeMatchRemainingSeconds(room: DuelRoom): Int {
        val duration = room.resolvedDurationSeconds()
        val start = room.resolvedStartTimeMs() ?: return duration
        val now = estimatedServerTimeMs()
        val activeStart = start + COUNTDOWN_SECONDS * 1000L
        if (now < activeStart) return duration
        val endMs = activeStart + duration * 1000L
        val diffMs = endMs - now
        return ceil(diffMs / 1000.0).toInt().coerceIn(0, duration)
    }

    fun observeRoom(): Flow<DuelRoom?> {
        if (isOfflineOrSolo) {
            ensureOfflineRoomInitialized()
            return offlineRoomFlow
        }

        val db = databaseOrNull ?: run {
            ensureOfflineRoomInitialized()
            return offlineRoomFlow
        }

        val roomRef = db.getReference("duels").child(roomId)
        val effectiveUid = uid.ifBlank { "local" }
        val participantRef = roomRef.child("participants").child(effectiveUid)

        return callbackFlow {
            runCatching {
                participantRef.child("connected").onDisconnect().setValue(false)
                participantRef.child("connected").setValue(true)
                participantRef.child("lastUpdate").setValue(estimatedServerTimeMs())
            }

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val room = snapshot.getValue(DuelRoom::class.java)
                    trySend(room)
                }

                override fun onCancelled(error: DatabaseError) {
                    close(error.toException())
                }
            }
            roomRef.addValueEventListener(listener)

            awaitClose {
                roomRef.removeEventListener(listener)
                runCatching {
                    participantRef.child("connected").setValue(false)
                }
            }
        }
    }

    private fun ensureOfflineRoomInitialized() {
        if (offlineRoomFlow.value != null) return
        val mode = resolvedOfflineMode()
        val prefs = PreferencesRepository.preferences.value
        val targetReps = prefs.targetReps
        val now = System.currentTimeMillis()
        val localUid = uid.ifBlank { "local_athlete" }

        offlineRoomFlow.value = DuelRoom(
            roomId = roomId,
            id = roomId,
            code = "SOLO",
            exercise = "pushups",
            mode = mode.id,
            status = "waiting",
            durationSeconds = mode.durationSeconds,
            duration = mode.durationSeconds,
            targetReps = targetReps,
            createdAt = now,
            hostUid = localUid,
            participants = mapOf(
                localUid to DuelParticipant(
                    uid = localUid,
                    displayName = "You",
                    username = "You",
                    elo = 1000,
                    reps = 0,
                    formScore = 100,
                    ready = false,
                    connected = true,
                    lastUpdate = now
                ),
                "ghost" to DuelParticipant(
                    uid = "ghost",
                    displayName = "Ghost Pace ($targetReps)",
                    username = "Ghost Pace",
                    elo = 1000,
                    reps = 0,
                    formScore = 100,
                    ready = true,
                    connected = true,
                    lastUpdate = now
                )
            )
        )
    }

    fun tickOfflineGhostAndTimers() {
        if (!isOfflineOrSolo) return
        val room = offlineRoomFlow.value ?: return
        val now = estimatedServerTimeMs()

        when (room.status) {
            "countdown" -> {
                if (computeCountdownRemainingSeconds(room) == 0) {
                    offlineRoomFlow.value = room.copy(status = "active")
                }
            }
            "active" -> {
                val remaining = computeMatchRemainingSeconds(room)
                val duration = room.resolvedDurationSeconds().coerceAtLeast(1)
                val elapsed = (duration - remaining).coerceIn(0, duration)
                val target = room.targetReps.coerceAtLeast(10)
                val ghostReps = ((elapsed.toFloat() / duration.toFloat()) * target).roundToInt()

                val updatedParticipants = room.participants.toMutableMap()
                updatedParticipants["ghost"]?.let { ghost ->
                    updatedParticipants["ghost"] = ghost.copy(reps = ghostReps, lastUpdate = now)
                }

                val nextStatus = if (remaining <= 0) "finished" else "active"
                offlineRoomFlow.value = room.copy(
                    status = nextStatus,
                    endedAt = if (nextStatus == "finished") now else room.endedAt,
                    participants = updatedParticipants
                )
            }
        }
    }

    fun syncRepCount(newRepCount: Int, formScore: Int = 100) {
        if (newRepCount <= lastSyncedRep) return
        val nowElapsed = SystemClock.elapsedRealtime()
        if (lastSyncElapsedMs > 0L && (nowElapsed - lastSyncElapsedMs) < MIN_REP_DELTA_MS) {
            return
        }
        lastSyncedRep = newRepCount
        lastSyncElapsedMs = nowElapsed

        if (isOfflineOrSolo) {
            val room = offlineRoomFlow.value ?: return
            val localUid = uid.ifBlank { "local_athlete" }
            val updated = room.participants.toMutableMap()
            updated[localUid]?.let { me ->
                updated[localUid] = me.copy(
                    reps = newRepCount,
                    formScore = formScore,
                    lastUpdate = estimatedServerTimeMs()
                )
            }
            offlineRoomFlow.value = room.copy(participants = updated)
            return
        }

        val db = databaseOrNull ?: return
        val effectiveUid = uid.ifBlank { return }
        val participantRef = db.getReference("duels")
            .child(roomId)
            .child("participants")
            .child(effectiveUid)

        participantRef.updateChildren(
            mapOf(
                "reps" to newRepCount,
                "formScore" to formScore,
                "lastUpdate" to estimatedServerTimeMs()
            )
        )
    }

    suspend fun setReady(ready: Boolean = true) {
        if (isOfflineOrSolo) {
            ensureOfflineRoomInitialized()
            val room = offlineRoomFlow.value ?: return
            val localUid = uid.ifBlank { "local_athlete" }
            val now = estimatedServerTimeMs()
            val updated = room.participants.toMutableMap()
            updated[localUid]?.let { me ->
                updated[localUid] = me.copy(ready = ready, lastUpdate = now)
            }
            offlineRoomFlow.value = if (ready && room.status == "waiting") {
                room.copy(
                    status = "countdown",
                    startTime = now,
                    startedAt = now,
                    participants = updated
                )
            } else {
                room.copy(participants = updated)
            }
            return
        }

        val db = databaseOrNull ?: return
        val effectiveUid = uid.ifBlank { return }
        val roomRef = db.getReference("duels").child(roomId)
        val now = estimatedServerTimeMs()

        runCatching {
            roomRef.child("participants").child(effectiveUid).updateChildren(
                mapOf("ready" to ready, "lastUpdate" to now)
            ).await()
        }

        if (!ready) return

        runCatching {
            roomRef.runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val current = currentData.getValue(DuelRoom::class.java)
                        ?: return Transaction.success(currentData)
                    if (current.status != "waiting") return Transaction.success(currentData)

                    val participants = current.participants.values
                    val allReady = participants.size >= 2 && participants.all { it.ready && it.connected }
                    if (allReady) {
                        val startMs = estimatedServerTimeMs()
                        currentData.child("status").value = "countdown"
                        currentData.child("startTime").value = startMs
                        currentData.child("startedAt").value = startMs
                    }
                    return Transaction.success(currentData)
                }

                override fun onComplete(
                    error: DatabaseError?,
                    committed: Boolean,
                    currentData: DataSnapshot?
                ) {}
            })
        }
    }

    suspend fun activateIfReady() {
        if (isOfflineOrSolo) {
            tickOfflineGhostAndTimers()
            return
        }
        val db = databaseOrNull ?: return
        val roomRef = db.getReference("duels").child(roomId)
        runCatching {
            roomRef.runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    val current = currentData.getValue(DuelRoom::class.java)
                        ?: return Transaction.success(currentData)
                    if (current.status != "countdown") return Transaction.success(currentData)
                    if (computeCountdownRemainingSeconds(current) == 0) {
                        currentData.child("status").value = "active"
                    }
                    return Transaction.success(currentData)
                }

                override fun onComplete(
                    error: DatabaseError?,
                    committed: Boolean,
                    currentData: DataSnapshot?
                ) {}
            })
        }
    }

    suspend fun setRoomStatus(status: String) {
        if (isOfflineOrSolo) {
            offlineRoomFlow.value = offlineRoomFlow.value?.copy(
                status = status,
                endedAt = if (status == "finished") estimatedServerTimeMs() else offlineRoomFlow.value?.endedAt
            )
            return
        }
        val db = databaseOrNull ?: return
        runCatching {
            val roomRef = db.getReference("duels").child(roomId)
            val updates = mutableMapOf<String, Any>("status" to status)
            if (status == "finished") {
                updates["endedAt"] = estimatedServerTimeMs()
            }
            roomRef.updateChildren(updates).await()
        }
    }

    suspend fun completeDuelAndPersist(
        room: DuelRoom,
        avgElbowAngle: Float = 90f,
        lockoutPercent: Int = 100,
        rejectedReps: Int = 0,
        peakPaceRpm: Int = 0
    ): MatchResult? {
        val localUid = uid.ifBlank { "local_athlete" }
        val me = room.participants[localUid] ?: room.participants.values.firstOrNull() ?: return null
        val opponent = room.participants.values.firstOrNull { it.uid != me.uid }

        val oppReps = opponent?.reps ?: 0
        val isDraw = me.reps == oppReps
        val won = !isDraw && me.reps > oppReps
        val duration = room.resolvedDurationSeconds()

        if (isOfflineOrSolo) {
            if (offlinePersisted) {
                return offlinePersistedResult
            }
            offlinePersisted = true
            val now = System.currentTimeMillis()
            val uniqueSuffix = UUID.randomUUID().toString().replace("-", "").take(6)
            val uniqueMatchId = "offline_${roomId}_${now}_$uniqueSuffix"
            val matchResult = MatchResult(
                matchId = uniqueMatchId,
                roomId = roomId,
                exercise = room.exercise,
                mode = room.mode,
                playerUid = me.uid,
                opponentUid = opponent?.uid ?: "ghost",
                opponentName = opponent?.resolvedName() ?: "Ghost Pace",
                playerReps = me.reps,
                opponentReps = oppReps,
                won = won,
                isDraw = isDraw,
                eloDelta = 0,
                durationSeconds = duration,
                formScore = me.formScore,
                avgElbowAngle = avgElbowAngle,
                lockoutPercent = lockoutPercent,
                rejectedReps = rejectedReps,
                peakPaceRpm = peakPaceRpm,
                timestamp = now
            )
            PreferencesRepository.saveLocalMatch(matchResult)
            offlinePersistedResult = matchResult

            val session = WorkoutSession(
                id = "solo_${roomId}_${now}_$uniqueSuffix",
                uid = me.uid,
                exercise = room.exercise,
                reps = me.reps,
                avgFormScore = me.formScore,
                durationSeconds = duration,
                aiVerdict = if (won) "Beat ghost target" else "Completed solo session",
                avgElbowAngle = avgElbowAngle,
                rejectedReps = rejectedReps,
                synced = false,
                createdAt = now
            )
            PreferencesRepository.saveLocalWorkout(session)

            if (FirebaseRepository.isConfigured &&
                uid.isNotBlank() &&
                PreferencesRepository.preferences.value.autoSync
            ) {
                val synced = FirebaseRepository.saveWorkoutSession(session.copy(uid = uid))
                if (synced.isSuccess) {
                    PreferencesRepository.markWorkoutsSynced(listOf(session.id))
                }
            }
            return matchResult
        }

        val db = databaseOrNull ?: return null
        val fs = FirebaseRepository.firestoreOrNull

        val winnerUid: String? = when {
            isDraw -> null
            won -> me.uid
            else -> opponent?.uid
        }

        val roomRef = db.getReference("duels").child(roomId)
        val nowServer = estimatedServerTimeMs()
        runCatching {
            suspendCancellableCoroutine<Boolean> { cont ->
                roomRef.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        val current = currentData.getValue(DuelRoom::class.java)
                            ?: return Transaction.abort()
                        if (current.status == "finished") {
                            return Transaction.abort()
                        }
                        currentData.child("status").value = "finished"
                        currentData.child("endedAt").value = nowServer
                        if (winnerUid != null) {
                            currentData.child("winnerUid").value = winnerUid
                        }
                        return Transaction.success(currentData)
                    }

                    override fun onComplete(
                        error: DatabaseError?,
                        committed: Boolean,
                        currentData: DataSnapshot?
                    ) {
                        if (cont.isActive) {
                            cont.resume(error == null && committed)
                        }
                    }
                })
            }
        }

        val oppElo = opponent?.elo ?: 1000
        val score = when {
            isDraw -> 0.5
            won -> 1.0
            else -> 0.0
        }
        val eloDelta = if (room.mode.equals("ranked", ignoreCase = true)) {
            calculateEloDelta(me.elo, oppElo, score)
        } else {
            0
        }

        val localResult = MatchResult(
            matchId = roomId,
            roomId = roomId,
            exercise = room.exercise,
            mode = room.mode,
            playerUid = me.uid,
            opponentUid = opponent?.uid ?: "",
            opponentName = opponent?.resolvedName() ?: "Opponent",
            playerReps = me.reps,
            opponentReps = oppReps,
            won = won,
            isDraw = isDraw,
            eloDelta = eloDelta,
            durationSeconds = duration,
            formScore = me.formScore,
            avgElbowAngle = avgElbowAngle,
            lockoutPercent = lockoutPercent,
            rejectedReps = rejectedReps,
            peakPaceRpm = peakPaceRpm,
            timestamp = System.currentTimeMillis()
        )
        PreferencesRepository.saveLocalMatch(localResult)

        if (!persistedRooms.add(roomId)) {
            return localResult
        }

        if (fs != null) {
            runCatching {
                val matchDocRef = fs.collection("matches").document(roomId)
                val playersList = buildList {
                    add(
                        mapOf(
                            "uid" to me.uid,
                            "displayName" to me.resolvedName(),
                            "reps" to me.reps,
                            "formScore" to me.formScore,
                            "eloBefore" to me.elo,
                            "eloAfter" to max(100, me.elo + eloDelta),
                            "eloDelta" to eloDelta
                        )
                    )
                    if (opponent != null) {
                        val oppScore = when {
                            isDraw -> 0.5
                            !won -> 1.0
                            else -> 0.0
                        }
                        val oppDelta = if (room.mode.equals("ranked", ignoreCase = true)) {
                            calculateEloDelta(opponent.elo, me.elo, oppScore)
                        } else {
                            0
                        }
                        add(
                            mapOf(
                                "uid" to opponent.uid,
                                "displayName" to opponent.resolvedName(),
                                "reps" to opponent.reps,
                                "formScore" to opponent.formScore,
                                "eloBefore" to opponent.elo,
                                "eloAfter" to max(100, opponent.elo + oppDelta),
                                "eloDelta" to oppDelta
                            )
                        )
                    }
                }

                val canonicalMatch = mapOf(
                    "matchId" to roomId,
                    "exercise" to room.exercise,
                    "mode" to room.mode,
                    "winnerUid" to (winnerUid ?: "draw"),
                    "durationSeconds" to duration,
                    "completedAt" to nowServer,
                    "players" to playersList
                )

                val participantsToUpdate = listOfNotNull(me, opponent)

                // Single atomic Firestore transaction: check matches/{roomId}, write canonical match,
                // and update all participants' profiles + leaderboard entries without double-applying ELO.
                fs.runTransaction { tx ->
                    val existingMatch = tx.get(matchDocRef)
                    if (existingMatch.exists()) {
                        return@runTransaction false
                    }

                    // Read all user docs BEFORE any writes (Firestore transaction requirement)
                    val userRefs = participantsToUpdate.map { p ->
                        p to fs.collection("users").document(p.uid)
                    }
                    val userSnaps = userRefs.map { (p, ref) ->
                        Triple(p, ref, tx.get(ref))
                    }

                    tx.set(matchDocRef, canonicalMatch, SetOptions.merge())

                    val now = System.currentTimeMillis()
                    for ((p, userRef, snap) in userSnaps) {
                        val pWon = winnerUid == p.uid
                        val pDrew = winnerUid == null
                        val pLost = !pWon && !pDrew
                        val pScore = when {
                            pDrew -> 0.5
                            pWon -> 1.0
                            else -> 0.0
                        }
                        val otherElo = if (p.uid == me.uid) oppElo else me.elo
                        val pDelta = if (room.mode.equals("ranked", ignoreCase = true)) {
                            calculateEloDelta(p.elo, otherElo, pScore)
                        } else {
                            0
                        }

                        val existingProfile = if (snap.exists()) {
                            snap.toObject(UserProfile::class.java)
                        } else {
                            null
                        }
                        val oldElo = existingProfile?.elo ?: p.elo
                        val newElo = max(100, oldElo + pDelta)
                        val newWins = (existingProfile?.wins ?: 0) + (if (pWon) 1 else 0)
                        val newLosses = (existingProfile?.losses ?: 0) + (if (pLost) 1 else 0)
                        val newDraws = (existingProfile?.draws ?: 0) + (if (pDrew) 1 else 0)
                        val newTotalReps = (existingProfile?.totalReps ?: 0) + p.reps
                        val newBestSet = max(existingProfile?.bestSet ?: 0, p.reps)
                        val newStreak = if (pWon) (existingProfile?.streak ?: 0) + 1 else 0
                        val newBestStreak = max(existingProfile?.bestStreak ?: 0, newStreak)
                        val rankTitle = FirebaseRepository.calculateRankTitle(newElo)
                        val name = existingProfile?.displayName?.ifBlank { p.resolvedName() } ?: p.resolvedName()
                        val photo = existingProfile?.resolvedPhotoUrl()?.ifBlank { p.resolvedPhotoUrl() }
                            ?: p.resolvedPhotoUrl()

                        val userUpdate = hashMapOf<String, Any>(
                            "uid" to p.uid,
                            "displayName" to name,
                            "photoURL" to photo,
                            "photoUrl" to photo,
                            "elo" to newElo,
                            "wins" to newWins,
                            "losses" to newLosses,
                            "draws" to newDraws,
                            "totalReps" to newTotalReps,
                            "bestSet" to newBestSet,
                            "streak" to newStreak,
                            "bestStreak" to newBestStreak,
                            "rankTitle" to rankTitle,
                            "createdAt" to (existingProfile?.createdAt ?: now),
                            "updatedAt" to now
                        )
                        tx.set(userRef, userUpdate, SetOptions.merge())

                        val lbRef = fs.collection("leaderboard").document(p.uid)
                        val lbUpdate = hashMapOf<String, Any>(
                            "uid" to p.uid,
                            "displayName" to name,
                            "photoURL" to photo,
                            "photoUrl" to photo,
                            "elo" to newElo,
                            "wins" to newWins,
                            "losses" to newLosses,
                            "draws" to newDraws,
                            "totalReps" to newTotalReps,
                            "rankTitle" to rankTitle
                        )
                        tx.set(lbRef, lbUpdate, SetOptions.merge())
                    }
                    true
                }.await()
            }
            FirebaseRepository.recordMatchResult(localResult)
        }

        return localResult
    }

    private fun calculateEloDelta(playerElo: Int, opponentElo: Int, score: Double): Int {
        val k = 32.0
        val expected = 1.0 / (1.0 + 10.0.pow((opponentElo - playerElo) / 400.0))
        return (k * (score - expected)).roundToInt()
    }

    fun stop() {
        val db = databaseOrNull
        offsetListener?.let { listener ->
            runCatching { db?.getReference(".info/serverTimeOffset")?.removeEventListener(listener) }
        }
        offsetListener = null
    }
}

