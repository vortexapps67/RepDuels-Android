package com.repduels.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class RepDuelsColors(
    val primary: Color,
    val onPrimary: Color,
    val primaryPressed: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val border: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val ochre: Color,
    val success: Color,
    val onSuccess: Color,
    val error: Color,
    val onError: Color,
    val isDark: Boolean,
    val specularHighlight: Color = if (isDark) Color(0x28F2EDE4) else Color(0xB8FFFFFF)
)

val LightRepDuelsColors = RepDuelsColors(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryPressed = PrimaryPressed,
    background = Alabaster,
    onBackground = OnAlabaster,
    surface = Alabaster,
    surfaceVariant = Travertine,
    onSurface = OnAlabaster,
    onSurfaceVariant = StoneMuted,
    border = StoneBorder,
    inverseSurface = Espresso,
    inverseOnSurface = OnEspresso,
    ochre = Ochre,
    success = Success,
    onSuccess = OnSuccess,
    error = ErrorColor,
    onError = OnErrorColor,
    isDark = false
)

val DarkRepDuelsColors = RepDuelsColors(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryPressed = PrimaryPressed,
    background = Espresso,
    onBackground = OnEspresso,
    surface = Espresso,
    surfaceVariant = EspressoSurface,
    onSurface = OnEspresso,
    onSurfaceVariant = StoneBorder,
    border = EspressoBorder,
    inverseSurface = Alabaster,
    inverseOnSurface = OnAlabaster,
    ochre = Ochre,
    success = Success,
    onSuccess = OnSuccess,
    error = ErrorColor,
    onError = OnErrorColor,
    isDark = true
)

val LocalRepDuelsColors = staticCompositionLocalOf { LightRepDuelsColors }

object RepDuelsTheme {
    val colors: RepDuelsColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRepDuelsColors.current
}

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    secondary = Ochre,
    onSecondary = OnPrimary,
    tertiary = Success,
    onTertiary = OnSuccess,
    error = ErrorColor,
    onError = OnErrorColor,
    background = Alabaster,
    onBackground = OnAlabaster,
    surface = Alabaster,
    onSurface = OnAlabaster,
    surfaceVariant = Travertine,
    onSurfaceVariant = StoneMuted,
    surfaceContainer = Travertine,
    surfaceContainerHigh = Travertine,
    outline = StoneBorder,
    outlineVariant = StoneBorder,
    inverseSurface = Espresso,
    inverseOnSurface = OnEspresso,
    inversePrimary = PrimaryPressed
)

private val DarkColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryPressed,
    onPrimaryContainer = OnPrimary,
    secondary = Ochre,
    onSecondary = OnPrimary,
    tertiary = Success,
    onTertiary = OnSuccess,
    error = ErrorColor,
    onError = OnErrorColor,
    background = Espresso,
    onBackground = OnEspresso,
    surface = Espresso,
    onSurface = OnEspresso,
    surfaceVariant = EspressoSurface,
    onSurfaceVariant = StoneBorder,
    surfaceContainer = EspressoSurface,
    surfaceContainerHigh = EspressoSurface,
    outline = EspressoBorder,
    outlineVariant = EspressoBorder,
    inverseSurface = Alabaster,
    inverseOnSurface = OnAlabaster,
    inversePrimary = PrimaryPressed
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun RepDuelsTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val extendedColors = if (darkTheme) DarkRepDuelsColors else LightRepDuelsColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            runCatching {
                val window = view.context.findActivity()?.window ?: return@runCatching
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalRepDuelsColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RepDuelsTypography,
            shapes = RepDuelsMaterialShapes,
            content = content
        )
    }
}
