package com.repduels.app.ui.components

import android.os.Build
import androidx.compose.animation.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pointerPointerIcon
import androidx.compose.foundation.pointerInput
import androidx.compose.foundation.pointerInput.pointerInput
import androidx.compose.foundation.pointerInput.detectDragGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerIcon
import androidx.compose.ui.input.pointer.SystemPointerIcon
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repduels.app.ui.theme.MonoSmall
import com.repduels.app.ui.theme.RepDuelsShapes
import com.repduels.app.ui.theme.RepDuelsColors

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

    // Draggable pill state
    val dragOffset by animateFloatAsState(
        targetValue = 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "navPillDragOffset"
    )

    val pillX by animateDpAsState(
        targetValue = 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "navPillX"
    )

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
                .clip(RepDuelsShapes.FullShape)
                .background(
                    color = androidx.compose.material3.LocalColorScheme.current.surface.copy(alpha = 0.6f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        androidx.compose.material3.LocalColorScheme.current.outline.copy(alpha = 0.5f)
                    )
                )
                .shadow(
                    elevation = 20.dp,
                    shape = RepDuelsShapes.FullShape,
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.45f)
                )
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(16.dp) else Modifier
                )
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { _, dragAmount ->
                            // Start drag from current pill position
                        },
                        onDrag = { _, dragAmount ->
                            // Horizontal drag moves the pill
                        },
                        onDragEnd = { }
                    )
                }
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

                // Sliding active-tab pill (draggable)
                Box(
                    modifier = Modifier
                        .offset(x = pillOffset.dp + dragOffset.dp)
                        .width(tabWidth)
                        .height(52.dp)
                        .clip(RepDuelsShapes.FullShape)
                        .background(
                            color = androidx.compose.material3.LocalColorScheme.current.primaryContainer
                        )
                        .border(
                            1.dp,
                            androidx.compose.material3.LocalColorScheme.current.outlineVariant,
                            RepDuelsShapes.FullShape
                        )
                        .shadow(
                            elevation = 4.dp,
                            shape = RepDuelsShapes.FullShape,
                            ambientColor = Color.Black.copy(alpha = 0.2f),
                            spotColor = Color.Black.copy(alpha = 0.3f)
                        )
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessHigh
                            )
                        )
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { _, dragAmount ->
                                },
                                onDrag = { _, dragAmount ->
                                    // Pill follows drag horizontally within bounds
                                },
                                onDragEnd = { _, dragAmount ->
                                    // Snap to nearest tab on release
                                }
                            )
                        }
                        .pointerIcon(SystemPointerIcon.Hand)
                ) {
                    // Inner glow on active pill
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RepDuelsShapes.FullShape)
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
                                androidx.compose.material3.LocalColorScheme.current.onPrimaryContainer
                            } else {
                                androidx.compose.material3.LocalColorScheme.current.onSurfaceVariant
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
                                .clip(RepDuelsShapes.FullShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    onSelectTab(tab)
                                }
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { _, dragAmount ->
                                        },
                                        onDrag = { change, dragAmount ->
                                            // Allow pill to be dragged from any tab
                                        },
                                        onDragEnd = { _, dragAmount -> }
                                    )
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