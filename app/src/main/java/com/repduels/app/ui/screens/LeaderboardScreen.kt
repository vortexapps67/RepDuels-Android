package com.repduels.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repduels.app.ui.components.GlassCard
import com.repduels.app.ui.components.GlassHeader
import com.repduels.app.ui.theme.RepDuelsColors

private data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val division: String,
    val xp: Int
)

private val sampleEntries = listOf(
    LeaderboardEntry(1, "ALEX K.", "OBSIDIAN I", 4820),
    LeaderboardEntry(2, "MAYA R.", "OBSIDIAN II", 4510),
    LeaderboardEntry(3, "DEV P.", "SLATE I", 4190),
    LeaderboardEntry(4, "JORDAN T.", "SLATE II", 3870),
    LeaderboardEntry(5, "SAMIRA N.", "STONE I", 3540)
)

@Composable
fun LeaderboardScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {}
) {
    val colors = RepDuelsColors()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassHeader(
            title = "Leaderboard",
            showBack = false,
            onBack = onNavigateBack
        )

        sampleEntries.forEach { entry ->
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "#${entry.rank}  ${entry.name}",
                            color = colors.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = entry.division,
                            color = colors.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = "${entry.xp} XP",
                        color = colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
