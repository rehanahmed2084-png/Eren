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

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

private val LightColorScheme = lightColorScheme(
    primary = FaceboteBlue,
    onPrimary = Color.White,
    primaryContainer = FaceboteBlueSoft,
    onPrimaryContainer = FaceboteBlue,
    secondary = SuccessGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9F7E6),
    onSecondaryContainer = Color(0xFF1F5D13),
    tertiary = ReactionRed,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ReactionRed,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = FaceboteBlueDarkMode,
    onPrimary = Color.White,
    primaryContainer = FaceboteBlueDeepContainer,
    onPrimaryContainer = Color(0xFFAACFFF),
    secondary = SuccessGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E3A19),
    onSecondaryContainer = Color(0xFFA7E89A),
    tertiary = ReactionRed,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFFF6B81),
    onError = Color(0xFF3E000A),
)

val FaceboteShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FaceboteTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (isDark) DarkColorScheme else LightColorScheme,
        typography = FaceboteTypography,
        shapes = FaceboteShapes,
        content = content,
    )
}
