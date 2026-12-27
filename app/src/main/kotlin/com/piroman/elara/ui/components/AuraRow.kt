package com.piroman.elara.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.piroman.elara.data.download.DownloadProgressFormat
import com.piroman.elara.ui.theme.AuraOutline
import com.piroman.elara.ui.theme.AuraTextPrimary
import com.piroman.elara.ui.theme.AuraTextSecondary
import com.piroman.elara.ui.theme.AuraTextTertiary
import com.piroman.elara.ui.theme.Motion

/**
 * The shared list row: optional [leading] slot, optional square artwork
 * (44 dp, 8 dp radius by default) with a 12 dp gap, title/subtitle (and
 * optional [extraLine]), and an optional [trailing] slot. Rows with hairline
 * separators inset to the text start; the row scales to 0.97 while pressed
 * (spec §7.5).
 *
 * Click/long-click: when [onClick] is non-null the content row is clickable
 * with [Role.Button] and [onLongClick] is wired through `combinedClickable`;
 * when [onClick] is null there is no clickable modifier and [onLongClick] is
 * ignored. Callers that supply their own artwork via [leading] get the same
 * title/subtitle metrics, plus the same 12 dp gap after the leading art that
 * the [artworkUrl] branch gets. Callers using [showDivider] with a custom
 * [leading] should pass [leadingSize] (the width of that art) so the hairline
 * starts at the text instead of at the row edge.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AuraRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    artworkUrl: String? = null,
    artworkSize: Dp = 44.dp,
    artworkCornerRadius: Dp = 8.dp,
    extraLine: String? = null,
    progress: Float? = null,
    titleColor: Color = AuraTextPrimary,
    showDivider: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    leadingSize: Dp? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(Motion.Quick),
        label = "press"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .then(
                    if (onClick != null) {
                        Modifier.combinedClickable(
                            interactionSource = interactionSource,
                            role = Role.Button,
                            onClick = onClick,
                            onLongClick = { onLongClick?.invoke() }
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                leading.invoke()
                Spacer(modifier = Modifier.width(12.dp))
            }
            if (artworkUrl != null) {
                TrackArtwork(
                    url = artworkUrl,
                    size = artworkSize,
                    cornerRadius = artworkCornerRadius
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = titleColor,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.1).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = AuraTextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (progress != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    // The 3 dp row and the label's unbounded height keep the row
                    // from growing: the 11 sp label overflows visually (centred)
                    // without contributing height, so the column grows 7 dp.
                    Row(
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AuraProgressBar(
                            progress = DownloadProgressFormat.fraction(progress),
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        val label = DownloadProgressFormat.label(progress)
                        if (label != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                color = AuraTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                textAlign = TextAlign.End,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                modifier = Modifier
                                    .widthIn(min = 34.dp)
                                    .wrapContentHeight(unbounded = true)
                            )
                        }
                    }
                } else {
                    extraLine?.let {
                        Text(
                            text = it,
                            color = AuraTextTertiary,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            trailing?.invoke()
        }
        if (showDivider) {
            val dividerStart = when {
                artworkUrl != null -> artworkSize + 12.dp
                leading != null -> (leadingSize ?: 0.dp) + 12.dp
                else -> 0.dp
            }
            HorizontalDivider(
                modifier = Modifier.padding(start = dividerStart),
                thickness = 1.dp,
                color = AuraOutline
            )
        }
    }
}
