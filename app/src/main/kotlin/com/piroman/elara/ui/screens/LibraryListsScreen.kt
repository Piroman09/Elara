package com.piroman.elara.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.piroman.elara.data.download.DownloadSizeFormat
import com.piroman.elara.data.model.Track
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraCompactHeader
import com.piroman.elara.ui.components.ElaraDivider
import com.piroman.elara.ui.components.ElaraIcons
import com.piroman.elara.ui.components.ElaraPlaylistCover
import com.piroman.elara.ui.components.ElaraTrackActionsHost
import com.piroman.elara.ui.components.ElaraTrackRow
import com.piroman.elara.ui.components.ImportSpotifyDialog
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.components.TextInputDialog
import com.piroman.elara.ui.components.TrackArtwork
import com.piroman.elara.ui.components.rememberTrackActionsController
import com.piroman.elara.ui.data.ElaraDerivations
import com.piroman.elara.ui.data.LibraryData
import com.piroman.elara.ui.theme.ElaraTheme

@Composable
private fun LibraryListRow(
    leading: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ElaraTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 20.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Spacer(modifier = Modifier.width(14.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp)
        ) {
            Text(
                text = title,
                style = ElaraTheme.type.rowTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = ElaraTheme.type.rowSubtitle,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HeaderTextAction(
    text: String,
    onClick: () -> Unit
) {
    val colors = ElaraTheme.colors
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = ElaraTheme.type.action,
            color = colors.accent,
            maxLines = 1
        )
    }
}

@Composable
private fun LikedSongsCover() {
    val colors = ElaraTheme.colors
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.linearGradient(listOf(colors.accent, Color(0xFFA78BFA)))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Favorite,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun DownloadsCover() {
    val colors = ElaraTheme.colors
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.pillFill),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = ElaraIcons.Download,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun EmptyLibraryCopy(text: String) {
    Text(
        text = text,
        style = ElaraTheme.type.rowSubtitle,
        color = ElaraTheme.colors.textSecondary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    )
}

@Composable
internal fun rememberLibraryData(viewModel: MainViewModel): LibraryData {
    val likedTracks by viewModel.likedTracks.collectAsState()
    val downloadedTracks by viewModel.downloadedTracks.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    return remember(likedTracks, downloadedTracks, playlists) {
        ElaraDerivations.libraryData(likedTracks, downloadedTracks, playlists)
    }
}

/**
 * Library → Playlists: pinned Liked Songs and Downloads rows followed by user
 * playlists in existing order, with the existing New/Import dialogs.
 */
@Composable
fun LibraryPlaylistsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenDownloads: () -> Unit
) {
    val colors = ElaraTheme.colors
    val likedTracks by viewModel.likedTracks.collectAsState()
    val downloadedTracks by viewModel.downloadedTracks.collectAsState()
    val downloadedBytes by viewModel.downloadedBytes.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    var showNewDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    val keyedPlaylists = remember(playlists) {
        LazyKeys.withOccurrence(playlists) { it.id }
    }
    val downloadsSubtitle = remember(downloadedTracks.size, downloadedBytes) {
        val base = "${downloadedTracks.size} downloaded"
        val bytes = downloadedBytes
        if (bytes == null) base else "$base · ${DownloadSizeFormat.format(bytes)}"
    }
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ElaraCompactHeader(
                title = "Playlists",
                onBack = onBack,
                right = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HeaderTextAction(text = "Import", onClick = { showImportDialog = true })
                        HeaderTextAction(text = "New", onClick = { showNewDialog = true })
                    }
                }
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("library_playlists"),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                item(key = "liked") {
                    Column {
                        LibraryListRow(
                            leading = { LikedSongsCover() },
                            title = "Liked Songs",
                            subtitle = "${likedTracks.size} songs",
                            onClick = { onOpenPlaylist("liked") }
                        )
                        ElaraDivider(startInset = 78.dp, endInset = 20.dp)
                    }
                }
                item(key = "downloads") {
                    Column {
                        LibraryListRow(
                            leading = { DownloadsCover() },
                            title = "Downloads",
                            subtitle = downloadsSubtitle,
                            onClick = onOpenDownloads
                        )
                        ElaraDivider(startInset = 78.dp, endInset = 20.dp)
                    }
                }
                if (keyedPlaylists.isEmpty()) {
                    item(key = "empty") {
                        EmptyLibraryCopy(
                            "No playlists yet. Tap New to create one or Import to bring one from Spotify."
                        )
                    }
                } else {
                    items(keyedPlaylists, key = { it.second }) { (playlist, _) ->
                        Column {
                            LibraryListRow(
                                leading = {
                                    ElaraPlaylistCover(
                                        name = playlist.name,
                                        seed = playlist.id,
                                        size = 46.dp,
                                        cornerRadius = 8.dp,
                                        modifier = Modifier.size(46.dp)
                                    )
                                },
                                title = playlist.name,
                                subtitle = "${playlist.tracks.size} songs",
                                onClick = { onOpenPlaylist(playlist.id) }
                            )
                            ElaraDivider(startInset = 78.dp, endInset = 20.dp)
                        }
                    }
                }
            }
        }
    }

    if (showNewDialog) {
        TextInputDialog(
            title = "New playlist",
            confirmLabel = "Create",
            onConfirm = { name ->
                viewModel.createPlaylist(name)
                showNewDialog = false
            },
            onDismiss = { showNewDialog = false }
        )
    }

    if (showImportDialog) {
        ImportSpotifyDialog(
            viewModel = viewModel,
            onSuccess = { playlist ->
                showImportDialog = false
                onOpenPlaylist(playlist.id)
            },
            onDismiss = { showImportDialog = false }
        )
    }
}

/** Library → Artists: alphabetical artist rows derived from the library pool. */
@Composable
fun LibraryArtistsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenArtist: (String, Track) -> Unit
) {
    val colors = ElaraTheme.colors
    val data = rememberLibraryData(viewModel)
    val artists = data.artists
    val keyedArtists = remember(artists) {
        LazyKeys.withOccurrence(artists) { it.name.lowercase() }
    }
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ElaraCompactHeader(title = "Artists", onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("library_artists"),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                if (keyedArtists.isEmpty()) {
                    item(key = "empty") {
                        EmptyLibraryCopy(
                            "No artists yet. Songs you like, download, or add to playlists appear here."
                        )
                    }
                } else {
                    items(keyedArtists, key = { it.second }) { (artist, _) ->
                        Column {
                            LibraryListRow(
                                leading = {
                                    TrackArtwork(
                                        url = artist.tracks.firstOrNull()?.albumArt,
                                        size = 46.dp,
                                        cornerRadius = 8.dp,
                                        contentDescription = null
                                    )
                                },
                                title = artist.name,
                                subtitle = "${artist.tracks.size} songs",
                                onClick = {
                                    artist.tracks.firstOrNull()?.let { onOpenArtist(artist.name, it) }
                                }
                            )
                            ElaraDivider(startInset = 78.dp, endInset = 20.dp)
                        }
                    }
                }
            }
        }
    }
}

/** Library → Albums: alphabetical album rows using the first track's artwork. */
@Composable
fun LibraryAlbumsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenAlbum: (artist: String, album: String, seedId: String) -> Unit
) {
    val colors = ElaraTheme.colors
    val data = rememberLibraryData(viewModel)
    val albums = data.albums
    val keyedAlbums = remember(albums) {
        LazyKeys.withOccurrence(albums) { "${it.artist.lowercase()}|${it.title.lowercase()}" }
    }
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ElaraCompactHeader(title = "Albums", onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("library_albums"),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                if (keyedAlbums.isEmpty()) {
                    item(key = "empty") {
                        EmptyLibraryCopy(
                            "No albums yet. Songs you like, download, or add to playlists appear here."
                        )
                    }
                } else {
                    items(keyedAlbums, key = { it.second }) { (album, _) ->
                        Column {
                            LibraryListRow(
                                leading = {
                                    TrackArtwork(
                                        url = album.tracks.firstOrNull()?.albumArt,
                                        size = 46.dp,
                                        cornerRadius = 8.dp,
                                        contentDescription = null
                                    )
                                },
                                title = album.title,
                                subtitle = "${album.artist} · ${album.tracks.size} songs",
                                onClick = {
                                    onOpenAlbum(
                                        album.artist,
                                        album.title,
                                        album.tracks.firstOrNull()?.id.orEmpty()
                                    )
                                }
                            )
                            ElaraDivider(startInset = 78.dp, endInset = 20.dp)
                        }
                    }
                }
            }
        }
    }
}

/** Library → Songs: the full library pool in the shared Song-list row style. */
@Composable
fun LibrarySongsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenArtist: (String, Track) -> Unit,
    onOpenAlbum: (String, String) -> Unit
) {
    val colors = ElaraTheme.colors
    val data = rememberLibraryData(viewModel)
    val tracks = data.songs
    val controller = rememberTrackActionsController()
    val keyedTracks = remember(tracks) {
        LazyKeys.withOccurrence(tracks) { it.id }
    }
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ElaraCompactHeader(title = "Songs", onBack = onBack)
            if (tracks.isEmpty()) {
                EmptyLibraryCopy("Songs you like, download, or add to playlists appear here.")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("library_songs"),
                    contentPadding = PaddingValues(bottom = bottomPadding)
                ) {
                    items(keyedTracks, key = { it.second }) { (track, _) ->
                        ElaraTrackRow(
                            track = track,
                            onClick = { viewModel.playTrack(track, tracks) },
                            onMore = { controller.show(track) },
                            subtitle = track.artist,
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
        }
    }

    ElaraTrackActionsHost(
        controller = controller,
        viewModel = viewModel,
        onOpenArtist = onOpenArtist,
        onOpenAlbum = onOpenAlbum
    )
}
