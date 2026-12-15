package com.repduels.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FillViewport
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verifier.click
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.ContentColor
import androidx.compose.ui.draw.opacity
import androidx.compose.ui.element.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.repduels.app.ui.components.*
import com.repduels.app.ui.theme.RepDuelsTheme

@Composable
fun DuelsScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {}
) {
    // Header with frosted glass
    GlassHeader(
        title = "Duels",
        showBack = true,
        onBack = onNavigateBack
    )

    // Glass cards for connection states
    BoxWithConstraints(
        minWidth = dp(360),
        minHeight = dp(640)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // Connection status
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                elevation = 4.dp,
                title = "Connection Status",
                subtitle = "Looking for opponent..."
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Start,
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = "Finding opponent",
                            style = TextStyle(
                                color = RepDuelsColors.Snow,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.W600
                            )
                        )
                        Text(
                            text = "Waiting for a challenger...",
                            style = TextStyle(
                                color = RepDuelsColors.Grey,
                                fontSize = 13.sp
                            )
                        )
                    }

                    // Frosted glass pulse indicator
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(24.dp)
                            .background(RepDuelsColors.FrostElevated)
                            .border(2.dp, RepDuelsColors.Obsidian, RoundedCornerShape(12.dp))
                            .shadow(4.dp, RoundedCornerShape(12.dp)),
                        content = {}
                    )
                }
            }

            // Glass card for duel button
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                elevation = 4.dp,
                title = "Start Duel",
                subtitle = "Challenge a friend or find a random opponent"
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Duel",
                        style = TextStyle(
                            color = RepDuelsColors.Slate,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal
                        )
                    )

                    // Frosted glass button
                    Box(
                        modifier = Modifier
                            .width(80.dp)
                            .height(36.dp)
                            .background(RepDuelsColors.Obsidian)
                            .border(1.dp, RepDuelsColors.FrostBorder, RoundedCornerShape(18.dp))
                            .clickable(onClick = { /* start quick duel */ }),
                        content = {}
                    )
                }
            }

            // Recent duels section
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                elevation = 4.dp,
                title = "Recent Duels",
                subtitle = "Your last 5 duels"
            ) {
                RecentDuelList()
            }
        }
    }
}

@Composable
fun GlassCardWithTitle(
    modifier: Modifier = Modifier,
    elevation: Dp = 4.dp,
    title: String,
    subtitle: String? = null,
    content: @Composable (Modifier) -> Unit
) {
    Column(
        modifier = modifier
            .background(RepDuelsColors.FrostBackground)
            .border(1.dp, RepDuelsColors.FrostBorder, RoundedCornerShape(16.dp))
            .shadow(elevation = elevation, shape = RoundedCornerShape(16.dp))
            .padding(16.dp)
            .fillMaxWidth(),
        content = content
    ) {
        // Title row
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = TextStyle(
                    color = RepDuelsColors.Snow,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.W600
                )
            )

            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        color = RepDuelsColors.Grey,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
            }
        }

        // Divider
        Divider(modifier = Modifier.height(1.dp).background(RepDuelsColors.Grey), content = {})

        // Content
        content(Modifier.padding(top = 4.dp))
    }
}

@Composable
fun RecentDuelList() {
    // Sample recent duels
    items(5) { index ->
        RecentDuelItem(
            opponent = "Runner $index",
            result = if (index % 2 == 0) "Win" else "Loss",
            time = "${24 - index}h ago",
            duration = "${15 + index}x3 min"
        )
    }
}

@Composable
fun RecentDuelItem(
    opponent: String,
    result: String,
    time: String,
    duration: String
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth().padding(4.dp).height(72.dp),
        elevation = 2.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Start,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = opponent,
                    style = TextStyle(
                        color = RepDuelsColors.Snow,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
                Text(
                    text = result,
                    style = TextStyle(
                        color = result == "Win" ? RepDuelsColors.Obsidian : RepDuelsColors.Midnight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.W600
                    )
                )
            }

            Column(
                modifier = Modifier.width(60.dp),
                verticalArrangement = Arrangement.End,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = time,
                    style = TextStyle(
                        color = RepDuelsColors.Grey,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
                Text(
                    text = duration,
                    style = TextStyle(
                        color = RepDuelsColors.Slate,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
            }
        }
    }
}
