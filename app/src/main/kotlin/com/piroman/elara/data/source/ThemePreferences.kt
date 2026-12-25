package com.piroman.elara.data.source

import android.content.Context
import com.piroman.elara.data.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The theme-mode preference persisted in `elara_settings`; not read by playback.
 * The default is written as `ThemeMode.SYSTEM.name` so the key and the enum
 * cannot drift.
 */
class ThemePreferences private constructor(context: Context) {

    companion object {
        private const val PREFS = "elara_settings"
        private const val KEY_MODE = "theme_mode"

        @Volatile private var instance: ThemePreferences? = null

        fun getInstance(context: Context): ThemePreferences =
            instance ?: synchronized(this) {
                instance ?: ThemePreferences(context.applicationContext)
                    .also { instance = it }
            }
    }

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _mode = MutableStateFlow(
        ThemeMode.fromNameOrDefault(prefs.getString(KEY_MODE, ThemeMode.SYSTEM.name))
    )
    val mode: StateFlow<ThemeMode> = _mode

    fun setMode(value: ThemeMode) {
        prefs.edit().putString(KEY_MODE, value.name).apply()
        _mode.value = value
    }
}
