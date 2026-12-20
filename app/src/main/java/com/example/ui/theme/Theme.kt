package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StadiumDarkColorScheme = darkColorScheme(
    primary = ChampionshipGold,
    onPrimary = ObsidianBg,
    primaryContainer = ChampionshipGoldDim,
    onPrimaryContainer = ChampionshipGold,
    secondary = PitchEmerald,
    onSecondary = ObsidianBg,
    secondaryContainer = PitchEmeraldDim,
    onSecondaryContainer = PitchEmerald,
    tertiary = SapphireBlue,
    onTertiary = ObsidianBg,
    tertiaryContainer = SapphireBlueDim,
    onTertiaryContainer = SapphireBlue,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = StadiumSurface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = StadiumSurface,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceHighest,
    surfaceContainerHighest = SurfaceHighest,
    outline = HairlineBorder,
    outlineVariant = HairlineSubtle,
    error = EmberCrimson,
    onError = ObsidianBg,
    errorContainer = EmberCrimsonDim,
    onErrorContainer = EmberCrimson
)

val StadiumShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun IndoorCricketTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StadiumDarkColorScheme,
        typography = AppTypography,
        shapes = StadiumShapes,
        content = content
    )
}
