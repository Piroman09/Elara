package com.piroman.elara.ui.components

import androidx.compose.ui.graphics.Color
import com.piroman.elara.ui.theme.compositeOver
import com.piroman.elara.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the lyrics visual contract: worst-case contrast over bright artwork,
 * and the line-state mapping for upcoming / active / past / intro states.
 */
class LyricsStyleTest {

    @Test
    fun `active and upcoming lyrics pass worst case white artwork`() {
        // Pure-white artwork at the top of the gradient, where the existing
        // scrim is transparent; only the uniform lyrics scrim is in front.
        val backdrop = compositeOver(Color.Black, LyricsStyle.ScrimAlpha, Color.White)
        val active = compositeOver(Color.White, LyricsStyle.ActiveAlpha, backdrop)
        val upcoming = compositeOver(Color.White, LyricsStyle.UpcomingAlpha, backdrop)
        assertTrue("active ${contrastRatio(active, backdrop)}", contrastRatio(active, backdrop) >= 7.0)
        assertTrue("upcoming ${contrastRatio(upcoming, backdrop)}", contrastRatio(upcoming, backdrop) >= 4.5)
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
}
