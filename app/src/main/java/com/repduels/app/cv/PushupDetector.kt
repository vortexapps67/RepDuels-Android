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
import com.repduels.app.data.ExerciseType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

class PushupDetector(
    private val context: Context,
    private val modelAssetName: String = DEFAULT_MODEL_ASSET,
    initialTargetFps: Int = 60,
    initialDepthGateAngle: Float = 90f,
    initialExerciseType: ExerciseType = ExerciseType.PUSH_UPS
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
        private const val LEFT_KNEE = 25
        private const val RIGHT_KNEE = 26
        private const val LEFT_ANKLE = 27
        private const val RIGHT_ANKLE = 28

        private val TRACKED_INDICES = listOf(
            LEFT_SHOULDER, RIGHT_SHOULDER,
            LEFT_ELBOW, RIGHT_ELBOW,
            LEFT_WRIST, RIGHT_WRIST,
            LEFT_HIP, RIGHT_HIP,
            LEFT_KNEE, RIGHT_KNEE,
            LEFT_ANKLE, RIGHT_ANKLE
        )

        private const val MIN_VISIBILITY = 0.45f
    }

    private val stateMachine = PushupStateMachine(initialDepthGateAngle, initialExerciseType)

    private val _telemetry = MutableStateFlow(PushupTelemetry(exerciseType = initialExerciseType))
    val telemetry: StateFlow<PushupTelemetry> = _telemetry.asStateFlow()

    @Volatile
    var targetFps: Int = initialTargetFps.coerceIn(15, 60)

    var depthGateAngle: Float
        get() = stateMachine.depthGateAngle
        set(value) {
            stateMachine.depthGateAngle = value
        }

    var exerciseType: ExerciseType
        get() = stateMachine.exerciseType
        set(value) {
            if (stateMachine.exerciseType != value) {
                stateMachine.exerciseType = value
                _telemetry.value = PushupTelemetry(
                    error = _telemetry.value.error,
                    exerciseType = value
                )
            }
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

        val nowMs = SystemClock.uptimeMillis()
        when (stateMachine.exerciseType) {
            ExerciseType.PUSH_UPS -> processPushUp(tracked, nowMs, relaxedKneeAlignment = false)
            ExerciseType.KNEE_PUSH_UPS -> processPushUp(tracked, nowMs, relaxedKneeAlignment = true)
            ExerciseType.SQUATS -> processSquat(tracked, nowMs)
            ExerciseType.LUNGES -> processLunge(tracked, nowMs)
            ExerciseType.JUMPING_JACKS -> processJumpingJack(tracked, nowMs)
        }
    }

    private fun processPushUp(
        tracked: Map<Int, NormalizedPoint>,
        nowMs: Long,
        relaxedKneeAlignment: Boolean
    ) {
        val leftScore = avgVisibility(tracked, LEFT_SHOULDER, LEFT_ELBOW, LEFT_WRIST, LEFT_HIP, LEFT_ANKLE)
        val rightScore = avgVisibility(tracked, RIGHT_SHOULDER, RIGHT_ELBOW, RIGHT_WRIST, RIGHT_HIP, RIGHT_ANKLE)
        val useLeft = leftScore >= rightScore

        val shoulder = tracked[if (useLeft) LEFT_SHOULDER else RIGHT_SHOULDER]!!
        val elbow = tracked[if (useLeft) LEFT_ELBOW else RIGHT_ELBOW]!!
        val wrist = tracked[if (useLeft) LEFT_WRIST else RIGHT_WRIST]!!
        val hip = tracked[if (useLeft) LEFT_HIP else RIGHT_HIP]!!
        val knee = tracked[if (useLeft) LEFT_KNEE else RIGHT_KNEE]!!
        val ankle = tracked[if (useLeft) LEFT_ANKLE else RIGHT_ANKLE]!!

        val lowerAnchor = if (relaxedKneeAlignment && knee.visibility >= MIN_VISIBILITY) knee else ankle
        val requiredPoints = listOf(shoulder, elbow, wrist, hip, lowerAnchor)
        val confidence = requiredPoints.map { it.visibility }.average().toFloat()
        val framingOk = requiredPoints.all(::isPointFramed)

        if (!framingOk) {
            _telemetry.value = _telemetry.value.copy(
                confidence = confidence,
                framingOk = false,
                feedback = if (relaxedKneeAlignment) {
                    "Adjust camera so shoulders-to-knees are visible"
                } else {
                    "Adjust camera so shoulders-to-ankles are visible"
                },
                landmarks = tracked
            )
            return
        }

        val rawElbowAngle = PushupStateMachine.calculateAngle(shoulder, elbow, wrist)
        val rawBodyAngle = PushupStateMachine.calculateAngle(shoulder, hip, lowerAnchor)

        _telemetry.value = stateMachine.evaluate(
            rawElbowAngle = rawElbowAngle,
            rawBodyAngle = rawBodyAngle,
            timestampMs = nowMs,
            confidence = confidence,
            framingOk = true,
            landmarks = tracked
        )
    }

    private fun processSquat(tracked: Map<Int, NormalizedPoint>, nowMs: Long) {
        val leftScore = avgVisibility(tracked, LEFT_HIP, LEFT_KNEE, LEFT_ANKLE)
        val rightScore = avgVisibility(tracked, RIGHT_HIP, RIGHT_KNEE, RIGHT_ANKLE)
        val useLeft = leftScore >= rightScore

        val hip = tracked[if (useLeft) LEFT_HIP else RIGHT_HIP]!!
        val knee = tracked[if (useLeft) LEFT_KNEE else RIGHT_KNEE]!!
        val ankle = tracked[if (useLeft) LEFT_ANKLE else RIGHT_ANKLE]!!
        val required = listOf(hip, knee, ankle)
        val confidence = required.map { it.visibility }.average().toFloat()

        if (!required.all(::isPointFramed)) {
            _telemetry.value = _telemetry.value.copy(
                confidence = confidence,
                framingOk = false,
                feedback = "Step back so hips, knees, and ankles are visible",
                landmarks = tracked
            )
            return
        }

        val kneeAngle = PushupStateMachine.calculateAngle(hip, knee, ankle)
        _telemetry.value = stateMachine.evaluate(
            rawElbowAngle = kneeAngle,
            rawBodyAngle = 180f,
            timestampMs = nowMs,
            confidence = confidence,
            framingOk = true,
            landmarks = tracked
        )
    }

    private fun processLunge(tracked: Map<Int, NormalizedPoint>, nowMs: Long) {
        val leftHip = tracked[LEFT_HIP]!!
        val leftKnee = tracked[LEFT_KNEE]!!
        val leftAnkle = tracked[LEFT_ANKLE]!!
        val rightHip = tracked[RIGHT_HIP]!!
        val rightKnee = tracked[RIGHT_KNEE]!!
        val rightAnkle = tracked[RIGHT_ANKLE]!!

        val leftFramed = listOf(leftHip, leftKnee, leftAnkle).all(::isPointFramed)
        val rightFramed = listOf(rightHip, rightKnee, rightAnkle).all(::isPointFramed)

        if (!leftFramed && !rightFramed) {
            val confidence = listOf(leftHip, leftKnee, leftAnkle, rightHip, rightKnee, rightAnkle)
                .map { it.visibility }.average().toFloat()
            _telemetry.value = _telemetry.value.copy(
                confidence = confidence,
                framingOk = false,
                feedback = "Step back so both legs are visible for lunges",
                landmarks = tracked
            )
            return
        }

        val kneeAngle = when {
            leftFramed && rightFramed -> minOf(
                PushupStateMachine.calculateAngle(leftHip, leftKnee, leftAnkle),
                PushupStateMachine.calculateAngle(rightHip, rightKnee, rightAnkle)
            )
            leftFramed -> PushupStateMachine.calculateAngle(leftHip, leftKnee, leftAnkle)
            else -> PushupStateMachine.calculateAngle(rightHip, rightKnee, rightAnkle)
        }
        val confidence = listOf(leftHip, leftKnee, leftAnkle, rightHip, rightKnee, rightAnkle)
            .map { it.visibility }.average().toFloat()

        _telemetry.value = stateMachine.evaluate(
            rawElbowAngle = kneeAngle,
            rawBodyAngle = 180f,
            timestampMs = nowMs,
            confidence = confidence,
            framingOk = true,
            landmarks = tracked
        )
    }

    private fun processJumpingJack(tracked: Map<Int, NormalizedPoint>, nowMs: Long) {
        val leftShoulder = tracked[LEFT_SHOULDER]!!
        val rightShoulder = tracked[RIGHT_SHOULDER]!!
        val leftWrist = tracked[LEFT_WRIST]!!
        val rightWrist = tracked[RIGHT_WRIST]!!
        val leftAnkle = tracked[LEFT_ANKLE]!!
        val rightAnkle = tracked[RIGHT_ANKLE]!!

        val required = listOf(leftShoulder, rightShoulder, leftWrist, rightWrist, leftAnkle, rightAnkle)
        val confidence = required.map { it.visibility }.average().toFloat()

        if (!required.all(::isPointFramed)) {
            _telemetry.value = _telemetry.value.copy(
                confidence = confidence,
                framingOk = false,
                feedback = "Frame full body from wrists overhead to ankles",
                landmarks = tracked
            )
            return
        }

        val wristsAboveShoulders = leftWrist.y < leftShoulder.y && rightWrist.y < rightShoulder.y
        val shoulderWidth = abs(leftShoulder.x - rightShoulder.x).coerceAtLeast(0.05f)
        val ankleSpread = abs(leftAnkle.x - rightAnkle.x)
        val wideAnkleSpread = ankleSpread > shoulderWidth * 1.35f
        val closedAnkles = ankleSpread <= shoulderWidth * 1.15f

        _telemetry.value = stateMachine.evaluateJumpingJack(
            wristsAboveShoulders = wristsAboveShoulders,
            wideAnkleSpread = wideAnkleSpread,
            closedAnkles = closedAnkles,
            timestampMs = nowMs,
            confidence = confidence,
            framingOk = true,
            landmarks = tracked
        )
    }

    private fun isPointFramed(point: NormalizedPoint): Boolean =
        point.visibility >= MIN_VISIBILITY && point.x in 0.02f..0.98f && point.y in 0.02f..0.98f

    private fun avgVisibility(map: Map<Int, NormalizedPoint>, vararg indices: Int): Float {
        val values = indices.toList().mapNotNull { map[it]?.visibility }
        return if (values.isEmpty()) 0f else values.average().toFloat()
    }

    fun reset() {
        stateMachine.reset()
        lastProcessedFrameMs = 0L
        val existingError = _telemetry.value.error
        _telemetry.value = PushupTelemetry(
            error = existingError,
            exerciseType = stateMachine.exerciseType
        )
    }

    fun close() {
        runCatching { poseLandmarker?.close() }
        poseLandmarker = null
    }
}

