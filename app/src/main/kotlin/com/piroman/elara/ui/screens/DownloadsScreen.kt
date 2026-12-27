package com.piroman.elara.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.piroman.elara.ui.components.AuraAmbientBackground
import com.piroman.elara.ui.components.AuraLargeTitle
import com.piroman.elara.ui.components.AuraProgressBar
import com.piroman.elara.ui.components.AuraRow
import com.piroman.elara.ui.components.AuraSectionHeader
import com.piroman.elara.ui.components.PlayShuffleRow
import com.piroman.elara.ui.components.TrackContextMenu
import com.piroman.elara.ui.theme.AuraAccent
import com.piroman.elara.ui.theme.AuraAccentSoft
import com.piroman.elara.ui.theme.AuraAccentText
import com.piroman.elara.ui.theme.AuraDownload
import com.piroman.elara.ui.theme.AuraError
import com.piroman.elara.ui.theme.AuraOutline
import com.piroman.elara.ui.theme.AuraSurface
import com.piroman.elara.ui.theme.AuraTextPrimary
import com.piroman.elara.ui.theme.AuraTextSecondary

/**
 * Everything saved for offline listening: how many songs, how much space they
 * take, and the list itself.
 *
 * This replaced viewing downloads as a special case of `PlaylistDetailScreen`
 * (`playlist/downloads`). That reuse looked free but was not: it gave the screen
 * a playlist header whose **"Download all" button was meaningless** — every song
 * in the list is already downloaded — plus a search box, a sort menu and a
 * reorder mode, none of which mean anything for a folder the app manages itself.
 * And it could not answer the two questions a downloads screen exists to answer,
 * because a `Playlist` carries no size and the header only ever printed a song
 * count.
 *
 * Rows are the shared [AuraRow] with the same overflow menu as everywhere else
 * (`TrackContextMenu`), plus a direct delete affordance that calls the same
 * remove-download action the menu offers.
 */

// The model carries no storage quota, so the usage bar fills across this
// nominal 1 GiB reference purely as a display gauge.
private const val USAGE_BAR_REFERENCE_BYTES = 1L shl 30

@Composable
fun DownloadsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val entries by viewModel.downloadedTracks.collectAsState()
    val totalBytes by viewModel.downloadedBytes.collectAsState()
    val downloadStates by viewModel.downloadStates.collectAsState()

    val tracks = remember(entries) { entries.map { it.track } }
    val active = remember(downloadStates) { activeDownloads(downloadStates) }
    var menuOpen by remember { mutableStateOf<Track?>(null) }
    // Identity plus occurrence, never the bare id or the index — a lazy list
    // crashes outright on duplicate keys. Same rule as every other list.
    val keyed = remember(tracks) { LazyKeys.withOccurrence(tracks) { it.id } }

    Box(modifier = Modifier.fillMaxSize()) {
        AuraAmbientBackground(Modifier.matchParentSize(), intensity = 0.45f)
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = AuraTextPrimary
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 100.dp)
            ) {
                item {
                    AuraLargeTitle(
                        "Downloads",
                        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                    )
                }

                if (active.isNotEmpty()) {
                    item(key = "downloading-header") {
                        AuraSectionHeader(text = "Downloading", bottomPadding = 10.dp)
                    }
                    items(
                        items = active,
                        key = { "downloading-${it.track.id}" },
                        contentType = { "downloading" }
                    ) { downloading ->
                        DownloadingRow(
                            track = downloading.track,
                            progress = downloading.progress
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
                            .padding(bottom = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(AuraSurface)
                            .border(1.dp, AuraOutline, RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Downloads",
                            color = AuraTextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = summaryLabel(tracks.size, totalBytes),
                            color = AuraTextSecondary,
                            fontSize = 12.sp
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
                                    .background(AuraAccentSoft)
                            ) {
                                if (fraction > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(AuraAccent)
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
                                .padding(top = 48.dp, start = 16.dp, end = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Filled.DownloadDone,
                                contentDescription = null,
                                tint = AuraDownload,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Nothing saved offline yet",
                                color = AuraTextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Open the menu on any song and choose Download " +
                                    "to keep it available without a connection.",
                                color = AuraTextSecondary,
                                textAlign = TextAlign.Center,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else if (tracks.isNotEmpty()) {
                    item(key = "actions") {
                        PlayShuffleRow(
                            onPlay = { viewModel.playTrack(tracks.first(), tracks) },
                            onShuffle = { viewModel.playTrack(tracks.random(), tracks) }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    items(
                        items = keyed,
                        key = { it.second },
                        contentType = { "download" }
                    ) { item ->
                        val track = item.first
                        AuraRow(
                            artworkUrl = track.albumArt,
                            artworkSize = 52.dp,
                            artworkCornerRadius = 10.dp,
                            title = track.title,
                            subtitle = track.artist,
                            extraLine = track.source.label,
                            showDivider = true,
                            onClick = { viewModel.playTrack(track, tracks) },
                            onLongClick = { menuOpen = track },
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box {
                                        IconButton(onClick = { menuOpen = track }) {
                                            Icon(
                                                Icons.Default.MoreVert,
                                                contentDescription = "More options",
                                                tint = AuraTextSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        TrackContextMenu(
                                            expanded = menuOpen == track,
                                            onDismiss = { menuOpen = null },
                                            track = track,
                                            viewModel = viewModel,
                                            downloadState = downloadStates[track.id],
                                            isDownloaded = true
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteDownload(track.id) }) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Remove download",
                                            tint = AuraError,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadingRow(track: Track, progress: Float) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = track.title,
                color = AuraTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            DownloadProgressFormat.label(progress)?.let { label ->
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = label,
                    color = AuraAccentText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }
        Text(
            text = track.artist,
            color = AuraTextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(8.dp))
        AuraProgressBar(
            progress = DownloadProgressFormat.fraction(progress),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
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
