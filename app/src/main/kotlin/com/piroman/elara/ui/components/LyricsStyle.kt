package com.piroman.elara.ui.components

/**
 * Production constants for full-screen lyrics mode, shared with unit tests
 * (contrast and state mapping). On-art foreground is white with the alphas
 * below over [ScrimAlpha] black.
 */
internal object LyricsStyle {
    const val ScrimAlpha = 0.68f
    const val ActiveAlpha = 1f
    const val UpcomingAlpha = 0.74f
    const val PastAlpha = 0.40f
    const val EmptyAlpha = 0.80f
    const val EdgeFadeDp = 56f
    const val ScrollMillis = 240 // Motion.Expressive
}

internal enum class LyricLineState { PAST, ACTIVE, UPCOMING }

/**
 * Maps a line index to its visual state. An intro before the first timestamp
 * (`activeIndex < 0`) leaves every line upcoming.
 */
internal fun lyricLineState(index: Int, activeIndex: Int): LyricLineState = when {
    activeIndex < 0 -> LyricLineState.UPCOMING
    index < activeIndex -> LyricLineState.PAST
    index == activeIndex -> LyricLineState.ACTIVE
    else -> LyricLineState.UPCOMING
}

/**
 * Seek target for tapping a lyric line. Plain (unsynced) lyrics carry synthetic
 * timestamps that can run past the song, so clamp to the duration when known;
 * with duration <= 0 keep the raw non-negative millisecond value.
 */
internal fun lyricSeekTargetMs(timeSeconds: Float, durationMs: Long): Long {
    val raw = (timeSeconds * 1000f).toLong().coerceAtLeast(0L)
    return if (durationMs > 0L) raw.coerceAtMost(durationMs) else raw
}
