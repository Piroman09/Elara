package com.piroman.elara.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.Log
import android.util.LruCache
import coil.imageLoader
import coil.request.ImageRequest
import com.piroman.elara.playback.PlaybackManager
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Single owner of home-screen widget refreshes.
 *
 * State changes arrive from [PlaybackManager] through [requestUpdate]; requests
 * are conflated and debounced briefly so a track change (currentTrack + isPlaying
 * emissions) produces one render rather than a burst. Artwork is loaded with the
 * app's Coil loader off the main thread and re-applied only if the same track is
 * still current when it arrives.
 */
object NowPlayingWidgetUpdater {

    private const val TAG = "NowPlayingWidget"
    private const val ARTWORK_SIZE_PX = 256
    private const val COALESCE_MS = 50L

    private val appContext = AtomicReference<Context?>(null)
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private val artworkCache = LruCache<String, Bitmap>(8)

    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val artScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var artworkJob: Job? = null
    private var artworkJobUrl: String? = null

    init {
        mainScope.launch {
            for (ignored in requests) {
                val context = appContext.get() ?: continue
                delay(COALESCE_MS)
                runCatching { refresh(context) }
                    .onFailure { Log.w(TAG, "Widget refresh failed: ${it.message}") }
            }
        }
    }

    fun requestUpdate(context: Context) {
        appContext.set(context.applicationContext)
        requests.trySend(Unit)
    }

    private fun refresh(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val wideIds = manager.getAppWidgetIds(
            ComponentName(context, NowPlayingWidgetProvider::class.java)
        )
        val compactIds = manager.getAppWidgetIds(
            ComponentName(context, CompactNowPlayingWidgetProvider::class.java)
        )
        if (wideIds.isEmpty() && compactIds.isEmpty()) return

        val playback = PlaybackManager.getInstance(context)
        val state = NowPlayingWidgetState.from(
            track = playback.currentTrack.value,
            isPlaying = playback.isPlaying.value
        )
        val cachedArt = state.artworkUrl?.let { artworkCache.get(it) }
        push(context, manager, wideIds, compactIds, state, cachedArt)

        val url = state.artworkUrl
        if (url != null && cachedArt == null) {
            // A play/pause toggle while the same artwork is already loading
            // must not cancel and restart the request.
            if (artworkJob?.isActive != true || artworkJobUrl != url) {
                artworkJob?.cancel()
                artworkJobUrl = url
                artworkJob = artScope.launch {
                    val bitmap = loadArtwork(context, url) ?: return@launch
                    artworkCache.put(url, bitmap)
                    withContext(Dispatchers.Main.immediate) {
                        val latestPlayback = PlaybackManager.getInstance(context)
                        val latestState = NowPlayingWidgetState.from(
                            latestPlayback.currentTrack.value,
                            latestPlayback.isPlaying.value
                        )
                        if (latestState.artworkUrl == url) {
                            val widgetManager = AppWidgetManager.getInstance(context)
                            val latestWide = widgetManager.getAppWidgetIds(
                                ComponentName(context, NowPlayingWidgetProvider::class.java)
                            )
                            val latestCompact = widgetManager.getAppWidgetIds(
                                ComponentName(context, CompactNowPlayingWidgetProvider::class.java)
                            )
                            push(
                                context,
                                widgetManager,
                                latestWide,
                                latestCompact,
                                latestState,
                                bitmap
                            )
                        }
                    }
                }
            }
        } else {
            artworkJob?.cancel()
            artworkJob = null
            artworkJobUrl = null
        }
    }

    private fun push(
        context: Context,
        manager: AppWidgetManager,
        wideIds: IntArray,
        compactIds: IntArray,
        state: NowPlayingWidgetState,
        artwork: Bitmap?
    ) {
        if (wideIds.isNotEmpty()) {
            val wideViews = NowPlayingWidgetRenderer.wide(context, state, artwork)
            wideIds.forEach { id -> manager.updateAppWidget(id, wideViews) }
        }
        if (compactIds.isNotEmpty()) {
            val compactViews = NowPlayingWidgetRenderer.compact(context, state, artwork)
            compactIds.forEach { id -> manager.updateAppWidget(id, compactViews) }
        }
    }

    private suspend fun loadArtwork(context: Context, url: String): Bitmap? =
        runCatching {
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .size(ARTWORK_SIZE_PX)
                .build()
            val bitmap = (context.imageLoader.execute(request).drawable
                as? android.graphics.drawable.BitmapDrawable)?.bitmap
            bitmap?.let(::roundArtwork)
        }.onFailure {
            Log.d(TAG, "Artwork load failed for $url: ${it.message}")
        }.getOrNull()

    /**
     * Crops to a square and rounds the corners into the bitmap itself.
     *
     * The widget is supported down to Android 8, where the XML
     * `clipToOutline` attribute is unavailable (it is API 31+), so a square
     * bitmap would poke out of the rounded card/art frame.
     */
    private fun roundArtwork(source: Bitmap): Bitmap {
        val side = minOf(source.width, source.height)
        if (side <= 0) return source
        val left = (source.width - side) / 2
        val top = (source.height - side) / 2
        val srcRect = RectF(
            left.toFloat(),
            top.toFloat(),
            (left + side).toFloat(),
            (top + side).toFloat()
        )
        val dstRect = RectF(0f, 0f, side.toFloat(), side.toFloat())
        val shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply {
                setRectToRect(srcRect, dstRect, Matrix.ScaleToFit.FILL)
            })
        }
        val output = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader }
        val radius = side * 0.22f
        Canvas(output).drawRoundRect(dstRect, radius, radius, paint)
        return output
    }
}
