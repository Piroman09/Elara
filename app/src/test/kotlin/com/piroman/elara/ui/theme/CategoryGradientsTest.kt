package com.piroman.elara.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryGradientsTest {
    @Test
    fun `same name maps to same index`() {
        assertEquals(categoryGradientIndex("Chill", 6), categoryGradientIndex("Chill", 6))
        assertEquals(categoryGradientIndex("Hip-Hop", 6), categoryGradientIndex("Hip-Hop", 6))
    }

    @Test
    fun `index stays in range for empty long and unicode names`() {
        val names = listOf("", "Sad Songs", "यह एक बहुत लंबा श्रेणी नाम है", "🎵🎶", "   ")
        names.forEach { name ->
            assertTrue(categoryGradientIndex(name, 6) in 0 until 6)
        }
    }
}
