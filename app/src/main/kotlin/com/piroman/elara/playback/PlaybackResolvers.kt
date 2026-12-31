package com.piroman.elara.playback

import android.content.Context
import android.net.Uri
import com.piroman.elara.data.download.DownloadManager
import com.piroman.elara.data.model.MusicSource
import com.piroman.elara.data.network.YouTubeMusicApi
import com.piroman.elara.data.repository.MusicRepository
import java.io.File

/**
 * Wires the local-download and stream-URL resolvers used by [PlaybackManager].
 *
 * MainViewModel normally installs these when the UI opens, but home-screen
 * widget controls can resume playback while the UI process is absent. The
 * service and widget receiver call this first so a restored queue behaves the
 * same as a queue started from inside the app. Already-installed resolvers are
 * left alone.
 */
object PlaybackResolvers {
    fun ensureWired(context: Context) {
        val appContext = context.applicationContext
        val manager = PlaybackManager.getInstance(appContext)
        if (manager.localSourceResolver != null && manager.streamResolver != null) return

        val downloads = DownloadManager.getInstance(appContext)
        val repository = MusicRepository()

        if (manager.localSourceResolver == null) {
            manager.localSourceResolver = { track ->
                downloads.localPath(track.id)?.let { path ->
                    Uri.fromFile(File(path)).toString()
                }
            }
        }
        if (manager.streamResolver == null) {
            manager.streamResolver = { track ->
                when (track.source) {
                    MusicSource.YOUTUBE_MUSIC ->
                        YouTubeMusicApi.resolveStreamUrl(track.videoId ?: track.id)
                            ?: repository.resolveFullStream(track)
                    MusicSource.JIOSAAVN -> repository.resolveFullStream(track)
                }
            }
        }
    }
}
