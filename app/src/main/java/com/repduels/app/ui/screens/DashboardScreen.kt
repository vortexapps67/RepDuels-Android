package com.repduels.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.repduels.app.R
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.LeaderboardEntry
import com.repduels.app.data.MatchResult
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.data.UserProfile
import com.repduels.app.ui.components.EmptyState
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.InverseCard
import com.repduels.app.ui.components.MinimalDivider
import com.repduels.app.ui.components.PrimaryButton
import com.repduels.app.ui.components.SectionHeader
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.theme.EspressoBorder
import com.repduels.app.ui.theme.EspressoSurface
import com.repduels.app.ui.theme.MonoMedium
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.Ochre
import com.repduels.app.ui.theme.OnEspresso
import com.repduels.app.ui.theme.Primary
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import com.repduels.app.ui.theme.StoneBorder
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    onQuickMatchClick: () -> Unit,
    onStartSoloDuel: () -> Unit,
    onChallengeInviteClick: () -> Unit,
    onQuestsClick: () -> Unit,
    onViewLeaderboardClick: () -> Unit,
    onViewProfileClick: () -> Unit,
    onOpenAiCoach: () -> Unit,
    onOpenExerciseReviewer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsColors()
    val prefs by PreferencesRepository.preferences.collectAsState()

    var profile by remember { mutableStateOf(FirebaseRepository.currentUserFallbackProfile()) }
    var recentMatches by remember {
        mutableStateOf(PreferencesRepository.getLocalMatches().take(5))
    }
    var topPlayers by remember { mutableStateOf<List<LeaderboardEntry>>(emptyList()) }

    LaunchedEffect(prefs.onlineMode) {
        val localMatches = PreferencesRepository.getLocalMatches()
        val uid = FirebaseRepository.currentUser?.uid
        if (uid != null && FirebaseRepository.isConfigured && prefs.onlineMode) {
            runCatching { FirebaseRepository.getUserProfile(uid) }.getOrNull()?.let {
                profile = it
            }
            val remote = runCatching { FirebaseRepository.getRecentMatches(uid, limit = 5) }
                .getOrDefault(emptyList())
            val merged = (remote + localMatches)
                .distinctBy { it.matchId.ifBlank { it.roomId.ifBlank { it.timestamp.toString() } } }
                .sortedByDescending { it.timestamp }
                .take(5)
            recentMatches = merged
            runCatching { FirebaseRepository.getLeaderboard(limit = 3) }.getOrNull()?.let {
                topPlayers = it
            }
        } else {
            recentMatches = localMatches.take(5)
        }
    }

    val totalMatches = profile.wins + profile.losses + profile.draws
    val winRate = if (totalMatches > 0) {
        ((profile.wins.toFloat() / totalMatches) * 100f).roundToInt()
    } else {
        0
    }
    val avgForm = if (recentMatches.isNotEmpty()) {
        recentMatches.map { it.formScore }.average().roundToInt()
    } else {
        0
    }
    val handleLabel = profile.displayName.ifBlank { "Athlete" }.let {
        if (it.startsWith("@")) it else "@${it.uppercase(Locale.US)}"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 18.dp,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Row 1: Full-width season + @username + ELO pill so @username never truncates
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SEASON 01 · $handleLabel",
                        style = MonoSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                            .clickable(onClick = onViewProfileClick)
                    )
                    StatusPill(
                        text = "ELO ${profile.elo}",
                        containerColor = colors.inverseSurface,
                        contentColor = colors.inverseOnSurface,
                        modifier = Modifier.clickable(onClick = onViewProfileClick)
                    )
                }

                // Row 2: Brand logo + The Arena + AI Coach pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onViewProfileClick),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.repduels_logo),
                            contentDescription = "RepDuels logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RepDuelsShapes.Circle)
                                .border(1.dp, colors.outline, RepDuelsShapes.Circle)
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = colors.onSurface)) { append("The ") }
                                withStyle(SpanStyle(color = colors.primary, fontStyle = FontStyle.Italic)) { append("Arena") }
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RepDuelsShapes.Full)
                            .clickable(onClick = onOpenAiCoach)
                            .border(1.dp, colors.outline, RepDuelsShapes.Full),
                        shape = RepDuelsShapes.Full,
                        color = colors.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "AI Coach",
                                tint = colors.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "AI COACH",
                                style = MonoSmall,
                                color = colors.onSurface
                            )
                        }
                    }
                }
                MinimalDivider()
            }
        }

        // Online / Offline Mode Switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RepDuelsShapes.Full)
                    .background(colors.surfaceVariant)
                    .border(1.dp, colors.outline, RepDuelsShapes.Full)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val onlineSelected = prefs.onlineMode
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RepDuelsShapes.Full)
                        .background(if (onlineSelected) colors.inverseSurface else Color.Transparent)
                        .clickable { PreferencesRepository.setOnlineMode(true) }
                        .padding(vertical = 9.dp, horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(RepDuelsShapes.Circle)
                            .background(colors.primary)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ONLINE",
                        style = MonoSmall,
                        color = if (onlineSelected) colors.inverseOnSurface else colors.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RepDuelsShapes.Full)
                        .background(if (!onlineSelected) colors.inverseSurface else Color.Transparent)
                        .clickable { PreferencesRepository.setOnlineMode(false) }
                        .padding(vertical = 9.dp, horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = if (!onlineSelected) colors.inverseOnSurface else colors.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "OFFLINE · SOLO",
                        style = MonoSmall,
                        color = if (!onlineSelected) colors.inverseOnSurface else colors.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        // Inverse Streak Card with Sculptural Tally Marks
        item {
            InverseCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "ACTIVE DAILY STREAK",
                                style = MonoSmall,
                                color = StoneBorder
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = OnEspresso)) {
                                        append("${profile.streak} Days ")
                                    }
                                    withStyle(
                                        SpanStyle(
                                            color = if (RepDuelsColors.isDark) StoneBorder else colors.primary,
                                            fontStyle = FontStyle.Italic
                                        )
                                    ) {
                                        append(if (profile.streak > 0) "unbroken" else "ready")
                                    }
                                },
                                style = MaterialTheme.typography.headlineLarge
                            )
                        }

                        StatusPill(
                            text = if (prefs.onlineMode) "LIVE SYNC" else "LOCAL CACHE",
                            containerColor = if (RepDuelsColors.isDark) colors.background else EspressoSurface,
                            contentColor = OnEspresso
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(EspressoBorder)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StreakTallyMarks(
                            streakDays = profile.streak,
                            modifier = Modifier
                                .height(26.dp)
                                .weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (prefs.onlineMode) {
                                "${profile.totalReps} TOTAL REPS"
                            } else {
                                "${prefs.depthGateAngle.toInt()}° MODEL READY"
                            },
                            style = MonoSmall,
                            color = StoneBorder
                        )
                    }
                }
            }
        }

        // Primary Pill CTA
        item {
            PrimaryButton(
                label = if (prefs.onlineMode) {
                    "FIND 1V1 OPPONENT ↗"
                } else {
                    "START SOLO 90S SESSION ↗"
                },
                onClick = if (prefs.onlineMode) onQuickMatchClick else onStartSoloDuel,
                icon = if (prefs.onlineMode) Icons.Outlined.Bolt else Icons.Outlined.PlayArrow,
                fullWidth = true
            )
        }

        // 3-Action Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Outlined.GroupAdd,
                    label = "INVITE 1V1",
                    onClick = onChallengeInviteClick,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Outlined.MilitaryTech,
                    label = "QUESTS",
                    onClick = onQuestsClick,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Outlined.Tune,
                    label = "${prefs.targetReps} REPS",
                    onClick = { PreferencesRepository.cycleTargetReps() },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Exercise Reviewer Quick-Launch Card
        item {
            GalleryCard(
                onClick = onOpenExerciseReviewer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RepDuelsShapes.Circle)
                                .background(colors.primary.copy(alpha = 0.12f))
                                .border(1.dp, colors.primary.copy(alpha = 0.3f), RepDuelsShapes.Circle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.FactCheck,
                                contentDescription = "Exercise Reviewer",
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "AI EXERCISE REVIEWER",
                                style = MonoSmall,
                                color = colors.primary
                            )
                            Text(
                                text = "Log sets & get NVIDIA form insights",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    StatusPill(
                        text = "REVIEW ↗",
                        containerColor = colors.inverseSurface,
                        contentColor = colors.inverseOnSurface
                    )
                }
            }
        }

        // 2-Column Stat Cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GalleryCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "TARGET",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${prefs.targetReps} Target Reps",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "90s ranked cap",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                GalleryCard(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "RECORD (${profile.wins}W-${profile.losses}L)",
                            style = MonoSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "$winRate% Win Rate",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (avgForm > 0) "Avg $avgForm% form" else "Ready for first duel",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Recent Duels Section
        item {
            SectionHeader(
                title = "RECENT DUELS",
                trailingLabel = if (prefs.onlineMode) "LEADERBOARD" else "CACHED LOCALLY",
                onTrailingClick = if (prefs.onlineMode) onViewLeaderboardClick else null
            )
        }

        if (recentMatches.isEmpty()) {
            item {
                GalleryCard {
                    EmptyState(
                        icon = Icons.Outlined.FitnessCenter,
                        title = "No duels recorded yet",
                        subtitle = "Complete an online 1v1 or offline solo ghost session to log verified form telemetry.",
                        actionLabel = if (prefs.onlineMode) "QUEUE DUEL" else "START SOLO",
                        onActionClick = if (prefs.onlineMode) onQuickMatchClick else onStartSoloDuel
                    )
                }
            }
        } else {
            items(
                items = recentMatches,
                key = { it.matchId.ifBlank { it.roomId.ifBlank { it.timestamp.toString() } } }
            ) { match ->
                DashboardMatchRow(match = match)
            }
        }

        // Top Athletes Preview (when online & populated)
        if (topPlayers.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "SEASON 01 STANDINGS",
                    trailingLabel = "SEE ALL",
                    onTrailingClick = onViewLeaderboardClick
                )
            }
            items(items = topPlayers, key = { it.uid }) { entry ->
                GalleryCard(onClick = onViewLeaderboardClick) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "#${entry.rank}",
                                style = MonoMedium,
                                color = if (entry.rank <= 3) colors.primary else colors.onSurfaceVariant
                            )
                            Column {
                                Text(
                                    text = entry.displayName.ifBlank { "Athlete" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "${entry.wins}W · ${entry.losses}L · ${entry.totalReps} REPS",
                                    style = MonoSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EmojiEvents,
                                contentDescription = null,
                                tint = Ochre,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${entry.elo}",
                                style = MonoMedium,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsColors()
    GalleryCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (RepDuelsColors.isDark) OnEspresso else colors.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MonoSmall,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardMatchRow(match: MatchResult) {
    val colors = RepDuelsColors()
    val oppName = match.opponentName.ifBlank { "Opponent" }.let {
        if (it.startsWith("@") || it.contains("Ghost", ignoreCase = true)) it else "@$it"
    }
    val badgeText = when {
        match.isDraw -> "DRAW"
        match.won && match.eloDelta > 0 -> "WIN +${match.eloDelta}"
        match.won -> "WIN"
        match.eloDelta < 0 -> "LOSS ${match.eloDelta}"
        else -> "LOSS"
    }
    val badgeBg = when {
        match.won -> colors.primary
        match.isDraw -> Ochre
        else -> colors.inverseSurface
    }
    val badgeFg = when {
        match.won -> colors.onPrimary
        match.isDraw -> colors.onPrimary
        else -> colors.inverseOnSurface
    }

    GalleryCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "VS $oppName",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${match.playerReps}–${match.opponentReps} · ${match.formScore}% FORM · ${match.mode.uppercase()}",
                    style = MonoSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                text = badgeText,
                containerColor = badgeBg,
                contentColor = badgeFg
            )
        }
    }
}

@Composable
private fun StreakTallyMarks(
    streakDays: Int,
    modifier: Modifier = Modifier
) {
    val capped = streakDays.coerceIn(0, 20)
    Canvas(modifier = modifier) {
        val h = size.height
        if (capped == 0) {
            // Subtle baseline placeholders when streak is 0
            for (i in 0 until 5) {
                val x = 8f + i * 16f
                drawLine(
                    color = EspressoBorder,
                    start = Offset(x, 4f),
                    end = Offset(x - 1f, h - 4f),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
            }
            return@Canvas
        }

        val fullGroups = capped / 5
        val remainder = capped % 5
        var cursorX = 6f
        val strokeSpacing = 14f

        repeat(fullGroups) {
            val groupStart = cursorX
            for (i in 0 until 4) {
                val x = groupStart + i * strokeSpacing
                drawLine(
                    color = OnEspresso,
                    start = Offset(x + 1f, 3f),
                    end = Offset(x, h - 3f),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )
            }
            val groupEnd = groupStart + 3 * strokeSpacing
            drawLine(
                color = Primary,
                start = Offset(groupStart - 6f, h * 0.72f),
                end = Offset(groupEnd + 6f, h * 0.25f),
                strokeWidth = 4.5f,
                cap = StrokeCap.Round
            )
            cursorX = groupEnd + 24f
        }

        for (i in 0 until remainder) {
            val x = cursorX + i * strokeSpacing
            drawLine(
                color = Ochre,
                start = Offset(x + 1f, 3f),
                end = Offset(x, h - 3f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }
    }
}

