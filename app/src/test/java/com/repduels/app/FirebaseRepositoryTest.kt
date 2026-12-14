package com.repduels.app

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.data.UserProfile
import com.repduels.app.data.WorkoutSession
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FirebaseRepositoryTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("repduels_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        FirebaseRepository.resetForTesting()
        PreferencesRepository.resetForTesting()
    }

    @After
    fun tearDown() {
        context.getSharedPreferences("repduels_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        FirebaseRepository.resetForTesting()
        PreferencesRepository.resetForTesting()
    }

    @Test
    fun initializeWithBlankBuildConfigFields_doesNotThrowAndRemainsUnconfigured() {
        FirebaseRepository.initialize(context)

        assertFalse(FirebaseRepository.isConfigured)
        assertNull(FirebaseRepository.currentUser)
        assertNull(FirebaseRepository.authOrNull)
        assertNull(FirebaseRepository.firestoreOrNull)
        assertNull(FirebaseRepository.databaseOrNull)
        assertNull(FirebaseRepository.storageOrNull)
    }

    @Test
    fun unconfiguredFirebaseMethods_failGracefullyOrReturnSafeDefaults() = runTest {
        FirebaseRepository.initialize(context)

        val anonResult = FirebaseRepository.signInAnonymously()
        assertTrue(anonResult.isFailure)

        val emailSignInResult = FirebaseRepository.signInWithEmail("athlete@repduels.io", "secret123")
        assertTrue(emailSignInResult.isFailure)

        val signUpResult = FirebaseRepository.signUpWithEmail(
            email = "athlete@repduels.io",
            password = "secret123",
            displayName = "@TEST_ATHLETE",
            country = "United States"
        )
        assertTrue(signUpResult.isFailure)

        val uploadResult = FirebaseRepository.uploadAvatar("uid-1", byteArrayOf(1, 2, 3))
        assertTrue(uploadResult.isFailure)

        val uploadUriResult = FirebaseRepository.uploadAvatar(context, "uid-1", Uri.parse("content://test/avatar.jpg"))
        assertTrue(uploadUriResult.isFailure)

        val googleResult = FirebaseRepository.signInWithGoogle(Activity())
        assertTrue(googleResult.isFailure)

        val saveProfileResult = FirebaseRepository.saveUserProfile(UserProfile(uid = "uid-1", displayName = "Test"))
        assertTrue(saveProfileResult.isFailure)

        val workoutResult = FirebaseRepository.saveWorkoutSession(
            WorkoutSession(id = "w1", uid = "uid-1", reps = 35, avgFormScore = 95, durationSeconds = 90)
        )
        assertTrue(workoutResult.isFailure)

        assertTrue(FirebaseRepository.getLeaderboard().isEmpty())
        assertTrue(FirebaseRepository.getRecentMatches("uid-1").isEmpty())
        assertTrue(FirebaseRepository.getUserWorkouts("uid-1").isEmpty())
        assertNull(FirebaseRepository.getUserProfile("uid-1"))

        // signOut and syncPendingWorkouts are safe no-ops
        FirebaseRepository.signOut()
        FirebaseRepository.syncPendingWorkouts("uid-1")
    }

    @Test
    fun preferencesRepository_updatesAndPersistsSettingsAndLocalWorkouts() {
        PreferencesRepository.initialize(context)

        val initial = PreferencesRepository.preferences.value
        assertEquals(50, initial.targetReps)
        assertEquals(60, initial.fpsCap)
        assertEquals(90f, initial.depthGateAngle, 0.01f)
        assertEquals(0, initial.xp)

        // Cycle target reps: 50 -> 75 -> 30 -> 50
        PreferencesRepository.cycleTargetReps()
        assertEquals(75, PreferencesRepository.preferences.value.targetReps)
        PreferencesRepository.cycleTargetReps()
        assertEquals(30, PreferencesRepository.preferences.value.targetReps)

        // Toggle FPS cap: 60 -> 30
        PreferencesRepository.toggleFpsCap()
        assertEquals(30, PreferencesRepository.preferences.value.fpsCap)

        // Toggle depth gate: 90f -> 85f
        PreferencesRepository.toggleDepthGate()
        assertEquals(85f, PreferencesRepository.preferences.value.depthGateAngle, 0.01f)

        // Claim quest (idempotent)
        PreferencesRepository.claimQuest("quest_daily_checkin", 25)
        PreferencesRepository.claimQuest("quest_daily_checkin", 25)
        assertEquals(25, PreferencesRepository.preferences.value.xp)
        assertTrue("quest_daily_checkin" in PreferencesRepository.preferences.value.claimedQuestIds)

        // Save local workout
        val session = WorkoutSession(
            id = "local_w1",
            uid = "local",
            reps = 44,
            avgFormScore = 96,
            durationSeconds = 90,
            synced = false
        )
        PreferencesRepository.saveLocalWorkout(session)
        assertEquals(1, PreferencesRepository.getLocalWorkouts().size)
        assertEquals(1, PreferencesRepository.getUnsyncedWorkouts().size)

        // Re-initialize from SharedPreferences to verify persistence
        PreferencesRepository.resetForTesting()
        PreferencesRepository.initialize(context)

        val reloaded = PreferencesRepository.preferences.value
        assertEquals(30, reloaded.targetReps)
        assertEquals(30, reloaded.fpsCap)
        assertEquals(85f, reloaded.depthGateAngle, 0.01f)
        assertEquals(25, reloaded.xp)
        assertTrue("quest_daily_checkin" in reloaded.claimedQuestIds)
        assertEquals(44, PreferencesRepository.getLocalWorkouts().first().reps)
    }
}
