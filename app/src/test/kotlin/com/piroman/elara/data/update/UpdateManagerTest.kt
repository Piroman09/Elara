package com.piroman.elara.data.update

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class UpdateManagerTest {

    private class FakePlatform(root: File) : UpdatePlatform {
        override val updatesDir: File = File(root, "updates")
        override var currentVersionName: String = "1.20.0"
        override var isDataSaverEnabled: Boolean = false
        var lastCheck: Long = 0L
        var fetchJson: suspend () -> String? = { null }
        var onDownload: suspend (File, (Float) -> Unit) -> Boolean = { _, _ -> false }
        var verifyResult: Boolean = true
        var fetchCalls = 0
        var downloadCalls = 0
        var lastDownloadUrl: String? = null
        var lastExpectedBytes: Long = -1L

        override fun lastCheckMs(): Long = lastCheck
        override fun setLastCheckMs(value: Long) { lastCheck = value }

        override suspend fun fetchLatestReleaseJson(): String? {
            fetchCalls++
            return fetchJson()
        }

        override suspend fun download(
            url: String,
            dest: File,
            expectedBytes: Long,
            onProgress: (Float) -> Unit
        ): Boolean {
            downloadCalls++
            lastDownloadUrl = url
            lastExpectedBytes = expectedBytes
            return onDownload(dest, onProgress)
        }

        override fun verifyUpdateApk(apk: File): Boolean = verifyResult
    }

    private val root: File = Files.createTempDirectory("elara-update-test").toFile()
    private val platform = FakePlatform(root)
    private var nowMs = 50_000_000L

    @After
    fun cleanup() {
        root.deleteRecursively()
    }

    private fun newManager(target: FakePlatform = platform): UpdateManager =
        UpdateManager(target, CoroutineScope(Dispatchers.Unconfined), now = { nowMs })

    private fun releaseJson(
        tag: String = "v1.20.1",
        assetName: String = "Elara-$tag.apk",
        url: String = "https://example.test/$assetName",
        size: Long = 1234L,
        digest: String? = null,
        notes: String = "Fixes"
    ): String {
        val digestPart = if (digest != null) ",\"digest\":\"$digest\"" else ""
        return "{\"tag_name\":\"$tag\",\"name\":\"Elara $tag\",\"body\":\"$notes\"," +
            "\"html_url\":\"https://github.com/Piroman09/Elara/releases/tag/$tag\"," +
            "\"assets\":[{\"name\":\"$assetName\",\"browser_download_url\":\"$url\"," +
            "\"size\":$size$digestPart}]}"
    }

    private fun succeedsWith(
        content: String = "apk-bytes"
    ): suspend (File, (Float) -> Unit) -> Boolean = { dest, onProgress ->
        onProgress(0.25f)
        onProgress(0.5f)
        onProgress(1f)
        dest.writeText(content)
        true
    }

    @Test
    fun `a newer release is downloaded verified and becomes ready`() {
        val reference = File(root, "ref").apply { writeText("apk-bytes") }
        platform.fetchJson = { releaseJson(digest = "sha256:${sha256Hex(reference)}") }
        platform.onDownload = succeedsWith()
        val manager = newManager()

        manager.checkForUpdates(force = true)

        val state = manager.state.value as UpdateState.ReadyToInstall
        assertEquals("1.20.1", state.release.versionName)
        val apk = File(state.apkPath)
        assertTrue(apk.isFile)
        assertEquals("apk-bytes", apk.readText())
        assertEquals(1, platform.fetchCalls)
        assertEquals(1, platform.downloadCalls)
        assertEquals("https://example.test/Elara-v1.20.1.apk", platform.lastDownloadUrl)
        assertEquals(1234L, platform.lastExpectedBytes)
        assertEquals(nowMs, platform.lastCheck)
        assertTrue(platform.updatesDir.listFiles().orEmpty().any { it.name == "pending.json" })
    }

    @Test
    fun `progress is emitted only on whole percent changes`() {
        platform.fetchJson = { releaseJson() }
        lateinit var manager: UpdateManager
        val seen = mutableListOf<Float>()
        platform.onDownload = { dest, onProgress ->
            onProgress(0.001f)
            seen += (manager.state.value as UpdateState.Downloading).progress
            onProgress(0.02f)
            seen += (manager.state.value as UpdateState.Downloading).progress
            onProgress(0.024f)
            seen += (manager.state.value as UpdateState.Downloading).progress
            onProgress(0.50f)
            seen += (manager.state.value as UpdateState.Downloading).progress
            onProgress(0.504f)
            seen += (manager.state.value as UpdateState.Downloading).progress
            dest.writeText("apk-bytes")
            true
        }
        manager = newManager()

        manager.checkForUpdates(force = true)

        assertEquals(listOf(0f, 0.02f, 0.02f, 0.5f, 0.5f), seen)
        assertTrue(manager.state.value is UpdateState.ReadyToInstall)
    }

    @Test
    fun `equal and older releases leave the state up to date`() {
        platform.fetchJson = { releaseJson(tag = "v1.20.0") }
        val manager = newManager()
        manager.checkForUpdates(force = true)
        assertTrue(manager.state.value is UpdateState.UpToDate)
        assertEquals(0, platform.downloadCalls)
        assertEquals(nowMs, platform.lastCheck)

        val olderPlatform = FakePlatform(File(root, "older"))
        olderPlatform.fetchJson = {
            "{\"tag_name\":\"v1.17.6\",\"assets\":[{\"name\":\"Elara-v1.17.6.apk\",\"browser_download_url\":\"https://example.test/Elara-v1.17.6.apk\"}]}"
        }
        val olderManager = newManager(olderPlatform)
        olderManager.checkForUpdates(force = true)
        assertTrue(olderManager.state.value is UpdateState.UpToDate)
        assertEquals(0, olderPlatform.downloadCalls)
    }

    @Test
    fun `a failed fetch or invalid payload fails without downloading`() {
        platform.fetchJson = { null }
        val manager = newManager()
        manager.checkForUpdates(force = true)
        assertEquals(UpdateState.Failed(UpdateManager.MSG_CHECK_FAILED), manager.state.value)
        assertEquals(nowMs, platform.lastCheck)
        assertEquals(0, platform.downloadCalls)

        val badPlatform = FakePlatform(File(root, "bad"))
        badPlatform.fetchJson = { "{not a release" }
        val badManager = newManager(badPlatform)
        badManager.checkForUpdates(force = true)
        assertEquals(UpdateState.Failed(UpdateManager.MSG_CHECK_FAILED), badManager.state.value)
        assertEquals(nowMs, badPlatform.lastCheck)
        assertEquals(0, badPlatform.downloadCalls)
    }

    @Test
    fun `a failed download deletes partial files and fails`() {
        platform.fetchJson = { releaseJson() }
        platform.onDownload = { dest, _ ->
            dest.writeText("half")
            false
        }
        val manager = newManager()

        manager.checkForUpdates(force = true)

        assertEquals(UpdateState.Failed(UpdateManager.MSG_DOWNLOAD_FAILED), manager.state.value)
        val files = platform.updatesDir.listFiles().orEmpty().map { it.name }
        assertTrue(files.none { it.endsWith(".part") || it.endsWith(".apk") || it == "pending.json" })
    }

    @Test
    fun `a digest mismatch deletes the download and fails`() {
        platform.fetchJson = { releaseJson(digest = "sha256:" + "0".repeat(64)) }
        platform.onDownload = succeedsWith("tampered")
        val manager = newManager()

        manager.checkForUpdates(force = true)

        assertEquals(UpdateState.Failed(UpdateManager.MSG_VERIFY_FAILED), manager.state.value)
        assertTrue(platform.updatesDir.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `a rejected APK verification deletes the download and fails`() {
        platform.fetchJson = { releaseJson() }
        platform.onDownload = succeedsWith()
        platform.verifyResult = false
        val manager = newManager()

        manager.checkForUpdates(force = true)

        assertEquals(UpdateState.Failed(UpdateManager.MSG_VERIFY_FAILED), manager.state.value)
        assertTrue(platform.updatesDir.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `automatic checks are throttled for six hours while forced checks bypass`() {
        platform.fetchJson = { releaseJson(tag = "v1.20.0") }
        val manager = newManager()

        manager.checkForUpdates(force = true)
        assertEquals(1, platform.fetchCalls)
        assertEquals(UpdateState.UpToDate, manager.state.value)

        nowMs += 5 * 60 * 60 * 1000L + 59 * 60 * 1000L
        manager.checkForUpdates(force = false)
        assertEquals(1, platform.fetchCalls)

        manager.checkForUpdates(force = true)
        assertEquals(2, platform.fetchCalls)

        nowMs += 6 * 60 * 60 * 1000L
        manager.checkForUpdates(force = false)
        assertEquals(3, platform.fetchCalls)
    }

    @Test
    fun `data saver pauses automatic checks without recording a check`() {
        platform.isDataSaverEnabled = true
        platform.fetchJson = { releaseJson(tag = "v1.20.0") }
        val manager = newManager()

        manager.checkForUpdates(force = false)
        assertEquals(UpdateState.Paused, manager.state.value)
        assertEquals(0, platform.fetchCalls)
        assertEquals(0L, platform.lastCheck)

        platform.isDataSaverEnabled = false
        manager.checkForUpdates(force = false)
        assertEquals(1, platform.fetchCalls)
        assertEquals(UpdateState.UpToDate, manager.state.value)
    }

    @Test
    fun `a forced check bypasses Data Saver and downloads`() {
        platform.isDataSaverEnabled = true
        platform.fetchJson = { releaseJson() }
        platform.onDownload = succeedsWith()
        val manager = newManager()

        manager.checkForUpdates(force = true)

        val state = manager.state.value as UpdateState.ReadyToInstall
        assertEquals("1.20.1", state.release.versionName)
        assertEquals(1, platform.downloadCalls)
    }

    @Test
    fun `a ready update is never replaced by later checks`() {
        platform.fetchJson = { releaseJson() }
        platform.onDownload = succeedsWith()
        val manager = newManager()
        manager.checkForUpdates(force = true)
        assertTrue(manager.state.value is UpdateState.ReadyToInstall)
        val fetched = platform.fetchCalls
        val downloaded = platform.downloadCalls

        platform.isDataSaverEnabled = true
        manager.checkForUpdates(force = false)
        platform.isDataSaverEnabled = false
        manager.checkForUpdates(force = false)
        manager.checkForUpdates(force = true)

        assertTrue(manager.state.value is UpdateState.ReadyToInstall)
        assertEquals(fetched, platform.fetchCalls)
        assertEquals(downloaded, platform.downloadCalls)
    }

    @Test
    fun `overlapping check requests are ignored while a check is running`() {
        lateinit var manager: UpdateManager
        platform.fetchJson = {
            assertEquals(UpdateState.Checking, manager.state.value)
            manager.checkForUpdates(force = true)
            manager.checkForUpdates(force = false)
            null
        }
        manager = newManager()

        manager.checkForUpdates(force = true)
        assertEquals(1, platform.fetchCalls)
        assertEquals(UpdateState.Failed(UpdateManager.MSG_CHECK_FAILED), manager.state.value)

        manager.checkForUpdates(force = true)
        assertEquals(2, platform.fetchCalls)
    }

    @Test
    fun `startup restores a verified pending update without network`() {
        val dir = platform.updatesDir.apply { mkdirs() }
        File(dir, "pending.json").writeText(releaseJson())
        File(dir, "Elara-1.20.1.apk").writeText("apk-bytes")

        val manager = newManager()

        val state = manager.state.value as UpdateState.ReadyToInstall
        assertEquals("1.20.1", state.release.versionName)
        assertEquals(File(dir, "Elara-1.20.1.apk").absolutePath, state.apkPath)
        assertEquals(0, platform.fetchCalls)

        manager.checkForUpdates(force = true)
        assertEquals(0, platform.fetchCalls)
        assertEquals(0, platform.downloadCalls)
    }

    @Test
    fun `startup discards a pending APK that is now installed and reports up to date within the throttle`() {
        val dir = platform.updatesDir.apply { mkdirs() }
        File(dir, "pending.json").writeText(releaseJson(tag = "v1.20.0"))
        File(dir, "Elara-1.20.0.apk").writeText("apk-bytes")
        platform.lastCheck = nowMs - 60 * 60 * 1000L

        val manager = newManager()

        assertEquals(UpdateState.UpToDate, manager.state.value)
        assertTrue(dir.listFiles().orEmpty().isEmpty())
        manager.checkForUpdates(force = false)
        assertEquals(0, platform.fetchCalls)
        assertEquals(nowMs - 60 * 60 * 1000L, platform.lastCheck)
    }

    @Test
    fun `startup cleans invalid pending artifacts and leaves state idle`() {
        val dir = platform.updatesDir.apply { mkdirs() }
        File(dir, "pending.json").writeText("garbage")
        File(dir, "Elara-1.20.1.apk.part").writeText("partial")
        File(dir, "Elara-1.20.1.apk").writeText("apk-bytes")
        val manager = newManager()
        assertEquals(UpdateState.Idle, manager.state.value)
        assertTrue(dir.listFiles().orEmpty().isEmpty())

        val rejecting = FakePlatform(File(root, "rejecting"))
        val rejectDir = rejecting.updatesDir.apply { mkdirs() }
        File(rejectDir, "pending.json").writeText(releaseJson())
        File(rejectDir, "Elara-1.20.1.apk").writeText("apk-bytes")
        rejecting.verifyResult = false
        val rejectingManager = newManager(rejecting)
        assertEquals(UpdateState.Idle, rejectingManager.state.value)
        assertTrue(rejectDir.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `turning data saver off within the throttle clears Paused without a network call`() {
        platform.lastCheck = nowMs - 60 * 60 * 1000L
        platform.isDataSaverEnabled = true
        platform.fetchJson = { releaseJson(tag = "v1.20.0") }
        val manager = newManager()

        manager.checkForUpdates(force = false)
        assertEquals(UpdateState.Paused, manager.state.value)
        assertEquals(0, platform.fetchCalls)

        platform.isDataSaverEnabled = false
        manager.checkForUpdates(force = false)

        assertEquals(UpdateState.Idle, manager.state.value)
        assertEquals(0, platform.fetchCalls)
        assertEquals(nowMs - 60 * 60 * 1000L, platform.lastCheck)
    }
}
