package com.repduels.app.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
    val tabs = NavTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        // Frosted glass dock container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RepDuelsShapes.Full)
                .background(
                    color = colorScheme.surface.copy(alpha = 0.6f),
                    border = border(
                        1.dp,
                        colorScheme.outline.copy(alpha = 0.5f),
                        RepDuelsShapes.Full
                    )
                )
                .shadow(
                    elevation = 20.dp,
                    shape = RepDuelsShapes.Full,
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.45f)
                )
                .then(
                    if (Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) Modifier.blur(16.dp) else Modifier
                )
        ) {
            // Specular highlight rim (top edge)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.4f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Bottom rim glow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.3f),
                                Color.Transparent
                            )
                        )
                    )
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                val tabCount = tabs.size
                val gap = 6.dp
                val availableWidth = maxWidth - gap * (tabCount - 1) - 16.dp
                val tabWidth = (availableWidth / tabCount).coerceAtLeast(0.dp)

                // Compute pill position for selected tab
                val pillOffset = (tabWidth + gap) * selectedIndex

                // Sliding active-tab pill
                Box(
                    modifier = Modifier
                        .offset(x = pillOffset.dp)
                        .width(tabWidth)
                        .height(52.dp)
                        .clip(RepDuelsShapes.Full)
                        .background(
                            color = colorScheme.primaryContainer
                        )
                        .border(
                            1.dp,
                            colorScheme.outlineVariant,
                            RepDuelsShapes.Full
                        )
                        .shadow(
                            elevation = 4.dp,
                            shape = RepDuelsShapes.Full,
                            ambientColor = Color.Black.copy(alpha = 0.2f),
                            spotColor = Color.Black.copy(alpha = 0.3f)
                        )
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessHigh
                            )
                        )
                ) {
                    // Inner glow on active pill
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RepDuelsShapes.Full)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.3f),
                                        Color.Transparent
                                    ),
                                    start = androidx.compose.ui.graphics.IntOffset(0, -20),
                                    end = androidx.compose.ui.graphics.IntOffset(0, 20)
                                )
                            )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val isSelected = tab == selectedTab
                        val itemColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                colorScheme.onPrimaryContainer
                            } else {
                                colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                            label = "navItemColor$index"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.1f else 0.9f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "navIconScale$index"
                        )
                        val iconTranslateY by animateFloatAsState(
                            targetValue = if (isSelected) -2f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "navIconTranslate$index"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RepDuelsShapes.Full)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    onSelectTab(tab)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = itemColor,
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(iconScale)
                                    .offset(y = iconTranslateY.dp)
                                    .animateContentSize()
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = tab.label.uppercase(),
                                style = MonoSmall.copy(fontSize = 10.5.sp, lineHeight = 13.sp),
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
