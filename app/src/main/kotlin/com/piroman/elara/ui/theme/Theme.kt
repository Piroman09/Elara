package com.piroman.elara.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** The Material3 view of an Aura [palette]. */
private fun auraColorScheme(palette: AuraPalette, dark: Boolean): ColorScheme =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = AuraAccent,
        onPrimary = AuraOnAccent,
        secondary = AuraAccent,
        onSecondary = AuraOnAccent,
        tertiary = AuraAmbientViolet,
        onTertiary = AuraOnAccent,
        background = palette.bg,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.container,
        onSurfaceVariant = palette.textSecondary,
        primaryContainer = palette.accentSoft,
        onPrimaryContainer = palette.accentText,
        secondaryContainer = palette.accentSoft,
        onSecondaryContainer = palette.accentText,
        outline = palette.outline,
        error = palette.error,
        onError = AuraOnAccent,
        // Stops Material3 tinting elevated surfaces with the primary hue.
        surfaceTint = Color.Transparent
    )

/**
 * The ELARA theme: Light Aura when [darkTheme] is false, Midnight Aura when it
 * is true. It follows the phone by default, until `MainActivity` passes the
 * resolved mode.
 *
 * The status and navigation bars are painted with the active palette's `bg`,
 * and their icon polarity follows the active theme (dark icons on light, light
 * icons on dark) so the clock and battery stay visible.
 */
@Composable
fun AuraSonicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkAuraPalette else LightAuraPalette
    val colorScheme = auraColorScheme(palette, darkTheme)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Matches the app background exactly; readable where edge-to-edge
            // does not make the bars fully transparent.
            window.statusBarColor = palette.bg.toArgb()
            window.navigationBarColor = palette.bg.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            // true = dark icons, for the light canvas.
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalAuraPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
