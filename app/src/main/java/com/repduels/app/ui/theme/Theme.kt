package com.repduels.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = Travertine,
    onPrimaryContainer = OnAlabaster,
    secondary = Ochre,
    onSecondary = OnPrimary,
    background = Alabaster,
    onBackground = OnAlabaster,
    surface = Alabaster,
    onSurface = OnAlabaster,
    surfaceVariant = Travertine,
    onSurfaceVariant = StoneMuted,
    outline = StoneBorder,
    error = ErrorColor,
    onError = OnError
)

private val DarkColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = EspressoSurface,
    onPrimaryContainer = OnEspresso,
    secondary = Ochre,
    onSecondary = OnPrimary,
    background = Espresso,
    onBackground = OnEspresso,
    surface = EspressoSurface,
    onSurface = OnEspresso,
    surfaceVariant = EspressoSurface,
    onSurfaceVariant = StoneBorder,
    outline = EspressoBorder,
    error = ErrorColor,
    onError = OnError
)

@Composable
fun RepDuelsTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = RepDuelsTypography,
        content = content
    )
}
