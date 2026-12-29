package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RakshaDarkColorScheme = darkColorScheme(
    primary = ArcCyan,
    onPrimary = OnArcCyan,
    primaryContainer = ArcCyanContainer,
    onPrimaryContainer = ArcCyanSoft,
    secondary = IrisViolet,
    onSecondary = OnIris,
    secondaryContainer = IrisVioletContainer,
    onSecondaryContainer = IceWhite,
    tertiary = EmeraldPulse,
    onTertiary = OnArcCyan,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldPulse,
    background = VoidCanvas,
    onBackground = IceWhite,
    surface = DeepNavySurface,
    onSurface = IceWhite,
    surfaceVariant = HudCardSurface,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = VoidCanvas,
    surfaceContainerLow = DeepNavySurface,
    surfaceContainer = ElevatedHudSurface,
    surfaceContainerHigh = HudCardSurface,
    surfaceContainerHighest = HudSurfaceBright,
    outline = HudOutline,
    outlineVariant = HudOutlineSubtle,
    error = CoralError,
    onError = VoidCanvas,
    errorContainer = CoralErrorContainer,
    onErrorContainer = CoralError,
)

val RakshaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun RakshaTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = RakshaDarkColorScheme,
        typography = RakshaTypography,
        shapes = RakshaShapes,
        content = content,
    )
}
