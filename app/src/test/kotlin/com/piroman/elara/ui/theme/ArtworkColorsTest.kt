package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkColorsTest {
    @Test
    fun `all missing swatches use the brand fallback`() {
        assertEquals(FallbackArtworkColors, artworkColorsFromPalette(null, null, null))
    }

    @Test
    fun `vibrant wins then dominant then muted`() {
        val vibrant = Color(0xFFE11D48)
        val dominant = Color(0xFF2563EB)
        val muted = Color(0xFF059669)
        assertEquals(vibrant, artworkColorsFromPalette(dominant, vibrant, muted).top)
        assertEquals(dominant, artworkColorsFromPalette(dominant, null, muted).top)
        assertEquals(muted, artworkColorsFromPalette(null, null, muted).top)
    }

    @Test
    fun `accent comes from dominant when present`() {
        val dominant = Color(0xFF2563EB)
        val vibrant = Color(0xFFE11D48)
        assertEquals(dominant, artworkColorsFromPalette(dominant, vibrant, null).accent)
        assertEquals(vibrant, artworkColorsFromPalette(null, vibrant, null).accent)
    }

    @Test
    fun `player bottom stays dark for white text`() {
        assertTrue(darkenForPlayer(Color.White).luminance() <= 0.25f)
        assertTrue(darkenForPlayer(Color(0xFFFFFF00)).luminance() <= 0.25f)
    }
}
