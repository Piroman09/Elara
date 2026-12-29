package com.piroman.elara.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraCompactHeader
import com.piroman.elara.ui.components.ElaraDivider
import com.piroman.elara.ui.components.ElaraIcons
import com.piroman.elara.ui.components.ElaraMenuRow
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.components.SourceSettingsDialog
import com.piroman.elara.ui.theme.ElaraTheme

@Composable
private fun SettingsGroup(
    label: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = ElaraTheme.colors
    Text(
        text = label,
        style = ElaraTheme.type.albumOverline,
        color = colors.textSecondary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp)
    )
    Column(content = content)
}

/**
 * Settings hub reached from the Home account avatar and Library "Edit":
 * Playback, Library and Listening groups, with the existing Music Source &
 * backup dialog hosted internally.
 */
@Composable
fun SettingsHubScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenArtists: () -> Unit,
    onOpenAlbums: () -> Unit,
    onOpenSongs: () -> Unit,
    onOpenPlayerSettings: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenWrapped: () -> Unit
) {
    val colors = ElaraTheme.colors
    val sourceSetting by viewModel.sourceSetting.collectAsState()
    var showSourceSettings by remember { mutableStateOf(false) }
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ElaraCompactHeader(title = "Settings", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = bottomPadding)
            ) {
                SettingsGroup(label = "Playback") {
                    ElaraMenuRow(
                        icon = Icons.Default.Settings,
                        label = "Player settings",
                        onClick = onOpenPlayerSettings
                    )
                    ElaraDivider(startInset = 20.dp, endInset = 20.dp)
                }

                Spacer(modifier = Modifier.height(24.dp))

                SettingsGroup(label = "Library") {
                    ElaraMenuRow(
                        icon = ElaraIcons.Playlists,
                        label = "Playlists",
                        onClick = onOpenPlaylists
                    )
                    ElaraDivider(startInset = 20.dp, endInset = 20.dp)
                    ElaraMenuRow(
                        icon = ElaraIcons.Artists,
                        label = "Artists",
                        onClick = onOpenArtists
                    )
                    ElaraDivider(startInset = 20.dp, endInset = 20.dp)
                    ElaraMenuRow(
                        icon = ElaraIcons.Albums,
                        label = "Albums",
                        onClick = onOpenAlbums
                    )
                    ElaraDivider(startInset = 20.dp, endInset = 20.dp)
                    ElaraMenuRow(
                        icon = ElaraIcons.Songs,
                        label = "Songs",
                        onClick = onOpenSongs
                    )
                    ElaraDivider(startInset = 20.dp, endInset = 20.dp)
                    ElaraMenuRow(
                        icon = Icons.Default.Backup,
                        label = "Music source & backup",
                        onClick = { showSourceSettings = true }
                    )
                    ElaraDivider(startInset = 20.dp, endInset = 20.dp)
                    ElaraMenuRow(
                        icon = Icons.Default.Download,
                        label = "Downloads",
                        onClick = onOpenDownloads
                    )
                    ElaraDivider(startInset = 20.dp, endInset = 20.dp)
                }

                Spacer(modifier = Modifier.height(24.dp))

                SettingsGroup(label = "Listening") {
                    ElaraMenuRow(
                        icon = Icons.Default.Timeline,
                        label = "Listening stats",
                        onClick = onOpenStats
                    )
                    ElaraDivider(startInset = 20.dp, endInset = 20.dp)
                    ElaraMenuRow(
                        icon = Icons.Default.Whatshot,
                        label = "Elara Wrapped",
                        onClick = onOpenWrapped
                    )
                    ElaraDivider(startInset = 20.dp, endInset = 20.dp)
                }
            }
        }

        if (showSourceSettings) {
            val dataSaver by viewModel.dataSaverEnabled.collectAsState()
            SourceSettingsDialog(
                current = sourceSetting,
                onSelect = { viewModel.setSourceSetting(it) },
                onDismiss = { showSourceSettings = false },
                exportJson = { viewModel.exportBackupJson() },
                importJson = { viewModel.importBackupJson(it) },
                dataSaverEnabled = dataSaver,
                onDataSaverChange = { viewModel.setDataSaver(it) }
            )
        }
    }
}
