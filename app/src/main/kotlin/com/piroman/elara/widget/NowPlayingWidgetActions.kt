package com.piroman.elara.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.piroman.elara.playback.PlaybackManager
import com.piroman.elara.playback.PlaybackResolvers
import com.piroman.elara.playback.PlaybackService

/**
 * Handles widget transport buttons without opening the app.
 *
 * These buttons can run when the UI process is gone, so wire the same stream
 * resolvers MainViewModel normally installs before asking PlaybackManager to
 * resume / advance a restored queue.
 */
class NowPlayingWidgetActions : BroadcastReceiver() {

    companion object {
        private const val TAG = "WidgetActions"
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.piroman.elara.widget.action.TOGGLE_PLAY_PAUSE"
        const val ACTION_NEXT = "com.piroman.elara.widget.action.NEXT"
        const val ACTION_PREVIOUS = "com.piroman.elara.widget.action.PREVIOUS"

        private fun startPlaybackService(context: Context) {
            // Same reasoning as MainViewModel.startPlaybackService(): startService
            // lets Media3 promote to foreground once audio actually begins.
            runCatching {
                context.startService(Intent(context, PlaybackService::class.java))
            }.onFailure { Log.w(TAG, "Playback service start failed: ${it.message}") }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != ACTION_TOGGLE_PLAY_PAUSE && action != ACTION_NEXT && action != ACTION_PREVIOUS) {
            return
        }
        val appContext = context.applicationContext
        try {
            startPlaybackService(appContext)
            PlaybackResolvers.ensureWired(appContext)
            val playback = PlaybackManager.getInstance(appContext)
            when (action) {
                ACTION_TOGGLE_PLAY_PAUSE -> playback.togglePlay()
                ACTION_NEXT -> playback.playNext()
                ACTION_PREVIOUS -> playback.playPrevious()
            }
            NowPlayingWidgetUpdater.requestUpdate(appContext)
        } catch (e: Exception) {
            Log.e(TAG, "Widget action $action failed", e)
        }
    }
}
