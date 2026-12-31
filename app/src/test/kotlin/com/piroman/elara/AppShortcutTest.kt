package com.piroman.elara

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppShortcutTest {

    @Test
    fun `launcher shortcut actions map to destinations`() {
        assertEquals(AppShortcut.SEARCH, shortcutForAction(AppActions.SHORTCUT_SEARCH))
        assertEquals(AppShortcut.LIKED_SONGS, shortcutForAction(AppActions.SHORTCUT_LIKED_SONGS))
        assertEquals(AppShortcut.DOWNLOADS, shortcutForAction(AppActions.SHORTCUT_DOWNLOADS))
        assertEquals(AppShortcut.SHUFFLE, shortcutForAction(AppActions.SHORTCUT_SHUFFLE))
    }

    @Test
    fun `unrelated actions are ignored`() {
        assertNull(shortcutForAction(null))
        assertNull(shortcutForAction(AppActions.OPEN_NOW_PLAYING))
        assertNull(shortcutForAction("android.intent.action.MAIN"))
    }
}
