package com.repduels.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.repduels.app.BuildConfig
import com.repduels.app.R
import com.repduels.app.data.CoachFeedback
import com.repduels.app.data.DuelRoom
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.MatchResult
import com.repduels.app.data.NvidiaCoachClient
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.data.UserProfile
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.InverseCard
import com.repduels.app.ui.components.LoadingState
import com.repduels.app.ui.components.MinimalDivider
import com.repduels.app.ui.components.PrimaryButton
import com.repduels.app.ui.components.SecondaryButton
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.components.TertiaryButton
import com.repduels.app.ui.theme.Alabaster
import com.repduels.app.ui.theme.Espresso
import com.repduels.app.ui.theme.EspressoSurface
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.Ochre
import com.repduels.app.ui.theme.OnAlabaster
import com.repduels.app.ui.theme.OnEspresso
import com.repduels.app.ui.theme.Primary
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import com.repduels.app.ui.theme.StoneBorder
import com.repduels.app.ui.theme.StoneMuted
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ResultsScreen(
    roomId: String,
    onRematch: () -> Unit,
    onReturnToDashboard: () -> Unit,
    onOpenAiCoach: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsColors()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scrollState = rememberScrollState()

    val currentUid = FirebaseRepository.currentUser?.uid.orEmpty().ifBlank { "local_athlete" }
    var isLoading by remember(roomId) { mutableStateOf(true) }
    var matchResult by remember(roomId) { mutableStateOf<MatchResult?>(null) }
    var profile by remember { mutableStateOf(UserProfile(displayName = "Athlete", elo = 1000)) }

    var coachFeedback by remember(roomId) { mutableStateOf<CoachFeedback?>(null) }
    var coachLoading by remember(roomId) { mutableStateOf(false) }
    var coachOfflineNote by remember(roomId) { mutableStateOf<String?>(null) }
    var posterShared by remember(roomId) { mutableStateOf(false) }

    LaunchedEffect(roomId) {
        isLoading = true
        val local = PreferencesRepository.getLocalMatches()
            .firstOrNull { it.roomId == roomId || it.matchId == roomId }
        var resolved: MatchResult? = local

        if (FirebaseRepository.isConfigured) {
            runCatching { FirebaseRepository.getUserProfile(currentUid) }.getOrNull()?.let {
                profile = it
            }
            if (resolved == null) {
                val remoteMatch = runCatching {
                    FirebaseRepository.getRecentMatches(currentUid, limit = 20)
                        .firstOrNull { it.roomId == roomId || it.matchId == roomId }
                }.getOrNull()
                if (remoteMatch != null) {
                    resolved = remoteMatch
                } else {
                    val roomSnap = runCatching {
                        FirebaseRepository.databaseOrNull
                            ?.getReference("duels")
                            ?.child(roomId)
                            ?.get()
                            ?.await()
                    }.getOrNull()
                    val room = roomSnap?.getValue(DuelRoom::class.java)
                    if (room != null) {
                        val me = room.participants[currentUid] ?: room.participants.values.firstOrNull()
                        val opp = room.participants.values.firstOrNull { it.uid != me?.uid }
                        val myReps = me?.reps ?: 0
                        val oppReps = opp?.reps ?: 0
                        val isDraw = myReps == oppReps
                        val won = !isDraw && (room.winnerUid == currentUid || myReps > oppReps)
                        resolved = MatchResult(
                            matchId = roomId,
                            roomId = roomId,
                            exercise = room.exercise,
                            mode = room.mode,
                            playerUid = me?.uid ?: currentUid,
                            opponentUid = opp?.uid.orEmpty(),
                            opponentName = opp?.resolvedName() ?: "Opponent",
                            playerReps = myReps,
                            opponentReps = oppReps,
                            won = won,
                            isDraw = isDraw,
                            eloDelta = 0,
                            durationSeconds = room.resolvedDurationSeconds(),
                            formScore = me?.formScore ?: 100
                        )
                    }
                }
            }
        }

        matchResult = resolved
        isLoading = false

        val finalResult = resolved ?: MatchResult(roomId = roomId)
        coachLoading = true
        val outcome = when {
            finalResult.isDraw -> "Draw"
            finalResult.won -> "Victory"
            else -> "Defeat"
        }
        val aiRes = NvidiaCoachClient.analyzeDuel(
            apiKey = BuildConfig.NVIDIA_API_KEY,
            exercise = "Push-Up",
            reps = finalResult.playerReps,
            opponentReps = finalResult.opponentReps,
            formScore = finalResult.formScore,
            durationSec = finalResult.durationSeconds,
            outcome = outcome
        )
        aiRes.onSuccess {
            coachFeedback = it
            coachOfflineNote = null
        }.onFailure { err ->
            coachFeedback = null
            coachOfflineNote = if (BuildConfig.NVIDIA_API_KEY.isBlank()) {
                "AI Coach offline — set NVIDIA_API_KEY in CI/secrets"
            } else {
                err.localizedMessage ?: "AI Coach unavailable offline"
            }
        }
        coachLoading = false
    }

    if (isLoading) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background),
            contentAlignment = Alignment.Center
        ) {
            LoadingState(message = "Compiling match telemetry...")
        }
        return
    }

    val result = matchResult ?: MatchResult(
        matchId = roomId,
        roomId = roomId,
        opponentName = "Ghost Pace",
        durationSeconds = 90
    )

    val outcomeTitle = when {
        result.isDraw -> "Draw."
        result.won -> "Victory."
        else -> "Defeat."
    }
    val eloBadge = when {
        result.mode.equals("ranked", ignoreCase = true) && result.eloDelta > 0 -> "+${result.eloDelta} ELO"
        result.mode.equals("ranked", ignoreCase = true) && result.eloDelta < 0 -> "${result.eloDelta} ELO"
        result.mode.equals("ranked", ignoreCase = true) -> "0 ELO"
        else -> result.mode.uppercase()
    }
    val heroCardColor = when {
        result.won -> Primary
        result.isDraw -> Ochre
        else -> EspressoSurface
    }
    val heroContentColor = OnEspresso
    val repMargin = abs(result.playerReps - result.opponentReps)
    val oppDisplay = result.opponentName.ifBlank { "Opponent" }
    val summaryText = when {
        result.isDraw -> "You matched $oppDisplay at ${result.playerReps} strict-depth reps in ${result.durationSeconds}s."
        result.won -> "You cleared ${result.playerReps} strict-depth reps $repMargin reps ahead of $oppDisplay."
        else -> "You completed ${result.playerReps} verified reps ($repMargin behind $oppDisplay) in ${result.durationSeconds}s."
    }
    val durationClock = String.format(
        Locale.US,
        "%02d:%02d ELAPSED",
        result.durationSeconds / 60,
        result.durationSeconds % 60
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Gallery Meta
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.repduels_logo),
                        contentDescription = "RepDuels logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RepDuelsShapes.Circle)
                            .border(1.dp, colors.outline, RepDuelsShapes.Circle)
                    )
                    Text(
                        text = "MATCH #${roomId.take(6).uppercase()} · VERIFIED",
                        style = MonoSmall,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = durationClock,
                    style = MonoSmall,
                    color = colors.onSurfaceVariant
                )
            }
            MinimalDivider()
        }

        // Terracotta Hero Victory / Defeat / Draw Poster Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RepDuelsShapes.Large,
            color = heroCardColor,
            contentColor = heroContentColor
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = "1V1 ${result.mode.uppercase()} DUEL",
                        containerColor = Espresso,
                        contentColor = OnEspresso
                    )
                    Text(
                        text = "${result.playerReps} – ${result.opponentReps}",
                        style = MonoSmall,
                        color = heroContentColor
                    )
                }

                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(outcomeTitle)
                        }
                        append(" $eloBadge")
                    },
                    style = MaterialTheme.typography.displaySmall,
                    color = heroContentColor
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(heroContentColor.copy(alpha = 0.25f))
                )

                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = heroContentColor
                )
            }
        }

        // Split Telemetry Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GalleryCard(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = "PEAK PACE", style = MonoSmall, color = colors.onSurfaceVariant)
                    Text(
                        text = "${result.peakPaceRpm} RPM",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onSurface
                    )
                }
            }

            GalleryCard(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = "REJECTED REPS", style = MonoSmall, color = colors.onSurfaceVariant)
                    Text(
                        text = String.format(Locale.US, "%02d", result.rejectedReps),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onSurface
                    )
                }
            }
        }

        // Form Breakdown Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GalleryCard(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(text = "ELBOW", style = MonoSmall, color = colors.onSurfaceVariant)
                    Text(
                        text = "${result.avgElbowAngle.roundToInt()}° AVG",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                }
            }
            GalleryCard(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(text = "FORM", style = MonoSmall, color = colors.onSurfaceVariant)
                    Text(
                        text = "${result.formScore}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                }
            }
            GalleryCard(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(text = "LOCKOUT", style = MonoSmall, color = colors.onSurfaceVariant)
                    Text(
                        text = "${result.lockoutPercent}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primary
                    )
                }
            }
        }

        // Streak Card (Contrast Ground)
        if (RepDuelsColors.isDark) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RepDuelsShapes.Large,
                color = Alabaster,
                contentColor = OnAlabaster
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(text = "ACTIVE STREAK", style = MonoSmall, color = StoneMuted)
                        Text(
                            text = "${profile.streak} Days",
                            style = MaterialTheme.typography.headlineSmall,
                            color = OnAlabaster
                        )
                    }
                    StatusPill(
                        text = if (result.won) "+1 DAY" else "LOGGED",
                        containerColor = Primary,
                        contentColor = colors.onPrimary
                    )
                }
            }
        } else {
            InverseCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(text = "ACTIVE STREAK", style = MonoSmall, color = StoneBorder)
                        Text(
                            text = "${profile.streak} Days",
                            style = MaterialTheme.typography.headlineSmall,
                            color = OnEspresso
                        )
                    }
                    StatusPill(
                        text = if (result.won) "+1 DAY" else "LOGGED",
                        containerColor = Primary,
                        contentColor = colors.onPrimary
                    )
                }
            }
        }

        // NVIDIA NIM AI Coach Card
        GalleryCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "NVIDIA AI COACH",
                            style = MonoSmall,
                            color = colors.onSurface
                        )
                    }
                    StatusPill(
                        text = if (coachFeedback != null) "NEMOTRON" else "SUMMARY"
                    )
                }

                when {
                    coachLoading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = colors.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Analyzing elbow depth & cadence...",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    coachFeedback != null -> {
                        val fb = coachFeedback!!
                        Text(
                            text = fb.formVerdict,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        fb.coachingTips.forEach { tip ->
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = coachOfflineNote ?: "AI Coach offline — set NVIDIA_API_KEY in CI/secrets",
                            style = MonoSmall,
                            color = Color(0xFFF59E0B)
                        )
                        val localSummary = buildString {
                            append(
                                if (result.formScore >= 90) {
                                    "Strong depth discipline (${result.formScore}% form). "
                                } else {
                                    "Focus on reaching full ${result.avgElbowAngle.roundToInt()}° elbow bend and clean lockout. "
                                }
                            )
                            if (result.rejectedReps > 0) {
                                append("${result.rejectedReps} shallow rep(s) were rejected — pause briefly at chest depth.")
                            } else {
                                append("Zero shallow reps rejected.")
                            }
                        }
                        Text(
                            text = localSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Bottom Pill Actions
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryButton(
                label = "REMATCH ↻",
                onClick = onRematch,
                icon = Icons.Outlined.Replay,
                fullWidth = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SecondaryButton(
                    label = if (posterShared) "POSTER COPIED ✓" else "SHARE POSTER",
                    icon = Icons.Outlined.IosShare,
                    onClick = {
                        val shareText = "RepDuels · $outcomeTitle ${result.playerReps}–${result.opponentReps} " +
                            "vs $oppDisplay (${result.formScore}% form, ${result.avgElbowAngle.roundToInt()}° depth)"
                        runCatching { clipboard.setText(AnnotatedString(shareText)) }
                        runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share RepDuels Poster"))
                        }
                        posterShared = true
                    },
                    fullWidth = false,
                    modifier = Modifier.weight(1f)
                )

                SecondaryButton(
                    label = "ASK AI COACH",
                    icon = Icons.Outlined.AutoAwesome,
                    onClick = onOpenAiCoach,
                    fullWidth = false,
                    modifier = Modifier.weight(1f)
                )
            }

            TertiaryButton(
                label = "RETURN ARENA",
                icon = Icons.Outlined.Home,
                onClick = onReturnToDashboard,
                fullWidth = true
            )
        }
    }
}

