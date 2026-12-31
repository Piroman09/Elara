package com.piroman.elara.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.piroman.elara.AppShortcut
import com.piroman.elara.data.model.Track
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.data.ElaraDerivations
import com.piroman.elara.ui.screens.ArtistScreen
import com.piroman.elara.ui.screens.BrowsePlaylistScreen
import com.piroman.elara.ui.screens.DownloadsScreen
import com.piroman.elara.ui.screens.ExploreScreen
import com.piroman.elara.ui.screens.HomeScreen
import com.piroman.elara.ui.screens.LibraryAlbumsScreen
import com.piroman.elara.ui.screens.LibraryArtistsScreen
import com.piroman.elara.ui.screens.LibraryPlaylistsScreen
import com.piroman.elara.ui.screens.LibraryScreen
import com.piroman.elara.ui.screens.LibrarySongsScreen
import com.piroman.elara.ui.screens.ListeningStatsScreen
import com.piroman.elara.ui.screens.PlayerSettingsScreen
import com.piroman.elara.ui.screens.PlaylistDetailScreen
import com.piroman.elara.ui.screens.SearchScreen
import com.piroman.elara.ui.screens.SettingsHubScreen
import com.piroman.elara.ui.screens.TrackListScreen
import com.piroman.elara.ui.screens.WrappedScreen
import com.piroman.elara.ui.screens.rememberArtistPool
import com.piroman.elara.ui.screens.rememberArtistTracks
import com.piroman.elara.ui.screens.rememberLibraryData
import com.piroman.elara.ui.theme.ElaraTheme

private fun screenEnter(): EnterTransition = fadeIn(tween(120))

private fun screenExit(): ExitTransition = fadeOut(tween(120))

/**
 * App shell: full-screen NavHost with custom bottom chrome (mini player +
 * four-tab bottom bar), owner-tab tracking for details, and the full-screen
 * player / queue / update overlays above it.
 */
@Composable
fun MainScaffold(
    viewModel: MainViewModel = viewModel(),
    shortcut: AppShortcut? = null,
    onShortcutConsumed: () -> Unit = {}
) {
    val colors = ElaraTheme.colors
    val navController = rememberNavController()

    val currentTrack by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isPlayerExpanded by viewModel.isPlayerExpanded.collectAsState()
    val isQueueOpen by viewModel.isQueueOpen.collectAsState()

    // NOTE: positionMs / durationMs are deliberately NOT collected here. The
    // mini player does not need the tick; it stays a leaf-level concern.

    var ownerTab by rememberSaveable { mutableStateOf(ElaraTab.HOME) }
    var artistSeed by remember { mutableStateOf<Track?>(null) }
    val rootTabRoutes = remember { ElaraTab.entries.map { it.route }.toSet() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Returning to a root tab (Back or tab tap) always re-syncs the active tab.
    LaunchedEffect(currentRoute) {
        val root = ElaraTab.entries.firstOrNull { it.route == currentRoute }
        if (root != null) {
            ownerTab = root
        }
    }

    val density = LocalDensity.current
    val navBarBottomDp = with(density) {
        WindowInsets.navigationBars.getBottom(density).toDp()
    }
    val shellInset = (if (currentTrack != null) 68.dp else 0.dp) + 52.dp + navBarBottomDp

    val selectTab: (ElaraTab) -> Unit = { tab ->
        if (tab == ownerTab) {
            val popped = navController.popBackStack(tab.route, inclusive = false)
            if (!popped) {
                navController.navigate(tab.route) {
                    popUpTo(ElaraTab.HOME.route) { inclusive = false }
                    launchSingleTop = true
                }
            }
        } else {
            ownerTab = tab
            navController.navigate(tab.route) {
                popUpTo(ElaraTab.HOME.route) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    BackHandler(
        enabled = currentRoute != null &&
            currentRoute in rootTabRoutes &&
            currentRoute != ElaraTab.HOME.route
    ) {
        ownerTab = ElaraTab.HOME
        navController.navigate(ElaraTab.HOME.route) {
            popUpTo(ElaraTab.HOME.route) { inclusive = false }
            launchSingleTop = true
        }
    }

    fun openDetail(route: String, owner: ElaraTab? = null) {
        if (owner != null) {
            ownerTab = owner
        }
        navController.navigate(route)
    }

    fun openArtist(name: String, seed: Track?) {
        artistSeed = seed
        openDetail("artist/" + ElaraDerivations.encodeRouteLabel(ElaraDerivations.normalizeArtistName(name)))
    }

    fun openAlbum(artist: String, album: String) {
        openDetail(
            "album_tracks/${ElaraDerivations.encodeRouteLabel(artist)}/" +
                ElaraDerivations.encodeRouteLabel(album)
        )
    }

    fun openLibraryAlbum(artist: String, album: String, seedId: String) {
        openDetail(
            "library_album/${ElaraDerivations.encodeRouteLabel(artist)}/" +
                ElaraDerivations.encodeRouteLabel(album) + "/" +
                ElaraDerivations.encodeRouteLabel(seedId.ifBlank { " " })
        )
    }

    LaunchedEffect(shortcut) {
        if (shortcut != null && shortcut != AppShortcut.SHUFFLE) {
            // A shortcut should land on its screen, not behind an open player.
            viewModel.setPlayerExpanded(false)
            viewModel.setQueueOpen(false)
        }
        when (shortcut) {
            AppShortcut.SEARCH -> {
                selectTab(ElaraTab.SEARCH)
                onShortcutConsumed()
            }
            AppShortcut.LIKED_SONGS -> {
                ownerTab = ElaraTab.LIBRARY
                navController.navigate("playlist/liked") {
                    popUpTo(ElaraTab.HOME.route) { inclusive = false }
                    launchSingleTop = true
                }
                onShortcutConsumed()
            }
            AppShortcut.DOWNLOADS -> {
                ownerTab = ElaraTab.LIBRARY
                navController.navigate("downloads") {
                    popUpTo(ElaraTab.HOME.route) { inclusive = false }
                    launchSingleTop = true
                }
                onShortcutConsumed()
            }
            AppShortcut.SHUFFLE -> {
                val libraryPool = (
                    viewModel.likedTracks.value +
                        viewModel.downloadedTracks.value.map { it.track }
                ).distinctBy { it.id }
                if (libraryPool.isNotEmpty()) {
                    val shuffled = libraryPool.shuffled()
                    viewModel.playTrack(shuffled.first(), shuffled)
                } else {
                    selectTab(ElaraTab.LIBRARY)
                }
                onShortcutConsumed()
            }
            null -> Unit
        }
    }

    CompositionLocalProvider(LocalShellBottomInset provides shellInset) {
        Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
            // Layer 1: the shell. Always composed so screens keep scroll state.
            NavHost(
                navController = navController,
                startDestination = ElaraTab.HOME.route,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { screenEnter() },
                exitTransition = { screenExit() },
                popEnterTransition = { screenEnter() },
                popExitTransition = { screenExit() }
            ) {
                composable(ElaraTab.HOME.route) {
                    HomeScreen(
                        viewModel = viewModel,
                        onOpenBrowse = { navController.navigate("browse_playlist") },
                        onOpenSettings = { navController.navigate("settings") },
                        onOpenRecentAll = { navController.navigate("recent_tracks") }
                    )
                }

                composable(ElaraTab.EXPLORE.route) {
                    ExploreScreen(
                        viewModel = viewModel,
                        onOpenBrowse = { navController.navigate("browse_playlist") },
                        onOpenCategory = { category ->
                            selectTab(ElaraTab.SEARCH)
                            viewModel.setSearchQuery(category)
                        }
                    )
                }

                composable(ElaraTab.LIBRARY.route) {
                    LibraryScreen(
                        viewModel = viewModel,
                        onOpenPlaylists = { openDetail("library/playlists", ElaraTab.LIBRARY) },
                        onOpenArtists = { openDetail("library/artists", ElaraTab.LIBRARY) },
                        onOpenAlbums = { openDetail("library/albums", ElaraTab.LIBRARY) },
                        onOpenSongs = { openDetail("library/songs", ElaraTab.LIBRARY) },
                        onOpenSettings = { openDetail("settings") },
                        onOpenPlaylist = { id -> openDetail("playlist/$id", ElaraTab.LIBRARY) },
                        onOpenDownloads = { openDetail("downloads", ElaraTab.LIBRARY) }
                    )
                }

                composable(ElaraTab.SEARCH.route) {
                    SearchScreen(
                        viewModel = viewModel,
                        onOpenArtist = { name, track -> openArtist(name, track) },
                        onOpenAlbum = { artist, album -> openAlbum(artist, album) }
                    )
                }

                composable("settings") {
                    SettingsHubScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenPlayerSettings = { navController.navigate("player_settings") },
                        onOpenDownloads = { navController.navigate("downloads") },
                        onOpenStats = { navController.navigate("listening_stats") },
                        onOpenWrapped = { navController.navigate("wrapped") }
                    )
                }

                composable("recent_tracks") {
                    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState()
                    val trendingTracks by viewModel.trendingTracks.collectAsState()
                    val recent = remember(recentlyPlayed, trendingTracks) {
                        ElaraDerivations.homeRecent(recentlyPlayed, trendingTracks)
                    }
                    TrackListScreen(
                        viewModel = viewModel,
                        title = recent.title,
                        tracks = recent.tracks,
                        onBack = { navController.popBackStack() },
                        onOpenArtist = { name, track -> openArtist(name, track) },
                        onOpenAlbum = { artist, album -> openAlbum(artist, album) }
                    )
                }

                composable("library/playlists") {
                    LibraryPlaylistsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenPlaylist = { id -> openDetail("playlist/$id", ElaraTab.LIBRARY) },
                        onOpenDownloads = { openDetail("downloads", ElaraTab.LIBRARY) }
                    )
                }

                composable("library/artists") {
                    LibraryArtistsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenArtist = { name, track -> openArtist(name, track) }
                    )
                }

                composable("library/albums") {
                    LibraryAlbumsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenAlbum = { artist, album, seedId ->
                            openLibraryAlbum(artist, album, seedId)
                        }
                    )
                }

                composable("library_album/{artist}/{album}/{seed}") { entry ->
                    val encodedArtist = entry.arguments?.getString("artist") ?: return@composable
                    val encodedAlbum = entry.arguments?.getString("album") ?: return@composable
                    val encodedSeed = entry.arguments?.getString("seed") ?: return@composable
                    val decodedArtist = remember(encodedArtist) {
                        ElaraDerivations.decodeRouteLabel(encodedArtist)
                    }
                    val decodedAlbum = remember(encodedAlbum) {
                        ElaraDerivations.decodeRouteLabel(encodedAlbum)
                    }
                    val decodedSeed = remember(encodedSeed) {
                        ElaraDerivations.decodeRouteLabel(encodedSeed)
                    }
                    val library = rememberLibraryData(viewModel)
                    val tracks = remember(library, decodedArtist, decodedAlbum, decodedSeed) {
                        ElaraDerivations.libraryAlbumTracks(
                            pool = library.songs,
                            albumTitle = decodedAlbum,
                            artist = decodedArtist,
                            seedId = decodedSeed.takeIf { it.isNotBlank() }
                        )
                    }
                    TrackListScreen(
                        viewModel = viewModel,
                        title = decodedAlbum,
                        tracks = tracks,
                        onBack = { navController.popBackStack() },
                        onOpenArtist = { name, track -> openArtist(name, track) },
                        onOpenAlbum = { artist, album -> openAlbum(artist, album) }
                    )
                }

                composable("library/songs") {
                    LibrarySongsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenArtist = { name, track -> openArtist(name, track) },
                        onOpenAlbum = { artist, album -> openAlbum(artist, album) }
                    )
                }

                composable("artist/{artistName}") { entry ->
                    val encoded = entry.arguments?.getString("artistName") ?: return@composable
                    val decodedName = remember(encoded) {
                        ElaraDerivations.decodeRouteLabel(encoded)
                    }
                    val seed = artistSeed?.takeIf {
                        ElaraDerivations.normalizeArtistName(it.artist)
                            .equals(decodedName, ignoreCase = true)
                    }
                    ArtistScreen(
                        viewModel = viewModel,
                        artistName = decodedName,
                        seedTrack = seed,
                        onBack = { navController.popBackStack() },
                        onOpenAllSongs = {
                            openDetail(
                                "artist_tracks/" +
                                    ElaraDerivations.encodeRouteLabel(decodedName)
                            )
                        },
                        onOpenArtist = { name, track -> openArtist(name, track) },
                        onOpenAlbum = { artist, album -> openAlbum(artist, album) }
                    )
                }

                composable("artist_tracks/{artistName}") { entry ->
                    val encoded = entry.arguments?.getString("artistName") ?: return@composable
                    val decodedName = remember(encoded) {
                        ElaraDerivations.decodeRouteLabel(encoded)
                    }
                    val seed = artistSeed?.takeIf {
                        ElaraDerivations.normalizeArtistName(it.artist)
                            .equals(decodedName, ignoreCase = true)
                    }
                    val tracks = rememberArtistTracks(
                        viewModel = viewModel,
                        artistName = decodedName,
                        seedTrack = seed
                    )
                    TrackListScreen(
                        viewModel = viewModel,
                        title = decodedName,
                        tracks = tracks,
                        onBack = { navController.popBackStack() },
                        onOpenArtist = { name, track -> openArtist(name, track) },
                        onOpenAlbum = { artist, album -> openAlbum(artist, album) }
                    )
                }

                composable("album_tracks/{artist}/{album}") { entry ->
                    val encodedArtist = entry.arguments?.getString("artist") ?: return@composable
                    val encodedAlbum = entry.arguments?.getString("album") ?: return@composable
                    val decodedArtist = remember(encodedArtist) {
                        ElaraDerivations.decodeRouteLabel(encodedArtist)
                    }
                    val decodedAlbum = remember(encodedAlbum) {
                        ElaraDerivations.decodeRouteLabel(encodedAlbum)
                    }
                    val seed = artistSeed?.takeIf {
                        ElaraDerivations.normalizeArtistName(it.artist)
                            .equals(decodedArtist, ignoreCase = true)
                    }
                    val pool = rememberArtistPool(viewModel = viewModel, seedTrack = seed)
                    val tracks = remember(pool, decodedArtist, decodedAlbum) {
                        ElaraDerivations.albumTracks(pool, decodedArtist, decodedAlbum)
                    }
                    TrackListScreen(
                        viewModel = viewModel,
                        title = decodedAlbum,
                        tracks = tracks,
                        onBack = { navController.popBackStack() },
                        onOpenArtist = { name, track -> openArtist(name, track) },
                        onOpenAlbum = { artist, album -> openAlbum(artist, album) }
                    )
                }

                composable("downloads") {
                    DownloadsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenArtist = { name, track -> openArtist(name, track) },
                        onOpenAlbum = { artist, album -> openAlbum(artist, album) }
                    )
                }

                composable("playlist/{playlistId}") { entry ->
                    val playlistId = entry.arguments?.getString("playlistId") ?: return@composable
                    PlaylistDetailScreen(
                        viewModel = viewModel,
                        playlistId = playlistId,
                        onBack = { navController.popBackStack() },
                        onOpenArtist = { name, track -> openArtist(name, track) },
                        onOpenAlbum = { artist, album -> openAlbum(artist, album) }
                    )
                }

                composable("browse_playlist") {
                    BrowsePlaylistScreen(
                        viewModel = viewModel,
                        onBack = {
                            viewModel.clearBrowsePlaylist()
                            navController.popBackStack()
                        },
                        onOpenArtist = { name, track -> openArtist(name, track) },
                        onOpenAlbum = { artist, album -> openAlbum(artist, album) }
                    )
                }

                composable("player_settings") {
                    PlayerSettingsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("listening_stats") {
                    ListeningStatsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("wrapped") {
                    WrappedScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Layer 2: fixed bottom chrome (mini player + four-tab bar).
            AnimatedVisibility(
                visible = !isPlayerExpanded && !isQueueOpen,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(tween(120)) { it } + fadeIn(tween(120)),
                exit = slideOutVertically(tween(120)) { it } + fadeOut(tween(120))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.chrome)
                ) {
                    val miniTrack = currentTrack
                    AnimatedVisibility(
                        visible = miniTrack != null,
                        enter = expandVertically(
                            expandFrom = Alignment.Bottom,
                            animationSpec = tween(260)
                        ) + fadeIn(tween(260)),
                        exit = shrinkVertically(
                            shrinkTowards = Alignment.Bottom,
                            animationSpec = tween(220)
                        ) + fadeOut(tween(120))
                    ) {
                        if (miniTrack != null) {
                            ElaraMiniPlayer(
                                track = miniTrack,
                                isPlaying = isPlaying,
                                onTogglePlay = { viewModel.togglePlay() },
                                onNext = { viewModel.next() },
                                onExpand = { viewModel.setPlayerExpanded(true) }
                            )
                        }
                    }
                    ElaraBottomBar(
                        selected = ownerTab,
                        onSelect = selectTab,
                        showTopDivider = currentTrack == null
                    )
                }
            }

            // Up Next is hosted inside FullScreenPlayer (Task 10); the queue can
            // only be opened from the expanded player, so no shell copy is needed.

            // Layer 3: full-screen player overlay, above the shell.
            AnimatedVisibility(
                visible = isPlayerExpanded,
                enter = slideInVertically(tween(260)) { it } + fadeIn(tween(260)),
                exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(220))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Input shield below the player's opaque background.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) { detectTapGestures { } }
                    )
                    FullScreenPlayer(
                        viewModel = viewModel,
                        onDismiss = {
                            viewModel.setQueueOpen(false)
                            viewModel.setPlayerExpanded(false)
                        },
                        onSettings = {
                            viewModel.setPlayerExpanded(false)
                            navController.navigate("player_settings")
                        },
                        onOpenArtist = { name, track ->
                            viewModel.setQueueOpen(false)
                            viewModel.setPlayerExpanded(false)
                            openArtist(name, track)
                        }
                    )
                }
            }

            // Layer 4: "Update ready" dialog, above everything.
            UpdateReadyHost(viewModel = viewModel)
        }
    }
}
