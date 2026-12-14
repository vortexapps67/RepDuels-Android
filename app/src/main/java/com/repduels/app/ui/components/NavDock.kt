package com.repduels.app.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repduels.app.ui.theme.Alabaster
import com.repduels.app.ui.theme.EspressoSurface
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
    val frostedBackground = if (colors.isDark) {
        EspressoSurface.copy(alpha = 0.88f)
    } else {
        Alabaster.copy(alpha = 0.92f)
    }
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(16.dp)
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
                    elevation = 14.dp,
                    shape = RepDuelsShapes.Full,
                    ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.12f),
                    spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.14f)
                )
                .clip(RepDuelsShapes.Full)
                .border(1.dp, colors.border, RepDuelsShapes.Full)
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(blurModifier)
                    .background(frostedBackground)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) colors.inverseSurface else Color.Transparent,
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                        label = "navPillBg"
                    )
                    val itemColor by animateColorAsState(
                        targetValue = if (isSelected) colors.inverseOnSurface else colors.onSurfaceVariant,
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                        label = "navItemInk"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RepDuelsShapes.Full)
                            .background(pillColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectTab(tab) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = itemColor,
                            modifier = Modifier.size(20.dp)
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
