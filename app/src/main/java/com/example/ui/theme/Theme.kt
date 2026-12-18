package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SemanticColors(
    val isDark: Boolean,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val border: Color,
    val hairlineTop: Color,
    val hairlineBottom: Color,
    val surfaceTop: Color,
    val surfaceBottom: Color,
    val canvasTop: Color,
    val canvasMid: Color,
    val canvasBottom: Color,
    val accentGradientStart: Color,
    val accentGradientEnd: Color,
    val shadowAmbient: Color,
    val shadowSpot: Color,
    val surfaceElevated: Color,
    val textTertiary: Color,
)

private val DarkSemanticColors = SemanticColors(
    isDark = true,
    success = CrSuccess,
    successContainer = CrSuccessContainerDark,
    warning = CrWarning,
    warningContainer = CrWarningContainerDark,
    danger = CrDanger,
    dangerContainer = CrDangerContainerDark,
    info = CrInfo,
    infoContainer = CrInfoContainerDark,
    border = CrBorderDark,
    hairlineTop = CrHairlineTopDark,
    hairlineBottom = CrHairlineBottomDark,
    surfaceTop = CrSurfaceDarkTop,
    surfaceBottom = CrSurfaceDarkBottom,
    canvasTop = CrBackgroundDark,
    canvasMid = CrBackgroundDarkMid,
    canvasBottom = CrBackgroundDarkBottom,
    accentGradientStart = CrPrimaryHover,
    accentGradientEnd = CrPrimaryDeep,
    shadowAmbient = Color(0xCC000000),
    shadowSpot = Color(0xE6000000),
    surfaceElevated = CrSurfaceTertiaryDark,
    textTertiary = CrTextTertiaryDark,
)

private val LightSemanticColors = SemanticColors(
    isDark = false,
    success = Color(0xFF1D8453),
    successContainer = CrSuccessContainerLight,
    warning = Color(0xFFA96E0B),
    warningContainer = CrWarningContainerLight,
    danger = Color(0xFFBD3737),
    dangerContainer = CrDangerContainerLight,
    info = Color(0xFF1A66D6),
    infoContainer = CrInfoContainerLight,
    border = CrBorderLight,
    hairlineTop = CrHairlineTopLight,
    hairlineBottom = CrHairlineBottomLight,
    surfaceTop = CrSurfaceLightTop,
    surfaceBottom = CrSurfaceLightBottom,
    canvasTop = CrBackgroundLight,
    canvasMid = CrBackgroundLightMid,
    canvasBottom = CrBackgroundLightBottom,
    accentGradientStart = Color(0xFFD97C23),
    accentGradientEnd = CrPrimaryLightDeep,
    shadowAmbient = Color(0x1E0F172A),
    shadowSpot = Color(0x2E0F172A),
    surfaceElevated = CrSurfaceTertiaryLight,
    textTertiary = Color(0xFF667382),
)

val LocalSemanticColors = staticCompositionLocalOf { DarkSemanticColors }

private val DarkColorScheme = darkColorScheme(
    primary = CrPrimary,
    onPrimary = CrOnPrimary,
    primaryContainer = CrPrimaryContainerDark,
    onPrimaryContainer = CrPrimaryHover,
    secondary = CrInfo,
    onSecondary = CrOnPrimary,
    secondaryContainer = CrInfoContainerDark,
    onSecondaryContainer = CrTextPrimaryDark,
    tertiary = CrSuccess,
    onTertiary = CrOnPrimary,
    background = CrBackgroundDark,
    onBackground = CrTextPrimaryDark,
    surface = CrSurfaceDark,
    onSurface = CrTextPrimaryDark,
    surfaceVariant = CrSurfaceSecondaryDark,
    onSurfaceVariant = CrTextSecondaryDark,
    surfaceContainerLowest = CrBackgroundDark,
    surfaceContainerLow = CrSurfaceDark,
    surfaceContainer = CrSurfaceSecondaryDark,
    surfaceContainerHigh = CrSurfaceTertiaryDark,
    surfaceContainerHighest = Color(0xFF313B49),
    outline = CrBorderDark,
    outlineVariant = Color(0xFF232B36),
    error = CrDanger,
    onError = Color.White,
    errorContainer = CrDangerContainerDark,
    onErrorContainer = CrDanger,
)

private val LightColorScheme = lightColorScheme(
    primary = CrPrimaryLight,
    onPrimary = CrOnPrimaryLight,
    primaryContainer = CrPrimaryContainerLight,
    onPrimaryContainer = Color(0xFF7A3A04),
    secondary = Color(0xFF1A66D6),
    onSecondary = Color.White,
    secondaryContainer = CrInfoContainerLight,
    onSecondaryContainer = Color(0xFF103E80),
    tertiary = Color(0xFF1D8453),
    onTertiary = Color.White,
    background = CrBackgroundLight,
    onBackground = CrTextPrimaryLight,
    surface = CrSurfaceLight,
    onSurface = CrTextPrimaryLight,
    surfaceVariant = CrSurfaceSecondaryLight,
    onSurfaceVariant = CrTextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CrSurfaceLight,
    surfaceContainer = CrSurfaceSecondaryLight,
    surfaceContainerHigh = CrSurfaceTertiaryLight,
    surfaceContainerHighest = Color(0xFFD6DDE7),
    outline = CrBorderLight,
    outlineVariant = Color(0xFFE4E8EF),
    error = Color(0xFFBD3737),
    onError = Color.White,
    errorContainer = CrDangerContainerLight,
    onErrorContainer = Color(0xFF8C1F1F),
)

// Architectural low-radius shapes (crisp, executive, Apple macOS / pro feel)
val ChantierShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(7.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(14.dp),
)

object ChantierThemeExtras {
    val semantic: SemanticColors
        @Composable get() = LocalSemanticColors.current
}

@Composable
fun ChantierRadarTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = ChantierShapes,
            content = content
        )
    }
}
