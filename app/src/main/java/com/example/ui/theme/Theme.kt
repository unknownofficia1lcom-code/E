package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MotionVaultDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF001F24),
    primaryContainer = Color(0xFF003740),
    onPrimaryContainer = ElectricCyan,
    secondary = UltraViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF28194E),
    onSecondaryContainer = Color(0xFFDDD6FE),
    tertiary = AcidLime,
    onTertiary = Color(0xFF132000),
    tertiaryContainer = Color(0xFF213500),
    onTertiaryContainer = AcidLime,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1C2338),
    error = ErrorCoral,
    onError = Color(0xFF2B000A)
)

val MotionVaultShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MotionVaultTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MotionVaultDarkColorScheme,
        typography = MotionVaultTypography,
        shapes = MotionVaultShapes,
        content = content
    )
}
