package com.piroman.elara.data.update

import java.io.File

internal interface UpdatePlatform {
    val updatesDir: File
    val currentVersionName: String
    val isDataSaverEnabled: Boolean
    fun lastCheckMs(): Long
    fun setLastCheckMs(value: Long)
    suspend fun fetchLatestReleaseJson(): String?
    suspend fun download(
        url: String,
        dest: File,
        expectedBytes: Long,
        onProgress: (Float) -> Unit
    ): Boolean
    fun verifyUpdateApk(apk: File): Boolean
}
