package com.repduels.app.data

import android.content.Context
import com.repduels.app.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await

object FirebaseRepository {

    private var initialized = false

    fun initialize(context: Context) {
        if (initialized) return
        if (FirebaseApp.getApps(context).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setDatabaseUrl(BuildConfig.FIREBASE_DATABASE_URL)
                .setStorageBucket(BuildConfig.FIREBASE_STORAGE_BUCKET)
                .build()
            FirebaseApp.initializeApp(context, options)
        }
        initialized = true
    }

    val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    val database: FirebaseDatabase
        get() = FirebaseDatabase.getInstance()

    val storage: FirebaseStorage
        get() = FirebaseStorage.getInstance()

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    suspend fun signInAnonymously(): FirebaseUser? {
        val result = auth.signInAnonymously().await()
        return result.user
    }

    suspend fun signInWithEmail(email: String, password: String): FirebaseUser? {
        val result = auth.signInWithEmailAndPassword(email, password).await()
        return result.user
    }

    suspend fun signUpWithEmail(email: String, password: String, displayName: String): FirebaseUser? {
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val user = result.user
        if (user != null) {
            val profile = UserProfile(
                uid = user.uid,
                displayName = displayName,
                email = email
            )
            saveUserProfile(profile)
        }
        return user
    }

    fun signOut() {
        auth.signOut()
    }

    suspend fun getUserProfile(uid: String): UserProfile? {
        val snapshot = firestore.collection("users").document(uid).get().await()
        return snapshot.toObject(UserProfile::class.java)
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        firestore.collection("users").document(profile.uid).set(profile).await()
    }

    suspend fun getLeaderboard(limit: Long = 50): List<LeaderboardEntry> {
        val snapshot = firestore.collection("users")
            .orderBy("elo", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .await()

        return snapshot.documents.mapIndexedNotNull { index, doc ->
            val profile = doc.toObject(UserProfile::class.java) ?: return@mapIndexedNotNull null
            LeaderboardEntry(
                uid = profile.uid,
                displayName = profile.displayName.ifBlank { "Athlete" },
                photoUrl = profile.photoUrl,
                elo = profile.elo,
                wins = profile.wins,
                losses = profile.losses,
                totalReps = profile.totalReps,
                rank = index + 1
            )
        }
    }

    suspend fun getRecentMatches(uid: String, limit: Long = 20): List<MatchResult> {
        val snapshot = firestore.collection("users")
            .document(uid)
            .collection("matches")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .await()

        return snapshot.documents.mapNotNull { it.toObject(MatchResult::class.java) }
    }

    suspend fun recordMatchResult(result: MatchResult) {
        val docRef = firestore.collection("users")
            .document(result.playerUid)
            .collection("matches")
            .document()
        val withId = result.copy(matchId = docRef.id)
        docRef.set(withId).await()
    }
}
