package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
    val checkBg: Color,
    val checkFg: Color,
    val checkBorder: Color,
    val verifyBg: Color,
    val verifyFg: Color,
    val verifyBorder: Color,
    val verifiedBg: Color,
    val verifiedFg: Color,
    val verifiedBorder: Color,
    val dangerBg: Color,
    val dangerFg: Color,
    val dangerBorder: Color,
    val demoBg: Color,
    val demoFg: Color,
)

private val LightSemanticColors = SemanticColors(
    checkBg = CheckBadgeBgLight,
    checkFg = CheckBadgeFgLight,
    checkBorder = CheckBadgeBorderLight,
    verifyBg = VerifyBadgeBgLight,
    verifyFg = VerifyBadgeFgLight,
    verifyBorder = VerifyBadgeBorderLight,
    verifiedBg = VerifiedGreenBgLight,
    verifiedFg = VerifiedGreenFgLight,
    verifiedBorder = VerifiedGreenBorderLight,
    dangerBg = NormNeededBgLight,
    dangerFg = NormNeededFgLight,
    dangerBorder = NormNeededBorderLight,
    demoBg = DemoBadgeBgLight,
    demoFg = DemoBadgeFgLight,
)

private val DarkSemanticColors = SemanticColors(
    checkBg = CheckBadgeBgDark,
    checkFg = CheckBadgeFgDark,
    checkBorder = CheckBadgeBorderDark,
    verifyBg = VerifyBadgeBgDark,
    verifyFg = VerifyBadgeFgDark,
    verifyBorder = VerifyBadgeBorderDark,
    verifiedBg = VerifiedGreenBgDark,
    verifiedFg = VerifiedGreenFgDark,
    verifiedBorder = VerifiedGreenBorderDark,
    dangerBg = NormNeededBgDark,
    dangerFg = NormNeededFgDark,
    dangerBorder = NormNeededBorderDark,
    demoBg = DemoBadgeBgDark,
    demoFg = DemoBadgeFgDark,
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF070C14),
    surfaceContainerLow = Color(0xFF0F1826),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = Color(0xFF182538),
    surfaceContainerHighest = Color(0xFF213149),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorDark,
    errorContainer = ErrorContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = SlateBluePrimary,
    onPrimary = Color.White,
    primaryContainer = SlateBlueContainerLight,
    onPrimaryContainer = SlateBlueOnContainerLight,
    secondary = TerracottaSecondary,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainerLight,
    onSecondaryContainer = TerracottaOnContainerLight,
    tertiary = SteelTealTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SteelTealContainerLight,
    onTertiaryContainer = SteelTealOnContainerLight,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = Color(0xFFEDF1F7),
    surfaceContainerHighest = Color(0xFFE3E9F2),
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ErrorLight,
    errorContainer = ErrorContainerLight
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun QurilishSmetaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}

object AppTheme {
    val semantic: SemanticColors
        @Composable get() = LocalSemanticColors.current
}
