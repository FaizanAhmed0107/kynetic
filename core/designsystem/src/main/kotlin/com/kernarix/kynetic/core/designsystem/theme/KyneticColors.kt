package com.kernarix.kynetic.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.kernarix.kynetic.core.model.ExposureBand

object KyneticPalette {
    // Dark theme tokens (Section 14.2)
    val DarkBackground = Color(0xFF0E1013)
    val DarkSurface = Color(0xFF16191E)
    val DarkElevatedSurface = Color(0xFF1E2229)
    val DarkBorder = Color(0xFF2A2F38)
    val DarkPrimaryText = Color(0xFFF1F3F5)
    val DarkSecondaryText = Color(0xFF8B949E)
    val DarkAccent = Color(0xFFF59E0B)
    val DarkOnAccent = Color(0xFF1A1200)

    // Light theme tokens with WCAG AA contrast (>= 4.5:1 for primary text & accent controls)
    val LightBackground = Color(0xFFF6F7F9)
    val LightSurface = Color(0xFFFFFFFF)
    val LightElevatedSurface = Color(0xFFECEFF4)
    val LightBorder = Color(0xFFD5DBE3)
    val LightPrimaryText = Color(0xFF111418)
    val LightSecondaryText = Color(0xFF57606A)
    val LightAccent = Color(0xFFB45309)
    val LightOnAccent = Color(0xFFFFFFFF)

    // Semantic / Status
    val ErrorRedDark = Color(0xFFEF4444)
    val ErrorRedLight = Color(0xFFDC2626)

    // Heatmap palette (Section 14.4)
    val HeatmapNoneDark = Color(0xFF2B303A)
    val HeatmapNoneLight = Color(0xFFD8DDE6)
    val HeatmapLow = Color(0xFF4A7C9B)
    val HeatmapModerate = Color(0xFFD98A2B)
    val HeatmapHigh = Color(0xFFD94E28)
    val HeatmapVeryHigh = Color(0xFFB81D24)
}

@Immutable
data class KyneticHeatmapColors(
    val none: Color,
    val low: Color,
    val moderate: Color,
    val high: Color,
    val veryHigh: Color
) {
    fun colorFor(band: ExposureBand): Color = when (band) {
        ExposureBand.NONE -> none
        ExposureBand.LOW -> low
        ExposureBand.MODERATE -> moderate
        ExposureBand.HIGH -> high
        ExposureBand.VERY_HIGH -> veryHigh
    }
}

@Immutable
data class KyneticExtendedColors(
    val elevatedSurface: Color,
    val hairlineBorder: Color,
    val secondaryText: Color,
    val heatmap: KyneticHeatmapColors,
    val isDark: Boolean
)

internal val DarkMaterialColorScheme = darkColorScheme(
    primary = KyneticPalette.DarkAccent,
    onPrimary = KyneticPalette.DarkOnAccent,
    secondary = KyneticPalette.HeatmapLow,
    onSecondary = Color.White,
    background = KyneticPalette.DarkBackground,
    onBackground = KyneticPalette.DarkPrimaryText,
    surface = KyneticPalette.DarkSurface,
    onSurface = KyneticPalette.DarkPrimaryText,
    surfaceVariant = KyneticPalette.DarkElevatedSurface,
    onSurfaceVariant = KyneticPalette.DarkSecondaryText,
    outline = KyneticPalette.DarkBorder,
    outlineVariant = KyneticPalette.DarkBorder,
    error = KyneticPalette.ErrorRedDark,
    onError = Color.White
)

internal val LightMaterialColorScheme = lightColorScheme(
    primary = KyneticPalette.LightAccent,
    onPrimary = KyneticPalette.LightOnAccent,
    secondary = KyneticPalette.HeatmapLow,
    onSecondary = Color.White,
    background = KyneticPalette.LightBackground,
    onBackground = KyneticPalette.LightPrimaryText,
    surface = KyneticPalette.LightSurface,
    onSurface = KyneticPalette.LightPrimaryText,
    surfaceVariant = KyneticPalette.LightElevatedSurface,
    onSurfaceVariant = KyneticPalette.LightSecondaryText,
    outline = KyneticPalette.LightBorder,
    outlineVariant = KyneticPalette.LightBorder,
    error = KyneticPalette.ErrorRedLight,
    onError = Color.White
)

internal val DarkExtendedColors = KyneticExtendedColors(
    elevatedSurface = KyneticPalette.DarkElevatedSurface,
    hairlineBorder = KyneticPalette.DarkBorder,
    secondaryText = KyneticPalette.DarkSecondaryText,
    heatmap = KyneticHeatmapColors(
        none = KyneticPalette.HeatmapNoneDark,
        low = KyneticPalette.HeatmapLow,
        moderate = KyneticPalette.HeatmapModerate,
        high = KyneticPalette.HeatmapHigh,
        veryHigh = KyneticPalette.HeatmapVeryHigh
    ),
    isDark = true
)

internal val LightExtendedColors = KyneticExtendedColors(
    elevatedSurface = KyneticPalette.LightElevatedSurface,
    hairlineBorder = KyneticPalette.LightBorder,
    secondaryText = KyneticPalette.LightSecondaryText,
    heatmap = KyneticHeatmapColors(
        none = KyneticPalette.HeatmapNoneLight,
        low = KyneticPalette.HeatmapLow,
        moderate = KyneticPalette.HeatmapModerate,
        high = KyneticPalette.HeatmapHigh,
        veryHigh = KyneticPalette.HeatmapVeryHigh
    ),
    isDark = false
)
