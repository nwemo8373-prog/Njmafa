package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NajmDarkColorScheme = darkColorScheme(
    primary = NajmNeonViolet,
    onPrimary = NajmObsidian,
    primaryContainer = NajmSurfaceElevated,
    onPrimaryContainer = NajmVioletGlow,
    secondary = NajmElectricBlue,
    onSecondary = NajmObsidian,
    secondaryContainer = NajmSurfaceElevated,
    onSecondaryContainer = NajmCobaltGlow,
    tertiary = NajmMetallicSilver,
    onTertiary = NajmObsidian,
    background = NajmObsidian,
    onBackground = NajmMetallicSilver,
    surface = NajmSurfaceDark,
    onSurface = NajmMetallicSilver,
    surfaceVariant = NajmSurfaceElevated,
    onSurfaceVariant = NajmMutedSilver,
    outline = NajmGlassBorder,
    error = NajmCrimsonError,
)

val NajmShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
)

@Composable
fun NajmMusicTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NajmDarkColorScheme,
        typography = NajmTypography,
        shapes = NajmShapes,
        content = content,
    )
}
