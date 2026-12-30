package com.piroman.elara.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.piroman.elara.data.download.DownloadManager
import com.piroman.elara.data.download.DownloadProgressFormat
import com.piroman.elara.data.model.Track
import com.piroman.elara.ui.theme.ElaraTheme
import kotlinx.coroutines.flow.StateFlow

/**
 * The shared 60 dp track row (46 dp art + title/subtitle + trailing +).
 * While [downloadStates] carries a `Downloading` state for this track, the
 * subtitle leaf adds the 1.21.0 inline progress line and the row grows to
 * 72 dp; the flow is only collected inside that leaf.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ElaraTrackRow(
    track: Track,
    onClick: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String = track.artist.orEmpty(),
    onSubtitleClick: (() -> Unit)? = null,
    downloadStates: StateFlow<Map<String, DownloadManager.State>>? = null,
    rowHeight: Dp = 60.dp,
    artworkSize: Dp = 46.dp,
    dividerStartInset: Dp = 78.dp,
    showDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val colors = ElaraTheme.colors
    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        Modifier.clickable(onClick = onClick)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = rowHeight)
                .then(clickModifier)
                .padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtwork(
                url = track.albumArt,
                size = artworkSize,
                cornerRadius = 8.dp,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 7.dp)
            ) {
                Text(
                    text = track.title,
                    style = ElaraTheme.type.rowTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                SubtitleAndProgress(
                    subtitle = subtitle,
                    onSubtitleClick = onSubtitleClick,
                    downloadStates = downloadStates,
                    trackId = track.id
                )
            }
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                if (trailing != null) {
                    trailing()
                } else {
                    ElaraTrackPlusButton(
                        onClick = onMore,
                        contentDescription = "Track options for ${track.title}"
                    )
                }
            }
        }
        if (showDivider) {
            ElaraDivider(startInset = dividerStartInset, endInset = 20.dp)
        }
    }
}

@Composable
private fun SubtitleAndProgress(
    subtitle: String,
    onSubtitleClick: (() -> Unit)?,
    downloadStates: StateFlow<Map<String, DownloadManager.State>>?,
    trackId: String
) {
    val colors = ElaraTheme.colors
    val subtitleModifier = if (onSubtitleClick != null) {
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(role = Role.Button, onClick = onSubtitleClick)
    } else {
        Modifier
    }
    Text(
        text = subtitle,
        style = ElaraTheme.type.rowSubtitle,
        color = colors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = subtitleModifier
    )
    if (downloadStates != null) {
        val states by downloadStates.collectAsState()
        val downloading = states[trackId] as? DownloadManager.State.Downloading
        if (downloading != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = DownloadProgressFormat.label(downloading.progress) ?: "Downloading",
                style = ElaraTheme.type.progressLabel,
                color = colors.textSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
            )
            Spacer(modifier = Modifier.height(1.dp))
            ThinProgressBar(
                fraction = DownloadProgressFormat.fraction(downloading.progress),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            )
        }
    }
}

/** 3 dp determinate/indeterminate progress line shared by row and player. */
@Composable
internal fun ThinProgressBar(
    fraction: Float?,
    modifier: Modifier = Modifier,
    trackColor: androidx.compose.ui.graphics.Color = ElaraTheme.colors.divider,
    fillColor: androidx.compose.ui.graphics.Color = ElaraTheme.colors.progress
) {
    if (fraction == null || !fraction.isFinite()) {
        val reducedMotion = rememberReducedMotion()
        val transition = rememberInfiniteTransition(label = "ThinProgress")
        val animatedPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing)
            ),
            label = "ThinProgressPhase"
        )
        val phase = if (reducedMotion) 0.34f else animatedPhase
        val progressSemantics = Modifier.semantics {
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        }
        Canvas(modifier = modifier.then(progressSemantics)) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = trackColor, cornerRadius = radius)
            val segment = size.width * 0.32f
            val x = (size.width - segment) * phase
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(x, 0f),
                size = Size(segment, size.height),
                cornerRadius = radius
            )
        }
    } else {
        val clamped = fraction.coerceIn(0f, 1f)
        val progressSemantics = Modifier.semantics {
            progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
        }
        Canvas(modifier = modifier.then(progressSemantics)) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = trackColor, cornerRadius = radius)
            if (clamped > 0f) {
                drawRoundRect(
                    color = fillColor,
                    size = Size(size.width * clamped, size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}

/** Accent plus glyph in a 48 dp circular-tinted touch target. */
@Composable
fun ElaraTrackPlusButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val colors = ElaraTheme.colors
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = ElaraIcons.Plus,
            contentDescription = contentDescription,
            tint = colors.accent,
            modifier = Modifier.size(20.dp)
        )
    }
}
