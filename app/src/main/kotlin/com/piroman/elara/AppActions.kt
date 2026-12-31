package com.piroman.elara

/** Intent actions shared by widgets and launcher shortcuts. */
object AppActions {
    const val OPEN_NOW_PLAYING = "com.piroman.elara.action.OPEN_NOW_PLAYING"
    const val SHORTCUT_SEARCH = "com.piroman.elara.shortcut.SEARCH"
    const val SHORTCUT_LIKED_SONGS = "com.piroman.elara.shortcut.LIKED_SONGS"
    const val SHORTCUT_DOWNLOADS = "com.piroman.elara.shortcut.DOWNLOADS"
    const val SHORTCUT_SHUFFLE = "com.piroman.elara.shortcut.SHUFFLE"
}

/** Destinations reachable by long-pressing the Elara launcher icon. */
enum class AppShortcut {
    SEARCH,
    LIKED_SONGS,
    DOWNLOADS,
    SHUFFLE
}

fun shortcutForAction(action: String?): AppShortcut? = when (action) {
    AppActions.SHORTCUT_SEARCH -> AppShortcut.SEARCH
    AppActions.SHORTCUT_LIKED_SONGS -> AppShortcut.LIKED_SONGS
    AppActions.SHORTCUT_DOWNLOADS -> AppShortcut.DOWNLOADS
    AppActions.SHORTCUT_SHUFFLE -> AppShortcut.SHUFFLE
    else -> null
}
