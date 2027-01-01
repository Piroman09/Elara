package com.piroman.elara.data.network

import android.util.Log
import com.piroman.elara.data.model.MusicSource
import com.piroman.elara.data.model.Track
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/*
 * YouTube Music source for ELARA, speaking YouTube's InnerTube API directly.
 *
 * Protocol reference: Echo Music (github.com/EchoMusicApp/Echo-Music),
 * innertube module, GPL-3.0. This is an INDEPENDENT implementation written for
 * ELARA against the publicly observable InnerTube protocol — no Echo source
 * code is copied. Client identity values (client names / versions / user
 * agents) reflect publicly documented InnerTube behavior:
 *   - Search:        WEB_REMIX (no auth, no PoToken required)
 *   - Stream resolve: VISIONOS 1.02 on www.youtube.com with a visitor id from
 *                     the YouTube homepage (no auth, no PoToken). Verified
 *                     live 2027-01-01: VISIONOS returns direct audio URLs for
 *                     both muxed-less and standard music tracks, and unlike
 *                     IOS client URLs, VISIONOS URLs associated with a healthy
 *                     visitor serve the complete file when read in bounded
 *                     chunks. Some visitors receive "capped" URLs that start
 *                     returning 403 after ~1 MiB; the resolver probes the last
 *                     byte of the format and rotates the visitor until it gets
 *                     an uncapped URL. `rqh=1` on these URLs still requires
 *                     bounded Range requests (see [RangedStreamUrls]).
 *
 * Stream URLs are time-limited by YouTube; they are resolved at play time and
 * never persisted.
 */
object YouTubeMusicApi {

    private const val TAG = "YouTubeMusic"
    private const val API = "https://music.youtube.com/youtubei/v1/"
    private const val YT_API = "https://www.youtube.com/youtubei/v1/"

    private const val WEB_REMIX_VERSION = "1.20260213.01.00"
    // VISIONOS is YouTube's Vision Pro web client (client name 101). It is
    // one of the few clients that still returns direct stream URLs without a
    // PoToken or login, and with a healthy visitor id its URLs are uncapped.
    private const val VISIONOS_VERSION = "1.02"
    private const val VISIONOS_HOME = "https://www.youtube.com/"
    private const val UA_WEB =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    private const val UA_VISIONOS =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 " +
            "(KHTML, like Gecko) Version/26.0 Safari/605.1.15"

    private const val MAX_VISITOR_ATTEMPTS = 5

    private val VISITOR_DATA = Regex("\"visitorData\":\"([^\"]+)\"")
    private val VISITOR_DATA_UPPER = Regex("\"VISITOR_DATA\":\"([^\"]+)\"")

    /**
     * Visitor ids are session-like identifiers handed out in the YouTube
     * homepage HTML. They matter beyond analytics here: YouTube associates a
     * capped/uncapped range quota with the visitor, so when a resolved URL is
     * capped we discard the cached visitor and fetch a fresh one.
     */
    private val visitorLock = Any()
    private var cachedVisitor: String? = null
    private var cachedVisitorValidated = false

    /**
     * WEB_REMIX search filter selecting the **Songs** tab.
     *
     * Unfiltered, a search interleaves songs, music videos, albums and artists,
     * and the video rows carry the upload's packaging instead of a song name
     * ("Full Video: Yaalalo Yaalalo | Irumudi | Ravi Teja | GV Prakash | …").
     * That is tolerable inside the search screen, where the user typed something
     * and expects a mixed list, but it is not tolerable as a Home row title.
     *
     * Measured live 2026-09-21: with this filter the same query returned 30 rows,
     * **all** carrying a `videoId` and a clean `Artist • Album • Duration`
     * subtitle. Without it the same query returned rows with no `videoId` at all
     * (artists), which [parseListItem] silently drops.
     */
    private const val FILTER_SONGS = "EgWKAQIIAWoKEAkQBRAKEAMQBA=="

    private val json = "application/json; charset=utf-8".toMediaType()

    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    /**
     * Search YouTube Music; returns ELARA tracks tagged [MusicSource.YOUTUBE_MUSIC].
     *
     * [songsOnly] adds the Songs-tab filter (see [FILTER_SONGS]). Home's rows pass
     * it; the search screen does not, because there a mixed list is the point.
     */
    suspend fun search(query: String, limit: Int = 15, songsOnly: Boolean = false): List<Track> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = post(
                    url = API + "search?prettyPrint=false",
                    body = searchBody(query, songsOnly),
                    headers = mapOf(
                        "User-Agent" to UA_WEB,
                        "X-YouTube-Client-Name" to "67",
                        "X-YouTube-Client-Version" to WEB_REMIX_VERSION
                    )
                ) ?: return@runCatching emptyList()

                parseSearchResults(root)
                    .distinctBy { it.id }
                    .take(limit)
            }.getOrElse {
                Log.e(TAG, "search failed: ${it.message}")
                emptyList()
            }
        }

    /**
     * The `search` request body.
     *
     * `internal` so the filter is unit-testable: a dropped `params` key does not
     * error, it quietly changes the *shape* of the results — video rows, artists
     * with no `videoId`, and upload packaging in place of song titles. That
     * failure is invisible in a running app and obvious in a test.
     */
    internal fun searchBody(query: String, songsOnly: Boolean): String {
        val params = if (songsOnly) ",\"params\":" + jStr(FILTER_SONGS) else ""
        return """
            {"context":{"client":{"clientName":"WEB_REMIX",
              "clientVersion":"$WEB_REMIX_VERSION","hl":"en","gl":"IN"}},"query":${jStr(query)}$params}
        """.trimIndent()
    }

    /**
     * Resolve a directly playable URL for a YouTube video. Prefers the highest
     * bitrate muxed (audio+video) format with a direct URL; falls back to the
     * highest bitrate adaptive audio format. Returns null when YouTube gates
     * playback (bot checks, paid/private videos, network errors).
     *
     * Pass [preferredItag] when refreshing a URL mid-stream: the replacement
     * must describe the exact same encoded file, so a missing itag returns
     * null instead of silently switching formats. [forceNewVisitor] discards
     * the cached visitor id and rotates to a fresh one, which is how a URL
     * that hit YouTube's per-visitor range cap is replaced.
     */
    suspend fun resolveStreamUrl(
        videoId: String,
        preferredItag: Int? = null,
        forceNewVisitor: Boolean = false,
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            var rotateVisitor = forceNewVisitor
            var attempts = 0
            var lastStatus: String? = null
            while (attempts < MAX_VISITOR_ATTEMPTS) {
                attempts++
                val visitor = acquireVisitor(rotateVisitor)
                if (visitor == null) {
                    if (attempts >= 2) return@runCatching null
                    rotateVisitor = true
                    continue
                }

                val request = playerRequest(videoId, visitor.value)
                val root = post(
                    url = YT_API + "player?prettyPrint=false",
                    body = request.body,
                    headers = request.headers
                ) ?: return@runCatching null

                lastStatus = playabilityStatus(root)
                val candidate = parseStreamCandidate(root, preferredItag)
                if (candidate == null) {
                    Log.e(TAG, "no playable stream URL for $videoId (itag=$preferredItag status=$lastStatus)")
                    val retryable = lastStatus != "UNPLAYABLE" &&
                        (preferredItag == null || lastStatus != "OK")
                    if (attempts < 2 && retryable) {
                        rotateVisitor = true
                        continue
                    }
                    return@runCatching null
                }

                if (visitor.validated || validateCandidate(candidate)) {
                    markVisitorValidated(visitor.value)
                    return@runCatching candidate.url
                }

                Log.w(
                    TAG,
                    "visitor URL capped for $videoId (itag=${candidate.itag} " +
                        "len=${candidate.contentLength}); rotating"
                )
                rotateVisitor = true
            }
            Log.e(TAG, "resolveStreamUrl gave up after $attempts attempts (status=$lastStatus)")
            null
        }.getOrElse {
            Log.e(TAG, "resolveStreamUrl failed: ${it.message}")
            null
        }
    }

    internal data class PlayerRequest(val body: String, val headers: Map<String, String>)

    /**
     * Player request using the VISIONOS client identity and a visitor id.
     * `internal` so a unit test pins the client that currently returns direct
     * stream URLs: YouTube can retire a client's URLs without changing its
     * `OK` playability status.
     */
    internal fun playerRequest(videoId: String, visitorData: String): PlayerRequest {
        val body = """
            {"context":{"client":{"clientName":"VISIONOS",
              "clientVersion":"$VISIONOS_VERSION","hl":"en",
              "osName":"visionOS","osVersion":"26.5.23O471",
              "deviceMake":"Apple","deviceModel":"RealityDevice17,1",
              "userAgent":${jStr(UA_VISIONOS)}}},
             "videoId":${jStr(videoId)},"contentCheckOk":true,"racyCheckOk":true,
             "playbackContext":{"contentPlaybackContext":{"html5Preference":"HTML5_PREF_WANTS"}}}
        """.trimIndent()
        return PlayerRequest(
            body = body,
            headers = mapOf(
                "User-Agent" to UA_VISIONOS,
                "X-YouTube-Client-Name" to "101",
                "X-YouTube-Client-Version" to VISIONOS_VERSION,
                "Origin" to "https://www.youtube.com",
                "X-Goog-Visitor-Id" to visitorData
            )
        )
    }

    internal data class StreamCandidate(
        val bitrate: Int,
        val itag: Int?,
        val url: String,
        val contentLength: Long?,
    )

    private data class Visitor(
        val value: String,
        val validated: Boolean,
    )

    /**
     * Returns the cached visitor, fetching one if missing/forced. A visitor's
     * capped/uncapped status is sticky for that visitor id, so rotating means
     * fetching a brand-new id rather than reusing this one.
     */
    private fun acquireVisitor(forceNew: Boolean): Visitor? {
        synchronized(visitorLock) {
            if (forceNew || cachedVisitor == null) {
                val fresh = fetchVisitorData()
                if (fresh != null) {
                    cachedVisitor = fresh
                    cachedVisitorValidated = false
                }
            }
            val current = cachedVisitor ?: return null
            return Visitor(current, cachedVisitorValidated)
        }
    }

    private fun markVisitorValidated(visitor: String) {
        synchronized(visitorLock) {
            if (cachedVisitor == visitor) cachedVisitorValidated = true
        }
    }

    private fun fetchVisitorData(): String? {
        val request = Request.Builder()
            .url(VISIONOS_HOME)
            .header("User-Agent", UA_VISIONOS)
            .header("Accept-Language", "en-US,en;q=0.9")
            .get()
            .build()
        return runCatching {
            http.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.e(TAG, "visitor page HTTP ${resp.code}")
                    return@use null
                }
                val html = resp.body?.string() ?: return@use null
                VISITOR_DATA.find(html)?.groupValues?.getOrNull(1)
                    ?: VISITOR_DATA_UPPER.find(html)?.groupValues?.getOrNull(1)
            }
        }.getOrElse {
            Log.e(TAG, "visitor fetch failed: ${it.message}")
            null
        }
    }

    /**
     * A capped visitor's URL serves the beginning of the file and then 403s.
     * Requesting the final byte of the known content length is the cheapest
     * reliable way to tell an uncapped URL from a capped one before playback
     * starts. The 1-byte range is mandatory anyway for `rqh=1` URLs.
     */
    private fun validateCandidate(candidate: StreamCandidate): Boolean {
        val total = candidate.contentLength ?: return true
        if (total <= 0L) return true
        val position = total - 1L
        val request = Request.Builder()
            .url(candidate.url)
            .header("Range", "bytes=$position-$position")
            .header("User-Agent", UA_VISIONOS)
            .get()
            .build()
        return runCatching {
            http.newCall(request).execute().use { resp ->
                if (resp.code != 206) {
                    false
                } else {
                    val range = RangedStreamUrls.parseContentRange(resp.header("Content-Range"))
                    range?.start == position && range.length == 1L
                }
            }
        }.getOrElse {
            Log.e(TAG, "stream validation probe failed: ${it.message}")
            false
        }
    }

    private fun playabilityStatus(root: String): String? = runCatching {
        JsonParser.parseString(root).asJsonObject
            .get("playabilityStatus")
            ?.takeIf { it.isJsonObject }?.asJsonObject
            ?.get("status")?.takeIf { !it.isJsonNull }?.asString
    }.getOrNull()

    /**
     * Returns the best direct stream candidate, or null when YouTube omitted
     * every URL / playability was not OK. With [preferredItag] only that exact
     * format is accepted, so a mid-stream URL refresh cannot swap
     * codecs/containers beneath ExoPlayer.
     */
    internal fun parseStreamCandidate(root: String, preferredItag: Int? = null): StreamCandidate? {
        val rootObj = JsonParser.parseString(root).asJsonObject
        val status = rootObj.get("playabilityStatus")
            ?.takeIf { it.isJsonObject }?.asJsonObject
            ?.get("status")?.takeIf { !it.isJsonNull }?.asString
        if (status != "OK") return null

        val streamingData = rootObj.get("streamingData")
            ?.takeIf { it.isJsonObject }?.asJsonObject
            ?: return null

        val muxed = mutableListOf<StreamCandidate>()
        val audio = mutableListOf<StreamCandidate>()

        fun candidate(f: JsonObject, url: String): StreamCandidate = StreamCandidate(
            bitrate = f.get("bitrate")?.takeIf { !it.isJsonNull }?.asInt ?: 0,
            itag = f.get("itag")?.takeIf { !it.isJsonNull }?.asInt,
            url = url,
            contentLength = runCatching {
                f.get("contentLength")?.takeIf { !it.isJsonNull }?.asString?.toLongOrNull()
            }.getOrNull()
        )

        streamingData.get("formats")?.takeIf { it.isJsonArray }?.asJsonArray?.forEach { el ->
            val f = el.asJsonObject
            val url = f.get("url")?.takeIf { !it.isJsonNull }?.asString
            if (url != null) muxed += candidate(f, url)
        }
        streamingData.get("adaptiveFormats")?.takeIf { it.isJsonArray }?.asJsonArray?.forEach { el ->
            val f = el.asJsonObject
            val url = f.get("url")?.takeIf { !it.isJsonNull }?.asString
            val mime = f.get("mimeType")?.asString ?: ""
            if (url != null && mime.startsWith("audio/")) {
                audio += candidate(f, url)
            }
        }

        if (preferredItag != null) {
            return (muxed + audio).firstOrNull { it.itag == preferredItag }
        }
        return (muxed.ifEmpty { audio }).maxByOrNull { it.bitrate }
    }

    /** Returns only the URL portion of [parseStreamCandidate]. */
    internal fun parseStreamUrl(root: String, preferredItag: Int? = null): String? =
        parseStreamCandidate(root, preferredItag)?.url

    // ── Search parsing ───────────────────────────────────────────────────

    private fun parseSearchResults(root: String): List<Track> {
        val out = mutableListOf<Track>()
        val jsonRoot = JsonParser.parseString(root)

        fun walk(node: com.google.gson.JsonElement?) {
            if (node == null || node.isJsonNull) return
            if (node.isJsonObject) {
                val obj = node.asJsonObject
                if (obj.has("musicResponsiveListItemRenderer")) {
                    parseListItem(obj.getAsJsonObject("musicResponsiveListItemRenderer"))
                        ?.let { out += it }
                }
                obj.entrySet().forEach { walk(it.value) }
            } else if (node.isJsonArray) {
                node.asJsonArray.forEach { walk(it) }
            }
        }
        walk(jsonRoot)
        return out
    }

    /**
     * Parses one `musicResponsiveListItemRenderer` row. `internal` (rather than
     * private) so the artwork path can be unit-tested against a captured
     * response without touching the network.
     */
    internal fun parseListItem(item: JsonObject): Track? {
        val videoId = item.getAsJsonObject("playlistItemData")
            ?.get("videoId")?.takeIf { !it.isJsonNull }?.asString
            ?: return null

        val flex = item.getAsJsonArray("flexColumns") ?: return null
        if (flex.size() < 2) return null

        fun flexText(index: Int): String = runCatching {
            flex.get(index).asJsonObject
                .getAsJsonObject("musicResponsiveListItemFlexColumnRenderer")
                .getAsJsonObject("text")
                .getAsJsonArray("runs")
                .joinToString("") { it.asJsonObject.get("text")?.asString ?: "" }
        }.getOrDefault("")

        val title = flexText(0).trim()
        if (title.isEmpty()) return null

        // Subtitle shapes: "Artist • Album • 3:47" (songs) or
        // "Channel • 117M views • 3:47" (videos). Top-result rows prefix a
        // type label ("Video" / "Song"), which we skip.
        val typeLabels = setOf("video", "song", "single", "ep", "album")
        val subtitleParts = flexText(1).split("•").map { it.trim() }
            .filter { it.isNotEmpty() && it.lowercase() !in typeLabels }
        val durationRegex = Regex("\\d+:\\d{2}")
        val durationText = subtitleParts.lastOrNull { durationRegex.matches(it) }
            ?: fixedColumnText(item)?.trim()?.takeIf { durationRegex.matches(it) }
        val durationSec = durationText?.split(":")
            ?.takeIf { it.size == 2 }
            ?.let { (it[0].toIntOrNull() ?: 0) * 60 + (it[1].toIntOrNull() ?: 0) }
            ?: 0

        // Whatever is left once the duration and view counts are dropped is the
        // real metadata: artist first, album second. Song rows that omit the
        // artist entirely ("Song • 5:52") leave nothing behind, and without this
        // split the timestamp itself became the artist name.
        val metadata = subtitleParts.filterNot {
            durationRegex.matches(it) || it.endsWith("views")
        }
        val artist = metadata.firstOrNull() ?: "Unknown Artist"
        val album = metadata.getOrNull(1)

        val art = artworkFor(item, videoId)

        return Track(
            id = videoId,
            videoId = videoId,
            title = title,
            artist = artist,
            album = album ?: "YouTube Music",
            albumArt = art,
            audioUrl = "", // resolved at play time via [resolveStreamUrl]
            duration = durationSec,
            source = MusicSource.YOUTUBE_MUSIC
        )
    }

    /** Song-shelf rows carry the duration in a fixed column rather than the subtitle. */
    private fun fixedColumnText(item: JsonObject): String? = runCatching {
        item.getAsJsonArray("fixedColumns")
            ?.firstOrNull()?.asJsonObject
            ?.getAsJsonObject("musicResponsiveListItemFixedColumnRenderer")
            ?.getAsJsonObject("text")
            ?.getAsJsonArray("runs")
            ?.joinToString("") { it.asJsonObject.get("text")?.asString ?: "" }
    }.getOrNull()

    // ── Artwork ──────────────────────────────────────────────────────────

    /** `=w60-h60-l90-rj` sizing suffix YouTube appends to its CDN artwork. */
    private val thumbnailSizeSuffix = Regex("=w\\d+-h\\d+")

    /**
     * Cover art for a search row.
     *
     * The renderer nests the image two levels down —
     * `thumbnail.musicThumbnailRenderer.thumbnail.thumbnails[]` — so the
     * plausible-looking `thumbnail.thumbnails[]` silently resolves to nothing
     * for every YouTube Music result and left the whole app with blank covers.
     * The URLs also carry a `=w60-h60` sizing suffix, which is a 60px list-row
     * thumbnail rather than something worth showing full-screen, so ask the CDN
     * for a bigger one.
     */
    internal fun artworkFor(item: JsonObject, videoId: String): String {
        val best = runCatching {
            item.getAsJsonObject("thumbnail")
                ?.getAsJsonObject("musicThumbnailRenderer")
                ?.getAsJsonObject("thumbnail")
                ?.getAsJsonArray("thumbnails")
                ?.mapNotNull { el ->
                    val obj = el.asJsonObject
                    val url = obj.get("url")?.takeIf { !it.isJsonNull }?.asString
                    if (url.isNullOrBlank()) null else (obj.get("width")?.asInt ?: 0) to url
                }
                ?.maxByOrNull { it.first }
                ?.second
        }.getOrNull()

        best?.let { return upscaleArtwork(it) }

        // Last resort: the video's own still, which exists for any videoId that
        // YouTube Music can hand back.
        return "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
    }

    /**
     * Rewrites the CDN sizing suffix so the image is large enough for the
     * full-screen player. Anything without a recognisable suffix (and any
     * protocol-relative URL) is returned usable but otherwise untouched.
     */
    internal fun upscaleArtwork(url: String): String {
        val absolute = if (url.startsWith("//")) "https:$url" else url
        return if (thumbnailSizeSuffix.containsMatchIn(absolute)) {
            thumbnailSizeSuffix.replaceFirst(absolute, "=w544-h544")
        } else {
            absolute
        }
    }

    // ── HTTP ─────────────────────────────────────────────────────────────

    private fun post(url: String, body: String, headers: Map<String, String>): String? {
        val builder = Request.Builder().url(url).post(body.toRequestBody(json))
        headers.forEach { (k, v) -> builder.header(k, v) }
        http.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.e(TAG, "HTTP ${resp.code} for ${url.substringBefore('?')}")
                return null
            }
            return resp.body?.string()
        }
    }

    private fun jStr(value: String): String {
        val escaped = value.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t")
        return "\"$escaped\""
    }
}
