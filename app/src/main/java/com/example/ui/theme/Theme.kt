package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorElevatedHighest = androidx.compose.ui.graphics.Color(0xFF232D42)

private val MyGenColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = NeonCyanContainer,
    onPrimaryContainer = NeonCyan,
    secondary = SolarAmber,
    onSecondary = ObsidianVoid,
    secondaryContainer = SolarAmberContainer,
    onSecondaryContainer = SolarAmber,
    tertiary = IrisViolet,
    onTertiary = ObsidianVoid,
    tertiaryContainer = IrisContainer,
    onTertiaryContainer = IrisViolet,
    background = ObsidianVoid,
    onBackground = IceWhite,
    surface = ObsidianSurface,
    onSurface = IceWhite,
    surfaceVariant = ObsidianContainer,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianContainer,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = ColorElevatedHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSoft,
    error = CrimsonError,
    onError = ObsidianVoid,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonError,
)

private val MyGenShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MyGenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MyGenColorScheme,
        typography = AppTypography,
        shapes = MyGenShapes,
        content = content,
    )
}
