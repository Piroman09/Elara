package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins WCAG contrast for both Elara palettes against every surface they are
 * used on. Dark accent is a text/icon colour on dark surfaces, so it is
 * asserted on `bg`/`chrome`/`surface`/`pillFill`/`accentSoft` rather than as a
 * white-text button fill.
 */
class ThemeContrastTest {

    private val palettes = listOf(
        "light" to LightElaraPalette,
        "dark" to DarkElaraPalette
    )

    private fun assertContrast(label: String, fg: Color, bg: Color, min: Double) {
        val actual = contrastRatio(fg, bg)
        assertTrue("$label: $actual < $min", actual >= min)
    }

    @Test
    fun `primary text passes AAA on every Elara surface in both palettes`() {
        for ((name, p) in palettes) {
            assertContrast("$name textPrimary on bg", p.textPrimary, p.bg, 7.0)
            assertContrast("$name textPrimary on chrome", p.textPrimary, p.chrome, 7.0)
            assertContrast("$name textPrimary on surface", p.textPrimary, p.surface, 7.0)
            assertContrast("$name textPrimary on pillFill", p.textPrimary, p.pillFill, 7.0)
        }
    }

    @Test
    fun `secondary text passes AA on every Elara surface in both palettes`() {
        for ((name, p) in palettes) {
            assertContrast("$name textSecondary on bg", p.textSecondary, p.bg, 4.5)
            assertContrast("$name textSecondary on chrome", p.textSecondary, p.chrome, 4.5)
            assertContrast("$name textSecondary on surface", p.textSecondary, p.surface, 4.5)
            assertContrast("$name textSecondary on pillFill", p.textSecondary, p.pillFill, 4.5)
        }
    }

    @Test
    fun `accent text passes AA on every Elara surface in both palettes`() {
        for ((name, p) in palettes) {
            assertContrast("$name accent on bg", p.accent, p.bg, 4.5)
            assertContrast("$name accent on chrome", p.accent, p.chrome, 4.5)
            assertContrast("$name accent on surface", p.accent, p.surface, 4.5)
            assertContrast("$name accent on pillFill", p.accent, p.pillFill, 4.5)
            assertContrast("$name accent on accentSoft", p.accent, p.accentSoft, 4.5)
        }
    }

    @Test
    fun `semantic colors pass AA on bg and chrome in both palettes`() {
        for ((name, p) in palettes) {
            for ((surfaceName, surface) in listOf("bg" to p.bg, "chrome" to p.chrome)) {
                assertContrast("$name error on $surfaceName", p.error, surface, 4.5)
                assertContrast("$name success on $surfaceName", p.success, surface, 4.5)
                assertContrast("$name warning on $surfaceName", p.warning, surface, 4.5)
            }
        }
    }

    @Test
    fun `accent fill pairs with onAccent in light and accent text in dark`() {
        val light = LightElaraPalette
        assertContrast("light onAccent on accent", light.onAccent, light.accent, 4.5)

        val dark = DarkElaraPalette
        assertContrast("dark accent on bg", dark.accent, dark.bg, 4.5)
        assertContrast("dark accent on accentSoft", dark.accent, dark.accentSoft, 4.5)
    }
}
