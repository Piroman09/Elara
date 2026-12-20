package com.piroman.elara.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * The light Aura scheme. There is deliberately no dark variant in this pass:
 * a dark Aura palette is a later follow-up, not a system-theme branch.
 */
private val LightColorScheme = lightColorScheme(
    primary = AuraAccent,
    onPrimary = AuraOnAccent,
    secondary = AuraAccent,
    onSecondary = AuraOnAccent,
    tertiary = AuraAmbientViolet,
    onTertiary = AuraOnAccent,
    background = AuraBg,
    onBackground = AuraTextPrimary,
    surface = AuraSurface,
    onSurface = AuraTextPrimary,
    surfaceVariant = AuraContainer,
    onSurfaceVariant = AuraTextSecondary,
    primaryContainer = AuraAccentSoft,
    onPrimaryContainer = AuraAccentText,
    secondaryContainer = AuraAccentSoft,
    onSecondaryContainer = AuraAccentText,
    outline = AuraOutline,
    error = AuraError,
    onError = AuraOnAccent,
    // Stops Material3 tinting elevated surfaces with the primary hue.
    surfaceTint = Color.Transparent
)

/**
 * ELARA is light-only: one scheme, the Aura light one.
 *
 * The status and navigation bars are painted [AuraBg] with **dark icons**
 * (`isAppearanceLightStatusBars = true`) so the clock and battery stay visible
 * on the warm off-white canvas. There is no `isSystemInDarkTheme()` branch —
 * the system setting must not change the app's colours in this pass.
 */
@Composable
fun AuraSonicTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Matches the app background exactly; readable where edge-to-edge
            // does not make the bars fully transparent.
            window.statusBarColor = AuraBg.toArgb()
            window.navigationBarColor = AuraBg.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            // true = dark icons, for the light Aura canvas.
            controller.isAppearanceLightStatusBars = true
            controller.isAppearanceLightNavigationBars = true
        }
    }

    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        content = content
    )
}
