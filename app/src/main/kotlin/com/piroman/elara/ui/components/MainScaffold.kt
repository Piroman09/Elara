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
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.data.ElaraDerivations
import com.piroman.elara.ui.screens.BrowsePlaylistScreen
import com.piroman.elara.ui.screens.DownloadsScreen
import com.piroman.elara.ui.screens.HomeScreen
import com.piroman.elara.ui.screens.LibraryScreen
import com.piroman.elara.ui.screens.ListeningStatsScreen
import com.piroman.elara.ui.screens.PlayerSettingsScreen
import com.piroman.elara.ui.screens.PlaylistDetailScreen
import com.piroman.elara.ui.screens.SearchScreen
import com.piroman.elara.ui.screens.SettingsHubScreen
import com.piroman.elara.ui.screens.TrackListScreen
import com.piroman.elara.ui.screens.WrappedScreen
import com.piroman.elara.ui.theme.ElaraTheme

private fun screenEnter(): EnterTransition = fadeIn(tween(120))

private fun screenExit(): ExitTransition = fadeOut(tween(120))

/**
 * App shell: full-screen NavHost with custom bottom chrome (mini player +
 * four-tab bottom bar), owner-tab tracking for details, and the full-screen
 * player / queue / update overlays above it.
 */
@Composable
fun MainScaffold(viewModel: MainViewModel = viewModel()) {
    val colors = ElaraTheme.colors
    val navController = rememberNavController()

    val currentTrack by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isPlayerExpanded by viewModel.isPlayerExpanded.collectAsState()
    val isQueueOpen by viewModel.isQueueOpen.collectAsState()

    // NOTE: positionMs / durationMs are deliberately NOT collected here. The
    // mini player does not need the tick; it stays a leaf-level concern.

    var ownerTab by rememberSaveable { mutableStateOf(ElaraTab.HOME) }
    val rootTabRoutes = remember { ElaraTab.entries.map { it.route }.toSet() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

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
                    // Placeholder until the Explore task lands; keeps the tab navigable.
                    Box(modifier = Modifier.fillMaxSize().background(ElaraTheme.colors.bg))
                }

                composable(ElaraTab.LIBRARY.route) {
                    LibraryScreen(
                        viewModel,
                        onOpenPlaylist = { id -> navController.navigate("playlist/$id") },
                        onOpenDownloads = { navController.navigate("downloads") },
                        onOpenStats = { navController.navigate("listening_stats") },
                        onOpenWrapped = { navController.navigate("wrapped") }
                    )
                }

                composable(ElaraTab.SEARCH.route) { SearchScreen(viewModel) }

                composable("settings") {
                    SettingsHubScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onOpenPlaylists = {},
                        onOpenArtists = {},
                        onOpenAlbums = {},
                        onOpenSongs = {},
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
                        onOpenArtist = { _, _ -> },
                        onOpenAlbum = { _, _ -> }
                    )
                }

                composable("downloads") {
                    DownloadsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("playlist/{playlistId}") { entry ->
                    val playlistId = entry.arguments?.getString("playlistId") ?: return@composable
                    PlaylistDetailScreen(
                        viewModel = viewModel,
                        playlistId = playlistId,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("browse_playlist") {
                    BrowsePlaylistScreen(
                        viewModel = viewModel,
                        onBack = {
                            viewModel.clearBrowsePlaylist()
                            navController.popBackStack()
                        }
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

            // Legacy queue drawer while the shell is collapsed. The full-screen
            // player renders its own queue layer while expanded.
            if (!isPlayerExpanded) {
                QueueDrawer(
                    viewModel = viewModel,
                    isOpen = isQueueOpen,
                    onDismiss = { viewModel.setQueueOpen(false) },
                    modifier = Modifier.fillMaxSize()
                )
            }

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
                        }
                    )
                }
            }

            // Layer 4: "Update ready" dialog, above everything.
            UpdateReadyHost(viewModel = viewModel)
        }
    }
}
