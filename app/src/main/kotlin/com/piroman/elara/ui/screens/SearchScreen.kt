package com.piroman.elara.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.data.download.DownloadManager
import com.piroman.elara.data.model.Track
import com.piroman.elara.data.source.SourceSetting
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.AddToPlaylistDialog
import com.piroman.elara.ui.components.AuraRow
import com.piroman.elara.ui.components.ElaraLargeHeader
import com.piroman.elara.ui.components.ElaraSearchField
import com.piroman.elara.ui.components.ElaraSectionHeader
import com.piroman.elara.ui.components.ElaraTrackActionsHost
import com.piroman.elara.ui.components.ElaraTrackRow
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.components.TrackContextMenu
import com.piroman.elara.ui.components.rememberTrackActionsController
import com.piroman.elara.ui.theme.AuraTextSecondary
import com.piroman.elara.ui.theme.ElaraTheme

/**
 * Search (spec §5.3): header + field scroll with content, empty query shows
 * recent searches and browse categories as pill wraps, non-empty query shows
 * Elara song rows with the existing AUTO source-label suffix and actions sheet.
 */
@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    onOpenArtist: (String, Track) -> Unit,
    onOpenAlbum: (String, String) -> Unit
) {
    val colors = ElaraTheme.colors
    val query by viewModel.searchQuery.collectAsState()
    val results by viewModel.searchResults.collectAsState()
    val searchHistory by viewModel.searchHistory.collectAsState()
    val isConnecting by viewModel.isConnecting.collectAsState()
    val sourceSetting by viewModel.sourceSetting.collectAsState()
    val focusManager = LocalFocusManager.current
    val controller = rememberTrackActionsController()

    val resultsKeyed = remember(results) {
        LazyKeys.withOccurrence(results) { it.id }
    }
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .testTag("search_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item(key = "header") {
            ElaraLargeHeader(title = "Search", showDivider = false)
        }

        item(key = "field") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ElaraSearchField(
                    value = query,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = "What do you want to listen to?",
                    modifier = Modifier.weight(1f),
                    height = 46.dp,
                    onSearch = { focusManager.clearFocus() }
                )
                if (isConnecting) {
                    Spacer(modifier = Modifier.width(8.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = colors.accent,
                        strokeWidth = 2.dp
                    )
                }
            }
        }

        if (query.isEmpty()) {
            if (searchHistory.isNotEmpty()) {
                item(key = "recent-header") {
                    ElaraSectionHeader(
                        title = "Recent searches",
                        actionLabel = "Clear",
                        onAction = viewModel::clearSearchHistory
                    )
                }
                item(key = "recent-pills") {
                    TermPillFlow(
                        terms = searchHistory,
                        accentText = false,
                        onClick = { term -> viewModel.setSearchQuery(term) }
                    )
                }
                item(key = "recent-gap") {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            item(key = "browse-header") {
                ElaraSectionHeader(title = "Browse categories")
            }
            item(key = "browse-pills") {
                TermPillFlow(
                    terms = HomeCategories,
                    accentText = true,
                    onClick = { term -> viewModel.setSearchQuery(term) }
                )
            }
        } else {
            if (results.isEmpty() && !isConnecting) {
                item(key = "no-results") {
                    Text(
                        text = "No results found. Try another search.",
                        style = ElaraTheme.type.body.copy(fontSize = 17.sp, lineHeight = 24.sp),
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 80.dp)
                    )
                }
            }

            items(resultsKeyed, key = { it.second }) { (track, _) ->
                val subtitle = if (sourceSetting == SourceSetting.AUTO) {
                    "${track.artist} · ${track.source.label}"
                } else {
                    track.artist
                }
                ElaraTrackRow(
                    track = track,
                    onClick = { viewModel.playTrack(track, results) },
                    onMore = { controller.show(track) },
                    subtitle = subtitle,
                    onSubtitleClick = if (track.artist.isNotBlank()) {
                        { onOpenArtist(track.artist, track) }
                    } else {
                        null
                    },
                    downloadStates = viewModel.downloadStates
                )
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

/**
 * Legacy Aura song row still consumed by PlaylistDetailScreen and
 * BrowsePlaylistScreen until their Elara rewrites land. New screens use
 * [ElaraTrackRow].
 */
@Composable
fun SearchTrackItem(
    track: Track,
    onClick: () -> Unit,
    viewModel: MainViewModel,
    onAddToPlaylist: (() -> Unit)? = null,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    showSource: Boolean = false,
    downloadState: DownloadManager.State? = null,
    isDownloaded: Boolean = false
) {
    val menuOpen = remember { mutableStateOf(false) }
    val downloading = downloadState as? DownloadManager.State.Downloading

    AuraRow(
        title = track.title,
        subtitle = track.artist,
        extraLine = if (showSource) track.source.label else null,
        progress = downloading?.progress,
        artworkUrl = track.albumArt,
        artworkSize = 44.dp,
        artworkCornerRadius = 8.dp,
        showDivider = true,
        onClick = onClick,
        onLongClick = { menuOpen.value = true },
        trailing = {
            Box {
                IconButton(onClick = { menuOpen.value = true }) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "More options",
                        tint = AuraTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                TrackContextMenu(
                    expanded = menuOpen.value,
                    onDismiss = { menuOpen.value = false },
                    track = track,
                    viewModel = viewModel,
                    onAddToPlaylist = onAddToPlaylist,
                    onRemoveFromPlaylist = onRemoveFromPlaylist,
                    downloadState = downloadState,
                    isDownloaded = isDownloaded
                )
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
}
