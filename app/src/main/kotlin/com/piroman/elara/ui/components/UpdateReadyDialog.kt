package com.piroman.elara.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.piroman.elara.data.update.GitHubRelease
import com.piroman.elara.data.update.UpdateInstaller
import com.piroman.elara.data.update.UpdateState
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.theme.ElaraTheme

/**
 * Overlays the "Update ready" dialog above whatever is on screen, including the
 * full-screen player.
 *
 * A leaf that collects [MainViewModel.updateState] itself: download progress
 * ticks on every whole-percent change, and collecting here keeps those
 * recompositions out of MainScaffold's root.
 *
 * "Later" is remembered per process through [rememberSaveable]; a cold start
 * forgets it and prompts once more while the update is still pending, and the
 * Settings UPDATES card remains the persistent route either way.
 */
@Composable
fun UpdateReadyHost(viewModel: MainViewModel) {
    val context = LocalContext.current
    val state by viewModel.updateState.collectAsState()
    var dismissedVersion by rememberSaveable { mutableStateOf<String?>(null) }
    val ready = state as? UpdateState.ReadyToInstall ?: return
    if (ready.release.versionName == dismissedVersion) return

    UpdateReadyDialog(
        release = ready.release,
        onInstall = { UpdateInstaller.install(context, ready.apkPath) },
        onDismiss = { dismissedVersion = ready.release.versionName }
    )
}

@Composable
fun UpdateReadyDialog(
    release: GitHubRelease,
    onInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ElaraTheme.colors
    ElaraDialog(
        onDismissRequest = onDismiss,
        title = "Update ready",
        confirmLabel = "Install",
        onConfirm = onInstall,
        dismissLabel = "Later",
        content = {
            Column {
                Text(
                    text = "Elara ${release.versionName} is downloaded and verified.",
                    style = ElaraTheme.type.body,
                    color = colors.textSecondary
                )
                val notes = release.notes.trim()
                if (notes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = notes,
                        style = ElaraTheme.type.rowSubtitle,
                        color = colors.textSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        }
    )
}
