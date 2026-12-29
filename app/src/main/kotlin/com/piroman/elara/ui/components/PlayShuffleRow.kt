package com.piroman.elara.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.piroman.elara.ui.theme.ElaraTheme

/**
 * The Play / Shuffle pair that heads a downloaded collection, with an optional
 * trailing action.
 *
 * Restyled for Elara as two equal-width 44 dp `pillFill` pills inside 48 dp
 * touch targets, with accent icons and labels. Heights and widths are equal so
 * the pair reads as one control regardless of label length.
 *
 * @param onPlay invoked by the Play button.
 * @param onShuffle invoked by the Shuffle button. The caller picks the track —
 *   this row deliberately does not, so it stays free of playback policy.
 * @param enabled false dims both buttons. Pass the collection's non-emptiness:
 *   playing "the first track" of nothing is meaningless.
 * @param trailing optional extra action placed after Shuffle.
 */
@Composable
fun PlayShuffleRow(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlayShufflePill(
            text = "Play",
            icon = ElaraIcons.Play,
            onClick = onPlay,
            enabled = enabled,
            modifier = Modifier.weight(1f)
        )
        PlayShufflePill(
            text = "Shuffle",
            icon = Icons.Default.Shuffle,
            onClick = onShuffle,
            enabled = enabled,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
private fun PlayShufflePill(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = ElaraTheme.colors
    val foreground = if (enabled) colors.accent else colors.textDisabled
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(50))
                .background(if (enabled) colors.pillFill else colors.pillFill.copy(alpha = 0.55f))
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = ElaraTheme.type.action,
                color = foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
