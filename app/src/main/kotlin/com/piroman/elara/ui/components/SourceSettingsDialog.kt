package com.piroman.elara.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.data.backup.RestoreReport
import com.piroman.elara.data.diagnostics.PlaybackDiagnostics
import com.piroman.elara.data.source.SourceSetting
import com.piroman.elara.ui.theme.ElaraTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings: Music Source picker (Auto / JioSaavn / YouTube Music), backup &
 * restore, and the diagnostics log.
 *
 * [exportJson] and [importJson] are injected rather than reaching for the
 * ViewModel, so this stays a presentation component and the file I/O lives with
 * the storage framework here.
 */
@Composable
fun SourceSettingsDialog(
    current: SourceSetting,
    onSelect: (SourceSetting) -> Unit,
    onDismiss: () -> Unit,
    exportJson: () -> String,
    importJson: (String) -> RestoreReport?,
    dataSaverEnabled: Boolean = false,
    onDataSaverChange: (Boolean) -> Unit = {}
) {
    val colors = ElaraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    val maxContentHeight = (LocalConfiguration.current.screenHeightDp.dp - 230.dp)
        .coerceAtLeast(220.dp)

    // SAF, not a file path: the user picks the destination, the app needs no
    // storage permission, and it works the same on every Android version.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupMessage = runCatching {
                // Both halves on IO: serialising the library and writing it are
                // each proportional to library size, and neither belongs on the
                // main thread.
                val json = withContext(Dispatchers.IO) { exportJson() }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray())
                    } ?: error("could not open the chosen file for writing")
                }
                "Backup written. Keep the file somewhere safe."
            }.getOrElse { "Backup failed: ${it.message}" }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupMessage = runCatching {
                val report = withContext(Dispatchers.IO) {
                    val text = context.contentResolver.openInputStream(uri)
                        ?.use { it.readBytes().decodeToString() }
                        ?: error("could not read the chosen file")
                    importJson(text)
                }
                report?.let { "Restored ${it.summary}." }
                    ?: "That file is not an ELARA backup."
            }.getOrElse { it.message ?: "Restore failed." }
        }
    }

    // Restore overwrites the whole library, so it is confirmed *before* the file
    // picker opens — asking afterwards would invite the user to choose a file and
    // only then discover the action was destructive.
    if (showRestoreConfirm) {
        ElaraDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = "Replace your library?",
            confirmLabel = "Choose file",
            onConfirm = {
                showRestoreConfirm = false
                importLauncher.launch(arrayOf("application/json"))
            },
            dismissLabel = "Cancel",
            destructive = true,
            content = {
                Text(
                    text = "Restoring replaces every playlist, liked song, history entry and play count on this device with what is in the backup file. This cannot be undone.",
                    style = ElaraTheme.type.body,
                    color = colors.textSecondary
                )
            }
        )
    }

    ElaraDialog(
        onDismissRequest = onDismiss,
        title = "Music Source",
        confirmLabel = "Done",
        onConfirm = onDismiss,
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxContentHeight)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Where ELARA searches and plays music from.",
                    style = ElaraTheme.type.body,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                SourceSetting.entries.forEach { setting ->
                    val selected = setting == current
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colors.accentSoft else Color.Transparent)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { onSelect(setting) }
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        ElaraRadio(selected = selected)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = setting.label,
                                style = ElaraTheme.type.rowTitle,
                                color = colors.textPrimary
                            )
                            Text(
                                text = when (setting) {
                                    SourceSetting.AUTO -> "Search both, tagged by source"
                                    SourceSetting.JIOSAAVN -> "JioSaavn only"
                                    SourceSetting.YOUTUBE_MUSIC -> "YouTube Music only"
                                },
                                style = ElaraTheme.type.rowSubtitle,
                                color = colors.textSecondary
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ── Data saver ─────────────────────────────────────────
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDataSaverChange(!dataSaverEnabled) }
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Data saver",
                            style = ElaraTheme.type.rowTitle,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Avoid background network use for autoplay and batch downloads.",
                            style = ElaraTheme.type.rowSubtitle,
                            color = colors.textSecondary
                        )
                    }
                    ElaraSwitch(
                        checked = dataSaverEnabled,
                        onCheckedChange = onDataSaverChange
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ── Backup & restore ───────────────────────────────────
                Text(
                    text = "Backup",
                    style = ElaraTheme.type.rowTitle.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = "Save your playlists, liked songs, history and play counts to a file, or bring them back. Useful before a reinstall.",
                    style = ElaraTheme.type.rowSubtitle,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row {
                    SourceTextAction(
                        icon = Icons.Default.Backup,
                        label = "Export",
                        tint = colors.accent,
                        onClick = {
                            backupMessage = null
                            exportLauncher.launch(backupFileName())
                        }
                    )
                    SourceTextAction(
                        icon = Icons.Default.Restore,
                        label = "Restore",
                        tint = colors.accent,
                        onClick = {
                            backupMessage = null
                            showRestoreConfirm = true
                        }
                    )
                }
                backupMessage?.let { message ->
                    Text(
                        text = message,
                        style = ElaraTheme.type.rowSubtitle.copy(
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        ),
                        color = colors.textSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // ── Diagnostics (download/playback failures) ────────────
                val clipboard = LocalClipboardManager.current
                var diagLines by remember { mutableStateOf(listOf<String>()) }

                SourceTextAction(
                    icon = Icons.Default.BugReport,
                    label = "Load diagnostics log",
                    tint = colors.warning,
                    onClick = {
                        // Off the main thread. This used to `readText()` the whole
                        // log — which grows on every playback failure — just to keep
                        // the last 30 lines, blocking the UI thread while it did.
                        scope.launch {
                            diagLines = PlaybackDiagnostics.tail(context, 30)
                        }
                    }
                )

                if (diagLines.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.pillFill)
                    ) {
                        Text(
                            text = diagLines.joinToString("\n"),
                            style = ElaraTheme.type.rowSubtitle.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                lineHeight = 13.sp
                            ),
                            color = colors.textSecondary,
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp)
                        )
                    }
                    SourceTextAction(
                        icon = null,
                        label = "Copy to clipboard",
                        tint = colors.accent,
                        onClick = {
                            clipboard.setText(
                                AnnotatedString(diagLines.joinToString("\n"))
                            )
                        }
                    )
                }
            }
        }
    )
}

@Composable
private fun ElaraRadio(selected: Boolean) {
    val colors = ElaraTheme.colors
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .border(
                width = 2.dp,
                color = if (selected) colors.accent else colors.textSecondary,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
            )
        }
    }
}

@Composable
private fun SourceTextAction(
    icon: ImageVector?,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = ElaraTheme.type.action,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Default name offered to the file picker. Dated so that several backups taken
 * over time do not collide in the same folder — the picker happily overwrites,
 * and a silently overwritten backup is worse than none.
 */
private fun backupFileName(): String {
    val stamp = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        .format(java.util.Date())
    return "elara-backup-$stamp.json"
}
