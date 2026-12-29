package com.piroman.elara.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.piroman.elara.data.model.Track
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraCompactHeader
import com.piroman.elara.ui.components.ElaraTrackActionsHost
import com.piroman.elara.ui.components.ElaraTrackRow
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.components.rememberTrackActionsController
import com.piroman.elara.ui.theme.ElaraTheme

/**
 * Generic track list (recently played, artist see-all, album, library songs)
 * built on the shared compact header and 60 dp Elara row.
 */
@Composable
fun TrackListScreen(
    viewModel: MainViewModel,
    title: String,
    tracks: List<Track>,
    onBack: () -> Unit,
    onOpenArtist: (String, Track) -> Unit,
    onOpenAlbum: (String, String) -> Unit
) {
    val colors = ElaraTheme.colors
    val controller = rememberTrackActionsController()
    val keyedTracks = remember(tracks) { LazyKeys.withOccurrence(tracks) { it.id } }
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ElaraCompactHeader(title = title, onBack = onBack)
            if (tracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = bottomPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nothing here yet.",
                        style = ElaraTheme.type.body,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("track_list"),
                    contentPadding = PaddingValues(bottom = bottomPadding)
                ) {
                    items(keyedTracks, key = { it.second }) { (track, _) ->
                        ElaraTrackRow(
                            track = track,
                            onClick = { viewModel.playTrack(track, tracks) },
                            onMore = { controller.show(track) },
                            subtitle = track.artist.orEmpty(),
                            onSubtitleClick = if (!track.artist.orEmpty().isBlank()) {
                                { onOpenArtist(track.artist, track) }
                            } else {
                                null
                            },
                            downloadStates = viewModel.downloadStates
                        )
                    }
                }
            }
        }
    }

    ElaraTrackActionsHost(
        controller = controller,
        viewModel = viewModel,
        onOpenArtist = onOpenArtist,
        onOpenAlbum = onOpenAlbum
    )
}
