package com.repduels.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.repduels.app.cv.NormalizedPoint
import com.repduels.app.cv.PushupDetector
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.MatchRoom
import com.repduels.app.multiplayer.DuelRoomManager
import com.repduels.app.multiplayer.WebRTCManager
import com.repduels.app.ui.theme.Espresso
import com.repduels.app.ui.theme.EspressoBorder
import com.repduels.app.ui.theme.EspressoSurface
import com.repduels.app.ui.theme.MonoFontFamily
import com.repduels.app.ui.theme.Ochre
import com.repduels.app.ui.theme.OnEspresso
import com.repduels.app.ui.theme.Primary
import com.repduels.app.ui.theme.Success
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoTrack
import java.util.concurrent.Executors

@Composable
fun DuelArenaScreen(
    roomId: String,
    onMatchFinished: (roomId: String) -> Unit,
    onExitDuel: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val currentUid = FirebaseRepository.currentUser?.uid.orEmpty()

    val pushupDetector = remember { PushupDetector(context) }
    val telemetry by pushupDetector.telemetry.collectAsState()

    val duelRoomManager = remember(roomId) { DuelRoomManager(roomId, currentUid) }
    var roomState by remember { mutableStateOf<MatchRoom?>(null) }
    var countdownSeconds by remember { mutableStateOf(5) }
    var matchSecondsRemaining by remember { mutableStateOf(60) }
    var remoteConnected by remember { mutableStateOf(false) }
    var remoteRenderer by remember { mutableStateOf<SurfaceViewRenderer?>(null) }
    var remoteVideoTrack by remember { mutableStateOf<VideoTrack?>(null) }

    val remoteUid = roomState?.participants?.keys?.firstOrNull { it != currentUid }.orEmpty()

    val webRTCManager = remember(roomId, remoteUid) {
        if (remoteUid.isNotBlank() && currentUid.isNotBlank()) {
            WebRTCManager(
                context = context,
                roomId = roomId,
                localUid = currentUid,
                remoteUid = remoteUid,
                onRemoteVideoTrack = { track ->
                    remoteVideoTrack = track
                    remoteConnected = true
                    remoteRenderer?.let { track.addSink(it) }
                }
            )
        } else {
            null
        }
    }

    // Observe room state from Firebase RTDB
    LaunchedEffect(roomId, currentUid) {
        if (currentUid.isNotBlank()) {
            duelRoomManager.startServerTimeSync()
            duelRoomManager.observeRoom().collectLatest { room ->
                roomState = room
            }
        }
    }

    // Periodic timer tick for countdown and match remaining seconds
    LaunchedEffect(roomState?.status, roomState?.startedAt) {
        while (true) {
            val room = roomState
            if (room != null) {
                countdownSeconds = duelRoomManager.computeCountdownRemainingSeconds(room)
                matchSecondsRemaining = duelRoomManager.computeMatchRemainingSeconds(room)
            }
            delay(500L)
        }
    }

    // Sync local reps to Firebase RTDB whenever repCount changes during active match
    LaunchedEffect(telemetry.repCount, roomState?.status) {
        if (roomState?.status == "active" && currentUid.isNotBlank()) {
            duelRoomManager.syncRepCount(telemetry.repCount)
        }
    }

    // Navigate to ResultsScreen when match finishes
    LaunchedEffect(roomState?.status) {
        val room = roomState
        if (room != null && room.status == "finished") {
            duelRoomManager.completeDuelAndPersist(room)
            onMatchFinished(roomId)
        }
    }

    // Initialize WebRTC when remoteUid is known
    LaunchedEffect(webRTCManager) {
        webRTCManager?.initialize()
    }

    DisposableEffect(roomId) {
        onDispose {
            pushupDetector.close()
            webRTCManager?.dispose()
            duelRoomManager.stop()
        }
    }

    val localParticipant = roomState?.participants?.get(currentUid)
    val remoteParticipant = roomState?.participants?.entries?.firstOrNull { it.key != currentUid }?.value

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Espresso)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // TOP / LOCAL PLAYER FEED
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(EspressoSurface)
                .border(1.5.dp, if (telemetry.framingOk) Success else EspressoBorder, RoundedCornerShape(18.dp))
        ) {
            if (hasCameraPermission) {
                LocalCameraWithSkeleton(
                    pushupDetector = pushupDetector,
                    landmarks = telemetry.landmarks,
                    lifecycleOwner = lifecycleOwner,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.VideocamOff,
                        contentDescription = null,
                        tint = Ochre,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Camera permission required for AI rep tracking",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnEspresso
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ENABLE CAMERA")
                    }
                }
            }

            // Local HUD Overlay
            PlayerHudOverlay(
                username = localParticipant?.displayName?.ifBlank { "You" } ?: "You",
                country = "LOCAL • AI",
                reps = telemetry.repCount,
                badgeText = "${telemetry.state.name} • ${(telemetry.confidence * 100).toInt()}%",
                badgeColor = if (telemetry.framingOk) Success else Ochre,
                isReady = localParticipant?.ready == true,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            )
        }

        // CENTER: VS INDICATOR, COUNTDOWN, MATCH TIMER, CONTROLS
        CenterMatchBar(
            status = roomState?.status ?: "waiting",
            countdownSeconds = countdownSeconds,
            matchSecondsRemaining = matchSecondsRemaining,
            isReady = localParticipant?.ready == true,
            onReadyClick = {
                scope.launch {
                    FirebaseRepository.database
                        .getReference("duels")
                        .child(roomId)
                        .child("participants")
                        .child(currentUid)
                        .child("ready")
                        .setValue(true)
                }
            },
            onForfeitClick = {
                scope.launch {
                    duelRoomManager.setRoomStatus("finished")
                    onExitDuel()
                }
            }
        )

        // BOTTOM / REMOTE OPPONENT FEED
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(EspressoSurface)
                .border(1.5.dp, if (remoteConnected) Primary else EspressoBorder, RoundedCornerShape(18.dp))
        ) {
            AndroidView(
                factory = { ctx ->
                    SurfaceViewRenderer(ctx).also { renderer ->
                        remoteRenderer = renderer
                        remoteVideoTrack?.addSink(renderer)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            PlayerHudOverlay(
                username = remoteParticipant?.displayName?.ifBlank { "Opponent" } ?: "Waiting for opponent...",
                country = "REMOTE",
                reps = remoteParticipant?.reps ?: 0,
                badgeText = if (remoteConnected) "LIVE STREAM" else "CONNECTING...",
                badgeColor = if (remoteConnected) Success else Ochre,
                isReady = remoteParticipant?.ready == true,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            )
        }
    }
}

@Composable
private fun LocalCameraWithSkeleton(
    pushupDetector: PushupDetector,
    landmarks: Map<Int, NormalizedPoint>,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    modifier: Modifier = Modifier
) {
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { cameraExecutor.shutdown() }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also {
                            it.setAnalyzer(cameraExecutor, pushupDetector)
                        }

                    try {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_FRONT_CAMERA,
                            preview,
                            imageAnalysis
                        )
                    } catch (_: Exception) {
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Pose Skeleton Overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (landmarks.isNotEmpty()) {
                val points = landmarks.values.map { pt ->
                    Offset(pt.x * size.width, pt.y * size.height)
                }
                // Draw keypoint joints
                points.forEach { pt ->
                    drawCircle(
                        color = Primary,
                        radius = 7f,
                        center = pt
                    )
                }
                // Connect consecutive pairs for torso/arm visualization if available
                for (i in 0 until points.size - 1) {
                    drawLine(
                        color = Color(0xCCFFFFFF),
                        start = points[i],
                        end = points[i + 1],
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerHudOverlay(
    username: String,
    country: String,
    reps: Int,
    badgeText: String,
    badgeColor: Color,
    isReady: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        // Top-left: Player info
        Surface(
            color = Espresso.copy(alpha = 0.72f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = username,
                        style = MaterialTheme.typography.titleMedium,
                        color = OnEspresso,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = country,
                        style = MaterialTheme.typography.labelSmall,
                        color = OnEspresso.copy(alpha = 0.7f)
                    )
                }
                if (isReady) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Ready",
                        tint = Success,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Top-right: Live Rep Counter
        Surface(
            color = Espresso.copy(alpha = 0.78f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Primary.copy(alpha = 0.6f)),
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = reps.toString(),
                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = MonoFontFamily),
                    color = OnEspresso
                )
                Text(
                    text = "REPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = Primary
                )
            }
        }

        // Bottom-left: AI / Connection status pill
        Surface(
            color = Espresso.copy(alpha = 0.75f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.align(Alignment.BottomStart)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = OnEspresso
                )
            }
        }
    }
}

@Composable
private fun CenterMatchBar(
    status: String,
    countdownSeconds: Int,
    matchSecondsRemaining: Int,
    isReady: Boolean,
    onReadyClick: () -> Unit,
    onForfeitClick: () -> Unit
) {
    Surface(
        color = EspressoSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, EspressoBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: VS + Timer
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = Primary,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "VS",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                val timerText = when (status) {
                    "countdown" -> "START IN ${countdownSeconds}s"
                    "active" -> String.format("%02d:%02d", matchSecondsRemaining / 60, matchSecondsRemaining % 60)
                    "finished" -> "FINISHED"
                    else -> "WARMUP"
                }
                Text(
                    text = timerText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (status == "active" && matchSecondsRemaining <= 10) Primary else OnEspresso
                )
            }

            // Right: Ready / Forfeit controls
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (status == "waiting" && !isReady) {
                    Button(
                        onClick = onReadyClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Success),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("READY", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = onForfeitClick,
                    border = BorderStroke(1.dp, EspressoBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Forfeit",
                        tint = OnEspresso,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (status == "active") "FORFEIT" else "EXIT",
                        style = MaterialTheme.typography.labelMedium,
                        color = OnEspresso
                    )
                }
            }
        }
    }
}
