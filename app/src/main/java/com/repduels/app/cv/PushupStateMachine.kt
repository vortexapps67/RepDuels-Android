package com.repduels.app.cv

import com.repduels.app.data.ExerciseType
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
    val error: String? = null,
    val exerciseType: ExerciseType = ExerciseType.PUSH_UPS
)

class PushupStateMachine(
    depthGateAngle: Float = 90f,
    exerciseType: ExerciseType = ExerciseType.PUSH_UPS
) {
    companion object {
        const val EMA_ALPHA = 0.35f
        const val UP_ANGLE_THRESHOLD = 152f
        const val DESCEND_START_THRESHOLD = 142f
        const val STRICT_BOTTOM_THRESHOLD = 95f
        const val PRO_BOTTOM_THRESHOLD = 88f
        const val ASCEND_START_THRESHOLD = 105f
        const val MIN_BODY_ALIGNMENT_ANGLE = 135f
        const val MIN_KNEE_PUSHUP_ALIGNMENT_ANGLE = 105f
        const val SQUAT_TOP_THRESHOLD = 160f
        const val SQUAT_DESCEND_THRESHOLD = 148f
        const val SQUAT_BOTTOM_THRESHOLD = 105f
        const val SQUAT_ASCEND_THRESHOLD = 115f
        const val LUNGE_TOP_THRESHOLD = 158f
        const val LUNGE_DESCEND_THRESHOLD = 146f
        const val LUNGE_BOTTOM_THRESHOLD = 105f
        const val LUNGE_ASCEND_THRESHOLD = 115f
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

    var exerciseType: ExerciseType = exerciseType
        set(value) {
            if (field != value) {
                field = value
                reset()
            }
        }

    val bottomAngleThreshold: Float
        get() = when (exerciseType) {
            ExerciseType.PUSH_UPS, ExerciseType.KNEE_PUSH_UPS ->
                if (depthGateAngle <= 85f) PRO_BOTTOM_THRESHOLD else STRICT_BOTTOM_THRESHOLD
            ExerciseType.SQUATS -> SQUAT_BOTTOM_THRESHOLD
            ExerciseType.LUNGES -> LUNGE_BOTTOM_THRESHOLD
            ExerciseType.JUMPING_JACKS -> 0f
        }

    private val upAngleThreshold: Float
        get() = when (exerciseType) {
            ExerciseType.PUSH_UPS, ExerciseType.KNEE_PUSH_UPS -> UP_ANGLE_THRESHOLD
            ExerciseType.SQUATS -> SQUAT_TOP_THRESHOLD
            ExerciseType.LUNGES -> LUNGE_TOP_THRESHOLD
            ExerciseType.JUMPING_JACKS -> 180f
        }

    private val descendStartThreshold: Float
        get() = when (exerciseType) {
            ExerciseType.PUSH_UPS, ExerciseType.KNEE_PUSH_UPS -> DESCEND_START_THRESHOLD
            ExerciseType.SQUATS -> SQUAT_DESCEND_THRESHOLD
            ExerciseType.LUNGES -> LUNGE_DESCEND_THRESHOLD
            ExerciseType.JUMPING_JACKS -> 180f
        }

    private val ascendStartThreshold: Float
        get() = when (exerciseType) {
            ExerciseType.PUSH_UPS, ExerciseType.KNEE_PUSH_UPS -> maxOf(ASCEND_START_THRESHOLD, bottomAngleThreshold + 10f)
            ExerciseType.SQUATS -> SQUAT_ASCEND_THRESHOLD
            ExerciseType.LUNGES -> LUNGE_ASCEND_THRESHOLD
            ExerciseType.JUMPING_JACKS -> 180f
        }

    private val minAlignmentAngle: Float
        get() = when (exerciseType) {
            ExerciseType.PUSH_UPS -> MIN_BODY_ALIGNMENT_ANGLE
            ExerciseType.KNEE_PUSH_UPS -> MIN_KNEE_PUSHUP_ALIGNMENT_ANGLE
            ExerciseType.SQUATS, ExerciseType.LUNGES, ExerciseType.JUMPING_JACKS -> 0f
        }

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
    private var lastFeedback: String = defaultReadyFeedback()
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
                error = null,
                exerciseType = exerciseType
            )
        }

        val elbowAngle = ema(smoothedElbowAngle, rawElbowAngle).also { smoothedElbowAngle = it }
        val bodyAngle = ema(smoothedBodyAngle, rawBodyAngle).also { smoothedBodyAngle = it }
        val aligned = bodyAngle >= minAlignmentAngle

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
            error = null,
            exerciseType = exerciseType
        )
    }

    fun evaluateJumpingJack(
        wristsAboveShoulders: Boolean,
        wideAnkleSpread: Boolean,
        closedAnkles: Boolean = !wideAnkleSpread,
        timestampMs: Long,
        confidence: Float = 1f,
        framingOk: Boolean = true,
        landmarks: Map<Int, NormalizedPoint> = emptyMap(),
        primaryAngle: Float = 180f,
        bodyAngle: Float = 180f
    ): PushupTelemetry {
        val isOpen = wristsAboveShoulders && wideAnkleSpread
        val isClosed = !wristsAboveShoulders && closedAnkles

        val nextState = when (currentState) {
            PushupState.UP_POSITION -> {
                if (isOpen) PushupState.BOTTOM_POSITION else PushupState.UP_POSITION
            }
            PushupState.BOTTOM_POSITION -> {
                if (isClosed) PushupState.REP_COMPLETED else PushupState.BOTTOM_POSITION
            }
            else -> PushupState.UP_POSITION
        }

        if (nextState != currentState) {
            if (pendingState == nextState) {
                pendingStateFrames++
            } else {
                pendingState = nextState
                pendingStateFrames = 1
            }

            if (pendingStateFrames >= DEBOUNCE_FRAMES) {
                when (nextState) {
                    PushupState.BOTTOM_POSITION -> {
                        currentState = PushupState.BOTTOM_POSITION
                        lastFeedback = "Open! Jump back to close"
                        stickyUpFeedback = false
                    }
                    PushupState.REP_COMPLETED -> {
                        val intervalOk = lastRepTimestampMs < 0L || (timestampMs - lastRepTimestampMs) >= MIN_REP_INTERVAL_MS
                        if (intervalOk) {
                            repCount++
                            lastRepTimestampMs = timestampMs
                            totalAttempts++
                            lockoutHits++
                            formScores.add(95)
                            lastFeedback = "Rep $repCount verified!"
                        } else {
                            lastFeedback = "Tempo too fast — control each rep"
                        }
                        stickyUpFeedback = true
                        currentState = PushupState.UP_POSITION
                    }
                    else -> {
                        currentState = PushupState.UP_POSITION
                    }
                }
                pendingState = null
                pendingStateFrames = 0
            }
        } else {
            pendingState = null
            pendingStateFrames = 0
            lastFeedback = when (currentState) {
                PushupState.UP_POSITION -> if (stickyUpFeedback) lastFeedback else "Jump out with arms overhead"
                PushupState.BOTTOM_POSITION -> "Arms overhead — jump feet together"
                else -> defaultReadyFeedback()
            }
        }

        return PushupTelemetry(
            repCount = repCount,
            rejectedReps = rejectedReps,
            state = currentState,
            confidence = confidence,
            framingOk = framingOk,
            elbowAngle = primaryAngle,
            bodyAlignmentAngle = bodyAngle,
            avgBottomElbowAngle = avgBottomElbowAngle,
            lockoutPercent = lockoutPercent,
            formScore = formScore,
            feedback = lastFeedback,
            landmarks = landmarks,
            error = null,
            exerciseType = exerciseType
        )
    }

    private fun nextCandidateState(elbowAngle: Float, aligned: Boolean): PushupState {
        val bottomThreshold = bottomAngleThreshold
        val upThreshold = upAngleThreshold
        val descendThreshold = descendStartThreshold
        val ascendThreshold = ascendStartThreshold

        return when (currentState) {
            PushupState.UP_POSITION -> {
                if (aligned && elbowAngle < descendThreshold) {
                    PushupState.DESCENDING
                } else {
                    PushupState.UP_POSITION
                }
            }
            PushupState.DESCENDING -> {
                if (elbowAngle <= bottomThreshold) {
                    PushupState.BOTTOM_POSITION
                } else if (elbowAngle >= upThreshold) {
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
                if (elbowAngle >= upThreshold) {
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
                if (currentState == PushupState.DESCENDING && lowestBottomInCycle < descendStartThreshold) {
                    rejectedReps++
                    totalAttempts++
                    formScores.add(55)
                    lastFeedback = "No rep — go deeper (${bottomAngleThreshold.toInt()}°)"
                    stickyUpFeedback = true
                } else {
                    lastFeedback = defaultReadyFeedback()
                    stickyUpFeedback = false
                }
                lowestBottomInCycle = 180f
                peakUpInCycle = elbowAngle
                currentState = PushupState.UP_POSITION
            }
            PushupState.DESCENDING -> {
                lowestBottomInCycle = minOf(lowestBottomInCycle, elbowAngle)
                lastFeedback = when (exerciseType) {
                    ExerciseType.SQUATS -> "Lowering into squat..."
                    ExerciseType.LUNGES -> "Lowering into lunge..."
                    else -> "Lowering..."
                }
                stickyUpFeedback = false
                currentState = PushupState.DESCENDING
            }
            PushupState.BOTTOM_POSITION -> {
                lowestBottomInCycle = minOf(lowestBottomInCycle, elbowAngle)
                lastFeedback = when (exerciseType) {
                    ExerciseType.SQUATS, ExerciseType.LUNGES -> "Depth hit — drive up!"
                    else -> "Depth hit — press up!"
                }
                stickyUpFeedback = false
                currentState = PushupState.BOTTOM_POSITION
            }
            PushupState.ASCENDING -> {
                lastFeedback = when (exerciseType) {
                    ExerciseType.SQUATS, ExerciseType.LUNGES -> "Stand tall to lock out"
                    else -> "Lock out at the top"
                }
                stickyUpFeedback = false
                currentState = PushupState.ASCENDING
            }
            PushupState.REP_COMPLETED -> {
                val intervalOk = lastRepTimestampMs < 0L || (timestampMs - lastRepTimestampMs) >= MIN_REP_INTERVAL_MS
                if (intervalOk) {
                    repCount++
                    lastRepTimestampMs = timestampMs
                    totalAttempts++
                    if (peakUpInCycle >= upAngleThreshold) {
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
            lastFeedback = if (exerciseType == ExerciseType.KNEE_PUSH_UPS) {
                "Keep hips steady from shoulders to knees"
            } else {
                "Brace core — keep plank straight"
            }
            return
        }
        lastFeedback = when (currentState) {
            PushupState.UP_POSITION -> if (stickyUpFeedback) lastFeedback else defaultReadyFeedback()
            PushupState.DESCENDING -> when (exerciseType) {
                ExerciseType.SQUATS -> "Keep squatting to parallel"
                ExerciseType.LUNGES -> "Keep lowering back knee"
                else -> "Keep lowering to ${depthGateAngle.toInt()}°"
            }
            PushupState.BOTTOM_POSITION -> when (exerciseType) {
                ExerciseType.SQUATS, ExerciseType.LUNGES -> "Depth reached — drive up"
                else -> "Depth reached — press up"
            }
            PushupState.ASCENDING -> when (exerciseType) {
                ExerciseType.SQUATS, ExerciseType.LUNGES -> "Drive to full standing lockout"
                else -> "Drive to full lockout"
            }
            PushupState.REP_COMPLETED -> "Rep $repCount verified!"
        }
    }

    private fun defaultReadyFeedback(): String = when (exerciseType) {
        ExerciseType.PUSH_UPS -> "Ready — lower chest to ${depthGateAngle.toInt()}°"
        ExerciseType.KNEE_PUSH_UPS -> "Ready — lower chest from knees to ${depthGateAngle.toInt()}°"
        ExerciseType.SQUATS -> "Ready — squat until thighs hit parallel"
        ExerciseType.LUNGES -> "Ready — step and lower back knee"
        ExerciseType.JUMPING_JACKS -> "Ready — jump with arms overhead"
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
        lastFeedback = defaultReadyFeedback()
        stickyUpFeedback = false
    }
}

