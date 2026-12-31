package com.piroman.elara.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

/** Wide 4x2 Now Playing widget: artwork, metadata, previous / play-pause / next. */
class NowPlayingWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        NowPlayingWidgetUpdater.requestUpdate(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        NowPlayingWidgetUpdater.requestUpdate(context)
    }

    override fun onEnabled(context: Context) {
        NowPlayingWidgetUpdater.requestUpdate(context)
    }
}
