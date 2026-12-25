package com.piroman.elara.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/*
 * Aura: one set of token names, two palettes. Theme-dependent tokens are
 * composable getters that resolve through [LocalAuraPalette] to Light Aura
 * (warm off-white canvas, near-black ink) or Midnight Aura (deep aubergine
 * canvas, soft off-white text). A coral-red accent marks anything active, and
 * soft ambient washes add colour without tinting UI chrome. Plain `val`s are
 * the same in both themes.
 *
 * Accent fills use [AuraAccent]; small accent text uses [AuraAccentText], which
 * differs per theme. Violet survives only in the ambient gradient palette
 * (never as a control tint), and semantic colours stay semantic: an error is
 * red, a download is emerald, a warning is amber, and Spotify's import
 * affordance is Spotify green.
 */

// Brand and accent

/** Primary accent: active tab, play fills, hearts, selected chips. */
val AuraAccent = Color(0xFFFA2D48)

/** Pressed state for accent fills. */
val AuraAccentPressed = Color(0xFFE11D3F)

/** Accent-coloured text below 18 sp (at least AA on the theme's surface). */
val AuraAccentText: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.accentText

/** Tinted background behind accent chips and labels. */
val AuraAccentSoft: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.accentSoft

/** Text and icons on accent fills. */
val AuraOnAccent = Color(0xFFFFFFFF)

// Canvas and surfaces

/** App canvas: warm paper white (light) / deep aubergine ink (dark). */
val AuraBg: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.bg

/** Scaffold background. */
val AuraScaffoldSurface: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.scaffoldSurface

/** Cards, sheets and dialogs. */
val AuraSurface: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.surface

/** Chips, search field and secondary fills. */
val AuraContainer: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.container

/** Hairlines and borders. */
val AuraOutline: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.outline

/** Text-field fill. */
val AuraField: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.field

/** Dropdown / context menu surface. */
val AuraMenu: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.menu

/** Mini-player glass fill. */
val AuraPlayerSurface: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.playerSurface

// Text

/** Titles and body. */
val AuraTextPrimary: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.textPrimary

/** Subtitles and metadata. */
val AuraTextSecondary: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.textSecondary

/** Captions; decorative only. */
val AuraTextTertiary: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.textTertiary

/** Text over artwork / player gradient. */
val AuraOnArtPrimary = Color(0xFFFFFFFF)

/** Secondary text over artwork. */
val AuraOnArtSecondary = Color(0xCCFFFFFF)

/** Dark ink used on white on-art fills (e.g. the player's play FAB). */
val AuraOnArtInk = Color(0xFF1B1626)

// Semantic

/** Success / imported. */
val AuraSuccess: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.success

/** Errors and destructive actions. */
val AuraError: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.error

/** Downloaded tick / Downloads. */
val AuraDownload: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.download

/** Warnings and diagnostics. */
val AuraWarning: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.warning

/**
 * Spotify's brand green. Kept green on purpose: it marks a Spotify-branded
 * action, so it should not follow the app's own hue.
 */
val SpotifyBrand = Color(0xFF1DB954)

// Glass and shadow

/** Standard glass fill. */
val AuraCard: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.card

/** Denser glass. */
val AuraCardStrong: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.cardStrong

/** Hairline on glass. */
val AuraCardBorder: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.cardBorder

/** Barely-there fill. */
val AuraCardSubtle: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.cardSubtle

/** White hairline on artwork / player. */
val AuraGlassBorder = Color(0x66FFFFFF)

/** Soft shadow. */
val AuraShadow: Color
    @Composable @ReadOnlyComposable get() = LocalAuraPalette.current.shadow

// Ambient palette (gradients only; never UI chrome)

/** Ambient coral. */
val AuraAmbientCoral = Color(0xFFFF9A7B)

/** Ambient rose. */
val AuraAmbientRose = Color(0xFFFF5F7E)

/** Ambient violet. */
val AuraAmbientViolet = Color(0xFF8B5CF6)

/** Ambient lavender. */
val AuraAmbientLavender = Color(0xFFC4B5FD)

/** Ambient sky. */
val AuraAmbientSky = Color(0xFF7DD3FC)

/** Ambient mint. */
val AuraAmbientMint = Color(0xFF5EEAD4)

/** Ambient warm cream. */
val AuraAmbientWarm = Color(0xFFFFF3E9)
