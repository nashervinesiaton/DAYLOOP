package com.nash.dayloop.ui.theme

import androidx.compose.animation.animateColorAsState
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
    onPrimary = DarkBackground,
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
    val reducedMotion = rememberReducedMotion()
    val targetColors = if (darkTheme) DarkDayloopColors else LightDayloopColors
    val dayloopColors = targetColors.copy(
        brandPrimary = animatedColor(targetColors.brandPrimary, reducedMotion, "brand_primary"),
        onBrandPrimary = animatedColor(targetColors.onBrandPrimary, reducedMotion, "on_brand_primary"),
        brandPrimaryText = animatedColor(targetColors.brandPrimaryText, reducedMotion, "brand_primary_text"),
        brandDeep = animatedColor(targetColors.brandDeep, reducedMotion, "brand_deep"),
        brandMint = animatedColor(targetColors.brandMint, reducedMotion, "brand_mint"),
        brandSage = animatedColor(targetColors.brandSage, reducedMotion, "brand_sage"),
        accentYellow = animatedColor(targetColors.accentYellow, reducedMotion, "accent_yellow"),
        accentCoral = animatedColor(targetColors.accentCoral, reducedMotion, "accent_coral"),
        background = animatedColor(targetColors.background, reducedMotion, "background"),
        surfacePrimary = animatedColor(targetColors.surfacePrimary, reducedMotion, "surface_primary"),
        surfaceSecondary = animatedColor(targetColors.surfaceSecondary, reducedMotion, "surface_secondary"),
        surfaceTinted = animatedColor(targetColors.surfaceTinted, reducedMotion, "surface_tinted"),
        borderSubtle = animatedColor(targetColors.borderSubtle, reducedMotion, "border_subtle"),
        divider = animatedColor(targetColors.divider, reducedMotion, "divider"),
        textPrimary = animatedColor(targetColors.textPrimary, reducedMotion, "text_primary"),
        textSecondary = animatedColor(targetColors.textSecondary, reducedMotion, "text_secondary"),
        textTertiary = animatedColor(targetColors.textTertiary, reducedMotion, "text_tertiary"),
        flowSurface = animatedColor(targetColors.flowSurface, reducedMotion, "flow_surface"),
        flowSurfaceDeep = animatedColor(targetColors.flowSurfaceDeep, reducedMotion, "flow_surface_deep"),
        flowSurfaceAccent = animatedColor(targetColors.flowSurfaceAccent, reducedMotion, "flow_surface_accent"),
        flowContent = animatedColor(targetColors.flowContent, reducedMotion, "flow_content"),
        flowContentMuted = animatedColor(targetColors.flowContentMuted, reducedMotion, "flow_content_muted"),
        flowChipContainer = animatedColor(targetColors.flowChipContainer, reducedMotion, "flow_chip_container"),
        flowButtonContainer = animatedColor(targetColors.flowButtonContainer, reducedMotion, "flow_button_container"),
        flowButtonContent = animatedColor(targetColors.flowButtonContent, reducedMotion, "flow_button_content"),
        progressTrack = animatedColor(targetColors.progressTrack, reducedMotion, "progress_track"),
        progressIndicator = animatedColor(targetColors.progressIndicator, reducedMotion, "progress_indicator"),
        navContainer = animatedColor(targetColors.navContainer, reducedMotion, "nav_container"),
        navIndicator = animatedColor(targetColors.navIndicator, reducedMotion, "nav_indicator"),
        navActive = animatedColor(targetColors.navActive, reducedMotion, "nav_active"),
        navInactive = animatedColor(targetColors.navInactive, reducedMotion, "nav_inactive"),
        priorityUrgent = animatedColor(targetColors.priorityUrgent, reducedMotion, "priority_urgent"),
        priorityUrgentContainer = animatedColor(targetColors.priorityUrgentContainer, reducedMotion, "priority_urgent_container"),
        priorityUrgentContent = animatedColor(targetColors.priorityUrgentContent, reducedMotion, "priority_urgent_content"),
        priorityHigh = animatedColor(targetColors.priorityHigh, reducedMotion, "priority_high"),
        priorityHighContainer = animatedColor(targetColors.priorityHighContainer, reducedMotion, "priority_high_container"),
        priorityHighContent = animatedColor(targetColors.priorityHighContent, reducedMotion, "priority_high_content"),
        priorityMedium = animatedColor(targetColors.priorityMedium, reducedMotion, "priority_medium"),
        priorityMediumContainer = animatedColor(targetColors.priorityMediumContainer, reducedMotion, "priority_medium_container"),
        priorityMediumContent = animatedColor(targetColors.priorityMediumContent, reducedMotion, "priority_medium_content"),
        priorityLow = animatedColor(targetColors.priorityLow, reducedMotion, "priority_low"),
        priorityLowContainer = animatedColor(targetColors.priorityLowContainer, reducedMotion, "priority_low_container"),
        priorityLowContent = animatedColor(targetColors.priorityLowContent, reducedMotion, "priority_low_content"),
        completedSurface = animatedColor(targetColors.completedSurface, reducedMotion, "completed_surface")
    )
    val baseColorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val colorScheme = baseColorScheme.copy(
        primary = dayloopColors.brandPrimary,
        onPrimary = dayloopColors.onBrandPrimary,
        primaryContainer = dayloopColors.surfaceTinted,
        onPrimaryContainer = dayloopColors.brandPrimaryText,
        background = dayloopColors.background,
        onBackground = dayloopColors.textPrimary,
        surface = dayloopColors.surfacePrimary,
        onSurface = dayloopColors.textPrimary,
        surfaceVariant = dayloopColors.surfaceSecondary,
        onSurfaceVariant = dayloopColors.textSecondary,
        outline = dayloopColors.borderSubtle,
        outlineVariant = dayloopColors.divider,
        surfaceContainerLowest = dayloopColors.background,
        surfaceContainerLow = dayloopColors.background,
        surfaceContainer = dayloopColors.surfacePrimary,
        surfaceContainerHigh = dayloopColors.surfaceSecondary,
        surfaceContainerHighest = dayloopColors.surfaceTinted
    )

    CompositionLocalProvider(LocalDayloopColors provides dayloopColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

@Composable
private fun animatedColor(target: Color, reducedMotion: Boolean, label: String): Color =
    animateColorAsState(
        targetValue = target,
        animationSpec = DayloopMotion.spec(
            durationMillis = DayloopMotion.MediumDuration,
            reducedMotion = reducedMotion
        ),
        label = label
    ).value
