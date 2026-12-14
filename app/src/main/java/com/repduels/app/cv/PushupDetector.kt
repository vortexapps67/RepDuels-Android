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

class PushupDetector(
    private val context: Context,
    private val modelAssetName: String = DEFAULT_MODEL_ASSET,
    initialTargetFps: Int = 60,
    initialDepthGateAngle: Float = 90f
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

        private const val MIN_VISIBILITY = 0.45f
    }

    private val stateMachine = PushupStateMachine(initialDepthGateAngle)

    private val _telemetry = MutableStateFlow(PushupTelemetry())
    val telemetry: StateFlow<PushupTelemetry> = _telemetry.asStateFlow()

    @Volatile
    var targetFps: Int = initialTargetFps.coerceIn(15, 60)

    var depthGateAngle: Float
        get() = stateMachine.depthGateAngle
        set(value) {
            stateMachine.depthGateAngle = value
        }

    private var poseLandmarker: PoseLandmarker? = null
    private var initAttempted = false

    @Volatile
    private var lastProcessedFrameMs: Long = 0L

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
        analyzeFrame(imageProxy, closeWhenDone = true)
    }

    /**
     * Analyzes a CameraX ImageProxy without necessarily closing it, so callers
     * can forward the same ImageProxy to WebRTCManager.pushCameraFrame() before closing.
     */
    fun analyzeFrame(imageProxy: ImageProxy, closeWhenDone: Boolean = false) {
        try {
            val landmarker = poseLandmarker ?: return
            val nowMs = SystemClock.uptimeMillis()
            val minIntervalMs = if (targetFps <= 30) 33L else 16L
            if (lastProcessedFrameMs > 0L && (nowMs - lastProcessedFrameMs) < minIntervalMs) {
                return
            }
            lastProcessedFrameMs = nowMs

            val bitmap = imageProxy.toBitmap()
            val rotation = imageProxy.imageInfo.rotationDegrees
            val uprightBitmap = if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            } else {
                bitmap
            }
            val mpImage = BitmapImageBuilder(uprightBitmap).build()
            landmarker.detectAsync(mpImage, nowMs)
        } catch (t: Throwable) {
            _telemetry.value = _telemetry.value.copy(
                error = "Frame analysis error: ${t.message}"
            )
        } finally {
            if (closeWhenDone) {
                imageProxy.close()
            }
        }
    }

    fun analyzeBitmap(bitmap: Bitmap, timestampMs: Long = SystemClock.uptimeMillis()) {
        val landmarker = poseLandmarker ?: return
        val minIntervalMs = if (targetFps <= 30) 33L else 16L
        if (lastProcessedFrameMs > 0L && (timestampMs - lastProcessedFrameMs) < minIntervalMs) {
            return
        }
        lastProcessedFrameMs = timestampMs
        runCatching {
            val mpImage = BitmapImageBuilder(bitmap).build()
            landmarker.detectAsync(mpImage, timestampMs)
        }.onFailure { t ->
            _telemetry.value = _telemetry.value.copy(
                error = "Frame analysis error: ${t.message}"
            )
        }
    }

    private fun processResult(result: PoseLandmarkerResult) {
        val pose = result.landmarks().firstOrNull()
        if (pose == null || pose.size <= RIGHT_ANKLE) {
            _telemetry.value = _telemetry.value.copy(
                framingOk = false,
                confidence = 0f,
                feedback = "Step into frame so full body is visible",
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
                feedback = "Adjust camera so shoulders-to-ankles are visible",
                landmarks = tracked
            )
            return
        }

        val rawElbowAngle = PushupStateMachine.calculateAngle(shoulder, elbow, wrist)
        val rawBodyAngle = PushupStateMachine.calculateAngle(shoulder, hip, ankle)

        _telemetry.value = stateMachine.evaluate(
            rawElbowAngle = rawElbowAngle,
            rawBodyAngle = rawBodyAngle,
            timestampMs = SystemClock.uptimeMillis(),
            confidence = confidence,
            framingOk = true,
            landmarks = tracked
        )
    }

    private fun avgVisibility(map: Map<Int, NormalizedPoint>, vararg indices: Int): Float {
        val values = indices.toList().mapNotNull { map[it]?.visibility }
        return if (values.isEmpty()) 0f else values.average().toFloat()
    }

    fun reset() {
        stateMachine.reset()
        lastProcessedFrameMs = 0L
        val existingError = _telemetry.value.error
        _telemetry.value = PushupTelemetry(error = existingError)
    }

    fun close() {
        runCatching { poseLandmarker?.close() }
        poseLandmarker = null
    }
}
