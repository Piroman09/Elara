package com.piroman.elara.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.piroman.elara.ui.theme.AuraCard
import com.piroman.elara.ui.theme.AuraCardBorder
import com.piroman.elara.ui.theme.AuraCardStrong
import com.piroman.elara.ui.theme.AuraGlassBorder
import com.piroman.elara.ui.theme.AuraShadow

/**
 * Frosted-glass surface for floating chrome only (bars, sheets, player
 * transport panel, on-art chips): translucent fill, a 1 dp hairline, and a soft
 * shadow, all from the active palette. No backdrop blur — the translucent fill
 * over the ambient wash reads as frosted and costs nothing.
 *
 * @param shape corner shape of the surface.
 * @param strong denser fill ([AuraCardStrong] instead of [AuraCard]).
 * @param onArt drawn over artwork/player gradient: fill becomes white at 16%
 *   and the hairline becomes [AuraGlassBorder], in either theme.
 */
@Composable
fun Modifier.auraGlass(shape: Shape, strong: Boolean = false, onArt: Boolean = false): Modifier {
    val fill = when {
        onArt -> Color.White.copy(alpha = 0.16f) // on artwork
        strong -> AuraCardStrong
        else -> AuraCard
    }
    val border = if (onArt) AuraGlassBorder else AuraCardBorder
    val shadowColor = AuraShadow
    return shadow(12.dp, shape, ambientColor = shadowColor, spotColor = shadowColor)
        .clip(shape)
        .background(fill)
        .border(1.dp, border, shape)
}
