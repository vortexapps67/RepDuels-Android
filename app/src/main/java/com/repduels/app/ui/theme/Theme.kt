package com.repduels.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
    // Premium monochrome palette — Obsidian / Snow / Slate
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
    val FrostSurface = Color(0x1F141418)
    val FrostElevated = Color(0x2A1E1E24)
    val FrostBorder = Color(0x3A2A2A2F)
    val FrostHighlight = Color(0x4AFFFFFF)

    // Semantic colors
    val ErrorColor = Color(0xFF0A0A0D)

    var isDark by mutableStateOf(true)
        private set

    fun applyMode(mode: AppThemeMode) {
        isDark = mode == AppThemeMode.DARK
    }
}

// Theme color accessor for components — used inside @Composable functions
@Composable
fun RepDuelsColors(): androidx.compose.material3.ColorScheme =
    androidx.compose.material3.MaterialTheme.colorScheme

private fun buildDarkColorScheme() = darkColorScheme(
    primary = RepDuelsColors.Obsidian,
    onPrimary = RepDuelsColors.Snow,
    primaryContainer = RepDuelsColors.Obsidian.copy(alpha = 0.15f),
    onPrimaryContainer = RepDuelsColors.Snow,
    secondary = RepDuelsColors.Slate,
    onSecondary = RepDuelsColors.Snow,
    secondaryContainer = RepDuelsColors.Slate.copy(alpha = 0.15f),
    onSecondaryContainer = RepDuelsColors.Snow,
    tertiary = RepDuelsColors.Grey,
    onTertiary = RepDuelsColors.Snow,
    tertiaryContainer = RepDuelsColors.Grey.copy(alpha = 0.15f),
    onTertiaryContainer = RepDuelsColors.Snow,
    background = RepDuelsColors.Obsidian,
    onBackground = RepDuelsColors.Snow,
    surface = RepDuelsColors.FrostSurface,
    onSurface = RepDuelsColors.Snow,
    surfaceVariant = RepDuelsColors.FrostElevated,
    onSurfaceVariant = RepDuelsColors.Slate,
    outline = RepDuelsColors.FrostBorder,
    outlineVariant = RepDuelsColors.Grey,
    error = RepDuelsColors.ErrorColor,
    onError = RepDuelsColors.Snow
)

private fun buildLightColorScheme() = lightColorScheme(
    primary = RepDuelsColors.Obsidian,
    onPrimary = RepDuelsColors.Snow,
    primaryContainer = RepDuelsColors.Obsidian.copy(alpha = 0.15f),
    onPrimaryContainer = RepDuelsColors.Snow,
    secondary = RepDuelsColors.Slate,
    onSecondary = RepDuelsColors.Obsidian,
    secondaryContainer = RepDuelsColors.Slate.copy(alpha = 0.15f),
    onSecondaryContainer = RepDuelsColors.Obsidian,
    tertiary = RepDuelsColors.Grey,
    onTertiary = RepDuelsColors.Obsidian,
    tertiaryContainer = RepDuelsColors.Grey.copy(alpha = 0.15f),
    onTertiaryContainer = RepDuelsColors.Obsidian,
    background = RepDuelsColors.Snow,
    onBackground = RepDuelsColors.Obsidian,
    surface = RepDuelsColors.FrostSurface,
    onSurface = RepDuelsColors.Obsidian,
    surfaceVariant = RepDuelsColors.FrostElevated,
    onSurfaceVariant = RepDuelsColors.Slate,
    outline = RepDuelsColors.FrostBorder,
    outlineVariant = RepDuelsColors.Grey,
    error = RepDuelsColors.ErrorColor,
    onError = RepDuelsColors.Snow
)

// Extension properties for dock-specific colors
val androidx.compose.material3.ColorScheme.specularHighlight: Color
    get() = surface.copy(alpha = 0.9f)

val androidx.compose.material3.ColorScheme.inverseSurface: Color
    get() = surface

val androidx.compose.material3.ColorScheme.inverseOnSurface: Color
    get() = onSurface

val androidx.compose.material3.ColorScheme.ochre: Color
    get() = primary

val androidx.compose.material3.ColorScheme.primaryPressed: Color
    get() = primary

val androidx.compose.material3.ColorScheme.isDark: Boolean
    get() {
        val c = background
        val luminance = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue
        return luminance < 0.5f
    }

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

val PillShape = RoundedCornerShape(16.dp)

@Composable
fun RepDuelsTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit
) {
    val resolvedMode = when (darkTheme) {
        true -> AppThemeMode.DARK
        false -> AppThemeMode.LIGHT
        null -> themeMode
    }
    RepDuelsColors.applyMode(resolvedMode)
    SideEffect {
        RepDuelsColors.applyMode(resolvedMode)
    }
    MaterialTheme(
        colorScheme = if (resolvedMode == AppThemeMode.DARK) buildDarkColorScheme() else buildLightColorScheme(),
        typography = buildTypography(),
        shapes = RepDuelsMaterialShapes,
        content = content
    )
}
