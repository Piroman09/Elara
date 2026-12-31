package com.piroman.elara.ui.lyriccard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.piroman.elara.R
import com.piroman.elara.data.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.min

/**
 * Draws the 4:5 shareable lyric card onto a software bitmap with Android's
 * Canvas. The same bitmap is shown in the sheet and written for share/save,
 * so what the listener previews is exactly what leaves the app.
 */
internal object LyricCardRenderer {
    const val Width = 1080
    const val Height = 1350
    const val AspectRatio = Width.toFloat() / Height.toFloat()

    private const val Margin = 84f
    private const val ContentWidth = Width - 2 * Margin
    private const val LyricRegionTop = 196f
    private const val LyricRegionBottom = 982f
    private const val QuoteReserve = 104f
    private const val DividerY = 1024f
    private const val FooterTop = 1062f
    private const val FooterTileSize = 172f
    private const val FooterTileRadius = 27f
    private const val FooterTextGap = 34f
    private const val FooterTextGapY = 12f
    private const val ArtworkSampleSize = 720

    private val Ink = 0xFF0A0712.toInt()
    private val Accent = 0xFFB9A7FF.toInt()
    private val AccentBright = 0xFFD8CCFF.toInt()
    private val TextPrimary = 0xFFF8F6FF.toInt()
    private val TextSecondary = 0xD9E7E0F5.toInt()
    private val ArtworkTileBorder = 0x47FFFFFF.toInt()

    private const val QUOTE_GLYPH = "“"

    /**
     * Loads real album artwork (if available) and renders the card on a
     * background thread. Throws only if the bitmap cannot be created; artwork
     * failures fall back to the branded gradient.
     */
    suspend fun render(context: Context, track: Track, lines: List<String>): Bitmap {
        val cleanLines = lines.map { it.trim() }.filter { it.isNotEmpty() }
        require(cleanLines.isNotEmpty()) { "No lyric lines to render" }

        val appContext = context.applicationContext
        val artwork = loadArtwork(appContext, track.albumArt)
        // Do not recycle `artwork`: a BitmapDrawable returned by Coil can alias
        // its memory-cache bitmap, and recycling it would blank covers elsewhere.
        return withContext(Dispatchers.Default) {
            drawCard(appContext, track, cleanLines, artwork)
        }
    }

    private suspend fun loadArtwork(context: Context, url: String): Bitmap? {
        if (url.isBlank()) return null
        return withContext(Dispatchers.IO) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(url)
                    .size(ArtworkSampleSize, ArtworkSampleSize)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                (result as? SuccessResult)?.drawable?.toBitmap()
                    ?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
                null
            }
        }
    }

    private fun drawCard(
        context: Context,
        track: Track,
        lines: List<String>,
        artwork: Bitmap?
    ): Bitmap {
        val typefaces = typefaces(context)
        val bitmap = Bitmap.createBitmap(Width, Height, Bitmap.Config.ARGB_8888)
        return try {
            val canvas = Canvas(bitmap)
            drawBackground(canvas, artwork)
            drawWordmark(canvas, typefaces)

            val lyricText = lines.joinToString("\n")
            val lyricPaint = textPaint(typefaces.bold, 92f, TextPrimary).apply {
                letterSpacing = -0.012f
                setShadowLayer(22f, 0f, 7f, 0x99000000.toInt())
            }
            val lyricLayout = fitLyricLayout(
                text = lyricText,
                paint = lyricPaint,
                width = ContentWidth.toInt(),
                maxHeight = (LyricRegionBottom - LyricRegionTop - QuoteReserve).toInt(),
                sourceLineCount = lines.size
            )
            val regionHeight = LyricRegionBottom - LyricRegionTop
            val contentHeight = QuoteReserve + lyricLayout.height
            val contentTop = LyricRegionTop + ((regionHeight - contentHeight) / 2f).coerceAtLeast(0f)

            val quotePaint = textPaint(typefaces.extrabold, 132f, Accent).apply {
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText(QUOTE_GLYPH, Margin - 10f, contentTop + 92f, quotePaint)

            canvas.save()
            canvas.translate(Margin, contentTop + QuoteReserve)
            lyricLayout.draw(canvas)
            canvas.restore()

            drawFooter(canvas, artwork, track, typefaces)
            bitmap
        } catch (t: Throwable) {
            bitmap.recycle()
            throw t
        }
    }

    private fun drawBackground(canvas: Canvas, artwork: Bitmap?) {
        canvas.drawColor(Ink)

        if (artwork != null) {
            drawBlurredArtwork(canvas, artwork)
        } else {
            val base = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, Width.toFloat(), Height.toFloat(),
                    intArrayOf(0xFF2C1B54.toInt(), 0xFF180F2D.toInt(), 0xFF08060E.toInt()),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, Width.toFloat(), Height.toFloat(), base)

            val lowGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    180f, Height - 180f, 780f,
                    intArrayOf(0x4D6A4FC7, 0x006A4FC7),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, Width.toFloat(), Height.toFloat(), lowGlow)
        }

        val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, Height.toFloat(),
                intArrayOf(0xC20A0712.toInt(), 0xCC0A0712.toInt(), 0xE00A0712.toInt(), 0xF50A0712.toInt()),
                floatArrayOf(0f, 0.45f, 0.75f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, Width.toFloat(), Height.toFloat(), scrim)

        val brandGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                930f, 80f, 720f,
                intArrayOf(0x3D9B87FF, 0x009B87FF),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, Width.toFloat(), Height.toFloat(), brandGlow)
    }

    /**
     * Full-bleed artwork reduced to a 36×45 colour sample and stretched back
     * up with bilinear filtering: a cheap, cross-API soft blur that still
     * carries the cover's real palette.
     */
    private fun drawBlurredArtwork(canvas: Canvas, artwork: Bitmap) {
        val tinyWidth = 36
        val tinyHeight = 45
        val tiny = Bitmap.createBitmap(tinyWidth, tinyHeight, Bitmap.Config.ARGB_8888)
        try {
            val crop = LyricCardRules.centerCrop(artwork.width, artwork.height, tinyWidth, tinyHeight)
            if (crop.width > 0 && crop.height > 0) {
                val src = Rect(crop.left, crop.top, crop.left + crop.width, crop.top + crop.height)
                val dst = Rect(0, 0, tinyWidth, tinyHeight)
                Canvas(tiny).drawBitmap(
                    artwork,
                    src,
                    dst,
                    Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                )
                val upscale = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                canvas.drawBitmap(
                    tiny,
                    null,
                    RectF(0f, 0f, Width.toFloat(), Height.toFloat()),
                    upscale
                )
            }
        } finally {
            tiny.recycle()
        }
    }

    private fun drawWordmark(canvas: Canvas, typefaces: CardTypefaces) {
        val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AccentBright }
        drawSpark(canvas, cx = 102f, cy = 94f, outer = 16f, inner = 4.2f, paint = sparkPaint)

        val wordPaint = textPaint(typefaces.semibold, 30f, TextPrimary).apply {
            letterSpacing = 0.18f
        }
        canvas.drawText("ELARA", 132f, 105f, wordPaint)

        val tagPaint = textPaint(typefaces.semibold, 22f, 0x99FFFFFF.toInt()).apply {
            textAlign = Paint.Align.RIGHT
            letterSpacing = 0.18f
        }
        canvas.drawText("LYRICS", Width - Margin, 104f, tagPaint)
    }

    private fun drawFooter(
        canvas: Canvas,
        artwork: Bitmap?,
        track: Track,
        typefaces: CardTypefaces
    ) {
        val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFFFFF }
        canvas.drawRect(Margin, DividerY, Width - Margin, DividerY + 2f, divider)

        val tileRect = RectF(
            Margin,
            FooterTop,
            Margin + FooterTileSize,
            FooterTop + FooterTileSize
        )
        drawArtworkTile(canvas, artwork, tileRect)

        val textLeft = Margin + FooterTileSize + FooterTextGap
        val textWidth = (Width - Margin - textLeft).toInt()

        val titlePaint = textPaint(typefaces.bold, 42f, TextPrimary).apply {
            letterSpacing = -0.01f
        }
        val artistPaint = textPaint(typefaces.regular, 30f, TextSecondary)

        val titleLayout = buildTextLayout(
            text = LyricCardRules.title(track),
            paint = titlePaint,
            width = textWidth,
            maxLines = 2,
            lineSpacingMultiplier = 1.16f
        )
        val artistLayout = buildTextLayout(
            text = LyricCardRules.artist(track),
            paint = artistPaint,
            width = textWidth,
            maxLines = 1,
            lineSpacingMultiplier = 1.1f
        )

        val totalHeight = titleLayout.height + FooterTextGapY + artistLayout.height
        val top = FooterTop + (FooterTileSize - totalHeight) / 2f

        canvas.save()
        canvas.translate(textLeft, top)
        titleLayout.draw(canvas)
        canvas.translate(0f, titleLayout.height + FooterTextGapY)
        artistLayout.draw(canvas)
        canvas.restore()
    }

    private fun drawArtworkTile(
        canvas: Canvas,
        artwork: Bitmap?,
        rect: RectF
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        if (artwork != null) {
            val crop = LyricCardRules.centerCrop(
                artwork.width,
                artwork.height,
                rect.width().toInt(),
                rect.height().toInt()
            )
            if (crop.width > 0 && crop.height > 0) {
                val shader = BitmapShader(artwork, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                val scaleX = rect.width() / crop.width
                val scaleY = rect.height() / crop.height
                val matrix = Matrix().apply {
                    setScale(scaleX, scaleY)
                    postTranslate(rect.left - crop.left * scaleX, rect.top - crop.top * scaleY)
                }
                shader.setLocalMatrix(matrix)
                fill.shader = shader
                canvas.drawRoundRect(rect, FooterTileRadius, FooterTileRadius, fill)
            } else {
                drawFallbackTile(canvas, rect, fill)
            }
        } else {
            drawFallbackTile(canvas, rect, fill)
        }

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = ArtworkTileBorder
        }
        canvas.drawRoundRect(rect, FooterTileRadius, FooterTileRadius, border)
    }

    private fun drawFallbackTile(canvas: Canvas, rect: RectF, paint: Paint) {
        paint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            intArrayOf(0xFF7C63D9.toInt(), 0xFF352563.toInt(), 0xFF150E2B.toInt()),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, FooterTileRadius, FooterTileRadius, paint)
        paint.shader = null
        paint.color = AccentBright
        drawSpark(
            canvas,
            cx = rect.centerX(),
            cy = rect.centerY(),
            outer = rect.width() * 0.23f,
            inner = rect.width() * 0.06f,
            paint = paint
        )
    }

    private fun fitLyricLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        maxHeight: Int,
        sourceLineCount: Int
    ): StaticLayout {
        val candidates = when (sourceLineCount) {
            1 -> intArrayOf(92, 84, 76, 68, 62, 56, 50, 45, 40)
            2 -> intArrayOf(84, 76, 68, 62, 56, 50, 45, 40, 36)
            else -> intArrayOf(70, 64, 58, 52, 47, 42, 38)
        }
        val visualLineCap = when (sourceLineCount) {
            1 -> 4
            2 -> 5
            else -> 6
        }
        var last: StaticLayout? = null
        for (sizePx in candidates) {
            paint.textSize = sizePx.toFloat()
            val lineHeight = sizePx * 1.14f
            val maxLines = min(maxHeight / lineHeight, visualLineCap.toFloat()).toInt().coerceAtLeast(1)
            val layout = StaticLayout.Builder
                .obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, 1.14f)
                .setIncludePad(false)
                .setMaxLines(maxLines)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()
            last = layout
            val lastLine = layout.lineCount - 1
            val ellipsized = lastLine >= 0 && layout.getEllipsisCount(lastLine) > 0
            if (!ellipsized && layout.height <= maxHeight) return layout
        }
        return last ?: error("Lyric layout candidates were empty")
    }

    private fun buildTextLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        maxLines: Int,
        lineSpacingMultiplier: Float
    ): StaticLayout = StaticLayout.Builder
        .obtain(text, 0, text.length, paint, width)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(0f, lineSpacingMultiplier)
        .setIncludePad(false)
        .setMaxLines(maxLines)
        .setEllipsize(TextUtils.TruncateAt.END)
        .build()

    private fun textPaint(typeface: Typeface, sizePx: Float, color: Int): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.typeface = typeface
            textSize = sizePx
            this.color = color
        }

    private fun drawSpark(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outer: Float,
        inner: Float,
        paint: Paint
    ) {
        val path = Path().apply {
            moveTo(cx, cy - outer)
            quadTo(cx + inner, cy - inner, cx + outer, cy)
            quadTo(cx + inner, cy + inner, cx, cy + outer)
            quadTo(cx - inner, cy + inner, cx - outer, cy)
            quadTo(cx - inner, cy - inner, cx, cy - outer)
            close()
        }
        canvas.drawPath(path, paint)
    }

    private class CardTypefaces(context: Context) {
        val regular = load(context, R.font.inter_regular, Typeface.NORMAL)
        val semibold = load(context, R.font.inter_semibold, Typeface.BOLD)
        val bold = load(context, R.font.inter_bold, Typeface.BOLD)
        val extrabold = load(context, R.font.inter_extrabold, Typeface.BOLD)

        private fun load(context: Context, fontRes: Int, fallbackStyle: Int): Typeface =
            ResourcesCompat.getFont(context, fontRes) ?: Typeface.create(Typeface.DEFAULT, fallbackStyle)
    }

    @Volatile
    private var cachedTypefaces: CardTypefaces? = null

    private fun typefaces(context: Context): CardTypefaces {
        cachedTypefaces?.let { return it }
        synchronized(this) {
            cachedTypefaces?.let { return it }
            return CardTypefaces(context.applicationContext).also { cachedTypefaces = it }
        }
    }
}
