package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SilkDarkColorScheme = darkColorScheme(
    primary = SilkCoral,
    onPrimary = SilkTextPrimary,
    primaryContainer = SilkCoralContainer,
    onPrimaryContainer = SilkTextPrimary,
    secondary = SilkAmber,
    onSecondary = SilkObsidian,
    secondaryContainer = SilkAmberContainer,
    onSecondaryContainer = SilkAmber,
    tertiary = SilkEmerald,
    onTertiary = SilkObsidian,
    tertiaryContainer = SilkEmeraldContainer,
    onTertiaryContainer = SilkEmerald,
    background = SilkObsidian,
    onBackground = SilkTextPrimary,
    surface = SilkSurface,
    onSurface = SilkTextPrimary,
    surfaceVariant = SilkSurfaceHigh,
    onSurfaceVariant = SilkTextSecondary,
    surfaceContainerLowest = SilkObsidian,
    surfaceContainerLow = SilkSurface,
    surfaceContainer = SilkSurfaceHigh,
    surfaceContainerHigh = SilkSurfaceHighest,
    surfaceContainerHighest = SilkSurfaceHighest,
    outline = SilkOutline,
    outlineVariant = SilkOutlineSubtle,
    error = SilkError,
    onError = SilkTextPrimary,
    errorContainer = SilkErrorContainer,
    onErrorContainer = SilkError
)

val SilkShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SilkTvTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SilkDarkColorScheme,
        typography = SilkTypography,
        shapes = SilkShapes,
        content = content
    )
}
