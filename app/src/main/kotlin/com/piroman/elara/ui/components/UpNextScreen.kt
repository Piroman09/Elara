package com.piroman.elara.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.piroman.elara.data.model.Track
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.theme.BackdropKind
import com.piroman.elara.ui.theme.ElaraTheme
import com.piroman.elara.ui.theme.Motion
import com.piroman.elara.ui.theme.playerBackdrop
import com.piroman.elara.ui.theme.rememberPlayerBackdrop
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val QueueRowHeight = 64.dp
private val QueueRowArtSize = 48.dp
private val QueueRowArtRadius = 10.dp
private val QueueHeaderArtSize = 60.dp
private val QueueHeaderArtRadius = 12.dp
private val QueueRowHorizontalPadding = 24.dp
private val QueueHeaderEndPadding = 20.dp
private val QueueArtTextGap = 16.dp
private val QueueSwipeRemoveThreshold = 96.dp
private val QueueMaxSwipe = 160.dp
private val QueueDismissThreshold = 80.dp
private val QueueFlingThreshold = 400.dp
private val SuggestedIconButtonSize = 48.dp
private val SwipeRevealColor = Color(0xFFE05A5A).copy(alpha = 0.22f)

/**
 * Up Next queue overlay (spec §5.11): a full-bleed layer inside the player
 * adding to `isQueueOpen`. It takes the separate Up Next backdrop, keeps the
 * drag handle fixed, and scrolls the current track header, upcoming queue,
 * empty state and Suggested rows in one LazyColumn.
 *
 * [onOpenArtist] is optional so the planned three-argument signature remains
 * callable; FullScreenPlayer passes its navigation callback through so tapping
 * the header artist closes the queue, collapses the player and opens Artist.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UpNextScreen(
    viewModel: MainViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenArtist: (String, Track) -> Unit = { _, _ -> }
) {
    val queue by viewModel.queue.collectAsState()
    val queueIndex by viewModel.queueIndex.collectAsState()
    val currentTrack by viewModel.currentTrack.collectAsState()
    val similarTracks by viewModel.similarTracks.collectAsState()

    val nowPlaying = queue.getOrNull(queueIndex) ?: currentTrack
    val upcomingStart = if (queueIndex >= 0) queueIndex + 1 else 0
    val upcoming = queue.drop(upcomingStart)
    val upcomingKeyed = remember(upcoming) { LazyKeys.withOccurrence(upcoming) { it.id } }
    val suggestedKeyed = remember(similarTracks) {
        LazyKeys.withOccurrence(similarTracks) { it.id }
    }

    val colors = ElaraTheme.colors
    val backdrop = rememberPlayerBackdrop(nowPlaying?.albumArt, BackdropKind.UP_NEXT)
    val density = LocalDensity.current
    val statusBarHeight = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
    val navBarHeight = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val stepPx = with(density) { QueueRowHeight.toPx() }

    // Drag-to-reorder state, indexed relative to `upcoming` (same model as the
    // old QueueDrawer): the dragged row follows the finger while others wait,
    // then one moveInQueue call persists the final slot.
    var dragIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .playerBackdrop(backdrop)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = statusBarHeight + 36.dp,
                bottom = navBarHeight + 24.dp
            )
        ) {
            item(key = "up-next-header") {
                UpNextHeader(
                    track = nowPlaying,
                    onOpenArtist = { name, track ->
                        onClose()
                        onOpenArtist(name, track)
                    }
                )
            }

            item(key = "up-next-playing-next") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    PlayingNextHeader(
                        showClear = upcoming.isNotEmpty(),
                        onClear = { viewModel.clearQueue() }
                    )
                }
            }

            // 3 dp after the 48 dp heading row plus its 11 dp lower padding
            // gives the spec's ~14 dp heading-line-bottom to first-row gap.
            item(key = "up-next-list-gap") {
                Spacer(modifier = Modifier.height(3.dp))
            }

            if (upcoming.isEmpty()) {
                item(key = "up-next-empty") {
                    EmptyUpNextState()
                }
            } else {
                itemsIndexed(
                    items = upcomingKeyed,
                    key = { _, item -> item.second },
                    contentType = { _, _ -> "up-next-queue" }
                ) { i, item ->
                    val track = item.first
                    val absoluteIndex = upcomingStart + i
                    val isDragging = dragIndex == i
                    val moveUp: (() -> Unit)? = if (i > 0) {
                        { viewModel.moveInQueue(absoluteIndex, absoluteIndex - 1) }
                    } else {
                        null
                    }
                    val moveDown: (() -> Unit)? = if (i < upcoming.lastIndex) {
                        { viewModel.moveInQueue(absoluteIndex, absoluteIndex + 1) }
                    } else {
                        null
                    }

                    QueueUpNextRow(
                        track = track,
                        isDragging = isDragging,
                        modifier = Modifier
                            .animateItem(
                                placementSpec = tween(
                                    Motion.Standard,
                                    easing = Motion.StandardEasing
                                )
                            )
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffsetY else 0f
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                                shadowElevation = if (isDragging) 8.dp.toPx() else 0f
                                shape = RoundedCornerShape(12.dp)
                                clip = false
                            },
                        onJump = { viewModel.jumpToQueueIndex(absoluteIndex) },
                        onRemove = { viewModel.removeFromQueue(absoluteIndex) },
                        onMoveUp = moveUp,
                        onMoveDown = moveDown,
                        onDragStart = {
                            dragIndex = i
                            dragOffsetY = 0f
                        },
                        onDrag = { dy ->
                            if (dragIndex == i) dragOffsetY += dy
                        },
                        onDragEnd = {
                            val from = dragIndex
                            if (from >= 0 && upcoming.isNotEmpty() && stepPx > 0f) {
                                val shift = (dragOffsetY / stepPx).roundToInt()
                                val to = (from + shift).coerceIn(0, upcoming.lastIndex)
                                if (to != from) {
                                    viewModel.moveInQueue(
                                        upcomingStart + from,
                                        upcomingStart + to
                                    )
                                }
                            }
                            dragIndex = -1
                            dragOffsetY = 0f
                        },
                        onDragCancel = {
                            dragIndex = -1
                            dragOffsetY = 0f
                        }
                    )
                }
            }

            if (similarTracks.isNotEmpty()) {
                item(key = "up-next-suggested-header") {
                    SuggestedHeader()
                }
                itemsIndexed(
                    items = suggestedKeyed,
                    key = { _, item -> item.second },
                    contentType = { _, _ -> "up-next-suggested" }
                ) { _, item ->
                    val track = item.first
                    SuggestedTrackRow(
                        track = track,
                        onPlayNext = { viewModel.playNextInQueue(track) },
                        onAddToQueue = { viewModel.addToQueue(track) }
                    )
                }
            }
        }

        // Light theme: dim the scrolling content behind the status bar so the
        // white system icons stay legible over the dusty Up Next top stop.
        if (!colors.isDark) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusBarHeight + 16.dp)
                    .background(Color.Black.copy(alpha = 0.10f))
            )
        }

        UpNextHandle(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = statusBarHeight),
            onClose = onClose
        )
    }
}

/** Fixed top handle: 40×5 dp pill at status + 12 dp in a 48 dp tap/drag target. */
@Composable
private fun UpNextHandle(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { QueueDismissThreshold.toPx() }
    val flingThresholdPx = with(density) { QueueFlingThreshold.toPx() }
    var dragDistance by remember { mutableFloatStateOf(0f) }
    val dragState = rememberDraggableState { delta -> dragDistance += delta }

    Box(
        modifier = modifier
            .width(120.dp)
            .height(48.dp)
            .semantics { contentDescription = "Close Up Next" }
            .clickable(role = Role.Button, onClick = onClose)
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                onDragStarted = { dragDistance = 0f },
                onDragStopped = { velocity ->
                    if (dragDistance > dismissThresholdPx || velocity > flingThresholdPx) {
                        onClose()
                    }
                }
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
                .size(width = 40.dp, height = 5.dp)
                .clip(RoundedCornerShape(2.5.dp))
                .background(Color.White.copy(alpha = 0.70f))
        )
    }
}

@Composable
private fun UpNextHeader(
    track: Track?,
    onOpenArtist: (String, Track) -> Unit
) {
    if (track == null) {
        Spacer(modifier = Modifier.height(QueueHeaderArtSize))
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(QueueHeaderArtSize)
            .padding(start = QueueRowHorizontalPadding, end = QueueHeaderEndPadding)
    ) {
        TrackArtwork(
            url = track.albumArt,
            size = QueueHeaderArtSize,
            cornerRadius = QueueHeaderArtRadius,
            contentDescription = null
        )
        Spacer(modifier = Modifier.width(QueueArtTextGap))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(QueueHeaderArtSize)
        ) {
            Text(
                text = track.title,
                style = ElaraTheme.type.queueHeaderTitle,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = 8.dp)
            )

            val artistName = track.artist.orEmpty()
            val artistModifier = if (artistName.isNotBlank()) {
                Modifier.clickable(
                    role = Role.Button,
                    onClickLabel = "Open artist"
                ) {
                    onOpenArtist(artistName.trim(), track)
                }
            } else {
                Modifier
            }
            Text(
                text = artistName,
                style = ElaraTheme.type.queueHeaderArtist,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = 30.dp)
                    .then(artistModifier)
            )
        }
    }
}

@Composable
private fun PlayingNextHeader(
    showClear: Boolean,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = QueueRowHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Playing Next",
            style = ElaraTheme.type.sectionTitle,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (showClear) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .widthIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button, onClick = onClear),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = "Clear",
                    style = ElaraTheme.type.action,
                    color = Color.White.copy(alpha = 0.70f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun EmptyUpNextState() {
    // 106 + 3 dp list gap + 11 dp lower half of the 48 dp heading row puts the
    // first empty-state line box 120 dp below the heading's line box.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 106.dp, start = QueueRowHorizontalPadding, end = QueueRowHorizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Nothing up next",
            style = ElaraTheme.type.body.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                lineHeight = 22.sp
            ),
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Add songs to the queue and they'll show up here.",
            style = ElaraTheme.type.body,
            color = Color.White.copy(alpha = 0.70f),
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QueueUpNextRow(
    track: Track,
    isDragging: Boolean,
    onJump: () -> Unit,
    onRemove: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val removeThresholdPx = with(density) { QueueSwipeRemoveThreshold.toPx() }
    val maxSwipePx = with(density) { QueueMaxSwipe.toPx() }
    val scope = rememberCoroutineScope()

    var swipeOffsetX by remember { mutableFloatStateOf(0f) }
    var resetJob by remember { mutableStateOf<Job?>(null) }

    val currentOnRemove = rememberUpdatedState(onRemove)
    val currentOnDragStart = rememberUpdatedState(onDragStart)
    val currentOnDrag = rememberUpdatedState(onDrag)
    val currentOnDragEnd = rememberUpdatedState(onDragEnd)
    val currentOnDragCancel = rememberUpdatedState(onDragCancel)

    // The row's own horizontal detector handles swipe-to-remove; the outer
    // long-press detector below handles reorder. Once reordering starts, the
    // horizontal detector is removed so a diagonal drag cannot swipe the row.
    val swipeModifier = if (isDragging) {
        Modifier
    } else {
        Modifier.pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { resetJob?.cancel() },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    swipeOffsetX = (swipeOffsetX + dragAmount).coerceIn(-maxSwipePx, 0f)
                },
                onDragEnd = {
                    if (-swipeOffsetX >= removeThresholdPx) {
                        swipeOffsetX = 0f
                        currentOnRemove.value()
                    } else {
                        resetJob?.cancel()
                        resetJob = scope.launch {
                            animate(
                                initialValue = swipeOffsetX,
                                targetValue = 0f,
                                animationSpec = tween(160)
                            ) { value, _ -> swipeOffsetX = value }
                        }
                    }
                },
                onDragCancel = {
                    resetJob?.cancel()
                    resetJob = scope.launch {
                        animate(
                            initialValue = swipeOffsetX,
                            targetValue = 0f,
                            animationSpec = tween(160)
                        ) { value, _ -> swipeOffsetX = value }
                    }
                }
            )
        }
    }

    val customActions = buildList {
        add(
            CustomAccessibilityAction("Remove from queue") {
                currentOnRemove.value()
                true
            }
        )
        onMoveUp?.let { action ->
            add(
                CustomAccessibilityAction("Move up") {
                    action()
                    true
                }
            )
        }
        onMoveDown?.let { action ->
            add(
                CustomAccessibilityAction("Move down") {
                    action()
                    true
                }
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(QueueRowHeight)
            .drawBehind {
                val reveal = (-swipeOffsetX).coerceAtLeast(0f)
                if (reveal > 0f) {
                    drawRect(
                        color = SwipeRevealColor,
                        topLeft = Offset(size.width - reveal, 0f),
                        size = Size(reveal, size.height)
                    )
                }
            }
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { currentOnDragStart.value() },
                    onDrag = { change, amount ->
                        change.consume()
                        currentOnDrag.value(amount.y)
                    },
                    onDragEnd = { currentOnDragEnd.value() },
                    onDragCancel = { currentOnDragCancel.value() }
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = swipeOffsetX }
                .then(swipeModifier)
                .clickable(role = Role.Button, onClick = onJump)
                .semantics { this.customActions = customActions }
                .padding(horizontal = QueueRowHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtwork(
                url = track.albumArt,
                size = QueueRowArtSize,
                cornerRadius = QueueRowArtRadius,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(QueueArtTextGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = ElaraTheme.type.rowTitle,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = track.artist.orEmpty(),
                    style = ElaraTheme.type.rowSubtitle,
                    color = Color.White.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = ElaraIcons.DragHandle,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.80f),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun SuggestedHeader() {
    Text(
        text = "Suggested",
        style = ElaraTheme.type.sectionTitle,
        color = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = QueueRowHorizontalPadding,
                end = QueueRowHorizontalPadding,
                top = 24.dp,
                bottom = 14.dp
            )
    )
}

@Composable
private fun SuggestedTrackRow(
    track: Track,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(QueueRowHeight)
            .clickable(role = Role.Button, onClick = onPlayNext)
            .padding(horizontal = QueueRowHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrackArtwork(
            url = track.albumArt,
            size = QueueRowArtSize,
            cornerRadius = QueueRowArtRadius,
            contentDescription = null
        )
        Spacer(modifier = Modifier.width(QueueArtTextGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = ElaraTheme.type.rowTitle,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = track.artist.orEmpty(),
                style = ElaraTheme.type.rowSubtitle,
                color = Color.White.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        SuggestedIconButton(onClick = onPlayNext) {
            Icon(
                imageVector = Icons.Default.QueuePlayNext,
                contentDescription = "Play next",
                tint = Color.White.copy(alpha = 0.80f),
                modifier = Modifier.size(22.dp)
            )
        }
        SuggestedIconButton(onClick = onAddToQueue) {
            Icon(
                imageVector = ElaraIcons.Plus,
                contentDescription = "Add to queue",
                tint = Color.White.copy(alpha = 0.80f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SuggestedIconButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(SuggestedIconButtonSize)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
