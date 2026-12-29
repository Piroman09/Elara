package com.piroman.elara.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.data.stats.ListeningStatsFormat
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.ElaraCompactHeader
import com.piroman.elara.ui.components.LocalShellBottomInset
import com.piroman.elara.ui.theme.ElaraTheme

/**
 * Listening statistics: total time spent playing music and how many unique
 * tracks that covers. Data is already collected live by [ListeningStatsManager];
 * this screen is pure presentation.
 */
@Composable
fun ListeningStatsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val colors = ElaraTheme.colors
    val totalMs by viewModel.totalListeningMs.collectAsState()
    val uniqueTracks by viewModel.uniqueTracksListened.collectAsState()

    // Shared with LibraryScreen's row so the two cannot disagree — they used to
    // be separate hand-rolled copies that both printed "1 hours".
    val listened = ListeningStatsFormat.duration(totalMs)
    val bottomPadding = LocalShellBottomInset.current + 16.dp

    Box(Modifier.fillMaxSize().background(colors.bg)) {
        Column(Modifier.fillMaxSize()) {
            ElaraCompactHeader(
                title = "Listening stats",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatCard(
                                icon = Icons.Filled.AvTimer,
                                value = listened.value,
                                unit = listened.unit,
                                label = "Listened",
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                icon = Icons.Filled.MusicNote,
                                value = "$uniqueTracks",
                                unit = "tracks",
                                label = "Unique songs",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = "These numbers only count time the player was actually playing — pauses and seeks are excluded. Reinstalling the app resets them.",
                            style = ElaraTheme.type.rowSubtitle,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    value: String,
    unit: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = ElaraTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.chrome)
            .padding(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = ElaraTheme.type.display.copy(
                    fontSize = 28.sp,
                    lineHeight = 34.sp
                ),
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = unit,
                style = ElaraTheme.type.action,
                color = colors.accent,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = ElaraTheme.type.rowSubtitle,
            color = colors.textSecondary
        )
    }
}
