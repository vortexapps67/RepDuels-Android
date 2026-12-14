package com.repduels.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.repduels.app.data.FirebaseRepository
import com.repduels.app.data.LeaderboardEntry
import com.repduels.app.data.UserProfile
import com.repduels.app.ui.components.AvatarBadge
import com.repduels.app.ui.components.EmptyState
import com.repduels.app.ui.components.GalleryCard
import com.repduels.app.ui.components.InverseCard
import com.repduels.app.ui.components.LoadingState
import com.repduels.app.ui.components.SectionHeader
import com.repduels.app.ui.components.StatusPill
import com.repduels.app.ui.theme.MonoLarge
import com.repduels.app.ui.theme.MonoMedium
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.OnEspresso
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

enum class LeaderboardFilter(val label: String) {
    GLOBAL("Global"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    COUNTRY("Country")
}

@Composable
fun LeaderboardScreen(
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsTheme.colors
    var selectedFilter by remember { mutableStateOf(LeaderboardFilter.GLOBAL) }
    var rawEntries by remember { mutableStateOf<List<LeaderboardEntry>>(emptyList()) }
    var currentProfile by remember { mutableStateOf<UserProfile?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    val currentUid = FirebaseRepository.currentUser?.uid

    LaunchedEffect(Unit) {
        isLoading = true
        val fetched = runCatching { FirebaseRepository.getLeaderboard(limit = 50) }.getOrDefault(emptyList())
        val profile = if (!currentUid.isNullOrBlank()) {
            runCatching { FirebaseRepository.getUserProfile(currentUid) }.getOrNull()
        } else {
            null
        }
        rawEntries = fetched
        currentProfile = profile
        isLoading = false
    }

    val filteredEntries = remember(rawEntries, selectedFilter, currentProfile) {
        val sorted = when (selectedFilter) {
            LeaderboardFilter.GLOBAL -> rawEntries.sortedByDescending { it.elo }
            LeaderboardFilter.WEEKLY -> rawEntries.sortedWith(
                compareByDescending<LeaderboardEntry> { it.wins }.thenByDescending { it.elo }
            )
            LeaderboardFilter.MONTHLY -> rawEntries.sortedWith(
                compareByDescending<LeaderboardEntry> { it.totalReps }.thenByDescending { it.elo }
            )
            LeaderboardFilter.COUNTRY -> {
                val userCountry = currentProfile?.country?.takeIf {
                    it.isNotBlank() && !it.equals("Global", ignoreCase = true)
                }
                if (userCountry != null) {
                    val matching = rawEntries.filter { it.country.equals(userCountry, ignoreCase = true) }
                    (if (matching.isNotEmpty()) matching else rawEntries).sortedByDescending { it.elo }
                } else {
                    rawEntries.sortedWith(compareBy<LeaderboardEntry> { it.country }.thenByDescending { it.elo })
                }
            }
        }
        sorted.mapIndexed { index, entry -> entry.copy(rank = index + 1) }
    }

    val currentUserEntry = remember(filteredEntries, currentUid, currentProfile) {
        when {
            !currentUid.isNullOrBlank() -> {
                filteredEntries.firstOrNull { it.uid == currentUid }
                    ?: currentProfile?.let { p ->
                        LeaderboardEntry(
                            uid = p.uid,
                            displayName = p.displayName.ifBlank { "Athlete" },
                            photoUrl = p.resolvedPhotoUrl(),
                            photoURL = p.resolvedPhotoUrl(),
                            country = p.country.ifBlank { "Global" },
                            elo = p.elo,
                            wins = p.wins,
                            losses = p.losses,
                            draws = p.draws,
                            totalReps = p.totalReps,
                            rankTitle = p.rankTitle.ifBlank { FirebaseRepository.calculateRankTitle(p.elo) },
                            rank = filteredEntries.size + 1
                        )
                    }
            }
            else -> null
        }
    }

    val rankPillText = currentUserEntry?.let { "RANK #${it.rank}" } ?: "SEASON 01"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Editorial Gallery Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SEASON 01 STANDINGS",
                    style = MonoSmall,
                    color = colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildAnnotatedString {
                        append("Global ")
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = colors.primary)) {
                            append("Board")
                        }
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onBackground
                )
            }
            StatusPill(
                text = rankPillText,
                containerColor = colors.inverseSurface,
                contentColor = colors.inverseOnSurface
            )
        }

        HorizontalDivider(thickness = 1.dp, color = colors.border)

        Spacer(modifier = Modifier.height(14.dp))

        // Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LeaderboardFilter.entries.forEach { filter ->
                val selected = filter == selectedFilter
                val bgColor by animateColorAsState(
                    targetValue = if (selected) colors.inverseSurface else colors.surfaceVariant,
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    label = "lbFilterBg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (selected) colors.inverseOnSurface else colors.onSurfaceVariant,
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    label = "lbFilterText"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RepDuelsShapes.Full)
                        .background(bgColor)
                        .then(
                            if (!selected) Modifier.border(1.dp, colors.border, RepDuelsShapes.Full)
                            else Modifier
                        )
                        .clickable { selectedFilter = filter }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter.label.uppercase(),
                        style = MonoSmall,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when {
            isLoading -> {
                LoadingState(
                    message = "LOADING SEASON 01 STANDINGS...",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 112.dp)
                )
            }
            filteredEntries.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 112.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        icon = Icons.Outlined.EmojiEvents,
                        title = "No rankings available yet",
                        subtitle = if (FirebaseRepository.isConfigured) {
                            "Complete ranked duels to claim your place on the Season 01 board."
                        } else {
                            "Online leaderboard is unavailable in offline mode."
                        }
                    )
                }
            }
            else -> {
                val topThree = filteredEntries.take(3)
                val remaining = filteredEntries.drop(3)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = 112.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (currentUserEntry != null) {
                        item(key = "pinned_self") {
                            SectionHeader(
                                title = "YOUR STANDING",
                                trailingLabel = currentUserEntry.rankTitle.uppercase()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            PinnedAthleteCard(
                                entry = currentUserEntry,
                                streak = currentProfile?.streak ?: 0
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    item(key = "top_header") {
                        SectionHeader(
                            title = "SEASON 01 LEADERBOARD",
                            trailingLabel = when (selectedFilter) {
                                LeaderboardFilter.GLOBAL -> "GLOBAL ELO"
                                LeaderboardFilter.WEEKLY -> "BY WINS"
                                LeaderboardFilter.MONTHLY -> "BY VOLUME"
                                LeaderboardFilter.COUNTRY -> currentProfile?.country?.uppercase() ?: "BY REGION"
                            }
                        )
                    }

                    items(topThree, key = { "top_${it.uid.ifBlank { it.rank.toString() }}" }) { entry ->
                        TopThreeHighlightRow(
                            entry = entry,
                            isCurrentUser = entry.uid == currentUid
                        )
                    }

                    if (remaining.isNotEmpty()) {
                        item(key = "rest_header") {
                            Spacer(modifier = Modifier.height(6.dp))
                            SectionHeader(title = "CHALLENGERS")
                        }
                        items(remaining, key = { "rest_${it.uid.ifBlank { it.rank.toString() }}" }) { entry ->
                            LeaderboardStandingsRow(
                                entry = entry,
                                isCurrentUser = entry.uid == currentUid
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopThreeHighlightRow(
    entry: LeaderboardEntry,
    isCurrentUser: Boolean
) {
    val colors = RepDuelsTheme.colors
    val rankLabel = String.format(Locale.US, "#%02d", entry.rank)
    val rankAccent = when (entry.rank) {
        1 -> colors.primary
        2 -> colors.ochre
        else -> colors.onSurfaceVariant
    }
    val totalGames = entry.wins + entry.losses + entry.draws
    val winRate = if (totalGames > 0) ((entry.wins.toFloat() / totalGames) * 100f).roundToInt() else 0
    val formattedElo = NumberFormat.getIntegerInstance(Locale.US).format(entry.elo)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RepDuelsShapes.Medium,
        color = colors.surfaceVariant,
        contentColor = colors.onSurface,
        border = BorderStroke(
            width = if (entry.rank == 1 || isCurrentUser) 1.5.dp else 1.dp,
            color = if (entry.rank == 1) colors.primary.copy(alpha = 0.55f) else colors.border
        ),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = rankLabel,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    color = rankAccent,
                    modifier = Modifier.width(44.dp)
                )
                AvatarBadge(
                    name = entry.displayName,
                    imageUrl = entry.resolvedPhotoUrl().ifBlank { null },
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatHandle(entry.displayName),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$winRate% WIN · ${entry.totalReps} REPS · ${entry.rankTitle.uppercase()}",
                        style = MonoSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedElo,
                    style = MonoLarge,
                    color = if (entry.rank == 1) colors.primary else colors.onSurface
                )
                Text(
                    text = "ELO",
                    style = MonoSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LeaderboardStandingsRow(
    entry: LeaderboardEntry,
    isCurrentUser: Boolean
) {
    val colors = RepDuelsTheme.colors
    val rankLabel = String.format(Locale.US, "#%02d", entry.rank)
    val totalGames = entry.wins + entry.losses + entry.draws
    val winRate = if (totalGames > 0) ((entry.wins.toFloat() / totalGames) * 100f).roundToInt() else 0
    val formattedElo = NumberFormat.getIntegerInstance(Locale.US).format(entry.elo)

    GalleryCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = rankLabel,
                    style = MonoMedium,
                    color = if (isCurrentUser) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.width(42.dp)
                )
                AvatarBadge(
                    name = entry.displayName,
                    imageUrl = entry.resolvedPhotoUrl().ifBlank { null },
                    size = 36.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatHandle(entry.displayName),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$winRate% WIN · ${entry.wins}W-${entry.losses}L · ${entry.country.uppercase()}",
                        style = MonoSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formattedElo,
                style = MonoMedium,
                color = colors.onSurface
            )
        }
    }
}

@Composable
private fun PinnedAthleteCard(
    entry: LeaderboardEntry,
    streak: Int
) {
    val colors = RepDuelsTheme.colors
    val rankLabel = String.format(Locale.US, "#%02d", entry.rank)
    val totalGames = entry.wins + entry.losses + entry.draws
    val winRate = if (totalGames > 0) ((entry.wins.toFloat() / totalGames) * 100f).roundToInt() else 0
    val formattedElo = NumberFormat.getIntegerInstance(Locale.US).format(entry.elo)

    InverseCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = rankLabel,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontStyle = FontStyle.Italic,
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.primary,
                    modifier = Modifier.width(46.dp)
                )
                AvatarBadge(
                    name = entry.displayName,
                    imageUrl = entry.resolvedPhotoUrl().ifBlank { null },
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${formatHandle(entry.displayName)} (YOU)",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$winRate% WIN · ${streak}D STREAK · ${entry.totalReps} REPS",
                        style = MonoSmall,
                        color = OnEspresso.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedElo,
                    style = MonoLarge
                )
                Text(
                    text = "ELO",
                    style = MonoSmall,
                    color = colors.primary
                )
            }
        }
    }
}

private fun formatHandle(name: String): String {
    val clean = name.trim().ifBlank { "ATHLETE" }
    return if (clean.startsWith("@")) clean.uppercase() else "@${clean.uppercase()}"
}
