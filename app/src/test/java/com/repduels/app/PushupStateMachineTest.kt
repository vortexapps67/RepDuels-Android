package com.repduels.app

import com.repduels.app.cv.NormalizedPoint
import com.repduels.app.cv.PushupState
import com.repduels.app.cv.PushupStateMachine
import com.repduels.app.cv.PushupTelemetry
import com.repduels.app.data.ExerciseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PushupStateMachineTest {

    private fun feedFrames(
        sm: PushupStateMachine,
        elbowAngle: Float,
        bodyAngle: Float = 175f,
        frames: Int = 6,
        startTimeMs: Long = 1000L,
        stepMs: Long = 33L
    ): Pair<PushupTelemetry, Long> {
        var t = startTimeMs
        var last = PushupTelemetry()
        repeat(frames) {
            last = sm.evaluate(
                rawElbowAngle = elbowAngle,
                rawBodyAngle = bodyAngle,
                timestampMs = t
            )
            t += stepMs
        }
        return last to t
    }

    private fun performValidRep(
        sm: PushupStateMachine,
        startTimeMs: Long,
        bottomElbow: Float = 80f,
        upElbow: Float = 170f,
        bodyAngle: Float = 175f,
        stepMs: Long = 80L
    ): Long {
        var t = startTimeMs
        // Start / stabilize at UP
        t = feedFrames(sm, elbowAngle = upElbow, bodyAngle = bodyAngle, frames = 5, startTimeMs = t, stepMs = stepMs).second
        // Descend past DESCEND_START_THRESHOLD (142)
        t = feedFrames(sm, elbowAngle = 120f, bodyAngle = bodyAngle, frames = 5, startTimeMs = t, stepMs = stepMs).second
        // Reach BOTTOM (hold enough frames for EMA alpha=0.35 to converge cleanly)
        t = feedFrames(sm, elbowAngle = bottomElbow, bodyAngle = bodyAngle, frames = 10, startTimeMs = t, stepMs = stepMs).second
        // Ascend past ascendThreshold
        t = feedFrames(sm, elbowAngle = 130f, bodyAngle = bodyAngle, frames = 5, startTimeMs = t, stepMs = stepMs).second
        // Lockout at UP -> triggers REP_COMPLETED -> resets to UP_POSITION
        t = feedFrames(sm, elbowAngle = upElbow, bodyAngle = bodyAngle, frames = 6, startTimeMs = t, stepMs = stepMs).second
        return t
    }

    @Test
    fun fullPushupCycle_incrementsRepCountAndResetsToUpPosition() {
        val sm = PushupStateMachine(depthGateAngle = 90f)

        var t = 1000L
        t = feedFrames(sm, elbowAngle = 172f, frames = 4, startTimeMs = t, stepMs = 50L).second
        assertEquals(PushupState.UP_POSITION, sm.currentState)

        t = feedFrames(sm, elbowAngle = 120f, frames = 5, startTimeMs = t, stepMs = 50L).second
        assertEquals(PushupState.DESCENDING, sm.currentState)

        t = feedFrames(sm, elbowAngle = 80f, frames = 6, startTimeMs = t, stepMs = 50L).second
        assertEquals(PushupState.BOTTOM_POSITION, sm.currentState)

        t = feedFrames(sm, elbowAngle = 125f, frames = 5, startTimeMs = t, stepMs = 50L).second
        assertEquals(PushupState.ASCENDING, sm.currentState)

        val (finalTelemetry, _) = feedFrames(sm, elbowAngle = 172f, frames = 6, startTimeMs = t, stepMs = 50L)
        assertEquals(1, finalTelemetry.repCount)
        assertEquals(0, finalTelemetry.rejectedReps)
        assertEquals(PushupState.UP_POSITION, finalTelemetry.state)
        assertTrue(finalTelemetry.avgBottomElbowAngle in 75f..95f)
        assertEquals(100, finalTelemetry.lockoutPercent)
    }

    @Test
    fun shallowHalfRep_doesNotIncrementRepCountAndIncrementsRejectedReps() {
        val sm = PushupStateMachine(depthGateAngle = 90f)
        var t = 1000L

        t = feedFrames(sm, elbowAngle = 172f, frames = 4, startTimeMs = t, stepMs = 60L).second
        // Descend only to 120 deg (well above 95 deg bottom threshold)
        t = feedFrames(sm, elbowAngle = 120f, frames = 6, startTimeMs = t, stepMs = 60L).second
        assertEquals(PushupState.DESCENDING, sm.currentState)

        // Return to top without hitting depth
        val (telemetry, _) = feedFrames(sm, elbowAngle = 172f, frames = 6, startTimeMs = t, stepMs = 60L)
        assertEquals(0, telemetry.repCount)
        assertEquals(1, telemetry.rejectedReps)
        assertEquals(PushupState.UP_POSITION, telemetry.state)
    }

    @Test
    fun poorPlankAlignment_preventsDescentTransition() {
        val sm = PushupStateMachine(depthGateAngle = 90f)
        var t = 1000L

        // Establish UP with poor body alignment (< 135f)
        t = feedFrames(sm, elbowAngle = 170f, bodyAngle = 115f, frames = 5, startTimeMs = t, stepMs = 50L).second
        val (telemetry, _) = feedFrames(sm, elbowAngle = 110f, bodyAngle = 115f, frames = 8, startTimeMs = t, stepMs = 50L)

        assertEquals(PushupState.UP_POSITION, telemetry.state)
        assertEquals(0, telemetry.repCount)
    }

    @Test
    fun debounceAndMinRepInterval_preventDoubleCounting() {
        val sm = PushupStateMachine(depthGateAngle = 90f)
        var t = 1000L

        // Single-frame noisy dip should NOT trigger state transition because DEBOUNCE_FRAMES == 2
        val singleFrameDip = sm.evaluate(rawElbowAngle = 170f, rawBodyAngle = 175f, timestampMs = t)
        assertEquals(PushupState.UP_POSITION, singleFrameDip.state)
        t += 30L
        // One frame below 142 after EMA (e.g. raw = 80 -> EMA = 170 + 0.35*(80-170) = 138.5 < 142)
        val dip1 = sm.evaluate(rawElbowAngle = 80f, rawBodyAngle = 175f, timestampMs = t)
        assertEquals(PushupState.UP_POSITION, dip1.state)
        t += 30L
        // Immediately back up -> pending transition resets without entering DESCENDING
        val recover = sm.evaluate(rawElbowAngle = 175f, rawBodyAngle = 175f, timestampMs = t)
        assertEquals(PushupState.UP_POSITION, recover.state)
        assertEquals(0, recover.repCount)

        // First valid rep completes at timestamp t1
        val afterFirstRep = performValidRep(sm, startTimeMs = 2000L, stepMs = 80L)
        assertEquals(1, sm.repCount)

        // Second rep executed faster than MIN_REP_INTERVAL_MS (450ms) between REP_COMPLETED events
        // Complete entire cycle within ~260ms after lastRepTimestampMs
        val fastSm = PushupStateMachine(depthGateAngle = 90f)
        // Perform rep 1 finishing around t ~ 1500ms
        var ft = 1000L
        ft = feedFrames(fastSm, 175f, frames = 4, startTimeMs = ft, stepMs = 50L).second
        ft = feedFrames(fastSm, 115f, frames = 4, startTimeMs = ft, stepMs = 50L).second
        ft = feedFrames(fastSm, 75f, frames = 5, startTimeMs = ft, stepMs = 50L).second
        ft = feedFrames(fastSm, 130f, frames = 4, startTimeMs = ft, stepMs = 50L).second
        ft = feedFrames(fastSm, 175f, frames = 5, startTimeMs = ft, stepMs = 50L).second
        assertEquals(1, fastSm.repCount)

        // Now complete a second full cycle in just 180ms total (< 450ms MIN_REP_INTERVAL_MS)
        ft = feedFrames(fastSm, 115f, frames = 4, startTimeMs = ft, stepMs = 10L).second
        ft = feedFrames(fastSm, 75f, frames = 5, startTimeMs = ft, stepMs = 10L).second
        ft = feedFrames(fastSm, 130f, frames = 4, startTimeMs = ft, stepMs = 10L).second
        val (tooFastTelemetry, _) = feedFrames(fastSm, 175f, frames = 5, startTimeMs = ft, stepMs = 10L)

        assertEquals(1, tooFastTelemetry.repCount)
        assertTrue(afterFirstRep > 2000L)
    }

    @Test
    fun depthGateAngle_pro85VsStrict90_thresholdsBehaveAccurately() {
        val strictSm = PushupStateMachine(depthGateAngle = 90f)
        val proSm = PushupStateMachine(depthGateAngle = 85f)

        assertEquals(PushupStateMachine.STRICT_BOTTOM_THRESHOLD, strictSm.bottomAngleThreshold, 0.01f)
        assertEquals(PushupStateMachine.PRO_BOTTOM_THRESHOLD, proSm.bottomAngleThreshold, 0.01f)

        // Elbow angle of 92f passes 90° STRICT (<= 95f) but does NOT pass 85° PRO (<= 88f)
        performValidRep(strictSm, startTimeMs = 1000L, bottomElbow = 92f, stepMs = 80L)
        performValidRep(proSm, startTimeMs = 1000L, bottomElbow = 92f, stepMs = 80L)

        assertEquals(1, strictSm.repCount)
        assertEquals(0, strictSm.rejectedReps)
        assertEquals(0, proSm.repCount)
        assertEquals(1, proSm.rejectedReps)

        // Elbow angle of 82f passes both
        performValidRep(proSm, startTimeMs = 5000L, bottomElbow = 82f, stepMs = 80L)
        assertEquals(1, proSm.repCount)
    }

    @Test
    fun calculateAngle_rightAngleReturnsNinetyDegrees() {
        val a = NormalizedPoint(0f, 1f, 1f)
        val b = NormalizedPoint(0f, 0f, 1f)
        val c = NormalizedPoint(1f, 0f, 1f)
        assertEquals(90f, PushupStateMachine.calculateAngle(a, b, c), 0.1f)
    }

    @Test
    fun kneePushups_allowRelaxedHipKneeAlignment() {
        val sm = PushupStateMachine(depthGateAngle = 90f, exerciseType = ExerciseType.KNEE_PUSH_UPS)
        val t = performValidRep(sm, startTimeMs = 1000L, bottomElbow = 82f, bodyAngle = 112f, stepMs = 80L)
        assertEquals(1, sm.repCount)
        assertTrue(t > 1000L)
    }

    @Test
    fun squatsAndLunges_countRepsAt105BottomAndTopThresholds() {
        val squatSm = PushupStateMachine(exerciseType = ExerciseType.SQUATS)
        var t = 1000L
        t = feedFrames(squatSm, elbowAngle = 168f, frames = 5, startTimeMs = t, stepMs = 70L).second
        t = feedFrames(squatSm, elbowAngle = 130f, frames = 5, startTimeMs = t, stepMs = 70L).second
        t = feedFrames(squatSm, elbowAngle = 95f, frames = 8, startTimeMs = t, stepMs = 70L).second
        t = feedFrames(squatSm, elbowAngle = 135f, frames = 5, startTimeMs = t, stepMs = 70L).second
        feedFrames(squatSm, elbowAngle = 166f, frames = 6, startTimeMs = t, stepMs = 70L)
        assertEquals(1, squatSm.repCount)

        val lungeSm = PushupStateMachine(exerciseType = ExerciseType.LUNGES)
        var lt = 1000L
        lt = feedFrames(lungeSm, elbowAngle = 165f, frames = 5, startTimeMs = lt, stepMs = 70L).second
        lt = feedFrames(lungeSm, elbowAngle = 128f, frames = 5, startTimeMs = lt, stepMs = 70L).second
        lt = feedFrames(lungeSm, elbowAngle = 96f, frames = 8, startTimeMs = lt, stepMs = 70L).second
        lt = feedFrames(lungeSm, elbowAngle = 135f, frames = 5, startTimeMs = lt, stepMs = 70L).second
        feedFrames(lungeSm, elbowAngle = 164f, frames = 6, startTimeMs = lt, stepMs = 70L)
        assertEquals(1, lungeSm.repCount)
    }

    @Test
    fun jumpingJacks_countsOpenThenClosedCycle() {
        val sm = PushupStateMachine(exerciseType = ExerciseType.JUMPING_JACKS)
        var t = 1000L
        repeat(3) {
            sm.evaluateJumpingJack(wristsAboveShoulders = false, wideAnkleSpread = false, closedAnkles = true, timestampMs = t)
            t += 120L
        }
        repeat(3) {
            sm.evaluateJumpingJack(wristsAboveShoulders = true, wideAnkleSpread = true, closedAnkles = false, timestampMs = t)
            t += 120L
        }
        assertEquals(PushupState.BOTTOM_POSITION, sm.currentState)
        repeat(3) {
            sm.evaluateJumpingJack(wristsAboveShoulders = false, wideAnkleSpread = false, closedAnkles = true, timestampMs = t)
            t += 120L
        }
        assertEquals(1, sm.repCount)
        assertEquals(PushupState.UP_POSITION, sm.currentState)
    }
}
