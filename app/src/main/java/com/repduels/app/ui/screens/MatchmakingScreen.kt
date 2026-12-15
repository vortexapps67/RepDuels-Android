package com.repduels.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Videocam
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.repduels.app.data.DuelMode
import com.repduels.app.data.ExerciseType
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.data.UserProfile
import com.repduels.app.multiplayer.MatchmakingManager
import com.repduels.app.multiplayer.MatchmakingState
import com.repduels.app.ui.components.AvatarBadge
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.IconCircleButton
import com.repduels.app.ui.components.InverseCard
import com.repduels.app.ui.components.MinimalDivider
import com.repduels.app.ui.components.PrimaryButton
import com.repduels.app.ui.components.SecondaryButton
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.components.TertiaryButton
import com.repduels.app.ui.theme.EspressoBorder
import com.repduels.app.ui.theme.EspressoSurface
import com.repduels.app.ui.theme.MonoMedium
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.OnEspresso
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import com.repduels.app.ui.theme.StoneBorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun MatchmakingScreen(
    onNavigateBack: () -> Unit,
    onMatchFound: (roomId: String, exerciseType: ExerciseType) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsColors()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val prefs by PreferencesRepository.preferences.collectAsState()
    val matchmakingManager = remember { MatchmakingManager() }

    var isOnlineMode by remember { mutableStateOf(prefs.onlineMode) }
    var selectedMode by remember { mutableStateOf(DuelMode.RANKED) }
    var selectedExercise by remember { mutableStateOf(ExerciseType.PUSH_UPS) }
    var isSearching by remember { mutableStateOf(false) }
    var searchSeconds by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var profile by remember { mutableStateOf(UserProfile(displayName = "Athlete", elo = 1000)) }
    var matchedOpponentName by remember { mutableStateOf<String?>(null) }
    var matchedOpponentElo by remember { mutableIntStateOf(1000) }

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

    LaunchedEffect(Unit) {
        val uid = FirebaseRepository.currentUser?.uid
        if (uid != null && FirebaseRepository.isConfigured) {
            runCatching { FirebaseRepository.getUserProfile(uid) }.getOrNull()?.let {
                profile = it
            }
        }
    }

    // Bounded search elapsed ticker
    LaunchedEffect(isSearching) {
        if (!isSearching) return@LaunchedEffect
        searchSeconds = 0
        while (isSearching) {
            delay(1000L)
            searchSeconds++
        }
    }

    // RTDB queue observer
    LaunchedEffect(isSearching, selectedMode, selectedExercise) {
        if (!isSearching) return@LaunchedEffect
        val user = FirebaseRepository.currentUser
        if (user == null || !FirebaseRepository.isConfigured) {
            errorMessage = if (!FirebaseRepository.isConfigured) {
                "Firebase is not configured — switch to Offline Ghost mode."
            } else {
                "Sign in before entering online matchmaking."
            }
            isSearching = false
            return@LaunchedEffect
        }

        val activeProfile = runCatching { FirebaseRepository.getUserProfile(user.uid) }
            .getOrNull() ?: profile.copy(
            uid = user.uid,
            displayName = user.displayName ?: profile.displayName
        )

        matchmakingManager.joinQueueAndObserveMatch(
            profile = activeProfile,
            mode = selectedMode,
            exercise = selectedExercise.name
        ).collectLatest { state ->
            when (state) {
                is MatchmakingState.Matched -> {
                    matchedOpponentName = state.opponentName.ifBlank { "Opponent" }
                    matchedOpponentElo = state.opponentElo
                    isSearching = false
                    onMatchFound(state.roomId, selectedExercise)
                }
                is MatchmakingState.Error -> {
                    errorMessage = state.message
                    isSearching = false
                }
                else -> {}
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isSearching) {
                val uid = FirebaseRepository.currentUser?.uid
                if (uid != null) {
                    scope.launch { runCatching { matchmakingManager.leaveQueue(uid) } }
                }
            }
        }
    }

    val statusBadgeText = when {
        !isOnlineMode -> "OFFLINE · LOCAL PB"
        isSearching -> String.format(Locale.US, "SEARCHING · %02d:%02d", searchSeconds / 60, searchSeconds % 60)
        matchedOpponentName != null -> "MATCH FOUND"
        else -> "READY TO QUEUE"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Contextual Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconCircleButton(
                onClick = {
                    if (isSearching) {
                        val uid = FirebaseRepository.currentUser?.uid
                        if (uid != null) {
                            scope.launch { runCatching { matchmakingManager.leaveQueue(uid) } }
                        }
                        isSearching = false
                    }
                    onNavigateBack()
                },
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back"
            )

            StatusPill(
                text = statusBadgeText,
                dotColor = if (isSearching) colors.primary else if (!isOnlineMode) Color(0xFFF59E0B) else Color(0xFF22C55E)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Online vs Offline Ghost Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RepDuelsShapes.Full)
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.outline, RepDuelsShapes.Full)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(true to "ONLINE 1V1", false to "OFFLINE GHOST").forEach { (online, label) ->
                    val selected = isOnlineMode == online
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RepDuelsShapes.Full)
                            .background(if (selected) colors.inverseSurface else Color.Transparent)
                            .clickable(enabled = !isSearching) {
                                isOnlineMode = online
                                PreferencesRepository.setOnlineMode(online)
                                errorMessage = null
                            }
                            .padding(vertical = 9.dp, horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MonoSmall,
                            color = if (selected) colors.inverseOnSurface else colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            // Serif Title
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (isOnlineMode) {
                        "${selectedMode.title.uppercase()} · ${selectedMode.durationSeconds} SECONDS"
                    } else {
                        "SOLO GHOST PACE · ${selectedMode.durationSeconds} SECONDS"
                    },
                    style = MonoSmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = colors.onSurface)) { append("Lock in your ") }
                        withStyle(SpanStyle(color = colors.primary, fontStyle = FontStyle.Italic)) { append("duel") }
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    textAlign = TextAlign.Center
                )
            }

            // Mode Selector Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DuelMode.entries.forEach { mode ->
                    val isSelected = selectedMode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RepDuelsShapes.Medium)
                            .clickable(enabled = !isSearching) {
                                selectedMode = mode
                                errorMessage = null
                            }
                            .border(
                                1.dp,
                                if (isSelected) colors.primary else colors.outline,
                                RepDuelsShapes.Medium
                            ),
                        shape = RepDuelsShapes.Medium,
                        color = if (isSelected) colors.inverseSurface else colors.surfaceVariant
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${mode.name} ${mode.durationSeconds}s",
                                style = MonoSmall,
                                color = if (isSelected) colors.inverseOnSurface else colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (mode == DuelMode.RANKED) "ELO" else "UNRATED",
                                style = MonoSmall,
                                color = if (isSelected) colors.primary else colors.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Exercise Selector Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "MOVEMENT · ${selectedExercise.label.uppercase()}",
                    style = MonoSmall,
                    color = colors.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExerciseType.entries.forEach { exercise ->
                        val isSelected = selectedExercise == exercise
                        Surface(
                            modifier = Modifier
                                .clip(RepDuelsShapes.Full)
                                .clickable(enabled = !isSearching) {
                                    selectedExercise = exercise
                                    errorMessage = null
                                }
                                .border(
                                    1.dp,
                                    if (isSelected) colors.primary else colors.outline,
                                    RepDuelsShapes.Full
                                ),
                            shape = RepDuelsShapes.Full,
                            color = if (isSelected) colors.inverseSurface else colors.surfaceVariant
                        ) {
                            Text(
                                text = exercise.label.uppercase(),
                                style = MonoSmall,
                                color = if (isSelected) colors.inverseOnSurface else colors.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Versus Card
            GalleryCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Local Athlete
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val myName = profile.displayName.ifBlank { "Athlete" }
                            AvatarBadge(
                                name = myName,
                                imageUrl = profile.resolvedPhotoUrl().ifBlank { null },
                                size = 48.dp
                            )
                            Text(
                                text = myName,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${profile.elo} ELO",
                                style = MonoSmall,
                                color = colors.primary
                            )
                        }

                        // VS Center
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "vs",
                                style = MaterialTheme.typography.headlineMedium.copy(fontStyle = FontStyle.Italic),
                                color = colors.onSurfaceVariant
                            )
                            Text(
                                text = "${prefs.targetReps} REPS",
                                style = MonoSmall,
                                color = colors.onSurfaceVariant
                            )
                        }

                        // Opponent / Ghost
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val oppLabel = when {
                                !isOnlineMode -> "GHOST PB"
                                matchedOpponentName != null -> matchedOpponentName!!
                                isSearching -> "SCANNING..."
                                else -> "OPEN SLOT"
                            }
                            val oppSub = when {
                                !isOnlineMode -> "${prefs.targetReps} REPS"
                                matchedOpponentName != null -> "$matchedOpponentElo ELO"
                                isSearching -> "LIVE RTDB"
                                else -> "Elo ±200"
                            }
                            AvatarBadge(
                                name = if (!isOnlineMode) "PB" else oppLabel,
                                size = 48.dp
                            )
                            Text(
                                text = oppLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = oppSub,
                                style = MonoSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }

                    MinimalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isOnlineMode) "MATCH FORMAT" else "OFFLINE CACHE",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = if (isOnlineMode) {
                                selectedMode.durationLabel.uppercase()
                            } else {
                                "AUTO-SYNC LATER"
                            },
                            style = MonoSmall,
                            color = colors.primary
                        )
                    }
                }
            }

            // Optical Camera Calibration Card
            InverseCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RepDuelsShapes.Circle)
                                    .background(if (hasCameraPermission) colors.primary else Color(0xFFF59E0B))
                            )
                            Text(
                                text = if (hasCameraPermission) "CAMERA CALIBRATED" else "CAMERA REQUIRED",
                                style = MonoSmall,
                                color = OnEspresso
                            )
                        }
                        Text(
                            text = "${prefs.fpsCap} FPS",
                            style = MonoSmall,
                            color = StoneBorder
                        )
                    }

                    if (hasCameraPermission) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RepDuelsShapes.Small)
                                .background(EspressoSurface)
                                .border(1.dp, EspressoBorder, RepDuelsShapes.Small)
                        ) {
                            CalibrationCameraPreview(
                                lifecycleOwner = lifecycleOwner,
                                modifier = Modifier.fillMaxSize()
                            )
                            StatusPill(
                                text = "FRONT CAM READY",
                                containerColor = EspressoSurface.copy(alpha = 0.85f),
                                contentColor = OnEspresso,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RepDuelsShapes.Small)
                                .background(EspressoSurface)
                                .border(1.dp, EspressoBorder, RepDuelsShapes.Small)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Videocam,
                                    contentDescription = null,
                                    tint = StoneBorder,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Grant camera access for 90° form tracking",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StoneBorder
                                )
                            }
                            TertiaryButton(
                                label = "ALLOW",
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalibrationCell(
                            label = "ANGLE",
                            value = "${prefs.depthGateAngle.toInt()}° OK",
                            modifier = Modifier.weight(1f)
                        )
                        CalibrationCell(
                            label = "MODE",
                            value = if (prefs.depthGateAngle <= 86f) "PRO" else "STRICT",
                            modifier = Modifier.weight(1f)
                        )
                        CalibrationCell(
                            label = "FRAME",
                            value = if (hasCameraPermission) "LOCKED" else "PENDING",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Bottom Pill CTAs
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isOnlineMode) {
                PrimaryButton(
                    label = "START OFFLINE GHOST DUEL ↗",
                    onClick = { onMatchFound("offline_${selectedMode.id}", selectedExercise) },
                    icon = Icons.Outlined.PlayArrow,
                    fullWidth = true
                )
            } else if (!isSearching) {
                PrimaryButton(
                    label = "LOCK IN & START ${selectedMode.durationSeconds}S DUEL ↗",
                    onClick = {
                        errorMessage = null
                        if (!FirebaseRepository.isConfigured || FirebaseRepository.currentUser == null) {
                            errorMessage = if (!FirebaseRepository.isConfigured) {
                                "Firebase not configured — switch to Offline Ghost mode above."
                            } else {
                                "Sign in first or switch to Offline Ghost mode."
                            }
                        } else {
                            isSearching = true
                        }
                    },
                    icon = Icons.Outlined.Bolt,
                    fullWidth = true
                )
                SecondaryButton(
                    label = "RUN OFFLINE GHOST INSTEAD",
                    onClick = {
                        isOnlineMode = false
                        PreferencesRepository.setOnlineMode(false)
                        onMatchFound("offline_${selectedMode.id}", selectedExercise)
                    },
                    fullWidth = true
                )
            } else {
                SecondaryButton(
                    label = "CANCEL SEARCH (${searchSeconds}s)",
                    onClick = {
                        val uid = FirebaseRepository.currentUser?.uid
                        if (uid != null) {
                            scope.launch { runCatching { matchmakingManager.leaveQueue(uid) } }
                        }
                        isSearching = false
                    },
                    icon = Icons.Outlined.Close,
                    fullWidth = true
                )
            }
        }
    }
}

@Composable
private fun CalibrationCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RepDuelsShapes.Small)
            .background(EspressoSurface)
            .border(1.dp, EspressoBorder, RepDuelsShapes.Small)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(text = label, style = MonoSmall, color = StoneBorder)
        Text(text = value, style = MonoMedium, color = OnEspresso, maxLines = 1)
    }
}

@Composable
private fun CalibrationCameraPreview(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_FRONT_CAMERA,
                                preview
                            )
                        }
                    }, ContextCompat.getMainExecutor(context))
                }
            }
        },
        modifier = modifier
    )
}

