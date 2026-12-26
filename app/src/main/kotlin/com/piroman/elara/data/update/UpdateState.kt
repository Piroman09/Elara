package com.piroman.elara.data.update

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data object Paused : UpdateState
    data class Downloading(val release: GitHubRelease, val progress: Float) : UpdateState
    data class ReadyToInstall(val release: GitHubRelease, val apkPath: String) : UpdateState
    data class Failed(val message: String) : UpdateState
}
