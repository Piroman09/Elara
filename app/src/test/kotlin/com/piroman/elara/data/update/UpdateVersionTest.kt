package com.piroman.elara.data.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {

    @Test
    fun `newer major minor and patch versions compare numerically`() {
        assertTrue(isNewerVersion("1.19.1", "1.19.0"))
        assertTrue(isNewerVersion("1.20.0", "1.19.0"))
        assertTrue(isNewerVersion("2.0.0", "1.99.99"))
        assertTrue(isNewerVersion("1.10.0", "1.9.9"))
        assertTrue(isNewerVersion("v1.20.0", "1.19.0"))
        assertTrue(isNewerVersion("V2.0", "1.9.9"))
    }

    @Test
    fun `equal and older versions are not newer`() {
        assertFalse(isNewerVersion("1.20.0", "1.20.0"))
        assertFalse(isNewerVersion("v1.17.6", "1.19.0"))
        assertFalse(isNewerVersion("1.19.0", "1.20.0"))
        assertFalse(isNewerVersion("1.2", "1.10.0"))
    }

    @Test
    fun `missing components count as zero`() {
        assertFalse(isNewerVersion("1.20", "1.20.0"))
        assertFalse(isNewerVersion("1", "1.0.0"))
        assertTrue(isNewerVersion("1.20.0.1", "1.20"))
    }

    @Test
    fun `non numeric or empty versions are never newer`() {
        assertFalse(isNewerVersion("", "1.19.0"))
        assertFalse(isNewerVersion("1.x.0", "1.19.0"))
        assertFalse(isNewerVersion("1..0", "1.19.0"))
        assertFalse(isNewerVersion("1.20.0-beta", "1.19.0"))
        assertFalse(isNewerVersion("1.20.0", ""))
        assertFalse(isNewerVersion("v", "1.19.0"))
    }
}
