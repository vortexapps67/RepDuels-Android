package com.repduels.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.repduels.app.R
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.MatchResult
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.data.QuestItem
import com.repduels.app.data.UserProfile
import com.repduels.app.data.WorkoutSession
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.IconCircleButton
import com.repduels.app.ui.components.InverseCard
import com.repduels.app.ui.components.PrimaryButton
import com.repduels.app.ui.components.SectionHeader
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.theme.Espresso
import com.repduels.app.ui.theme.EspressoBorder
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.OnEspresso
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import com.repduels.app.ui.theme.StoneBorder
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

private data class TierProgress(
    val currentTier: String,
    val nextTier: String?,
    val eloToNext: Int,
    val progressFraction: Float
)

@Composable
fun QuestsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsColors()
    val scope = rememberCoroutineScope()
    val prefs by PreferencesRepository.preferences.collectAsState()

    var profile by remember { mutableStateOf(UserProfile(displayName = "Athlete", elo = 1000)) }
    var matches by remember { mutableStateOf<List<MatchResult>>(emptyList()) }
    var workouts by remember { mutableStateOf<List<WorkoutSession>>(emptyList()) }

    val uid = FirebaseRepository.currentUser?.uid

    LaunchedEffect(uid) {
        val localMatches = PreferencesRepository.getLocalMatches()
        val localWorkouts = PreferencesRepository.getLocalWorkouts()
        if (!uid.isNullOrBlank()) {
            runCatching { FirebaseRepository.getUserProfile(uid) }.getOrNull()?.let { profile = it }
            val remoteMatches = runCatching { FirebaseRepository.getRecentMatches(uid, limit = 20) }
                .getOrDefault(emptyList())
            val remoteWorkouts = runCatching { FirebaseRepository.getUserWorkouts(uid, limit = 20) }
                .getOrDefault(emptyList())
            matches = (remoteMatches + localMatches)
                .distinctBy { it.matchId.ifBlank { it.roomId.ifBlank { it.timestamp.toString() } } }
            workouts = (remoteWorkouts + localWorkouts)
                .distinctBy { it.id.ifBlank { it.createdAt.toString() } }
        } else {
            matches = localMatches
                .distinctBy { it.matchId.ifBlank { it.roomId.ifBlank { it.timestamp.toString() } } }
            workouts = localWorkouts
                .distinctBy { it.id.ifBlank { it.createdAt.toString() } }
        }
    }

    val tierInfo = remember(profile.elo) { computeTierProgress(profile.elo) }
    val totalXp = maxOf(prefs.xp, profile.xp)

    val quests = remember(profile, matches, workouts, prefs.claimedQuestIds) {
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60L * 60L * 1000L
        val recentMatches = matches.filter { it.timestamp == 0L || (now - it.timestamp) <= dayMs }
        val recentWorkouts = workouts.filter { it.createdAt == 0L || (now - it.createdAt) <= dayMs }

        val recentReps = recentMatches.sumOf { it.playerReps } + recentWorkouts.sumOf { it.reps }
        val lifetimeReps = maxOf(profile.totalReps, recentReps)
        val cleanSets = matches.count { it.rejectedReps == 0 && it.formScore >= 95 } +
            workouts.count { it.rejectedReps == 0 && it.avgFormScore >= 95 }
        val rankedWins = maxOf(profile.wins, matches.count { it.won && it.mode == "ranked" })

        listOf(
            QuestItem(
                id = "quest_daily_checkin",
                title = "Arena Calibration Check-In",
                description = "Check in to Season 01 and keep your daily competitive readiness active.",
                progress = 1,
                target = 1,
                xpReward = 25,
                claimed = "quest_daily_checkin" in prefs.claimedQuestIds
            ),
            QuestItem(
                id = "quest_100_reps",
                title = "100 Strict-Depth Reps",
                description = "Complete 100 verified 90° push-up reps across ranked or solo sessions.",
                progress = minOf(lifetimeReps, 100),
                target = 100,
                xpReward = 50,
                claimed = "quest_100_reps" in prefs.claimedQuestIds
            ),
            QuestItem(
                id = "quest_zero_rejection",
                title = "Zero-Rejection Set",
                description = "Finish a duel or solo session with 95%+ form lock and 0 rejected reps.",
                progress = minOf(cleanSets, 1),
                target = 1,
                xpReward = 75,
                claimed = "quest_zero_rejection" in prefs.claimedQuestIds
            ),
            QuestItem(
                id = "quest_ranked_victor",
                title = "Ranked Victor (3 Wins)",
                description = "Claim 3 verified 1v1 victories to climb toward the next ELO division.",
                progress = minOf(rankedWins, 3),
                target = 3,
                xpReward = 100,
                claimed = "quest_ranked_victor" in prefs.claimedQuestIds
            )
        )
    }

    val formattedElo = NumberFormat.getIntegerInstance(Locale.US).format(profile.elo)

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
                Spacer(modifier = Modifier.width(10.dp))
                Image(
                    painter = painterResource(id = R.drawable.repduels_logo),
                    contentDescription = "RepDuels Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RepDuelsShapes.Circle)
                        .border(1.dp, colors.outline, RepDuelsShapes.Circle)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "SEASON 01 · ${tierInfo.currentTier.uppercase()}",
                        style = MonoSmall,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = buildAnnotatedString {
                            append("Daily ")
                            withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = colors.primary)) {
                                append("Quests")
                            }
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onBackground
                    )
                }
            }
            StatusPill(
                text = "$totalXp XP",
                containerColor = colors.inverseSurface,
                contentColor = colors.inverseOnSurface
            )
        }

        HorizontalDivider(thickness = 1.dp, color = colors.outline)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Inverse Division Tier Progress Card
            item(key = "tier_progress") {
                InverseCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CURRENT DIVISION",
                                    style = MonoSmall,
                                    color = StoneBorder
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = buildAnnotatedString {
                                        append("${tierInfo.currentTier} ")
                                        withStyle(
                                            SpanStyle(
                                                fontStyle = FontStyle.Italic,
                                                color = colors.primary
                                            )
                                        ) {
                                            append("Tier")
                                        }
                                    },
                                    style = MaterialTheme.typography.displaySmall,
                                    color = OnEspresso
                                )
                            }
                            StatusPill(
                                text = "$formattedElo ELO",
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (tierInfo.nextTier != null) {
                                        "NEXT: ${tierInfo.nextTier.uppercase()}"
                                    } else {
                                        "APEX DIVISION REACHED"
                                    },
                                    style = MonoSmall,
                                    color = StoneBorder
                                )
                                Text(
                                    text = if (tierInfo.nextTier != null) {
                                        "${tierInfo.eloToNext} ELO TO GO"
                                    } else {
                                        "MAX TIER"
                                    },
                                    style = MonoSmall,
                                    color = StoneBorder
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RepDuelsShapes.Full)
                                    .background(Espresso)
                                    .border(1.dp, EspressoBorder, RepDuelsShapes.Full)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(tierInfo.progressFraction)
                                        .clip(RepDuelsShapes.Full)
                                        .background(colors.primary)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "challenges_header") {
                SectionHeader(
                    title = "TODAY'S CHALLENGES",
                    trailingLabel = "${quests.count { it.claimed }}/${quests.size} CLAIMED"
                )
            }

            items(quests, key = { it.id }) { quest ->
                QuestCard(
                    quest = quest,
                    onClaim = {
                        PreferencesRepository.claimQuest(quest.id, quest.xpReward)
                        if (!uid.isNullOrBlank() && FirebaseRepository.isConfigured) {
                            scope.launch {
                                val updatedXp = PreferencesRepository.preferences.value.xp
                                runCatching {
                                    FirebaseRepository.saveUserProfile(
                                        profile.copy(uid = uid, xp = maxOf(profile.xp, updatedXp))
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun QuestCard(
    quest: QuestItem,
    onClaim: () -> Unit
) {
    val colors = RepDuelsColors()
    val fraction = if (quest.target > 0) {
        (quest.progress.toFloat() / quest.target.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    GalleryCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = quest.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = quest.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Text(
                    text = "${quest.progress} / ${quest.target}",
                    style = MonoSmall,
                    color = if (quest.isCompleted) colors.primary else colors.onSurfaceVariant
                )
            }

            when {
                quest.claimed -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RepDuelsShapes.Full)
                            .background(colors.inverseSurface)
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = colors.inverseOnSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "CLAIMED +${quest.xpReward} XP",
                                style = MonoSmall,
                                color = colors.inverseOnSurface
                            )
                        }
                    }
                }
                quest.isCompleted -> {
                    PrimaryButton(
                        label = "CLAIM +${quest.xpReward} XP REWARD ↗",
                        onClick = onClaim
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RepDuelsShapes.Full)
                            .background(colors.background)
                            .border(1.dp, colors.outline, RepDuelsShapes.Full)
                    ) {
                        if (fraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fraction.coerceAtLeast(0.06f))
                                    .clip(RepDuelsShapes.Full)
                                    .background(colors.primary)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun computeTierProgress(elo: Int): TierProgress {
    val tier = FirebaseRepository.calculateRankTitle(elo)
    return when {
        elo < 1000 -> TierProgress(
            currentTier = tier,
            nextTier = "Silver",
            eloToNext = (1000 - elo).coerceAtLeast(0),
            progressFraction = ((elo - 600).coerceAtLeast(0) / 400f).coerceIn(0.08f, 1f)
        )
        elo < 1200 -> TierProgress(
            currentTier = tier,
            nextTier = "Gold",
            eloToNext = 1200 - elo,
            progressFraction = ((elo - 1000) / 200f).coerceIn(0.05f, 1f)
        )
        elo < 1450 -> TierProgress(
            currentTier = tier,
            nextTier = "Platinum",
            eloToNext = 1450 - elo,
            progressFraction = ((elo - 1200) / 250f).coerceIn(0.05f, 1f)
        )
        elo < 1700 -> TierProgress(
            currentTier = tier,
            nextTier = "Diamond",
            eloToNext = 1700 - elo,
            progressFraction = ((elo - 1450) / 250f).coerceIn(0.05f, 1f)
        )
        elo < 2000 -> TierProgress(
            currentTier = tier,
            nextTier = "Grandmaster",
            eloToNext = 2000 - elo,
            progressFraction = ((elo - 1700) / 300f).coerceIn(0.05f, 1f)
        )
        else -> TierProgress(
            currentTier = tier,
            nextTier = null,
            eloToNext = 0,
            progressFraction = 1f
        )
    }
}

