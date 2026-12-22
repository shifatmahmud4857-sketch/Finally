package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BillCollectColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = SkyBlueSoft,
    onPrimaryContainer = NavyPrimary,
    secondary = RoyalBlue,
    onSecondary = SurfaceWhite,
    secondaryContainer = ColorTokens.RoyalContainer,
    onSecondaryContainer = NavyDeep,
    tertiary = SuccessGreen,
    onTertiary = SurfaceWhite,
    tertiaryContainer = SuccessGreenBg,
    onTertiaryContainer = SuccessGreen,
    error = DangerRed,
    onError = SurfaceWhite,
    errorContainer = DangerRedBg,
    onErrorContainer = DangerRed,
    background = BackgroundIce,
    onBackground = TextDarkNavy,
    surface = SurfaceWhite,
    onSurface = TextDarkNavy,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = TextSecondary,
    outline = BorderSlate,
    outlineVariant = BorderSlate
)

private object ColorTokens {
    val RoyalContainer = androidx.compose.ui.graphics.Color(0xFFEFF6FF)
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BillCollectTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BillCollectColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
