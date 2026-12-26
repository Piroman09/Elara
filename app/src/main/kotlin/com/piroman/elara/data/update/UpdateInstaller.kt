package com.piroman.elara.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

/**
 * Hands a verified update APK to Android's package installer.
 *
 * The app cannot install silently (and should not try): this opens either the
 * per-app "Install unknown apps" settings screen or the system installer
 * confirmation, and the user makes the final tap. Nothing here retries or
 * auto-relaunches — after granting unknown-sources the user taps Install again.
 */
object UpdateInstaller {

    /**
     * Starts the system installer for [apkPath], or the "Install unknown apps"
     * screen for this app if that permission is not granted yet.
     *
     * Safe to call from a click handler: any failure to start an activity is
     * swallowed here instead of crashing the UI. Returns `true` when some
     * installer/settings activity was started.
     */
    fun install(context: Context, apkPath: String): Boolean {
        val appContext = context.applicationContext
        val apk = File(apkPath)
        if (!apk.isFile) return false

        if (!appContext.packageManager.canRequestPackageInstalls()) {
            val settings = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return runCatching { appContext.startActivity(settings) }.isSuccess
        }

        return runCatching {
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apk
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }.isSuccess
    }
}
