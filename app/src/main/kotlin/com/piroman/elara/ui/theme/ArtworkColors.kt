package com.piroman.elara.ui.theme

import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Player gradient colours derived from artwork: rendered top → accent → bottom. */
data class ArtworkColors(val top: Color, val bottom: Color, val accent: Color)

/** Brand fallback: the spec's rose → violet → deep plum (spec §9). */
val FallbackArtworkColors: ArtworkColors = ArtworkColors(
    top = AuraAmbientRose,
    accent = AuraAmbientViolet,
    bottom = Color(0xFF2C1B66) // on artwork
)

/**
 * Pure palette mapping. Vibrant wins for the top, dominant becomes the accent
 * when present, and the bottom is a darkened top so white player text stays
 * legible. All-null returns [FallbackArtworkColors] unchanged.
 */
internal fun artworkColorsFromPalette(dominant: Color?, vibrant: Color?, muted: Color?): ArtworkColors {
    if (dominant == null && vibrant == null && muted == null) return FallbackArtworkColors
    val top = vibrant ?: dominant ?: muted ?: FallbackArtworkColors.top
    val accent = dominant ?: top
    return ArtworkColors(top = top, bottom = darkenForPlayer(top), accent = accent)
}

/**
 * Darkens [color] toward black until its luminance is low enough for white
 * player text. [Color.Black] here is only the darkening target in this
 * colour-math helper, not an on-art UI colour.
 */
internal fun darkenForPlayer(color: Color): Color {
    var c = lerp(color, Color.Black, 0.70f) // darkening target (colour math)
    repeat(3) { if (c.luminance() > 0.22f) c = lerp(c, Color.Black, 0.5f) } // darkening target (colour math)
    return c
}

private val artworkColorsCache = LruCache<String, ArtworkColors>(24)

/**
 * Derives [ArtworkColors] from the artwork at [url], or falls back to
 * [FallbackArtworkColors] for a blank URL, a failed load, or missing swatches.
 * Coil and Palette work runs on [Dispatchers.IO]; results are LRU-cached.
 */
@Composable
fun rememberArtworkColors(url: String?): ArtworkColors {
    val context = LocalContext.current
    return produceState(initialValue = FallbackArtworkColors, key1 = url) {
        if (url.isNullOrBlank()) {
            value = FallbackArtworkColors
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                artworkColorsCache.get(url) ?: run {
                    val result = context.imageLoader.execute(
                        ImageRequest.Builder(context)
                            .data(url)
                            .allowHardware(false)
                            .build()
                    )
                    val bitmap = (result as? SuccessResult)?.drawable?.toBitmap()
                    if (bitmap == null) {
                        FallbackArtworkColors
                    } else {
                        val palette = Palette.from(bitmap).generate()
                        val colors = artworkColorsFromPalette(
                            dominant = palette.getDominantSwatch()?.let { Color(it.rgb) },
                            vibrant = palette.getVibrantSwatch()?.let { Color(it.rgb) },
                            muted = palette.getMutedSwatch()?.let { Color(it.rgb) }
                        )
                        artworkColorsCache.put(url, colors)
                        colors
                    }
                }
            }.onFailure { if (it is CancellationException) throw it }.getOrNull() ?: FallbackArtworkColors
        }
    }.value
}
