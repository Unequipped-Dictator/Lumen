package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LumenColorScheme = darkColorScheme(
    primary = LumenCobaltBright,
    onPrimary = LumenVoid,
    primaryContainer = LumenCobaltDeep,
    onPrimaryContainer = LumenTextPrimary,
    secondary = LumenAmber,
    onSecondary = LumenVoid,
    secondaryContainer = LumenSurfaceElevated,
    onSecondaryContainer = LumenTextPrimary,
    tertiary = LumenCyan,
    onTertiary = LumenVoid,
    background = LumenVoid,
    onBackground = LumenTextPrimary,
    surface = LumenCanvas,
    onSurface = LumenTextPrimary,
    surfaceVariant = LumenSurface,
    onSurfaceVariant = LumenTextSecondary,
    outline = LumenBorderSubtle,
    outlineVariant = LumenBorderGlow
)

val LumenShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun LumenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LumenColorScheme,
        typography = LumenTypography,
        shapes = LumenShapes,
        content = content
    )
}
