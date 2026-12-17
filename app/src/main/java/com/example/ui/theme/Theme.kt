package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Strict OLED Dark Theme — Solid Matte, Zero Strokes
private val DarkColorScheme = darkColorScheme(
    primary = AppNeonGreen,
    onPrimary = AppCardBlack,
    primaryContainer = AppNeonGreen,
    onPrimaryContainer = AppCardBlack,
    secondary = AppCardOffWhite,
    onSecondary = AppCardBlack,
    secondaryContainer = AppSurface,
    onSecondaryContainer = AppTextWhite,
    error = AppSolidRed,
    onError = AppTextWhite,
    errorContainer = AppSolidRed,
    onErrorContainer = AppTextWhite,
    background = AppBackground,
    onBackground = AppTextWhite,
    surface = AppSurface,
    onSurface = AppTextWhite,
    surfaceVariant = AppSurfaceElevated,
    onSurfaceVariant = AppTextMuted,
    outline = Color.Transparent,
    outlineVariant = Color.Transparent,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun FingerUnlockTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
