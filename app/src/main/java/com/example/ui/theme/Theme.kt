package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val HellholeColorScheme =
  darkColorScheme(
    primary = Color.White,
    onPrimary = ObsidianBg,
    primaryContainer = CommandSurfaceElevated,
    onPrimaryContainer = TextPrimary,
    secondary = LiquidCyan,
    onSecondary = ObsidianBg,
    tertiary = GasEmerald,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CommandSurface,
    onSurface = TextPrimary,
    surfaceVariant = CommandSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = SteelBorder,
    outlineVariant = SteelBorderBright,
    error = InvalidRed,
    onError = TextPrimary,
  )

private val HellholeShapes =
  Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
  )

@Composable
fun HellholeTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = HellholeColorScheme,
    typography = HellholeTypography,
    shapes = HellholeShapes,
    content = content,
  )
}
