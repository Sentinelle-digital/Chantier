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
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val border: Color,
    val surfaceElevated: Color,
    val textTertiary: Color,
)

private val DarkSemanticColors = SemanticColors(
    success = CrSuccess,
    successContainer = CrSuccessContainerDark,
    warning = CrWarning,
    warningContainer = CrWarningContainerDark,
    danger = CrDanger,
    dangerContainer = CrDangerContainerDark,
    info = CrInfo,
    infoContainer = CrInfoContainerDark,
    border = CrBorderDark,
    surfaceElevated = CrSurfaceTertiaryDark,
    textTertiary = CrTextTertiaryDark,
)

private val LightSemanticColors = SemanticColors(
    success = Color(0xFF1F8A57),
    successContainer = CrSuccessContainerLight,
    warning = Color(0xFFAD7410),
    warningContainer = CrWarningContainerLight,
    danger = Color(0xFFC23B3B),
    dangerContainer = CrDangerContainerLight,
    info = Color(0xFF1D6CE0),
    infoContainer = CrInfoContainerLight,
    border = CrBorderLight,
    surfaceElevated = CrSurfaceTertiaryLight,
    textTertiary = Color(0xFF6B7785),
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
    surfaceContainerHighest = Color(0xFF333E4C),
    outline = CrBorderDark,
    outlineVariant = Color(0xFF262E38),
    error = CrDanger,
    onError = Color.White,
    errorContainer = CrDangerContainerDark,
    onErrorContainer = CrDanger,
)

private val LightColorScheme = lightColorScheme(
    primary = CrPrimaryLight,
    onPrimary = CrOnPrimaryLight,
    primaryContainer = CrPrimaryContainerLight,
    onPrimaryContainer = Color(0xFF7D3B03),
    secondary = Color(0xFF1D6CE0),
    onSecondary = Color.White,
    secondaryContainer = CrInfoContainerLight,
    onSecondaryContainer = Color(0xFF103E80),
    tertiary = Color(0xFF1F8A57),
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
    surfaceContainerHighest = Color(0xFFD5DCE6),
    outline = CrBorderLight,
    outlineVariant = Color(0xFFE3E8EF),
    error = Color(0xFFC23B3B),
    onError = Color.White,
    errorContainer = CrDangerContainerLight,
    onErrorContainer = Color(0xFF8C1F1F),
)

val ChantierShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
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
