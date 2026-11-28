package com.example.core.theme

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
data class FotkulSemanticColors(
    val available: Color,
    val missing: Color,
    val unknown: Color,
    val warning: Color,
    val gradientStart: Color,
    val gradientEnd: Color
)

private val LightFotkulColors = FotkulSemanticColors(
    available = StatusAvailableLight,
    missing = StatusMissingLight,
    unknown = StatusUnknownLight,
    warning = StatusWarningLight,
    gradientStart = FreshGreen,
    gradientEnd = FreshGreenDark
)

private val DarkFotkulColors = FotkulSemanticColors(
    available = StatusAvailableDark,
    missing = StatusMissingDark,
    unknown = StatusUnknownDark,
    warning = StatusWarningDark,
    gradientStart = Color(0xFF238249),
    gradientEnd = Color(0xFF14522E)
)

val LocalFotkulColors = staticCompositionLocalOf { LightFotkulColors }

private val LightColorScheme = lightColorScheme(
    primary = FreshGreen,
    onPrimary = Color.White,
    primaryContainer = FreshGreenContainer,
    onPrimaryContainer = OnFreshGreenContainer,
    secondary = WarmOrange,
    onSecondary = Color.White,
    secondaryContainer = WarmOrangeContainer,
    onSecondaryContainer = OnWarmOrangeContainer,
    background = CreamBackground,
    onBackground = CreamOnBackground,
    surface = CreamSurface,
    onSurface = CreamOnBackground,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = CreamOnSurfaceVariant,
    error = StatusMissingLight,
    onError = Color.White,
    outline = CreamOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkGreenPrimary,
    onPrimary = Color(0xFF062914),
    primaryContainer = DarkGreenContainer,
    onPrimaryContainer = Color(0xFFD5F3E0),
    secondary = DarkOrangeAccent,
    onSecondary = Color(0xFF471C00),
    secondaryContainer = DarkOrangeContainer,
    onSecondaryContainer = Color(0xFFFFE5D4),
    background = DarkGreenCharcoal,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    error = StatusMissingDark,
    onError = Color(0xFF3E0508),
    outline = DarkOutline
)

val FotkulShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object FotkulTheme {
    val semantic: FotkulSemanticColors
        @Composable
        get() = LocalFotkulColors.current
}

@Composable
fun FotkulTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkFotkulColors else LightFotkulColors

    CompositionLocalProvider(LocalFotkulColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FotkulTypography,
            shapes = FotkulShapes,
            content = content
        )
    }
}
