package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * Aura: a light-first palette. A warm off-white canvas carries near-black ink,
 * a coral-red accent marks anything active, and soft ambient washes add colour
 * without tinting UI chrome.
 *
 * Surfaces are light. Violet survives only in the ambient gradient palette
 * (never as a surface or control tint), and semantic colours stay semantic:
 * an error is red, a download is emerald, a warning is amber, and Spotify's
 * import affordance is Spotify green.
 */

// Brand and accent

/** Primary accent: active tab, play fills, hearts, selected chips. */
val AuraAccent = Color(0xFFFA2D48)

/** Pressed state for accent fills. */
val AuraAccentPressed = Color(0xFFE11D3F)

/** Accent-coloured text below 18 sp (≈5:1 on white). */
val AuraAccentText = Color(0xFFC81E38)

/** Tinted background behind accent chips and labels. */
val AuraAccentSoft = Color(0xFFFFE8EC)

/** Text and icons on accent fills. */
val AuraOnAccent = Color(0xFFFFFFFF)

// Canvas and surfaces

/** App canvas (warm paper white). */
val AuraBg = Color(0xFFFDFBF8)

/** Scaffold background. */
val AuraScaffoldSurface = Color(0xFFFDFBF8)

/** Cards, sheets and dialogs. */
val AuraSurface = Color(0xFFFFFFFF)

/** Chips, search field and secondary fills. */
val AuraContainer = Color(0xFFF4F0F6)

/** Hairlines and borders on light. */
val AuraOutline = Color(0xFFE8E2EE)

/** Text-field fill. */
val AuraField = Color(0xFFF2EEF5)

/** Dropdown / context menu surface. */
val AuraMenu = Color(0xFFFFFFFF)

/** Mini-player glass fill. */
val AuraPlayerSurface = Color(0xE6FFFFFF)

// Text

/** Titles and body. */
val AuraTextPrimary = Color(0xFF1B1626)

/** Subtitles and metadata. */
val AuraTextSecondary = Color(0xFF6F6A7A)

/** Captions; decorative only. */
val AuraTextTertiary = Color(0xFF9B95A5)

/** Text over artwork / player gradient. */
val AuraOnArtPrimary = Color(0xFFFFFFFF)

/** Secondary text over artwork. */
val AuraOnArtSecondary = Color(0xCCFFFFFF)

// Semantic

/** Success / imported. */
val AuraSuccess = Color(0xFF15803D)

/** Errors and destructive actions. */
val AuraError = Color(0xFFD92D20)

/** Downloaded tick / Downloads. */
val AuraDownload = Color(0xFF059669)

/** Warnings and diagnostics. */
val AuraWarning = Color(0xFFB45309)

/**
 * Spotify's brand green. Kept green on purpose: it marks a Spotify-branded
 * action, so it should not follow the app's own hue.
 */
val SpotifyBrand = Color(0xFF1DB954)

// Glass and shadow

/** Standard glass fill (80% white). */
val AuraCard = Color(0xCCFFFFFF)

/** Denser glass (90% white). */
val AuraCardStrong = Color(0xE6FFFFFF)

/** Hairline on light glass (10% ink). */
val AuraCardBorder = Color(0x1A1B1626)

/** Barely-there fill. */
val AuraCardSubtle = Color(0x66FFFFFF)

/** White hairline on artwork / player. */
val AuraGlassBorder = Color(0x66FFFFFF)

/** Soft shadow (12% ink). */
val AuraShadow = Color(0x1F1B1626)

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
