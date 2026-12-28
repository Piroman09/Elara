package com.piroman.elara.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** The theme-dependent Elara design tokens (spec §3.1). */
@Immutable
data class ElaraPalette(
    val isDark: Boolean,
    val bg: Color,
    val chrome: Color,
    val surface: Color,
    val pillFill: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val chevron: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val divider: Color,
    val error: Color,
    val success: Color,
    val warning: Color,
    val shadow: Color,
    val scrim: Color
) {
    val progress: Color get() = accent
    val textDisabled: Color get() = textPrimary.copy(alpha = 0.38f)
}

/** Light Elara: crisp white with violet accent. */
val LightElaraPalette = ElaraPalette(
    isDark = false,
    bg = Color(0xFFFFFFFF),
    chrome = Color(0xFFF7F7F9),
    surface = Color(0xFFFFFFFF),
    pillFill = Color(0xFFEFEFF2),
    textPrimary = Color(0xFF0B0B0F),
    textSecondary = Color(0xFF6B6B73),
    chevron = Color(0xFF9A9AA2),
    accent = Color(0xFF5B3DF5),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0xFFECE7FE),
    divider = Color(0xFFE4E4E8),
    error = Color(0xFFD92D20),
    success = Color(0xFF15803D),
    warning = Color(0xFFB45309),
    shadow = Color(0x1A000000),
    scrim = Color(0x52000000)
)

/** Dark Elara: true black with lifted surfaces and a soft violet accent. */
val DarkElaraPalette = ElaraPalette(
    isDark = true,
    bg = Color(0xFF000000),
    chrome = Color(0xFF161618),
    surface = Color(0xFF1C1C1F),
    pillFill = Color(0xFF222226),
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFF9D9DA6),
    chevron = Color(0xFF9A9AA2),
    accent = Color(0xFF9B87FF),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0xFF2B2545),
    divider = Color(0xFF2C2C30),
    error = Color(0xFFFF6B6B),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    shadow = Color(0x8C000000),
    scrim = Color(0x7A000000)
)

/** The active Elara palette; provided by [ElaraTheme]. */
val LocalElaraPalette: ProvidableCompositionLocal<ElaraPalette> =
    staticCompositionLocalOf { LightElaraPalette }
