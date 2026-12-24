package com.piroman.elara.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.data.stats.ListeningStatsFormat
import com.piroman.elara.ui.MainViewModel
import com.piroman.elara.ui.components.AuraAmbientBackground
import com.piroman.elara.ui.components.AuraLargeTitle
import com.piroman.elara.ui.theme.AuraAccentSoft
import com.piroman.elara.ui.theme.AuraAccentText
import com.piroman.elara.ui.theme.AuraOutline
import com.piroman.elara.ui.theme.AuraSurface
import com.piroman.elara.ui.theme.AuraTextPrimary
import com.piroman.elara.ui.theme.AuraTextSecondary
import com.piroman.elara.ui.theme.AuraTextTertiary
import com.piroman.elara.ui.theme.AuraType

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
    val totalMs by viewModel.totalListeningMs.collectAsState()
    val uniqueTracks by viewModel.uniqueTracksListened.collectAsState()

    // Shared with LibraryScreen's row so the two cannot disagree — they used to
    // be separate hand-rolled copies that both printed "1 hours".
    val listened = ListeningStatsFormat.duration(totalMs)

    Box(Modifier.fillMaxSize()) {
        AuraAmbientBackground(Modifier.matchParentSize(), intensity = 0.45f)
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = AuraTextPrimary
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 100.dp)
            ) {
                item {
                    AuraLargeTitle(
                        "Listening stats",
                        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                    )
                }
                item {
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
                        color = AuraTextTertiary,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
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
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(AuraSurface)
            .border(1.dp, AuraOutline, RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(AuraAccentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AuraAccentText,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = AuraType.Duration.copy(
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AuraTextPrimary
                )
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = unit,
                color = AuraTextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = AuraTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
