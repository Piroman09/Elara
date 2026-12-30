package com.piroman.elara.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Elara's small custom icon set (spec §3.4): 24×24 viewports, paths tinted by
 * the caller. Non-mockup icons elsewhere may use Material icons directly.
 */
object ElaraIcons {

    private fun icon(
        name: String,
        autoMirror: Boolean = false,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector =
        ImageVector.Builder(
            name = "Elara.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror
        ).apply(block).build()

    private fun ImageVector.Builder.stroke(
        width: Float = 1.8f,
        block: PathBuilder.() -> Unit
    ) = path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block
    )

    private fun ImageVector.Builder.fill(block: PathBuilder.() -> Unit) =
        path(fill = SolidColor(Color.Black), pathBuilder = block)

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcToRelative(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, dx1 = 2f * r, dy1 = 0f)
        arcToRelative(r, r, 0f, isMoreThanHalf = true, isPositiveArc = true, dx1 = -2f * r, dy1 = 0f)
        close()
    }

    val Home: ImageVector by lazy {
        icon("Home") {
            stroke(1.8f) {
                moveTo(3.5f, 10.5f)
                lineTo(12f, 3.5f)
                lineTo(20.5f, 10.5f)
                verticalLineTo(20f)
                horizontalLineTo(14.5f)
                verticalLineTo(14.5f)
                horizontalLineTo(9.5f)
                verticalLineTo(20f)
                horizontalLineTo(3.5f)
                close()
            }
        }
    }

    val Explore: ImageVector by lazy {
        icon("Explore") {
            stroke(1.8f) { circle(12f, 12f, 8.5f) }
            fill {
                moveTo(16f, 8f)
                lineTo(13.4f, 13.4f)
                lineTo(8f, 16f)
                lineTo(10.6f, 10.6f)
                close()
            }
        }
    }

    val Library: ImageVector by lazy {
        icon("Library") {
            stroke(1.8f) {
                moveTo(4.5f, 5f); horizontalLineTo(8f); verticalLineTo(19f); horizontalLineTo(4.5f); close()
                moveTo(9.8f, 5f); horizontalLineTo(13.2f); verticalLineTo(19f); horizontalLineTo(9.8f); close()
                moveTo(15.3f, 5.2f); lineTo(18.8f, 6f); lineTo(17.4f, 19.6f); lineTo(13.9f, 18.8f); close()
            }
        }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            stroke(2f) {
                circle(10.6f, 10.6f, 6.2f)
                moveTo(15.3f, 15.3f)
                lineTo(20.5f, 20.5f)
            }
        }
    }

    val Account: ImageVector by lazy {
        icon("Account") {
            stroke(1.8f) {
                circle(12f, 8.4f, 3.6f)
                moveTo(4.5f, 20f)
                curveTo(5.5f, 15.6f, 9f, 14f, 12f, 14f)
                curveTo(15f, 14f, 18.5f, 15.6f, 19.5f, 20f)
            }
        }
    }

    val Play: ImageVector by lazy {
        icon("Play") {
            fill {
                moveTo(8f, 4.8f); lineTo(19.2f, 12f); lineTo(8f, 19.2f); close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            fill {
                moveTo(7f, 5f); horizontalLineTo(10f); verticalLineTo(19f); horizontalLineTo(7f); close()
                moveTo(14f, 5f); horizontalLineTo(17f); verticalLineTo(19f); horizontalLineTo(14f); close()
            }
        }
    }

    val Next: ImageVector by lazy {
        icon("Next") {
            fill {
                moveTo(4.5f, 6f); lineTo(12.5f, 12f); lineTo(4.5f, 18f); close()
                moveTo(12.5f, 6f); lineTo(20.5f, 12f); lineTo(12.5f, 18f); close()
            }
        }
    }

    val Previous: ImageVector by lazy {
        icon("Previous") {
            fill {
                moveTo(11.5f, 6f); lineTo(3.5f, 12f); lineTo(11.5f, 18f); close()
                moveTo(19.5f, 6f); lineTo(11.5f, 12f); lineTo(19.5f, 18f); close()
            }
        }
    }

    val Plus: ImageVector by lazy {
        icon("Plus") {
            stroke(2.2f) {
                moveTo(12f, 5f); verticalLineTo(19f)
                moveTo(5f, 12f); horizontalLineTo(19f)
            }
        }
    }

    val Back: ImageVector by lazy {
        icon("Back", autoMirror = true) {
            stroke(2.4f) {
                moveTo(15f, 5f); lineTo(8f, 12f); lineTo(15f, 19f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight", autoMirror = true) {
            stroke(2f) {
                moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f)
            }
        }
    }

    val DragHandle: ImageVector by lazy {
        icon("DragHandle") {
            stroke(1.9f) {
                moveTo(5f, 7.5f); horizontalLineTo(19f)
                moveTo(5f, 12f); horizontalLineTo(19f)
                moveTo(5f, 16.5f); horizontalLineTo(19f)
            }
        }
    }

    val Playlists: ImageVector by lazy {
        icon("Playlists") {
            stroke(1.8f) {
                moveTo(4f, 6f); horizontalLineTo(14f)
                moveTo(4f, 11f); horizontalLineTo(12f)
                moveTo(4f, 16f); horizontalLineTo(10f)
            }
            fill {
                circle(15.2f, 18f, 1.7f)
                moveTo(16.7f, 18f); verticalLineTo(7.6f); lineTo(20.2f, 6.6f)
                verticalLineTo(16.4f); horizontalLineTo(18.6f); verticalLineTo(9.4f); horizontalLineTo(16.7f); close()
            }
        }
    }

    val Artists: ImageVector by lazy {
        icon("Artists") {
            stroke(1.8f) {
                circle(8.6f, 8.6f, 3.2f)
                moveTo(2.8f, 19.2f)
                curveTo(3.4f, 15.8f, 5.7f, 14.2f, 8.6f, 14.2f)
                curveTo(11.5f, 14.2f, 13.8f, 15.8f, 14.4f, 19.2f)
                moveTo(15.6f, 6f)
                curveTo(17.3f, 6.5f, 18f, 7.7f, 18f, 9f)
                curveTo(18f, 10.3f, 17.3f, 11.5f, 15.6f, 12f)
                moveTo(16.8f, 14.4f)
                curveTo(19f, 14.8f, 20.5f, 16.3f, 21f, 19.2f)
            }
        }
    }

    val Albums: ImageVector by lazy {
        icon("Albums") {
            stroke(1.8f) {
                moveTo(7f, 3.5f); horizontalLineTo(20f); verticalLineTo(16f)
                moveTo(4f, 7f); horizontalLineTo(17f); verticalLineTo(20f); horizontalLineTo(4f); close()
            }
        }
    }

    val Songs: ImageVector by lazy {
        icon("Songs") {
            fill { circle(7.4f, 17.6f, 2.6f) }
            stroke(2f) {
                moveTo(9.8f, 17.6f); verticalLineTo(4.8f); lineTo(19.2f, 2.8f); verticalLineTo(15.4f)
            }
            fill { circle(16.6f, 15.4f, 2.6f) }
        }
    }

    val Download: ImageVector by lazy {
        icon("Download") {
            stroke(2f) {
                moveTo(12f, 3.5f); verticalLineTo(15.2f)
                moveTo(7.2f, 10.6f); lineTo(12f, 15.4f); lineTo(16.8f, 10.6f)
                moveTo(4.5f, 19.5f); horizontalLineTo(19.5f)
            }
        }
    }
}
