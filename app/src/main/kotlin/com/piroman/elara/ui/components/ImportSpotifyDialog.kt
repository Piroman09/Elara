package com.piroman.elara.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.data.playlist.Playlist
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.theme.ElaraTheme
import kotlinx.coroutines.launch

sealed class ImportDialogState {
    object Input : ImportDialogState()
    data class Progress(
        val playlistName: String = "",
        val coverArt: String = "",
        val imported: Int = 0,
        val total: Int = 0
    ) : ImportDialogState()
    data class Success(
        val summary: MainViewModel.SpotifyImportSummary
    ) : ImportDialogState()
    data class Error(
        val message: String
    ) : ImportDialogState()
}

@Composable
fun ImportSpotifyDialog(
    viewModel: MainViewModel,
    onSuccess: (Playlist) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ElaraTheme.colors
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var urlText by remember { mutableStateOf("") }
    var dialogState by remember { mutableStateOf<ImportDialogState>(ImportDialogState.Input) }

    val startImport: () -> Unit = {
        val input = urlText.trim()
        if (input.isNotBlank()) {
            dialogState = ImportDialogState.Progress(
                imported = 0,
                total = 0
            )
            scope.launch {
                val result = viewModel.importSpotifyPlaylist(
                    urlOrId = input,
                    onProgress = { imported, total, name, coverArt ->
                        dialogState = ImportDialogState.Progress(
                            playlistName = name,
                            coverArt = coverArt,
                            imported = imported,
                            total = total
                        )
                    }
                )
                result.onSuccess { summary ->
                    dialogState = ImportDialogState.Success(summary)
                }.onFailure { err ->
                    dialogState = ImportDialogState.Error(
                        err.message ?: "Failed to import playlist"
                    )
                }
            }
        }
    }

    ElaraSheet(
        onDismissRequest = {
            if (dialogState !is ImportDialogState.Progress) {
                onDismiss()
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (dialogState) {
                is ImportDialogState.Input -> {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Import from Spotify",
                        style = ElaraTheme.type.sheetTitle,
                        color = colors.textPrimary
                    )
                }

                is ImportDialogState.Progress -> {
                    CircularProgressIndicator(
                        color = colors.accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Importing Playlist...",
                        style = ElaraTheme.type.sheetTitle,
                        color = colors.textPrimary
                    )
                }

                is ImportDialogState.Success -> {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = colors.success,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Import Complete!",
                        style = ElaraTheme.type.sheetTitle,
                        color = colors.textPrimary
                    )
                }

                is ImportDialogState.Error -> {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Import Failed",
                        style = ElaraTheme.type.sheetTitle,
                        color = colors.textPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            when (val state = dialogState) {
                is ImportDialogState.Input -> {
                    Text(
                        text = "Paste any public Spotify playlist link. We'll import all songs from the playlist directly into your library with no 100-song limit.",
                        style = ElaraTheme.type.body,
                        color = colors.textSecondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    ImportUrlField(
                        value = urlText,
                        onValueChange = { urlText = it },
                        onPaste = {
                            val clip = clipboardManager.getText()?.text
                            if (!clip.isNullOrBlank()) {
                                urlText = clip.trim()
                            }
                        }
                    )
                }

                is ImportDialogState.Progress -> {
                    // Playlist Info preview if name is available
                    if (state.playlistName.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.chrome)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(
                                url = state.coverArt,
                                size = 44.dp,
                                cornerRadius = 8.dp,
                                contentDescription = state.playlistName
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.playlistName,
                                    style = ElaraTheme.type.rowTitle,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (state.total > 0) "${state.total} songs in playlist" else "Reading playlist...",
                                    style = ElaraTheme.type.rowSubtitle,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }

                    // Progress bar
                    val progressFraction = if (state.total > 0) {
                        (state.imported.toFloat() / state.total.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    val barModifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))

                    if (state.total > 0) {
                        Box(
                            modifier = barModifier
                                .background(colors.pillFill)
                                .semantics {
                                    progressBarRangeInfo = ProgressBarRangeInfo(
                                        current = progressFraction,
                                        range = 0f..1f
                                    )
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(colors.accent)
                            )
                        }
                    } else {
                        LinearProgressIndicator(
                            color = colors.accent,
                            trackColor = colors.pillFill,
                            modifier = barModifier
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Stats counters row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.total > 0) {
                                "Imported ${state.imported} / ${state.total} songs"
                            } else if (state.imported > 0) {
                                "Imported ${state.imported} songs..."
                            } else {
                                "Connecting to Spotify..."
                            },
                            style = ElaraTheme.type.rowSubtitle.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = colors.textPrimary
                        )

                        if (state.total > 0) {
                            val percent = (progressFraction * 100).toInt()
                            Text(
                                text = "$percent%",
                                style = ElaraTheme.type.rowSubtitle.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.accent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Paginating through entire playlist. Please keep this screen open.",
                        style = ElaraTheme.type.rowSubtitle.copy(
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        ),
                        color = colors.textSecondary
                    )
                }

                is ImportDialogState.Success -> {
                    val summary = state.summary

                    // Playlist Header Card
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.chrome)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(
                            url = summary.coverArt,
                            size = 52.dp,
                            cornerRadius = 10.dp,
                            contentDescription = summary.playlist.name
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = summary.playlist.name,
                                style = ElaraTheme.type.rowTitle.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Saved in your Library",
                                style = ElaraTheme.type.rowSubtitle.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.success
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Stats Breakdown Screen
                    Text(
                        text = "IMPORT SUMMARY",
                        style = ElaraTheme.type.albumOverline,
                        color = colors.textSecondary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ImportSummaryCard(
                            label = "Spotify Playlist",
                            value = "${summary.totalInSpotify}",
                            caption = "total songs",
                            labelColor = colors.textSecondary,
                            labelWeight = FontWeight.Normal,
                            background = colors.chrome,
                            modifier = Modifier.weight(1f)
                        )
                        ImportSummaryCard(
                            label = "Imported to App",
                            value = "${summary.importedCount}",
                            caption = "playable songs",
                            labelColor = colors.accent,
                            labelWeight = FontWeight.SemiBold,
                            background = colors.accentSoft,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (summary.importedCount == summary.totalInSpotify) {
                        Text(
                            text = "✨ All ${summary.importedCount} songs were successfully imported into your app library.",
                            style = ElaraTheme.type.rowSubtitle.copy(lineHeight = 16.sp),
                            color = colors.textSecondary
                        )
                    } else {
                        val skipped = summary.totalInSpotify - summary.importedCount
                        Text(
                            text = "Note: $skipped track(s) were unavailable or restricted on Spotify and were omitted.",
                            style = ElaraTheme.type.rowSubtitle.copy(lineHeight = 16.sp),
                            color = colors.textSecondary
                        )
                    }
                }

                is ImportDialogState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.error.copy(alpha = 0.08f))
                            .border(
                                1.dp,
                                colors.error.copy(alpha = 0.3f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            text = state.message,
                            style = ElaraTheme.type.rowSubtitle.copy(lineHeight = 17.sp),
                            color = colors.error
                        )
                    }
                }
            }

            when (val state = dialogState) {
                is ImportDialogState.Input -> {
                    Spacer(modifier = Modifier.height(16.dp))
                    ImportActionsRow(
                        primaryLabel = "Import All Songs",
                        onPrimary = startImport,
                        primaryEnabled = urlText.isNotBlank(),
                        secondaryLabel = "Cancel",
                        onSecondary = onDismiss
                    )
                }

                is ImportDialogState.Progress -> {
                    // Prevent accidental dismissal while actively importing
                }

                is ImportDialogState.Success -> {
                    Spacer(modifier = Modifier.height(16.dp))
                    ImportActionsRow(
                        primaryLabel = "Open Playlist",
                        onPrimary = { onSuccess(state.summary.playlist) },
                        secondaryLabel = "Done",
                        onSecondary = onDismiss
                    )
                }

                is ImportDialogState.Error -> {
                    Spacer(modifier = Modifier.height(16.dp))
                    ImportActionsRow(
                        primaryLabel = "Try Again",
                        onPrimary = { dialogState = ImportDialogState.Input },
                        secondaryLabel = "Close",
                        onSecondary = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportUrlField(
    value: String,
    onValueChange: (String) -> Unit,
    onPaste: () -> Unit
) {
    val colors = ElaraTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(shape)
            .background(colors.pillFill)
            .then(if (focused) Modifier.border(1.dp, colors.accent, shape) else Modifier)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(
                    text = "https://open.spotify.com/playlist/...",
                    style = ElaraTheme.type.rowSubtitle,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = ElaraTheme.type.body.copy(color = colors.textPrimary),
                singleLine = true,
                cursorBrush = SolidColor(colors.accent),
                interactionSource = interactionSource
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button) {
                    if (value.isNotEmpty()) onValueChange("") else onPaste()
                },
            contentAlignment = Alignment.Center
        ) {
            if (value.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "Clear",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.ContentPaste,
                    contentDescription = "Paste from clipboard",
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ImportSummaryCard(
    label: String,
    value: String,
    caption: String,
    labelColor: Color,
    labelWeight: FontWeight,
    background: Color,
    modifier: Modifier = Modifier
) {
    val colors = ElaraTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = ElaraTheme.type.rowSubtitle.copy(
                fontSize = 11.sp,
                lineHeight = 15.sp,
                fontWeight = labelWeight
            ),
            color = labelColor
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = ElaraTheme.type.sectionTitle,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = caption,
            style = ElaraTheme.type.rowSubtitle.copy(
                fontSize = 10.sp,
                lineHeight = 14.sp
            ),
            color = colors.textSecondary
        )
    }
}

@Composable
private fun ImportActionsRow(
    primaryLabel: String,
    onPrimary: () -> Unit,
    primaryEnabled: Boolean = true,
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {}
) {
    val colors = ElaraTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (secondaryLabel != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button, onClick = onSecondary)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = secondaryLabel,
                    style = ElaraTheme.type.action,
                    color = colors.textSecondary,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
        ElaraPill(
            text = primaryLabel,
            onClick = onPrimary,
            enabled = primaryEnabled
        )
    }
}
