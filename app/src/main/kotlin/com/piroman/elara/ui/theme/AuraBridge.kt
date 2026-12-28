package com.piroman.elara.ui.theme

/**
 * Temporary migration bridge: maps the Elara palette onto the legacy Aura
 * token names so not-yet-migrated screens keep compiling and follow dark mode.
 * Deleted once every screen has moved to Elara tokens (Task 13).
 */
internal fun legacyAuraPalette(p: ElaraPalette): AuraPalette = AuraPalette(
    isDark = p.isDark,
    bg = p.bg,
    scaffoldSurface = p.bg,
    surface = p.surface,
    container = p.pillFill,
    outline = p.divider,
    field = p.pillFill,
    menu = p.surface,
    playerSurface = p.surface,
    textPrimary = p.textPrimary,
    textSecondary = p.textSecondary,
    textTertiary = p.chevron,
    accentText = p.accent,
    accentSoft = p.accentSoft,
    success = p.success,
    error = p.error,
    download = p.accent,
    warning = p.warning,
    card = p.chrome,
    cardStrong = p.surface,
    cardBorder = p.divider,
    cardSubtle = p.pillFill,
    shadow = p.shadow
)
