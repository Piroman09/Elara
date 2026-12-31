package com.piroman.elara.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.view.View
import android.widget.RemoteViews
import com.piroman.elara.AppActions
import com.piroman.elara.MainActivity
import com.piroman.elara.R

/**
 * Builds the RemoteViews for both home-screen widget layouts.
 *
 * RemoteViews is used instead of Glance on purpose: the widget only needs a
 * handful of static views, so there is no new dependency and no runtime
 * composition model to keep in sync with the app process.
 */
internal object NowPlayingWidgetRenderer {

    private const val REQ_OPEN_NOW_PLAYING = 101
    private const val REQ_TOGGLE = 102
    private const val REQ_NEXT = 103
    private const val REQ_PREVIOUS = 104

    fun wide(context: Context, state: NowPlayingWidgetState, artwork: Bitmap?): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_now_playing)
        views.setOnClickPendingIntent(R.id.widget_root, openNowPlayingIntent(context))
        views.setTextViewText(R.id.widget_title, state.title)
        views.setTextViewText(R.id.widget_artist, state.artist)
        views.setViewVisibility(
            R.id.widget_controls,
            if (state.hasTrack) View.VISIBLE else View.GONE
        )
        bindArtwork(views, R.id.widget_art, artwork)
        bindPlayPause(views, R.id.widget_play_pause, context, state.isPlaying)
        views.setOnClickPendingIntent(
            R.id.widget_previous,
            actionIntent(context, NowPlayingWidgetActions.ACTION_PREVIOUS, REQ_PREVIOUS)
        )
        views.setOnClickPendingIntent(
            R.id.widget_next,
            actionIntent(context, NowPlayingWidgetActions.ACTION_NEXT, REQ_NEXT)
        )
        return views
    }

    fun compact(context: Context, state: NowPlayingWidgetState, artwork: Bitmap?): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_compact_now_playing)
        views.setOnClickPendingIntent(R.id.compact_root, openNowPlayingIntent(context))
        views.setViewVisibility(
            R.id.compact_play_pause,
            if (state.hasTrack) View.VISIBLE else View.GONE
        )
        bindArtwork(views, R.id.compact_art, artwork)
        bindPlayPause(views, R.id.compact_play_pause, context, state.isPlaying)
        return views
    }

    private fun bindArtwork(views: RemoteViews, viewId: Int, artwork: Bitmap?) {
        if (artwork != null) {
            views.setImageViewBitmap(viewId, artwork)
        } else {
            views.setImageViewResource(viewId, R.drawable.widget_art_placeholder)
        }
    }

    private fun bindPlayPause(
        views: RemoteViews,
        viewId: Int,
        context: Context,
        isPlaying: Boolean
    ) {
        views.setImageViewResource(
            viewId,
            if (isPlaying) R.drawable.ic_stat_pause else R.drawable.ic_stat_play
        )
        views.setOnClickPendingIntent(
            viewId,
            actionIntent(context, NowPlayingWidgetActions.ACTION_TOGGLE_PLAY_PAUSE, REQ_TOGGLE)
        )
    }

    private fun openNowPlayingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = AppActions.OPEN_NOW_PLAYING
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            REQ_OPEN_NOW_PLAYING,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, NowPlayingWidgetActions::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
