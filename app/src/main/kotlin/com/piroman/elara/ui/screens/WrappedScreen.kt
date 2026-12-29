package com.piroman.elara.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.data.history.MonthAggregate
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraCompactHeader
import com.piroman.elara.ui.components.ElaraDivider
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.components.TrackArtwork
import com.piroman.elara.ui.theme.BackdropKind
import com.piroman.elara.ui.theme.ElaraTheme
import com.piroman.elara.ui.theme.playerBackdrop
import com.piroman.elara.ui.theme.rememberPlayerBackdrop

/**
 * Elara Wrapped — this month's listening, as one recap screen.
 *
 * The data is the [MonthAggregate] that playback already records (plays +
 * listening time + per-track counts), joined against the app's track sources
 * by [MainViewModel.monthTopTracks]. Pure presentation, like the stats screen
 * it sits beside in Library.
 *
 * The share action copies a plain-text recap — no bitmap export, no
 * FileProvider plumbing — because the point of Wrapped is the *numbers*:
 * minutes, plays, top songs. Text also survives every messaging app's
 * compression, which a rendered card does not.
 */
@Composable
fun WrappedScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val colors = ElaraTheme.colors
    val context = LocalContext.current
    val aggregate by viewModel.monthAggregate.collectAsState()
    val topTracks by viewModel.monthTopTracks.collectAsState()
    val bottomPadding = LocalShellBottomInset.current + 16.dp
    val heroBackdrop = rememberPlayerBackdrop(
        albumArt = topTracks.firstOrNull()?.first?.albumArt,
        kind = BackdropKind.NOW_PLAYING
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ElaraCompactHeader(
                title = "Elara Wrapped",
                onBack = onBack,
                right = {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) {
                                val text = buildString {
                                    appendLine("My ${viewModel.monthLabel(aggregate)} on Elara:")
                                    appendLine("• ${viewModel.monthMinutes(aggregate)} minutes listened")
                                    appendLine("• ${aggregate.plays} plays")
                                    if (topTracks.isNotEmpty()) {
                                        appendLine("Top songs:")
                                        topTracks.take(5).forEachIndexed { i, (track, count) ->
                                            appendLine("  ${i + 1}. ${track.title} — ${track.artist} ($count×)")
                                        }
                                    }
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Wrapped"))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                item(key = "hero") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 4.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .playerBackdrop(heroBackdrop)
                            .padding(20.dp)
                    ) {
                        Text(
                            text = viewModel.monthLabel(aggregate).uppercase(),
                            style = ElaraTheme.type.albumOverline,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Your month in music",
                            style = ElaraTheme.type.detailTitle,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            WrappedStat(
                                value = "${viewModel.monthMinutes(aggregate)}",
                                unit = "min",
                                label = "Listened",
                                modifier = Modifier.weight(1f)
                            )
                            WrappedStat(
                                value = "${aggregate.plays}",
                                unit = "plays",
                                label = "Songs played",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                item(key = "top-header") {
                    Text(
                        text = "Top songs this month",
                        style = ElaraTheme.type.sectionTitle,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = 24.dp,
                            bottom = 12.dp
                        )
                    )
                }

                if (topTracks.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = "Nothing yet — play some songs and this fills up over the month.",
                            style = ElaraTheme.type.rowSubtitle.copy(lineHeight = 19.sp),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                } else {
                    item(key = "top-songs") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.chrome)
                                .padding(vertical = 4.dp)
                        ) {
                            topTracks.forEachIndexed { index, (track, count) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = ElaraTheme.type.rowTitle,
                                        color = colors.textSecondary,
                                        modifier = Modifier.width(24.dp)
                                    )
                                    TrackArtwork(
                                        url = track.albumArt,
                                        size = 44.dp,
                                        cornerRadius = 8.dp,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = ElaraTheme.type.rowTitle,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist,
                                            style = ElaraTheme.type.rowSubtitle,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${count}×",
                                        style = ElaraTheme.type.rowSubtitle.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.textSecondary
                                    )
                                }
                                if (index != topTracks.lastIndex) {
                                    ElaraDivider(startInset = 92.dp, endInset = 12.dp)
                                }
                            }
                        }
                    }
                }

                item(key = "footnote") {
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "Wrapped counts plays and listening time from the moment this month began. Reinstalling the app resets it.",
                        style = ElaraTheme.type.rowSubtitle,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WrappedStat(
    value: String,
    unit: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = ElaraTheme.type.display.copy(
                fontSize = 32.sp,
                lineHeight = 38.sp
            ),
            color = Color.White
        )
        Text(
            text = unit,
            style = ElaraTheme.type.rowSubtitle,
            color = Color.White.copy(alpha = 0.82f)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = ElaraTheme.type.rowSubtitle.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = Color.White.copy(alpha = 0.82f)
        )
    }
}
