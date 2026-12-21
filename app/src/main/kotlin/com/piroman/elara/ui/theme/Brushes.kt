package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Brush

/**
 * Stable index into [AuraCategoryBrushes] for a category [name].
 *
 * Deterministic per name (hash-based, floored into range) so a category keeps
 * the same gradient across recompositions and launches. `Math.floorMod` keeps
 * the result in `0 until paletteSize` even for negative hash codes, including
 * empty, long, and unicode names.
 */
internal fun categoryGradientIndex(name: String, paletteSize: Int): Int =
    Math.floorMod(name.hashCode(), paletteSize)

/**
 * The six Aura category gradients, drawn from the ambient palette.
 *
 * Assigned per category name via [categoryGradientIndex] so tiles are stable
 * rather than random per recomposition.
 */
val AuraCategoryBrushes: List<Brush> = listOf(
    Brush.linearGradient(listOf(AuraAccent, AuraAmbientRose)),
    Brush.linearGradient(listOf(AuraAmbientViolet, AuraAmbientSky)),
    Brush.linearGradient(listOf(AuraAmbientMint, AuraAmbientSky)),
    Brush.linearGradient(listOf(AuraAmbientCoral, AuraAccent)),
    Brush.linearGradient(listOf(AuraAmbientRose, AuraAmbientLavender)),
    Brush.linearGradient(listOf(AuraAmbientLavender, AuraAmbientViolet))
)

/** Liked Songs: accent coral into rose. */
val LikedSongsBrush: Brush = Brush.linearGradient(listOf(AuraAccent, AuraAmbientRose))

/** Downloads: mint into sky. */
val DownloadsBrush: Brush = Brush.linearGradient(listOf(AuraAmbientMint, AuraAmbientSky))

/** Generic playlist cover: rose into violet. */
val PlaylistBrush: Brush = Brush.linearGradient(listOf(AuraAmbientRose, AuraAmbientViolet))
