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
 * pin the working IOS client identity and URL extraction.
 */
class YouTubeMusicPlayerRequestTest {

    private fun bodyOf(json: String) = JsonParser.parseString(json).asJsonObject

    @Test
    fun `player request uses the ios client identity`() {
        val request = YouTubeMusicApi.playerRequest("Fh7Ood84Ilg")
        val body = bodyOf(request.body)
        val client = body.getAsJsonObject("context").getAsJsonObject("client")

        assertEquals("IOS", client.get("clientName").asString)
        assertEquals("21.03.3", client.get("clientVersion").asString)
        assertEquals("Fh7Ood84Ilg", body.get("videoId").asString)
        assertEquals("5", request.headers["X-YouTube-Client-Name"])
        assertEquals("21.03.3", request.headers["X-YouTube-Client-Version"])
        assertTrue(request.headers.getValue("User-Agent").startsWith("com.google.ios.youtube/21.03.3"))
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
}
