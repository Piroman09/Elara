package com.piroman.elara.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.AuraAmbientBackground
import com.piroman.elara.ui.components.AuraLargeTitle
import com.piroman.elara.ui.components.AuraRow
import com.piroman.elara.ui.components.ImportSpotifyDialog
import com.piroman.elara.ui.components.AuraSectionHeader
import com.piroman.elara.ui.components.TextInputDialog
import com.piroman.elara.ui.components.auraGlass
import com.piroman.elara.ui.theme.AuraAccentText
import com.piroman.elara.ui.theme.AuraAmbientCoral
import com.piroman.elara.ui.theme.AuraAmbientViolet
import com.piroman.elara.ui.theme.AuraShadow
import com.piroman.elara.ui.theme.DownloadsBrush
import com.piroman.elara.ui.theme.LikedSongsBrush
import com.piroman.elara.ui.theme.PlaylistBrush
import com.piroman.elara.ui.theme.SpotifyBrand
import com.piroman.elara.ui.theme.AuraTextSecondary

@Composable
fun LibraryScreen(
    viewModel: MainViewModel,
    onOpenPlaylist: (String) -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onOpenWrapped: () -> Unit = {}
) {
    val likedTracks by viewModel.likedTracks.collectAsState()
    val downloadedTracks by viewModel.downloadedTracks.collectAsState()
    val downloadedBytes by viewModel.downloadedBytes.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val sourceSetting by viewModel.sourceSetting.collectAsState()
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showImportSpotify by remember { mutableStateOf(false) }
    var showSourceSettings by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        AuraAmbientBackground(Modifier.matchParentSize(), intensity = 0.45f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            AuraLargeTitle(
                "Library",
                modifier = Modifier.padding(top = 12.dp),
                trailing = {
                    IconButton({ showSourceSettings = true }) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Music source settings",
                            tint = AuraTextSecondary
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Wrapped entry: sits above the lifetime stats row because its data is
            // the freshest slice of the same story — this month vs. all time.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .shadow(
                        12.dp,
                        RoundedCornerShape(20.dp),
                        ambientColor = AuraShadow,
                        spotColor = AuraShadow
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(listOf(AuraAmbientViolet, AuraAmbientCoral))
                    )
                    .clickable(onClick = onOpenWrapped)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .auraGlass(CircleShape, onArt = true),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Whatshot,
                        contentDescription = null,
                        tint = Color.White, // on artwork
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Elara Wrapped",
                        color = Color.White, // on artwork
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Your month in music",
                        color = Color.White.copy(alpha = 0.85f), // on artwork
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.8f), // on artwork
                    modifier = Modifier.size(20.dp)
                )
            }

            // The lifetime stats snapshot card that used to sit here was removed
            // by request — Wrapped (above) now carries the numbers story. The
            // lifetime totals still live on the ListeningStatsScreen route; the
            // `onOpenStats` entry point is kept so that screen can be re-wired
            // elsewhere without touching the scaffold again.
            Spacer(modifier = Modifier.height(20.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // ── Playlists header ────────────────────────────────────────
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // `bottomPadding = 0.dp` because this row's spacing
                        // already comes from the LazyColumn's `spacedBy(12.dp)`.
                        AuraSectionHeader("Playlists", bottomPadding = 0.dp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { showImportSpotify = true }) {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = null,
                                    tint = SpotifyBrand,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Import",
                                    color = SpotifyBrand,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            TextButton(onClick = { showCreatePlaylist = true }) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    tint = AuraAccentText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "New",
                                    color = AuraAccentText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // ── Pinned: Liked Songs & Downloads ─────────────────────────
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SpecialPlaylistCard(
                            icon = Icons.Default.Favorite,
                            brush = LikedSongsBrush,
                            title = "Liked Songs",
                            subtitle = "${likedTracks.size} songs",
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenPlaylist("liked") }
                        )
                        SpecialPlaylistCard(
                            icon = Icons.Default.DownloadDone,
                            brush = DownloadsBrush,
                            title = "Downloads",
                            // Exactly the label the Downloads screen prints in its own
                            // header, so the card and the screen it opens cannot disagree
                            // about how much is saved.
                            subtitle = summaryLabel(downloadedTracks.size, downloadedBytes),
                            modifier = Modifier.weight(1f),
                            onClick = onOpenDownloads
                        )
                    }
                }

                // ── User playlists ──────────────────────────────────────────
                if (playlists.isEmpty()) {
                    item {
                        Text(
                            "Create playlists to organise your music.",
                            color = AuraTextSecondary,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                        )
                    }
                } else {
                    items(
                        items = playlists,
                        key = { it.id },
                        contentType = { "playlist" }
                    ) { playlist ->
                        AuraRow(
                            title = playlist.name,
                            subtitle = "${playlist.tracks.size} songs",
                            showDivider = true,
                            trailing = {
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = AuraTextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            leading = {
                                Box(
                                    Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PlaylistBrush),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.QueueMusic,
                                        contentDescription = null,
                                        tint = Color.White, // on artwork
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            },
                            leadingSize = 52.dp,
                            onClick = { onOpenPlaylist(playlist.id) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }

    if (showCreatePlaylist) {
        TextInputDialog(
            title = "New playlist",
            onConfirm = { name ->
                viewModel.createPlaylist(name)
                showCreatePlaylist = false
            },
            onDismiss = { showCreatePlaylist = false }
        )
    }

    if (showImportSpotify) {
        ImportSpotifyDialog(
            viewModel = viewModel,
            onSuccess = { playlist ->
                showImportSpotify = false
                onOpenPlaylist(playlist.id)
            },
            onDismiss = { showImportSpotify = false }
        )
    }

    if (showSourceSettings) {
        val dataSaver by viewModel.dataSaverEnabled.collectAsState()
        com.piroman.elara.ui.components.SourceSettingsDialog(
            current = sourceSetting,
            onSelect = { viewModel.setSourceSetting(it) },
            onDismiss = { showSourceSettings = false },
            exportJson = { viewModel.exportBackupJson() },
            importJson = { viewModel.importBackupJson(it) },
            dataSaverEnabled = dataSaver,
            onDataSaverChange = { viewModel.setDataSaver(it) }
        )
    }
}

@Composable
private fun SpecialPlaylistCard(
    icon: ImageVector,
    brush: Brush,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .aspectRatio(1.05f)
            .shadow(
                12.dp,
                RoundedCornerShape(20.dp),
                ambientColor = AuraShadow,
                spotColor = AuraShadow
            )
            .clip(RoundedCornerShape(20.dp))
            .background(brush)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .auraGlass(CircleShape, onArt = true),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = Color.White, // on artwork
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            title,
            color = Color.White, // on artwork
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            subtitle,
            color = Color.White.copy(alpha = 0.7f), // on artwork
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
