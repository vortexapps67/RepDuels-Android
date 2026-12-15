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
import androidx.compose.ui.surface.Surface
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.ide.dp
import com.repduels.app.ui.components.*
import com.repduels.app.ui.theme.RepDuelsTheme

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onNavigate: (Screen) -> Unit = {},
    userName: String = "Athlete",
    showProfile: Boolean = true
) {
    var selectedScreen by remember { mutableStateOf(0) }
    val screens = listOf(
        ScreenItem("Workouts", icon = "🏃"),
        ScreenItem("Duels", icon = "⚔️"),
        ScreenItem("Leaderboard", icon = "🏆"),
        ScreenItem("Profile", icon = "👤")
    )

    // Animated header with frosted glass
    GlassHeader(
        title = "RepDuels",
        showBack = false
    )

    // Draggable nav pill at bottom
    DraggableNavPill(
        items = listOf("Workout", "Duel"),
        selectedIndex = selectedScreen,
        onSelect = { selectedScreen = it }
    )

    // Main content with staggered animations
    BoxWithConstraints(
        minWidth = dp(360),
        minHeight = dp(640)
    ) {
        // Workout section
        if (selectedScreen == 0) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .background(RepDuelsColors.FrostSurface),
                elevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    // Summary metrics
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MetricCard(
                                label = "Total Workouts",
                                value = "128",
                                icon = "💪",
                                accentColor = RepDuelsColors.Obsidian
                            )
                            MetricCard(
                                label = "Calories",
                                value = "2,450",
                                icon = "🔥",
                                accentColor = RepDuelsColors.Midnight
                            )
                        }
                    }

                    // 7-day volume chart
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = 4.dp
                    ) {
                        Text(
                            text = "7-Day Volume Chart",
                            style = TextStyle(
                                color = RepDuelsColors.Slate,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.W600
                            ),
                            modifier = Modifier.padding(16.dp)
                        )

                        // Simple chart representation
                        Row(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ChartBar(
                                label = "Mon",
                                value = 12,
                                maxValue = 20,
                                color = RepDuelsColors.Obsidian
                            )
                            ChartBar(
                                label = "Tue",
                                value = 15,
                                maxValue = 20,
                                color = RepDuelsColors.Obsidian
                            )
                            ChartBar(
                                label = "Wed",
                                value = 9,
                                maxValue = 20,
                                color = RepDuelsColors.Obsidian
                            )
                            ChartBar(
                                label = "Thu",
                                value = 18,
                                maxValue = 20,
                                color = RepDuelsColors.Obsidian
                            )
                            ChartBar(
                                label = "Fri",
                                value = 22,
                                maxValue = 20,
                                color = RepDuelsColors.Obsidian
                            )
                            ChartBar(
                                label = "Sat",
                                value = 25,
                                maxValue = 30,
                                color = RepDuelsColors.Obsidian
                            )
                            ChartBar(
                                label = "Sun",
                                value = 18,
                                maxValue = 30,
                                color = RepDuelsColors.Obsidian
                            )
                        }
                    }

                    // Personal bests
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = 4.dp
                    ) {
                        Text(
                            text = "Personal Bests",
                            style = TextStyle(
                                color = RepDuelsColors.Slate,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.W600
                            ),
                            modifier = Modifier.padding(16.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PBItem(
                                title = "5K Run",
                                value = "28:47",
                                icon = "⏱️",
                                color = RepDuelsColors.Obsidian
                            )
                            PBItem(
                                title = "Max Pull-ups",
                                value = "15",
                                icon = "💪",
                                color = RepDuelsColors.Midnight
                            )
                            PBItem(
                                title = "Long Jump",
                                value = "4.2m",
                                icon = "🏃",
                                color = RepDuelsColors.Slate
                            )
                        }
                    }

                    // Recent activity
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = 4.dp
                    ) {
                        Text(
                            text = "Recent Activity",
                            style = TextStyle(
                                color = RepDuelsColors.Slate,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.W600
                            ),
                            modifier = Modifier.padding(16.dp)
                        )

                        RecentActivityList()
                    }
                }
            }
        }
        // Duels section
        else if (selectedScreen == 1) {
            DuelsScreen()
        }
        // Leaderboard section
        else if (selectedScreen == 2) {
            LeaderboardScreen()
        }
        // Profile section
        else if (selectedScreen == 3) {
            ProfileScreen()
        }
    }
}

@Composable
fun MetricCard(
    label: String,
    value: String,
    icon: String,
    accentColor: Color
) {
    GlassCard(
        modifier = Modifier.width(140.dp).height(80.dp),
        elevation = 2.dp,
        backgroundColor = accentColor.copy(alpha = 0.08f),
        borderColor = accentColor.copy(alpha = 0.2f)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (icon == "💪") androidx.compose.material.icons.filled.ForceMove
                    else if (icon == "🔥") androidx.compose.material.icons.filled.Fireplace
                    else if (icon == "⏱️") androidx.compose.material.icons.filled.AccessTime
                    else androidx.compose.material.icons.filled.Person,
                contentDescription = null,
                tint = accentColor
            )
            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = label,
                    style = TextStyle(
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
                Text(
                    text = value,
                    style = TextStyle(
                        color = RepDuelsColors.Snow,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.W600
                    )
                )
            }
        }
    }
}

@Composable
fun ChartBar(
    label: String,
    value: Int,
    maxValue: Int,
    color: Color
) {
    val barHeight = (value / maxValue.toFloat()) * 100.dp
    val percentage = (value / maxValue.toFloat()) * 100

    Box(
        modifier = Modifier
            .width(32.dp)
            .height(barHeight)
            .background(color, RoundedCornerShape(4.dp))
            .padding(vertical = 4.dp),
        content = {}
    )

    Text(
        text = label,
        style = TextStyle(
            color = RepDuelsColors.Grey,
            fontSize = 10.sp
        ),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .offset(y = barHeight + 4.dp)
    )

    Text(
        text = "${percentage.toInt()}%",
        style = TextStyle(
            color = RepDuelsColors.Grey,
            fontSize = 10.sp
        ),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .offset(y = -4.dp)
    )
}

@Composable
fun PBItem(
    title: String,
    value: String,
    icon: String,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = when (icon) {
                "⏱️" -> androidx.compose.material.icons.filled.AccessTime
                "💪" -> androidx.compose.material.icons.filled.ForceMove
                "🏃" -> androidx.compose.material.icons.filled.PersonRun
                else -> androidx.compose.material.icons.filled.Person
            },
            contentDescription = null,
            tint = color
        )
        Spacer(modifier = Modifier.width(8.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = title,
                style = TextStyle(
                    color = RepDuelsColors.Slate,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal
                )
            )
            Text(
                text = value,
                style = TextStyle(
                    color = color,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.W600
                )
            )
        }
    }
}

@Composable
fun RecentActivityList() {
    var expanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        // Sample recent activities
        items(5) { index ->
            RecentActivityItem(
                title = "Workout $index completed",
                subtitle = "30 min, 350 calories",
                time = "2h ago",
                onClick = { /* handle click */ }
            )
        }
    }
}

@Composable
fun RecentActivityItem(
    title: String,
    subtitle: String,
    time: String,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth().padding(4.dp).height(60.dp),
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
                    text = title,
                    style = TextStyle(
                        color = RepDuelsColors.Snow,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
                Text(
                    text = subtitle,
                    style = TextStyle(
                        color = RepDuelsColors.Grey,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
            }

            Text(
                text = time,
                style = TextStyle(
                    color = RepDuelsColors.Grey,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Normal
                )
            )
        }
    }
}
