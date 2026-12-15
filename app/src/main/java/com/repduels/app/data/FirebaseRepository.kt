package com.repduels.app.data

import android.app.Activity
import android.content.Context
import android.net.Uri
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.repduels.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object FirebaseRepository {

    const val DEFAULT_DATABASE_URL = "https://repduels-default-rtdb.firebaseio.com"

    @Volatile
    var isConfigured: Boolean = false
        private set

    @Volatile
    private var initialized: Boolean = false

    @Volatile
    private var resolvedDatabaseUrl: String = DEFAULT_DATABASE_URL

    @Volatile
    var cachedProfile: UserProfile? = null
        private set

    fun currentUserFallbackProfile(): UserProfile {
        cachedProfile?.let { cached ->
            val uid = currentUser?.uid
            if (uid == null || cached.uid == uid) return cached
        }
        val user = currentUser
        if (user != null) {
            val fallbackName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: "Athlete"
            return UserProfile(
                uid = user.uid,
                displayName = fallbackName,
                email = user.email.orEmpty(),
                photoUrl = user.photoUrl?.toString().orEmpty()
            )
        }
        return UserProfile()
    }

    fun initialize(context: Context) {
        if (initialized) return
        val dbUrl = BuildConfig.FIREBASE_DATABASE_URL.ifBlank { DEFAULT_DATABASE_URL }
        resolvedDatabaseUrl = dbUrl

        val existingApps = runCatching { FirebaseApp.getApps(context) }.getOrDefault(emptyList())
        if (existingApps.isNotEmpty()) {
            isConfigured = true
            initialized = true
            return
        }

        val hasCredentials = BuildConfig.FIREBASE_API_KEY.isNotBlank() &&
            BuildConfig.FIREBASE_APP_ID.isNotBlank() &&
            BuildConfig.FIREBASE_PROJECT_ID.isNotBlank()

        if (!hasCredentials) {
            isConfigured = false
            initialized = true
            return
        }

        val optionsBuilder = FirebaseOptions.Builder()
            .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
            .setApplicationId(BuildConfig.FIREBASE_APP_ID)
            .setApiKey(BuildConfig.FIREBASE_API_KEY)
            .setDatabaseUrl(dbUrl)

        if (BuildConfig.FIREBASE_STORAGE_BUCKET.isNotBlank()) {
            optionsBuilder.setStorageBucket(BuildConfig.FIREBASE_STORAGE_BUCKET)
        }

        val app = runCatching {
            FirebaseApp.initializeApp(context, optionsBuilder.build())
        }.getOrNull()

        isConfigured = app != null
        initialized = true
    }

    internal fun resetForTesting() {
        initialized = false
        isConfigured = false
        resolvedDatabaseUrl = DEFAULT_DATABASE_URL
    }

    val authOrNull: FirebaseAuth?
        get() = if (!isConfigured) null else runCatching { FirebaseAuth.getInstance() }.getOrNull()

    val firestoreOrNull: FirebaseFirestore?
        get() = if (!isConfigured) null else runCatching { FirebaseFirestore.getInstance() }.getOrNull()

    val databaseOrNull: FirebaseDatabase?
        get() = if (!isConfigured) null else runCatching {
            FirebaseDatabase.getInstance(resolvedDatabaseUrl)
        }.getOrElse {
            runCatching { FirebaseDatabase.getInstance() }.getOrNull()
        }

    val storageOrNull: FirebaseStorage?
        get() = if (!isConfigured) null else runCatching { FirebaseStorage.getInstance() }.getOrNull()

    val currentUser: FirebaseUser?
        get() = authOrNull?.currentUser

    fun calculateRankTitle(elo: Int): String = when {
        elo >= 2000 -> "Grandmaster"
        elo >= 1700 -> "Diamond"
        elo >= 1450 -> "Platinum"
        elo >= 1200 -> "Gold"
        elo >= 1000 -> "Silver"
        else -> "Bronze"
    }

    suspend fun signInAnonymously(): Result<FirebaseUser> {
        val auth = authOrNull
            ?: return Result.failure(IllegalStateException("Firebase is not configured"))
        return runCatching {
            val result = auth.signInAnonymously().await()
            result.user ?: error("Anonymous sign-in returned no user")
        }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> {
        val auth = authOrNull
            ?: return Result.failure(IllegalStateException("Firebase is not configured"))
        return runCatching {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            result.user ?: error("Sign-in returned no user")
        }
    }

    suspend fun signInWithGoogle(activity: Activity): Result<FirebaseUser> {
        val auth = authOrNull
            ?: return Result.failure(IllegalStateException("Firebase is not configured"))
        return runCatching {
            val provider = OAuthProvider.newBuilder("google.com")
            val result = auth.startActivityForSignInWithProvider(activity, provider.build()).await()
            val user = result.user ?: error("Google sign-in returned no user")
            ensureUserProfileExists(user)
            user
        }
    }

    private suspend fun ensureUserProfileExists(user: FirebaseUser) {
        val existing = getUserProfile(user.uid)
        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Athlete"
        val email = user.email.orEmpty()
        val photo = user.photoUrl?.toString().orEmpty()
        val now = System.currentTimeMillis()

        if (existing == null) {
            val profile = UserProfile(
                uid = user.uid,
                displayName = displayName,
                email = email,
                photoUrl = photo,
                photoURL = photo,
                country = "Global",
                elo = 1000,
                rankTitle = calculateRankTitle(1000),
                createdAt = now,
                updatedAt = now
            )
            runCatching { saveUserProfile(profile) }
            runCatching {
                databaseOrNull?.reference?.child("users")?.child(user.uid)?.updateChildren(
                    mapOf(
                        "uid" to user.uid,
                        "displayName" to displayName,
                        "photoURL" to photo,
                        "elo" to 1000,
                        "updatedAt" to now
                    )
                )?.await()
            }
        }
    }

    suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String,
        country: String = "Global",
        avatarBytes: ByteArray? = null
    ): Result<FirebaseUser> {
        val auth = authOrNull
            ?: return Result.failure(IllegalStateException("Firebase is not configured"))
        return runCatching {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val user = result.user ?: error("Account creation returned no user")

            val uploadedUrl = if (avatarBytes != null && avatarBytes.isNotEmpty()) {
                uploadAvatar(user.uid, avatarBytes).getOrDefault("")
            } else {
                ""
            }

            val profile = UserProfile(
                uid = user.uid,
                displayName = displayName.ifBlank { "Athlete" },
                email = email,
                photoUrl = uploadedUrl,
                photoURL = uploadedUrl,
                country = country.ifBlank { "Global" },
                elo = 1000,
                rankTitle = calculateRankTitle(1000),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            saveUserProfile(profile).getOrThrow()
            user
        }
    }

    fun signOut() {
        cachedProfile = null
        runCatching { authOrNull?.signOut() }
    }

    suspend fun getUserProfile(uid: String): UserProfile? {
        if (uid.isBlank()) return null
        val fs = firestoreOrNull ?: return if (currentUser?.uid == uid) currentUserFallbackProfile() else null
        val fetched = runCatching {
            val snapshot = fs.collection("users").document(uid).get().await()
            if (!snapshot.exists()) return@runCatching null
            snapshotToUserProfile(snapshot)
        }.getOrNull()
        if (fetched != null) {
            cachedProfile = fetched
            return fetched
        }
        return if (currentUser?.uid == uid) currentUserFallbackProfile() else null
    }

    suspend fun saveUserProfile(profile: UserProfile): Result<Unit> {
        val fs = firestoreOrNull
            ?: return Result.failure(IllegalStateException("Firebase is not configured"))
        if (profile.uid.isBlank()) {
            return Result.failure(IllegalArgumentException("UserProfile.uid must not be blank"))
        }
        return runCatching {
            val now = System.currentTimeMillis()
            val photo = profile.resolvedPhotoUrl()
            val rank = profile.rankTitle.ifBlank { calculateRankTitle(profile.elo) }
            val userMap = hashMapOf<String, Any>(
                "uid" to profile.uid,
                "displayName" to profile.displayName.ifBlank { "Athlete" },
                "email" to profile.email,
                "photoURL" to photo,
                "photoUrl" to photo,
                "country" to profile.country.ifBlank { "Global" },
                "elo" to profile.elo,
                "wins" to profile.wins,
                "losses" to profile.losses,
                "draws" to profile.draws,
                "totalReps" to profile.totalReps,
                "bestSet" to profile.bestSet,
                "streak" to profile.streak,
                "bestStreak" to profile.bestStreak,
                "xp" to profile.xp,
                "rankTitle" to rank,
                "createdAt" to profile.createdAt,
                "updatedAt" to now
            )
            fs.collection("users").document(profile.uid).set(userMap, SetOptions.merge()).await()

            val leaderboardMap = hashMapOf<String, Any>(
                "uid" to profile.uid,
                "displayName" to profile.displayName.ifBlank { "Athlete" },
                "photoURL" to photo,
                "photoUrl" to photo,
                "country" to profile.country.ifBlank { "Global" },
                "elo" to profile.elo,
                "wins" to profile.wins,
                "losses" to profile.losses,
                "draws" to profile.draws,
                "totalReps" to profile.totalReps,
                "rankTitle" to rank
            )
            fs.collection("leaderboard").document(profile.uid)
                .set(leaderboardMap, SetOptions.merge())
                .await()
            Unit
        }
    }

    suspend fun uploadAvatar(context: Context, uid: String, imageUri: Uri): Result<String> {
        val storage = storageOrNull
            ?: return Result.failure(IllegalStateException("Firebase Storage is not configured"))
        if (uid.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid avatar upload parameters"))
        }
        val bytes = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
            }.getOrNull()
        }
        if (bytes == null || bytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Unable to read image from URI"))
        }
        return uploadAvatarWithStorage(storage, uid, bytes)
    }

    suspend fun uploadAvatar(uid: String, imageBytes: ByteArray): Result<String> {
        val storage = storageOrNull
            ?: return Result.failure(IllegalStateException("Firebase Storage is not configured"))
        if (uid.isBlank() || imageBytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invalid avatar upload parameters"))
        }
        return uploadAvatarWithStorage(storage, uid, imageBytes)
    }

    private suspend fun uploadAvatarWithStorage(
        storage: FirebaseStorage,
        uid: String,
        imageBytes: ByteArray
    ): Result<String> = runCatching {
        val ref = storage.reference.child("avatars/$uid.jpg")
        ref.putBytes(imageBytes).await()
        val downloadUrl = ref.downloadUrl.await().toString()

        firestoreOrNull?.let { fs ->
            val photoPatch = mapOf(
                "photoURL" to downloadUrl,
                "photoUrl" to downloadUrl,
                "updatedAt" to System.currentTimeMillis()
            )
            runCatching {
                fs.collection("users").document(uid).set(photoPatch, SetOptions.merge()).await()
            }
            runCatching {
                fs.collection("leaderboard").document(uid).set(photoPatch, SetOptions.merge()).await()
            }
        }

        val user = authOrNull?.currentUser
        if (user != null && user.uid == uid) {
            runCatching {
                val updates = userProfileChangeRequest {
                    photoUri = Uri.parse(downloadUrl)
                }
                user.updateProfile(updates).await()
            }
        }
        downloadUrl
    }

    suspend fun getLeaderboard(limit: Long = 50): List<LeaderboardEntry> {
        val fs = firestoreOrNull ?: return emptyList()
        return runCatching {
            val usersSnap = fs.collection("users")
                .orderBy("elo", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .await()

            val docs = if (usersSnap.documents.isNotEmpty()) {
                usersSnap.documents
            } else {
                fs.collection("leaderboard")
                    .orderBy("elo", Query.Direction.DESCENDING)
                    .limit(limit)
                    .get()
                    .await()
                    .documents
            }

            docs.mapIndexedNotNull { index, doc ->
                val profile = snapshotToUserProfile(doc) ?: return@mapIndexedNotNull null
                val photo = profile.resolvedPhotoUrl()
                LeaderboardEntry(
                    uid = profile.uid,
                    displayName = profile.displayName.ifBlank { "Athlete" },
                    photoUrl = photo,
                    photoURL = photo,
                    country = profile.country.ifBlank { "Global" },
                    elo = profile.elo,
                    wins = profile.wins,
                    losses = profile.losses,
                    draws = profile.draws,
                    totalReps = profile.totalReps,
                    rankTitle = profile.rankTitle.ifBlank { calculateRankTitle(profile.elo) },
                    rank = index + 1
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun getRecentMatches(uid: String, limit: Long = 20): List<MatchResult> {
        if (uid.isBlank()) return emptyList()
        val fs = firestoreOrNull ?: return emptyList()
        return runCatching {
            val snapshot = fs.collection("users")
                .document(uid)
                .collection("matches")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .await()

            snapshot.documents.mapNotNull { it.toObject(MatchResult::class.java) }
        }.getOrDefault(emptyList())
    }

    suspend fun recordMatchResult(result: MatchResult): Result<Unit> {
        val fs = firestoreOrNull
            ?: return Result.failure(IllegalStateException("Firebase is not configured"))
        if (result.playerUid.isBlank()) {
            return Result.failure(IllegalArgumentException("playerUid must not be blank"))
        }
        return runCatching {
            val matchesCol = fs.collection("users")
                .document(result.playerUid)
                .collection("matches")
            val docId = result.roomId.ifBlank { result.matchId }.ifBlank { matchesCol.document().id }
            val withId = result.copy(matchId = docId)
            matchesCol.document(docId).set(withId, SetOptions.merge()).await()
            Unit
        }
    }

    suspend fun saveWorkoutSession(session: WorkoutSession): Result<WorkoutSession> {
        val fs = firestoreOrNull
            ?: return Result.failure(IllegalStateException("Firebase is not configured"))
        if (session.uid.isBlank()) {
            return Result.failure(IllegalArgumentException("WorkoutSession.uid must not be blank"))
        }
        return runCatching {
            val now = if (session.createdAt > 0L) session.createdAt else System.currentTimeMillis()
            val payload = hashMapOf<String, Any>(
                "uid" to session.uid,
                "exercise" to session.exercise,
                "reps" to session.reps,
                "avgFormScore" to session.avgFormScore,
                "durationSeconds" to session.durationSeconds,
                "aiVerdict" to session.aiVerdict,
                "avgElbowAngle" to session.avgElbowAngle,
                "rejectedReps" to session.rejectedReps,
                "createdAt" to now
            )
            val docRef = fs.collection("workouts").add(payload).await()

            val userRef = fs.collection("users").document(session.uid)
            val updated = runCatching {
                userRef.update(
                    mapOf(
                        "totalReps" to FieldValue.increment(session.reps.toLong()),
                        "updatedAt" to now
                    )
                ).await()
                true
            }.getOrDefault(false)

            if (!updated) {
                userRef.set(
                    mapOf(
                        "uid" to session.uid,
                        "totalReps" to session.reps,
                        "updatedAt" to now
                    ),
                    SetOptions.merge()
                ).await()
            }

            session.copy(id = docRef.id, synced = true, createdAt = now)
        }
    }

    suspend fun getUserWorkouts(uid: String, limit: Long = 20): List<WorkoutSession> {
        if (uid.isBlank()) return emptyList()
        val fs = firestoreOrNull ?: return emptyList()
        return runCatching {
            val docs = try {
                fs.collection("workouts")
                    .whereEqualTo("uid", uid)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(limit)
                    .get()
                    .await()
                    .documents
            } catch (_: Exception) {
                // Fallback without composite index, matching web/src/lib/db.ts
                fs.collection("workouts")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(40)
                    .get()
                    .await()
                    .documents
                    .filter { it.getString("uid") == uid }
                    .take(limit.toInt())
            }

            docs.map { doc ->
                WorkoutSession(
                    id = doc.id,
                    uid = doc.getString("uid") ?: uid,
                    exercise = doc.getString("exercise") ?: "pushups",
                    reps = (doc.getLong("reps") ?: 0L).toInt(),
                    avgFormScore = (doc.getLong("avgFormScore") ?: 100L).toInt(),
                    durationSeconds = (doc.getLong("durationSeconds") ?: 90L).toInt(),
                    aiVerdict = doc.getString("aiVerdict") ?: "",
                    avgElbowAngle = (doc.getDouble("avgElbowAngle") ?: 90.0).toFloat(),
                    rejectedReps = (doc.getLong("rejectedReps") ?: 0L).toInt(),
                    synced = true,
                    createdAt = doc.getLong("createdAt") ?: 0L
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun syncPendingWorkouts(uid: String) {
        if (uid.isBlank() || !isConfigured) return
        if (!PreferencesRepository.preferences.value.autoSync) return
        val unsynced = PreferencesRepository.getUnsyncedWorkouts()
        if (unsynced.isEmpty()) return

        val syncedIds = mutableListOf<String>()
        for (workout in unsynced) {
            val result = saveWorkoutSession(workout.copy(uid = uid))
            if (result.isSuccess && workout.id.isNotBlank()) {
                syncedIds.add(workout.id)
            }
        }
        if (syncedIds.isNotEmpty()) {
            PreferencesRepository.markWorkoutsSynced(syncedIds)
        }
    }

    private fun snapshotToUserProfile(doc: DocumentSnapshot): UserProfile? {
        val base = runCatching { doc.toObject(UserProfile::class.java) }.getOrNull() ?: UserProfile()
        val photo = (doc.getString("photoURL")
            ?: doc.getString("photoUrl")
            ?: base.resolvedPhotoUrl()).orEmpty()
        val uid = (doc.getString("uid") ?: base.uid).ifBlank { doc.id }
        val elo = (doc.getLong("elo")?.toInt() ?: base.elo)
        val rankTitle = (doc.getString("rankTitle") ?: base.rankTitle).ifBlank {
            calculateRankTitle(elo)
        }
        return base.copy(
            uid = uid,
            displayName = (doc.getString("displayName") ?: base.displayName).ifBlank { "Athlete" },
            email = doc.getString("email") ?: base.email,
            photoUrl = photo,
            photoURL = photo,
            country = (doc.getString("country") ?: base.country).ifBlank { "Global" },
            elo = elo,
            wins = doc.getLong("wins")?.toInt() ?: base.wins,
            losses = doc.getLong("losses")?.toInt() ?: base.losses,
            draws = doc.getLong("draws")?.toInt() ?: base.draws,
            totalReps = doc.getLong("totalReps")?.toInt() ?: base.totalReps,
            bestSet = doc.getLong("bestSet")?.toInt() ?: base.bestSet,
            streak = doc.getLong("streak")?.toInt() ?: base.streak,
            bestStreak = doc.getLong("bestStreak")?.toInt() ?: base.bestStreak,
            xp = doc.getLong("xp")?.toInt() ?: base.xp,
            rankTitle = rankTitle,
            createdAt = doc.getLong("createdAt") ?: base.createdAt,
            updatedAt = doc.getLong("updatedAt") ?: base.updatedAt
        )
    }
}

