package com.piroman.elara.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** Pins the theme-mode labels, tolerant parsing and dark-resolution contract. */
class ThemeModeTest {

    @Test
    fun `default and unknown names fall back to System`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromNameOrDefault(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromNameOrDefault(""))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromNameOrDefault("garbage"))
        for (mode in ThemeMode.entries) {
            assertEquals(mode, ThemeMode.fromNameOrDefault(mode.name))
        }
    }

    @Test
    fun `labels match the settings segmented control`() {
        assertEquals(listOf("System", "Light", "Dark"), ThemeMode.entries.map { it.label })
    }

    @Test
    fun `resolution honors the phone flag only in System mode`() {
        assertEquals(true, ThemeMode.SYSTEM.isDark(systemInDark = true))
        assertEquals(false, ThemeMode.SYSTEM.isDark(systemInDark = false))
        assertEquals(false, ThemeMode.LIGHT.isDark(systemInDark = true))
        assertEquals(false, ThemeMode.LIGHT.isDark(systemInDark = false))
        assertEquals(true, ThemeMode.DARK.isDark(systemInDark = true))
        assertEquals(true, ThemeMode.DARK.isDark(systemInDark = false))
    }
}
