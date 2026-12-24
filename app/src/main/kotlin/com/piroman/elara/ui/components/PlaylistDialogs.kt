package com.piroman.elara.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.data.model.Track
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.theme.AuraAccent
import com.piroman.elara.ui.theme.AuraAccentText
import com.piroman.elara.ui.theme.AuraDownload
import com.piroman.elara.ui.theme.AuraField
import com.piroman.elara.ui.theme.AuraOnAccent
import com.piroman.elara.ui.theme.AuraOutline
import com.piroman.elara.ui.theme.AuraSurface
import com.piroman.elara.ui.theme.AuraTextPrimary
import com.piroman.elara.ui.theme.AuraTextSecondary

@Composable
fun TextInputDialog(
    title: String,
    initialText: String = "",
    confirmLabel: String = "Create",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                title,
                color = AuraTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                placeholder = {
                    Text("Playlist name", color = AuraTextSecondary, fontSize = 14.sp)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AuraField,
                    unfocusedContainerColor = AuraField,
                    focusedTextColor = AuraTextPrimary,
                    unfocusedTextColor = AuraTextPrimary,
                    cursorColor = AuraAccent,
                    focusedBorderColor = AuraAccent,
                    unfocusedBorderColor = AuraOutline
                )
            )
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank()) onConfirm(text) },
                enabled = text.isNotBlank(),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuraAccent,
                    contentColor = AuraOnAccent,
                    disabledContainerColor = AuraAccent.copy(alpha = 0.38f),
                    disabledContentColor = AuraOnAccent.copy(alpha = 0.6f)
                )
            ) { Text(confirmLabel, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AuraTextSecondary) }
        },
        containerColor = AuraSurface,
        shape = RoundedCornerShape(20.dp)
    )
}

/** Pick a playlist for [track], or create one and add it straight away. */
@Composable
fun AddToPlaylistDialog(
    viewModel: MainViewModel,
    track: Track,
    onDismiss: () -> Unit
) {
    val playlists by viewModel.playlists.collectAsState()
    var creating by remember { mutableStateOf(false) }

    if (creating) {
        TextInputDialog(
            title = "New playlist",
            confirmLabel = "Create & add",
            onConfirm = { name ->
                val playlist = viewModel.createPlaylist(name)
                viewModel.addTrackToPlaylist(playlist.id, track)
                onDismiss()
            },
            onDismiss = { creating = false }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Add to playlist",
                color = AuraTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        },
        text = {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { creating = true }
                        .padding(vertical = 12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = AuraAccent)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "Create new playlist",
                        color = AuraAccentText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (playlists.isEmpty()) {
                    Text(
                        "No playlists yet — create your first one.",
                        color = AuraTextSecondary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 340.dp)) {
                        items(playlists, key = { it.id }) { playlist ->
                            val already = playlist.tracks.any { it.id == track.id }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!already) {
                                            viewModel.addTrackToPlaylist(playlist.id, track)
                                            onDismiss()
                                        }
                                    }
                                    .padding(vertical = 10.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.QueueMusic,
                                    contentDescription = null,
                                    tint = AuraTextSecondary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        playlist.name,
                                        color = AuraTextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${playlist.tracks.size} songs",
                                        color = AuraTextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                if (already) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Already in playlist",
                                        tint = AuraDownload
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AuraTextSecondary) }
        },
        containerColor = AuraSurface,
        shape = RoundedCornerShape(20.dp)
    )
}
