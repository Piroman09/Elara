package com.piroman.elara.ui.lyriccard

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.piroman.elara.data.model.Track
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraSheet
import com.piroman.elara.ui.components.ElaraSheetAction
import com.piroman.elara.ui.components.TrackArtwork
import com.piroman.elara.ui.theme.ElaraTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Normal Share chooser: shows the track header and lets the listener either
 * open the lyric-card composer or keep the original plain-text share.
 *
 * Lyrics are loaded only when the listener asks for a lyric card. The card is
 * seeded from the current synced line when [track] is playing, otherwise from
 * the first non-blank line. If no lyric line is available, sharing falls back
 * to the plain-text path so the action never dead-ends.
 */
@Composable
internal fun TrackShareSheet(
    viewModel: MainViewModel,
    track: Track,
    onDismissRequest: () -> Unit
) {
    var lyricRequest by remember(track.id) { mutableStateOf<LyricShareRequest?>(null) }
    var loadingLyrics by remember(track.id) { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = ElaraTheme.colors

    val request = lyricRequest
    if (request != null) {
        LyricShareSheet(
            request = request,
            onDismissRequest = { lyricRequest = null }
        )
        return
    }

    val shareAsText: () -> Unit = {
        onDismissRequest()
        viewModel.shareTrack(track)
    }

    ElaraSheet(onDismissRequest = onDismissRequest) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtwork(
                url = track.albumArt,
                size = 46.dp,
                cornerRadius = 6.dp,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = LyricCardRules.title(track),
                    style = ElaraTheme.type.rowTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = LyricCardRules.artist(track),
                    style = ElaraTheme.type.rowSubtitle,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        ElaraSheetAction(
            icon = Icons.Default.Image,
            label = if (loadingLyrics) "Loading lyrics…" else "Share lyric card",
            iconTint = colors.accent,
            enabled = !loadingLyrics,
            trailing = if (loadingLyrics) {
                {
                    CircularProgressIndicator(
                        color = colors.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                null
            },
            onClick = {
                if (!loadingLyrics) {
                    loadingLyrics = true
                    scope.launch {
                        try {
                            val lyrics = viewModel.loadLyricsForShare(track)
                            val activeIndex = if (
                                viewModel.currentTrack.value?.id == track.id
                            ) {
                                LyricCardRules.activeLineIndex(
                                    lyrics,
                                    viewModel.positionMs.value
                                )
                            } else {
                                null
                            }
                            val startIndex = LyricCardRules.initialLineIndex(
                                lyrics,
                                activeIndex
                            )
                            if (startIndex >= 0) {
                                lyricRequest = LyricShareRequest(
                                    track = track,
                                    lyrics = lyrics,
                                    lineIndex = startIndex
                                )
                            } else {
                                Toast.makeText(
                                    context,
                                    "Lyrics unavailable — sharing as text",
                                    Toast.LENGTH_SHORT
                                ).show()
                                shareAsText()
                            }
                        } catch (cancellation: CancellationException) {
                            throw cancellation
                        } catch (_: Throwable) {
                            Toast.makeText(
                                context,
                                "Lyrics unavailable — sharing as text",
                                Toast.LENGTH_SHORT
                            ).show()
                            shareAsText()
                        } finally {
                            loadingLyrics = false
                        }
                    }
                }
            }
        )

        ElaraSheetAction(
            icon = Icons.Default.TextFields,
            label = "Share as text",
            iconTint = colors.accent,
            onClick = shareAsText
        )
    }
}
