package com.piroman.elara.data.update

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

internal class UpdateManager(
    private val platform: UpdatePlatform,
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis
) {

    companion object {
        const val CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L
        const val MSG_CHECK_FAILED = "Couldn't check for updates."
        const val MSG_DOWNLOAD_FAILED = "Download failed."
        const val MSG_VERIFY_FAILED = "Update failed verification."

        private const val PENDING_FILE = "pending.json"
        private val VERSION_REGEX = Regex("[0-9]+(\\.[0-9]+)*")

        @Volatile
        private var instance: UpdateManager? = null

        fun getInstance(context: Context): UpdateManager =
            instance ?: synchronized(this) {
                instance ?: UpdateManager(
                    AndroidUpdatePlatform(context.applicationContext),
                    CoroutineScope(SupervisorJob() + Dispatchers.IO)
                ).also { instance = it }
            }
    }

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state

    private val workMutex = Mutex()
    private val claimed = AtomicBoolean(false)
    private var restored = false

    init {
        scope.launch {
            workMutex.withLock { ensureRestoredLocked() }
        }
    }

    fun checkForUpdates(force: Boolean = false) {
        // Synchronous fast path: never start work that is obviously redundant.
        val current = _state.value
        if (current is UpdateState.Checking ||
            current is UpdateState.Downloading ||
            current is UpdateState.ReadyToInstall
        ) {
            return
        }
        if (!force && !platform.isDataSaverEnabled && _state.value is UpdateState.Paused) {
            // Paused must not outlive Data Saver, or the card would claim Data Saver is on.
            _state.value = UpdateState.Idle
        }
        if (!force && platform.isDataSaverEnabled) {
            _state.value = UpdateState.Paused
            return
        }
        if (!force && withinThrottle()) return

        if (!claimed.compareAndSet(false, true)) return
        scope.launch {
            try {
                workMutex.withLock {
                    ensureRestoredLocked()
                    val lockedState = _state.value
                    if (lockedState is UpdateState.Checking ||
                        lockedState is UpdateState.Downloading ||
                        lockedState is UpdateState.ReadyToInstall
                    ) {
                        return@withLock
                    }
                    if (!force && !platform.isDataSaverEnabled && _state.value is UpdateState.Paused) {
                        _state.value = UpdateState.Idle
                    }
                    if (!force && platform.isDataSaverEnabled) {
                        _state.value = UpdateState.Paused
                        return@withLock
                    }
                    if (!force && withinThrottle()) return@withLock
                    _state.value = UpdateState.Checking
                    runCheckLocked()
                }
            } finally {
                claimed.set(false)
            }
        }
    }

    private fun withinThrottle(): Boolean {
        val last = platform.lastCheckMs()
        return last > 0 && now() - last < CHECK_INTERVAL_MS
    }

    private fun ensureRestoredLocked() {
        if (restored) return
        restored = true
        restorePendingLocked()
    }

    private fun restorePendingLocked() {
        val dir = platform.updatesDir
        if (!dir.isDirectory) return
        val pending = File(dir, PENDING_FILE)
        val raw = if (pending.isFile) runCatching { pending.readText() }.getOrNull() else null
        val release = raw?.let { GitHubReleaseParser.parse(it) }
        if (raw == null || release == null) {
            deleteFiles(dir)
            return
        }
        if (!VERSION_REGEX.matches(release.versionName)) {
            deleteFiles(dir)
            return
        }
        if (!isNewerVersion(release.versionName, platform.currentVersionName)) {
            deleteFiles(dir)
            if (_state.value is UpdateState.Idle) _state.value = UpdateState.UpToDate
            return
        }
        val apk = File(dir, "Elara-${release.versionName}.apk")
        if (!apk.isFile || !runCatching { platform.verifyUpdateApk(apk) }.getOrDefault(false)) {
            deleteFiles(dir)
            return
        }
        deleteFiles(dir, keep = setOf(apk.name, PENDING_FILE))
        _state.value = UpdateState.ReadyToInstall(release, apk.absolutePath)
    }

    private suspend fun runCheckLocked() {
        val raw = runCatching { platform.fetchLatestReleaseJson() }.getOrNull()
        platform.setLastCheckMs(now())
        if (raw == null) {
            _state.value = UpdateState.Failed(MSG_CHECK_FAILED)
            return
        }
        val release = GitHubReleaseParser.parse(raw)
        if (release == null) {
            _state.value = UpdateState.Failed(MSG_CHECK_FAILED)
            return
        }
        if (!isNewerVersion(release.versionName, platform.currentVersionName)) {
            _state.value = UpdateState.UpToDate
            return
        }

        val dir = platform.updatesDir
        dir.mkdirs()
        deleteFiles(dir)
        val part = File(dir, "Elara-${release.versionName}.apk.part")
        val apk = File(dir, "Elara-${release.versionName}.apk")

        _state.value = UpdateState.Downloading(release, 0f)
        var lastPct = 0
        val downloaded = runCatching {
            platform.download(release.assetUrl, part, release.assetSizeBytes) { fraction ->
                val pct = (fraction.coerceIn(0f, 1f) * 100f).toInt()
                if (pct > lastPct) {
                    lastPct = pct
                    val current = _state.value
                    if (current is UpdateState.Downloading) {
                        _state.value = current.copy(progress = pct / 100f)
                    }
                }
            }
        }.getOrDefault(false)
        if (!downloaded) {
            part.delete()
            _state.value = UpdateState.Failed(MSG_DOWNLOAD_FAILED)
            return
        }

        val expectedSha = release.assetSha256
        if (expectedSha != null) {
            val actualSha = runCatching { sha256Hex(part) }.getOrNull()
            if (actualSha == null || !actualSha.equals(expectedSha, ignoreCase = true)) {
                part.delete()
                _state.value = UpdateState.Failed(MSG_VERIFY_FAILED)
                return
            }
        }

        apk.delete()
        if (!part.renameTo(apk)) {
            part.delete()
            apk.delete()
            _state.value = UpdateState.Failed(MSG_DOWNLOAD_FAILED)
            return
        }
        if (!runCatching { platform.verifyUpdateApk(apk) }.getOrDefault(false)) {
            apk.delete()
            _state.value = UpdateState.Failed(MSG_VERIFY_FAILED)
            return
        }

        val pending = File(dir, PENDING_FILE)
        if (runCatching { pending.writeText(raw) }.isFailure) {
            apk.delete()
            pending.delete()
            _state.value = UpdateState.Failed(MSG_DOWNLOAD_FAILED)
            return
        }
        deleteFiles(dir, keep = setOf(apk.name, PENDING_FILE))
        _state.value = UpdateState.ReadyToInstall(release, apk.absolutePath)
    }

    private fun deleteFiles(dir: File, keep: Set<String> = emptySet()) {
        val files = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (file in files) {
            if (file.isFile && file.name !in keep) {
                runCatching { file.delete() }
            }
        }
    }
}
