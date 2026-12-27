package com.piroman.elara.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.data.download.DownloadManager
import com.piroman.elara.data.model.Track
import com.piroman.elara.data.source.SourceSetting
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.AddToPlaylistDialog
import com.piroman.elara.ui.components.AuraAmbientBackground
import com.piroman.elara.ui.components.AuraLargeTitle
import com.piroman.elara.ui.components.AuraRow
import com.piroman.elara.ui.components.AuraSearchField
import com.piroman.elara.ui.components.AuraSectionHeader
import com.piroman.elara.ui.components.CategoryGrid
import com.piroman.elara.ui.components.TrackContextMenu
import com.piroman.elara.ui.theme.AuraAccent
import com.piroman.elara.ui.theme.AuraAccentText
import com.piroman.elara.ui.theme.AuraContainer
import com.piroman.elara.ui.theme.AuraTextPrimary
import com.piroman.elara.ui.theme.AuraTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(viewModel: MainViewModel) {
    val query by viewModel.searchQuery.collectAsState()
    val results by viewModel.searchResults.collectAsState()
    val searchHistory by viewModel.searchHistory.collectAsState()
    val isConnecting by viewModel.isConnecting.collectAsState()
    val sourceSetting by viewModel.sourceSetting.collectAsState()
    val focusManager = LocalFocusManager.current
    var addPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    // Collected once for the whole list, not once per row. These used to live
    // inside SearchTrackItem, which meant every visible row held its own
    // subscription to the download state flow and re-composed on every
    // download progress tick. See SearchTrackItem for the rest of the story.
    val downloadStates by viewModel.downloadStates.collectAsState()
    val downloadedEntries by viewModel.downloadedTracks.collectAsState()
    val downloadedIds = remember(downloadedEntries) {
        downloadedEntries.mapTo(HashSet()) { it.track.id }
    }

    // Lazy keys: identity **plus an occurrence suffix**, never the bare id.
    //
    // Results are not guaranteed unique by id. With Music Source on Auto the
    // repository concatenates the JioSaavn and YouTube lists and then collapses
    // them with `MusicRepository.dedupe`, which matches on normalized
    // title+artist — *not* on id. So it can drop an entry that only differs by
    // source while leaving two entries that share an id, and a single source can
    // simply return the same song twice under two title spellings. A duplicate
    // key does not degrade gracefully, it crashes the list. See LazyKeys.
    val resultsKeyed = remember(results) { LazyKeys.withOccurrence(results) { it.id } }

    Box(modifier = Modifier.fillMaxSize()) {
        AuraAmbientBackground(Modifier.matchParentSize(), intensity = 0.45f)

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            AuraLargeTitle(
                "Search",
                modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuraSearchField(
                    value = query,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier.weight(1f),
                    placeholder = "What do you want to listen to?",
                    height = 48.dp,
                    onSearch = { focusManager.clearFocus() }
                )

                if (isConnecting) {
                    Spacer(modifier = Modifier.width(8.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = AuraAccent,
                        strokeWidth = 2.dp
                    )
                }
            }

            // ── Recent searches / browse categories (empty query) ──────
            // Shown only while the field is empty, so the chips never compete with
            // results for space. Tapping one re-runs the search by setting the query
            // — the same path typing takes, debounce included.
            if (query.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
                ) {
                    if (searchHistory.isNotEmpty()) {
                        item(key = "recent-searches-header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recent searches",
                                    color = AuraTextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(onClick = { viewModel.clearSearchHistory() }) {
                                    Text("Clear", color = AuraAccentText, fontSize = 13.sp)
                                }
                            }
                        }

                        item(key = "recent-searches") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(
                                    items = searchHistory,
                                    // Query strings are unique by construction — `recordSearch`
                                    // de-duplicates case-insensitively before storing — so the
                                    // text itself is a safe key here.
                                    key = { it },
                                    contentType = { "search-history" }
                                ) { term ->
                                    AssistChip(
                                        onClick = { viewModel.setSearchQuery(term) },
                                        shape = RoundedCornerShape(999.dp),
                                        border = null,
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = AuraContainer,
                                            labelColor = AuraTextPrimary,
                                            leadingIconContentColor = AuraTextSecondary
                                        ),
                                        label = {
                                            Text(
                                                term,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.History,
                                                null,
                                                Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item(key = "browse-categories-header") {
                        AuraSectionHeader("Browse categories", bottomPadding = 0.dp)
                    }

                    item(key = "browse-categories") {
                        CategoryGrid(
                            names = HomeCategories,
                            onOpen = { term -> viewModel.setSearchQuery(term) }
                        )
                    }
                }
            } else {
                if (results.isEmpty() && !isConnecting) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "No results found. Try another search.",
                            color = AuraTextSecondary,
                            fontSize = 14.sp
                        )
                    }
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    items(
                        items = resultsKeyed,
                        key = { it.second },
                        contentType = { "track" }
                    ) { item ->
                        val track = item.first
                        SearchTrackItem(
                            track = track,
                            onClick = { viewModel.playTrack(track, results) },
                            viewModel = viewModel,
                            onAddToPlaylist = { addPlaylistTrack = track },
                            showSource = sourceSetting == SourceSetting.AUTO,
                            downloadState = downloadStates[track.id],
                            isDownloaded = track.id in downloadedIds
                        )
                    }
                }
            }
        }
    }

    addPlaylistTrack?.let { track ->
        AddToPlaylistDialog(
            viewModel = viewModel,
            track = track,
            onDismiss = { addPlaylistTrack = null }
        )
    }
}

/**
 * A single song row, shared by Search, Playlist detail and Browse.
 *
 * [downloadState] and [isDownloaded] are passed in rather than read from the
 * ViewModel here. Each row used to call `collectAsState()` on the download map
 * and the download list, so a 40-row result set held 80 flow subscriptions and
 * every progress tick re-composed all 40 rows — and each one scanned the whole
 * download list to answer "is this one downloaded?" (O(rows × downloads)). The
 * caller now resolves both once.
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

    // Long-press is the shortcut this row was missing. The overflow button
    // stays as well: long-press alone is undiscoverable, so removing the
    // button would strand anyone who never thinks to hold a row down.
    // AuraRow wires long-press through combinedClickable(role = Role.Button).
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
