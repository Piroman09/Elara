package com.piroman.elara.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.piroman.elara.data.download.DownloadManager
import com.piroman.elara.data.download.DownloadProgressFormat
import com.piroman.elara.data.model.Track
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.data.DownloadActionKind
import com.piroman.elara.ui.data.ElaraDerivations
import com.piroman.elara.ui.theme.ElaraTheme

/**
 * Screen-owned state for the single track actions sheet. Pass `show(...)` from
 * any row's trailing `+` / More button or long press; [ElaraTrackActionsHost]
 * renders the sheet when [visibleTrack] is non-null.
 */
@Stable
class TrackActionsController {
    var visibleTrack: Track? by mutableStateOf<Track?>(null)
        private set
    var removeLabel: String? by mutableStateOf<String?>(null)
        private set
    var onRemove: (() -> Unit)? by mutableStateOf<(() -> Unit)?>(null)
        private set

    fun show(track: Track, removeLabel: String? = null, onRemove: (() -> Unit)? = null) {
        visibleTrack = track
        this.removeLabel = removeLabel
        this.onRemove = onRemove
    }

    fun dismiss() {
        visibleTrack = null
        removeLabel = null
        onRemove = null
    }
}

@Composable
fun rememberTrackActionsController(): TrackActionsController =
    remember { TrackActionsController() }

/**
 * Renders the Track actions sheet for [controller] plus the existing
 * Add-to-playlist dialog. All mutations go through [MainViewModel].
 */
@Composable
fun ElaraTrackActionsHost(
    controller: TrackActionsController,
    viewModel: MainViewModel,
    onOpenArtist: (String, Track) -> Unit,
    onOpenAlbum: (String, String) -> Unit
) {
    val likedTracks by viewModel.likedTracks.collectAsState()
    val downloadStates by viewModel.downloadStates.collectAsState()
    val downloadedTracks by viewModel.downloadedTracks.collectAsState()
    val context = LocalContext.current
    var addToPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    val track = controller.visibleTrack

    if (track != null) {
        val colors = ElaraTheme.colors
        val isLiked = likedTracks.any { it.id == track.id }
        val downloadState = downloadStates[track.id] ?: if (
            downloadedTracks.any { it.track.id == track.id }
        ) {
            DownloadManager.State.Done
        } else {
            null
        }
        val downloadUi = ElaraDerivations.downloadActionUi(downloadState)
        val artist = ElaraDerivations.normalizeArtistName(track.artist)
        val hasArtist = !track.artist.orEmpty().trim().isEmpty()
        val album = track.album.orEmpty().trim()

        ElaraSheet(onDismissRequest = { controller.dismiss() }) {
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
                        text = track.title,
                        style = ElaraTheme.type.rowTitle,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist,
                        style = ElaraTheme.type.rowSubtitle,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            ElaraSheetAction(
                icon = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                label = if (isLiked) "Unlike" else "Like",
                onClick = {
                    controller.dismiss()
                    viewModel.toggleLikeTrack(track)
                }
            )

            ElaraSheetAction(
                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                label = "Add to playlist",
                onClick = {
                    val selected = track
                    controller.dismiss()
                    addToPlaylistTrack = selected
                }
            )

            ElaraSheetAction(
                icon = Icons.AutoMirrored.Filled.QueueMusic,
                label = "Add to queue",
                onClick = {
                    controller.dismiss()
                    // addToQueue reports true when playback had to start right away.
                    val startedPlaying = viewModel.addToQueue(track)
                    Toast.makeText(
                        context,
                        if (startedPlaying) "Playing now" else "Added to queue",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )

            ElaraSheetAction(
                icon = Icons.Default.PlayArrow,
                label = "Play next",
                onClick = {
                    controller.dismiss()
                    viewModel.playNextInQueue(track)
                }
            )

            when (downloadUi.kind) {
                DownloadActionKind.DOWNLOAD, DownloadActionKind.RETRY -> {
                    ElaraSheetAction(
                        icon = Icons.Default.Download,
                        label = downloadUi.label,
                        tint = if (downloadUi.kind == DownloadActionKind.RETRY) {
                            colors.error
                        } else {
                            colors.textPrimary
                        },
                        onClick = {
                            controller.dismiss()
                            viewModel.downloadTrack(track)
                        }
                    )
                }

                DownloadActionKind.REMOVE -> {
                    ElaraSheetAction(
                        icon = Icons.Default.DownloadDone,
                        label = downloadUi.label,
                        onClick = {
                            controller.dismiss()
                            viewModel.deleteDownload(track.id)
                        }
                    )
                }

                DownloadActionKind.DOWNLOADING -> {
                    val percent = (downloadState as? DownloadManager.State.Downloading)
                        ?.let { DownloadProgressFormat.label(it.progress) }
                    ElaraSheetAction(
                        icon = Icons.Default.Download,
                        label = "Downloading",
                        enabled = false,
                        trailing = if (percent != null) {
                            {
                                Text(
                                    text = percent,
                                    style = ElaraTheme.type.action,
                                    color = colors.textSecondary
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {}
                    )
                }
            }

            ElaraSheetAction(
                icon = ElaraIcons.Artists,
                label = "Go to artist",
                enabled = hasArtist,
                onClick = {
                    controller.dismiss()
                    onOpenArtist(artist, track)
                }
            )

            if (album.isNotEmpty()) {
                ElaraSheetAction(
                    icon = ElaraIcons.Albums,
                    label = "Go to album",
                    onClick = {
                        controller.dismiss()
                        onOpenAlbum(artist, album)
                    }
                )
            }

            ElaraSheetAction(
                icon = Icons.Default.Share,
                label = "Share",
                onClick = {
                    controller.dismiss()
                    viewModel.shareTrack(track)
                }
            )

            val removeCallback = controller.onRemove
            if (removeCallback != null) {
                ElaraSheetAction(
                    icon = Icons.Default.Close,
                    label = controller.removeLabel ?: "Remove",
                    tint = colors.error,
                    onClick = {
                        controller.dismiss()
                        removeCallback()
                    }
                )
            }
        }
    }

    val pendingAdd = addToPlaylistTrack
    if (pendingAdd != null) {
        AddToPlaylistDialog(
            viewModel = viewModel,
            track = pendingAdd,
            onDismiss = { addToPlaylistTrack = null }
        )
    }
}
