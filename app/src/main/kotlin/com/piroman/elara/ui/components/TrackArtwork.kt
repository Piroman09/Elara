package com.piroman.elara.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.piroman.elara.ui.theme.AuraAccentSoft
import com.piroman.elara.ui.theme.AuraContainer
import com.piroman.elara.ui.theme.AuraTextSecondary

/**
 * The single artwork primitive for the whole app.
 *
 * Every list row, player and card used to repeat the same
 * `AsyncImage(...).size(n).clip(RoundedCornerShape(r))` block, which meant
 * (a) five different corner radii and sizes for the same visual role and
 * (b) blank covers rendering as nothing at all. This centralises the shape, the
 * fallback and the clipping so artwork looks identical everywhere.
 *
 * @param url cover URL; blank or null renders the fallback instead of nothing.
 * @param size square edge length. Artwork is square by convention here.
 * @param cornerRadius defaults to a radius proportional to [size] so a 40dp row
 *   thumbnail and a 300dp hero image both look right without per-call tuning.
 */
@Composable
fun TrackArtwork(
    url: String?,
    modifier: Modifier = Modifier,
    size: Dp? = null,
    cornerRadius: Dp? = null,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop
) {
    val radius = cornerRadius ?: (size?.let { it / 5 } ?: 8.dp)
    val shape = RoundedCornerShape(radius)
    val sized = if (size != null) modifier.size(size) else modifier

    // Placeholder shown wherever a track has no usable cover (failed art lookups,
    // Spotify imports, blank `albumArt`). A flat grey rectangle reads as a
    // rendering bug; this reads as a deliberate "no artwork" state.
    val fallbackStart = AuraAccentSoft
    val fallbackEnd = AuraContainer
    val fallbackBrush = remember(fallbackStart, fallbackEnd) {
        Brush.linearGradient(listOf(fallbackStart, fallbackEnd))
    }

    Box(
        modifier = sized.clip(shape).background(fallbackBrush),
        contentAlignment = Alignment.Center
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale
            )
        } else {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = contentDescription,
                tint = AuraTextSecondary,
                // Sized relative to the box either way: a fixed dp icon would be
                // a speck in the full-screen player's 300 dp hero image and
                // oversized in a 40 dp queue row.
                modifier = if (size != null) {
                    Modifier.size(size * 0.45f)
                } else {
                    Modifier.fillMaxSize(0.3f)
                }
            )
        }
    }
}
