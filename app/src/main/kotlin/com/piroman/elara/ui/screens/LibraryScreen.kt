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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraCoverTile
import com.piroman.elara.ui.components.ElaraDivider
import com.piroman.elara.ui.components.ElaraIcons
import com.piroman.elara.ui.components.ElaraMenuRow
import com.piroman.elara.ui.components.ElaraSectionHeader
import com.piroman.elara.ui.components.ElaraTrackTile
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.data.ElaraDerivations
import com.piroman.elara.ui.theme.ElaraTheme

@Composable
private fun LibraryHeader(onOpenSettings: () -> Unit) {
    val colors = ElaraTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        // 28 dp top row with a 48 dp Edit touch target ending 20 dp from the
        // right edge; the target is allowed to extend past the row's height.
        Box(modifier = Modifier.fillMaxWidth().height(28.dp)) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-20).dp)
                    .requiredSize(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button, onClick = onOpenSettings)
                    .testTag("library_edit"),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = "Edit",
                    style = ElaraTheme.type.action,
                    color = colors.accent,
                    maxLines = 1
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Library",
            style = ElaraTheme.type.display,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun LibraryMenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        ElaraMenuRow(icon = icon, label = label, onClick = onClick)
        ElaraDivider(startInset = 20.dp, endInset = 20.dp)
    }
}

/**
 * Library root: Edit action opening the Settings hub, four menu rows, and the
 * Recently Added grid (downloads + likes, falling back to user playlists).
 */
@Composable
fun LibraryScreen(
    viewModel: MainViewModel,
    onOpenPlaylists: () -> Unit,
    onOpenArtists: () -> Unit,
    onOpenAlbums: () -> Unit,
    onOpenSongs: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenDownloads: () -> Unit
) {
    val colors = ElaraTheme.colors
    val likedTracks by viewModel.likedTracks.collectAsState()
    val downloadedTracks by viewModel.downloadedTracks.collectAsState()
    val playlists by viewModel.playlists.collectAsState()

    val recentlyAdded = remember(downloadedTracks, likedTracks) {
        ElaraDerivations.recentlyAddedTracks(downloadedTracks, likedTracks)
    }
    val playlistTiles = remember(playlists, recentlyAdded) {
        if (recentlyAdded.isEmpty()) playlists.asReversed() else emptyList()
    }

    // 390 dp mockup: (390 - 40 margins - 12 gap) / 2 = 169 dp tiles.
    val configuration = LocalConfiguration.current
    val tileSize = remember(configuration.screenWidthDp) {
        ((configuration.screenWidthDp - 52) / 2).dp
    }

    val recentTrackRows = remember(recentlyAdded) {
        LazyKeys.withOccurrence(recentlyAdded) { it.id }.chunked(2)
    }
    val playlistRows = remember(playlistTiles) {
        LazyKeys.withOccurrence(playlistTiles) { it.id }.chunked(2)
    }
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .testTag("library_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item(key = "header") {
            LibraryHeader(onOpenSettings = onOpenSettings)
        }

        item(key = "menu") {
            Column(modifier = Modifier.fillMaxWidth()) {
                LibraryMenuRow(ElaraIcons.Playlists, "Playlists", onOpenPlaylists)
                LibraryMenuRow(ElaraIcons.Artists, "Artists", onOpenArtists)
                LibraryMenuRow(ElaraIcons.Albums, "Albums", onOpenAlbums)
                LibraryMenuRow(ElaraIcons.Songs, "Songs", onOpenSongs)
            }
        }

        item(key = "recently-header") {
            ElaraSectionHeader(title = "Recently Added")
        }

        if (recentlyAdded.isNotEmpty()) {
            itemsIndexed(
                items = recentTrackRows,
                key = { _, row -> "recent-row-${row.first().second}" }
            ) { _, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { (track, _) ->
                        ElaraTrackTile(
                            track = track,
                            onClick = { viewModel.playTrack(track, recentlyAdded) },
                            size = tileSize
                        )
                    }
                }
            }
        } else if (playlistTiles.isNotEmpty()) {
            itemsIndexed(
                items = playlistRows,
                key = { _, row -> "playlist-row-${row.first().second}" }
            ) { _, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { (playlist, _) ->
                        ElaraCoverTile(
                            image = null,
                            title = playlist.name,
                            subtitle = "${playlist.tracks.size} songs",
                            onClick = { onOpenPlaylist(playlist.id) },
                            size = tileSize,
                            showArtwork = false
                        )
                    }
                }
            }
        } else {
            item(key = "recent-empty") {
                Text(
                    text = "Songs you like or download will show up here.",
                    style = ElaraTheme.type.rowSubtitle,
                    color = colors.textSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 4.dp, bottom = 16.dp)
                )
            }
        }
    }
}
