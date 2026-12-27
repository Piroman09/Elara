package com.piroman.elara.data.update

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.piroman.elara.BuildConfig
import com.piroman.elara.data.source.DataSaverPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

internal class AndroidUpdatePlatform(context: Context) : UpdatePlatform {

    companion object {
        private const val PREFS = "elara_updates"
        private const val KEY_LAST_CHECK_MS = "last_check_ms"
        private const val USER_AGENT_PREFIX = "Elara/"
        private const val COPY_BUFFER_BYTES = 64 * 1024
    }

    private val appContext = context.applicationContext

    override val updatesDir: File = File(appContext.filesDir, "updates")

    override val currentVersionName: String = BuildConfig.VERSION_NAME

    override val isDataSaverEnabled: Boolean
        get() = DataSaverPreferences.getInstance(appContext).enabled.value

    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    // Binary downloads can legitimately take far longer than a metadata request
    // on slow connections; rely on the read timeout for stalls instead of a total cap.
    private val downloadClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun lastCheckMs(): Long = prefs.getLong(KEY_LAST_CHECK_MS, 0L)

    override fun setLastCheckMs(value: Long) {
        prefs.edit().putLong(KEY_LAST_CHECK_MS, value).apply()
    }

    override suspend fun fetchLatestReleaseJson(): String? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(GitHubReleaseParser.API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", USER_AGENT_PREFIX + currentVersionName)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (response.code == 200) response.body?.string() else null
            }
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun download(
        url: String,
        dest: File,
        expectedBytes: Long,
        onProgress: (Float) -> Unit
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT_PREFIX + currentVersionName)
                .get()
                .build()
            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use false
                val body = response.body ?: return@use false
                dest.parentFile?.mkdirs()
                val total = body.contentLength().takeIf { it > 0 }
                    ?: expectedBytes.takeIf { it > 0 }
                    ?: 0L
                val buffer = ByteArray(COPY_BUFFER_BYTES)
                var written = 0L
                body.byteStream().use { input ->
                    dest.outputStream().use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            written += read
                            if (total > 0) {
                                onProgress((written.toFloat() / total).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    @Suppress("DEPRECATION")
    override fun verifyUpdateApk(apk: File): Boolean {
        return try {
            val pm = appContext.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val archive = pm.getPackageArchiveInfo(apk.absolutePath, flags) ?: return false
            if (archive.packageName != appContext.packageName) return false
            if (PackageInfoCompat.getLongVersionCode(archive) <= BuildConfig.VERSION_CODE.toLong()) {
                return false
            }
            val installed = pm.getPackageInfo(appContext.packageName, flags)
            val archiveCerts = signingCertificates(archive)
            val installedCerts = signingCertificates(installed)
            archiveCerts.isNotEmpty() && archiveCerts == installedCerts
        } catch (e: Exception) {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun signingCertificates(info: PackageInfo): Set<List<Byte>> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners
        } else {
            info.signatures
        }
        return signatures?.map { it.toByteArray().toList() }?.toSet().orEmpty()
    }
}
