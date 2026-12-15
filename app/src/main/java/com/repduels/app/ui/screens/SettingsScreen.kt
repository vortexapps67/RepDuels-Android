package com.repduels.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repduels.app.data.PreferencesRepository
import com.repduels.app.ui.components.GlassCard
import com.repduels.app.ui.components.GlassHeader
import com.repduels.app.ui.theme.RepDuelsColors

@Composable
fun SettingsScreen(
    isDarkTheme: Boolean = RepDuelsColors.isDark,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onNavigateBack: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = RepDuelsColors()
    val themeLabel = if (isDarkTheme) "DARK · OBSIDIAN" else "LIGHT · ALABASTER"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassHeader(
            title = "Settings",
            showBack = true,
            onBack = onNavigateBack
        )

        GlassCard(
            modifier = Modifier.clickable {
                val next = !isDarkTheme
                PreferencesRepository.setDarkTheme(next)
                onToggleDarkTheme(next)
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "THEME MODE",
                        color = colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = themeLabel,
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = isDarkTheme,
                    onCheckedChange = { next ->
                        PreferencesRepository.setDarkTheme(next)
                        onToggleDarkTheme(next)
                    }
                )
            }
        }

        GlassCard(modifier = Modifier.clickable { onOpenAbout() }) {
            Text(
                text = "ABOUT REPDUELS",
                color = colors.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        GlassCard(modifier = Modifier.clickable { onSignOut() }) {
            Text(
                text = "SIGN OUT",
                color = colors.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
