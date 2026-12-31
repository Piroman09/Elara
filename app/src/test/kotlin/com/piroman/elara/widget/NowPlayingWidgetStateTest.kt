package com.piroman.elara.widget

import com.piroman.elara.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingWidgetStateTest {

    private fun track(
        title: String = "Midnight City",
        artist: String = "M83",
        albumArt: String = "https://example.test/art.jpg"
    ) = Track(
        id = "track-1",
        title = title,
        artist = artist,
        album = "Hurry Up, We're Dreaming",
        albumArt = albumArt,
        audioUrl = "https://example.test/song.mp3",
        duration = 243
    )

    @Test
    fun `empty player shows Elara prompt without artwork or controls`() {
        val state = NowPlayingWidgetState.from(track = null, isPlaying = true)

        assertEquals("Elara", state.title)
        assertEquals("Tap to start listening", state.artist)
        assertNull(state.artworkUrl)
        assertNull(state.trackId)
        assertFalse(state.hasTrack)
        assertFalse(state.isPlaying)
    }

    @Test
    fun `track maps metadata artwork and playing state`() {
        val state = NowPlayingWidgetState.from(track = track(), isPlaying = true)

        assertEquals("Midnight City", state.title)
        assertEquals("M83", state.artist)
        assertEquals("https://example.test/art.jpg", state.artworkUrl)
        assertEquals("track-1", state.trackId)
        assertTrue(state.hasTrack)
        assertTrue(state.isPlaying)
    }

    @Test
    fun `blank metadata and artwork get safe fallbacks`() {
        val state = NowPlayingWidgetState.from(
            track = track(title = "  ", artist = "", albumArt = ""),
            isPlaying = false
        )

        assertEquals("Unknown title", state.title)
        assertEquals("Unknown artist", state.artist)
        assertNull(state.artworkUrl)
        assertTrue(state.hasTrack)
        assertFalse(state.isPlaying)
    }
}
