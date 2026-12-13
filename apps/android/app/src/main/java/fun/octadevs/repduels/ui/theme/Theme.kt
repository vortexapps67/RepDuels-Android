package `fun`.octadevs.repduels.ui.theme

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
    // Brand Book Core Tokens
    val ClassicLinen = Color(0xFFF3EDE2)
    val ObsidianBlack = Color(0xFF17140F)
    val BurntClay = Color(0xFFC23A1B)

    // Reactive Theme Surfaces & Ink
    var isDark by mutableStateOf(true)
        private set

    var Espresso by mutableStateOf(ObsidianBlack)
        private set
    var EspressoSurface by mutableStateOf(Color(0xFF211D17))
        private set
    var EspressoElevated by mutableStateOf(Color(0xFF2B251E))
        private set
    var EspressoBorder by mutableStateOf(Color(0xFF3E362C))
        private set
    var Alabaster by mutableStateOf(ClassicLinen)
        private set
    var AlabasterMuted by mutableStateOf(Color(0xFFB8AFA1))
        private set
    var AlabasterDim by mutableStateOf(Color(0xFF847B6F))
        private set

    // Multicolour Accents (Brand Book + Website)
    val PrimaryVermilion = BurntClay
    val VermilionSoft = Color(0x33C23A1B)
    val Ochre = Color(0xFFD9822B)
    val OchreSoft = Color(0x2BD9822B)
    val Success = Color(0xFF1F8A5B)
    val SuccessSoft = Color(0x2B1F8A5B)
    val ElectricBlue = Color(0xFF2B6CEE)
    val ElectricBlueSoft = Color(0x2B2B6CEE)
    val Violet = Color(0xFF7C4DFF)
    val VioletSoft = Color(0x2B7C4DFF)
    val ErrorRed = Color(0xFFD93829)

    fun applyMode(mode: AppThemeMode) {
        val dark = mode == AppThemeMode.DARK
        isDark = dark
        if (dark) {
            Espresso = ObsidianBlack
            EspressoSurface = Color(0xFF211D17)
            EspressoElevated = Color(0xFF2B251E)
            EspressoBorder = Color(0xFF3E362C)
            Alabaster = ClassicLinen
            AlabasterMuted = Color(0xFFB8AFA1)
            AlabasterDim = Color(0xFF847B6F)
        } else {
            Espresso = ClassicLinen
            EspressoSurface = Color(0xFFFAF6EE)
            EspressoElevated = Color(0xFFEAE2D4)
            EspressoBorder = Color(0xFFD5C9B6)
            Alabaster = ObsidianBlack
            AlabasterMuted = Color(0xFF564D42)
            AlabasterDim = Color(0xFF7D7265)
        }
    }
}

private fun buildDarkColorScheme() = darkColorScheme(
    primary = RepDuelsColors.BurntClay,
    onPrimary = RepDuelsColors.ClassicLinen,
    primaryContainer = RepDuelsColors.VermilionSoft,
    onPrimaryContainer = RepDuelsColors.ClassicLinen,
    secondary = RepDuelsColors.Ochre,
    onSecondary = RepDuelsColors.ObsidianBlack,
    secondaryContainer = RepDuelsColors.OchreSoft,
    onSecondaryContainer = RepDuelsColors.ClassicLinen,
    tertiary = RepDuelsColors.Success,
    onTertiary = RepDuelsColors.ClassicLinen,
    tertiaryContainer = RepDuelsColors.SuccessSoft,
    onTertiaryContainer = RepDuelsColors.ClassicLinen,
    background = RepDuelsColors.ObsidianBlack,
    onBackground = RepDuelsColors.ClassicLinen,
    surface = Color(0xFF211D17),
    onSurface = RepDuelsColors.ClassicLinen,
    surfaceVariant = Color(0xFF2B251E),
    onSurfaceVariant = Color(0xFFB8AFA1),
    outline = Color(0xFF3E362C),
    outlineVariant = Color(0xFF3E362C),
    error = RepDuelsColors.ErrorRed,
    onError = RepDuelsColors.ClassicLinen
)

private fun buildLightColorScheme() = lightColorScheme(
    primary = RepDuelsColors.BurntClay,
    onPrimary = RepDuelsColors.ClassicLinen,
    primaryContainer = RepDuelsColors.VermilionSoft,
    onPrimaryContainer = RepDuelsColors.ObsidianBlack,
    secondary = RepDuelsColors.Ochre,
    onSecondary = RepDuelsColors.ClassicLinen,
    secondaryContainer = RepDuelsColors.OchreSoft,
    onSecondaryContainer = RepDuelsColors.ObsidianBlack,
    tertiary = RepDuelsColors.Success,
    onTertiary = RepDuelsColors.ClassicLinen,
    tertiaryContainer = RepDuelsColors.SuccessSoft,
    onTertiaryContainer = RepDuelsColors.ObsidianBlack,
    background = RepDuelsColors.ClassicLinen,
    onBackground = RepDuelsColors.ObsidianBlack,
    surface = Color(0xFFFAF6EE),
    onSurface = RepDuelsColors.ObsidianBlack,
    surfaceVariant = Color(0xFFEAE2D4),
    onSurfaceVariant = Color(0xFF564D42),
    outline = Color(0xFFD5C9B6),
    outlineVariant = Color(0xFFD5C9B6),
    error = RepDuelsColors.ErrorRed,
    onError = RepDuelsColors.ClassicLinen
)

@Composable
private fun buildTypography(): Typography {
    val primaryInk = RepDuelsColors.Alabaster
    val mutedInk = RepDuelsColors.AlabasterMuted
    return Typography(
        displayLarge = TextStyle(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Black,
            fontSize = 40.sp,
            lineHeight = 44.sp,
            letterSpacing = (-0.6).sp,
            color = primaryInk
        ),
        displayMedium = TextStyle(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.3).sp,
            color = primaryInk
        ),
        headlineMedium = TextStyle(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 23.sp,
            lineHeight = 28.sp,
            letterSpacing = (-0.2).sp,
            color = primaryInk
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = 0.1.sp,
            color = primaryInk
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.15.sp,
            color = primaryInk
        ),
        bodyLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = primaryInk
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            color = mutedInk
        ),
        labelLarge = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            letterSpacing = 1.1.sp,
            color = primaryInk
        ),
        labelSmall = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 1.2.sp,
            color = mutedInk
        )
    )
}

val RepDuelsShapes = Shapes(
    small = RoundedCornerShape(50),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val PillShape = RoundedCornerShape(50)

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
