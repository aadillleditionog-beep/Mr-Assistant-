package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MrLightColorScheme = lightColorScheme(
    primary = MrCobalt,
    onPrimary = Color.White,
    primaryContainer = MrCobaltContainer,
    onPrimaryContainer = MrOnCobaltContainer,
    secondary = MrCyan,
    onSecondary = Color.White,
    secondaryContainer = MrCyanContainer,
    onSecondaryContainer = MrOnCyanContainer,
    tertiary = MrMint,
    onTertiary = Color.White,
    tertiaryContainer = MrMintContainer,
    onTertiaryContainer = MrOnMintContainer,
    background = MrWhite,
    onBackground = MrInkPrimary,
    surface = MrWhite,
    onSurface = MrInkPrimary,
    surfaceVariant = MrSoftWhite,
    onSurfaceVariant = MrInkSecondary,
    surfaceContainerLowest = MrWhite,
    surfaceContainerLow = MrSoftWhite,
    surfaceContainer = MrLightGrey,
    surfaceContainerHigh = Color(0xFFE8EEF5),
    outline = MrBorderSubtle,
    outlineVariant = Color(0xFFEDF2F7),
    error = MrCrimson,
    onError = Color.White,
    errorContainer = MrCrimsonContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val MrDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF001F54),
    primaryContainer = Color(0xFF1D3557),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF042F3B),
    secondaryContainer = Color(0xFF164E63),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF065F46),
    onTertiaryContainer = Color(0xFFD1FAE5),
    background = MrDarkSurface,
    onBackground = MrDarkInk,
    surface = MrDarkSurface,
    onSurface = MrDarkInk,
    surfaceVariant = MrDarkSurfaceVariant,
    onSurfaceVariant = MrDarkInkSecondary,
    surfaceContainerLowest = Color(0xFF080E1A),
    surfaceContainerLow = Color(0xFF111A2C),
    surfaceContainer = MrDarkSurfaceVariant,
    surfaceContainerHigh = Color(0xFF1E2B44),
    outline = MrDarkBorder,
    outlineVariant = Color(0xFF1D293E),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val MrShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

enum class AppThemeMode(val label: String) {
    LIGHT("Light (Default)"),
    DARK("Dark"),
    SYSTEM("Follow System")
}

@Composable
fun MrTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    accentOverride: Color? = null,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val baseScheme = if (useDark) MrDarkColorScheme else MrLightColorScheme
    val colorScheme = if (accentOverride != null && !useDark) {
        baseScheme.copy(primary = accentOverride)
    } else {
        baseScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = MrShapes,
        content = content
    )
}
