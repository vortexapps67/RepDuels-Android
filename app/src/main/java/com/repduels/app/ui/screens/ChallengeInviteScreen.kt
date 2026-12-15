package com.repduels.app.ui.screens

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.repduels.app.R
import com.repduels.app.data.DuelMode
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.UserProfile
import com.repduels.app.multiplayer.MatchmakingManager
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.IconCircleButton
import com.repduels.app.ui.components.PrimaryButton
import com.repduels.app.ui.components.SecondaryButton
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import kotlinx.coroutines.launch

private enum class RepTargetOption(val label: String, val sublabel: String, val value: Int) {
    FIFTY("50", "STANDARD", 50),
    SEVENTY_FIVE("75", "ELITE", 75),
    MAX("Max", "NO CAP", 0)
}

@Composable
fun ChallengeInviteScreen(
    onNavigateBack: () -> Unit,
    onEnterLobby: (roomId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsColors()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val matchmakingManager = remember { MatchmakingManager() }

    var selectedTarget by remember { mutableStateOf(RepTargetOption.FIFTY) }
    var selectedMode by remember { mutableStateOf(DuelMode.RANKED) }
    var profile by remember {
        mutableStateOf(
            UserProfile(
                uid = FirebaseRepository.currentUser?.uid.orEmpty(),
                displayName = FirebaseRepository.currentUser?.displayName ?: "Athlete"
            )
        )
    }
    var roomId by remember { mutableStateOf("") }
    var roomCode by remember { mutableStateOf("RD-0000") }
    var isOfflineRoom by remember { mutableStateOf(false) }
    var isGenerating by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }

    var joinCodeInput by remember { mutableStateOf("") }
    var isJoining by remember { mutableStateOf(false) }
    var joinError by remember { mutableStateOf<String?>(null) }

    suspend fun generateRoom(hostProfile: UserProfile, mode: DuelMode, target: RepTargetOption) {
        isGenerating = true
        copied = false
        val result = if (FirebaseRepository.isConfigured && hostProfile.uid.isNotBlank()) {
            matchmakingManager.createPrivateRoom(
                host = hostProfile,
                mode = mode,
                targetReps = target.value
            )
        } else {
            Result.failure(IllegalStateException("Offline"))
        }

        result.onSuccess { room ->
            roomId = room.resolvedRoomId()
            roomCode = room.code.ifBlank { "RD-${roomId.take(4)}" }
            isOfflineRoom = false
        }.onFailure {
            val suffix = generateLocalCodeSuffix()
            roomCode = "RD-$suffix"
            roomId = "offline_inv_${suffix}_${mode.id}"
            isOfflineRoom = true
        }
        isGenerating = false
    }

    LaunchedEffect(Unit) {
        val uid = FirebaseRepository.currentUser?.uid
        val loaded = if (!uid.isNullOrBlank()) {
            runCatching { FirebaseRepository.getUserProfile(uid) }.getOrNull()
                ?: profile.copy(uid = uid)
        } else {
            profile
        }
        profile = loaded
        generateRoom(loaded, selectedMode, selectedTarget)
    }

    fun submitJoinCode() {
        val normalized = joinCodeInput.trim().uppercase()
        if (normalized.isBlank()) {
            joinError = "Enter a room code (e.g. RD-XXXX)."
            return
        }
        scope.launch {
            isJoining = true
            joinError = null
            if (!FirebaseRepository.isConfigured || profile.uid.isBlank()) {
                isJoining = false
                joinError = "Sign in online to join another athlete's live RTDB room."
                return@launch
            }
            val res = matchmakingManager.joinRoomByCode(normalized, profile)
            res.onSuccess { joinedRoomId ->
                isJoining = false
                onEnterLobby(joinedRoomId)
            }.onFailure { err ->
                isJoining = false
                joinError = err.message ?: "Unable to join room $normalized."
            }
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
            IconCircleButton(
                onClick = onNavigateBack,
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Go back"
            )
            Image(
                painter = painterResource(id = R.drawable.repduels_logo),
                contentDescription = "RepDuels Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RepDuelsShapes.Circle)
                    .border(1.dp, colors.outline, RepDuelsShapes.Circle)
            )
            StatusPill(
                text = if (isOfflineRoom) "LOCAL LOBBY" else "PRIVATE LOBBY",
                containerColor = colors.surfaceVariant,
                contentColor = colors.onSurface
            )
        }

        HorizontalDivider(thickness = 1.dp, color = colors.outline)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Editorial Title
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "DIRECT 1V1 INVITATION",
                    style = MonoSmall,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = buildAnnotatedString {
                        append("Challenge a ")
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = colors.primary)) {
                            append("rival")
                        }
                    },
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.onBackground
                )
                Text(
                    text = "Set the ${selectedMode.durationSeconds}-second target and share your private room code.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }

            // Mode Selector (Ranked 90s, Casual 60s, Blitz 30s)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SELECT DUEL MODE",
                    style = MonoSmall,
                    color = colors.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DuelMode.entries.forEach { mode ->
                        val selected = mode == selectedMode
                        val bg by animateColorAsState(
                            targetValue = if (selected) colors.inverseSurface else colors.surfaceVariant,
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                            label = "inviteModeBg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) colors.inverseOnSurface else colors.onSurface,
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                            label = "inviteModeFg"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RepDuelsShapes.Small)
                                .background(bg)
                                .then(
                                    if (!selected) Modifier.border(1.dp, colors.outline, RepDuelsShapes.Small)
                                    else Modifier
                                )
                                .clickable {
                                    selectedMode = mode
                                    scope.launch { generateRoom(profile, mode, selectedTarget) }
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = mode.name,
                                style = MonoSmall,
                                color = fg,
                                maxLines = 1
                            )
                            Text(
                                text = "${mode.durationSeconds}S",
                                style = MonoSmall,
                                color = if (selected) colors.primary else colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Rep Target Selector (50, 75, Max)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SELECT REP TARGET",
                    style = MonoSmall,
                    color = colors.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepTargetOption.entries.forEach { option ->
                        val selected = option == selectedTarget
                        val bg by animateColorAsState(
                            targetValue = if (selected) colors.inverseSurface else colors.surfaceVariant,
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                            label = "targetBg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) colors.inverseOnSurface else colors.onSurface,
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                            label = "targetFg"
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RepDuelsShapes.Medium)
                                .background(bg)
                                .then(
                                    if (!selected) Modifier.border(1.dp, colors.outline, RepDuelsShapes.Medium)
                                    else Modifier
                                )
                                .clickable {
                                    selectedTarget = option
                                    scope.launch { generateRoom(profile, selectedMode, option) }
                                }
                                .padding(vertical = 14.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontStyle = if (option == RepTargetOption.MAX) FontStyle.Italic else FontStyle.Normal,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = fg
                            )
                            Text(
                                text = if (option == RepTargetOption.MAX) {
                                    "${selectedMode.durationSeconds}S CAP"
                                } else {
                                    option.sublabel
                                },
                                style = MonoSmall,
                                color = if (selected) colors.inverseOnSurface.copy(alpha = 0.72f) else colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Generated Room Code Card
            GalleryCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isOfflineRoom) "LOCAL ROOM CODE" else "DUEL ROOM CODE",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        if (isGenerating) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = colors.primary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "CREATING...",
                                    style = MonoSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = roomCode,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconCircleButton(
                            onClick = {
                                if (!isGenerating) {
                                    scope.launch { generateRoom(profile, selectedMode, selectedTarget) }
                                }
                            },
                            icon = Icons.Outlined.Refresh,
                            contentDescription = "Generate New Code"
                        )
                        Box(
                            modifier = Modifier
                                .clip(RepDuelsShapes.Full)
                                .background(colors.background)
                                .border(1.dp, colors.outline, RepDuelsShapes.Full)
                                .clickable(enabled = !isGenerating) {
                                    clipboard.setText(AnnotatedString(roomCode))
                                    copied = true
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    tint = if (copied) Color(0xFF22C55E) else colors.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (copied) "COPIED" else "COPY",
                                    style = MonoSmall,
                                    color = if (copied) Color(0xFF22C55E) else colors.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Join Room by Code
            GalleryCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "HAVE A RIVAL'S CODE? JOIN DIRECTLY",
                        style = MonoSmall,
                        color = colors.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = joinCodeInput,
                            onValueChange = {
                                joinCodeInput = it.uppercase().take(12)
                                joinError = null
                            },
                            placeholder = {
                                Text(
                                    text = "RD-XXXX",
                                    style = MonoSmall,
                                    color = colors.onSurfaceVariant
                                )
                            },
                            singleLine = true,
                            shape = RepDuelsShapes.Small,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(onGo = { submitJoinCode() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = colors.outline,
                                focusedTextColor = colors.onSurface,
                                unfocusedTextColor = colors.onSurface,
                                focusedContainerColor = colors.background,
                                unfocusedContainerColor = colors.background
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryButton(
                            label = if (isJoining) "..." else "JOIN",
                            onClick = { submitJoinCode() },
                            enabled = !isJoining && joinCodeInput.isNotBlank(),
                            fullWidth = false
                        )
                    }
                    if (!joinError.isNullOrBlank()) {
                        Text(
                            text = joinError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error
                        )
                    }
                }
            }
        }

        // Bottom CTAs
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryButton(
                label = "SEND 1V1 CHALLENGE LINK ↗",
                onClick = {
                    val targetLabel = if (selectedTarget == RepTargetOption.MAX) "Max reps" else "${selectedTarget.label} reps"
                    val shareText = "Join my RepDuels 1v1 ${selectedMode.title} (${selectedMode.durationSeconds}s, $targetLabel)! " +
                        "Enter room code: $roomCode"
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "RepDuels 1v1 Challenge")
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(sendIntent, "Send 1v1 Challenge"))
                    }
                },
                icon = Icons.AutoMirrored.Outlined.Send,
                enabled = !isGenerating
            )
            SecondaryButton(
                label = "ENTER LOBBY",
                onClick = {
                    val targetRoom = roomId.ifBlank { "offline_inv_${generateLocalCodeSuffix()}_${selectedMode.id}" }
                    onEnterLobby(targetRoom)
                },
                enabled = !isGenerating
            )
        }
    }
}

private fun generateLocalCodeSuffix(): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    return buildString(4) {
        repeat(4) { append(chars.random()) }
    }
}

