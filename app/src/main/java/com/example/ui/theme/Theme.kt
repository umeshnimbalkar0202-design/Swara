package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SwaraDarkColorScheme = darkColorScheme(
    primary = SwaraCyan,
    onPrimary = SwaraVoid,
    primaryContainer = SwaraNavy,
    onPrimaryContainer = SwaraCyan,
    secondary = SwaraViolet,
    onSecondary = SwaraTextPrimary,
    secondaryContainer = ColorTokens.VioletContainer,
    onSecondaryContainer = SwaraMagentaGlow,
    tertiary = SwaraElectricBlue,
    onTertiary = SwaraVoid,
    background = SwaraVoid,
    onBackground = SwaraTextPrimary,
    surface = SwaraAbyss,
    onSurface = SwaraTextPrimary,
    surfaceVariant = SwaraSurface,
    onSurfaceVariant = SwaraTextSecondary,
    outline = SwaraGlassBorder,
    outlineVariant = ColorTokens.SubtleBorder,
    error = SwaraCoral,
    onError = SwaraTextPrimary
)

private object ColorTokens {
    val VioletContainer = androidx.compose.ui.graphics.Color(0xFF221646)
    val SubtleBorder = androidx.compose.ui.graphics.Color(0xFF1A294B)
}

val SwaraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SwaraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SwaraDarkColorScheme,
        typography = SwaraTypography,
        shapes = SwaraShapes,
        content = content
    )
}
