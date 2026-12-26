package com.piroman.elara.data.update

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.nio.file.Files

class UpdateHashingTest {

    @Test
    fun `hashes known SHA-256 vectors`() {
        val dir = Files.createTempDirectory("update-hash").toFile()
        try {
            val empty = File(dir, "empty").apply { writeBytes(ByteArray(0)) }
            assertEquals(
                "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                sha256Hex(empty)
            )
            val abc = File(dir, "abc").apply { writeBytes("abc".toByteArray(Charsets.US_ASCII)) }
            assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                sha256Hex(abc)
            )
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `hashes content larger than one buffer`() {
        val dir = Files.createTempDirectory("update-hash-big").toFile()
        try {
            val file = File(dir, "million-a")
            file.writeBytes(ByteArray(1_000_000) { 'a'.code.toByte() })
            assertEquals(
                "cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0",
                sha256Hex(file)
            )
        } finally {
            dir.deleteRecursively()
        }
    }
}
