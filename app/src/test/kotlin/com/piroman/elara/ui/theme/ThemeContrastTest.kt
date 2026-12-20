package com.piroman.elara.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ThemeContrastTest {
    private fun channel(v: Float): Double {
        val d = v.toDouble()
        return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(c: Color): Double =
        0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)

    private fun ratio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    @Test
    fun `primary text passes AAA on surface`() {
        assertTrue(ratio(AuraTextPrimary, AuraSurface) >= 7.0)
    }

    @Test
    fun `small accent text passes AA on surface`() {
        assertTrue(ratio(AuraAccentText, AuraSurface) >= 4.5)
    }

    @Test
    fun `secondary text passes AA on surface`() {
        assertTrue(ratio(AuraTextSecondary, AuraSurface) >= 4.5)
    }
}
