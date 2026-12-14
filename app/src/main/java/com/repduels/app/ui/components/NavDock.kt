package com.repduels.app.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsTheme

enum class NavTab(
    val label: String,
    val icon: ImageVector,
    val route: String
) {
    Arena("Arena", Icons.Outlined.Bolt, "dashboard"),
    Duel("Duel", Icons.Outlined.Videocam, "duel_history"),
    Board("Board", Icons.Outlined.Leaderboard, "leaderboard"),
    Profile("Profile", Icons.Outlined.Person, "profile")
}

@Composable
fun NavDock(
    selectedTab: NavTab,
    onSelectTab: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsTheme.colors
    val frostedBackground = colors.surface.copy(alpha = 0.78f)
    val specularBrush = Brush.verticalGradient(
        colors = listOf(
            colors.specularHighlight,
            colors.border.copy(alpha = 0.25f)
        )
    )
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(20.dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = RepDuelsShapes.Full,
                    ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.50f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.16f)
                )
                .clip(RepDuelsShapes.Full)
                .border(1.dp, colors.border.copy(alpha = 0.75f), RepDuelsShapes.Full)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(blurModifier)
                    .background(frostedBackground)
            )
            // Subtle 1.dp inner specular highlight border
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(1.dp)
                    .border(1.dp, specularBrush, RepDuelsShapes.Full)
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp)
            ) {
                val tabs = NavTab.entries
                val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
                val gap = 4.dp
                val tabWidth = ((maxWidth - gap * (tabs.size - 1)) / tabs.size).coerceAtLeast(0.dp)
                val indicatorOffset by animateDpAsState(
                    targetValue = (tabWidth + gap) * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "navIndicatorOffset"
                )

                // Sliding active-tab pill indicator
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .height(50.dp)
                        .clip(RepDuelsShapes.Full)
                        .background(colors.inverseSurface)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab == selectedTab
                        val itemColor by animateColorAsState(
                            targetValue = if (isSelected) colors.inverseOnSurface else colors.onSurfaceVariant,
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                            label = "navItemInk"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.08f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "navIconScale"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RepDuelsShapes.Full)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onSelectTab(tab) }
                                .padding(vertical = 7.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = itemColor,
                                modifier = Modifier
                                    .size(20.dp)
                                    .scale(iconScale)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label.uppercase(),
                                style = MonoSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                                color = itemColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
