package com.piroman.elara.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.piroman.elara.data.model.Track
import com.piroman.elara.ui.theme.ElaraTheme

/** The four bottom destinations, in mockup order minus Stations. */
enum class ElaraTab(val route: String, val label: String) {
    HOME("home", "Home"),
    EXPLORE("explore", "Explore"),
    LIBRARY("library", "Library"),
    SEARCH("search", "Search")
}

/** Extra bottom padding each screen adds below the fixed shell chrome. */
val LocalShellBottomInset = compositionLocalOf { 0.dp }

@Composable
private fun tabIcon(tab: ElaraTab): ImageVector = when (tab) {
    ElaraTab.HOME -> ElaraIcons.Home
    ElaraTab.EXPLORE -> ElaraIcons.Explore
    ElaraTab.LIBRARY -> ElaraIcons.Library
    ElaraTab.SEARCH -> ElaraIcons.Search
}

/**
 * 52 dp content navigation bar plus the system navigation inset, on chrome.
 * The 1 dp top hairline is drawn only when no mini player supplies the edge.
 */
@Composable
fun ElaraBottomBar(
    selected: ElaraTab,
    onSelect: (ElaraTab) -> Unit,
    modifier: Modifier = Modifier,
    showTopDivider: Boolean = true
) {
    val colors = ElaraTheme.colors
    Column(modifier = modifier.fillMaxWidth().background(colors.chrome)) {
        if (showTopDivider) {
            ElaraDivider()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(52.dp)
        ) {
            ElaraTab.entries.forEach { tab ->
                val isSelected = tab == selected
                val tint = if (isSelected) colors.accent else colors.textSecondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onSelect(tab) }
                        )
                        .testTag("tab_${tab.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tabIcon(tab),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tab.label,
                        style = ElaraTheme.type.navLabel,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * 66 dp mini player with 1 dp top and bottom hairlines, 46 dp artwork at
 * start 20 dp, title at x=81 with no artist line, and 48 dp play/next targets.
 */
@Composable
fun ElaraMiniPlayer(
    track: Track,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ElaraTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.chrome)
            .testTag("mini_player")
    ) {
        ElaraDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(role = Role.Button, onClick = onExpand)
                    .semantics { contentDescription = "Open player" }
                    .padding(start = 20.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackArtwork(
                    url = track.albumArt,
                    size = 46.dp,
                    cornerRadius = 8.dp,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(15.dp))
                Text(
                    text = track.title,
                    style = ElaraTheme.type.miniTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onTogglePlay)
                    .testTag("mini_play"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) ElaraIcons.Pause else ElaraIcons.Play,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = colors.textPrimary,
                    modifier = Modifier
                        .size(24.dp)
                        .offset(x = 8.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onNext)
                    .testTag("mini_next"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ElaraIcons.Next,
                    contentDescription = "Next",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
        }
        ElaraDivider()
    }
}
