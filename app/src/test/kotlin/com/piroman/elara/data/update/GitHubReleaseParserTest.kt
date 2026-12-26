package com.piroman.elara.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubReleaseParserTest {

    private val v1176 = """
        {
          "tag_name": "v1.17.6",
          "name": "ELARA v1.17.6",
          "body": "Bug fixes",
          "html_url": "https://github.com/Piroman09/Elara/releases/tag/v1.17.6",
          "assets": [
            {
              "name": "Elara-v1.17.6.apk",
              "browser_download_url": "https://github.com/Piroman09/Elara/releases/download/v1.17.6/Elara-v1.17.6.apk",
              "size": 4047844,
              "digest": "sha256:12e6e7f4759039e5841b05fd992949a132341afb913df257b15c17c2cdc35348"
            }
          ]
        }
    """.trimIndent()

    @Test
    fun `parses a release payload into version notes and APK asset`() {
        val release = GitHubReleaseParser.parse(v1176)!!
        assertEquals("v1.17.6", release.tagName)
        assertEquals("1.17.6", release.versionName)
        assertEquals("ELARA v1.17.6", release.title)
        assertEquals("Bug fixes", release.notes)
        assertEquals("https://github.com/Piroman09/Elara/releases/tag/v1.17.6", release.htmlUrl)
        assertEquals("Elara-v1.17.6.apk", release.assetName)
        assertEquals(
            "https://github.com/Piroman09/Elara/releases/download/v1.17.6/Elara-v1.17.6.apk",
            release.assetUrl
        )
        assertEquals(4_047_844L, release.assetSizeBytes)
        assertEquals(
            "12e6e7f4759039e5841b05fd992949a132341afb913df257b15c17c2cdc35348",
            release.assetSha256
        )
    }

    @Test
    fun `optional fields fall back and malformed digests are ignored`() {
        val json = """{"tag_name":"v1.20.0","assets":[{"name":"Elara-v1.20.0.apk","browser_download_url":"https://example.test/Elara-v1.20.0.apk","digest":"sha256:not-a-digest","size":-5}]}"""
        val release = GitHubReleaseParser.parse(json)!!
        assertEquals("v1.20.0", release.title)
        assertEquals("", release.notes)
        assertEquals("", release.htmlUrl)
        assertEquals(0L, release.assetSizeBytes)
        assertNull(release.assetSha256)
    }

    @Test
    fun `prefers the tagged APK asset over other APK assets`() {
        val json = """{"tag_name":"v1.20.0","assets":[{"name":"Elara-other.apk","browser_download_url":"https://example.test/other.apk"},{"name":"Elara-v1.20.0.apk","browser_download_url":"https://example.test/preferred.apk"},{"name":"Elara-v1.20.0-extra.apk","browser_download_url":"https://example.test/extra.apk"}]}"""
        val release = GitHubReleaseParser.parse(json)!!
        assertEquals("Elara-v1.20.0.apk", release.assetName)
        assertEquals("https://example.test/preferred.apk", release.assetUrl)
    }

    @Test
    fun `falls back to the first https APK asset and ignores http assets`() {
        val json = """{"tag_name":"v1.20.0","assets":[{"name":"notes.txt","browser_download_url":"https://example.test/notes.txt"},{"name":"Elara-http.apk","browser_download_url":"http://example.test/insecure.apk"},{"name":"Elara-v1.20.0.apk","browser_download_url":"http://example.test/insecure.apk"},{"name":"Elara-release.APK","browser_download_url":"https://example.test/Elara-release.APK"},{"name":"Elara-other.apk","browser_download_url":"https://example.test/other.apk"}]}"""
        val release = GitHubReleaseParser.parse(json)!!
        assertEquals("Elara-release.APK", release.assetName)
        assertEquals("https://example.test/Elara-release.APK", release.assetUrl)
    }

    @Test
    fun `rejects payloads without a usable APK asset`() {
        assertNull(GitHubReleaseParser.parse("""{"tag_name":"v1.20.0","assets":[]}"""))
        assertNull(GitHubReleaseParser.parse("""{"tag_name":"v1.20.0"}"""))
        assertNull(GitHubReleaseParser.parse("""{"tag_name":"v1.20.0","assets":[{"name":"notes.txt","browser_download_url":"https://example.test/notes.txt"}]}"""))
        assertNull(GitHubReleaseParser.parse("""{"tag_name":"v1.20.0","assets":[{"name":"Elara-v1.20.0.apk","browser_download_url":"http://example.test/a.apk"}]}"""))
    }

    @Test
    fun `rejects malformed JSON or missing tag`() {
        assertNull(GitHubReleaseParser.parse("not json"))
        assertNull(GitHubReleaseParser.parse("[]"))
        assertNull(GitHubReleaseParser.parse("""{"assets":[]}"""))
        assertNull(GitHubReleaseParser.parse("""{"tag_name":"   ","assets":[]}"""))
    }
}
