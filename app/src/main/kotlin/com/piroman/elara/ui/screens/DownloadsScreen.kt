package com.piroman.elara.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.data.download.DownloadProgressFormat
import com.piroman.elara.data.download.DownloadSizeFormat
import com.piroman.elara.data.download.activeDownloads
import com.piroman.elara.data.model.SongCountFormat
import com.piroman.elara.data.model.Track
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraCompactHeader
import com.piroman.elara.ui.components.ElaraDivider
import com.piroman.elara.ui.components.ElaraTrackActionsHost
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.components.PlayShuffleRow
import com.piroman.elara.ui.components.ThinProgressBar
import com.piroman.elara.ui.components.TrackArtwork
import com.piroman.elara.ui.components.rememberTrackActionsController
import com.piroman.elara.ui.theme.ElaraTheme

/**
 * Everything saved for offline listening: how many songs, how much space they
 * take, and the list itself.
 *
 * The screen deliberately does not reuse `PlaylistDetailScreen`: a downloaded
 * collection has no meaningful "Download all", search, sort or reorder, and a
 * playlist does not carry a byte total. Rows keep the direct delete affordance
 * beside the shared More action; both the overflow action and long-press open
 * the Track actions sheet.
 */

// The model carries no storage quota, so the usage bar fills across this
// nominal 1 GiB reference purely as a display gauge.
private const val USAGE_BAR_REFERENCE_BYTES = 1L shl 30

@Composable
fun DownloadsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenArtist: (String, Track) -> Unit,
    onOpenAlbum: (String, String) -> Unit
) {
    val colors = ElaraTheme.colors
    val entries by viewModel.downloadedTracks.collectAsState()
    val totalBytes by viewModel.downloadedBytes.collectAsState()
    val downloadStates by viewModel.downloadStates.collectAsState()

    val tracks = remember(entries) { entries.map { it.track } }
    val active = remember(downloadStates) { activeDownloads(downloadStates) }
    val actions = rememberTrackActionsController()
    // Identity plus occurrence, never the bare id or the index — a lazy list
    // crashes outright on duplicate keys. Same rule as every other list.
    val keyed = remember(tracks) { LazyKeys.withOccurrence(tracks) { it.id } }
    val activeKeyed = remember(active) { LazyKeys.withOccurrence(active) { it.track.id } }
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ElaraCompactHeader(
                title = "Downloads",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                if (active.isNotEmpty()) {
                    item(key = "downloading-header") {
                        Text(
                            text = "Downloading",
                            style = ElaraTheme.type.sectionTitle,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(
                                start = 20.dp,
                                end = 20.dp,
                                bottom = 10.dp
                            )
                        )
                    }
                    items(
                        items = activeKeyed,
                        key = { it.second },
                        contentType = { "downloading" }
                    ) { item ->
                        DownloadingRow(
                            track = item.first.track,
                            progress = item.first.progress
                        )
                    }
                    item(key = "downloading-gap") {
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                item(key = "summary") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.chrome)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Downloads",
                            style = ElaraTheme.type.miniTitle,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = summaryLabel(tracks.size, totalBytes),
                            style = ElaraTheme.type.rowSubtitle,
                            color = colors.textSecondary
                        )
                        totalBytes?.let { bytes ->
                            Spacer(modifier = Modifier.height(12.dp))
                            val fraction =
                                (bytes.toFloat() / USAGE_BAR_REFERENCE_BYTES).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(colors.pillFill)
                                    .semantics {
                                        progressBarRangeInfo = ProgressBarRangeInfo(
                                            current = fraction,
                                            range = 0f..1f
                                        )
                                    }
                            ) {
                                if (fraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(colors.accent)
                                    )
                                }
                            }
                        }
                    }
                }

                if (tracks.isEmpty() && active.isEmpty()) {
                    item(key = "empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 36.dp, end = 36.dp, top = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Filled.DownloadDone,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Nothing saved offline yet",
                                style = ElaraTheme.type.body.copy(
                                    fontSize = 17.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Open the menu on any song and choose Download " +
                                    "to keep it available without a connection.",
                                style = ElaraTheme.type.rowSubtitle,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else if (tracks.isNotEmpty()) {
                    item(key = "actions") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            PlayShuffleRow(
                                onPlay = { viewModel.playTrack(tracks.first(), tracks) },
                                onShuffle = { viewModel.playTrack(tracks.random(), tracks) }
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    items(
                        items = keyed,
                        key = { it.second },
                        contentType = { "download" }
                    ) { item ->
                        val track = item.first
                        DownloadRow(
                            track = track,
                            onClick = { viewModel.playTrack(track, tracks) },
                            onLongClick = { actions.show(track) },
                            onMore = { actions.show(track) },
                            onDelete = { viewModel.deleteDownload(track.id) },
                            onArtistClick = { onOpenArtist(track.artist, track) }
                        )
                    }
                }
            }
        }
    }

    ElaraTrackActionsHost(
        controller = actions,
        viewModel = viewModel,
        onOpenArtist = onOpenArtist,
        onOpenAlbum = onOpenAlbum
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DownloadRow(
    track: Track,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMore: () -> Unit,
    onDelete: () -> Unit,
    onArtistClick: () -> Unit
) {
    val colors = ElaraTheme.colors
    val artist = track.artist.orEmpty()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtwork(
                url = track.albumArt,
                size = 46.dp,
                cornerRadius = 8.dp,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 7.dp)
            ) {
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
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (artist.isNotBlank()) {
                        Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(role = Role.Button, onClick = onArtistClick)
                    } else {
                        Modifier
                    }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onMore),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "More options",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove download",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        ElaraDivider(startInset = 78.dp, endInset = 20.dp)
    }
}

@Composable
private fun DownloadingRow(track: Track, progress: Float) {
    val colors = ElaraTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = track.title,
                style = ElaraTheme.type.rowTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            DownloadProgressFormat.label(progress)?.let { label ->
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    style = ElaraTheme.type.progressLabel.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    color = colors.accent,
                    maxLines = 1
                )
            }
        }
        Text(
            text = track.artist.orEmpty(),
            style = ElaraTheme.type.rowSubtitle,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(8.dp))
        ThinProgressBar(
            fraction = DownloadProgressFormat.fraction(progress),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            trackColor = colors.pillFill,
            fillColor = colors.accent
        )
    }
}

/**
 * `"130 songs · 520.0 MB"`, or just `"130 songs"` while the size is still being
 * summed on a background thread.
 *
 * The size is **omitted rather than shown as `0 B`** in that window: the entry
 * list loads synchronously from the index but the byte total does not, so the
 * alternative is a header that briefly claims the library occupies no space.
 * Singular/plural comes from [SongCountFormat] — this label used to be able to
 * print "1 songs".
 */
internal fun summaryLabel(songCount: Int, totalBytes: Long?): String {
    val songs = SongCountFormat.songs(songCount)
    return if (totalBytes == null) songs
    else "$songs · ${DownloadSizeFormat.format(totalBytes)}"
}
