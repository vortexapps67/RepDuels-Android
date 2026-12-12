package com.repduels.app.cv

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.atan2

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
    val state: PushupState = PushupState.UP_POSITION,
    val confidence: Float = 0f,
    val framingOk: Boolean = false,
    val elbowAngle: Float = 180f,
    val bodyAlignmentAngle: Float = 180f,
    val landmarks: Map<Int, NormalizedPoint> = emptyMap(),
    val error: String? = null
)

class PushupDetector(
    private val context: Context,
    private val modelAssetName: String = DEFAULT_MODEL_ASSET
) : ImageAnalysis.Analyzer {

    companion object {
        const val DEFAULT_MODEL_ASSET = "pose_landmarker_lite.task"

        private const val LEFT_SHOULDER = 11
        private const val RIGHT_SHOULDER = 12
        private const val LEFT_ELBOW = 13
        private const val RIGHT_ELBOW = 14
        private const val LEFT_WRIST = 15
        private const val RIGHT_WRIST = 16
        private const val LEFT_HIP = 23
        private const val RIGHT_HIP = 24
        private const val LEFT_ANKLE = 27
        private const val RIGHT_ANKLE = 28

        private val TRACKED_INDICES = listOf(
            LEFT_SHOULDER, RIGHT_SHOULDER,
            LEFT_ELBOW, RIGHT_ELBOW,
            LEFT_WRIST, RIGHT_WRIST,
            LEFT_HIP, RIGHT_HIP,
            LEFT_ANKLE, RIGHT_ANKLE
        )

        private const val EMA_ALPHA = 0.35f
        private const val MIN_VISIBILITY = 0.45f
        private const val UP_ANGLE_THRESHOLD = 152f
        private const val DESCEND_START_THRESHOLD = 142f
        private const val BOTTOM_ANGLE_THRESHOLD = 95f
        private const val ASCEND_START_THRESHOLD = 105f
        private const val MIN_BODY_ALIGNMENT_ANGLE = 135f
        private const val DEBOUNCE_FRAMES = 2
        private const val MIN_REP_INTERVAL_MS = 450L
    }

    private val _telemetry = MutableStateFlow(PushupTelemetry())
    val telemetry: StateFlow<PushupTelemetry> = _telemetry.asStateFlow()

    private var poseLandmarker: PoseLandmarker? = null
    private var initAttempted = false

    private var smoothedElbowAngle: Float? = null
    private var smoothedBodyAngle: Float? = null
    private var currentState: PushupState = PushupState.UP_POSITION
    private var repCount: Int = 0
    private var lastRepTimestampMs: Long = 0L

    private var pendingState: PushupState? = null
    private var pendingStateFrames: Int = 0

    init {
        initializeLandmarker()
    }

    private fun initializeLandmarker() {
        if (initAttempted) return
        initAttempted = true
        try {
            val assetExists = runCatching {
                context.assets.open(modelAssetName).use { true }
            }.getOrDefault(false)

            if (!assetExists) {
                _telemetry.value = _telemetry.value.copy(
                    error = "Missing model asset '$modelAssetName' in app/src/main/assets/"
                )
                return
            }

            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(modelAssetName)
                .build()

            val options = PoseLandmarker.PoseLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumPoses(1)
                .setMinPoseDetectionConfidence(0.5f)
                .setMinPosePresenceConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .setResultListener { result, _ ->
                    processResult(result)
                }
                .setErrorListener { error ->
                    _telemetry.value = _telemetry.value.copy(
                        error = error.message ?: "PoseLandmarker runtime error"
                    )
                }
                .build()

            poseLandmarker = PoseLandmarker.createFromOptions(context, options)
        } catch (t: Throwable) {
            _telemetry.value = _telemetry.value.copy(
                error = "Failed to initialize PoseLandmarker: ${t.message}"
            )
        }
    }

    override fun analyze(imageProxy: ImageProxy) {
        val landmarker = poseLandmarker
        if (landmarker == null) {
            imageProxy.close()
            return
        }

        try {
            val bitmap = imageProxy.toBitmap()
            val rotation = imageProxy.imageInfo.rotationDegrees
            val uprightBitmap = if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            } else {
                bitmap
            }
            val mpImage = BitmapImageBuilder(uprightBitmap).build()
            landmarker.detectAsync(mpImage, SystemClock.uptimeMillis())
        } catch (t: Throwable) {
            _telemetry.value = _telemetry.value.copy(
                error = "Frame analysis error: ${t.message}"
            )
        } finally {
            imageProxy.close()
        }
    }

    private fun processResult(result: PoseLandmarkerResult) {
        val pose = result.landmarks().firstOrNull()
        if (pose == null || pose.size <= RIGHT_ANKLE) {
            _telemetry.value = _telemetry.value.copy(
                framingOk = false,
                confidence = 0f,
                landmarks = emptyMap()
            )
            return
        }

        val tracked = HashMap<Int, NormalizedPoint>(TRACKED_INDICES.size)
        for (idx in TRACKED_INDICES) {
            val lm = pose[idx]
            val vis = lm.visibility().orElse(0f)
            tracked[idx] = NormalizedPoint(lm.x(), lm.y(), vis)
        }

        val leftScore = avgVisibility(tracked, LEFT_SHOULDER, LEFT_ELBOW, LEFT_WRIST, LEFT_HIP, LEFT_ANKLE)
        val rightScore = avgVisibility(tracked, RIGHT_SHOULDER, RIGHT_ELBOW, RIGHT_WRIST, RIGHT_HIP, RIGHT_ANKLE)
        val useLeft = leftScore >= rightScore

        val shoulder = tracked[if (useLeft) LEFT_SHOULDER else RIGHT_SHOULDER]!!
        val elbow = tracked[if (useLeft) LEFT_ELBOW else RIGHT_ELBOW]!!
        val wrist = tracked[if (useLeft) LEFT_WRIST else RIGHT_WRIST]!!
        val hip = tracked[if (useLeft) LEFT_HIP else RIGHT_HIP]!!
        val ankle = tracked[if (useLeft) LEFT_ANKLE else RIGHT_ANKLE]!!

        val confidence = listOf(shoulder, elbow, wrist, hip, ankle)
            .map { it.visibility }
            .average()
            .toFloat()

        val framingOk = listOf(shoulder, elbow, wrist, hip, ankle).all {
            it.visibility >= MIN_VISIBILITY && it.x in 0.02f..0.98f && it.y in 0.02f..0.98f
        }

        if (!framingOk) {
            _telemetry.value = _telemetry.value.copy(
                confidence = confidence,
                framingOk = false,
                landmarks = tracked
            )
            return
        }

        val rawElbowAngle = calculateAngle(shoulder, elbow, wrist)
        val rawBodyAngle = calculateAngle(shoulder, hip, ankle)

        val elbowAngle = ema(smoothedElbowAngle, rawElbowAngle).also { smoothedElbowAngle = it }
        val bodyAngle = ema(smoothedBodyAngle, rawBodyAngle).also { smoothedBodyAngle = it }

        val nextState = evaluateStateMachine(elbowAngle, bodyAngle)
        if (nextState != currentState) {
            if (pendingState == nextState) {
                pendingStateFrames++
            } else {
                pendingState = nextState
                pendingStateFrames = 1
            }

            if (pendingStateFrames >= DEBOUNCE_FRAMES) {
                transitionTo(nextState)
                pendingState = null
                pendingStateFrames = 0
            }
        } else {
            pendingState = null
            pendingStateFrames = 0
        }

        _telemetry.value = PushupTelemetry(
            repCount = repCount,
            state = currentState,
            confidence = confidence,
            framingOk = true,
            elbowAngle = elbowAngle,
            bodyAlignmentAngle = bodyAngle,
            landmarks = tracked,
            error = null
        )
    }

    private fun evaluateStateMachine(elbowAngle: Float, bodyAngle: Float): PushupState {
        val aligned = bodyAngle >= MIN_BODY_ALIGNMENT_ANGLE
        return when (currentState) {
            PushupState.UP_POSITION -> {
                if (aligned && elbowAngle < DESCEND_START_THRESHOLD) PushupState.DESCENDING
                else PushupState.UP_POSITION
            }
            PushupState.DESCENDING -> {
                if (elbowAngle <= BOTTOM_ANGLE_THRESHOLD) PushupState.BOTTOM_POSITION
                else if (elbowAngle >= UP_ANGLE_THRESHOLD) PushupState.UP_POSITION
                else PushupState.DESCENDING
            }
            PushupState.BOTTOM_POSITION -> {
                if (elbowAngle > ASCEND_START_THRESHOLD) PushupState.ASCENDING
                else PushupState.BOTTOM_POSITION
            }
            PushupState.ASCENDING -> {
                if (elbowAngle >= UP_ANGLE_THRESHOLD) PushupState.REP_COMPLETED
                else if (elbowAngle <= BOTTOM_ANGLE_THRESHOLD) PushupState.BOTTOM_POSITION
                else PushupState.ASCENDING
            }
            PushupState.REP_COMPLETED -> PushupState.UP_POSITION
        }
    }

    private fun transitionTo(nextState: PushupState) {
        if (nextState == PushupState.REP_COMPLETED) {
            val now = SystemClock.uptimeMillis()
            if (now - lastRepTimestampMs >= MIN_REP_INTERVAL_MS) {
                repCount++
                lastRepTimestampMs = now
            }
            currentState = PushupState.UP_POSITION
        } else {
            currentState = nextState
        }
    }

    private fun ema(prev: Float?, current: Float): Float {
        return if (prev == null) current else prev + EMA_ALPHA * (current - prev)
    }

    private fun avgVisibility(map: Map<Int, NormalizedPoint>, vararg indices: Int): Float {
        val values = indices.toList().mapNotNull { map[it]?.visibility }
        return if (values.isEmpty()) 0f else values.average().toFloat()
    }

    private fun calculateAngle(a: NormalizedPoint, b: NormalizedPoint, c: NormalizedPoint): Float {
        val radians = atan2((c.y - b.y).toDouble(), (c.x - b.x).toDouble()) -
            atan2((a.y - b.y).toDouble(), (a.x - b.x).toDouble())
        var angle = kotlin.math.abs(radians * 180.0 / PI).toFloat()
        if (angle > 180f) angle = 360f - angle
        return angle
    }

    fun reset() {
        repCount = 0
        currentState = PushupState.UP_POSITION
        smoothedElbowAngle = null
        smoothedBodyAngle = null
        pendingState = null
        pendingStateFrames = 0
        lastRepTimestampMs = 0L
        _telemetry.value = PushupTelemetry()
    }

    fun close() {
        poseLandmarker?.close()
        poseLandmarker = null
    }
}
