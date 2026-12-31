package com.piroman.elara.widget

import com.piroman.elara.data.model.Track

/**
 * Pure display state for the home-screen widgets.
 *
 * Kept separate from the RemoteViews glue so the empty / missing-metadata
 * fallbacks can be unit-tested without an Android runtime.
 */
data class NowPlayingWidgetState(
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val trackId: String?,
    val isPlaying: Boolean,
    val hasTrack: Boolean
) {
    companion object {
        const val EMPTY_TITLE = "Elara"
        const val EMPTY_ARTIST = "Tap to start listening"
        const val UNKNOWN_TITLE = "Unknown title"
        const val UNKNOWN_ARTIST = "Unknown artist"

        fun from(track: Track?, isPlaying: Boolean): NowPlayingWidgetState {
            if (track == null) {
                return NowPlayingWidgetState(
                    title = EMPTY_TITLE,
                    artist = EMPTY_ARTIST,
                    artworkUrl = null,
                    trackId = null,
                    isPlaying = false,
                    hasTrack = false
                )
            }
            return NowPlayingWidgetState(
                title = track.title.ifBlank { UNKNOWN_TITLE },
                artist = track.artist.ifBlank { UNKNOWN_ARTIST },
                artworkUrl = track.albumArt.takeIf { it.isNotBlank() },
                trackId = track.id,
                isPlaying = isPlaying,
                hasTrack = true
            )
        }
    }
}
