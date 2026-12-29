package com.piroman.elara.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.piroman.elara.data.model.Track
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraCompactHeader
import com.piroman.elara.ui.components.ElaraDivider
import com.piroman.elara.ui.components.ElaraIcons
import com.piroman.elara.ui.components.ElaraTrackActionsHost
import com.piroman.elara.ui.components.ElaraTrackRow
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.components.rememberTrackActionsController
import com.piroman.elara.ui.data.ElaraDerivations
import com.piroman.elara.ui.theme.ElaraTheme

/**
 * The compact-header action pill shared by the browse Song list and Playlist
 * detail: 34 dp visual fill pill in a 48 dp touch target, min visual width
 * 80 dp, 14 dp horizontal padding, 14 dp icon + 5 dp gap, accent foreground.
 */
@Composable
internal fun SongListHeaderPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    alpha: Float = 1f
) {
    val colors = ElaraTheme.colors
    Box(
        modifier = modifier
            .alpha(alpha)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(34.dp)
                .widthIn(min = 80.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.pillFill)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = text,
                style = ElaraTheme.type.action,
                color = colors.accent,
                maxLines = 1
            )
        }
    }
}

/**
 * Song list (browse playlist) per spec §5.6: compact header with Add/Saved
 * action, title, loading skeleton rows or error copy, then 60 dp Elara rows.
 * Long-press and the trailing plus both open the track actions sheet.
 */
@Composable
fun BrowsePlaylistScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenArtist: (String, Track) -> Unit,
    onOpenAlbum: (String, String) -> Unit
) {
    val colors = ElaraTheme.colors
    val browse by viewModel.browsePlaylist.collectAsState()
    val isLoading by viewModel.isBrowseLoading.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val controller = rememberTrackActionsController()
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    // While a new browse load is in flight the previous result is stale, so the
    // title falls back to "Playlist" and the save pill hides until it lands.
    val loaded = browse?.takeIf { !isLoading }
    val saved = loaded?.let { ElaraDerivations.isSavedBrowseTitle(it.title, playlists) } ?: false
    val tracks = loaded?.tracks.orEmpty()
    val tracksKeyed = remember(tracks) { LazyKeys.withOccurrence(tracks) { it.id } }

    val rightAction: @Composable () -> Unit = {
        SongListHeaderPill(
            text = if (saved) "Saved" else "Add",
            icon = if (saved) Icons.Default.Check else ElaraIcons.Plus,
            enabled = loaded != null && !saved,
            alpha = if (loaded == null) 0.6f else 1f,
            onClick = { viewModel.saveBrowsePlaylistToLibrary() }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .testTag("browse_playlist")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ElaraCompactHeader(
                title = loaded?.title ?: "Playlist",
                onBack = onBack,
                right = rightAction
            )

            when {
                isLoading -> {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        repeat(3) { BrowseSkeletonRow() }
                    }
                }

                loaded == null -> {
                    Text(
                        text = "Couldn't load this playlist.",
                        style = ElaraTheme.type.body,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 48.dp)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomPadding)
                    ) {
                        items(tracksKeyed, key = { it.second }) { (track, _) ->
                            ElaraTrackRow(
                                track = track,
                                onClick = { viewModel.playTrack(track, tracks) },
                                onMore = { controller.show(track) },
                                subtitle = track.artist.orEmpty(),
                                onSubtitleClick = if (!track.artist.orEmpty().isBlank()) {
                                    { onOpenArtist(track.artist, track) }
                                } else {
                                    null
                                },
                                downloadStates = viewModel.downloadStates,
                                onLongClick = { controller.show(track) }
                            )
                        }
                    }
                }
            }
        }
    }

    ElaraTrackActionsHost(
        controller = controller,
        viewModel = viewModel,
        onOpenArtist = onOpenArtist,
        onOpenAlbum = onOpenAlbum
    )
}

@Composable
private fun BrowseSkeletonRow() {
    val colors = ElaraTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.pillFill)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Box(
                    modifier = Modifier
                        .width(138.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.pillFill)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(92.dp)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.pillFill)
                )
            }
        }
        ElaraDivider(startInset = 78.dp, endInset = 20.dp)
    }
}
