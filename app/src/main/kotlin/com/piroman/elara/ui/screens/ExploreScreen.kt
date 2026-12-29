package com.piroman.elara.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.piroman.elara.data.model.Track
import com.piroman.elara.data.repository.MusicRepository
import com.piroman.elara.ui.LazyKeys
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraCoverTile
import com.piroman.elara.ui.components.ElaraLargeHeader
import com.piroman.elara.ui.components.ElaraSectionHeader
import com.piroman.elara.ui.components.ElaraTrackTile
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.theme.ElaraTheme

/**
 * 36 dp pill wrap shared by Explore's categories / trending searches and
 * Search's recent searches / browse categories. Each pill sits in a 48 dp
 * touch target; [accentText] distinguishes accent labels (categories) from
 * primary labels (recent searches).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TermPillFlow(
    terms: List<String>,
    accentText: Boolean,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyed = remember(terms) { LazyKeys.withOccurrence(terms) { it } }
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        keyed.forEach { (term, key) ->
            key(key) {
                TermPill(
                    text = term,
                    accentText = accentText,
                    onClick = { onClick(term) }
                )
            }
        }
    }
}

@Composable
private fun TermPill(
    text: String,
    accentText: Boolean,
    onClick: () -> Unit
) {
    val colors = ElaraTheme.colors
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .height(36.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.pillFill)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = ElaraTheme.type.action.copy(fontWeight = FontWeight.Medium),
                color = if (accentText) colors.accent else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExploreErrorPanel(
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
private fun ExploreSkeletonTile() {
    val colors = ElaraTheme.colors
    Column(modifier = Modifier.padding(start = 20.dp)) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.pillFill)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .width(110.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.pillFill)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(70.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.pillFill)
        )
    }
}

@Composable
private fun ExploreCoverShelf(
    tiles: List<MusicRepository.BrowseTile>,
    onOpen: (MusicRepository.BrowseTile) -> Unit
) {
    val keyed = remember(tiles) { LazyKeys.withOccurrence(tiles) { it.id } }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(keyed, key = { it.second }) { (tile, _) ->
            ElaraCoverTile(
                image = tile.image,
                title = tile.title,
                subtitle = tile.subtitle,
                onClick = { onOpen(tile) },
                size = 150.dp
            )
        }
    }
}

@Composable
private fun ExploreTrackShelf(
    tracks: List<Track>,
    viewModel: MainViewModel
) {
    val keyed = remember(tracks) { LazyKeys.withOccurrence(tracks) { it.id } }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(keyed, key = { it.second }) { (track, _) ->
            ElaraTrackTile(
                track = track,
                onClick = { viewModel.playTrack(track, tracks) },
                size = 150.dp
            )
        }
    }
}

/**
 * Explore: all discovery shelves moved off Home (spec §5.2), in spec order,
 * using the same refresh/loading/error factory as Home.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    viewModel: MainViewModel,
    onOpenBrowse: () -> Unit,
    onOpenCategory: (String) -> Unit
) {
    val colors = ElaraTheme.colors
    val isConnecting by viewModel.isConnecting.collectAsState()
    val homeLoadFailed by viewModel.homeLoadFailed.collectAsState()
    val charts by viewModel.charts.collectAsState()
    val newReleases by viewModel.newReleases.collectAsState()
    val newSongs by viewModel.newSongs.collectAsState()
    val trendingTracks by viewModel.trendingTracks.collectAsState()
    val throwback by viewModel.throwback.collectAsState()
    val mostPlayed by viewModel.mostPlayed.collectAsState()
    val trendingSearches by viewModel.trendingSearches.collectAsState()
    val youTubeTop by viewModel.youTubeTop.collectAsState()
    val youTubeHipHop by viewModel.youTubeHipHop.collectAsState()

    LaunchedEffect(Unit) { viewModel.refreshHomeIfStale() }

    val loading = isConnecting && charts.isEmpty()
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
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("explore_screen"),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                item(key = "header") {
                    ElaraLargeHeader(title = "Explore")
                }

                if (homeLoadFailed) {
                    item(key = "error") {
                        ExploreErrorPanel(
                            onRetry = viewModel::retryHome,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                }

                // 1. Browse categories (static list; always present).
                item(key = "categories") {
                    Column {
                        ElaraSectionHeader(title = "Browse categories")
                        TermPillFlow(
                            terms = HomeCategories,
                            accentText = true,
                            onClick = onOpenCategory
                        )
                    }
                }

                // 2. Top charts (also the first loading skeleton slot).
                if (charts.isNotEmpty() || loading) {
                    item(key = "charts") {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            ElaraSectionHeader(title = "Top charts")
                            if (loading) {
                                ExploreSkeletonTile()
                            } else {
                                ExploreCoverShelf(charts) { tile ->
                                    viewModel.loadBrowsePlaylist(tile)
                                    onOpenBrowse()
                                }
                            }
                        }
                    }
                }

                // 3. New releases.
                if (newReleases.isNotEmpty()) {
                    item(key = "new-releases") {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            ElaraSectionHeader(title = "New releases")
                            ExploreCoverShelf(newReleases) { tile ->
                                viewModel.loadBrowsePlaylist(tile)
                                onOpenBrowse()
                            }
                        }
                    }
                }

                // 4. New songs.
                if (newSongs.isNotEmpty()) {
                    item(key = "new-songs") {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            ElaraSectionHeader(title = "New songs")
                            ExploreTrackShelf(newSongs, viewModel)
                        }
                    }
                }

                // 5. Trending Songs.
                if (trendingTracks.isNotEmpty()) {
                    item(key = "trending") {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            ElaraSectionHeader(title = "Trending Songs")
                            ExploreTrackShelf(trendingTracks, viewModel)
                        }
                    }
                }

                // 6. Throwback.
                if (throwback.isNotEmpty()) {
                    item(key = "throwback") {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            ElaraSectionHeader(title = "Throwback")
                            ExploreCoverShelf(throwback) { tile ->
                                viewModel.loadBrowsePlaylist(tile)
                                onOpenBrowse()
                            }
                        }
                    }
                }

                // 7. Most played.
                if (mostPlayed.isNotEmpty()) {
                    item(key = "most-played") {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            ElaraSectionHeader(title = "Most played")
                            ExploreTrackShelf(mostPlayed, viewModel)
                        }
                    }
                }

                // 8. Trending searches.
                if (trendingSearches.isNotEmpty()) {
                    item(key = "trending-searches") {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            ElaraSectionHeader(title = "Trending searches")
                            TermPillFlow(
                                terms = trendingSearches,
                                accentText = true,
                                onClick = onOpenCategory
                            )
                        }
                    }
                }

                // 9. YouTube Music top songs.
                if (youTubeTop.isNotEmpty()) {
                    item(key = "yt-top") {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            ElaraSectionHeader(title = "YouTube Music top songs")
                            ExploreTrackShelf(youTubeTop, viewModel)
                        }
                    }
                }

                // 10. YouTube Music hip-hop.
                if (youTubeHipHop.isNotEmpty()) {
                    item(key = "yt-hip-hop") {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            ElaraSectionHeader(title = "YouTube Music hip-hop")
                            ExploreTrackShelf(youTubeHipHop, viewModel)
                        }
                    }
                }
            }
        }
    }
}
