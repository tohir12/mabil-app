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

private val LightColorScheme = lightColorScheme(
    primary = SteelNavyPrimary,
    onPrimary = Color.White,
    primaryContainer = SteelNavyContainer,
    onPrimaryContainer = OnSteelNavyContainer,
    secondary = CopperAmber,
    onSecondary = Color.White,
    secondaryContainer = CopperContainer,
    onSecondaryContainer = OnCopperContainer,
    tertiary = SlateTeal,
    onTertiary = Color.White,
    tertiaryContainer = SlateTealContainer,
    onTertiaryContainer = OnSlateTealContainer,
    background = ArchitecturalIce,
    onBackground = InkPrimary,
    surface = SurfaceCardWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = InkSecondary,
    outline = OutlineLight,
    error = StatusError,
    onError = Color.White,
    errorContainer = StatusErrorContainer,
    onErrorContainer = StatusError
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7CB3E8),
    onPrimary = SteelNavyDark,
    primaryContainer = SteelNavyPrimary,
    onPrimaryContainer = Color(0xFFD6E4F2),
    secondary = CopperAmberLight,
    onSecondary = Color(0xFF3A1800),
    secondaryContainer = Color(0xFF7A3B0D),
    onSecondaryContainer = CopperContainer,
    tertiary = Color(0xFF75CBD6),
    onTertiary = Color(0xFF002A30),
    tertiaryContainer = SlateTeal,
    onTertiaryContainer = SlateTealContainer,
    background = DarkBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkOutline,
    error = Color(0xFFFF8989),
    onError = Color(0xFF4A0A0B),
    errorContainer = Color(0xFF6B1617),
    onErrorContainer = Color(0xFFFFDAD9)
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ChirchiqProfilTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
