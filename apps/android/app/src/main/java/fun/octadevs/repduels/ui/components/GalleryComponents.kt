package `fun`.octadevs.repduels.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `fun`.octadevs.repduels.ui.theme.PillShape
import `fun`.octadevs.repduels.ui.theme.RepDuelsColors

enum class NavTab(val label: String, val icon: ImageVector, val accent: Color) {
    HOME("Home", Icons.Outlined.Home, RepDuelsColors.BurntClay),
    WORKOUTS("Train", Icons.Outlined.FitnessCenter, RepDuelsColors.Ochre),
    TRACKER("Track", Icons.Outlined.MonitorWeight, RepDuelsColors.Success),
    COACH("Coach", Icons.Outlined.AutoAwesome, RepDuelsColors.Violet),
    DUELS("Duels", Icons.Outlined.Bolt, RepDuelsColors.ElectricBlue),
    PROFILE("Profile", Icons.Outlined.Person, RepDuelsColors.BurntClay),
    SETTINGS("Settings", Icons.Outlined.Settings, RepDuelsColors.Ochre)
}

@Composable
fun FloatingNavDock(
    selectedTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(PillShape)
                .background(RepDuelsColors.EspressoSurface.copy(alpha = 0.96f))
                .border(1.dp, RepDuelsColors.EspressoBorder, PillShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) tab.accent else Color.Transparent,
                    animationSpec = tween(220),
                    label = "dock_bg"
                )
                val selectedTextColor = if (tab.accent == RepDuelsColors.Ochre) {
                    RepDuelsColors.ObsidianBlack
                } else {
                    RepDuelsColors.ClassicLinen
                }
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) selectedTextColor else RepDuelsColors.AlabasterMuted,
                    animationSpec = tween(220),
                    label = "dock_fg"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(PillShape)
                        .background(bgColor)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 7.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 7.5.sp,
                            letterSpacing = 0.3.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = contentColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip
                    )
                }
            }
        }
    }
}

@Composable
fun GalleryBadge(
    text: String,
    accentColor: Color = RepDuelsColors.PrimaryVermilion,
    backgroundColor: Color = RepDuelsColors.EspressoElevated,
    borderColor: Color = RepDuelsColors.EspressoBorder,
    dotColor: Color? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(PillShape)
            .background(backgroundColor)
            .border(1.dp, borderColor, PillShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.2.sp,
                color = accentColor
            )
        )
    }
}

@Composable
fun TallyMarks(
    count: Int,
    modifier: Modifier = Modifier,
    color: Color = RepDuelsColors.Ochre
) {
    val displayCount = count.coerceIn(0, 25)
    val groupsOfFive = displayCount / 5
    val remainder = displayCount % 5

    Canvas(
        modifier = modifier
            .height(24.dp)
            .width((groupsOfFive * 34 + remainder * 7 + 8).coerceAtLeast(24).dp)
    ) {
        val stroke = 2.6.dp.toPx()
        var x = 4.dp.toPx()
        val topY = 3.dp.toPx()
        val bottomY = size.height - 3.dp.toPx()
        val spacing = 6.dp.toPx()

        repeat(groupsOfFive) {
            val groupStart = x
            for (i in 0 until 4) {
                drawLine(
                    color = color,
                    start = Offset(x, topY),
                    end = Offset(x, bottomY),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                x += spacing
            }
            // Diagonal 5th tally slash
            drawLine(
                color = RepDuelsColors.PrimaryVermilion,
                start = Offset(groupStart - 3.dp.toPx(), bottomY - 2.dp.toPx()),
                end = Offset(x - spacing + 4.dp.toPx(), topY + 2.dp.toPx()),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            x += 10.dp.toPx()
        }

        repeat(remainder) {
            drawLine(
                color = color,
                start = Offset(x, topY),
                end = Offset(x, bottomY),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            x += spacing
        }
    }
}
