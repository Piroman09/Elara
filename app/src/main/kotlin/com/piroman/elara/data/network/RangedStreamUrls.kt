package com.piroman.elara.data.network

/**
 * Rules for YouTube's `rqh=1` media URLs.
 *
 * Since August 2026 googlevideo rejects requests whose `Range` header is
 * missing or open-ended (`bytes=0-`) with HTTP 403, even though URL
 * extraction still looks healthy. A bounded range answers 206, but the
 * server also rejects oversized ranges and some individual signed URLs stop
 * serving after a per-URL byte cap. Callers therefore fetch bounded chunks
 * and refresh the signed URL from the same byte offset when one runs out.
 */
object RangedStreamUrls {

    /**
     * Comfortably below the server's per-range cap (measured at 1 MiB when
     * `rqh=1` enforcement appeared) while keeping request count low for a
     * typical 3-5 minute track.
     */
    const val DEFAULT_CHUNK_BYTES = 512 * 1024
    const val MIN_CHUNK_BYTES = 64 * 1024
    const val MAX_REFRESHES_WITHOUT_PROGRESS = 4

    /** Inclusive `Content-Range: bytes start-end/total` (total may be unknown). */
    data class ContentRange(
        val start: Long,
        val endInclusive: Long,
        val total: Long?,
    ) {
        val length: Long get() = endInclusive - start + 1L
    }

    fun requiresBoundedRanges(url: String): Boolean =
        queryParameter(url, "rqh") == "1"

    fun itagOf(url: String): Int? =
        queryParameter(url, "itag")?.toIntOrNull()

    fun parseContentRange(header: String?): ContentRange? {
        val match = CONTENT_RANGE.matchEntire(header?.trim() ?: return null) ?: return null
        val start = match.groupValues[1].toLongOrNull() ?: return null
        val end = match.groupValues[2].toLongOrNull() ?: return null
        if (start < 0L || end < start) return null
        val totalText = match.groupValues[3]
        val total = if (totalText == "*") null else totalText.toLongOrNull() ?: return null
        if (total != null && end >= total) return null
        return ContentRange(start, end, total)
    }

    fun headerValue(headers: Map<String, List<String>>, name: String): String? {
        for ((key, values) in headers) {
            if (!key.equals(name, ignoreCase = true)) continue
            return values.firstOrNull { it.isNotBlank() }?.trim()
        }
        return null
    }

    internal fun queryParameter(url: String, name: String): String? {
        val query = url.substringAfter('?', "").substringBefore('#')
        if (query.isEmpty()) return null
        for (part in query.split('&')) {
            val separator = part.indexOf('=')
            val key = if (separator >= 0) part.substring(0, separator) else part
            if (key != name) continue
            return if (separator >= 0) part.substring(separator + 1) else ""
        }
        return null
    }

    private val CONTENT_RANGE =
        Regex("""^bytes\s+(\d+)-(\d+)/(\d+|\*)$""", RegexOption.IGNORE_CASE)
}
