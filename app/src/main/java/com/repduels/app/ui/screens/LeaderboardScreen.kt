package com.repduels.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repduels.app.ui.components.*
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsTheme

@Composable
fun LeaderboardScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {}
) {
    // Header with frosted glass
    GlassHeader(
        title = "Leaderboard",
        showBack = true,
        onBack = onNavigateBack
    )

    // Glass cards for leaderboard entries
    BoxWithConstraints(
        minWidth = dp(360),
        minHeight = dp(640)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // Period filter pills
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(16.dp, 0.dp),
                elevation = 2.dp,
                backgroundColor = RepDuelsColors.FrostBackground,
                borderColor = RepDuelsColors.FrostBorder,
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PeriodFilterPill("All Time", true)
                    PeriodFilterPill("Weekly", false)
                    PeriodFilterPill("Today", false)
                }
            }

            // Global board header
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                elevation = 4.dp,
                title = "Global Board",
                subtitle = "See how you rank among all RepDuels users"
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#",
                        style = TextStyle(
                            color = RepDuelsColors.Grey,
                            fontSize = 12.sp
                        )
                    )
                    Text(
                        text = "Athlete",
                        style = TextStyle(
                            color = RepDuelsColors.Snow,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.W600
                        )
                    )
                    Text(
                        text = "Score",
                        style = TextStyle(
                            color = RepDuelsColors.Grey,
                            fontSize = 12.sp
                        )
                    )
                }
            }

            // Leaderboard entries
            items(8) { index ->
                LeaderboardEntry(
                    rank = index + 1,
                    name = "Athlete ${7 - index}",
                    score = 2847 - (index * 150),
                    isCurrentUser = index == 0
                )
            }

            // Empty state
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                elevation = 4.dp,
                title = "No Entries",
                subtitle = "Start a duel to appear on the leaderboard"
            ) {
                Text(
                    text = "No leaderboard entries yet.\nStart your first duel to appear here!",
                    style = TextStyle(
                        color = RepDuelsColors.Grey,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    modifier = Modifier.padding(20.dp)
                )
            }
        }
    }
}

@Composable
fun PeriodFilterPill(
    label: String,
    isSelected: Boolean
) {
    Box(
        modifier = Modifier
            .width(72.dp)
            .height(32.dp)
            .background(
                if (isSelected) RepDuelsColors.Obsidian else RepDuelsColors.FrostBackground,
                shape = RoundedCornerShape(20.dp)
            )
            .border(
                1.dp,
                RepDuelsColors.FrostBorder,
                RoundedCornerShape(20.dp)
            )
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = if (isSelected) RepDuelsColors.Snow else RepDuelsColors.Slate,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.W600 else FontWeight.Normal
            ),
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
fun LeaderboardEntry(
    rank: Int,
    name: String,
    score: Int,
    isCurrentUser: Boolean
) {
    val isSelected = rank == 1
    GlassCard(
        modifier = Modifier.fillMaxWidth().height(48.dp).padding(4.dp),
        elevation = 2.dp,
        backgroundColor = if (isCurrentUser) RepDuelsColors.FrostElevated else RepDuelsColors.FrostBackground,
        borderColor = if (isCurrentUser) RepDuelsColors.Obsidian else RepDuelsColors.FrostBorder,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rank badge
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(28.dp)
                    .background(
                        if (isSelected) RepDuelsColors.Obsidian else RepDuelsColors.FrostBackground,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .border(1.dp, RepDuelsColors.FrostBorder, RoundedCornerShape(14.dp))
                    .align(Alignment.Center)
            ) {
                Text(
                    text = "#$rank",
                    style = TextStyle(
                        color = RepDuelsColors.Snow,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.W600
                    ),
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Athlete name
            Text(
                text = name,
                style = TextStyle(
                    color = if (isCurrentUser) RepDuelsColors.Obsidian else RepDuelsColors.Snow,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal
                )
            )

            // Score
            Text(
                text = "$score pts",
                style = TextStyle(
                    color = RepDuelsColors.Grey,
                    fontSize = 12.sp
                )
            )
        }
    }
}
