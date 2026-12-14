package com.repduels.app.cv

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

enum class PushupState {
    UP_POSITION,
    DESCENDING,
    BOTTOM_POSITION,
    ASCENDING,
    REP_COMPLETED
}

data class NormalizedPoint(
    val x: Float,
    val y: Float,
    val visibility: Float
)

data class PushupTelemetry(
    val repCount: Int = 0,
    val rejectedReps: Int = 0,
    val state: PushupState = PushupState.UP_POSITION,
    val confidence: Float = 0f,
    val framingOk: Boolean = false,
    val elbowAngle: Float = 180f,
    val bodyAlignmentAngle: Float = 180f,
    val avgBottomElbowAngle: Float = 0f,
    val lockoutPercent: Int = 100,
    val formScore: Int = 100,
    val feedback: String = "Position yourself in frame",
    val landmarks: Map<Int, NormalizedPoint> = emptyMap(),
    val error: String? = null
)

class PushupStateMachine(
    depthGateAngle: Float = 90f
) {
    companion object {
        const val EMA_ALPHA = 0.35f
        const val UP_ANGLE_THRESHOLD = 152f
        const val DESCEND_START_THRESHOLD = 142f
        const val STRICT_BOTTOM_THRESHOLD = 95f
        const val PRO_BOTTOM_THRESHOLD = 88f
        const val ASCEND_START_THRESHOLD = 105f
        const val MIN_BODY_ALIGNMENT_ANGLE = 135f
        const val DEBOUNCE_FRAMES = 2
        const val MIN_REP_INTERVAL_MS = 450L

        fun calculateAngle(a: NormalizedPoint, b: NormalizedPoint, c: NormalizedPoint): Float {
            val radians = atan2((c.y - b.y).toDouble(), (c.x - b.x).toDouble()) -
                atan2((a.y - b.y).toDouble(), (a.x - b.x).toDouble())
            var angle = abs(radians * 180.0 / PI).toFloat()
            if (angle > 180f) angle = 360f - angle
            return angle
        }
    }

    var depthGateAngle: Float = depthGateAngle

    val bottomAngleThreshold: Float
        get() = if (depthGateAngle <= 85f) PRO_BOTTOM_THRESHOLD else STRICT_BOTTOM_THRESHOLD

    var repCount: Int = 0
        private set

    var rejectedReps: Int = 0
        private set

    var currentState: PushupState = PushupState.UP_POSITION
        private set

    private var smoothedElbowAngle: Float? = null
    private var smoothedBodyAngle: Float? = null
    private var lastRepTimestampMs: Long = -1L

    private var pendingState: PushupState? = null
    private var pendingStateFrames: Int = 0

    private var lowestBottomInCycle: Float = 180f
    private var peakUpInCycle: Float = 180f

    private val bottomAngles = mutableListOf<Float>()
    private val formScores = mutableListOf<Int>()
    private var lockoutHits: Int = 0
    private var totalAttempts: Int = 0
    private var lastFeedback: String = "Ready — lower chest to 90°"
    private var stickyUpFeedback: Boolean = false

    val avgBottomElbowAngle: Float
        get() = if (bottomAngles.isEmpty()) 0f else bottomAngles.average().toFloat()

    val lockoutPercent: Int
        get() = if (totalAttempts == 0) 100 else ((lockoutHits.toFloat() / totalAttempts) * 100f).roundToInt().coerceIn(0, 100)

    val formScore: Int
        get() = if (formScores.isEmpty()) 100 else formScores.average().roundToInt().coerceIn(0, 100)

    fun evaluate(
        rawElbowAngle: Float,
        rawBodyAngle: Float,
        timestampMs: Long,
        confidence: Float = 1f,
        framingOk: Boolean = true,
        landmarks: Map<Int, NormalizedPoint> = emptyMap()
    ): PushupTelemetry {
        if (!rawElbowAngle.isFinite() || !rawBodyAngle.isFinite()) {
            return PushupTelemetry(
                repCount = repCount,
                rejectedReps = rejectedReps,
                state = currentState,
                confidence = confidence,
                framingOk = false,
                elbowAngle = smoothedElbowAngle ?: 180f,
                bodyAlignmentAngle = smoothedBodyAngle ?: 180f,
                avgBottomElbowAngle = avgBottomElbowAngle,
                lockoutPercent = lockoutPercent,
                formScore = formScore,
                feedback = lastFeedback,
                landmarks = landmarks,
                error = null
            )
        }

        val elbowAngle = ema(smoothedElbowAngle, rawElbowAngle).also { smoothedElbowAngle = it }
        val bodyAngle = ema(smoothedBodyAngle, rawBodyAngle).also { smoothedBodyAngle = it }
        val aligned = bodyAngle >= MIN_BODY_ALIGNMENT_ANGLE

        if (currentState == PushupState.UP_POSITION) {
            peakUpInCycle = maxOf(peakUpInCycle, elbowAngle)
            lowestBottomInCycle = 180f
        } else if (currentState == PushupState.DESCENDING || currentState == PushupState.BOTTOM_POSITION) {
            lowestBottomInCycle = minOf(lowestBottomInCycle, elbowAngle)
        } else if (currentState == PushupState.ASCENDING) {
            peakUpInCycle = maxOf(peakUpInCycle, elbowAngle)
        }

        val nextState = nextCandidateState(elbowAngle, aligned)
        if (nextState != currentState) {
            if (pendingState == nextState) {
                pendingStateFrames++
            } else {
                pendingState = nextState
                pendingStateFrames = 1
            }

            if (pendingStateFrames >= DEBOUNCE_FRAMES) {
                transitionTo(nextState, elbowAngle, bodyAngle, timestampMs)
                pendingState = null
                pendingStateFrames = 0
            }
        } else {
            pendingState = null
            pendingStateFrames = 0
            updateSteadyFeedback(aligned)
        }

        return PushupTelemetry(
            repCount = repCount,
            rejectedReps = rejectedReps,
            state = currentState,
            confidence = confidence,
            framingOk = framingOk,
            elbowAngle = elbowAngle,
            bodyAlignmentAngle = bodyAngle,
            avgBottomElbowAngle = avgBottomElbowAngle,
            lockoutPercent = lockoutPercent,
            formScore = formScore,
            feedback = lastFeedback,
            landmarks = landmarks,
            error = null
        )
    }

    private fun nextCandidateState(elbowAngle: Float, aligned: Boolean): PushupState {
        val bottomThreshold = bottomAngleThreshold
        val ascendThreshold = maxOf(ASCEND_START_THRESHOLD, bottomThreshold + 10f)

        return when (currentState) {
            PushupState.UP_POSITION -> {
                if (aligned && elbowAngle < DESCEND_START_THRESHOLD) {
                    PushupState.DESCENDING
                } else {
                    PushupState.UP_POSITION
                }
            }
            PushupState.DESCENDING -> {
                if (elbowAngle <= bottomThreshold) {
                    PushupState.BOTTOM_POSITION
                } else if (elbowAngle >= UP_ANGLE_THRESHOLD) {
                    PushupState.UP_POSITION
                } else {
                    PushupState.DESCENDING
                }
            }
            PushupState.BOTTOM_POSITION -> {
                if (elbowAngle > ascendThreshold) {
                    PushupState.ASCENDING
                } else {
                    PushupState.BOTTOM_POSITION
                }
            }
            PushupState.ASCENDING -> {
                if (elbowAngle >= UP_ANGLE_THRESHOLD) {
                    PushupState.REP_COMPLETED
                } else if (elbowAngle <= bottomThreshold) {
                    PushupState.BOTTOM_POSITION
                } else {
                    PushupState.ASCENDING
                }
            }
            PushupState.REP_COMPLETED -> PushupState.UP_POSITION
        }
    }

    private fun transitionTo(
        nextState: PushupState,
        elbowAngle: Float,
        bodyAngle: Float,
        timestampMs: Long
    ) {
        when (nextState) {
            PushupState.UP_POSITION -> {
                if (currentState == PushupState.DESCENDING && lowestBottomInCycle < DESCEND_START_THRESHOLD) {
                    // Returned to top without breaking parallel / hitting bottom gate
                    rejectedReps++
                    totalAttempts++
                    formScores.add(55)
                    lastFeedback = "No rep — go deeper (${depthGateAngle.toInt()}°)"
                    stickyUpFeedback = true
                } else {
                    lastFeedback = "Ready — lower chest"
                    stickyUpFeedback = false
                }
                lowestBottomInCycle = 180f
                peakUpInCycle = elbowAngle
                currentState = PushupState.UP_POSITION
            }
            PushupState.DESCENDING -> {
                lowestBottomInCycle = minOf(lowestBottomInCycle, elbowAngle)
                lastFeedback = "Lowering..."
                stickyUpFeedback = false
                currentState = PushupState.DESCENDING
            }
            PushupState.BOTTOM_POSITION -> {
                lowestBottomInCycle = minOf(lowestBottomInCycle, elbowAngle)
                lastFeedback = "Depth hit — press up!"
                stickyUpFeedback = false
                currentState = PushupState.BOTTOM_POSITION
            }
            PushupState.ASCENDING -> {
                lastFeedback = "Lock out at the top"
                stickyUpFeedback = false
                currentState = PushupState.ASCENDING
            }
            PushupState.REP_COMPLETED -> {
                val intervalOk = lastRepTimestampMs < 0L || (timestampMs - lastRepTimestampMs) >= MIN_REP_INTERVAL_MS
                if (intervalOk) {
                    repCount++
                    lastRepTimestampMs = timestampMs
                    totalAttempts++
                    if (peakUpInCycle >= UP_ANGLE_THRESHOLD) {
                        lockoutHits++
                    }
                    bottomAngles.add(lowestBottomInCycle)
                    val depthScore = (((180f - lowestBottomInCycle) / 90f) * 100f)
                        .roundToInt()
                        .coerceIn(65, 100)
                    val alignScore = ((bodyAngle / 180f) * 100f)
                        .roundToInt()
                        .coerceIn(65, 100)
                    formScores.add(((depthScore + alignScore) / 2f).roundToInt())
                    lastFeedback = "Rep $repCount verified!"
                } else {
                    lastFeedback = "Tempo too fast — control each rep"
                }
                stickyUpFeedback = true
                lowestBottomInCycle = 180f
                peakUpInCycle = elbowAngle
                currentState = PushupState.UP_POSITION
            }
        }
    }

    private fun updateSteadyFeedback(aligned: Boolean) {
        if (!aligned) {
            lastFeedback = "Brace core — keep plank straight"
            return
        }
        lastFeedback = when (currentState) {
            PushupState.UP_POSITION -> if (stickyUpFeedback) lastFeedback else "Ready — lower chest to ${depthGateAngle.toInt()}°"
            PushupState.DESCENDING -> "Keep lowering to ${depthGateAngle.toInt()}°"
            PushupState.BOTTOM_POSITION -> "Depth reached — press up"
            PushupState.ASCENDING -> "Drive to full lockout"
            PushupState.REP_COMPLETED -> "Rep $repCount verified!"
        }
    }

    private fun ema(prev: Float?, current: Float): Float {
        return if (prev == null) current else prev + EMA_ALPHA * (current - prev)
    }

    fun reset() {
        repCount = 0
        rejectedReps = 0
        currentState = PushupState.UP_POSITION
        smoothedElbowAngle = null
        smoothedBodyAngle = null
        lastRepTimestampMs = -1L
        pendingState = null
        pendingStateFrames = 0
        lowestBottomInCycle = 180f
        peakUpInCycle = 180f
        bottomAngles.clear()
        formScores.clear()
        lockoutHits = 0
        totalAttempts = 0
        lastFeedback = "Ready — lower chest to ${depthGateAngle.toInt()}°"
        stickyUpFeedback = false
    }
}
