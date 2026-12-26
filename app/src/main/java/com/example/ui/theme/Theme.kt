package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SpaceDarkColorScheme = darkColorScheme(
    primary = OrbitalCyan,
    onPrimary = OnOrbitalCyan,
    primaryContainer = OrbitalCyanContainer,
    onPrimaryContainer = StarWhite,
    secondary = BelowHorizonAmber,
    onSecondary = SpaceVoid,
    secondaryContainer = BelowHorizonAmberContainer,
    onSecondaryContainer = BelowHorizonAmber,
    tertiary = HorizonEmerald,
    onTertiary = SpaceVoid,
    tertiaryContainer = HorizonEmeraldContainer,
    onTertiaryContainer = HorizonEmerald,
    background = SpaceAbyss,
    onBackground = StarWhite,
    surface = SpacePanel,
    onSurface = StarWhite,
    surfaceVariant = SpaceSurface,
    onSurfaceVariant = MistBlue,
    surfaceContainerLowest = SpaceVoid,
    surfaceContainerLow = SpaceAbyss,
    surfaceContainer = SpacePanel,
    surfaceContainerHigh = SpaceSurface,
    surfaceContainerHighest = SpaceSurfaceHigh,
    outline = SpaceOutline,
    outlineVariant = SpaceOutlineSubtle,
    error = AlertCoral,
    onError = SpaceVoid,
    errorContainer = AlertCoralContainer,
    onErrorContainer = AlertCoral
)

private val SpaceShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SpaceTrackerTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SpaceDarkColorScheme,
        typography = Typography,
        shapes = SpaceShapes,
        content = content
    )
}
