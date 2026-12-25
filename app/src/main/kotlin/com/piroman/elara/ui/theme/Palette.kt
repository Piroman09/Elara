package com.piroman.elara.ui.theme

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * The theme-dependent half of the Aura tokens. Each property backs the `Aura*`
 * getter of the same name in `Color.kt`, where its role is documented.
 */
data class AuraPalette(
    val isDark: Boolean,
    val bg: Color,
    val scaffoldSurface: Color,
    val surface: Color,
    val container: Color,
    val outline: Color,
    val field: Color,
    val menu: Color,
    val playerSurface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accentText: Color,
    val accentSoft: Color,
    val success: Color,
    val error: Color,
    val download: Color,
    val warning: Color,
    val card: Color,
    val cardStrong: Color,
    val cardBorder: Color,
    val cardSubtle: Color,
    val shadow: Color
)

/** Light Aura: warm paper white with near-black ink. */
val LightAuraPalette = AuraPalette(
    isDark = false,
    bg = Color(0xFFFDFBF8),
    scaffoldSurface = Color(0xFFFDFBF8),
    surface = Color(0xFFFFFFFF),
    container = Color(0xFFF4F0F6),
    outline = Color(0xFFE8E2EE),
    field = Color(0xFFF2EEF5),
    menu = Color(0xFFFFFFFF),
    playerSurface = Color(0xE6FFFFFF),
    textPrimary = Color(0xFF1B1626),
    textSecondary = Color(0xFF6F6A7A),
    textTertiary = Color(0xFF9B95A5),
    accentText = Color(0xFFC81E38),
    accentSoft = Color(0xFFFFE8EC),
    success = Color(0xFF15803D),
    error = Color(0xFFD92D20),
    download = Color(0xFF059669),
    warning = Color(0xFFB45309),
    card = Color(0xCCFFFFFF),
    cardStrong = Color(0xE6FFFFFF),
    cardBorder = Color(0x1A1B1626),
    cardSubtle = Color(0x66FFFFFF),
    shadow = Color(0x1F1B1626)
)

/** Midnight Aura: deep aubergine ink with soft off-white text. */
val DarkAuraPalette = AuraPalette(
    isDark = true,
    bg = Color(0xFF0F0C15),
    scaffoldSurface = Color(0xFF0F0C15),
    surface = Color(0xFF1B1624),
    container = Color(0xFF2A2335),
    outline = Color(0xFF3D344A),
    field = Color(0xFF241D2E),
    menu = Color(0xFF1F1928),
    playerSurface = Color(0xE61D1728),
    textPrimary = Color(0xFFF7F2FA),
    textSecondary = Color(0xFFB6ADC6),
    textTertiary = Color(0xFF8B829B),
    accentText = Color(0xFFFF8A9C),
    accentSoft = Color(0xFF3A1B26),
    success = Color(0xFF4ADE80),
    error = Color(0xFFFF6B6B),
    download = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    card = Color(0xCC1E1828),
    cardStrong = Color(0xE6221B2E),
    cardBorder = Color(0x26FFFFFF),
    cardSubtle = Color(0x14FFFFFF),
    shadow = Color(0x66000000)
)

/** The active palette; provided by [AuraSonicTheme]. */
val LocalAuraPalette: ProvidableCompositionLocal<AuraPalette> =
    staticCompositionLocalOf { LightAuraPalette }
