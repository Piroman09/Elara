package com.piroman.elara.ui.screens

import com.piroman.elara.data.repository.MusicRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeHeroTest {
    private fun tile(id: String) = MusicRepository.BrowseTile(
        id = id,
        title = "Title $id",
        subtitle = "Subtitle $id",
        image = "",
        token = "token-$id",
    )

    @Test
    fun `empty featured has no hero and no shelf`() {
        val result = splitFeaturedForHero(emptyList())
        assertNull(result.hero)
        assertEquals(emptyList<MusicRepository.BrowseTile>(), result.shelf)
    }

    @Test
    fun `single featured becomes the hero and leaves the shelf empty`() {
        val only = tile("a")
        val result = splitFeaturedForHero(listOf(only))
        assertEquals(only, result.hero)
        assertEquals(emptyList<MusicRepository.BrowseTile>(), result.shelf)
    }

    @Test
    fun `first featured is the hero and the rest keep their order in the shelf`() {
        val a = tile("a")
        val b = tile("b")
        val c = tile("c")
        val result = splitFeaturedForHero(listOf(a, b, c))
        assertEquals(a, result.hero)
        assertEquals(listOf(b, c), result.shelf)
    }
}
