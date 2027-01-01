package com.piroman.elara.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.data.download.DownloadManager
import com.piroman.elara.data.model.Track
import com.piroman.elara.playback.RepeatMode
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.data.DownloadActionKind
import com.piroman.elara.ui.data.ElaraDerivations
import com.piroman.elara.ui.lyriccard.TrackShareSheet
import com.piroman.elara.ui.theme.ElaraTheme

/** Minute choices offered by the sleep timer. `null` is the "off" entry. */
internal val SleepTimerOptions = listOf<Int?>(null, 5, 15, 30, 45, 60)

/**
 * The Playback ("More") sheet: playback modes, queue actions, track
 * actions and the visualizer toggle. Every action routes through the existing
 * [MainViewModel] surface; the sheet owns only its ephemeral UI state.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaybackSheet(
    viewModel: MainViewModel,
    track: Track,
    visualizerOn: Boolean,
    onVisualizerChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSettings: () -> Unit
) {
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var sharingTrack by remember { mutableStateOf<Track?>(null) }

    // Share swaps this sheet for the share chooser in one frame; dismissing
    // the chooser closes the sheet host that is still holding this composable.
    val shareTarget = sharingTrack
    if (shareTarget != null) {
        TrackShareSheet(
            viewModel = viewModel,
            track = shareTarget,
            onDismissRequest = onDismiss
        )
        return
    }

    // The add-to-playlist picker is a separate dialog. Returning early swaps
    // the sheet for the existing picker in one frame; dismissing the picker
    // closes the sheet host that is still holding this composable.
    if (showAddToPlaylist) {
        AddToPlaylistDialog(
            viewModel = viewModel,
            track = track,
            onDismiss = {
                showAddToPlaylist = false
                onDismiss()
            }
        )
        return
    }

    val colors = ElaraTheme.colors
    val context = LocalContext.current
    val isShuffle by viewModel.isShuffle.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()
    val likedTracks by viewModel.likedTracks.collectAsState()
    val isLiked = likedTracks.any { it.id == track.id }
    var sleepExpanded by remember { mutableStateOf(false) }

    ElaraSheet(onDismissRequest = onDismiss, title = "Playback") {
        ElaraSheetAction(
            icon = Icons.Default.Shuffle,
            label = "Shuffle",
            iconTint = if (isShuffle) colors.accent else colors.textSecondary,
            trailing = {
                PlaybackTrailingValue(
                    text = if (isShuffle) "On" else "Off",
                    active = isShuffle
                )
            },
            onClick = { viewModel.toggleShuffle() }
        )
        SheetDivider()

        ElaraSheetAction(
            icon = if (repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
            label = "Repeat",
            iconTint = if (repeatMode == RepeatMode.OFF) colors.textSecondary else colors.accent,
            trailing = {
                PlaybackTrailingValue(
                    text = when (repeatMode) {
                        RepeatMode.OFF -> "Off"
                        RepeatMode.ALL -> "All"
                        RepeatMode.ONE -> "One"
                    },
                    active = repeatMode != RepeatMode.OFF
                )
            },
            onClick = { viewModel.cycleRepeat() }
        )
        SheetDivider()

        ElaraSheetAction(
            icon = Icons.Default.Timer,
            label = "Sleep timer",
            iconTint = if (sleepExpanded) colors.accent else colors.textSecondary,
            trailing = { SleepTimerTrailing(viewModel) },
            onClick = { sleepExpanded = !sleepExpanded }
        )
        if (sleepExpanded) {
            SleepTimerOptionsPanel(
                viewModel = viewModel,
                onSelect = { minutes ->
                    viewModel.setSleepTimer(minutes)
                    onDismiss()
                }
            )
        }
        SheetDivider()

        ElaraSheetAction(
            icon = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            label = if (isLiked) "Unlike" else "Like",
            iconTint = colors.accent,
            onClick = { viewModel.toggleLikeTrack(track) }
        )
        SheetDivider()

        ElaraSheetAction(
            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
            label = "Add to playlist",
            iconTint = colors.accent,
            onClick = { showAddToPlaylist = true }
        )
        SheetDivider()

        ElaraSheetAction(
            icon = Icons.AutoMirrored.Filled.QueueMusic,
            label = "Add to queue",
            iconTint = colors.accent,
            onClick = {
                onDismiss()
                val startedPlaying = viewModel.addToQueue(track)
                Toast.makeText(
                    context,
                    if (startedPlaying) "Playing now" else "Added to queue",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
        SheetDivider()

        ElaraSheetAction(
            icon = Icons.Default.PlayArrow,
            label = "Play next",
            iconTint = colors.accent,
            onClick = {
                onDismiss()
                viewModel.playNextInQueue(track)
            }
        )
        SheetDivider()

        PlaybackDownloadRow(
            viewModel = viewModel,
            track = track,
            onDismiss = onDismiss
        )
        SheetDivider()

        ElaraSheetAction(
            icon = Icons.Default.Share,
            label = "Share",
            iconTint = colors.accent,
            onClick = { sharingTrack = track }
        )
        SheetDivider()

        ElaraSheetAction(
            icon = Icons.Default.GraphicEq,
            label = "Visualizer",
            iconTint = if (visualizerOn) colors.accent else colors.textSecondary,
            trailing = {
                ElaraSwitch(
                    checked = visualizerOn,
                    onCheckedChange = onVisualizerChange,
                    modifier = Modifier.semantics { contentDescription = "Visualizer" }
                )
            },
            onClick = { onVisualizerChange(!visualizerOn) }
        )
        SheetDivider()

        ElaraSheetAction(
            icon = Icons.Default.Settings,
            label = "Player settings",
            iconTint = colors.accent,
            onClick = {
                onDismiss()
                onSettings()
            }
        )
    }
}

@Composable
private fun SheetDivider() {
    ElaraDivider(startInset = 20.dp, endInset = 20.dp)
}

@Composable
private fun PlaybackTrailingValue(text: String, active: Boolean) {
    Text(
        text = text,
        style = ElaraTheme.type.action,
        color = if (active) ElaraTheme.colors.accent else ElaraTheme.colors.textSecondary,
        maxLines = 1
    )
}

@Composable
private fun SleepTimerTrailing(viewModel: MainViewModel) {
    val remaining by viewModel.sleepTimerRemainingMs.collectAsState()
    PlaybackTrailingValue(
        text = remaining?.let { formatSleepRemaining(it) } ?: "Off",
        active = remaining != null
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SleepTimerOptionsPanel(
    viewModel: MainViewModel,
    onSelect: (Int?) -> Unit
) {
    val colors = ElaraTheme.colors
    val remaining by viewModel.sleepTimerRemainingMs.collectAsState()
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        SleepTimerOptions.forEach { minutes ->
            val timeLeft = remaining
            val selected = if (minutes == null) {
                timeLeft == null
            } else {
                timeLeft != null &&
                    timeLeft > (minutes - 1) * 60_000L &&
                    timeLeft <= minutes * 60_000L
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { onSelect(minutes) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) colors.accentSoft else colors.pillFill)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = minutes?.let { "$it min" } ?: "Off",
                        style = ElaraTheme.type.pillSmall,
                        color = if (selected) colors.accent else colors.textPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Download action row, dynamic on the existing download state. Collects both
 * flows itself so progress ticks invalidate this row alone.
 */
@Composable
private fun PlaybackDownloadRow(
    viewModel: MainViewModel,
    track: Track,
    onDismiss: () -> Unit
) {
    val colors = ElaraTheme.colors
    val downloadStates by viewModel.downloadStates.collectAsState()
    val downloadedTracks by viewModel.downloadedTracks.collectAsState()
    val state = downloadStates[track.id] ?: if (
        downloadedTracks.any { it.track.id == track.id }
    ) {
        DownloadManager.State.Done
    } else {
        null
    }
    val ui = ElaraDerivations.downloadActionUi(state)
    when (ui.kind) {
        DownloadActionKind.DOWNLOAD, DownloadActionKind.RETRY -> {
            val failed = ui.kind == DownloadActionKind.RETRY
            ElaraSheetAction(
                icon = Icons.Default.Download,
                label = ui.label,
                tint = if (failed) colors.error else colors.textPrimary,
                iconTint = if (failed) colors.error else colors.accent,
                onClick = {
                    onDismiss()
                    viewModel.downloadTrack(track)
                }
            )
        }

        DownloadActionKind.REMOVE -> {
            ElaraSheetAction(
                icon = Icons.Default.DownloadDone,
                label = ui.label,
                iconTint = colors.accent,
                onClick = {
                    onDismiss()
                    viewModel.deleteDownload(track.id)
                }
            )
        }

        DownloadActionKind.DOWNLOADING -> DownloadingRow(
            label = ui.label,
            fraction = ui.fraction
        )
    }
}

@Composable
private fun DownloadingRow(label: String, fraction: Float?) {
    val colors = ElaraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Download,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = ElaraTheme.type.body.copy(
                    fontSize = 15.sp,
                    lineHeight = 20.sp
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            ThinProgressBar(
                fraction = fraction,
                fillColor = colors.accent,
                trackColor = colors.pillFill,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            )
        }
    }
}

private fun formatSleepRemaining(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}
