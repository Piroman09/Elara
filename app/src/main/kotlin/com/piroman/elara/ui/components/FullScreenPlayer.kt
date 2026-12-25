package com.piroman.elara.ui.components

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.piroman.elara.playback.RepeatMode as PlaybackRepeatMode
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.theme.AuraAccent
import com.piroman.elara.ui.theme.AuraError
import com.piroman.elara.ui.theme.AuraMenu
import com.piroman.elara.ui.theme.AuraOnArtInk
import com.piroman.elara.ui.theme.AuraShadow
import com.piroman.elara.ui.theme.AuraTextPrimary
import com.piroman.elara.ui.theme.AuraTextSecondary
import com.piroman.elara.ui.theme.AuraType
import com.piroman.elara.ui.theme.LocalAuraPalette
import com.piroman.elara.ui.theme.Motion
import com.piroman.elara.ui.theme.rememberArtworkColors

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

    // The player is an overlay, not a navigation destination, so the system
    // back gesture would otherwise pop the screen *behind* it and leave the
    // player stranded on top of the previous destination.
    //
    // The queue is a layer *inside* the player, so back has to unwind it first —
    // a single handler would throw away the queue and the player together. The
    // two are mutually exclusive rather than stacked, because only the
    // last-registered *enabled* handler ever receives the event.
    BackHandler(enabled = isQueueOpen) { viewModel.setQueueOpen(false) }
    BackHandler(enabled = !isQueueOpen) { onDismiss() }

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
                if (activeTrack.album.isNotBlank()) {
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
                } else {
                    Spacer(Modifier.weight(1f))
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

            Spacer(modifier = Modifier.weight(1f))

            // Cross-faded rather than swapped instantly. Both panes fill the
            // same square, and that is what makes this clean — a cross-fade
            // between children of different sizes re-lays-out mid-transition
            // and reads as a jump, not a fade.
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
                Crossfade(
                    targetState = showLyrics,
                    animationSpec = tween(Motion.Standard, easing = Motion.StandardEasing),
                    label = "playerPane"
                ) { lyricsMode ->
                    if (lyricsMode) {
                        LyricsPane(
                            lyrics = lyrics,
                            activeLineState = activeLineState,
                            isLoading = lyricsLoading,
                            modifier = Modifier.fillMaxSize()
                                .auraGlass(RoundedCornerShape(20.dp), onArt = true)
                                .padding(16.dp)
                        )
                    } else {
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
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live spectrum driven by the audio tap in the player's sink. The
            // bars live in their own composable so the 60 fps draw loop never
            // touches this file's other state. Height deliberately small: it
            // should read as the song breathing, not a screensaver.
            val reducedMotion = rememberReducedMotion()
            LiveSpectrumBars(
                tapper = viewModel.spectrumTapper,
                isPlaying = isPlaying,
                accentColor = Color.White, // on artwork
                reducedMotion = reducedMotion,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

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
                    Icon(
                        imageVector = Icons.Default.Lyrics,
                        contentDescription = "Lyrics",
                        tint = if (showLyrics) AuraAccent else Color.White, // on artwork
                        modifier = Modifier.size(20.dp)
                    )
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
private fun LyricsPane(
    lyrics: List<com.piroman.elara.data.model.LyricLine>,
    activeLineState: State<Int>,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    // Lazy keys: identity **plus an occurrence suffix**, never the bare id.
    //
    // The id here is the line's timestamp (see the LRC parsers), and two lines
    // can share one: bilingual LRC files carry the original and the translation
    // under the same `[mm:ss.xx]` marker, and repeated markers appear in
    // hand-edited files. A duplicate key crashes the list.
    //
    // Safe to re-key because `line.id` is used for nothing else — the active
    // line is tracked by *index* (`activeLineState`), not looked up by id.
    val lyricsKeyed = remember(lyrics) { LazyKeys.withOccurrence(lyrics) { it.id } }

    // Keep the active line in view. Reads the State rather than a plain Int, so
    // the playback tick arrives here as a snapshot-flow emission instead of a
    // recomposition of the pane. `snapshotFlow` already de-duplicates, so
    // `distinctUntilChanged` is now redundant and has been dropped with it.
    LaunchedEffect(listState, activeLineState) {
        snapshotFlow { activeLineState.value }
            .collect { idx ->
                if (idx >= 0) {
                    runCatching {
                        listState.animateScrollToItem(
                            index = (idx - 2).coerceAtLeast(0),
                            scrollOffset = 0
                        )
                    }
                }
            }
    }

    if (isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                color = Color.White, // on artwork
                strokeWidth = 3.dp
            )
        }
    } else if (lyrics.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "No lyrics found for this track.",
                color = Color.White.copy(alpha = 0.6f), // on artwork
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize()
        ) {
            itemsIndexed(
                items = lyricsKeyed,
                key = { _, item -> item.second },
                contentType = { _, _ -> "lyric" }
            ) { index, item ->
                val line = item.first
                // A plain swap instead of animateColorAsState + animateFloatAsState
                // + Modifier.scale(). The scale was the expensive part: it wraps a
                // full-width Text in its own graphics layer, and two rows
                // rebuilt that layer on every active-line change. Bold + full
                // opacity is just as legible at zero per-frame cost.
                val isActive = index == activeLineState.value
                Text(
                    text = line.text,
                    color = if (isActive) Color.White else Color.White.copy(alpha = 0.6f), // on artwork
                    fontSize = if (isActive) 18.sp else 15.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            }
        }
    }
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
