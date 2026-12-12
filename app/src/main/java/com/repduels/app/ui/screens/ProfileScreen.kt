package com.repduels.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.MatchResult
import com.repduels.app.data.UserProfile
import com.repduels.app.ui.theme.Ochre
import com.repduels.app.ui.theme.Primary

private data class AchievementBadge(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val unlocked: Boolean
)

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier
) {
    var profile by remember { mutableStateOf(UserProfile(displayName = "Athlete", elo = 1000)) }
    var matches by remember { mutableStateOf<List<MatchResult>>(emptyList()) }

    LaunchedEffect(Unit) {
        val uid = FirebaseRepository.currentUser?.uid
        if (uid != null) {
            runCatching { FirebaseRepository.getUserProfile(uid) }.getOrNull()?.let { profile = it }
            runCatching { FirebaseRepository.getRecentMatches(uid, limit = 20) }.getOrNull()?.let { matches = it }
        }
    }

    val badges = remember(profile) {
        listOf(
            AchievementBadge("First Duel", "Complete 1 match", Icons.Default.FitnessCenter, (profile.wins + profile.losses) >= 1),
            AchievementBadge("Century Club", "100+ total reps", Icons.Default.LocalFireDepartment, profile.totalReps >= 100),
            AchievementBadge("Contender", "Reach 1200 ELO", Icons.Default.EmojiEvents, profile.elo >= 1200)
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Avatar + Name + Rank
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(2.dp, Primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Avatar",
                        tint = Primary,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = profile.displayName.ifBlank { "Athlete" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Global • ${profile.elo} ELO",
                    style = MaterialTheme.typography.labelLarge,
                    color = Primary
                )
            }
        }

        // Stats Summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatCard("Wins", profile.wins.toString(), Modifier.weight(1f))
                ProfileStatCard("Losses", profile.losses.toString(), Modifier.weight(1f))
                ProfileStatCard("Best Set", profile.bestSet.toString(), Modifier.weight(1f))
                ProfileStatCard("Streak", profile.streak.toString(), Modifier.weight(1f))
            }
        }

        // Achievement Badges
        item {
            Text(
                text = "Achievements",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(badges) { badge ->
                    Card(
                        modifier = Modifier
                            .width(140.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (badge.unlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(
                                imageVector = badge.icon,
                                contentDescription = null,
                                tint = if (badge.unlocked) Ochre else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = badge.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = badge.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Match History
        item {
            Text(
                text = "Match History",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (matches.isEmpty()) {
            item {
                Text(
                    text = "No matches played yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(matches) { match ->
                MatchResultRow(match)
            }
        }
    }
}

@Composable
private fun ProfileStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
