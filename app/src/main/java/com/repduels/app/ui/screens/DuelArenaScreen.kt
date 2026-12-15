package com.repduels.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.repduels.app.cv.NormalizedPoint
import com.repduels.app.cv.PushupDetector
import com.repduels.app.data.DuelRoom
import com.repduels.app.data.ExerciseType
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.multiplayer.DuelRoomManager
import com.repduels.app.multiplayer.WebRTCManager
import com.repduels.app.ui.components.PrimaryButton
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.theme.Alabaster
import com.repduels.app.ui.theme.Espresso
import com.repduels.app.ui.theme.EspressoBorder
import com.repduels.app.ui.theme.EspressoSurface
import com.repduels.app.ui.theme.MonoMedium
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.Ochre
import com.repduels.app.ui.theme.OnEspresso
import com.repduels.app.ui.theme.Primary
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.StoneBorder
import com.repduels.app.ui.theme.Success
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoTrack
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.roundToInt

private val SKELETON_EDGES = listOf(
    11 to 13, 13 to 15, // Left arm
    12 to 14, 14 to 16, // Right arm
    11 to 12,           // Shoulders
    11 to 23, 12 to 24, // Torso
    23 to 24,           // Hips
    23 to 27, 24 to 28  // Legs
)

@Composable
fun DuelArenaScreen(
    roomId: String,
    onMatchFinished: (roomId: String) -> Unit,
    onExitDuel: () -> Unit,
    initialExerciseType: ExerciseType = ExerciseType.PUSH_UPS,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val prefs by PreferencesRepository.preferences.collectAsState()
    val currentUid = FirebaseRepository.currentUser?.uid.orEmpty().ifBlank { "local_athlete" }

    var hasCameraPermission by remember {
        mutableStateOf(
            runCatching {
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
            }.getOrDefault(false)
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var selectedSoloExercise by remember(roomId, initialExerciseType) {
        mutableStateOf(initialExerciseType)
    }

    val pushupDetector = remember {
        PushupDetector(
            context = context,
            initialTargetFps = prefs.fpsCap,
            initialDepthGateAngle = prefs.depthGateAngle,
            initialExerciseType = initialExerciseType
        )
    }
    val telemetry by pushupDetector.telemetry.collectAsState()

    LaunchedEffect(prefs.fpsCap, prefs.depthGateAngle) {
        pushupDetector.targetFps = prefs.fpsCap
        pushupDetector.depthGateAngle = prefs.depthGateAngle
    }

    val duelRoomManager = remember(roomId, currentUid) { DuelRoomManager(roomId, currentUid) }
    var roomState by remember { mutableStateOf<DuelRoom?>(null) }

    val activeExercise = remember(roomState?.exerciseType, roomState?.exercise, selectedSoloExercise, duelRoomManager.isOfflineOrSolo) {
        if (duelRoomManager.isOfflineOrSolo) {
            selectedSoloExercise
        } else {
            val fromRoomType = roomState?.exerciseType?.takeIf { it.isNotBlank() }
            val fromRoomLegacy = roomState?.exercise?.takeIf { it.isNotBlank() }
            when {
                fromRoomType != null && fromRoomType != ExerciseType.PUSH_UPS.name -> ExerciseType.fromName(fromRoomType)
                fromRoomLegacy != null && !fromRoomLegacy.equals("pushups", ignoreCase = true) -> ExerciseType.fromName(fromRoomLegacy)
                else -> selectedSoloExercise
            }
        }
    }

    LaunchedEffect(activeExercise) {
        pushupDetector.exerciseType = activeExercise
    }
    var countdownSeconds by remember { mutableIntStateOf(DuelRoomManager.COUNTDOWN_SECONDS) }
    var matchSecondsRemaining by remember { mutableIntStateOf(90) }
    var hasCompleted by remember(roomId) { mutableStateOf(false) }

    var remoteConnected by remember { mutableStateOf(false) }
    var remoteRenderer by remember { mutableStateOf<SurfaceViewRenderer?>(null) }
    var remoteVideoTrack by remember { mutableStateOf<VideoTrack?>(null) }

    var lastRepCount by remember { mutableIntStateOf(0) }
    var lastRejectedCount by remember { mutableIntStateOf(0) }
    var lastSpokenCountdown by remember { mutableIntStateOf(-1) }
    var activeStartMs by remember { mutableLongStateOf(0L) }
    var peakPaceRpm by remember { mutableIntStateOf(0) }

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75) }.getOrNull()
    }
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        runCatching {
            var instance: TextToSpeech? = null
            instance = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    runCatching { instance?.language = Locale.US }
                    ttsReady = true
                }
            }
            instance
        }.getOrNull()
    }

    val remoteUid = roomState?.participants?.keys?.firstOrNull { it != currentUid && it != "ghost" }.orEmpty()
    val hostUid = roomState?.hostUid.orEmpty()
    val webRTCManager = remember(roomId, remoteUid, duelRoomManager.isOfflineOrSolo, hostUid) {
        if (!duelRoomManager.isOfflineOrSolo && remoteUid.isNotBlank() && currentUid.isNotBlank()) {
            val isOfferer = if (hostUid.isNotBlank()) hostUid == currentUid else currentUid < remoteUid
            WebRTCManager(
                context = context,
                roomId = roomId,
                localUid = currentUid,
                remoteUid = remoteUid,
                isOfferer = isOfferer,
                onRemoteVideoTrack = { track ->
                    remoteVideoTrack = track
                    remoteConnected = true
                    runCatching { remoteRenderer?.let { track.addSink(it) } }
                }
            )
        } else {
            null
        }
    }

    LaunchedEffect(webRTCManager, prefs.lowBandwidthHud) {
        webRTCManager?.isPaused = prefs.lowBandwidthHud
    }

    LaunchedEffect(webRTCManager) {
        webRTCManager?.initialize()
    }

    // Observe room state (online RTDB or offline ghost room)
    LaunchedEffect(roomId, currentUid) {
        duelRoomManager.startServerTimeSync()
        duelRoomManager.observeRoom().collectLatest { room ->
            roomState = room
        }
    }

    // Periodic timer tick for countdown, active clock, and offline ghost pace
    LaunchedEffect(roomId, roomState?.status, roomState?.startedAt, roomState?.startTime) {
        val room = roomState ?: return@LaunchedEffect
        if (room.status == "finished") return@LaunchedEffect
        while (true) {
            val latest = roomState ?: break
            duelRoomManager.tickOfflineGhostAndTimers()
            if (latest.status == "countdown") {
                duelRoomManager.activateIfReady()
                countdownSeconds = duelRoomManager.computeCountdownRemainingSeconds(latest)
            } else if (latest.status == "active") {
                if (activeStartMs == 0L) activeStartMs = System.currentTimeMillis()
                matchSecondsRemaining = duelRoomManager.computeMatchRemainingSeconds(latest)
                if (!duelRoomManager.isOfflineOrSolo && matchSecondsRemaining <= 0) {
                    duelRoomManager.setRoomStatus("finished")
                    break
                }
            } else {
                matchSecondsRemaining = latest.resolvedDurationSeconds()
            }
            if (latest.status == "finished") break
            delay(500L)
        }
    }

    // Countdown voice / audio cues
    LaunchedEffect(roomState?.status, countdownSeconds, prefs.countdownVoice) {
        if (roomState?.status == "countdown" && prefs.countdownVoice && countdownSeconds != lastSpokenCountdown) {
            lastSpokenCountdown = countdownSeconds
            val spoken = if (countdownSeconds <= 0) "Go" else countdownSeconds.toString()
            if (ttsReady && tts != null) {
                runCatching { tts.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "cd_$countdownSeconds") }
            } else {
                runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 120) }
            }
        } else if (roomState?.status == "active" && lastSpokenCountdown != 0 && prefs.countdownVoice) {
            lastSpokenCountdown = 0
            if (ttsReady && tts != null) {
                runCatching { tts.speak("Begin", TextToSpeech.QUEUE_FLUSH, null, "cd_begin") }
            } else {
                runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 180) }
            }
        }
    }

    // Haptics + rep sync on verified rep increment
    LaunchedEffect(telemetry.repCount, roomState?.status) {
        if (telemetry.repCount > lastRepCount) {
            lastRepCount = telemetry.repCount
            if (prefs.hapticRepTick) {
                runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
            }
            if (activeStartMs > 0L) {
                val elapsedMin = ((System.currentTimeMillis() - activeStartMs) / 60_000f).coerceAtLeast(0.05f)
                val currentRpm = (telemetry.repCount / elapsedMin).roundToInt().coerceIn(0, 140)
                peakPaceRpm = max(peakPaceRpm, currentRpm)
            }
        }
        if (roomState?.status == "active") {
            duelRoomManager.syncRepCount(telemetry.repCount, telemetry.formScore)
        }
    }

    // Rejection alert tone
    LaunchedEffect(telemetry.rejectedReps) {
        if (telemetry.rejectedReps > lastRejectedCount) {
            lastRejectedCount = telemetry.rejectedReps
            if (prefs.rejectionAlertTone) {
                runCatching { toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 160) }
            }
        }
    }

    // Complete & persist once when finished
    LaunchedEffect(roomState?.status) {
        val room = roomState ?: return@LaunchedEffect
        if (room.status == "finished" && !hasCompleted) {
            hasCompleted = true
            duelRoomManager.completeDuelAndPersist(
                room = room,
                avgElbowAngle = if (telemetry.avgBottomElbowAngle > 0f) telemetry.avgBottomElbowAngle else prefs.depthGateAngle,
                lockoutPercent = telemetry.lockoutPercent,
                rejectedReps = telemetry.rejectedReps,
                peakPaceRpm = peakPaceRpm
            )
            onMatchFinished(roomId)
        }
    }

    DisposableEffect(webRTCManager) {
        onDispose {
            webRTCManager?.dispose()
        }
    }

    DisposableEffect(roomId) {
        onDispose {
            pushupDetector.close()
            duelRoomManager.stop()
            runCatching { remoteRenderer?.release() }
            runCatching { toneGenerator?.release() }
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
        }
    }

    val room = roomState
    val status = room?.status ?: "waiting"
    val targetReps = room?.targetReps?.takeIf { it > 0 } ?: prefs.targetReps
    val localParticipant = room?.participants?.get(currentUid)
    val remoteParticipant = room?.participants?.entries
        ?.firstOrNull { it.key != currentUid }
        ?.value

    val isOnlineHud = !duelRoomManager.isOfflineOrSolo
    val localReps = if (status == "active" || status == "finished") telemetry.repCount else (localParticipant?.reps ?: telemetry.repCount)
    val oppReps = remoteParticipant?.reps ?: 0
    val localPct = ((localReps.toFloat() / targetReps.coerceAtLeast(1)) * 100f).roundToInt().coerceIn(0, 100)
    val oppPct = ((oppReps.toFloat() / targetReps.coerceAtLeast(1)) * 100f).roundToInt().coerceIn(0, 100)

    val timerBadgeText = when (status) {
        "countdown" -> "START IN ${countdownSeconds}S"
        "active" -> String.format(Locale.US, "%02d:%02d LEFT", matchSecondsRemaining / 60, matchSecondsRemaining % 60)
        "finished" -> "FINISHED"
        else -> String.format(Locale.US, "%02d:%02d READY", (room?.resolvedDurationSeconds() ?: 90) / 60, (room?.resolvedDurationSeconds() ?: 90) % 60)
    }

    val latestWebRtc by rememberUpdatedState(webRTCManager)
    val latestLowBandwidth by rememberUpdatedState(prefs.lowBandwidthHud)

    val animatedReps by animateFloatAsState(
        targetValue = localReps.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "hudReps"
    )

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(14.dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Espresso)
    ) {
        // Full-bleed CameraX Viewfinder + Pose Skeleton Canvas
        if (hasCameraPermission) {
            SinglePipelineCameraFeed(
                pushupDetector = pushupDetector,
                landmarks = telemetry.landmarks,
                lifecycleOwner = lifecycleOwner,
                onForwardImageProxy = { imageProxy ->
                    if (!latestLowBandwidth) {
                        latestWebRtc?.pushCameraFrame(imageProxy)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(EspressoSurface),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VideocamOff,
                        contentDescription = null,
                        tint = StoneBorder,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Camera access required for on-device pose tracking",
                        style = MaterialTheme.typography.titleMedium,
                        color = OnEspresso,
                        textAlign = TextAlign.Center
                    )
                    PrimaryButton(
                        label = "ENABLE CAMERA",
                        icon = Icons.Outlined.Videocam,
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        fullWidth = false
                    )
                }
            }
        }

        // Warm Espresso Scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Espresso.copy(alpha = 0.36f))
        )

        // Gallery Corner Reticles
        CornerReticle(
            top = true,
            left = true,
            color = Primary,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(14.dp)
        )
        CornerReticle(
            top = true,
            left = false,
            color = Primary,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(14.dp)
        )
        CornerReticle(
            top = false,
            left = true,
            color = Alabaster.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(14.dp)
        )
        CornerReticle(
            top = false,
            left = false,
            color = Alabaster.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(14.dp)
        )

        // Foreground HUD
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Frosted Telemetry Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HudFrostedPill(
                    text = if (telemetry.framingOk) "POSE LOCKED" else "CALIBRATING",
                    dotColor = if (telemetry.framingOk) Primary else Ochre,
                    blurModifier = blurModifier
                )
                HudFrostedPill(
                    text = if (isOnlineHud) "ONLINE 1V1" else "OFFLINE GHOST",
                    blurModifier = blurModifier
                )
                HudFrostedPill(
                    text = timerBadgeText,
                    textColor = if (status == "active" && matchSecondsRemaining <= 10) Primary else OnEspresso,
                    blurModifier = blurModifier
                )
            }

            // Optional Remote WebRTC PiP in top-right below bar
            if (isOnlineHud && !prefs.lowBandwidthHud && remoteUid.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .size(width = 96.dp, height = 128.dp)
                        .clip(RepDuelsShapes.Medium)
                        .background(EspressoSurface)
                        .border(1.dp, if (remoteConnected) Primary else EspressoBorder, RepDuelsShapes.Medium)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).also { renderer ->
                                runCatching {
                                    webRTCManager?.getEglBaseContext()?.let { egl ->
                                        renderer.init(egl, null)
                                    }
                                    renderer.setMirror(true)
                                    remoteRenderer = renderer
                                    remoteVideoTrack?.addSink(renderer)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        text = if (remoteConnected) "LIVE" else "SYNC",
                        style = MonoSmall,
                        color = OnEspresso,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .background(Espresso.copy(alpha = 0.7f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // Center Serif Rep Counter + Form Pill
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (status == "countdown") {
                        "GET IN ${activeExercise.shortLabel.uppercase()} POSITION"
                    } else {
                        "VERIFIED ${activeExercise.shortLabel.uppercase()}"
                    },
                    style = MonoSmall,
                    color = OnEspresso
                )

                if (status == "waiting" && duelRoomManager.isOfflineOrSolo) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        ExerciseType.entries.forEach { ex ->
                            val isSelected = activeExercise == ex
                            Surface(
                                modifier = Modifier
                                    .clip(RepDuelsShapes.Full)
                                    .clickable { selectedSoloExercise = ex }
                                    .border(
                                        1.dp,
                                        if (isSelected) Primary else Alabaster.copy(alpha = 0.25f),
                                        RepDuelsShapes.Full
                                    ),
                                shape = RepDuelsShapes.Full,
                                color = if (isSelected) Primary else Espresso.copy(alpha = 0.72f)
                            ) {
                                Text(
                                    text = ex.shortLabel.uppercase(),
                                    style = MonoSmall,
                                    color = OnEspresso,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .border(1.dp, Alabaster.copy(alpha = 0.22f), RepDuelsShapes.Large),
                    shape = RepDuelsShapes.Large,
                    color = Espresso.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = OnEspresso)) {
                                append(animatedReps.roundToInt().toString())
                            }
                            withStyle(SpanStyle(color = Primary, fontStyle = FontStyle.Italic)) {
                                append("/$targetReps")
                            }
                        },
                        style = MaterialTheme.typography.displayLarge,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 14.dp)
                    )
                }

                StatusPill(
                    text = "${telemetry.feedback.uppercase()} · ${telemetry.formScore}% FORM",
                    containerColor = Espresso.copy(alpha = 0.82f),
                    contentColor = OnEspresso,
                    dotColor = if (telemetry.framingOk) Success else Ochre
                )
            }

            // Bottom Frosted Dual Progress Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Alabaster.copy(alpha = 0.20f), RepDuelsShapes.Large),
                shape = RepDuelsShapes.Large,
                color = Espresso.copy(alpha = 0.78f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // YOU Progress
                    DualProgressRow(
                        leftLabel = "YOU: $localReps/$targetReps",
                        rightLabel = "$localPct% · ${peakPaceRpm} RPM",
                        progress = (localReps.toFloat() / targetReps.coerceAtLeast(1)).coerceIn(0f, 1f),
                        barColor = Primary,
                        textColor = OnEspresso
                    )

                    // OPPONENT / GHOST Progress
                    val oppTitle = if (isOnlineHud) {
                        remoteParticipant?.resolvedName()?.uppercase() ?: "OPPONENT"
                    } else {
                        "LOCAL GHOST PB"
                    }
                    DualProgressRow(
                        leftLabel = "$oppTitle: $oppReps/$targetReps",
                        rightLabel = if (isOnlineHud) "$oppPct% · LIVE" else "$oppPct% · PACED",
                        progress = (oppReps.toFloat() / targetReps.coerceAtLeast(1)).coerceIn(0f, 1f),
                        barColor = Alabaster,
                        textColor = StoneBorder
                    )

                    // Controls Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (status == "waiting") {
                            val isReady = localParticipant?.ready == true
                            PrimaryButton(
                                label = if (isReady) "WAITING FOR OPPONENT..." else "READY & START ↗",
                                enabled = !isReady,
                                icon = if (isReady) Icons.Outlined.CheckCircle else Icons.Outlined.PlayArrow,
                                onClick = {
                                    scope.launch { duelRoomManager.setReady(true) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        } else if (status == "active") {
                            PrimaryButton(
                                label = "FINISH SET & RESULT ↗",
                                onClick = {
                                    scope.launch {
                                        if (!hasCompleted) {
                                            hasCompleted = true
                                            val currentRoom = room ?: return@launch
                                            val updatedParticipants = currentRoom.participants.toMutableMap()
                                            updatedParticipants[currentUid]?.let { me ->
                                                updatedParticipants[currentUid] = me.copy(
                                                    reps = max(me.reps, telemetry.repCount),
                                                    formScore = telemetry.formScore
                                                )
                                            }
                                            val finalized = currentRoom.copy(
                                                status = "finished",
                                                endedAt = duelRoomManager.estimatedServerTimeMs(),
                                                participants = updatedParticipants
                                            )
                                            duelRoomManager.setRoomStatus("finished")
                                            duelRoomManager.completeDuelAndPersist(
                                                room = finalized,
                                                avgElbowAngle = if (telemetry.avgBottomElbowAngle > 0f) telemetry.avgBottomElbowAngle else prefs.depthGateAngle,
                                                lockoutPercent = telemetry.lockoutPercent,
                                                rejectedReps = telemetry.rejectedReps,
                                                peakPaceRpm = peakPaceRpm
                                            )
                                            onMatchFinished(roomId)
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .border(1.dp, EspressoBorder, RepDuelsShapes.Full),
                                shape = RepDuelsShapes.Full,
                                color = EspressoSurface
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "STARTING IN ${countdownSeconds}S...",
                                        style = MonoSmall,
                                        color = Primary
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RepDuelsShapes.Full)
                                .clickable {
                                    scope.launch {
                                        if (status == "active") {
                                            duelRoomManager.setRoomStatus("finished")
                                        }
                                        onExitDuel()
                                    }
                                }
                                .border(1.dp, EspressoBorder, RepDuelsShapes.Full),
                            shape = RepDuelsShapes.Full,
                            color = EspressoSurface
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Exit duel",
                                    tint = OnEspresso,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (status == "active") "FORFEIT" else "EXIT",
                                    style = MonoSmall,
                                    color = OnEspresso
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudFrostedPill(
    text: String,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    textColor: Color = OnEspresso,
    blurModifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RepDuelsShapes.Full)
            .border(1.dp, Alabaster.copy(alpha = 0.2f), RepDuelsShapes.Full)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(blurModifier)
                .background(Espresso.copy(alpha = 0.72f))
        )
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RepDuelsShapes.Circle)
                        .background(dotColor)
                )
            }
            Text(
                text = text,
                style = MonoSmall,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DualProgressRow(
    leftLabel: String,
    rightLabel: String,
    progress: Float,
    barColor: Color,
    textColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = leftLabel,
                style = MonoSmall,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = rightLabel,
                style = MonoSmall,
                color = textColor,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RepDuelsShapes.Full)
                .background(EspressoSurface)
                .border(1.dp, EspressoBorder, RepDuelsShapes.Full)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(8.dp)
                    .clip(RepDuelsShapes.Full)
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun CornerReticle(
    top: Boolean,
    left: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(24.dp)) {
        val stroke = 4f
        val len = size.minDimension
        val xStart = if (left) 0f else len
        val xEnd = if (left) len else 0f
        val yStart = if (top) 0f else len
        val yEnd = if (top) len else 0f
        drawLine(color = color, start = Offset(xStart, yStart), end = Offset(xEnd, yStart), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(xStart, yStart), end = Offset(xStart, yEnd), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

@Composable
private fun SinglePipelineCameraFeed(
    pushupDetector: PushupDetector,
    landmarks: Map<Int, NormalizedPoint>,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onForwardImageProxy: (androidx.camera.core.ImageProxy) -> Unit,
    modifier: Modifier = Modifier
) {
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val latestForward by rememberUpdatedState(onForwardImageProxy)

    DisposableEffect(Unit) {
        onDispose { cameraExecutor.shutdown() }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    runCatching {
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            runCatching {
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = surfaceProvider
                                }
                                val imageAnalysis = ImageAnalysis.Builder()
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()
                                    .also { analysis ->
                                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                            try {
                                                pushupDetector.analyzeFrame(imageProxy, closeWhenDone = false)
                                                latestForward(imageProxy)
                                            } finally {
                                                imageProxy.close()
                                            }
                                        }
                                    }

                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_FRONT_CAMERA,
                                    preview,
                                    imageAnalysis
                                )
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Biomechanical Pose Skeleton Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (landmarks.isNotEmpty()) {
                for ((a, b) in SKELETON_EDGES) {
                    val pA = landmarks[a] ?: continue
                    val pB = landmarks[b] ?: continue
                    if (pA.visibility < 0.35f || pB.visibility < 0.35f) continue
                    drawLine(
                        color = Alabaster.copy(alpha = 0.85f),
                        start = Offset(pA.x * size.width, pA.y * size.height),
                        end = Offset(pB.x * size.width, pB.y * size.height),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }
                landmarks.values.forEach { pt ->
                    if (pt.visibility >= 0.35f) {
                        drawCircle(
                            color = Primary,
                            radius = 7f,
                            center = Offset(pt.x * size.width, pt.y * size.height)
                        )
                    }
                }
            }
        }
    }
}

