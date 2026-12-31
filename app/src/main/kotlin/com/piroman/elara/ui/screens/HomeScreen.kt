package com.piroman.elara.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraCoverTile
import com.piroman.elara.ui.components.ElaraLargeHeader
import com.piroman.elara.ui.components.ElaraSectionHeader
import com.piroman.elara.ui.components.ElaraTopPickCard
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.data.ElaraDerivations
import com.piroman.elara.ui.theme.ElaraTheme

@Composable
private fun SettingsButton(onClick: () -> Unit) {
    val colors = ElaraTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("home_settings"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Settings,
            contentDescription = "Settings",
            tint = colors.accent,
            modifier = Modifier.size(31.dp)
        )
    }
}

@Composable
private fun HomeErrorPanel(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ElaraTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.chrome)
            .padding(14.dp)
    ) {
        Text(
            text = "Couldn't load today's picks",
            style = ElaraTheme.type.rowTitle.copy(fontWeight = FontWeight.SemiBold),
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Check your connection and try again.",
            style = ElaraTheme.type.rowSubtitle,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(role = Role.Button, onClick = onRetry),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.accent)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Retry",
                    style = ElaraTheme.type.action,
                    color = colors.onAccent,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TopPickSkeletonRow() {
    val colors = ElaraTheme.colors
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(2) {
            Column {
                Box(
                    modifier = Modifier.height(18.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.pillFill)
                    )
                }
                Spacer(modifier = Modifier.height(9.dp))
                Box(
                    modifier = Modifier
                        .size(width = 260.dp, height = 357.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.pillFill)
                )
            }
        }
    }
}

/**
 * Home ("Listen Now"): Top Picks shelf of every featured tile followed by the
 * Recently Played shelf (falling back to Quick Picks from trending tracks).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenBrowse: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRecentAll: () -> Unit
) {
    val colors = ElaraTheme.colors
    val featured by viewModel.featuredPlaylists.collectAsState()
    val trendingTracks by viewModel.trendingTracks.collectAsState()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState()
    val isConnecting by viewModel.isConnecting.collectAsState()
    val homeLoadFailed by viewModel.homeLoadFailed.collectAsState()

    LaunchedEffect(Unit) { viewModel.refreshHomeIfStale() }

    val recent = remember(recentlyPlayed, trendingTracks) {
        ElaraDerivations.homeRecent(recentlyPlayed, trendingTracks)
    }
    val keyedFeatured = remember(featured) { LazyKeys.withOccurrence(featured) { it.id } }
    val keyedRecent = remember(recent.tracks) { LazyKeys.withOccurrence(recent.tracks) { it.id } }
    val loading = isConnecting && featured.isEmpty()
    val ptrState = rememberPullToRefreshState()
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    Box(modifier = Modifier.fillMaxSize().background(colors.bg)) {
        PullToRefreshBox(
            isRefreshing = isConnecting,
            onRefresh = viewModel::retryHome,
            modifier = Modifier.fillMaxSize(),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = ptrState,
                    isRefreshing = isConnecting,
                    modifier = Modifier.align(Alignment.TopCenter),
                    containerColor = colors.surface,
                    color = colors.accent
                )
            }
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                item(key = "header") {
                    ElaraLargeHeader(
                        title = "Listen Now",
                        right = { SettingsButton(onClick = onOpenSettings) }
                    )
                }

                if (homeLoadFailed) {
                    item(key = "error") {
                        HomeErrorPanel(
                            onRetry = viewModel::retryHome,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                }

                if (featured.isNotEmpty() || loading) {
                    item(key = "top-picks") {
                        Column {
                            ElaraSectionHeader(title = "Top Picks")
                            if (loading) {
                                TopPickSkeletonRow()
                            } else {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(keyedFeatured, key = { it.second }) { (tile, _) ->
                                        Column {
                                            Text(
                                                text = ElaraDerivations.browseKindLabel(tile.kind),
                                                style = ElaraTheme.type.overline,
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(9.dp))
                                            ElaraTopPickCard(
                                                tile = tile,
                                                onClick = {
                                                    viewModel.loadBrowsePlaylist(tile)
                                                    onOpenBrowse()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (recent.tracks.isNotEmpty()) {
                    item(key = "recent") {
                        Column {
                            ElaraSectionHeader(
                                title = recent.title,
                                actionLabel = "See all",
                                onAction = onOpenRecentAll
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(keyedRecent, key = { it.second }) { (track, _) ->
                                    ElaraCoverTile(
                                        image = track.albumArt,
                                        title = track.title,
                                        subtitle = track.artist.orEmpty(),
                                        onClick = { viewModel.playTrack(track, recent.tracks) },
                                        size = 150.dp
                                    )
                                }
                            }
                        }
                    }
                }

                if (!loading && !homeLoadFailed && featured.isEmpty() && recent.tracks.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = "Nothing here yet.",
                            style = ElaraTheme.type.body,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 48.dp)
                        )
                    }
                }
            }
        }
    }
}
