package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pins both palette tables and the invariant on-art/brand tokens. */
class AuraPaletteTest {

    @Test
    fun `light palette keeps the 1_18 values`() {
        val p = LightAuraPalette
        assertFalse(p.isDark)
        assertEquals(Color(0xFFFDFBF8), p.bg)
        assertEquals(Color(0xFFFDFBF8), p.scaffoldSurface)
        assertEquals(Color(0xFFFFFFFF), p.surface)
        assertEquals(Color(0xFFF4F0F6), p.container)
        assertEquals(Color(0xFFE8E2EE), p.outline)
        assertEquals(Color(0xFFF2EEF5), p.field)
        assertEquals(Color(0xFFFFFFFF), p.menu)
        assertEquals(Color(0xE6FFFFFF), p.playerSurface)
        assertEquals(Color(0xFF1B1626), p.textPrimary)
        assertEquals(Color(0xFF6F6A7A), p.textSecondary)
        assertEquals(Color(0xFF9B95A5), p.textTertiary)
        assertEquals(Color(0xFFC81E38), p.accentText)
        assertEquals(Color(0xFFFFE8EC), p.accentSoft)
        assertEquals(Color(0xFF15803D), p.success)
        assertEquals(Color(0xFFD92D20), p.error)
        assertEquals(Color(0xFF059669), p.download)
        assertEquals(Color(0xFFB45309), p.warning)
        assertEquals(Color(0xCCFFFFFF), p.card)
        assertEquals(Color(0xE6FFFFFF), p.cardStrong)
        assertEquals(Color(0x1A1B1626), p.cardBorder)
        assertEquals(Color(0x66FFFFFF), p.cardSubtle)
        assertEquals(Color(0x1F1B1626), p.shadow)
    }

    @Test
    fun `dark palette uses the Midnight Aura values`() {
        val p = DarkAuraPalette
        assertTrue(p.isDark)
        assertEquals(Color(0xFF0F0C15), p.bg)
        assertEquals(Color(0xFF0F0C15), p.scaffoldSurface)
        assertEquals(Color(0xFF1B1624), p.surface)
        assertEquals(Color(0xFF2A2335), p.container)
        assertEquals(Color(0xFF3D344A), p.outline)
        assertEquals(Color(0xFF241D2E), p.field)
        assertEquals(Color(0xFF1F1928), p.menu)
        assertEquals(Color(0xE61D1728), p.playerSurface)
        assertEquals(Color(0xFFF7F2FA), p.textPrimary)
        assertEquals(Color(0xFFB6ADC6), p.textSecondary)
        assertEquals(Color(0xFF8B829B), p.textTertiary)
        assertEquals(Color(0xFFFF8A9C), p.accentText)
        assertEquals(Color(0xFF3A1B26), p.accentSoft)
        assertEquals(Color(0xFF4ADE80), p.success)
        assertEquals(Color(0xFFFF6B6B), p.error)
        assertEquals(Color(0xFF34D399), p.download)
        assertEquals(Color(0xFFFBBF24), p.warning)
        assertEquals(Color(0xCC1E1828), p.card)
        assertEquals(Color(0xE6221B2E), p.cardStrong)
        assertEquals(Color(0x26FFFFFF), p.cardBorder)
        assertEquals(Color(0x14FFFFFF), p.cardSubtle)
        assertEquals(Color(0x66000000), p.shadow)
    }

    @Test
    fun `invariant on-art and brand tokens keep their fixed values`() {
        assertEquals(Color(0xFFFA2D48), AuraAccent)
        assertEquals(Color(0xFFE11D3F), AuraAccentPressed)
        assertEquals(Color(0xFFFFFFFF), AuraOnAccent)
        assertEquals(Color(0xFF1B1626), AuraOnArtInk)
        assertEquals(Color(0xFFFFFFFF), AuraOnArtPrimary)
        assertEquals(Color(0xCCFFFFFF), AuraOnArtSecondary)
        assertEquals(Color(0x66FFFFFF), AuraGlassBorder)
        assertEquals(Color(0xFF1DB954), SpotifyBrand)
        assertEquals(Color(0xFFFF9A7B), AuraAmbientCoral)
        assertEquals(Color(0xFFFF5F7E), AuraAmbientRose)
        assertEquals(Color(0xFF8B5CF6), AuraAmbientViolet)
        assertEquals(Color(0xFFC4B5FD), AuraAmbientLavender)
        assertEquals(Color(0xFF7DD3FC), AuraAmbientSky)
        assertEquals(Color(0xFF5EEAD4), AuraAmbientMint)
        assertEquals(Color(0xFFFFF3E9), AuraAmbientWarm)
    }
}
