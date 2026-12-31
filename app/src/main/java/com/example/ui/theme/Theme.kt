package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CampusFitColorScheme = lightColorScheme(
    primary = DeepForest,
    onPrimary = Color.White,
    primaryContainer = LimeAccent,
    onPrimaryContainer = DeepForest,
    secondary = WaterTeal,
    onSecondary = Color.White,
    secondaryContainer = WaterTealWash,
    onSecondaryContainer = DeepForest,
    tertiary = LimeAccentPressed,
    onTertiary = DeepForest,
    tertiaryContainer = LimeWash,
    onTertiaryContainer = DeepForest,
    background = OffWhiteBackground,
    onBackground = DeepForest,
    surface = CardWhite,
    onSurface = DeepForest,
    surfaceVariant = SoftSageSurface,
    onSurfaceVariant = MutedForestText,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = SoftSageSurface,
    surfaceContainer = SoftSageSurface,
    surfaceContainerHigh = SageSurfaceHigh,
    surfaceContainerHighest = SageSurfaceHigh,
    outline = StrongBorder,
    outlineVariant = HairlineBorder,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

val CampusFitShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CampusFitTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CampusFitColorScheme,
        typography = CampusFitTypography,
        shapes = CampusFitShapes,
        content = content
    )
}
