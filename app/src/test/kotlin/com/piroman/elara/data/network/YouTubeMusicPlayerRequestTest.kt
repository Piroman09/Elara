package com.piroman.elara.data.network

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The player request identity is load-bearing: when YouTube stops returning
 * direct URLs for a client, the response still says `playabilityStatus: OK`
 * and still lists formats, but every format has no `url`. The resolver then
 * silently returns null and playback falls back to another source. These tests
 * pin the working VISIONOS client identity, visitor id, and URL extraction.
 */
class YouTubeMusicPlayerRequestTest {

    private fun bodyOf(json: String) = JsonParser.parseString(json).asJsonObject

    @Test
    fun `player request uses the visionos client identity and visitor`() {
        val request = YouTubeMusicApi.playerRequest("Fh7Ood84Ilg", "visitor-123")
        val body = bodyOf(request.body)
        val client = body.getAsJsonObject("context").getAsJsonObject("client")

        assertEquals("VISIONOS", client.get("clientName").asString)
        assertEquals("1.02", client.get("clientVersion").asString)
        assertEquals("visionOS", client.get("osName").asString)
        assertEquals("Apple", client.get("deviceMake").asString)
        assertEquals("RealityDevice17,1", client.get("deviceModel").asString)
        assertEquals("Fh7Ood84Ilg", body.get("videoId").asString)
        assertEquals(
            "HTML5_PREF_WANTS",
            body.getAsJsonObject("playbackContext")
                .getAsJsonObject("contentPlaybackContext")
                .get("html5Preference").asString
        )
        assertEquals("101", request.headers["X-YouTube-Client-Name"])
        assertEquals("1.02", request.headers["X-YouTube-Client-Version"])
        assertEquals("https://www.youtube.com", request.headers["Origin"])
        assertEquals("visitor-123", request.headers["X-Goog-Visitor-Id"])
        assertTrue(request.headers.getValue("User-Agent").contains("Macintosh"))
    }

    @Test
    fun `stream parser returns the highest bitrate audio url`() {
        val response = """
            {
              "playabilityStatus": { "status": "OK" },
              "streamingData": {
                "adaptiveFormats": [
                  { "itag": 137, "mimeType": "video/mp4", "bitrate": 4000000 },
                  { "itag": 140, "mimeType": "audio/mp4", "bitrate": 128000, "url": "https://example.test/audio-128" },
                  { "itag": 251, "mimeType": "audio/webm", "bitrate": 160000, "url": "https://example.test/audio-160" }
                ]
              }
            }
        """.trimIndent()

        assertEquals("https://example.test/audio-160", YouTubeMusicApi.parseStreamUrl(response))
    }

    @Test
    fun `stream parser keeps content length for uncapped validation`() {
        val response = """
            {
              "playabilityStatus": { "status": "OK" },
              "streamingData": {
                "adaptiveFormats": [
                  { "itag": 251, "mimeType": "audio/webm", "bitrate": 160000,
                    "contentLength": "5073310", "url": "https://example.test/audio-160" }
                ]
              }
            }
        """.trimIndent()

        val candidate = YouTubeMusicApi.parseStreamCandidate(response)
        assertEquals("https://example.test/audio-160", candidate?.url)
        assertEquals(251, candidate?.itag)
        assertEquals(5_073_310L, candidate?.contentLength)
    }

    @Test
    fun `stream parser refresh keeps the requested itag`() {
        val response = """
            {
              "playabilityStatus": { "status": "OK" },
              "streamingData": {
                "adaptiveFormats": [
                  { "itag": 140, "mimeType": "audio/mp4", "bitrate": 128000, "url": "https://example.test/audio-128" },
                  { "itag": 251, "mimeType": "audio/webm", "bitrate": 160000, "url": "https://example.test/audio-160" }
                ]
              }
            }
        """.trimIndent()

        assertEquals(
            "https://example.test/audio-128",
            YouTubeMusicApi.parseStreamUrl(response, preferredItag = 140)
        )
    }

    @Test
    fun `stream parser refresh does not swap to a different format`() {
        val response = """
            {
              "playabilityStatus": { "status": "OK" },
              "streamingData": {
                "adaptiveFormats": [
                  { "itag": 251, "mimeType": "audio/webm", "bitrate": 160000, "url": "https://example.test/audio-160" }
                ]
              }
            }
        """.trimIndent()

        assertEquals(
            null,
            YouTubeMusicApi.parseStreamUrl(response, preferredItag = 140)
        )
    }
}
