package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Monochrome GUI Palette: Black / Gray / White
val ObsidianBg = Color(0xFF060709)           // Pure Black backdrop
val CommandSurface = Color(0xFF111216)       // Deep Black-Gray surface
val CommandSurfaceElevated = Color(0xFF1C1E24) // Charcoal Gray elevated chip/card
val CommandPanelGlass = Color(0xF00B0C0F)    // Translucent Black HUD panel
val SteelBorder = Color(0xFF2D3039)          // Neutral Gray border
val SteelBorderBright = Color(0xFF565B68)    // Highlight Gray border

val TextPrimary = Color(0xFFFFFFFF)          // Pure White primary text/icons
val TextSecondary = Color(0xFFB0B5C0)        // Light Gray secondary text
val TextMuted = Color(0xFF707582)            // Mid Gray muted text

// Hue Property Helpers (Hue in 0f..360f)
fun hueAccent(hue: Float, saturation: Float = 0.72f, value: Float = 0.96f): Color =
  Color.hsv(hue = hue.coerceIn(0f, 360f), saturation = saturation, value = value)

fun hueTint(hue: Float, alpha: Float = 0.16f): Color =
  Color.hsv(hue = hue.coerceIn(0f, 360f), saturation = 0.68f, value = 0.92f).copy(alpha = alpha)

// Semantic Hues (via Hue Property)
const val HUE_EMBER = 24f
const val HUE_SOLID = 38f
const val HUE_LIQUID = 192f
const val HUE_GAS = 152f
const val HUE_POP = 264f
const val HUE_SOLDIER = 2f
const val HUE_VALID = 138f

val EmberOrange = hueAccent(HUE_EMBER, 0.85f, 0.98f)
val EmberOrangeDark = hueAccent(HUE_EMBER, 0.85f, 0.45f)

val SolidAmber = hueAccent(HUE_SOLID, 0.78f, 0.96f)
val LiquidCyan = hueAccent(HUE_LIQUID, 0.80f, 0.94f)
val GasEmerald = hueAccent(HUE_GAS, 0.76f, 0.90f)
val PopulationViolet = hueAccent(HUE_POP, 0.55f, 0.96f)

val ValidGreen = hueAccent(HUE_VALID, 0.78f, 0.90f)
val InvalidRed = hueAccent(HUE_SOLDIER, 0.82f, 0.94f)
val WarningYellow = hueAccent(48f, 0.85f, 0.98f)

// Terrain Map Palette (2D Top-Down)
val GrassBase = Color(0xFF2D4A2B)
val GrassAlt = Color(0xFF345631)
val GrassHighlight = Color(0xFF3E653A)
val ForestCanopyDark = Color(0xFF17351B)
val ForestCanopyMid = Color(0xFF214B25)
val ForestCanopyLight = Color(0xFF2D6632)
val RockBase = Color(0xFF525866)
val RockHighlight = Color(0xFF6B7280)
val RockShadow = Color(0xFF373C47)
val WaterClear = Color(0xFF0E5378)

// Random Per-Game Faction Colors
val FactionRed = Color(0xFFEF4444)
val FactionBlue = Color(0xFF3B82F6)
val FactionWhite = Color(0xFFF8FAFC)
val FactionYellow = Color(0xFFFACC15)
val FactionGreen = Color(0xFF22C55E)
