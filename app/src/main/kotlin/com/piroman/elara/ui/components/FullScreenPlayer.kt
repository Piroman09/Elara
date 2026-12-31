package com.piroman.elara.ui.components

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.piroman.elara.data.download.DownloadManager
import com.piroman.elara.data.download.DownloadProgressFormat
import com.piroman.elara.data.model.LyricLine
import com.piroman.elara.data.model.Track
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.lyriccard.LyricCardRules
import com.piroman.elara.ui.lyriccard.LyricShareRequest
import com.piroman.elara.ui.lyriccard.LyricShareSheet
import com.piroman.elara.ui.theme.BackdropKind
import com.piroman.elara.ui.theme.ElaraTheme
import com.piroman.elara.ui.theme.Motion
import com.piroman.elara.ui.theme.PlayerArtworkScrimStops
import com.piroman.elara.ui.theme.playerBackdrop
import com.piroman.elara.ui.theme.rememberPlayerBackdrop
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Transport + utility stay pinned at the bottom, matching lyrics mode. In
 * normal mode the artwork/info/seek stack is centered in the remaining area
 * below the 48 dp handle strip. [PlayerNormalNonArtHeight] is that fixed space
 * excluding artwork: 48 dp handle strip + 136 dp bottom controls (64 dp
 * transport + 12 dp gap + 60 dp utility) + 155 dp info/seek stack = 339 dp.
 */
private val PlayerNormalNonArtHeight = 339.dp
private val PlayerHandleStripHeight = 48.dp
private val PlayerPlaybackErrorReserve = 56.dp
private val PlayerTransportBottomGap = 12.dp
private val PlayerStageGap = 32.dp
private val PlayerInfoMargin = 30.dp
private val PlayerDismissThreshold = 120.dp
private val PlayerFlingThreshold = 400.dp
private val PlayerArtworkBlurRadius = 48.dp
private const val PlayerArtworkBlurSamplePx = 64
private const val PlayerArtworkBlurOverscan = 1.2f

/**
 * Full-screen Now Playing overlay. Drawn over the shell with no tab bar or
 * mini player; the backdrop is a blurred copy of the current artwork over the
 * full-bleed §3.2 player gradient fallback.
 */
@Composable
fun FullScreenPlayer(
    viewModel: MainViewModel,
    onDismiss: () -> Unit,
    onSettings: () -> Unit,
    onOpenArtist: (String, Track) -> Unit
) {
    val track by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val lyrics by viewModel.currentLyrics.collectAsState()
    val lyricsLoading by viewModel.isLyricsLoading.collectAsState()
    val playbackError by viewModel.playbackError.collectAsState()
    val isQueueOpen by viewModel.isQueueOpen.collectAsState()

    var showLyrics by remember { mutableStateOf(false) }
    var showPlaybackSheet by remember { mutableStateOf(false) }
    var lyricShareRequest by remember { mutableStateOf<LyricShareRequest?>(null) }
    var visualizerOn by rememberSaveable { mutableStateOf(false) }

    val activeTrack = track ?: return
    val albumArt = activeTrack.albumArt

    val colors = ElaraTheme.colors
    val backdrop = rememberPlayerBackdrop(albumArt, BackdropKind.NOW_PLAYING)
    val upNextBackdrop = rememberPlayerBackdrop(albumArt, BackdropKind.UP_NEXT)
    val lyricsScrimAlpha by animateFloatAsState(
        targetValue = if (showLyrics) LyricsStyle.ScrimAlpha else 0f,
        animationSpec = tween(180),
        label = "lyricsScrim"
    )
    val navigationBackground = if (isQueueOpen) {
        upNextBackdrop.bottom
    } else {
        lerp(backdrop.bottom, Color.Black, lyricsScrimAlpha)
    }
    PlayerSystemBars(navigationBackground = navigationBackground)

    BackHandler(enabled = true) {
        when {
            lyricShareRequest != null -> lyricShareRequest = null
            isQueueOpen -> viewModel.setQueueOpen(false)
            showLyrics -> showLyrics = false
            showPlaybackSheet -> showPlaybackSheet = false
            else -> onDismiss()
        }
    }

    val density = LocalDensity.current
    val statusBarHeight = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
    val dismissThresholdPx = with(density) { PlayerDismissThreshold.toPx() }
    val flingThresholdPx = with(density) { PlayerFlingThreshold.toPx() }

    var swipeDistance by remember { mutableFloatStateOf(0f) }
    val dismissDragState = rememberDraggableState { delta -> swipeDistance += delta }
    // Enabled in both modes: the lyrics LazyColumn consumes vertical drags
    // first (child takes precedence), while drags on the handle, artwork,
    // title and controls still collapse the player. The handle strip's click
    // target handles taps.
    val rootDragModifier = if (!isQueueOpen) {
        Modifier.draggable(
            state = dismissDragState,
            orientation = Orientation.Vertical,
            onDragStarted = { swipeDistance = 0f },
            onDragStopped = { velocity ->
                if (swipeDistance > dismissThresholdPx || velocity > flingThresholdPx) {
                    onDismiss()
                }
            }
        )
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .playerBackdrop(backdrop)
            .then(rootDragModifier)
    ) {
        // Blurred current artwork replaces the flat gradient in normal mode.
        // Fading it out while lyrics open keeps the approved full-screen lyrics
        // surface and its scrim visually unchanged.
        if (albumArt.isNotBlank()) {
            val artworkBackdropAlpha =
                1f - (lyricsScrimAlpha / LyricsStyle.ScrimAlpha).coerceIn(0f, 1f)
            ArtworkBlurredBackdrop(
                albumArt = albumArt,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = artworkBackdropAlpha }
            )
        }

        // Light theme: a 10% dark band behind the status bar keeps the white
        // system icons legible over the dusty-rose top of the backdrop.
        if (!colors.isDark) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(statusBarHeight + 16.dp)
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.10f))
            )
        }

        // Lyrics mode takes over the whole screen: one scrim behind both the
        // scrolling lyrics and the bottom transport/utility rows.
        if (lyricsScrimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = lyricsScrimAlpha))
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val errorReserve = if (playbackError != null) {
                PlayerPlaybackErrorReserve
            } else {
                0.dp
            }
            val artSize = minOf(
                330.dp,
                (maxWidth - 60.dp).coerceAtLeast(120.dp),
                (maxHeight - PlayerNormalNonArtHeight - errorReserve).coerceAtLeast(120.dp)
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Crossfade(
                    targetState = showLyrics,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    animationSpec = tween(180),
                    label = "playerStage"
                ) { lyricsMode ->
                    if (lyricsMode) {
                        // Lyrics stage is unchanged: full height above the
                        // bottom-pinned transport + utility rows.
                        Box(modifier = Modifier.fillMaxSize()) {
                            key(activeTrack.id) {
                                LyricsStage(
                                    lyrics = lyrics,
                                    isLoading = lyricsLoading,
                                    positionFlow = viewModel.positionMs,
                                    durationFlow = viewModel.durationMs,
                                    onSeek = { viewModel.seekTo(it) },
                                    onShareLine = { lineIndex ->
                                        lyricShareRequest = LyricShareRequest(
                                            track = activeTrack,
                                            lyrics = lyrics,
                                            lineIndex = lineIndex
                                        )
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (visualizerOn) {
                                LiveSpectrumBars(
                                    tapper = viewModel.spectrumTapper,
                                    isPlaying = isPlaying,
                                    accentColor = Color.White,
                                    reducedMotion = rememberReducedMotion(),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(36.dp)
                                )
                            }
                        }
                    } else {
                        // Normal mode: center artwork/info/seek in the space
                        // between the handle strip and the pinned bottom controls.
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = PlayerHandleStripHeight),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(modifier = Modifier.size(artSize)) {
                                NowPlayingArtwork(
                                    albumArt = albumArt,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (visualizerOn) {
                                    LiveSpectrumBars(
                                        tapper = viewModel.spectrumTapper,
                                        isPlaying = isPlaying,
                                        accentColor = Color.White,
                                        reducedMotion = rememberReducedMotion(),
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .height(36.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(PlayerStageGap))

                            Text(
                                text = activeTrack.title,
                                style = ElaraTheme.type.playerTitle,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayerInfoMargin)
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            val rawArtist = activeTrack.artist.orEmpty()
                            val hasArtist = rawArtist.trim().isNotEmpty()
                            Text(
                                text = rawArtist,
                                style = ElaraTheme.type.playerArtist,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayerInfoMargin)
                                    .then(
                                        if (hasArtist) {
                                            Modifier.clickable(
                                                role = Role.Button,
                                                onClickLabel = "Open artist"
                                            ) {
                                                onOpenArtist(rawArtist.trim(), activeTrack)
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayerInfoMargin)
                            ) {
                                PlayerDownloadProgress(
                                    trackId = activeTrack.id,
                                    states = viewModel.downloadStates
                                )
                            }

                            // 15 dp here plus the 13 dp from the 32 dp hit target's
                            // top edge to the 6 dp bar centre the visible bar 28 dp
                            // below the artist line box (spec §5.9 gap ≈28–30 dp).
                            Spacer(modifier = Modifier.height(15.dp))

                            SeekSection(
                                positionFlow = viewModel.positionMs,
                                durationFlow = viewModel.durationMs,
                                onSeek = { viewModel.seekTo(it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = PlayerInfoMargin)
                            )
                        }
                    }
                }

                // Three utility tabs and transport remain pinned at the bottom
                // in both modes, exactly as before the normal-layout centering.
                PlayerBottomControls(
                    playing = isPlaying,
                    playbackError = playbackError,
                    onPrevious = { viewModel.previous() },
                    onPlayPause = { viewModel.togglePlay() },
                    onNext = { viewModel.next() },
                    showLyrics = showLyrics,
                    onLyrics = { showLyrics = !showLyrics },
                    onMore = { showPlaybackSheet = true },
                    onUpNext = { viewModel.setQueueOpen(true) }
                )
            }

            // Overlay strip (48 dp touch target) pinned over the top of content.
            // Taps collapse; vertical drags (including dragging the handle) are
            // handled by the root draggable above, except over the lyrics list
            // where its own scroll takes precedence.
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(PlayerHandleStripHeight)
                    .semantics { contentDescription = "Collapse player" }
                    .clickable(
                        role = Role.Button,
                        onClick = onDismiss
                    )
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 12.dp)
                        .size(width = 40.dp, height = 5.dp)
                        .clip(RoundedCornerShape(2.5.dp))
                        .background(Color.White.copy(alpha = 0.70f))
                )
            }
        }

        // Up Next is a full-screen layer inside the player overlay with its
        // own Up Next backdrop variant; Back closes it before anything else.
        AnimatedVisibility(
            visible = isQueueOpen,
            enter = slideInVertically(tween(Motion.Expressive)) { it } +
                fadeIn(tween(Motion.Expressive)),
            exit = slideOutVertically(tween(Motion.Standard)) { it } +
                fadeOut(tween(Motion.Standard)),
            modifier = Modifier.fillMaxSize()
        ) {
            UpNextScreen(
                viewModel = viewModel,
                onClose = { viewModel.setQueueOpen(false) },
                modifier = Modifier.fillMaxSize(),
                onOpenArtist = onOpenArtist
            )
        }
    }

    if (showPlaybackSheet) {
        PlaybackSheet(
            viewModel = viewModel,
            track = activeTrack,
            visualizerOn = visualizerOn,
            onVisualizerChange = { visualizerOn = it },
            onDismiss = { showPlaybackSheet = false },
            onSettings = {
                showPlaybackSheet = false
                onSettings()
            }
        )
    }

    lyricShareRequest?.let { request ->
        LyricShareSheet(
            request = request,
            onDismissRequest = { lyricShareRequest = null }
        )
    }
}

/**
 * Full-bleed blurred copy of the current cover with a contrast-safe dark
 * scrim. Loading a tiny sample keeps the blur cheap and smooth; on API < 31
 * (where Compose's blur is a no-op) the scaled sample still reads as a soft
 * color wash, and the base gradient remains underneath for missing/failed art.
 */
@Composable
private fun ArtworkBlurredBackdrop(
    albumArt: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val request = remember(albumArt) {
        ImageRequest.Builder(context)
            .data(albumArt)
            .size(PlayerArtworkBlurSamplePx, PlayerArtworkBlurSamplePx)
            .allowHardware(false)
            .build()
    }
    Box(modifier = modifier) {
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.High,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = PlayerArtworkBlurOverscan
                    scaleY = PlayerArtworkBlurOverscan
                }
                .blur(
                    radius = PlayerArtworkBlurRadius,
                    edgeTreatment = BlurredEdgeTreatment.Unbounded
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(*PlayerArtworkScrimStops))
        )
    }
}

@Composable
private fun NowPlayingArtwork(
    albumArt: String?,
    modifier: Modifier = Modifier
) {
    val colors = ElaraTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .then(
                if (!colors.isDark) {
                    Modifier.shadow(
                        elevation = 28.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.30f),
                        spotColor = Color.Black.copy(alpha = 0.30f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF7A4B52), Color(0xFF3B232A))
                )
            )
    ) {
        if (!albumArt.isNullOrBlank()) {
            AsyncImage(
                model = albumArt,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * 1.21.0 download progress directly under the artist. Collects the download
 * state itself so progress ticks only recompose this leaf; emits nothing when
 * the current track is not downloading, reserving no idle space.
 */
@Composable
private fun PlayerDownloadProgress(
    trackId: String,
    states: StateFlow<Map<String, DownloadManager.State>>
) {
    val downloadStates by states.collectAsState()
    val downloading = downloadStates[trackId] as? DownloadManager.State.Downloading ?: return

    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Downloading",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(10.dp))
            ThinProgressBar(
                fraction = DownloadProgressFormat.fraction(downloading.progress),
                fillColor = Color.White,
                trackColor = Color.White.copy(alpha = 0.24f),
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp)
            )
            val label = DownloadProgressFormat.label(downloading.progress)
            if (label != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = ElaraTheme.type.progressLabel,
                    color = Color.White,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier.widthIn(min = 34.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
    }
}

/**
 * Seek bar plus elapsed/remaining labels. The only leaf (besides the lyric
 * follow state) that reads the playback tick; the scrub preview stays local
 * and commits once on release.
 */
@Composable
private fun SeekSection(
    positionFlow: StateFlow<Long>,
    durationFlow: StateFlow<Long>,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val positionState = positionFlow.collectAsState()
    val durationMs by durationFlow.collectAsState()
    var scrubFraction by remember { mutableStateOf<Float?>(null) }

    val safeDuration = durationMs.coerceAtLeast(0L)
    val rawPosition = scrubFraction?.let { (it * safeDuration).toLong() } ?: positionState.value
    val displayMs = if (safeDuration > 0L) {
        rawPosition.coerceIn(0L, safeDuration)
    } else {
        rawPosition.coerceAtLeast(0L)
    }
    val fraction = if (safeDuration > 0L) {
        (displayMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val remainingMs = if (safeDuration > 0L) {
        (safeDuration - displayMs).coerceAtLeast(0L)
    } else {
        0L
    }

    Column(modifier = modifier) {
        PlayerSeekBar(
            fraction = fraction,
            dragging = scrubFraction != null,
            onScrub = { value -> if (safeDuration > 0L) scrubFraction = value },
            onScrubFinished = {
                val pending = scrubFraction
                scrubFraction = null
                if (pending != null && safeDuration > 0L) {
                    onSeek((pending * safeDuration).toLong())
                }
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatClock(displayMs),
                style = ElaraTheme.type.playerTime,
                color = Color.White.copy(alpha = 0.90f)
            )
            Text(
                text = "-${formatClock(remainingMs)}",
                style = ElaraTheme.type.playerTime,
                color = Color.White.copy(alpha = 0.90f)
            )
        }
    }
}

@Composable
private fun PlayerSeekBar(
    fraction: Float,
    dragging: Boolean,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit
) {
    val currentOnScrub by rememberUpdatedState(onScrub)
    val currentOnScrubFinished by rememberUpdatedState(onScrubFinished)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .semantics {
                contentDescription = "Seek bar"
                stateDescription = "${(fraction * 100f).roundToInt()}%"
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = fraction.coerceIn(0f, 1f),
                    range = 0f..1f
                )
                setProgress { target ->
                    val clamped = target.coerceIn(0f, 1f)
                    currentOnScrub(clamped)
                    currentOnScrubFinished()
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val width = size.width.toFloat()
                    if (width <= 0f) return@awaitEachGesture
                    var lastX = down.position.x
                    var draggingNow = false
                    var cancelled = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        lastX = change.position.x
                        if (!draggingNow && change.isConsumed) {
                            cancelled = true
                            break
                        }
                        if (!draggingNow &&
                            abs(lastX - down.position.x) > viewConfiguration.touchSlop
                        ) {
                            draggingNow = true
                        }
                        if (draggingNow) {
                            change.consume()
                            currentOnScrub((lastX / width).coerceIn(0f, 1f))
                        }
                        if (!change.pressed) break
                    }
                    if (!draggingNow && !cancelled) {
                        currentOnScrub((down.position.x / width).coerceIn(0f, 1f))
                    }
                    currentOnScrubFinished()
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val barHeight = 6.dp.toPx()
            val top = (size.height - barHeight) / 2f
            val radius = CornerRadius(barHeight / 2f, barHeight / 2f)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.24f),
                topLeft = Offset(0f, top),
                size = Size(size.width, barHeight),
                cornerRadius = radius
            )
            if (fraction > 0f) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(0f, top),
                    size = Size(size.width * fraction, barHeight),
                    cornerRadius = radius
                )
            }
            if (dragging) {
                drawCircle(
                    color = Color.White,
                    radius = 7.dp.toPx(),
                    center = Offset(size.width * fraction, size.height / 2f)
                )
            }
        }
    }
}

@Composable
private fun PlayerBottomControls(
    playing: Boolean,
    playbackError: String?,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    showLyrics: Boolean,
    onLyrics: () -> Unit,
    onMore: () -> Unit,
    onUpNext: () -> Unit
) {
    TransportControls(
        playing = playing && playbackError == null,
        onPrevious = onPrevious,
        onPlayPause = onPlayPause,
        onNext = onNext,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PlayerInfoMargin)
    )

    if (playbackError != null) {
        Spacer(modifier = Modifier.height(8.dp))
        PlaybackErrorPill(message = playbackError)
    }

    Spacer(modifier = Modifier.height(PlayerTransportBottomGap))

    UtilityRow(
        showLyrics = showLyrics,
        onLyrics = onLyrics,
        onMore = onMore,
        onUpNext = onUpNext
    )
}

@Composable
private fun TransportControls(
    playing: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TransportButton(
            icon = ElaraIcons.Previous,
            contentDescription = "Previous",
            iconSize = 48.dp,
            onClick = onPrevious
        )
        TransportButton(
            icon = if (playing) ElaraIcons.Pause else ElaraIcons.Play,
            contentDescription = if (playing) "Pause" else "Play",
            iconSize = 60.dp,
            onClick = onPlayPause
        )
        TransportButton(
            icon = ElaraIcons.Next,
            contentDescription = "Next",
            iconSize = 48.dp,
            onClick = onNext
        )
    }
}

@Composable
private fun RowScope.TransportButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun PlaybackErrorPill(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 30.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.30f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = message,
                style = ElaraTheme.type.rowSubtitle,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UtilityRow(
    showLyrics: Boolean,
    onLyrics: () -> Unit,
    onMore: () -> Unit,
    onUpNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 30.dp, end = 30.dp, bottom = 12.dp)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        UtilityButton(
            label = "Lyrics",
            description = "Lyrics",
            color = if (showLyrics) Color.White else Color.White.copy(alpha = 0.72f),
            onClick = onLyrics
        )
        UtilityButton(
            label = "More",
            description = "More playback options",
            color = Color.White,
            onClick = onMore
        )
        UtilityButton(
            label = "Up Next",
            description = "Up next queue",
            color = Color.White,
            onClick = onUpNext
        )
    }
}

@Composable
private fun UtilityButton(
    label: String,
    description: String,
    color: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = ElaraTheme.type.playerUtility,
            color = color,
            maxLines = 1
        )
    }
}

/**
 * Player system bars (§3.6): transparent status bar with white icons in both
 * themes so the light-theme scrim is visible, plus the backdrop-matched
 * navigation bar. On dispose it restores the normal shell bars: transparent
 * status bar over the page and `chrome` navigation bar.
 */
@Composable
private fun PlayerSystemBars(navigationBackground: Color) {
    val view = LocalView.current
    val palette = ElaraTheme.colors
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = navigationBackground.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        DisposableEffect(palette) {
            onDispose {
                val window = (view.context as Activity).window
                window.statusBarColor = Color.Transparent.toArgb()
                window.navigationBarColor = palette.chrome.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !palette.isDark
                controller.isAppearanceLightNavigationBars = !palette.isDark
            }
        }
    }
}

/**
 * Synced lyrics stage used by the full-screen lyrics mode. The stage fills the
 * space above the pinned transport/utility rows, while the whole-player scrim
 * sits behind it and the controls. All follow/scroll/tap-to-seek behavior is
 * the existing logic; only styling and isolated position collection are new.
 */
@Composable
private fun LyricsStage(
    lyrics: List<LyricLine>,
    isLoading: Boolean,
    positionFlow: StateFlow<Long>,
    durationFlow: StateFlow<Long>,
    onSeek: (Long) -> Unit,
    onShareLine: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val positionState = positionFlow.collectAsState()
    val durationState = durationFlow.collectAsState()
    val activeLineState = remember(lyrics, positionState) {
        derivedStateOf {
            val pos = positionState.value
            if (lyrics.isEmpty()) -1
            else lyrics.indexOfLast { it.time * 1000f <= pos }
        }
    }

    val listState = rememberLazyListState()
    val lyricsKeyed = remember(lyrics) { LazyKeys.withOccurrence(lyrics) { it.id } }
    val reducedMotion = rememberReducedMotion()
    val fallbackHeightPx = with(LocalDensity.current) {
        (32.sp.toPx() + 16.dp.toPx() + 4.dp.toPx()).toInt()
    }
    val scope = rememberCoroutineScope()
    var followActive by remember { mutableStateOf(true) }
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isDragged) { if (isDragged) followActive = false }
    val showCurrentLine by remember(lyrics, activeLineState, followActive) {
        derivedStateOf { !followActive && activeLineState.value in lyrics.indices }
    }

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

    Box(modifier = modifier) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            when {
                isLoading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = Color.White.copy(alpha = 0.70f),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Loading lyrics…",
                            color = Color.White.copy(alpha = 0.70f),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                lyrics.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Lyrics not available for this song.",
                        color = Color.White.copy(alpha = LyricsStyle.EmptyAlpha),
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .lyricsEdgeFade(),
                        contentPadding = PaddingValues(
                            start = PlayerInfoMargin,
                            end = PlayerInfoMargin,
                            top = 40.dp,
                            bottom = 40.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                style = if (isActive) {
                                    ElaraTheme.type.lyricActive
                                } else {
                                    ElaraTheme.type.lyricInactive
                                },
                                color = if (isActive) {
                                    Color.White.copy(alpha = LyricsStyle.ActiveAlpha)
                                } else {
                                    Color.White.copy(alpha = LyricsStyle.InactiveAlpha)
                                },
                                textAlign = TextAlign.Start,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .combinedClickable(
                                        onClickLabel = "Jump to this line",
                                        onLongClickLabel = "Share lyric card",
                                        onLongClick = {
                                            if (LyricCardRules.selectLines(lyrics, index, 1).isNotEmpty()) {
                                                onShareLine(index)
                                            }
                                        }
                                    ) {
                                        followActive = true
                                        onSeek(lyricSeekTargetMs(line.time, durationState.value))
                                        scope.launch {
                                            withFrameNanos { }
                                            listState.centreOnItem(
                                                index,
                                                animate = !reducedMotion,
                                                fallbackHeightPx
                                            )
                                        }
                                    }
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = showCurrentLine,
                        enter = fadeIn(tween(Motion.Standard)),
                        exit = fadeOut(tween(Motion.Quick)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    ) {
                        CurrentLinePill(onClick = {
                            followActive = true
                            val idx = activeLineState.value
                            if (idx in lyrics.indices) {
                                scope.launch {
                                    withFrameNanos { }
                                    listState.centreOnItem(
                                        idx,
                                        animate = !reducedMotion,
                                        fallbackHeightPx
                                    )
                                }
                            }
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrentLinePill(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClickLabel = "Jump to current line", onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Jump to current line",
                style = ElaraTheme.type.pillSmall,
                color = Color.White,
                maxLines = 1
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
    if (abs(delta) < 1f) return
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
 * Real alpha fade at the top/bottom edge of the lyrics list: an offscreen
 * layer and a vertical DstIn mask reveal the dark stage behind the fade.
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

private fun formatClock(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSec / 60L
    val seconds = totalSec % 60L
    return "%d:%02d".format(minutes, seconds)
}
