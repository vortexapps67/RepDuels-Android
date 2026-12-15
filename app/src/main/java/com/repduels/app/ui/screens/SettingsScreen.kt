package com.repduels.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.repduels.app.ui.theme.AppThemeMode
import com.repduels.app.ui.theme.RepDuelsColors
import com.repduels.app.ui.theme.RepDuelsTheme

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onSignOut: () -> Unit = {},
    themeMode: AppThemeMode = AppThemeMode.DARK,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    showLogout: Boolean = false,
    onLogout: () -> Unit = {}
) {
    // Header with frosted glass
    GlassHeader(
        title = "Settings",
        showBack = true,
        onBack = onNavigateBack
    )

    // Appearance section
    GlassCard(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp, 20.dp),
        elevation = 4.dp,
        title = "Appearance",
        trailingIcon = "🎨"
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Theme",
                style = TextStyle(
                    color = RepDuelsColors.Snow,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal
                )
            )

            // Draggable theme pills
            Column(
                modifier = Modifier
                    .width(100.dp)
                    .height(36.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DraggableThemePill(
                    items = listOf("Dark", "Light"),
                    selectedIndex = if (themeMode == AppThemeMode.DARK) 0 else 1,
                    onSelect = { newIndex ->
                        val mode = if (newIndex == 0) AppThemeMode.DARK else AppThemeMode.LIGHT
                        onThemeModeChange(mode)
                    }
                )
            }
        }
    }

    // Calibration Sensitivity section
    GlassCard(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp, 20.dp),
        elevation = 4.dp,
        title = "Calibration Sensitivity",
        trailingIcon = "⚙️"
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sensitivity Level",
                style = TextStyle(
                    color = RepDuelsColors.Slate,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal
                )
            )

            // Slider with glass effect
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(RepDuelsColors.FrostBackground)
                    .border(1.dp, RepDuelsColors.FrostBorder, RoundedCornerShape(20.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Low",
                    style = TextStyle(
                        color = RepDuelsColors.Grey,
                        fontSize = 12.sp
                    ),
                    modifier = Modifier.width(40.dp)
                )

                Box(
                    modifier = Modifier
                        .width(160.dp)
                        .height(24.dp)
                        .background(RepDuelsColors.Obsidian)
                        .border(1.dp, RepDuelsColors.FrostBorder, RoundedCornerShape(12.dp)),
                    content = {}
                )

                Text(
                    text = "High",
                    style = TextStyle(
                        color = RepDuelsColors.Grey,
                        fontSize = 12.sp
                    ),
                    modifier = Modifier.width(40.dp)
                )
            }
        }
    }

    // Feedback Cues section
    GlassCard(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp, 20.dp),
        elevation = 4.dp,
        title = "Feedback Cues",
        trailingIcon = "💬"
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Haptic Feedback",
                style = TextStyle(
                    color = RepDuelsColors.Slate,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal
                )
            )

            Switch(
                checked = true,
                onCheckedChange = { /* handle change */ },
                style = SwitchStyle(
                    thumbColor = {
                        if (it) RepDuelsColors.Obsidian else RepDuelsColors.FrostBorder
                    },
                    trackColor = {
                        if (it) RepDuelsColors.FrostBackground else RepDuelsColors.FrostElevated
                    }
                )
            )
        }
    }

    // Default Time Limit section
    GlassCard(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp, 20.dp),
        elevation = 4.dp,
        title = "Default Time Limit",
        trailingIcon = "⏱️"
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "30 minutes",
                style = TextStyle(
                    color = RepDuelsColors.Slate,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal
                )
            )

            Icon(
                imageVector = androidx.compose.material.icons.filled.ArrowDropDown,
                contentDescription = null,
                tint = RepDuelsColors.Grey
            )
        }
    }

    // Account & Data section
    GlassCard(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp, 20.dp),
        elevation = 4.dp,
        title = "Account & Data",
        trailingIcon = "🔐"
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            // Custom AI key override
            Row(
                modifier = Modifier.fillMaxSize().padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Custom AI Key",
                    style = TextStyle(
                        color = RepDuelsColors.Slate,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    )
                )

                // Glass text field
                OutlinedTextField(
                    value = "",
                    onValueChange = { /* handle change */ },
                    placeholder = "Enter API key",
                    modifier = Modifier
                        .width(200.dp)
                        .height(36.dp)
                        .background(RepDuelsColors.FrostBackground)
                        .border(1.dp, RepDuelsColors.FrostBorder, RoundedCornerShape(8.dp)),
                    label = { Text(text = "API Key", color = RepDuelsColors.Grey) },
                    visualTransformation = PasswordVisualTransformation(),
                )
            }

            // Sign out button
            if (showLogout) {
                Button(
                    onClick = onLogout,
                    modifier = Modifier
                        .width(120.dp)
                        .height(36.dp),
                    style = ButtonStyle(
                        backgroundColor = {
                            if (true) RepDuelsColors.Obsidian else RepDuelsColors.FrostElevated
                        },
                        border = {
                            if (true) BorderStroke(1.dp, RepDuelsColors.Obsidian)
                            else BorderStroke(1.dp, RepDuelsColors.FrostBorder)
                        }
                    )
                ) {
                    Text(
                        text = "Sign Out",
                        style = TextStyle(
                            color = RepDuelsColors.Snow,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal
                        )
                    )
                }
            }
        }
    }
}
