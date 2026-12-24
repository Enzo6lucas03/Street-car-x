package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StreetRacingColorScheme = darkColorScheme(
    primary = RacingCrimson,
    onPrimary = ChromeWhite,
    primaryContainer = RacingCrimsonDark,
    onPrimaryContainer = ChromeWhite,
    secondary = ElectricCyan,
    onSecondary = AsphaltBlack,
    secondaryContainer = ElectricCyanDark,
    onSecondaryContainer = ChromeWhite,
    tertiary = TrophyGold,
    onTertiary = AsphaltBlack,
    background = AsphaltBlack,
    onBackground = ChromeWhite,
    surface = CarbonDark,
    onSurface = ChromeWhite,
    surfaceVariant = CarbonSurface,
    onSurfaceVariant = MutedSlate,
    outline = CarbonBorder,
    error = RacingCrimsonGlow,
    onError = AsphaltBlack
)

private val StreetRacingShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun StreetRacingTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StreetRacingColorScheme,
        typography = StreetRacingTypography,
        shapes = StreetRacingShapes,
        content = content
    )
}
