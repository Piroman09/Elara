package com.piroman.elara.data.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RangedStreamUrlsTest {

    @Test
    fun `rqh flag marks urls that need bounded range requests`() {
        assertTrue(
            RangedStreamUrls.requiresBoundedRanges(
                "https://rr5---sn.googlevideo.com/videoplayback?itag=251&rqh=1&expire=1"
            )
        )
        assertFalse(
            RangedStreamUrls.requiresBoundedRanges(
                "https://rr5---sn.googlevideo.com/videoplayback?itag=251&rqh=0"
            )
        )
        assertFalse(RangedStreamUrls.requiresBoundedRanges("https://example.test/audio.mp3"))
    }

    @Test
    fun `itag is read from the stream query`() {
        assertEquals(
            140,
            RangedStreamUrls.itagOf("https://example.test/videoplayback?c=IOS&itag=140&rqh=1#frag")
        )
        assertNull(RangedStreamUrls.itagOf("https://example.test/audio.mp3"))
    }

    @Test
    fun `content range parser handles closed and open totals`() {
        assertEquals(
            RangedStreamUrls.ContentRange(0L, 262143L, 5073310L),
            RangedStreamUrls.parseContentRange("bytes 0-262143/5073310")
        )
        assertEquals(
            RangedStreamUrls.ContentRange(1048576L, 1310719L, null),
            RangedStreamUrls.parseContentRange("Bytes 1048576-1310719/*")
        )
        assertEquals(262144L, RangedStreamUrls.parseContentRange("bytes 0-262143/5073310")!!.length)
    }

    @Test
    fun `content range parser rejects malformed ranges`() {
        assertNull(RangedStreamUrls.parseContentRange(null))
        assertNull(RangedStreamUrls.parseContentRange("bytes */5073310"))
        assertNull(RangedStreamUrls.parseContentRange("bytes 100-50/5073310"))
        assertNull(RangedStreamUrls.parseContentRange("bytes 0-5073310/5073310"))
        assertNull(RangedStreamUrls.parseContentRange("items 0-10/20"))
    }

    @Test
    fun `header lookup is case insensitive`() {
        val headers = mapOf("content-range" to listOf(" bytes 0-99/100 "))
        assertEquals("bytes 0-99/100", RangedStreamUrls.headerValue(headers, "Content-Range"))
    }
}
