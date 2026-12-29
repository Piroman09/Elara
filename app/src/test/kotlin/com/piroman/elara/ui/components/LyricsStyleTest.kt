package com.piroman.elara.ui.components

import androidx.compose.ui.graphics.Color
import com.piroman.elara.ui.theme.PlayerBackdrop
import com.piroman.elara.ui.theme.compositeOver
import com.piroman.elara.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the lyrics visual contract: the dark stage scrim, the three text-state
 * alphas, and the line-state mapping for active / inactive / intro states.
 */
class LyricsStyleTest {

    @Test
    fun `lyrics style constants match the spec contract`() {
        assertEquals(1f, LyricsStyle.ActiveAlpha)
        assertEquals(0.55f, LyricsStyle.InactiveAlpha)
        assertTrue(LyricsStyle.ScrimAlpha >= 0.70f)
        assertTrue(LyricsStyle.EmptyAlpha >= 0.75f)
        assertEquals(56f, LyricsStyle.EdgeFadeDp)
        assertEquals(240, LyricsStyle.ScrollMillis)
    }

    @Test
    fun `active inactive and empty lyrics pass contrast over the scrimmed dark stage`() {
        val stage = compositeOver(Color.Black, LyricsStyle.ScrimAlpha, PlayerBackdrop.NowPlayingDark.top)
        val active = compositeOver(Color.White, LyricsStyle.ActiveAlpha, stage)
        val inactive = compositeOver(Color.White, LyricsStyle.InactiveAlpha, stage)
        val empty = compositeOver(Color.White, LyricsStyle.EmptyAlpha, stage)
        assertTrue("active ${contrastRatio(active, stage)}", contrastRatio(active, stage) >= 7.0)
        assertTrue("inactive ${contrastRatio(inactive, stage)}", contrastRatio(inactive, stage) >= 3.0)
        assertTrue("empty ${contrastRatio(empty, stage)}", contrastRatio(empty, stage) >= 4.5)
    }

    @Test
    fun `line state follows the active index`() {
        assertEquals(LyricLineState.PAST, lyricLineState(0, 2))
        assertEquals(LyricLineState.ACTIVE, lyricLineState(2, 2))
        assertEquals(LyricLineState.UPCOMING, lyricLineState(3, 2))
    }

    @Test
    fun `intro before the first line leaves every line upcoming`() {
        assertEquals(LyricLineState.UPCOMING, lyricLineState(0, -1))
        assertEquals(LyricLineState.UPCOMING, lyricLineState(4, -1))
    }

    @Test
    fun `seek target clamps synthetic or out-of-range timestamps to the song`() {
        assertEquals(12_340L, lyricSeekTargetMs(12.34f, 180_000L))
        assertEquals(180_000L, lyricSeekTargetMs(999f, 180_000L)) // past end clamps to duration
        assertEquals(0L, lyricSeekTargetMs(-3f, 180_000L)) // negative clamps to 0
        assertEquals(185_000L, lyricSeekTargetMs(185f, 0L)) // unknown duration: raw non-negative ms
        assertEquals(0L, lyricSeekTargetMs(0f, 180_000L))
    }
}
