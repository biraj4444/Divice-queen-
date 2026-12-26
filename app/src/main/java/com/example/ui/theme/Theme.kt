package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DeviceQueenColorScheme = darkColorScheme(
    primary = VoltLime,
    onPrimary = VoltLimeDark,
    primaryContainer = VoltLimeContainer,
    onPrimaryContainer = VoltLime,
    secondary = PlasmaCyan,
    onSecondary = PlasmaCyanDark,
    secondaryContainer = PlasmaCyanContainer,
    onSecondaryContainer = PlasmaCyan,
    tertiary = RoyalMagenta,
    onTertiary = RoyalMagentaDark,
    tertiaryContainer = RoyalMagentaContainer,
    onTertiaryContainer = RoyalMagenta,
    background = ObsidianVoid,
    onBackground = StarWhite,
    surface = ObsidianSurface,
    onSurface = StarWhite,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = MistSlate,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardHigh,
    surfaceContainerHighest = ObsidianOutlineSoft,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSoft,
    error = WarmCoralError,
    onError = ObsidianVoid
)

val DeviceQueenShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun DeviceQueenTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DeviceQueenColorScheme,
        typography = Typography,
        shapes = DeviceQueenShapes,
        content = content
    )
}
