package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = PrimaryEmerald,
    onPrimary = OnPrimaryCream,
    primaryContainer = SecondarySage,
    onPrimaryContainer = OnSecondaryForest,
    secondary = SecondarySage,
    onSecondary = OnSecondaryForest,
    secondaryContainer = MutedSand,
    onSecondaryContainer = ForegroundForest,
    tertiary = AccentGold,
    onTertiary = OnAccentBronze,
    tertiaryContainer = AccentGold,
    onTertiaryContainer = OnAccentBronze,
    background = BackgroundCream,
    onBackground = ForegroundForest,
    surface = CardWhite,
    onSurface = ForegroundForest,
    surfaceVariant = MutedSand,
    onSurfaceVariant = MutedSlate,
    outline = BorderWarm,
    outlineVariant = BorderWarm,
    error = DestructiveRed,
    onError = CardWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = DarkForeground,
    secondary = DarkSurfaceVariant,
    onSecondary = DarkForeground,
    secondaryContainer = DarkSurface,
    onSecondaryContainer = DarkMutedText,
    tertiary = AccentGold,
    onTertiary = OnAccentBronze,
    background = DarkBackground,
    onBackground = DarkForeground,
    surface = DarkSurface,
    onSurface = DarkForeground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = DestructiveRed,
    onError = CardWhite
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun WazifatiTheme(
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
