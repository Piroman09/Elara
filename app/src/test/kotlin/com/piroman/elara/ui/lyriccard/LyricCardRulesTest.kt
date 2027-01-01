package com.piroman.elara.ui.lyriccard

import com.piroman.elara.data.model.LyricLine
import com.piroman.elara.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricCardRulesTest {

    private fun lyrics(vararg texts: String): List<LyricLine> =
        texts.mapIndexed { index, text -> LyricLine(id = "line-$index", time = index.toFloat(), text = text) }

    private fun track(
        title: String = "Midnight City",
        artist: String = "M83"
    ) = Track(
        id = "track-1",
        title = title,
        artist = artist,
        album = "Hurry Up, We're Dreaming",
        albumArt = "https://example.test/art.jpg",
        audioUrl = "https://example.test/song.mp3",
        duration = 243
    )

    @Test
    fun `selects consecutive non blank lines from pressed line`() {
        val lines = lyrics("First", "", "Second", "   ", "Third", "Fourth")

        assertEquals(
            listOf("Second", "Third", "Fourth"),
            LyricCardRules.selectLines(lines, startIndex = 2, count = 3)
        )
    }

    @Test
    fun `selection stops at end of lyrics and clamps requested count`() {
        val lines = lyrics("One", "Two")

        assertEquals(listOf("Two"), LyricCardRules.selectLines(lines, startIndex = 1, count = 3))
        assertEquals(listOf("One", "Two"), LyricCardRules.selectLines(lines, startIndex = 0, count = 99))
        assertEquals(listOf("One"), LyricCardRules.selectLines(lines, startIndex = 0, count = 0))
    }

    @Test
    fun `blank pressed line and out of range start select nothing`() {
        val lines = lyrics("One", "   ", "Three")

        assertTrue(LyricCardRules.selectLines(lines, startIndex = 1, count = 1).isEmpty())
        assertTrue(LyricCardRules.selectLines(lines, startIndex = -1, count = 1).isEmpty())
        assertTrue(LyricCardRules.selectLines(lines, startIndex = 3, count = 1).isEmpty())
        assertTrue(LyricCardRules.selectLines(emptyList(), startIndex = 0, count = 1).isEmpty())
    }

    @Test
    fun `line count options only offer counts that exist from pressed line`() {
        val lines = lyrics("One", "", "Two", "Three", "Four")

        assertEquals(listOf(1, 2, 3), LyricCardRules.lineCountOptions(lines, startIndex = 0))
        assertEquals(listOf(1, 2, 3), LyricCardRules.lineCountOptions(lines, startIndex = 2))
        assertEquals(listOf(1, 2), LyricCardRules.lineCountOptions(lines, startIndex = 3))
        assertEquals(listOf(1), LyricCardRules.lineCountOptions(lines, startIndex = 4))
        assertTrue(LyricCardRules.lineCountOptions(lines, startIndex = 1).isEmpty())
    }

    @Test
    fun `share caption quotes lyric and includes real track metadata`() {
        val caption = LyricCardRules.shareCaption(
            track = track(),
            lines = listOf("Waiting for the night", "To let me go")
        )

        assertEquals(
            "\"Waiting for the night\nTo let me go\"\nMidnight City · M83\nShared from Elara",
            caption
        )
    }

    @Test
    fun `share caption uses fallbacks for blank metadata`() {
        val caption = LyricCardRules.shareCaption(
            track = track(title = "  ", artist = ""),
            lines = listOf("  Hold on  ")
        )

        assertEquals(
            "\"Hold on\"\nUnknown title · Unknown artist\nShared from Elara",
            caption
        )
    }

    @Test
    fun `file name is a png with timestamp`() {
        assertEquals("elara-lyric-1700000000000.png", LyricCardRules.fileName(1_700_000_000_000L))
    }

    @Test
    fun `center crop window frames wide tall and matching artwork`() {
        assertEquals(
            CropWindow(left = 2, top = 0, width = 16, height = 20),
            LyricCardRules.centerCrop(20, 20, 4, 5)
        )
        assertEquals(
            CropWindow(left = 0, top = 100, width = 100, height = 100),
            LyricCardRules.centerCrop(100, 300, 1, 1)
        )
        assertEquals(
            CropWindow(left = 0, top = 0, width = 40, height = 50),
            LyricCardRules.centerCrop(40, 50, 4, 5)
        )
    }

    @Test
    fun `center crop returns an empty window for invalid dimensions`() {
        assertEquals(CropWindow(0, 0, 0, 0), LyricCardRules.centerCrop(0, 20, 4, 5))
        assertEquals(CropWindow(0, 0, 0, 0), LyricCardRules.centerCrop(20, 20, 0, 5))
    }

    @Test
    fun `active line index follows playback position`() {
        val lines = listOf(
            LyricLine(id = "a", time = 2f, text = "First"),
            LyricLine(id = "b", time = 3f, text = "Second"),
            LyricLine(id = "c", time = 4f, text = "Third")
        )

        assertEquals(-1, LyricCardRules.activeLineIndex(lines, 0L))
        assertEquals(-1, LyricCardRules.activeLineIndex(lines, 1_999L))
        assertEquals(0, LyricCardRules.activeLineIndex(lines, 2_000L))
        assertEquals(1, LyricCardRules.activeLineIndex(lines, 3_500L))
        assertEquals(2, LyricCardRules.activeLineIndex(lines, 9_000L))
        assertEquals(-1, LyricCardRules.activeLineIndex(emptyList(), 5_000L))
    }

    @Test
    fun `initial line uses non blank current line when available`() {
        val lines = lyrics("First", "", "Third", "Fourth")

        assertEquals(2, LyricCardRules.initialLineIndex(lines, activeIndex = 2))
        assertEquals(0, LyricCardRules.initialLineIndex(lines, activeIndex = 0))
    }

    @Test
    fun `initial line falls back to first non blank line`() {
        val lines = lyrics("", "   ", "First words", "Second words")

        assertEquals(2, LyricCardRules.initialLineIndex(lines, activeIndex = null))
        assertEquals(2, LyricCardRules.initialLineIndex(lines, activeIndex = 1))
        assertEquals(2, LyricCardRules.initialLineIndex(lines, activeIndex = -1))
        assertEquals(2, LyricCardRules.initialLineIndex(lines, activeIndex = 99))
    }

    @Test
    fun `initial line is minus one when no line has words`() {
        assertTrue(LyricCardRules.initialLineIndex(emptyList(), activeIndex = null) == -1)
        assertTrue(LyricCardRules.initialLineIndex(lyrics("", "  "), activeIndex = 1) == -1)
    }
}
