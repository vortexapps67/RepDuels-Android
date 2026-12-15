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
fun WorkoutsScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    selectedCategory: Int = 0,
    onCategorySelect: (Int) -> Unit = {},
    showFilters: Boolean = true
) {
    // Header with frosted glass
    GlassHeader(
        title = "Workouts",
        showBack = true,
        onBack = onNavigateBack
    )

    // Category filter pills
    if (showFilters) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(16.dp, 0.dp),
            elevation = 2.dp,
            backgroundColor = RepDuelsColors.FrostBackground,
            borderColor = RepDuelsColors.FrostBorder,
            shape = RoundedCornerShape(20.dp)
        ) {
            DraggableThemePill(
                items = listOf("All", "Cardio", "Strength", "Flexibility"),
                selectedIndex = selectedCategory,
                onSelect = { onCategorySelect(it) }
            )
        }
    }

    // Exercise cards grid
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
            // Sample exercise cards by category
            items(4) { index ->
                ExerciseCardByCategory(
                    categoryIndex = index,
                    onSelect = { /* handle selection */ }
                )
            }
        }
    }
}

@Composable
fun ExerciseCardByCategory(
    categoryIndex: Int,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit = {}
) {
    val categoryNames = listOf("Running", "Weightlifting", "Yoga", "HIIT")
    val categoryColors = listOf(
        RepDuelsColors.Obsidian,
        RepDuelsColors.Midnight,
        RepDuelsColors.Slate,
        RepDuelsColors.Grey
    )
    val categoryIcons = listOf("🏃", "🏋️", "🧘", "⚡")

    val category = categoryNames[categoryIndex]
    val color = categoryColors[categoryIndex]
    val icon = categoryIcons[categoryIndex]

    GlassCard(
        modifier = modifier
            .width((dp(160)))
            .height(dp(200))
            .background(color.copy(alpha = 0.05f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .shadow(2.dp, RoundedCornerShape(16.dp)),
        elevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Category icon
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(40.dp)
                    .background(color)
                    .border(1.dp, RepDuelsColors.FrostBorder, RoundedCornerShape(10.dp))
                    .align(Alignment.CenterVertically)
            ) {
                Text(
                    text = icon,
                    modifier = Modifier.size(24.dp),
                    style = TextStyle(
                        color = RepDuelsColors.Snow,
                        fontSize = 20.sp
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = category,
                style = TextStyle(
                    color = RepDuelsColors.Snow,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.W600
                )
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Duration and calories
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.End,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "45 min",
                        style = TextStyle(
                            color = RepDuelsColors.Grey,
                            fontSize = 11.sp
                        )
                    )
                    Text(
                        text = "320 cal",
                        style = TextStyle(
                            color = RepDuelsColors.Slate,
                            fontSize = 11.sp
                        )
                    )
                }

                // Frosted glass progress indicator
                Box(
                    modifier = Modifier
                        .width(80.dp)
                        .height(8.dp)
                        .background(RepDuelsColors.FrostElevated)
                        .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(4.dp)),
                    content = {}
                )
            }
        }
    }
}
