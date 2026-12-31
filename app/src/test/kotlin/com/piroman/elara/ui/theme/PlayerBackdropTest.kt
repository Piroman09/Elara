package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerBackdropTest {

    private val sample = ArtworkColors(Color(0xFFE11D48), Color(0xFF2563EB), Color(0xFF059669))

    @Test
    fun fallbackStopsAreTheMeasuredTriples() {
        assertEquals(
            BackdropStops(Color(0xFFC4A395), Color(0xFF6C494B), Color(0xFF502C3B)),
            PlayerBackdrop.fallback(BackdropKind.NOW_PLAYING, dark = false)
        )
        assertEquals(
            BackdropStops(Color(0xFF472636), Color(0xFF1D0F18), Color(0xFF0D070B)),
            PlayerBackdrop.fallback(BackdropKind.NOW_PLAYING, dark = true)
        )
        assertEquals(
            BackdropStops(Color(0xFF987A74), Color(0xFF724A4F), Color(0xFF452433)),
            PlayerBackdrop.fallback(BackdropKind.UP_NEXT, dark = false)
        )
        assertEquals(
            BackdropStops(Color(0xFF3E1F2F), Color(0xFF27121F), Color(0xFF140910)),
            PlayerBackdrop.fallback(BackdropKind.UP_NEXT, dark = true)
        )
    }

    @Test
    fun derivedStopsKeepWhiteTextReadableAndDifferByKind() {
        for (dark in listOf(false, true)) {
            for (kind in BackdropKind.entries) {
                val stops = PlayerBackdrop.derive(sample, kind, dark)
                assertTrue("$kind dark=$dark top", contrastRatio(Color.White, stops.top) >= 4.5)
                assertTrue("$kind dark=$dark middle", contrastRatio(Color.White, stops.middle) >= 4.5)
                assertTrue("$kind dark=$dark bottom", contrastRatio(Color.White, stops.bottom) >= 4.5)
                assertNotEquals(PlayerBackdrop.fallback(kind, dark), stops)
            }
        }
        val np = PlayerBackdrop.derive(sample, BackdropKind.NOW_PLAYING, false)
        val un = PlayerBackdrop.derive(sample, BackdropKind.UP_NEXT, false)
        assertNotEquals(np, un)
    }

    @Test
    fun blurredArtworkScrimKeepsWhiteTextReadableOverBrightCovers() {
        val top = PlayerArtworkScrimStops.first()
        val worstTop = compositeOver(Color.Black, top.second.alpha, Color.White)
        assertTrue(
            "top status icon contrast",
            contrastRatio(Color.White, worstTop) >= 3.0
        )
        for ((position, scrim) in PlayerArtworkScrimStops) {
            if (position >= 0.55f) {
                val worstCase = compositeOver(Color.Black, scrim.alpha, Color.White)
                assertTrue(
                    "position=$position body contrast",
                    contrastRatio(Color.White, worstCase) >= 4.5
                )
            }
        }
    }

    @Test
    fun fallbackMidAndBottomPassWhiteContrast() {
        for (dark in listOf(false, true)) {
            for (kind in BackdropKind.entries) {
                val stops = PlayerBackdrop.fallback(kind, dark)
                assertTrue("$kind dark=$dark middle", contrastRatio(Color.White, stops.middle) >= 4.5)
                assertTrue("$kind dark=$dark bottom", contrastRatio(Color.White, stops.bottom) >= 4.5)
            }
        }
    }
}
