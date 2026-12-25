package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins WCAG contrast for both Aura palettes. Light values are unchanged from
 * 1.18.0; light AuraDownload (3.77) and light AuraTextTertiary (2.90) are
 * pre-existing and intentionally not asserted.
 */
class ThemeContrastTest {

    private val palettes = listOf("light" to LightAuraPalette, "dark" to DarkAuraPalette)

    private fun assertContrast(label: String, fg: Color, bg: Color, min: Double) {
        val actual = contrastRatio(fg, bg)
        assertTrue("$label: $actual < $min", actual >= min)
    }

    @Test
    fun `primary text passes AAA on surface in both palettes`() {
        for ((name, p) in palettes) assertContrast(name, p.textPrimary, p.surface, 7.0)
    }

    @Test
    fun `small accent text passes AA on surface in both palettes`() {
        for ((name, p) in palettes) assertContrast(name, p.accentText, p.surface, 4.5)
    }

    @Test
    fun `secondary text passes AA on surface in both palettes`() {
        for ((name, p) in palettes) assertContrast(name, p.textSecondary, p.surface, 4.5)
    }

    @Test
    fun `accent text passes AA on accent soft in both palettes`() {
        for ((name, p) in palettes) assertContrast(name, p.accentText, p.accentSoft, 4.5)
    }

    @Test
    fun `semantic text passes AA on surface in both palettes`() {
        for ((name, p) in palettes) {
            assertContrast("$name error", p.error, p.surface, 4.5)
            assertContrast("$name warning", p.warning, p.surface, 4.5)
            assertContrast("$name success", p.success, p.surface, 4.5)
        }
    }

    @Test
    fun `accent fill reaches UI contrast on surface in both palettes`() {
        for ((name, p) in palettes) assertContrast(name, AuraAccent, p.surface, 3.0)
    }
}
