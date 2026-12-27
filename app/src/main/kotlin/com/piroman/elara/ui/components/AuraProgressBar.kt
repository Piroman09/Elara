package com.piroman.elara.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import com.piroman.elara.ui.theme.AuraAccent
import com.piroman.elara.ui.theme.AuraAccentSoft

/**
 * The shared pill progress bar. A non-null [progress] is clamped to `0f..1f`
 * and drawn as a filling bar; `null` means indeterminate (unknown total) and
 * slides a 30% segment across the track. When the system animator is off
 * ([rememberReducedMotion]), the indeterminate segment is drawn statically at
 * the start instead of starting an infinite transition.
 *
 * Height comes entirely from [modifier]; colours default to the Aura accent
 * family.
 */
@Composable
fun AuraProgressBar(
    progress: Float?,
    modifier: Modifier = Modifier,
    color: Color = AuraAccent,
    trackColor: Color = AuraAccentSoft
) {
    val indeterminate = progress == null
    val clamped = progress?.coerceIn(0f, 1f)
    val reducedMotion = rememberReducedMotion()

    // Read inside the Canvas draw lambda so the animation invalidates the draw
    // phase rather than recomposing every frame.
    val fill by animateFloatAsState(
        targetValue = clamped ?: 0f,
        animationSpec = tween(450, easing = LinearEasing),
        label = "progressFill"
    )
    val phase: State<Float>? = if (indeterminate && !reducedMotion) {
        rememberInfiniteTransition(label = "progressIndeterminate").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "progressPhase"
        )
    } else {
        null
    }

    val semantics = if (clamped != null) {
        Modifier.progressSemantics(clamped)
    } else {
        Modifier.progressSemantics()
    }

    Canvas(modifier = modifier.then(semantics)) {
        val radius = CornerRadius(size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = radius)
        if (!indeterminate) {
            if (fill > 0f) {
                clipRect(right = size.width * fill) {
                    drawRoundRect(color = color, size = size, cornerRadius = radius)
                }
            }
        } else {
            val segmentWidth = size.width * if (reducedMotion) 0.35f else 0.30f
            val x = if (phase == null) {
                0f
            } else {
                (size.width + segmentWidth) * phase.value - segmentWidth
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(x, 0f),
                size = Size(segmentWidth, size.height),
                cornerRadius = radius
            )
        }
    }
}
