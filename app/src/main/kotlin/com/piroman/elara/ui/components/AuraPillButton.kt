package com.piroman.elara.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.piroman.elara.ui.theme.AuraAccent
import com.piroman.elara.ui.theme.AuraOnAccent
import com.piroman.elara.ui.theme.AuraOutline
import com.piroman.elara.ui.theme.AuraTextPrimary
import com.piroman.elara.ui.theme.AuraTextSecondary
import com.piroman.elara.ui.theme.Motion

/**
 * The shared 44 dp pill button: fully rounded (999 dp), 15 sp semibold label,
 * optional 18 dp leading [icon], single line.
 *
 * Filled variant is the coral accent fill with white content; the outlined
 * variant is transparent with a 1 dp [AuraOutline] border and primary-ink
 * content. While pressed the button scales to 0.97 (see spec §7.5); otherwise
 * it is static — no looping animation.
 *
 * @param enabled forwarded to the underlying button; disabled colours dim the
 *   fill/content (and the outlined border) so a disabled button reads disabled.
 */
@Composable
fun AuraPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    filled: Boolean = true,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(Motion.Quick),
        label = "press"
    )
    val pillModifier = modifier
        .height(44.dp)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    val shape = RoundedCornerShape(999.dp)

    if (filled) {
        Button(
            onClick = onClick,
            modifier = pillModifier,
            enabled = enabled,
            shape = shape,
            interactionSource = interactionSource,
            colors = ButtonDefaults.buttonColors(
                containerColor = AuraAccent,
                contentColor = AuraOnAccent,
                disabledContainerColor = AuraAccent.copy(alpha = 0.38f),
                disabledContentColor = AuraOnAccent.copy(alpha = 0.6f)
            )
        ) {
            PillContent(text = text, icon = icon)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = pillModifier,
            enabled = enabled,
            shape = shape,
            interactionSource = interactionSource,
            border = BorderStroke(
                width = 1.dp,
                color = if (enabled) AuraOutline else AuraOutline.copy(alpha = 0.5f)
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.Transparent,
                contentColor = AuraTextPrimary,
                disabledContentColor = AuraTextSecondary.copy(alpha = 0.38f),
                disabledContainerColor = Color.Transparent
            )
        ) {
            PillContent(text = text, icon = icon)
        }
    }
}

@Composable
private fun PillContent(text: String, icon: ImageVector?) {
    if (icon != null) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1
    )
}
