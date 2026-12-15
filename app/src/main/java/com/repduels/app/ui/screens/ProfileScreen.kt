package com.repduels.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.MatchResult
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.data.UserProfile
import com.repduels.app.data.WorkoutSession
import com.repduels.app.ui.components.AvatarBadge
import com.repduels.app.ui.components.EmptyState
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.IconCircleButton
import com.repduels.app.ui.components.MinimalDivider
import com.repduels.app.ui.components.PrimaryButton
import com.repduels.app.ui.components.SecondaryButton
import com.repduels.app.ui.components.SectionHeader
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.theme.MonoMedium
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private data class ProfileBadge(
    val label: String,
    val unlocked: Boolean,
    val highlight: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    onOpenSettings: () -> Unit,
    onOpenQuests: () -> Unit,
    onOpenAiCoach: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsColors()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by PreferencesRepository.preferences.collectAsState()

    var profile by remember { mutableStateOf(UserProfile(displayName = "Athlete", elo = 1000)) }
    var matches by remember { mutableStateOf<List<MatchResult>>(emptyList()) }
    var workouts by remember { mutableStateOf<List<WorkoutSession>>(emptyList()) }
    var avatarUploading by remember { mutableStateOf(false) }
    var avatarMessage by remember { mutableStateOf<String?>(null) }
    var localAvatarUri by remember { mutableStateOf<Uri?>(null) }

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
                val uploadResult = FirebaseRepository.uploadAvatar(context, uid, uri)
                uploadResult.onSuccess { url ->
                    profile = profile.copy(photoUrl = url, photoURL = url)
                    localAvatarUri = null
                    avatarMessage = "Profile picture updated."
                }.onFailure { err ->
                    localAvatarUri = null
                    avatarMessage = err.localizedMessage ?: "Avatar upload failed."
                }
            } finally {
                avatarUploading = false
            }
        }
    }

    LaunchedEffect(uid) {
        val localMatches = PreferencesRepository.getLocalMatches()
        val localWorkouts = PreferencesRepository.getLocalWorkouts()
        if (!uid.isNullOrBlank()) {
            val remoteProfile = runCatching { FirebaseRepository.getUserProfile(uid) }.getOrNull()
            if (remoteProfile != null) {
                profile = remoteProfile
            } else {
                val fallbackName = FirebaseRepository.currentUser?.displayName?.takeIf { it.isNotBlank() }
                    ?: FirebaseRepository.currentUser?.email?.substringBefore("@")
                    ?: "Athlete"
                profile = profile.copy(uid = uid, displayName = fallbackName)
            }
            val remoteMatches = runCatching { FirebaseRepository.getRecentMatches(uid, limit = 20) }
                .getOrDefault(emptyList())
            val remoteWorkouts = runCatching { FirebaseRepository.getUserWorkouts(uid, limit = 20) }
                .getOrDefault(emptyList())
            matches = (remoteMatches + localMatches)
                .distinctBy { it.matchId.ifBlank { it.roomId.ifBlank { it.timestamp.toString() } } }
                .sortedByDescending { it.timestamp }
            workouts = (remoteWorkouts + localWorkouts)
                .distinctBy { it.id.ifBlank { it.createdAt.toString() } }
                .sortedByDescending { it.createdAt }
        } else {
            matches = localMatches
                .distinctBy { it.matchId.ifBlank { it.roomId.ifBlank { it.timestamp.toString() } } }
                .sortedByDescending { it.timestamp }
            workouts = localWorkouts
                .distinctBy { it.id.ifBlank { it.createdAt.toString() } }
                .sortedByDescending { it.createdAt }
        }
    }

    val totalMatches = maxOf(profile.wins + profile.losses + profile.draws, matches.size)
    val winCount = maxOf(profile.wins, matches.count { it.won })
    val winRate = if (totalMatches > 0) ((winCount.toFloat() / totalMatches) * 100f).roundToInt() else 0
    val localRepsSum = matches.sumOf { it.playerReps } + workouts.sumOf { it.reps }
    val lifetimeReps = maxOf(profile.totalReps, localRepsSum)
    val bestSet = maxOf(
        profile.bestSet,
        matches.maxOfOrNull { it.playerReps } ?: 0,
        workouts.maxOfOrNull { it.reps } ?: 0
    )

    val formScores = remember(matches, workouts) {
        matches.map { it.formScore } + workouts.map { it.avgFormScore }
    }
    val avgFormAccuracy = remember(formScores) {
        if (formScores.isEmpty()) 0 else formScores.average().roundToInt()
    }

    val badges = remember(profile, totalMatches, lifetimeReps, avgFormAccuracy, formScores) {
        listOf(
            ProfileBadge(
                label = "${profile.streak}D STREAK",
                unlocked = profile.streak >= 1,
                highlight = profile.streak >= 3
            ),
            ProfileBadge(
                label = "FIRST DUEL",
                unlocked = totalMatches >= 1
            ),
            ProfileBadge(
                label = "CENTURY 100+",
                unlocked = lifetimeReps >= 100
            ),
            ProfileBadge(
                label = "95% FORM MASTER",
                unlocked = formScores.isNotEmpty() && avgFormAccuracy >= 95,
                highlight = formScores.isNotEmpty() && avgFormAccuracy >= 95
            ),
            ProfileBadge(
                label = "CONTENDER 1200+",
                unlocked = profile.elo >= 1200,
                highlight = profile.elo >= 1200
            )
        )
    }

    val formattedReps = NumberFormat.getIntegerInstance(Locale.US).format(lifetimeReps)
    val formattedElo = NumberFormat.getIntegerInstance(Locale.US).format(profile.elo)
    val displayHandle = remember(profile.displayName) {
        val raw = profile.displayName.trim().ifBlank { "Athlete" }
        if (raw.startsWith("@")) raw.uppercase() else "@${raw.uppercase()}"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Editorial Masthead
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ATHLETE PROFILE · ${profile.rankTitle.uppercase()}",
                    style = MonoSmall,
                    color = colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildAnnotatedString {
                        append("Athlete ")
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = colors.primary)) {
                            append("Monograph")
                        }
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onBackground
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(
                    text = if (prefs.onlineMode) "CALIBRATED" else "OFFLINE",
                    containerColor = colors.surfaceVariant,
                    contentColor = if (prefs.onlineMode) colors.primary else colors.onSurfaceVariant,
                    dotColor = if (prefs.onlineMode) Color(0xFF22C55E) else colors.onSurfaceVariant
                )
                IconCircleButton(
                    onClick = onOpenSettings,
                    icon = Icons.Outlined.Settings,
                    contentDescription = "Open Settings"
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = colors.outline)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 18.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Identity & Lifetime Volume GalleryCard
            item(key = "identity_card") {
                GalleryCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RepDuelsShapes.Circle)
                                        .clickable(enabled = !avatarUploading) {
                                            avatarPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                    contentAlignment = Alignment.BottomEnd
                                ) {
                                    if (localAvatarUri != null) {
                                        AsyncImage(
                                            model = localAvatarUri,
                                            contentDescription = profile.displayName,
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                            modifier = Modifier
                                                .size(58.dp)
                                                .clip(RepDuelsShapes.Circle)
                                                .border(1.dp, colors.outline, RepDuelsShapes.Circle)
                                        )
                                    } else {
                                        AvatarBadge(
                                            name = profile.displayName,
                                            imageUrl = profile.resolvedPhotoUrl().ifBlank { null },
                                            size = 58.dp
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RepDuelsShapes.Circle)
                                            .background(colors.primary)
                                            .border(1.5.dp, colors.surfaceVariant, RepDuelsShapes.Circle),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (avatarUploading) {
                                            CircularProgressIndicator(
                                                color = colors.onPrimary,
                                                strokeWidth = 1.5.dp,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.CameraAlt,
                                                contentDescription = "Upload Avatar",
                                                tint = colors.onPrimary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = displayHandle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${prefs.depthGateAngle.toInt()}° DEPTH CALIBRATION · ${prefs.fpsCap} FPS",
                                        style = MonoSmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            StatusPill(
                                text = "$formattedElo ELO",
                                containerColor = colors.inverseSurface,
                                contentColor = colors.inverseOnSurface
                            )
                        }

                        AnimatedVisibility(visible = !avatarMessage.isNullOrBlank()) {
                            Text(
                                text = avatarMessage.orEmpty(),
                                style = MonoSmall,
                                color = colors.primary
                            )
                        }

                        SecondaryButton(
                            label = if (avatarUploading) "UPLOADING PORTRAIT..." else "CHANGE PROFILE PICTURE",
                            enabled = !avatarUploading,
                            icon = Icons.Outlined.CameraAlt,
                            onClick = {
                                avatarPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )

                        MinimalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "LIFETIME VOLUME",
                                    style = MonoSmall,
                                    color = colors.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "$formattedReps Reps",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.onSurface
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "FORM ACCURACY",
                                    style = MonoSmall,
                                    color = colors.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (formScores.isEmpty()) "0% Avg" else "$avgFormAccuracy% Avg",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.primary
                                )
                            }
                        }

                        MinimalDivider()

                        // 4-Stat Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProfileStatCell("RECORD", "${profile.wins}W-${profile.losses}L", Modifier.weight(1f))
                            ProfileStatCell("BEST SET", "$bestSet", Modifier.weight(1f))
                            ProfileStatCell("WIN RATE", "$winRate%", Modifier.weight(1f))
                            ProfileStatCell("XP", "${maxOf(prefs.xp, profile.xp)}", Modifier.weight(1f))
                        }

                        MinimalDivider()

                        // Achievement Pills
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            badges.forEach { badge ->
                                val bg = when {
                                    badge.unlocked && badge.highlight -> colors.primary
                                    badge.unlocked -> colors.inverseSurface
                                    else -> colors.background
                                }
                                val fg = when {
                                    badge.unlocked && badge.highlight -> colors.onPrimary
                                    badge.unlocked -> colors.inverseOnSurface
                                    else -> colors.onSurfaceVariant.copy(alpha = 0.7f)
                                }
                                StatusPill(
                                    text = if (badge.unlocked) badge.label else "${badge.label} · LOCKED",
                                    containerColor = bg,
                                    contentColor = fg
                                )
                            }
                        }
                    }
                }
            }

            // Quick Navigation Actions: Quests, AI Coach, Settings
            item(key = "profile_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton(
                        label = "ASK AI FORM COACH",
                        onClick = onOpenAiCoach,
                        icon = Icons.Outlined.AutoAwesome
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryButton(
                            label = "DAILY QUESTS",
                            onClick = onOpenQuests,
                            icon = Icons.Outlined.EmojiEvents,
                            fullWidth = false,
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryButton(
                            label = "SETTINGS",
                            onClick = onOpenSettings,
                            icon = Icons.Outlined.Settings,
                            fullWidth = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Match History
            item(key = "history_header") {
                SectionHeader(
                    title = "MATCH HISTORY",
                    trailingLabel = "${matches.size} LOGGED"
                )
            }

            if (matches.isEmpty()) {
                item(key = "history_empty") {
                    GalleryCard {
                        EmptyState(
                            icon = Icons.Outlined.FitnessCenter,
                            title = "No matches played yet",
                            subtitle = "Enter the Arena to record your first verified push-up duel."
                        )
                    }
                }
            } else {
                items(
                    items = matches,
                    key = { it.matchId.ifBlank { it.roomId.ifBlank { it.timestamp.toString() } } }
                ) { match ->
                    ProfileMatchRow(match = match)
                }
            }
        }
    }
}

@Composable
private fun ProfileStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsColors()
    Column(
        modifier = modifier
            .clip(RepDuelsShapes.Small)
            .background(colors.background)
            .border(1.dp, colors.outline, RepDuelsShapes.Small)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MonoMedium,
            color = colors.onSurface,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MonoSmall,
            color = colors.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun ProfileMatchRow(match: MatchResult) {
    val colors = RepDuelsColors()
    val outcomeLabel = when {
        match.isDraw -> "DRAW"
        match.won -> "WIN"
        else -> "LOSS"
    }
    val deltaPrefix = if (match.eloDelta >= 0) "+" else ""
    val outcomeColor = when {
        match.isDraw -> Color(0xFFF59E0B)
        match.won -> Color(0xFF22C55E)
        else -> colors.error
    }

    GalleryCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "VS ${formatProfileHandle(match.opponentName.ifBlank { "OPPONENT" })}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${match.playerReps}–${match.opponentReps} REPS · ${match.formScore}% FORM · ${match.mode.uppercase()}",
                    style = MonoSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "$outcomeLabel $deltaPrefix${match.eloDelta}",
                style = MonoMedium,
                color = outcomeColor
            )
        }
    }
}

private fun formatProfileHandle(name: String): String {
    val clean = name.trim().ifBlank { "ATHLETE" }
    return if (clean.startsWith("@")) clean.uppercase() else "@${clean.uppercase()}"
}

