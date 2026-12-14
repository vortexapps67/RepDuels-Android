package com.repduels.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AppThemeMode(val label: String) {
    DARK("Obsidian Dark"),
    LIGHT("Linen Light")
}

object RepDuelsColors {
    // Premium black/white/greyish palette
    val Obsidian = Color(0xFF0A0A0D)
    val Midnight = Color(0xFF050508)
    val Snow = Color(0xFFFFFAFA)
    val Ivory = Color(0xFFF5F5F7)
    val Slate = Color(0xFF6B7280)
    val Stone = Color(0xFF737373)
    val Grey = Color(0xFF8C9093)
    val Zinc = Color(0xFFA5A5A5)
    val Silver = Color(0xFFC5C5C5)

    // Frosted glass colors
    val FrostBackground = Color(0x1A0A0A0D)
    val FrostSurface = Color(0x1F18181B)
    val FrostElevated = Color(0x2A212124)
    val FrostBorder = Color(0x3A1F2F3F)

    var isDark by mutableStateOf(true)
        private set

    var Slate by mutableStateOf(Slate)
        private set
    var Stone by mutableStateOf(Stone)
        private set
    var Grey by mutableStateOf(Grey)
        private set

    fun applyMode(mode: AppThemeMode) {
        val dark = mode == AppThemeMode.DARK
        isDark = dark
        if (dark) {
            Slate = Grey
            Stone = Color(0xFF737373)
            Grey = Color(0xFF8C9093)
        } else {
            Slate = Color(0xFF6B7280)
            Stone = Color(0xFF737373)
            Grey = Color(0xFF8C9093)
        }
    }
}

private fun buildDarkColorScheme() = darkColorScheme(
    primary = RepDuelsColors.Obsidian.copy(alpha = 0.8f),
    onPrimary = RepDuelsColors.Snow,
    primaryContainer = RepDuelsColors.Obsidian.copy(alpha = 0.1f),
    onPrimaryContainer = RepDuelsColors.Midnight,
    secondary = RepDuelsColors.Slate,
    onSecondary = RepDuelsColors.Snow,
    secondaryContainer = RepDuelsColors.Slate.copy(alpha = 0.1f),
    onSecondaryContainer = RepDuelsColors.Midnight,
    tertiary = RepDuelsColors.Grey,
    onTertiary = RepDuelsColors.Snow,
    tertiaryContainer = RepDuelsColors.Grey.copy(alpha = 0.1f),
    onTertiaryContainer = RepDuelsColors.Midnight,
    background = RepDuelsColors.Obsidian,
    onBackground = RepDuelsColors.Snow,
    surface = RepDuelsColors.FrostSurface,
    onSurface = RepDuelsColors.Snow,
    surfaceVariant = RepDuelsColors.FrostElevated,
    onSurfaceVariant = RepDuelsColors.Grey,
    outline = RepDuelsColors.Slate,
    outlineVariant = RepDuelsColors.Grey,
    error = RepDuelsColors.ErrorColor,
    onError = RepDuelsColors.Snow
)

private fun buildLightColorScheme() = lightColorScheme(
    primary = RepDuelsColors.Obsidian.copy(alpha = 0.8f),
    onPrimary = RepDuelsColors.Midnight,
    primaryContainer = RepDuelsColors.Obsidian.copy(alpha = 0.1f),
    onPrimaryContainer = RepDuelsColors.Midnight,
    secondary = RepDuelsColors.Slate,
    onSecondary = RepDuelsColors.Midnight,
    secondaryContainer = RepDuelsColors.Slate.copy(alpha = 0.1f),
    onSecondaryContainer = RepDuelsColors.Midnight,
    tertiary = RepDuelsColors.Grey,
    onTertiary = RepDuelsColors.Midnight,
    tertiaryContainer = RepDuelsColors.Grey.copy(alpha = 0.1f),
    onTertiaryContainer = RepDuelsColors.Midnight,
    background = RepDuelsColors.Snow,
    onBackground = RepDuelsColors.Obsidian,
    surface = RepDuelsColors.FrostSurface,
    onSurface = RepDuelsColors.Obsidian,
    surfaceVariant = RepDuelsColors.FrostElevated,
    onSurfaceVariant = RepDuelsColors.Slate,
    outline = RepDuelsColors.Slate,
    outlineVariant = RepDuelsColors.Grey,
    error = RepDuelsColors.ErrorColor,
    onError = RepDuelsColors.Midnight
)

private fun buildTypography(): Typography {
    return Typography(
        displayLarge = TextStyle(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 40.sp,
            lineHeight = 44.sp,
            letterSpacing = (-0.6).sp,
            color = RepDuelsColors.Snow
        ),
        displayMedium = TextStyle(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.3).sp,
            color = RepDuelsColors.Snow
        ),
        headlineMedium = TextStyle(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 23.sp,
            lineHeight = 28.sp,
            letterSpacing = (-0.2).sp,
            color = RepDuelsColors.Snow
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = 0.1.sp,
            color = RepDuelsColors.Snow
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.15.sp,
            color = RepDuelsColors.Slate
        ),
        bodyLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = RepDuelsColors.Snow
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = RepDuelsColors.Slate
        ),
        labelLarge = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            letterSpacing = 1.1.sp,
            color = RepDuelsColors.Slate
        ),
        labelSmall = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 1.2.sp,
            color = RepDuelsColors.Grey
        )
    )
}

val RepDuelsShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

val PillShape = RoundedCornerShape(16.dp)

@Composable
fun RepDuelsTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    RepDuelsColors.applyMode(themeMode)
    SideEffect {
        RepDuelsColors.applyMode(themeMode)
    }
    MaterialTheme(
        colorScheme = if (themeMode == AppThemeMode.DARK) buildDarkColorScheme() else buildLightColorScheme(),
        typography = buildTypography(),
        shapes = RepDuelsShapes,
        content = content
    )
}