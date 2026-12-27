package com.piroman.elara.data.download

import com.piroman.elara.data.download.DownloadManager.State
import com.piroman.elara.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The progress bar and its label are the first numeric readout a user can catch
 * being wrong: "-1%" or a stuck "0%" on a download with no Content-Length is
 * obviously broken. These tests pin the indeterminate contract and the rounding
 * / clamping boundaries so every surface can share one formatter.
 */
class DownloadProgressFormatTest {

    private fun track(id: String) = Track(
        id = id,
        title = "Song $id",
        artist = "Artist $id",
        album = "Album",
        albumArt = "",
        audioUrl = "",
        duration = 100
    )

    @Test
    fun `fraction passes through values in range`() {
        assertEquals(0f, DownloadProgressFormat.fraction(0f)!!, 0f)
        assertEquals(0.42f, DownloadProgressFormat.fraction(0.42f)!!, 0f)
        assertEquals(1f, DownloadProgressFormat.fraction(1f)!!, 0f)
    }

    @Test
    fun `fraction is null for unknown totals`() {
        assertNull(DownloadProgressFormat.fraction(-1f))
        assertNull(DownloadProgressFormat.fraction(-0.01f))
        assertNull(DownloadProgressFormat.fraction(Float.NaN))
        assertNull(DownloadProgressFormat.fraction(Float.NEGATIVE_INFINITY))
    }

    @Test
    fun `fraction clamps values above one`() {
        assertEquals(1f, DownloadProgressFormat.fraction(1.5f)!!, 0f)
        assertEquals(1f, DownloadProgressFormat.fraction(Float.POSITIVE_INFINITY)!!, 0f)
    }

    @Test
    fun `percent rounds to the nearest whole percent`() {
        assertEquals(42, DownloadProgressFormat.percent(0.424f))
        assertEquals(43, DownloadProgressFormat.percent(0.426f))
    }

    @Test
    fun `percent covers the zero and hundred bounds`() {
        assertEquals(0, DownloadProgressFormat.percent(0f))
        assertEquals(0, DownloadProgressFormat.percent(0.004f))
        assertEquals(100, DownloadProgressFormat.percent(0.999f))
        assertEquals(100, DownloadProgressFormat.percent(1f))
        assertEquals(100, DownloadProgressFormat.percent(1.5f))
    }

    @Test
    fun `percent is null for unknown totals`() {
        assertNull(DownloadProgressFormat.percent(-1f))
        assertNull(DownloadProgressFormat.percent(Float.NaN))
    }

    @Test
    fun `label renders whole percent with a percent sign`() {
        assertEquals("0%", DownloadProgressFormat.label(0f))
        assertEquals("43%", DownloadProgressFormat.label(0.426f))
        assertEquals("100%", DownloadProgressFormat.label(1f))
    }

    @Test
    fun `label is null for unknown totals`() {
        assertNull(DownloadProgressFormat.label(-1f))
        assertNull(DownloadProgressFormat.label(Float.NaN))
    }

    @Test
    fun `activeDownloads keeps only downloading entries in insertion order`() {
        val a = track("a")
        val b = track("b")
        val c = track("c")
        val states = linkedMapOf<String, State>(
            a.id to State.Downloading(0.1f, a),
            b.id to State.Done,
            "err" to State.Error("boom"),
            c.id to State.Downloading(-1f, c)
        )

        val active = activeDownloads(states)

        assertEquals(listOf(a.id, c.id), active.map { it.track.id })
        assertEquals(0.1f, active[0].progress, 0f)
        assertEquals(a, active[0].track)
        assertEquals(-1f, active[1].progress, 0f)
        assertEquals(c, active[1].track)
    }

    @Test
    fun `activeDownloads keeps start order when a progress update replaces a value`() {
        val a = track("a")
        val b = track("b")
        val states = linkedMapOf<String, State>(a.id to State.Downloading(0.1f, a))
        states[b.id] = State.Downloading(0.05f, b)
        states[a.id] = State.Downloading(0.5f, a)

        val active = activeDownloads(states)

        assertEquals(listOf(a.id, b.id), active.map { it.track.id })
        assertEquals(0.5f, active[0].progress, 0f)
    }

    @Test
    fun `activeDownloads is empty when nothing is downloading`() {
        val a = track("a")
        assertTrue(activeDownloads(emptyMap()).isEmpty())
        assertTrue(activeDownloads(mapOf(a.id to State.Done)).isEmpty())
        assertTrue(activeDownloads(mapOf(a.id to State.Error("x"))).isEmpty())
    }
}
