package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DlsDarkColorScheme = darkColorScheme(
    primary = DlsNeonGreen,
    onPrimary = DlsOnNeon,
    primaryContainer = DlsNeonGreenContainer,
    onPrimaryContainer = DlsNeonGreenBright,
    secondary = DlsNeonGreenDim,
    onSecondary = DlsOnNeon,
    secondaryContainer = DlsNavySurfaceHigh,
    onSecondaryContainer = DlsTextPrimary,
    tertiary = DlsCyan,
    onTertiary = DlsNavyVoid,
    background = DlsNavyBackground,
    onBackground = DlsTextPrimary,
    surface = DlsNavySurface,
    onSurface = DlsTextPrimary,
    surfaceVariant = DlsNavySurfaceHigh,
    onSurfaceVariant = DlsTextSecondary,
    surfaceContainerLowest = DlsNavyVoid,
    surfaceContainerLow = DlsNavyBackground,
    surfaceContainer = DlsNavySurface,
    surfaceContainerHigh = DlsNavySurfaceHigh,
    surfaceContainerHighest = DlsNavySurfaceHighest,
    outline = DlsNavyBorder,
    outlineVariant = DlsNavyBorderSubtle,
    error = DlsRed,
    onError = DlsTextPrimary,
    errorContainer = DlsRedContainer,
    onErrorContainer = DlsRed
)

val DlsShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun DlsLockTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DlsDarkColorScheme,
        typography = DlsTypography,
        shapes = DlsShapes,
        content = content
    )
}
