package com.nash.dayloop.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = MintGreen,
    onPrimary = PineGreen,
    primaryContainer = DarkSurfaceTinted,
    onPrimaryContainer = SoftSage,
    secondary = SoftSage,
    onSecondary = PineGreen,
    secondaryContainer = DarkSurfaceSecondary,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = WarmYellow,
    onTertiary = Color(0xFF2B220B),
    error = Coral,
    onError = Color(0xFF3A1610),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurfacePrimary,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceSecondary,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorderSubtle,
    outlineVariant = Color(0xFF24342B),
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = Color(0xFF131C17),
    surfaceContainer = DarkSurfacePrimary,
    surfaceContainerHigh = DarkSurfaceSecondary,
    surfaceContainerHighest = DarkSurfaceTinted
)

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = Color.White,
    primaryContainer = LightSurfaceTinted,
    onPrimaryContainer = DeepForestGreen,
    secondary = MintGreen,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceSecondary,
    onSecondaryContainer = LightTextPrimary,
    tertiary = WarmYellow,
    onTertiary = Color(0xFF2E2408),
    error = Coral,
    onError = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurfacePrimary,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceSecondary,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorderSubtle,
    outlineVariant = Color(0xFFE6EEE8),
    surfaceContainerLowest = LightSurfacePrimary,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurfaceSecondary,
    surfaceContainerHigh = Color(0xFFE6EFE8),
    surfaceContainerHighest = LightSurfaceTinted
)

val LocalDayloopColors = staticCompositionLocalOf { LightDayloopColors }

object DayloopTheme {
    val colors: DayloopColorTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalDayloopColors.current
}

@Composable
fun DAYLOOPTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val dayloopColors = if (darkTheme) DarkDayloopColors else LightDayloopColors

    CompositionLocalProvider(LocalDayloopColors provides dayloopColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
