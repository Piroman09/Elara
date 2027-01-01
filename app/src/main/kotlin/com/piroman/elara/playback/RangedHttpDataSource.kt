package com.piroman.elara.playback

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import com.piroman.elara.data.network.RangedStreamUrls
import java.io.IOException

/**
 * HTTP [DataSource] for YouTube's `rqh=1` stream URLs.
 *
 * ExoPlayer opens progressive media with an unbounded [DataSpec]. Googlevideo
 * answers that with HTTP 403, so this wrapper translates each open into a
 * sequence of bounded `Range` reads and stitches them into one stream. When
 * a chunk gets 403 it first halves the chunk size; if the signed URL has hit
 * its per-URL byte cap, [refreshUrl] supplies a fresh URL for the same itag
 * and the read resumes at the same byte offset.
 *
 * Non-`rqh=1` URLs pass straight through to the delegate factory, keeping
 * JioSaavn, SoundCloud and file playback unchanged.
 */
@UnstableApi
class RangedHttpDataSource(
    private val delegateFactory: DataSource.Factory,
    private val refreshUrl: ((String) -> String?)? = null,
    private val initialChunkBytes: Int = RangedStreamUrls.DEFAULT_CHUNK_BYTES,
    private val minChunkBytes: Int = RangedStreamUrls.MIN_CHUNK_BYTES,
    private val maxRefreshesWithoutProgress: Int = RangedStreamUrls.MAX_REFRESHES_WITHOUT_PROGRESS,
) : BaseDataSource(/* isNetwork= */ true) {

    class Factory(
        private val delegateFactory: DataSource.Factory,
        private val refreshUrl: ((String) -> String?)? = null,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            RangedHttpDataSource(delegateFactory, refreshUrl)
    }

    private val unset = C.LENGTH_UNSET.toLong()

    private var delegate: DataSource? = null
    private var dataSpec: DataSpec? = null
    private var originalUri: Uri? = null
    private var currentUri: Uri? = null
    private var refreshedFromUri: Uri? = null
    private var cachedRefreshedUri: Uri? = null

    private var opened = false
    private var chunked = false
    private var position = 0L
    private var bytesRemaining = C.LENGTH_UNSET.toLong()
    private var totalLength = C.LENGTH_UNSET.toLong()
    private var chunkBytes = RangedStreamUrls.DEFAULT_CHUNK_BYTES
    private var chunkRemaining = 0L
    private var chunkExpectedKnown = false
    private var lastChunkShort = false
    private var currentChunkActive = false
    private var reachedEnd = false
    private var urlServedBytes = false
    private var consecutiveRefreshes = 0
    private var responseHeaders: Map<String, List<String>> = emptyMap()

    override fun open(dataSpec: DataSpec): Long {
        if (opened) close()
        transferInitializing(dataSpec)
        this.dataSpec = dataSpec
        originalUri = dataSpec.uri
        if (refreshedFromUri != dataSpec.uri) {
            refreshedFromUri = dataSpec.uri
            cachedRefreshedUri = null
        }
        currentUri = cachedRefreshedUri ?: dataSpec.uri

        chunked = RangedStreamUrls.requiresBoundedRanges(dataSpec.uri.toString())
        position = dataSpec.position
        bytesRemaining = dataSpec.length
        totalLength = unset
        chunkBytes = initialChunkBytes.coerceAtLeast(minChunkBytes)
        chunkRemaining = 0L
        chunkExpectedKnown = false
        lastChunkShort = false
        currentChunkActive = false
        reachedEnd = false
        urlServedBytes = false
        consecutiveRefreshes = 0
        responseHeaders = emptyMap()

        if (!chunked) {
            val source = delegateFactory.createDataSource()
            delegate = source
            try {
                val length = source.open(dataSpec)
                responseHeaders = source.responseHeaders
                opened = true
                transferStarted(dataSpec)
                return length
            } catch (e: Exception) {
                runCatching { source.close() }
                delegate = null
                throw e
            }
        }

        try {
            if (bytesRemaining == 0L) {
                reachedEnd = true
            } else {
                openNextChunk()
            }
        } catch (e: Exception) {
            closeActiveChunk()
            throw e
        }

        opened = true
        transferStarted(dataSpec)
        return availableLength()
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0

        if (!chunked) {
            val source = delegate ?: throw IOException("Data source is not open")
            val read = source.read(buffer, offset, length)
            if (read > 0) bytesTransferred(read)
            return read
        }

        if (reachedEnd || bytesRemaining == 0L) return -1

        while (true) {
            if (chunkRemaining <= 0L) {
                if (!currentChunkActive) openNextChunk()
                if (!currentChunkActive) return -1
            }

            val finiteRemaining = if (bytesRemaining == unset) Long.MAX_VALUE else bytesRemaining
            val maxRead = minOf(length.toLong(), chunkRemaining, finiteRemaining)
                .coerceAtMost(Int.MAX_VALUE.toLong())
                .toInt()
            if (maxRead <= 0) {
                if (bytesRemaining == 0L) return -1
                closeActiveChunk()
                openNextChunk()
                if (!currentChunkActive) return -1
                continue
            }

            val source = delegate ?: throw IOException("Data source is not open")
            val read = source.read(buffer, offset, maxRead)
            if (read > 0) {
                position += read
                chunkRemaining -= read
                if (bytesRemaining != unset) bytesRemaining -= read
                urlServedBytes = true
                consecutiveRefreshes = 0
                bytesTransferred(read)

                if (chunkRemaining == 0L) {
                    if (lastChunkShort || (totalLength != unset && position >= totalLength)) {
                        reachedEnd = true
                    }
                    closeActiveChunk()
                }
                return read
            }

            if (read == -1) {
                closeActiveChunk()
                if (!chunkExpectedKnown) {
                    reachedEnd = true
                    chunkRemaining = 0L
                    return -1
                }
                throw IOException("Unexpected end of stream at byte $position")
            }
            return read
        }
    }

    override fun getUri(): Uri? {
        if (!opened) return null
        return if (chunked) currentUri else delegate?.uri
    }

    override fun getResponseHeaders(): Map<String, List<String>> =
        if (opened) responseHeaders else emptyMap()

    override fun close() {
        val shouldNotify = opened
        opened = false
        chunkRemaining = 0L
        currentChunkActive = false
        val source = delegate
        delegate = null
        try {
            source?.close()
        } finally {
            if (shouldNotify) transferEnded()
        }
    }

    private fun availableLength(): Long {
        if (totalLength != unset) {
            val remaining = (totalLength - dataSpec!!.position).coerceAtLeast(0L)
            return if (bytesRemaining != unset) minOf(remaining, bytesRemaining) else remaining
        }
        return if (bytesRemaining != unset) bytesRemaining else unset
    }

    private fun openNextChunk() {
        if (reachedEnd) return
        if (bytesRemaining == 0L || (totalLength != unset && position >= totalLength)) {
            reachedEnd = true
            return
        }
        val spec = dataSpec ?: throw IOException("Data source is not open")

        while (true) {
            closeActiveChunk()

            val remainingInStream =
                if (totalLength == unset) Long.MAX_VALUE else (totalLength - position).coerceAtLeast(1L)
            val requestLength = minOf(
                chunkBytes.toLong(),
                remainingInStream,
                if (bytesRemaining == unset) Long.MAX_VALUE else bytesRemaining,
            ).coerceAtLeast(1L)
            val chunkSpec = spec.buildUpon()
                .setUri(currentUri ?: spec.uri)
                .setPosition(position)
                .setLength(requestLength)
                .build()
            val source = delegateFactory.createDataSource()
            delegate = source
            try {
                source.open(chunkSpec)
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                runCatching { source.close() }
                delegate = null
                if (e.responseCode != 403 || !recoverFromForbidden()) throw e
                continue
            } catch (e: Exception) {
                runCatching { source.close() }
                delegate = null
                throw e
            }

            if ((source as? HttpDataSource)?.responseCode == 416) {
                closeActiveChunk()
                reachedEnd = true
                return
            }

            val headers = source.responseHeaders
            responseHeaders = headers
            val contentRange = RangedStreamUrls.parseContentRange(
                RangedStreamUrls.headerValue(headers, "Content-Range")
            )
            if (contentRange != null) {
                if (contentRange.start != position) {
                    closeActiveChunk()
                    throw IOException(
                        "Unexpected Content-Range start ${contentRange.start}, expected $position"
                    )
                }
                val total = contentRange.total
                if (total != null) {
                    if (totalLength != unset && totalLength != total) {
                        closeActiveChunk()
                        throw IOException(
                            "Stream length changed after refresh ($totalLength -> $total)"
                        )
                    }
                    totalLength = total
                }
                chunkRemaining = minOf(contentRange.length, requestLength)
                lastChunkShort = contentRange.length < requestLength
                chunkExpectedKnown = true
            } else {
                chunkRemaining = requestLength
                lastChunkShort = false
                chunkExpectedKnown = false
            }

            currentChunkActive = true
            if (originalUri != null && currentUri != null && currentUri != originalUri) {
                refreshedFromUri = originalUri
                cachedRefreshedUri = currentUri
            }
            return
        }
    }

    private fun recoverFromForbidden(): Boolean {
        if (!urlServedBytes && chunkBytes > minChunkBytes) {
            chunkBytes = maxOf(minChunkBytes, chunkBytes / 2)
            return true
        }
        return refreshCurrentUrl()
    }

    private fun refreshCurrentUrl(): Boolean {
        val refresher = refreshUrl ?: return false
        if (consecutiveRefreshes >= maxRefreshesWithoutProgress) return false
        val failed = currentUri ?: return false
        val replacement = runCatching { refresher(failed.toString()) }.getOrNull()
        if (replacement.isNullOrBlank() || replacement == failed.toString()) return false
        currentUri = Uri.parse(replacement)
        urlServedBytes = false
        consecutiveRefreshes++
        return true
    }

    private fun closeActiveChunk() {
        val source = delegate
        delegate = null
        currentChunkActive = false
        if (source != null) runCatching { source.close() }
    }
}
