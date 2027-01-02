package com.nash.dayloop.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Official DAYLOOP Brand Palette — Fresh & Modern
val ForestGreen = Color(0xFF27865B)
val DeepForestGreen = Color(0xFF1D6947)
val PineGreen = Color(0xFF164F35)
val MintGreen = Color(0xFF55B987)
val SoftSage = Color(0xFFA8DCC0)
val WarmYellow = Color(0xFFF0C66B)
val Coral = Color(0xFFF18A75)

// Light Neutrals & Surfaces
val LightBackground = Color(0xFFF5F8F5)
val LightSurfacePrimary = Color(0xFFFFFFFF)
val LightSurfaceSecondary = Color(0xFFEDF3EE)
val LightSurfaceTinted = Color(0xFFE0EFE6)
val LightBorderSubtle = Color(0xFFD9E4DC)
val LightTextPrimary = Color(0xFF26332C)
val LightTextSecondary = Color(0xFF78847C)
val LightTextSecondaryReadable = Color(0xFF526057)
val LightTextTertiary = Color(0xFF49574E)

// Dark Neutrals & Surfaces (Complementary green-charcoal palette)
val DarkBackground = Color(0xFF0E1511)
val DarkSurfacePrimary = Color(0xFF16201A)
val DarkSurfaceSecondary = Color(0xFF1E2C24)
val DarkSurfaceTinted = Color(0xFF21382C)
val DarkBorderSubtle = Color(0xFF2B3E33)
val DarkTextPrimary = Color(0xFFEAF2EC)
val DarkTextSecondary = Color(0xFFA8B9AE)
val DarkTextTertiary = Color(0xFF93A599)

@Immutable
data class DayloopColorTokens(
    val isDark: Boolean,
    val brandPrimary: Color,
    val onBrandPrimary: Color,
    val brandPrimaryText: Color,
    val brandDeep: Color,
    val brandMint: Color,
    val brandSage: Color,
    val accentYellow: Color,
    val accentCoral: Color,
    val background: Color,
    val surfacePrimary: Color,
    val surfaceSecondary: Color,
    val surfaceTinted: Color,
    val borderSubtle: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val flowSurface: Color,
    val flowSurfaceDeep: Color,
    val flowSurfaceAccent: Color,
    val flowContent: Color,
    val flowContentMuted: Color,
    val flowChipContainer: Color,
    val flowButtonContainer: Color,
    val flowButtonContent: Color,
    val progressTrack: Color,
    val progressIndicator: Color,
    val navContainer: Color,
    val navIndicator: Color,
    val navActive: Color,
    val navInactive: Color,
    val priorityUrgent: Color,
    val priorityUrgentContainer: Color,
    val priorityUrgentContent: Color,
    val priorityHigh: Color,
    val priorityHighContainer: Color,
    val priorityHighContent: Color,
    val priorityMedium: Color,
    val priorityMediumContainer: Color,
    val priorityMediumContent: Color,
    val priorityLow: Color,
    val priorityLowContainer: Color,
    val priorityLowContent: Color,
    val completedSurface: Color
)

val LightDayloopColors = DayloopColorTokens(
    isDark = false,
    brandPrimary = ForestGreen,
    onBrandPrimary = Color.White,
    brandPrimaryText = DeepForestGreen,
    brandDeep = DeepForestGreen,
    brandMint = MintGreen,
    brandSage = SoftSage,
    accentYellow = WarmYellow,
    accentCoral = Coral,
    background = LightBackground,
    surfacePrimary = LightSurfacePrimary,
    surfaceSecondary = LightSurfaceSecondary,
    surfaceTinted = LightSurfaceTinted,
    borderSubtle = LightBorderSubtle,
    divider = Color(0xFFE6EEE8),
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondaryReadable,
    textTertiary = LightTextTertiary,
    flowSurface = Color(0xFF227650),
    flowSurfaceDeep = PineGreen,
    flowSurfaceAccent = Color(0xFF2E9164),
    flowContent = Color(0xFFFFFFFF),
    flowContentMuted = Color(0xFFEAF6EF),
    flowChipContainer = Color(0x99164F35),
    flowButtonContainer = Color(0xFFFFFFFF),
    flowButtonContent = PineGreen,
    progressTrack = Color(0xFFD5E8DC),
    progressIndicator = ForestGreen,
    navContainer = LightSurfacePrimary,
    navIndicator = Color(0xFFE6F3EC),
    navActive = ForestGreen,
    navInactive = Color(0xFF647068),
    priorityUrgent = Color(0xFFC8433B),
    priorityUrgentContainer = Color(0xFFFBDFDC),
    priorityUrgentContent = Color(0xFF962A24),
    priorityHigh = Coral,
    priorityHighContainer = Color(0xFFFDECE7),
    priorityHighContent = Color(0xFFB3432E),
    priorityMedium = Color(0xFFD9A32A),
    priorityMediumContainer = Color(0xFFFDF5DF),
    priorityMediumContent = Color(0xFF8A610F),
    priorityLow = MintGreen,
    priorityLowContainer = Color(0xFFE4F5EC),
    priorityLowContent = Color(0xFF1E6E49),
    completedSurface = Color(0xFFF3F7F4)
)

val DarkDayloopColors = DayloopColorTokens(
    isDark = true,
    brandPrimary = MintGreen,
    onBrandPrimary = DarkBackground,
    brandPrimaryText = SoftSage,
    brandDeep = PineGreen,
    brandMint = MintGreen,
    brandSage = SoftSage,
    accentYellow = WarmYellow,
    accentCoral = Coral,
    background = DarkBackground,
    surfacePrimary = DarkSurfacePrimary,
    surfaceSecondary = DarkSurfaceSecondary,
    surfaceTinted = DarkSurfaceTinted,
    borderSubtle = DarkBorderSubtle,
    divider = Color(0xFF24342B),
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textTertiary = DarkTextTertiary,
    flowSurface = Color(0xFF1D6243),
    flowSurfaceDeep = PineGreen,
    flowSurfaceAccent = ForestGreen,
    flowContent = Color(0xFFF4FAF6),
    flowContentMuted = Color(0xFFD2E8DB),
    flowChipContainer = Color(0xA613422D),
    flowButtonContainer = Color(0xFFF2F9F4),
    flowButtonContent = PineGreen,
    progressTrack = Color(0xFF2A4034),
    progressIndicator = MintGreen,
    navContainer = Color(0xFF1B2720),
    navIndicator = Color(0xFF254233),
    navActive = MintGreen,
    navInactive = Color(0xFF93A599),
    priorityUrgent = Color(0xFFFF7B70),
    priorityUrgentContainer = Color(0xFF45201D),
    priorityUrgentContent = Color(0xFFFFA8A0),
    priorityHigh = Coral,
    priorityHighContainer = Color(0xFF3A2420),
    priorityHighContent = Color(0xFFF5A493),
    priorityMedium = WarmYellow,
    priorityMediumContainer = Color(0xFF38301B),
    priorityMediumContent = Color(0xFFF0C66B),
    priorityLow = MintGreen,
    priorityLowContainer = Color(0xFF1D3529),
    priorityLowContent = Color(0xFF7DD1A7),
    completedSurface = Color(0xFF131B16)
)
