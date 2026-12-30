package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = TangerineSecondary,
    onSecondary = Color.White,
    secondaryContainer = TangerineContainer,
    onSecondaryContainer = OnTangerineContainer,
    tertiary = SunnyTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SunnyContainer,
    onTertiaryContainer = OnSunnyContainer,
    background = CreamBackground,
    onBackground = InkOnSurface,
    surface = WarmSurface,
    onSurface = InkOnSurface,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = MutedOnSurfaceVariant,
    surfaceContainerLowest = WarmSurface,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = SoftSurfaceVariant,
    outline = HairlineOutline,
    outlineVariant = SubtleOutlineVariant,
    error = CoralError,
    onError = Color.White,
    errorContainer = CoralErrorContainer,
    onErrorContainer = OnCoralErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = Color(0xFF003825),
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = EmeraldContainer,
    secondary = TangerineSecondaryDark,
    onSecondary = Color(0xFF4D1900),
    secondaryContainer = TangerineContainerDark,
    onSecondaryContainer = TangerineContainer,
    tertiary = SunnyTertiaryDark,
    onTertiary = Color(0xFF3E2900),
    tertiaryContainer = SunnyContainerDark,
    onTertiaryContainer = SunnyContainer,
    background = ForestBackgroundDark,
    onBackground = CreamOnSurfaceDark,
    surface = ForestSurfaceDark,
    onSurface = CreamOnSurfaceDark,
    surfaceVariant = ForestSurfaceVariantDark,
    onSurfaceVariant = MutedOnSurfaceDark,
    surfaceContainerLowest = ForestBackgroundDark,
    surfaceContainerLow = ForestSurfaceContainerLowDark,
    surfaceContainer = ForestSurfaceContainerDark,
    surfaceContainerHigh = ForestSurfaceContainerHighDark,
    surfaceContainerHighest = ForestSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = CoralErrorDark,
    onError = Color(0xFF4F0E0E),
    errorContainer = CoralErrorContainerDark,
    onErrorContainer = CoralErrorContainer,
)

val BasketShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
fun ShoppingListAndMenuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Use our intentional warm cream & emerald market palette (avoiding washed-out wallpaper overrides)
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BasketTypography,
            shapes = BasketShapes,
            content = content,
        )
    }
}
