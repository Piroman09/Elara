package com.piroman.elara.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.piroman.elara.data.download.DownloadManager
import com.piroman.elara.data.model.Track
import com.piroman.elara.data.playlist.Playlist
import com.piroman.elara.data.playlist.PlaylistOrdering
import com.piroman.elara.data.playlist.PlaylistSort
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraCompactHeader
import com.piroman.elara.ui.components.ElaraDialog
import com.piroman.elara.ui.components.ElaraDivider
import com.piroman.elara.ui.components.ElaraIcons
import com.piroman.elara.ui.components.ElaraSearchField
import com.piroman.elara.ui.components.ElaraSheet
import com.piroman.elara.ui.components.ElaraSheetAction
import com.piroman.elara.ui.components.ElaraTrackActionsHost
import com.piroman.elara.ui.components.ElaraTrackRow
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.components.TextInputDialog
import com.piroman.elara.ui.components.TrackArtwork
import com.piroman.elara.ui.components.rememberTrackActionsController
import com.piroman.elara.ui.theme.ElaraTheme
import com.piroman.elara.ui.theme.Motion
import kotlin.math.roundToInt

/** Fixed geometry of a reorder row; drag distance is divided by the 60 dp pitch. */
private val ReorderRowHeight = 56.dp
private val ReorderRowSpacing = 4.dp

/** Below this many songs a search box is more clutter than help. */
private const val SEARCH_MIN_TRACKS = 8

/**
 * Playlist detail for user playlists and the "liked" pinned special, using the
 * spec §5.6 Song-list layout: compact header with Edit/Done pill, optional
 * inline search (>=8 tracks or non-empty query), 60 dp Elara rows, and the Edit
 * sheet with Sort, Save this order, Reorder, Download all, Rename and Delete.
 *
 * Three orderings stay distinct: stored order ([Playlist.tracks]), displayed
 * order (filter + sort via [PlaylistOrdering]), and drag order (only valid
 * while the display matches the stored order, hence the query/sort gate).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlaylistDetailScreen(
    viewModel: MainViewModel,
    playlistId: String,
    onBack: () -> Unit,
    onOpenArtist: (String, Track) -> Unit,
    onOpenAlbum: (String, String) -> Unit
) {
    val colors = ElaraTheme.colors
    val playlists by viewModel.playlists.collectAsState()
    val likedTracks by viewModel.likedTracks.collectAsState()

    val isSpecial = playlistId == "liked"
    val playlist: Playlist? = when (playlistId) {
        "liked" -> Playlist(id = "liked", name = "Liked Songs", tracks = likedTracks)
        else -> playlists.firstOrNull { it.id == playlistId }
    }

    var showEditSheet by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(PlaylistSort.CUSTOM) }
    var reorderMode by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val controller = rememberTrackActionsController()
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    val storedTracks = playlist?.tracks.orEmpty()
    val displayed = remember(storedTracks, sort, query) {
        PlaylistOrdering.apply(PlaylistOrdering.filter(storedTracks, query), sort)
    }
    val displayedKeyed = remember(displayed) {
        LazyKeys.withOccurrence(displayed) { it.id }
    }
    val canReorder = !isSpecial && query.isBlank() && sort == PlaylistSort.CUSTOM
    val showSearch = storedTracks.size >= SEARCH_MIN_TRACKS || query.isNotEmpty()

    // Sorting or filtering invalidates drag indices, so leave reorder mode.
    LaunchedEffect(canReorder) {
        if (!canReorder) reorderMode = false
    }

    var dragIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    val stepPx = with(LocalDensity.current) { (ReorderRowHeight + ReorderRowSpacing).toPx() }

    if (playlist == null) {
        // Deleted while open — leave the screen.
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val showTrackActions: (Track) -> Unit = { track ->
        if (isSpecial) {
            controller.show(
                track = track,
                removeLabel = "Remove from Liked Songs",
                onRemove = { viewModel.toggleLikeTrack(track) }
            )
        } else {
            controller.show(
                track = track,
                removeLabel = "Remove from playlist",
                onRemove = { viewModel.removeTrackFromPlaylist(playlist.id, track.id) }
            )
        }
    }

    val emptyText = when {
        query.isNotBlank() -> "No songs in this playlist match \"$query\"."
        isSpecial -> "Songs you like will appear here — tap the heart on any song."
        else -> "No songs yet — use the add-to-playlist button on any song."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .testTag("playlist_detail")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ElaraCompactHeader(
                title = playlist.name,
                onBack = onBack,
                right = {
                    SongListHeaderPill(
                        text = if (reorderMode) "Done" else "Edit",
                        onClick = {
                            if (reorderMode) reorderMode = false else showEditSheet = true
                        }
                    )
                }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("playlist_detail_list"),
                contentPadding = PaddingValues(bottom = bottomPadding),
                verticalArrangement = if (reorderMode) {
                    Arrangement.spacedBy(ReorderRowSpacing)
                } else {
                    Arrangement.Top
                }
            ) {
                if (showSearch) {
                    item(key = "search") {
                        Column {
                            ElaraSearchField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = "Find in this playlist",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                height = 44.dp,
                                imeSearch = false,
                                onSearch = { focusManager.clearFocus() }
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }

                if (reorderMode) {
                    item(key = "reorder-caption") {
                        Text(
                            text = "Drag the handle on the right to change the order.",
                            style = ElaraTheme.type.rowSubtitle,
                            color = colors.textSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 8.dp)
                        )
                    }
                }

                if (displayed.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = emptyText,
                            style = ElaraTheme.type.body,
                            color = colors.textSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp)
                        )
                    }
                } else if (reorderMode) {
                    itemsIndexed(
                        items = displayedKeyed,
                        key = { _, item -> item.second },
                        contentType = { _, _ -> "reorder" }
                    ) { index, item ->
                        val track = item.first
                        val isDragging = dragIndex == index
                        ReorderTrackRow(
                            track = track,
                            isDragging = isDragging,
                            onDragStart = {
                                dragIndex = index
                                dragOffsetY = 0f
                            },
                            onDragBy = { dragOffsetY += it },
                            onDragFinish = {
                                val from = dragIndex
                                if (from != null && stepPx > 0f) {
                                    val shift = (dragOffsetY / stepPx).roundToInt()
                                    val to = (from + shift).coerceIn(0, displayed.lastIndex)
                                    if (to != from) {
                                        viewModel.moveTrackInPlaylist(playlist.id, from, to)
                                    }
                                }
                                dragIndex = null
                                dragOffsetY = 0f
                            },
                            modifier = Modifier
                                .animateItem(
                                    placementSpec = tween(
                                        Motion.Standard,
                                        easing = Motion.StandardEasing
                                    )
                                )
                                .zIndex(if (isDragging) 1f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) dragOffsetY else 0f
                                    alpha = if (isDragging) 0.92f else 1f
                                }
                        )
                    }
                } else {
                    items(
                        items = displayedKeyed,
                        key = { it.second },
                        contentType = { "track" }
                    ) { (track, _) ->
                        ElaraTrackRow(
                            track = track,
                            onClick = { viewModel.playTrack(track, displayed) },
                            onMore = { showTrackActions(track) },
                            subtitle = track.artist.orEmpty(),
                            onSubtitleClick = if (!track.artist.orEmpty().isBlank()) {
                                { onOpenArtist(track.artist, track) }
                            } else {
                                null
                            },
                            downloadStates = viewModel.downloadStates,
                            onLongClick = { showTrackActions(track) }
                        )
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        PlaylistEditSheet(
            viewModel = viewModel,
            storedTracks = storedTracks,
            isSpecial = isSpecial,
            sort = sort,
            canReorder = canReorder,
            onSelectSort = { sort = it },
            onSaveOrder = {
                viewModel.savePlaylistOrder(
                    playlist.id,
                    PlaylistOrdering.apply(storedTracks, sort)
                )
                showEditSheet = false
            },
            onReorder = {
                showEditSheet = false
                query = ""
                reorderMode = true
            },
            onRename = {
                showEditSheet = false
                showRename = true
            },
            onDelete = {
                showEditSheet = false
                showDeleteConfirm = true
            },
            onDismiss = { showEditSheet = false }
        )
    }

    if (showRename && !isSpecial) {
        TextInputDialog(
            title = "Rename playlist",
            initialText = playlist.name,
            confirmLabel = "Rename",
            onConfirm = { name ->
                viewModel.renamePlaylist(playlist.id, name)
                showRename = false
            },
            onDismiss = { showRename = false }
        )
    }

    if (showDeleteConfirm && !isSpecial) {
        ElaraDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = "Delete playlist?",
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deletePlaylist(playlist.id)
                onBack()
            },
            dismissLabel = "Cancel",
            destructive = true
        ) {
            Text(
                text = "\"${playlist.name}\" and its ${playlist.tracks.size} songs will be removed. Your downloaded files are not deleted.",
                style = ElaraTheme.type.body,
                color = colors.textSecondary
            )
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
 * Context-specific Edit sheet. Download state is collected only here while the
 * sheet is visible so the playlist rows never recompose on progress ticks.
 */
@Composable
private fun PlaylistEditSheet(
    viewModel: MainViewModel,
    storedTracks: List<Track>,
    isSpecial: Boolean,
    sort: PlaylistSort,
    canReorder: Boolean,
    onSelectSort: (PlaylistSort) -> Unit,
    onSaveOrder: () -> Unit,
    onReorder: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ElaraTheme.colors
    val context = LocalContext.current
    val downloadStates by viewModel.downloadStates.collectAsState()
    val downloadedEntries by viewModel.downloadedTracks.collectAsState()

    val downloadedIds = remember(downloadedEntries) {
        downloadedEntries.mapTo(HashSet()) { it.track.id }
    }
    val hasUndownloaded = remember(storedTracks, downloadedIds) {
        storedTracks.any { it.id !in downloadedIds }
    }
    val downloadingAny = remember(storedTracks, downloadStates) {
        storedTracks.any { downloadStates[it.id] is DownloadManager.State.Downloading }
    }

    ElaraSheet(onDismissRequest = onDismiss, title = "Edit") {
        PlaylistSort.entries.forEach { option ->
            val selected = option == sort
            ElaraSheetAction(
                icon = Icons.AutoMirrored.Filled.Sort,
                label = option.label,
                onClick = { onSelectSort(option) },
                trailing = if (selected) {
                    {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    null
                }
            )
        }

        if (!isSpecial || hasUndownloaded) {
            ElaraDivider(startInset = 20.dp, endInset = 20.dp)
        }

        if (!isSpecial && sort != PlaylistSort.CUSTOM) {
            ElaraSheetAction(
                icon = Icons.Default.Check,
                label = "Save this order",
                tint = colors.accent,
                onClick = onSaveOrder
            )
        }

        if (!isSpecial) {
            ElaraSheetAction(
                icon = ElaraIcons.DragHandle,
                label = "Reorder",
                enabled = canReorder,
                onClick = onReorder
            )
            if (!canReorder) {
                Text(
                    text = "Clear the search and choose Custom order to reorder.",
                    style = ElaraTheme.type.rowSubtitle,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 8.dp)
                )
            }
        }

        if (hasUndownloaded) {
            ElaraSheetAction(
                icon = ElaraIcons.Download,
                label = if (downloadingAny) "Downloading…" else "Download all",
                enabled = !downloadingAny,
                onClick = {
                    if (!viewModel.downloadPlaylistTracks(storedTracks)) {
                        Toast.makeText(
                            context,
                            "Data Saver is on — turn it off to download a whole playlist",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }

        if (!isSpecial) {
            ElaraDivider(startInset = 20.dp, endInset = 20.dp)
            ElaraSheetAction(
                icon = Icons.Default.Edit,
                label = "Rename",
                onClick = onRename
            )
            ElaraSheetAction(
                icon = Icons.Default.Delete,
                label = "Delete playlist",
                tint = colors.error,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun ReorderTrackRow(
    track: Track,
    isDragging: Boolean,
    onDragStart: () -> Unit,
    onDragBy: (Float) -> Unit,
    onDragFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ElaraTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(ReorderRowHeight)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isDragging) colors.chrome else Color.Transparent)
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = ElaraTheme.type.rowTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist.orEmpty(),
                style = ElaraTheme.type.rowSubtitle,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // The gesture lives on the handle so the list still scrolls elsewhere.
        Box(
            modifier = Modifier
                .size(48.dp)
                .pointerInput(track.id) {
                    detectDragGestures(
                        onDragStart = { onDragStart() },
                        onDrag = { change, amount ->
                            change.consume()
                            onDragBy(amount.y)
                        },
                        onDragEnd = { onDragFinish() },
                        onDragCancel = { onDragFinish() }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = ElaraIcons.DragHandle,
                contentDescription = "Reorder ${track.title}",
                tint = colors.accent
            )
        }
    }
}
