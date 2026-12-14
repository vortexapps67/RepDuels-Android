package com.repduels.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.ui.components.AvatarBadge
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.IconCircleButton
import com.repduels.app.ui.components.MinimalDivider
import com.repduels.app.ui.components.SectionHeader
import com.repduels.app.ui.components.SettingToggleRow
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenAbout: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val prefs by PreferencesRepository.preferences.collectAsState()

    var athleteHandle by remember { mutableStateOf("ATHLETE") }
    var avatarUrl by remember { mutableStateOf<String?>(null) }
    var localAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var avatarUploading by remember { mutableStateOf(false) }
    var avatarMessage by remember { mutableStateOf<String?>(null) }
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

    val uid = FirebaseRepository.currentUser?.uid
    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (uid.isNullOrBlank() || !FirebaseRepository.isConfigured) {
            avatarMessage = "Sign in with Firebase configured to upload an avatar."
            return@rememberLauncherForActivityResult
        }
        localAvatarUri = uri
        scope.launch {
            avatarUploading = true
            avatarMessage = "Uploading portrait..."
            try {
                FirebaseRepository.uploadAvatar(context, uid, uri)
                    .onSuccess { url ->
                        avatarUrl = url
                        localAvatarUri = null
                        avatarMessage = "Profile picture updated."
                    }
                    .onFailure { err ->
                        localAvatarUri = null
                        avatarMessage = err.localizedMessage ?: "Avatar upload failed."
                    }
            } finally {
                avatarUploading = false
            }
        }
    }

    LaunchedEffect(uid) {
        if (!uid.isNullOrBlank()) {
            val loaded = runCatching { FirebaseRepository.getUserProfile(uid) }.getOrNull()
            val name = loaded?.displayName
                ?: FirebaseRepository.currentUser?.displayName
                ?: FirebaseRepository.currentUser?.email?.substringBefore("@")
            if (!name.isNullOrBlank()) {
                athleteHandle = name.trim().removePrefix("@").uppercase()
            }
            avatarUrl = loaded?.resolvedPhotoUrl()?.ifBlank { null }
                ?: FirebaseRepository.currentUser?.photoUrl?.toString()?.ifBlank { null }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconCircleButton(
                    onClick = onNavigateBack,
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back"
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "@$athleteHandle · PREFERENCES",
                        style = MonoSmall,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = buildAnnotatedString {
                            append("Arena ")
                            withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = colors.primary)) {
                                append("Settings")
                            }
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onBackground
                    )
                }
            }
            StatusPill(
                text = "V1.4",
                containerColor = colors.surfaceVariant,
                contentColor = colors.onSurface
            )
        }

        HorizontalDivider(thickness = 1.dp, color = colors.border)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Section 0: Athlete Portrait
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "ATHLETE IDENTITY", trailingLabel = "@$athleteHandle")
                GalleryCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !avatarUploading) {
                                avatarPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (localAvatarUri != null) {
                                    AsyncImage(
                                        model = localAvatarUri,
                                        contentDescription = athleteHandle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RepDuelsShapes.Circle)
                                            .border(1.dp, colors.border, RepDuelsShapes.Circle)
                                    )
                                } else {
                                    AvatarBadge(
                                        name = athleteHandle,
                                        imageUrl = avatarUrl,
                                        size = 44.dp
                                    )
                                }
                                Column {
                                    Text(
                                        text = "CHANGE PROFILE PICTURE",
                                        style = MonoSmall,
                                        color = colors.onSurface
                                    )
                                    Text(
                                        text = if (avatarUploading) "Uploading to gallery..." else "Tap to choose a new portrait",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                            if (avatarUploading) {
                                CircularProgressIndicator(
                                    color = colors.primary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = "Change Profile Picture",
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        AnimatedVisibility(visible = !avatarMessage.isNullOrBlank()) {
                            Text(
                                text = avatarMessage.orEmpty(),
                                style = MonoSmall,
                                color = colors.primary
                            )
                        }
                    }
                }
            }

            // Section 1: Pose & Camera
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "POSE & CAMERA", trailingLabel = "OPTICAL AI")
                GalleryCard {
                    SettingToggleRow(
                        title = "CAMERA TRACKING RATE",
                        valueLabel = "${prefs.fpsCap} FPS",
                        isActive = prefs.fpsCap >= 60,
                        onClick = { PreferencesRepository.toggleFpsCap() }
                    )
                    MinimalDivider()
                    SettingToggleRow(
                        title = "ELBOW DEPTH GATE",
                        valueLabel = if (prefs.depthGateAngle <= 86f) "85° PRO" else "90° STRICT",
                        isActive = prefs.depthGateAngle >= 89f,
                        onClick = { PreferencesRepository.toggleDepthGate() }
                    )
                    MinimalDivider()
                    SettingToggleRow(
                        title = "AUTO-CLIP HIGHLIGHTS",
                        valueLabel = if (prefs.autoClipHighlights) "ON" else "OFF",
                        isActive = prefs.autoClipHighlights,
                        onClick = { PreferencesRepository.setAutoClipHighlights(!prefs.autoClipHighlights) }
                    )
                    MinimalDivider()
                    SettingToggleRow(
                        title = "CAMERA PERMISSION",
                        valueLabel = if (hasCameraPermission) "GRANTED" else "GRANT",
                        isActive = hasCameraPermission,
                        onClick = {
                            if (!hasCameraPermission) {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                    )
                }
            }

            // Section 2: Connectivity & Sync
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "CONNECTIVITY & SYNC", trailingLabel = "NETWORK")
                GalleryCard {
                    SettingToggleRow(
                        title = "CONNECTION MODE",
                        valueLabel = if (prefs.onlineMode) "ONLINE" else "OFFLINE",
                        isActive = prefs.onlineMode,
                        onClick = { PreferencesRepository.setOnlineMode(!prefs.onlineMode) }
                    )
                    MinimalDivider()
                    SettingToggleRow(
                        title = "AUTO-SYNC LOCAL CACHE",
                        valueLabel = if (prefs.autoSync) "ON" else "OFF",
                        isActive = prefs.autoSync,
                        onClick = {
                            val next = !prefs.autoSync
                            PreferencesRepository.setAutoSync(next)
                            if (next && !uid.isNullOrBlank()) {
                                scope.launch { FirebaseRepository.syncPendingWorkouts(uid) }
                            }
                        }
                    )
                    MinimalDivider()
                    SettingToggleRow(
                        title = "LOW-BANDWIDTH HUD",
                        valueLabel = if (prefs.lowBandwidthHud) "ON" else "OFF",
                        isActive = prefs.lowBandwidthHud,
                        onClick = { PreferencesRepository.setLowBandwidthHud(!prefs.lowBandwidthHud) }
                    )
                }
            }

            // Section 3: Audio & Haptics
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "AUDIO & HAPTICS", trailingLabel = "FEEDBACK")
                GalleryCard {
                    SettingToggleRow(
                        title = "HAPTIC REP TICK",
                        valueLabel = if (prefs.hapticRepTick) "ON" else "OFF",
                        isActive = prefs.hapticRepTick,
                        onClick = {
                            val next = !prefs.hapticRepTick
                            PreferencesRepository.setHapticRepTick(next)
                            if (next) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    )
                    MinimalDivider()
                    SettingToggleRow(
                        title = "REJECTION ALERT TONE",
                        valueLabel = if (prefs.rejectionAlertTone) "ON" else "OFF",
                        isActive = prefs.rejectionAlertTone,
                        onClick = { PreferencesRepository.setRejectionAlertTone(!prefs.rejectionAlertTone) }
                    )
                    MinimalDivider()
                    SettingToggleRow(
                        title = "90S COUNTDOWN VOICE",
                        valueLabel = if (prefs.countdownVoice) "ON" else "OFF",
                        isActive = prefs.countdownVoice,
                        onClick = { PreferencesRepository.setCountdownVoice(!prefs.countdownVoice) }
                    )
                }
            }

            // Section 4: Appearance & Info
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "APPEARANCE & INFO", trailingLabel = "SYSTEM")
                GalleryCard {
                    SettingToggleRow(
                        title = "THEME MODE",
                        valueLabel = if (isDarkTheme) "DARK · ESPRESSO" else "LIGHT · ALABASTER",
                        isActive = isDarkTheme,
                        onClick = {
                            val next = !isDarkTheme
                            PreferencesRepository.setDarkTheme(next)
                            onToggleDarkTheme(next)
                        }
                    )
                    MinimalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clickable(onClick = onOpenAbout)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ABOUT REPDUELS",
                            style = MonoSmall,
                            color = colors.onSurface
                        )
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "Open About RepDuels",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // On-Device Privacy Notice
            GalleryCard {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RepDuelsShapes.Small)
                            .background(colors.background),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = colors.success,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "ON-DEVICE PRIVACY",
                            style = MonoSmall,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Push-up pose detection runs 100% locally on your device via MediaPipe PoseLandmarker. No solo camera frames or biometrics are ever stored or uploaded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            // Isolated Account Sign-Out Action
            OutlinedButton(
                onClick = {
                    FirebaseRepository.signOut()
                    onSignOut()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                shape = RepDuelsShapes.Full,
                border = BorderStroke(1.dp, colors.border),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.background,
                    contentColor = colors.error
                )
            ) {
                Text(
                    text = "SIGN OUT OF @$athleteHandle",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
