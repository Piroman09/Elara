package com.piroman.elara.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.piroman.elara.data.model.Track
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraCompactHeader
import com.piroman.elara.ui.components.ElaraIcons
import com.piroman.elara.ui.components.ElaraPill
import com.piroman.elara.ui.components.ElaraPlaylistCover
import com.piroman.elara.ui.components.ElaraSectionHeader
import com.piroman.elara.ui.components.ElaraTrackActionsHost
import com.piroman.elara.ui.components.ElaraTrackRow
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.components.rememberTrackActionsController
import com.piroman.elara.ui.data.AlbumCard
import com.piroman.elara.ui.data.ElaraDerivations
import com.piroman.elara.ui.theme.BackdropKind
import com.piroman.elara.ui.theme.ElaraTheme
import com.piroman.elara.ui.theme.rememberPlayerBackdrop
import com.piroman.elara.ui.theme.toBrush

/**
 * Derives the artist pool from every existing MainViewModel track source
 * (spec §7.2) plus the clicked track seed. Shared by the Artist screen and the
 * generic artist / album track-list routes.
 */
@Composable
internal fun rememberArtistPool(
    viewModel: MainViewModel,
    seedTrack: Track? = null
): List<Track> {
    val mostPlayed by viewModel.mostPlayed.collectAsState()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState()
    val likedTracks by viewModel.likedTracks.collectAsState()
    val downloadedTracks by viewModel.downloadedTracks.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val trendingTracks by viewModel.trendingTracks.collectAsState()
    val newSongs by viewModel.newSongs.collectAsState()
    val youTubeTop by viewModel.youTubeTop.collectAsState()
    val youTubeHipHop by viewModel.youTubeHipHop.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val currentTrack by viewModel.currentTrack.collectAsState()
    val queue by viewModel.queue.collectAsState()

    return remember(
        mostPlayed,
        recentlyPlayed,
        likedTracks,
        downloadedTracks,
        playlists,
        trendingTracks,
        newSongs,
        youTubeTop,
        youTubeHipHop,
        searchResults,
        currentTrack,
        queue,
        seedTrack
    ) {
        ElaraDerivations.artistPool(
            mostPlayed = mostPlayed,
            recentlyPlayed = recentlyPlayed,
            liked = likedTracks,
            downloaded = downloadedTracks,
            playlists = playlists,
            trending = trendingTracks,
            newSongs = newSongs,
            youTubeTop = youTubeTop,
            youTubeHipHop = youTubeHipHop,
            searchResults = searchResults,
            currentTrack = currentTrack,
            queue = queue,
            seed = seedTrack
        )
    }
}

@Composable
internal fun rememberArtistTracks(
    viewModel: MainViewModel,
    artistName: String,
    seedTrack: Track? = null
): List<Track> {
    val pool = rememberArtistPool(viewModel, seedTrack)
    return remember(pool, artistName) {
        ElaraDerivations.artistTracks(pool, artistName)
    }
}

@Composable
private fun ArtistHero(
    displayName: String,
    heroArt: String?,
    onBack: () -> Unit,
    onPlay: () -> Unit
) {
    val colors = ElaraTheme.colors
    val backdrop = rememberPlayerBackdrop(heroArt, BackdropKind.NOW_PLAYING)

    Box(modifier = Modifier.fillMaxWidth().height(340.dp)) {
        // Fallback / underlay: the same backdrop recipe as Now Playing.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(backdrop.toBrush())
        )
        if (!heroArt.isNullOrBlank()) {
            AsyncImage(
                model = heroArt,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
        // Top legibility scrim: black 35% over the first 96 dp.
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(96.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent)
                    )
                )
        )
        // Bottom scrim over the lower 60% so the white name stays legible.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.4f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 8.dp)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(role = Role.Button, onClick = onBack)
                .padding(start = 12.dp, end = 10.dp)
                .testTag("artist_back"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = ElaraIcons.Back,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Back",
                style = ElaraTheme.type.action,
                color = Color.White,
                maxLines = 1
            )
        }

        Text(
            text = displayName,
            style = ElaraTheme.type.heroName,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 80.dp, bottom = 24.dp)
        )

        // 48 dp target centred at (348, 300) with a 44 dp accent circle.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 276.dp, end = 18.dp)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onPlay)
                .semantics { contentDescription = "Play $displayName top songs" }
                .testTag("artist_play"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ElaraIcons.Play,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ArtistAlbumRow(
    card: AlbumCard,
    artistName: String,
    allLiked: Boolean,
    onClick: () -> Unit,
    onAdd: () -> Unit
) {
    val colors = ElaraTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 20.dp, end = 20.dp, top = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .then(if (colors.isDark) Modifier else Modifier.shadow(3.dp, shape))
                .clip(shape)
                .background(colors.pillFill)
        ) {
            val art = card.tracks.firstOrNull()?.albumArt
            if (!art.isNullOrBlank()) {
                AsyncImage(
                    model = art,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ElaraPlaylistCover(
                    name = card.title,
                    seed = artistName + card.title,
                    modifier = Modifier.fillMaxSize(),
                    size = 104.dp
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "ALBUM",
                style = ElaraTheme.type.albumOverline,
                color = colors.textSecondary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = card.title,
                style = ElaraTheme.type.albumTitle,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${card.tracks.size} songs",
                style = ElaraTheme.type.rowSubtitle,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(12.dp))
            ElaraPill(
                text = if (allLiked) "Added" else "Add",
                onClick = onAdd,
                enabled = !allLiked,
                icon = if (allLiked) Icons.Default.Check else ElaraIcons.Plus,
                small = true,
                modifier = Modifier.testTag("artist_album_add")
            )
        }
    }
}

/**
 * Artist timeline screen (spec §5.7): 340 dp full-bleed hero, optional album
 * row, and the first five artist tracks in the shared Song-row anatomy.
 */
@Composable
fun ArtistScreen(
    viewModel: MainViewModel,
    artistName: String,
    seedTrack: Track?,
    onBack: () -> Unit,
    onOpenAllSongs: () -> Unit,
    onOpenArtist: (String, Track) -> Unit,
    onOpenAlbum: (String, String) -> Unit
) {
    val colors = ElaraTheme.colors
    val displayName = remember(artistName) {
        ElaraDerivations.normalizeArtistName(artistName)
    }
    val pool = rememberArtistPool(viewModel, seedTrack)
    val tracks = remember(pool, displayName) {
        ElaraDerivations.artistTracks(pool, displayName)
    }
    val albumCard = remember(pool, displayName) {
        ElaraDerivations.albumCard(pool, displayName)
    }
    val likedTracks by viewModel.likedTracks.collectAsState()
    val controller = rememberTrackActionsController()
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    if (tracks.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
                .testTag("artist_screen")
        ) {
            ElaraCompactHeader(title = displayName, onBack = onBack)
            Text(
                text = "No songs for this artist yet.",
                style = ElaraTheme.type.body,
                color = colors.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            )
        }
        return
    }

    val heroTrack = tracks.first()
    val topSongs = remember(tracks) { tracks.take(5) }
    val keyedTopSongs = remember(topSongs) {
        LazyKeys.withOccurrence(topSongs) { it.id }
    }
    val card = albumCard
    val albumAllLiked = card != null &&
        card.tracks.isNotEmpty() &&
        card.tracks.all { track -> likedTracks.any { it.id == track.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .testTag("artist_screen"),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        item(key = "hero") {
            ArtistHero(
                displayName = displayName,
                heroArt = heroTrack.albumArt,
                onBack = onBack,
                onPlay = { viewModel.playTrack(topSongs.first(), topSongs) }
            )
        }

        if (card != null) {
            item(key = "album") {
                ArtistAlbumRow(
                    card = card,
                    artistName = displayName,
                    allLiked = albumAllLiked,
                    onClick = { onOpenAlbum(displayName, card.title) },
                    onAdd = {
                        card.tracks.forEach { track ->
                            if (likedTracks.none { it.id == track.id }) {
                                viewModel.toggleLikeTrack(track)
                            }
                        }
                    }
                )
            }
        } else {
            // No album row: keep the Top Songs heading about 20 dp below hero.
            item(key = "album-spacer") {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        item(key = "top-header") {
            ElaraSectionHeader(
                title = "Top Songs",
                actionLabel = "See all",
                onAction = onOpenAllSongs
            )
        }

        items(keyedTopSongs, key = { it.second }) { (track, _) ->
            ElaraTrackRow(
                track = track,
                onClick = { viewModel.playTrack(track, topSongs) },
                onMore = { controller.show(track) },
                subtitle = track.artist,
                onSubtitleClick = null,
                downloadStates = viewModel.downloadStates,
                rowHeight = 58.dp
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
