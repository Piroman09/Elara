package com.piroman.elara.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.data.download.DownloadManager
import com.piroman.elara.data.download.DownloadProgressFormat
import com.piroman.elara.data.repository.MusicRepository
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.components.AddToPlaylistDialog
import com.piroman.elara.ui.components.AuraAmbientBackground
import com.piroman.elara.ui.components.AuraLargeTitle
import com.piroman.elara.ui.components.AuraPillButton
import com.piroman.elara.ui.components.AuraProgressBar
import com.piroman.elara.ui.components.AuraSectionHeader
import com.piroman.elara.ui.components.CategoryGrid
import com.piroman.elara.ui.components.EqualizerBars
import com.piroman.elara.ui.components.TrackArtwork
import com.piroman.elara.ui.components.TrackContextMenu
import com.piroman.elara.ui.components.auraGlass
import com.piroman.elara.ui.theme.AuraAccent
import com.piroman.elara.ui.theme.AuraAccentSoft
import com.piroman.elara.ui.theme.AuraAccentText
import com.piroman.elara.ui.theme.AuraContainer
import com.piroman.elara.ui.theme.AuraError
import com.piroman.elara.ui.theme.AuraOutline
import com.piroman.elara.ui.theme.AuraShadow
import com.piroman.elara.ui.theme.AuraSurface
import com.piroman.elara.ui.theme.AuraTextPrimary
import com.piroman.elara.ui.theme.AuraTextSecondary
import com.piroman.elara.ui.theme.AuraType
import com.piroman.elara.ui.theme.Motion
import com.piroman.elara.data.model.Track

/**
 * The card metrics every shelf on Home shares, in the light Aura design.
 *
 * Tiles are 140 dp ([TileShelf]) and track cards 148 dp ([HomeTrackCard]) —
 * a little over two cards peek at 360 dp of screen width, and that third
 * sliver is what tells the eye the row scrolls sideways. The 14 dp gap and
 * 12 dp corner radius are shared so every shelf reads as one system.
 */
private val HomeTileWidth = 140.dp
private val HomeTrackCardWidth = 148.dp
private val HomeCardGap = 14.dp
private val HomeCardCorner = 12.dp

internal data class HomeHero(
    val hero: MusicRepository.BrowseTile?,
    val shelf: List<MusicRepository.BrowseTile>,
)

internal fun splitFeaturedForHero(featured: List<MusicRepository.BrowseTile>): HomeHero =
    if (featured.isEmpty()) HomeHero(null, emptyList()) else HomeHero(featured.first(), featured.drop(1))

/**
 * Press feedback for Home's tiles: the tile shrinks slightly while held.
 *
 * The UX guidance this implements is "show immediate feedback on press" — a
 * touch surface that does not react until its action fires feels dead on a
 * phone, where there is no hover state. Scale (not a tint) because every tile
 * here is an *artwork*: darkening artwork changes what the user is looking at,
 * while moving it changes nothing about the image itself.
 *
 * `graphicsLayer` with a lambda reads `pressed` inside the draw phase, so the
 * scale never re-composes the card — the same draw-phase rule
 * `PixelSquigglySlider` already follows for its wave.
 *
 * The [interactionSource] is a parameter, not a local: it has to be the same
 * source the click modifier observes, and click modifiers take theirs as an
 * argument. Callers pass the one they handed to `combinedClickable`/`onClick`.
 */
@Composable
private fun Modifier.pressScale(
    interactionSource: MutableInteractionSource
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    return graphicsLayer {
        val scale = if (pressed) 0.97f else 1f
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Home's load-failure banner: a white [AuraSurface] card (16 dp radius,
 * 1 dp [AuraOutline] hairline) with an [AuraError] icon and message, and the
 * retry affordance as an [AuraPillButton]. It appears when the app could not
 * reach the network — [HomeRefreshPolicy]'s empty-state rule already
 * re-fetches on the next resume, but a user staring at the screen should not
 * have to background the app to ask again.
 */
@Composable
private fun HomeErrorBanner(onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AuraSurface),
        border = BorderStroke(1.dp, AuraOutline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = AuraError,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Couldn't load today's picks",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AuraTextPrimary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Check your connection and try again.",
                style = MaterialTheme.typography.bodyMedium,
                color = AuraTextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            AuraPillButton("Retry", onClick = onRetry)
        }
    }
}

/**
 * The full-width hero at the top of Home: the first Recommended playlist,
 * rendered 16:10 with artwork fill, a bottom scrim, eyebrow, title, subtitle
 * and a glass play glyph. White text sits on artwork only, over the scrim.
 *
 * Tapping uses the same open action as that playlist's tile ([TileShelf]) —
 * no new navigation or playback path.
 */
@Composable
private fun HomeHeroCard(
    tile: MusicRepository.BrowseTile,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 10f)
            .shadow(
                12.dp,
                RoundedCornerShape(20.dp),
                ambientColor = AuraShadow,
                spotColor = AuraShadow
            )
            .clip(RoundedCornerShape(20.dp))
            .pressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        TrackArtwork(
            url = tile.image,
            modifier = Modifier.fillMaxSize(),
            cornerRadius = 0.dp,
            contentDescription = tile.title
        )
        // Bottom scrim so the white text below stays legible over any artwork.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)) // on artwork
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 72.dp, bottom = 20.dp)
        ) {
            Text(
                text = "FEATURED PLAYLIST",
                style = AuraType.Eyebrow,
                color = Color.White // on artwork
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tile.title,
                color = Color.White, // on artwork
                fontSize = 24.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (tile.subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tile.subtitle,
                    color = Color.White.copy(alpha = 0.85f), // on artwork
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
                .size(40.dp)
                .auraGlass(CircleShape, onArt = true),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = Color.White // on artwork
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenBrowse: () -> Unit = {},
    onOpenCategory: (String) -> Unit = {}
) {
    val trendingTracks by viewModel.trendingTracks.collectAsState()
    val isConnecting by viewModel.isConnecting.collectAsState()
    val featured by viewModel.featuredPlaylists.collectAsState()
    val charts by viewModel.charts.collectAsState()
    val throwback by viewModel.throwback.collectAsState()
    val newReleases by viewModel.newReleases.collectAsState()
    val newSongs by viewModel.newSongs.collectAsState()
    val trendingSearches by viewModel.trendingSearches.collectAsState()
    val youTubeTop by viewModel.youTubeTop.collectAsState()
    val youTubeHipHop by viewModel.youTubeHipHop.collectAsState()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState()
    val mostPlayed by viewModel.mostPlayed.collectAsState()
    val homeLoadFailed by viewModel.homeLoadFailed.collectAsState()

    // What the equalizer language needs: whether sound is on, and which track
    // it is on for. Collected once here and handed down — reading them inside
    // each card would give every card its own subscription.
    val isPlaying by viewModel.isPlaying.collectAsState()
    val currentTrackState by viewModel.currentTrack.collectAsState()

    // Home renders songs too, so the long-press menu's "Add to playlist" needs
    // the same screen-level dialog state the other track lists already keep.
    var addPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    // Collected once for the whole screen, not once per card — same rule as
    // SearchScreen. Reading these inside HomeTrackCard would give
    // every visible card its own subscription to the download flow and
    // re-compose it on every progress tick.
    //
    // These are also what let the menu show "Remove download" instead of
    // "Download" for a track that is already on disk. Without them the menu
    // silently offered to download a downloaded song, which then called
    // downloadTrack instead of deleteDownload.
    val downloadStates by viewModel.downloadStates.collectAsState()
    val downloadedEntries by viewModel.downloadedTracks.collectAsState()
    val downloadedIds = remember(downloadedEntries) {
        downloadedEntries.mapTo(HashSet()) { it.track.id }
    }

    // `remember` without a key caches this for the life of the screen, so it is
    // evaluated once per visit rather than on every recomposition.
    val greeting = remember {
        when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Good Night"
        }
    }

    // The hero replaces the first Recommended tile; the shelf starts at the
    // second item (see [splitFeaturedForHero]). `hero` is a local val so
    // Kotlin smart-casts it inside the LazyColumn item lambda.
    val heroSplit = remember(featured) { splitFeaturedForHero(featured) }
    val hero = heroSplit.hero

    val ptrState = rememberPullToRefreshState()

    // Every song the history holds, not the first six. `PlayHistoryManager`
    // already caps itself at MAX_ENTRIES (20), so this ceiling only ever bites
    // the `trendingTracks` fallback below — that is a full API page and we do
    // not want an unbounded shelf.
    val quickPicks = remember(recentlyPlayed, trendingTracks) {
        recentlyPlayed.ifEmpty { trendingTracks }.take(20)
    }

    // Pull-to-refresh — the gesture the 1.11 changelog said the app was
    // missing: resume handles staleness, but nothing let the user ask for
    // newer rows mid-session. `isConnecting` is the trending fetch's in-flight
    // flag, so the indicator also shows while a resume-driven refresh runs,
    // which reads as feedback rather than as a stuck spinner.
    // onRefresh is retryHome, not refreshHomeIfStale: a pull is an explicit
    // request, and the staleness window exists to spare *fresh* rows a fetch —
    // the opposite of what a pull is asking for.
    Box(modifier = Modifier.fillMaxSize()) {
        AuraAmbientBackground(Modifier.matchParentSize())
        PullToRefreshBox(
            isRefreshing = isConnecting,
            onRefresh = viewModel::retryHome,
            modifier = Modifier.fillMaxSize(),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = ptrState,
                    isRefreshing = isConnecting,
                    modifier = Modifier.align(Alignment.TopCenter),
                    containerColor = AuraSurface,
                    color = AuraAccent
                )
            }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                item(key = "greeting") {
                    AuraLargeTitle(
                        title = "Home",
                        eyebrow = greeting.uppercase(),
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isConnecting) {
                                    CircularProgressIndicator(
                                        Modifier.size(20.dp),
                                        color = AuraAccent,
                                        strokeWidth = 2.dp
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(AuraAccentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "E",
                                        color = AuraAccentText,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // ── Featured hero (first Recommended playlist) ──────────────
                if (hero != null) {
                    item(key = "hero") {
                        HomeHeroCard(
                            tile = hero,
                            onClick = {
                                viewModel.loadBrowsePlaylist(hero)
                                onOpenBrowse()
                            }
                        )
                        Spacer(modifier = Modifier.height(28.dp))
                    }
                }

            // ── Load-failure banner ──────────────────────────────────────────
            // Sits above every content row so it is the first thing the eye lands
            // on, and only appears when the last batch finished with both critical
            // rows empty — a fetch failure, not a thin catalogue.
            if (homeLoadFailed) {
                item(key = "home-error") {
                    HomeErrorBanner(onRetry = viewModel::retryHome)
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            // ── Recommended playlists shelf (hero took the first tile) ──────
            if (heroSplit.shelf.isNotEmpty()) {
                item(key = "featured") {
                    AuraSectionHeader("Recommended playlists", isPlaying = isPlaying)
                    TileShelf(heroSplit.shelf, viewModel, "featured", onOpenBrowse)
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            // ── Recently played (falls back to quick picks until history exists) ──
            if (quickPicks.isNotEmpty()) {
                item(key = "quick-picks") {
                    AuraSectionHeader(if (recentlyPlayed.isEmpty()) "Quick picks" else "Recently played", isPlaying = isPlaying)

                    // A horizontal shelf, matching the rows below.
                    //
                    // This used to be a 2-column grid of wide 64 dp tiles, which
                    // could only ever show six songs — three rows and the page was
                    // out of screen — so the remaining history was unreachable, and
                    // every extra row pushed Trending further down. A row scrolls
                    // sideways instead, so all 20 entries are reachable at a fixed
                    // height.
                    TrackShelf(
                        tracks = quickPicks,
                        viewModel = viewModel,
                        contentType = "quick-pick",
                        onAddToPlaylist = { addPlaylistTrack = it },
                        downloadStates = downloadStates,
                        downloadedIds = downloadedIds,
                        isPlaying = isPlaying,
                        playingTrackId = currentTrackState?.id
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            // ── Most played ─────────────────────────────────────────────────
            // Only appears once something has been played at least twice, so a fresh
            // install does not show a second shelf that is a duplicate of the first.
            if (mostPlayed.isNotEmpty()) {
                item(key = "most-played-heading") {
                    AuraSectionHeader("Most played", isPlaying = isPlaying)
                }

                item(key = "most-played-row") {
                    TrackShelf(
                        tracks = mostPlayed,
                        viewModel = viewModel,
                        contentType = "most-played",
                        onAddToPlaylist = { addPlaylistTrack = it },
                        downloadStates = downloadStates,
                        downloadedIds = downloadedIds,
                        isPlaying = isPlaying,
                        playingTrackId = currentTrackState?.id
                    )
                }
            }

            // ── Trending Songs (per Music Source setting) ───────────────────
            if (trendingTracks.isNotEmpty()) {
                item(key = "trending-heading") {
                    Spacer(modifier = Modifier.height(32.dp))
                    AuraSectionHeader("Trending Songs", isPlaying = isPlaying)
                }

                item(key = "trending-row") {
                    TrackShelf(
                        tracks = trendingTracks,
                        viewModel = viewModel,
                        contentType = "trending",
                        onAddToPlaylist = { addPlaylistTrack = it },
                        downloadStates = downloadStates,
                        downloadedIds = downloadedIds,
                        isPlaying = isPlaying,
                        playingTrackId = currentTrackState?.id
                    )
                }
            }

            // ── The four discovery rows ────────────────────────────────────
            //
            // Appended below everything that was already here rather than slotted in
            // above it. That is deliberate: it means not one existing row moves, so a
            // user who scrolls to their Recently played finds it exactly where it was
            // and the only difference is new content further down.
            //
            // Every row except categories is `if (isNotEmpty())`, so a failed or empty
            // fetch removes the row instead of leaving a heading over nothing — which
            // is also why each row carries its own section key. Categories needs no
            // guard: [HomeCategories] is a constant, so the row always has tiles.

            // Browse categories. No feed backs these on this host (see [HomeCategories]),
            // so a tile is a search for its own name.
            item(key = "categories") {
                Spacer(modifier = Modifier.height(32.dp))
                AuraSectionHeader("Browse categories")
                CategoryGrid(names = HomeCategories, onOpen = onOpenCategory)
                Spacer(modifier = Modifier.height(28.dp))
            }

            if (charts.isNotEmpty()) {
                item(key = "charts") {
                    AuraSectionHeader("Top charts", isPlaying = isPlaying)
                    TileShelf(charts, viewModel, "chart", onOpenBrowse)
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            if (newReleases.isNotEmpty()) {
                item(key = "new-releases") {
                    AuraSectionHeader("New releases", isPlaying = isPlaying)
                    TileShelf(newReleases, viewModel, "new-release", onOpenBrowse)
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            if (throwback.isNotEmpty()) {
                item(key = "throwback") {
                    AuraSectionHeader("Throwback", isPlaying = isPlaying)
                    TileShelf(throwback, viewModel, "throwback", onOpenBrowse)
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            // The other half of the "New releases" feed, which the album filter used
            // to discard. Real songs with real streams — see NewReleaseRows.
            if (newSongs.isNotEmpty()) {
                item(key = "new-songs") {
                    AuraSectionHeader("New songs", isPlaying = isPlaying)
                    TrackShelf(
                        tracks = newSongs,
                        viewModel = viewModel,
                        contentType = "new-song",
                        onAddToPlaylist = { addPlaylistTrack = it },
                        downloadStates = downloadStates,
                        downloadedIds = downloadedIds,
                        isPlaying = isPlaying,
                        playingTrackId = currentTrackState?.id
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            // Search-backed for the same reason the category row is: the feed mixes
            // albums, songs and artists, so there is no single thing to open. Reuses
            // `onOpenCategory`, which sets the query and switches to the search tab.
            if (trendingSearches.isNotEmpty()) {
                item(key = "trending-searches") {
                    AuraSectionHeader("Trending searches")
                    ChipShelf(trendingSearches, "search-term", onOpenCategory)
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            // YouTube Music's two rows. The heading names the source because the
            // rows are search-backed rather than editorial (see YouTubeMusicRows):
            // "top songs" is what YouTube Music returns for that query, not a chart
            // it published, and the second row is a genre from [HomeCategories]
            // rather than "new songs" — that query returned 2018–2022 releases.
            // Both are hidden entirely when the Music Source setting is JioSaavn-only
            // — the ViewModel empties them, and the `isNotEmpty` guard drops the rows.
            if (youTubeTop.isNotEmpty()) {
                item(key = "yt-top") {
                    AuraSectionHeader("YouTube Music top songs", isPlaying = isPlaying)
                    TrackShelf(
                        tracks = youTubeTop,
                        viewModel = viewModel,
                        contentType = "yt-top",
                        onAddToPlaylist = { addPlaylistTrack = it },
                        downloadStates = downloadStates,
                        downloadedIds = downloadedIds,
                        isPlaying = isPlaying,
                        playingTrackId = currentTrackState?.id
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            if (youTubeHipHop.isNotEmpty()) {
                item(key = "yt-hip-hop") {
                    AuraSectionHeader("YouTube Music hip-hop", isPlaying = isPlaying)
                    TrackShelf(
                        tracks = youTubeHipHop,
                        viewModel = viewModel,
                        contentType = "yt-hip-hop",
                        onAddToPlaylist = { addPlaylistTrack = it },
                        downloadStates = downloadStates,
                        downloadedIds = downloadedIds,
                        isPlaying = isPlaying,
                        playingTrackId = currentTrackState?.id
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

                item(key = "bottom-spacer") { Spacer(modifier = Modifier.height(100.dp)) }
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
 * One horizontal shelf of [HomeTrackCard]s. Home has three of these now
 * (Recently played, Most played, Trending), so the row lives in one place.
 *
 * `downloadStates` and `downloadedIds` are passed down rather than read from the
 * ViewModel inside each card — see the note in [HomeScreen]. Reading them per
 * card gave every visible card its own flow subscription.
 *
 * The key is identity **and** position, never the bare index and not the bare
 * id. Two of the three shelves are fed by unfiltered API/derived lists that can
 * legitimately contain the same id twice, and duplicate keys crash a lazy list.
 */
@Composable
private fun TrackShelf(
    tracks: List<Track>,
    viewModel: MainViewModel,
    contentType: String,
    onAddToPlaylist: (Track) -> Unit,
    downloadStates: Map<String, DownloadManager.State>,
    downloadedIds: Set<String>,
    isPlaying: Boolean,
    playingTrackId: String?
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(HomeCardGap)) {
        itemsIndexed(
            items = tracks,
            key = { index, track -> "${track.id}#$index" },
            contentType = { _, _ -> contentType }
        ) { _, track ->
            HomeTrackCard(
                track = track,
                viewModel = viewModel,
                onClick = { viewModel.playTrack(track, tracks) },
                onAddToPlaylist = { onAddToPlaylist(track) },
                downloadState = downloadStates[track.id],
                isDownloaded = track.id in downloadedIds,
                isPlaying = isPlaying && track.id == playingTrackId,
                accentColor = AuraAccent
            )
        }
    }
}

/**
 * One horizontal row of [MusicRepository.BrowseTile]s. Featured playlists,
 * charts and albums all render through this, so the four rows cannot drift.
 *
 * Separate from [TrackShelf] because a tile is not a `Track`: there is no
 * download state, no context menu, and tapping *opens* a collection rather than
 * playing a song.
 *
 * Keys are id **and** position, matching [TrackShelf]. These lists come straight
 * off the network and nothing guarantees an id is unique within a page — and a
 * duplicate key crashes a lazy list, which is a crash caused by a cosmetic
 * problem.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TileShelf(
    tiles: List<MusicRepository.BrowseTile>,
    viewModel: MainViewModel,
    contentType: String,
    onOpen: () -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(HomeCardGap)) {
        itemsIndexed(
            items = tiles,
            key = { index, tile -> "${tile.id}#$index" },
            contentType = { _, _ -> contentType }
        ) { _, tile ->
            val tileInteraction = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier.width(HomeTileWidth),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TrackArtwork(
                    url = tile.image,
                    modifier = Modifier
                        .size(HomeTileWidth)
                        .shadow(
                            6.dp,
                            RoundedCornerShape(12.dp),
                            ambientColor = AuraShadow,
                            spotColor = AuraShadow
                        )
                        .pressScale(tileInteraction)
                        .clickable(
                            interactionSource = tileInteraction,
                            role = Role.Button,
                            onClick = {
                                viewModel.loadBrowsePlaylist(tile)
                                onOpen()
                            }
                        ),
                    cornerRadius = 12.dp,
                    contentDescription = tile.title
                )
                Spacer(modifier = Modifier.height(8.dp))
                TileLabels(title = tile.title, subtitle = tile.subtitle)
            }
        }
    }
}

/**
 * A row of pill chips for "Trending searches" (live titles from the service):
 * fully rounded (999 dp) on [AuraContainer], label 13 sp/600 in
 * [AuraTextPrimary] — no accent text.
 *
 * [contentType] is a parameter rather than a constant: the rows recycle different
 * things, and one shared value would let Lazy reuse one row's chip for another's.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChipShelf(
    names: List<String>,
    contentType: String,
    onOpen: (String) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(HomeCardGap)) {
        items(
            // `withOccurrence` rather than the bare name: the trending feed is live
            // and can legitimately list the same title twice, and duplicate keys
            // crash a LazyRow.
            items = LazyKeys.withOccurrence(names) { it },
            key = { it.second },
            contentType = { contentType }
        ) { (name, _) ->
            val chipInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = { onOpen(name) },
                modifier = Modifier.pressScale(chipInteraction),
                interactionSource = chipInteraction,
                shape = RoundedCornerShape(999.dp),
                color = AuraContainer
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = name,
                        color = AuraTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * The two centred lines under a Home tile: the title, then a quieter second line
 * — the artist for a song, the playlist's own subtitle for a featured card.
 *
 * Shared by [HomeTrackCard] and the featured row so the two cannot disagree
 * about size, weight or alignment. The `fillMaxWidth` on each `Text` is what
 * makes `TextAlign.Center` mean anything: centring inside a box that has already
 * shrunk to the text's own width would be a no-op, and the labels would stay
 * left-aligned to the card edge.
 */
@Composable
private fun TileLabels(title: String, subtitle: String) {
    Text(
        text = title,
        color = AuraTextPrimary,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
    Text(
        text = subtitle,
        color = AuraTextSecondary,
        fontSize = 11.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * The [HomeTrackCardWidth] artwork card used by every horizontal track shelf
 * on Home — "Recently played", "Most played" and "Trending Songs".
 *
 * Deliberately one composable, not two: the shelves are the same object at
 * different data, and a second copy is how they drift apart. It used to be
 * called `TrendingCard`, which stopped being true once Recently played adopted
 * it. The wide 64 dp tile this replaced is in git history if the list-row shape
 * is ever wanted back.
 *
 * The labels are centred and sit *outside* the artwork box, matching the
 * reference layout: the artwork is the card, and the text is a caption under it.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeTrackCard(
    track: Track,
    viewModel: MainViewModel,
    onClick: () -> Unit,
    onAddToPlaylist: (() -> Unit)? = null,
    downloadState: DownloadManager.State? = null,
    isDownloaded: Boolean = false,
    isPlaying: Boolean = false,
    accentColor: Color = AuraAccent
) {
    val menuOpen = remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val downloading = downloadState as? DownloadManager.State.Downloading

    // The active card's border fades in and out with playback state instead of
    // popping. `animateColorAsState` is the stack guideline's own answer for a
    // tint change; Motion.Quick is this app's "small state change" token.
    val borderColor by animateColorAsState(
        targetValue = if (isPlaying) accentColor else Color.Transparent,
        animationSpec = tween(Motion.Quick),
        label = "nowPlayingBorder"
    )

    Column(
        modifier = Modifier.width(HomeTrackCardWidth),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(HomeTrackCardWidth)
                    .shadow(
                        6.dp,
                        RoundedCornerShape(12.dp),
                        ambientColor = AuraShadow,
                        spotColor = AuraShadow
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .pressScale(interactionSource)
                    .combinedClickable(
                        interactionSource = interactionSource,
                        role = Role.Button,
                        onClick = onClick,
                        onLongClick = {
                            // Long-press opens a menu; a light tick marks the
                            // moment the press "took", per the touch-feedback
                            // guidance (haptics for confirmations, not for
                            // every tap).
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuOpen.value = true
                        }
                    )
            ) {
                TrackArtwork(
                    url = track.albumArt,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = 12.dp,
                    contentDescription = track.title
                )

                // The same status, stated where the artwork is: a bottom scrim
                // plus a mini equalizer, exactly the language a music app is
                // expected to speak. Fades with the border, so the card never
                // flashes between states.
                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = {
                        fadeIn(tween(Motion.Quick)) togetherWith fadeOut(tween(Motion.Quick))
                    },
                    label = "nowPlayingOverlay"
                ) { playing ->
                    if (playing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.45f) // on artwork
                                        )
                                    )
                                )
                        ) {
                            EqualizerBars(
                                playing = true,
                                barColor = accentColor,
                                maxBarHeight = 14.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            )
                        }
                    }
                }

                if (downloading != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(28.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                                )
                            )
                    )
                    AuraProgressBar(
                        progress = DownloadProgressFormat.fraction(downloading.progress),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.28f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                    val label = DownloadProgressFormat.label(downloading.progress)
                    if (label != null) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Download,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                label,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }

            // Raised outline around the artwork — a border must sit above the
            // fill to read against the artwork.
            Box(
                Modifier
                    .matchParentSize()
                    .border(
                        width = 2.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(HomeCardCorner)
                    )
            )

            TrackContextMenu(
                expanded = menuOpen.value,
                onDismiss = { menuOpen.value = false },
                track = track,
                viewModel = viewModel,
                onAddToPlaylist = onAddToPlaylist,
                downloadState = downloadState,
                isDownloaded = isDownloaded
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        TileLabels(title = track.title, subtitle = track.artist)
    }
}
