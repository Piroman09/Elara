package com.piroman.elara.ui.components

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.piroman.elara.data.download.DownloadManager
import com.piroman.elara.data.download.DownloadProgressFormat
import com.piroman.elara.data.model.LyricLine
import com.piroman.elara.playback.RepeatMode as PlaybackRepeatMode
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.theme.AuraAccent
import com.piroman.elara.ui.theme.AuraError
import com.piroman.elara.ui.theme.AuraGlassBorder
import com.piroman.elara.ui.theme.AuraMenu
import com.piroman.elara.ui.theme.AuraOnArtInk
import com.piroman.elara.ui.theme.AuraShadow
import com.piroman.elara.ui.theme.AuraTextPrimary
import com.piroman.elara.ui.theme.AuraTextSecondary
import com.piroman.elara.ui.theme.AuraType
import com.piroman.elara.ui.theme.LocalAuraPalette
import com.piroman.elara.ui.theme.Motion
import com.piroman.elara.ui.theme.rememberArtworkColors
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullScreenPlayer(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onSettings: () -> Unit = {}
) {
    val track by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isShuffle by viewModel.isShuffle.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()
    val lyrics by viewModel.currentLyrics.collectAsState()
    val lyricsLoading by viewModel.isLyricsLoading.collectAsState()
    val playbackError by viewModel.playbackError.collectAsState()
    // Deliberately *not* unwrapped with `by`. `by` reads `.value` in this
    // composable's scope, so the playback tick re-composed the whole player —
    // top bar, dropdown, artwork, lyrics, controls and the queue drawer — 2.5
    // times a second. The State object itself is stable, so passing it down
    // costs nothing here and the leaves that need the time read it themselves.
    val positionState = viewModel.positionMs.collectAsState()
    val durationMs by viewModel.durationMs.collectAsState()
    val isQueueOpen by viewModel.isQueueOpen.collectAsState()

    // Collected rather than read via `viewModel.isLiked(track)`: that helper reads
    // `_likedTracks.value` once and does **not** subscribe this composable to the
    // flow, so tapping the heart changed the stored list but never repainted the
    // icon — it looked like the button did nothing. `likedTracks` is not per-frame
    // state (it changes only when the user taps), so collecting it here is cheap.
    val likedTracks by viewModel.likedTracks.collectAsState()

    // Same rule as `positionState` above, for the same reason: the sleep timer
    // ticks once a second while it runs, so it is handed to the overflow menu as
    // a State rather than unwrapped with `by` here. Unwrapping would re-compose
    // the whole player — artwork, lyrics, controls, queue drawer — every second.
    // It is read inside the menu content lambda below instead.
    val sleepTimerState = viewModel.sleepTimerRemainingMs.collectAsState()

    var showLyrics by remember { mutableStateOf(false) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    val downloadStates by viewModel.downloadStates.collectAsState()
    val downloadedEntries by viewModel.downloadedTracks.collectAsState()

    val activeTrack = track ?: return

    val artworkColors = rememberArtworkColors(activeTrack.albumArt)
    PlayerSystemBars(background = artworkColors.bottom)

    // Pane entrance: a gentle scale-in on first composition only.
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val paneScale by animateFloatAsState(
        if (entered) 1f else 0.96f,
        tween(240, easing = Motion.StandardEasing),
        label = "paneEnter"
    )
    val lyricsScrimAlpha by animateFloatAsState(
        targetValue = if (showLyrics) LyricsStyle.ScrimAlpha else 0f,
        animationSpec = tween(Motion.Standard, easing = Motion.StandardEasing),
        label = "lyricsScrim"
    )

    // The player is an overlay, not a navigation destination, so the system
    // back gesture would otherwise pop the screen *behind* it and leave the
    // player stranded on top of the previous destination.
    //
    // Back unwinds one layer at a time: the queue layer first, then lyrics
    // mode, then the player itself. A single handler for the queue would throw
    // away both the queue and the player together.
    BackHandler(enabled = true) {
        when {
            isQueueOpen -> viewModel.setQueueOpen(false)
            showLyrics -> showLyrics = false
            else -> onDismiss()
        }
    }

    // Derived, not remembered-on-position. `derivedStateOf` recomputes lazily
    // and — the important part — only notifies when the *computed value*
    // actually changes. The position ticks 2.5 times a second but the active
    // lyric line changes once every few seconds, so the ticks are swallowed
    // here instead of reaching the UI. It is read inside the lyric rows, so
    // even a genuine change repaints two rows rather than the whole screen.
    val activeLineState = remember(lyrics, positionState) {
        derivedStateOf {
            val pos = positionState.value
            if (lyrics.isEmpty()) -1
            else lyrics.indexOfLast { it.time * 1000f <= pos }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(artworkColors.top, artworkColors.accent, artworkColors.bottom)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Scrim over the artwork gradient so the white player chrome stays
        // legible over bright covers. First child: content sits above it.
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent, // on artwork
                        Color.Black.copy(alpha = 0.55f) // on artwork
                    )
                )
            )
        )
        if (lyricsScrimAlpha > 0f) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = lyricsScrimAlpha)) // on artwork
            )
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = "Collapse",
                        tint = Color.White, // on artwork
                        modifier = Modifier.size(24.dp)
                    )
                }
                when {
                    showLyrics -> {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "LYRICS",
                                style = AuraType.Eyebrow,
                                color = Color.White.copy(alpha = 0.7f), // on artwork
                                maxLines = 1
                            )
                            Text(
                                text = activeTrack.title,
                                color = Color.White, // on artwork
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    activeTrack.album.isNotBlank() -> {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "FROM ALBUM",
                                style = AuraType.Eyebrow,
                                color = Color.White.copy(alpha = 0.7f), // on artwork
                                maxLines = 1
                            )
                            Text(
                                text = activeTrack.album,
                                color = Color.White, // on artwork
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    else -> Spacer(Modifier.weight(1f))
                }
                // A dropdown anchors to its parent, so it gets its own Box around
                // the button. As a direct child of the full-width row it opened
                // at the far left edge rather than under the button.
                Box {
                    IconButton(onClick = { showMoreMenu = true }) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "More options",
                            tint = Color.White, // on artwork
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        containerColor = AuraMenu,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        // Read only here, inside the menu content, so the
                        // once-a-second sleep-timer tick re-composes the open
                        // menu alone and not the whole player.
                        val remaining = sleepTimerState.value
                        Text(
                            text = "SLEEP TIMER",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = AuraTextSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                        FlowRow(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SleepTimerOptions.forEach { minutes ->
                                val isSelected = if (minutes == null) {
                                    remaining == null
                                } else {
                                    remaining != null &&
                                        remaining > (minutes - 1) * 60_000L &&
                                        remaining <= minutes * 60_000L
                                }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        viewModel.setSleepTimer(minutes)
                                        showMoreMenu = false
                                    },
                                    label = {
                                        Text(minutes?.let { "$it min" } ?: "Off")
                                    }
                                )
                            }
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Player settings", color = AuraTextPrimary) },
                            onClick = {
                                showMoreMenu = false
                                onSettings()
                            }
                        )
                        HorizontalDivider()
                        TrackContextMenuItems(
                            track = activeTrack,
                            viewModel = viewModel,
                            onAddToPlaylist = {
                                showMoreMenu = false
                                showAddToPlaylist = true
                            },
                            downloadState = downloadStates[activeTrack.id],
                            isDownloaded = downloadedEntries.any { it.track.id == activeTrack.id },
                            onDismiss = { showMoreMenu = false }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Crossfade(
                targetState = showLyrics,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                animationSpec = tween(Motion.Standard, easing = Motion.StandardEasing),
                label = "playerStage"
            ) { lyricsMode ->
                if (lyricsMode) {
                    key(activeTrack.id) {
                        LyricsStage(
                            lyrics = lyrics,
                            activeLineState = activeLineState,
                            isLoading = lyricsLoading,
                            durationMs = durationMs,
                            onSeek = { viewModel.seekTo(it) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    // Artwork branch, reproducing the 1.18 stage in the weighted slot.
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .aspectRatio(1f)
                                .graphicsLayer {
                                    scaleX = paneScale
                                    scaleY = paneScale
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            TrackArtwork(
                                url = activeTrack.albumArt,
                                modifier = Modifier.fillMaxSize()
                                    .shadow(
                                        18.dp,
                                        RoundedCornerShape(20.dp),
                                        ambientColor = AuraShadow,
                                        spotColor = AuraShadow
                                    ),
                                cornerRadius = 20.dp
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        // Live spectrum driven by the audio tap in the player's sink. The
                        // bars live in their own composable so the 60 fps draw loop never
                        // touches this file's other state. Height deliberately small: it
                        // should read as the song breathing, not a screensaver.
                        LiveSpectrumBars(
                            tapper = viewModel.spectrumTapper,
                            isPlaying = isPlaying,
                            accentColor = Color.White, // on artwork
                            reducedMotion = rememberReducedMotion(),
                            modifier = Modifier.fillMaxWidth().height(36.dp)
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeTrack.title,
                        style = AuraType.PlayerTitle,
                        color = Color.White, // on artwork
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = activeTrack.artist,
                        color = Color.White.copy(alpha = 0.8f), // on artwork
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val liked = likedTracks.any { it.id == activeTrack.id }
                IconButton(onClick = { viewModel.toggleLikeTrack(activeTrack) }) {
                    Icon(
                        imageVector = if (liked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (liked) "Unlike" else "Like",
                        tint = if (liked) AuraAccent else Color.White.copy(alpha = 0.8f), // on artwork
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            PlayerDownloadProgress(trackId = activeTrack.id, states = viewModel.downloadStates)

            Spacer(modifier = Modifier.height(20.dp))

            // The seek bar and the elapsed-time label are the only things on
            // this screen that change on a playback tick, so they live in their
            // own composable with the scrub state inside it. Inlined here, every
            // tick invalidated the whole player — including the always-composed
            // queue drawer — just to move a thumb a few pixels.
            SeekSection(
                positionState = positionState,
                durationMs = durationMs,
                isPlaying = isPlaying,
                onSeek = { viewModel.seekTo(it) }
            )

            playbackError?.let { err ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = err,
                    color = AuraError,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth()
                    .auraGlass(RoundedCornerShape(24.dp), onArt = true)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.toggleShuffle() }) {
                        Icon(
                            Icons.Default.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (isShuffle) Color.White else Color.White.copy(alpha = 0.55f), // on artwork
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = { viewModel.previous() }) {
                        Icon(
                            Icons.Default.SkipPrevious,
                            contentDescription = "Previous",
                            tint = Color.White, // on artwork
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    FloatingActionButton(
                        onClick = { viewModel.togglePlay() },
                        containerColor = Color.White, // on artwork
                        contentColor = AuraOnArtInk,
                        shape = CircleShape,
                        modifier = Modifier.size(56.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = AuraOnArtInk,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    IconButton(onClick = { viewModel.next() }) {
                        Icon(
                            Icons.Default.SkipNext,
                            contentDescription = "Next",
                            tint = Color.White, // on artwork
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    IconButton(onClick = { viewModel.cycleRepeat() }) {
                        Icon(
                            imageVector = if (repeatMode == PlaybackRepeatMode.ONE) {
                                Icons.Default.RepeatOne
                            } else {
                                Icons.Default.Repeat
                            },
                            contentDescription = "Repeat",
                            tint = if (repeatMode != PlaybackRepeatMode.OFF) Color.White else Color.White.copy(alpha = 0.55f), // on artwork
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showLyrics = !showLyrics }) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .then(
                                if (showLyrics) {
                                    Modifier
                                        .background(
                                            Color.White.copy(alpha = 0.16f), // on artwork
                                            CircleShape
                                        )
                                        .border(1.dp, AuraGlassBorder, CircleShape)
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lyrics,
                            contentDescription = if (showLyrics) "Hide lyrics" else "Show lyrics",
                            tint = Color.White, // on artwork
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(onClick = { viewModel.setQueueOpen(true) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "Queue",
                        tint = Color.White, // on artwork
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        // Rendered *inside* the player's layer. The shell owns its own copy, but
        // that one sits below the full-screen player in the z-order, so reusing
        // it here would open the panel behind the player and look like nothing
        // happened. MainScaffold suppresses its copy while the player is
        // expanded, so only one of the two is ever composed.
        QueueDrawer(
            viewModel = viewModel,
            isOpen = isQueueOpen,
            onDismiss = { viewModel.setQueueOpen(false) },
            modifier = Modifier.fillMaxSize()
        )
    }

    if (showAddToPlaylist) {
        AddToPlaylistDialog(
            viewModel = viewModel,
            track = activeTrack,
            onDismiss = { showAddToPlaylist = false }
        )
    }
}

/**
 * Shows the active track's download progress under the player's title row.
 *
 * Collects the download-state flow itself so the 600 ms progress ticks
 * recompose only this leaf and never the whole player; when the track is not
 * downloading it returns before emitting, leaving the existing spacing intact.
 */
@Composable
private fun PlayerDownloadProgress(
    trackId: String,
    states: StateFlow<Map<String, DownloadManager.State>>
) {
    val downloadStates by states.collectAsState()
    val downloading = downloadStates[trackId] as? DownloadManager.State.Downloading ?: return

    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Download,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Downloading",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp,
                maxLines = 1
            )
            Spacer(Modifier.width(10.dp))
            AuraProgressBar(
                progress = DownloadProgressFormat.fraction(downloading.progress),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.28f),
                modifier = Modifier.weight(1f).height(3.dp)
            )
            val label = DownloadProgressFormat.label(downloading.progress)
            if (label != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    label,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.widthIn(min = 34.dp)
                )
            }
        }
    }
}

/**
 * Paints the system bars with the player's artwork colour (dark icons off)
 * while the player is open, in either theme. On dispose it restores the active
 * Aura palette's `bg` and icon polarity. Mirrors the pattern in
 * `ui/theme/Theme.kt`.
 */
@Composable
private fun PlayerSystemBars(background: Color) {
    val view = LocalView.current
    val palette = LocalAuraPalette.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = background.toArgb()
            window.navigationBarColor = background.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        DisposableEffect(palette) {
            onDispose {
                val window = (view.context as Activity).window
                window.statusBarColor = palette.bg.toArgb()
                window.navigationBarColor = palette.bg.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !palette.isDark
                controller.isAppearanceLightNavigationBars = !palette.isDark
            }
        }
    }
}

/** Minute choices offered by the sleep timer. `null` is the "off" entry. */
private val SleepTimerOptions = listOf<Int?>(null, 5, 15, 30, 45, 60)

@Composable
private fun LyricsStage(
    lyrics: List<LyricLine>,
    activeLineState: State<Int>,
    isLoading: Boolean,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val lyricsKeyed = remember(lyrics) { LazyKeys.withOccurrence(lyrics) { it.id } }
    val reducedMotion = rememberReducedMotion()
    val fallbackHeightPx = with(LocalDensity.current) {
        (32.sp.toPx() + 24.dp.toPx()).toInt()
    }
    // Manual browsing pauses follow; it resumes on a line tap or the pill.
    // `followActive` resets to true on entering lyrics mode (the Crossfade
    // disposes this branch when lyrics close) and on track change
    // (`key(activeTrack.id)` recreates this composable).
    val scope = rememberCoroutineScope()
    var followActive by remember { mutableStateOf(true) }
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isDragged) { if (isDragged) followActive = false }
    val showCurrentLine by remember(lyrics, activeLineState, followActive) {
        derivedStateOf { !followActive && activeLineState.value in lyrics.indices }
    }

    // Each scroll runs in its own child coroutine: LazyListState's scroll mutex
    // cancels an interrupted scroll, and a cancelled child must never be able
    // to kill this long-lived follow collector. The first emission is dropped
    // because the initial placement below already centres the opening line.
    LaunchedEffect(lyrics) {
        if (lyrics.isEmpty()) return@LaunchedEffect
        launch {
            withFrameNanos { }
            val initial = activeLineState.value
            if (initial in lyrics.indices) {
                listState.centreOnItem(initial, animate = false, fallbackHeightPx)
            } else {
                listState.scrollToItem(0)
            }
        }
        snapshotFlow { activeLineState.value }
            .drop(1)
            .collect { idx ->
                if (idx in lyrics.indices && followActive) {
                    launch {
                        withFrameNanos { }
                        listState.centreOnItem(idx, animate = !reducedMotion, fallbackHeightPx)
                    }
                }
            }
    }

    BoxWithConstraints(modifier = modifier) {
        val edgeInset = maxHeight * 0.4f
        when {
            isLoading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color.White, // on artwork
                    strokeWidth = 3.dp
                )
            }
            lyrics.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No lyrics found for this track.",
                    color = Color.White.copy(alpha = LyricsStyle.EmptyAlpha), // on artwork
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().lyricsEdgeFade(),
                    contentPadding = PaddingValues(vertical = edgeInset)
                ) {
                    itemsIndexed(
                        items = lyricsKeyed,
                        key = { _, item -> item.second },
                        contentType = { _, _ -> "lyric" }
                    ) { index, item ->
                        val line = item.first
                        val lineState = lyricLineState(index, activeLineState.value)
                        val isActive = lineState == LyricLineState.ACTIVE
                        Text(
                            text = line.text,
                            color = when (lineState) {
                                LyricLineState.ACTIVE ->
                                    Color.White.copy(alpha = LyricsStyle.ActiveAlpha)
                                LyricLineState.UPCOMING ->
                                    Color.White.copy(alpha = LyricsStyle.UpcomingAlpha)
                                LyricLineState.PAST ->
                                    Color.White.copy(alpha = LyricsStyle.PastAlpha)
                            }, // on artwork
                            fontSize = if (isActive) 26.sp else 20.sp,
                            lineHeight = if (isActive) 32.sp else 27.sp,
                            fontWeight = when (lineState) {
                                LyricLineState.ACTIVE -> FontWeight.ExtraBold
                                LyricLineState.UPCOMING -> FontWeight.SemiBold
                                LyricLineState.PAST -> FontWeight.Medium
                            },
                            letterSpacing = if (isActive) (-0.3).sp else 0.sp,
                            textAlign = TextAlign.Start,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClickLabel = "Jump to this line") {
                                    followActive = true
                                    onSeek(lyricSeekTargetMs(line.time, durationMs))
                                    scope.launch {
                                        withFrameNanos { }
                                        listState.centreOnItem(index, animate = !reducedMotion, fallbackHeightPx)
                                    }
                                }
                                .defaultMinSize(minHeight = 48.dp)
                                .padding(vertical = 12.dp)
                        )
                    }
                }
                AnimatedVisibility(
                    visible = showCurrentLine,
                    enter = fadeIn(tween(Motion.Standard)),
                    exit = fadeOut(tween(Motion.Quick)),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                ) {
                    CurrentLinePill(onClick = {
                        followActive = true
                        val idx = activeLineState.value
                        if (idx in lyrics.indices) {
                            scope.launch {
                                withFrameNanos { }
                                listState.centreOnItem(idx, animate = !reducedMotion, fallbackHeightPx)
                            }
                        }
                    })
                }
            }
        }
    }
}

@Composable
private fun CurrentLinePill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClickLabel = "Jump to current line", onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .auraGlass(RoundedCornerShape(50), onArt = true)
                .height(36.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Default.MyLocation,
                contentDescription = null,
                tint = Color.White, // on artwork
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Current line",
                color = Color.White, // on artwork
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Puts [index]'s vertical centre at the viewport centre. Nearby lines use
 * measured layout info; a far target is first landed near the centre using
 * [fallbackHeightPx], then corrected against its measured height next frame.
 */
private suspend fun LazyListState.centreOnItem(
    index: Int,
    animate: Boolean,
    fallbackHeightPx: Int
) {
    val viewport = layoutInfo.viewportSize.height
    if (viewport <= 0) return
    if (layoutInfo.visibleItemsInfo.none { it.index == index }) {
        scrollToItem(index, -((viewport - fallbackHeightPx) / 2))
        withFrameNanos { }
    }
    val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return
    val delta = (item.offset + item.size / 2f) - viewport / 2f
    if (kotlin.math.abs(delta) < 1f) return
    if (animate) {
        animateScrollBy(
            delta,
            tween(LyricsStyle.ScrollMillis, easing = Motion.StandardEasing)
        )
    } else {
        scrollBy(delta)
    }
}

/**
 * Real alpha fade at the top/bottom 56 dp of the list: an offscreen layer and
 * a vertical `DstIn` mask reveal whatever backdrop sits behind the stage.
 */
private fun Modifier.lyricsEdgeFade(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val fade = (LyricsStyle.EdgeFadeDp.dp.toPx() / size.height.coerceAtLeast(1f))
            .coerceIn(0f, 0.25f)
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                fade to Color.Black,
                1f - fade to Color.Black,
                1f to Color.Transparent
            ),
            blendMode = BlendMode.DstIn
        )
    }

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}

/**
 * The seek bar plus its elapsed-time label, and the only two things on this
 * screen that change on a playback tick.
 *
 * They are isolated here so that a tick invalidates this composable and nothing
 * else. Before, the position was read at the top of [FullScreenPlayer], so every
 * tick re-composed the entire screen — top bar, dropdown, artwork, lyric pane,
 * control row and the always-composed queue drawer — just to move a thumb a few
 * pixels. The scrub state lives here too, which is what keeps it out of the
 * parent's scope.
 */
@Composable
private fun SeekSection(
    positionState: State<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit
) {
    var scrubPosition by remember { mutableStateOf<Float?>(null) }

    val sliderMax = if (durationMs > 0) durationMs.toFloat() else 1f
    val displayMs = scrubPosition?.toLong() ?: positionState.value

    PixelSquigglySlider(
        value = displayMs.toFloat().coerceIn(0f, sliderMax),
        onValueChange = { scrubPosition = it },
        onValueChangeFinished = {
            scrubPosition?.let { onSeek(it.toLong()) }
            scrubPosition = null
        },
        valueRange = 0f..sliderMax,
        isPlaying = isPlaying,
        activeColor = Color.White, // on artwork
        inactiveColor = Color.White.copy(alpha = 0.3f) // on artwork
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Text compares its String argument, so when the tick lands inside the
        // same second the label is skipped rather than re-measured.
        Text(
            text = formatTime(displayMs),
            style = AuraType.Duration,
            color = Color.White.copy(alpha = 0.8f) // on artwork
        )
        Text(
            text = formatTime(durationMs),
            style = AuraType.Duration,
            color = Color.White.copy(alpha = 0.8f) // on artwork
        )
    }
}

@Composable
fun PixelSquigglySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    activeColor: Color = Color.White, // on artwork
    inactiveColor: Color = Color.White.copy(alpha = 0.3f) // on artwork
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveTransition")
    // Deliberately held as a State instead of read with `by`. The value is only
    // consumed inside the Canvas draw lambda below, so the 60 fps wave
    // animation invalidates the draw phase alone. Reading it here in
    // composition re-composed this slider on every frame of the wave.
    val phaseState: State<Float> = if (isPlaying) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phaseAnim"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    // Reused across frames instead of reallocated. The wave is redrawn up to 60
    // times a second while playing, so `Path()` per frame was 60 short-lived
    // objects a second for no reason.
    val wavePath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(24.dp)) {
            val range = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
            val progressFraction = ((value - valueRange.start) / range).coerceIn(0f, 1f)
            val progressX = progressFraction * size.width
            val midY = size.height / 2f
            val stroke = 3.dp.toPx()
            val thumbRadius = 6.dp.toPx()
            val amp = if (isPlaying) 3.5.dp.toPx() else 0f
            val wavelength = 24.dp.toPx()
            val pi2 = (Math.PI * 2.0).toFloat()
            val phase = phaseState.value

            // Inactive straight track
            if (progressX < size.width) {
                drawLine(
                    color = inactiveColor,
                    start = Offset(progressX, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }

            if (progressX > 0f) {
                if (amp == 0f) {
                    // Paused: zero amplitude means the "wave" is a straight
                    // line, so skip the path walk entirely.
                    drawLine(
                        color = activeColor,
                        start = Offset(0f, midY),
                        end = Offset(progressX, midY),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color.White, // on artwork
                        radius = thumbRadius,
                        center = Offset(progressX, midY)
                    )
                } else {
                    // Six samples per wavelength instead of one every 4 px. At a
                    // 24 dp wavelength the old step worked out at roughly 17
                    // points per period — about 3x more line segments than a
                    // 3 dp stroke can resolve. That detail was invisible and
                    // paid for on every frame of the animation.
                    wavePath.reset()
                    wavePath.moveTo(0f, midY)
                    val step = (wavelength / 6f).coerceAtLeast(1f)
                    var x = 0f
                    while (x <= progressX) {
                        wavePath.lineTo(
                            x,
                            midY + kotlin.math.sin((x / wavelength) * pi2 - phase) * amp
                        )
                        x += step
                    }
                    wavePath.lineTo(
                        progressX,
                        midY + kotlin.math.sin((progressX / wavelength) * pi2 - phase) * amp
                    )
                    drawPath(
                        path = wavePath,
                        color = activeColor,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )

                    // Pixel Slider Thumb
                    drawCircle(
                        color = Color.White, // on artwork
                        radius = thumbRadius,
                        center = Offset(
                            progressX,
                            midY + kotlin.math.sin((progressX / wavelength) * pi2 - phase) * amp
                        )
                    )
                }
            }
        }

        // Invisible native Slider overlay for silky touch scrub gestures
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(0f)
        )
    }
}
