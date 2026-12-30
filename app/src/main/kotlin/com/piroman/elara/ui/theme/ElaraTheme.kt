package com.piroman.elara.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography as M3Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

object ElaraTheme {
    val colors: ElaraPalette
        @Composable @ReadOnlyComposable get() = LocalElaraPalette.current
    val type: ElaraTypography
        @Composable @ReadOnlyComposable get() = ElaraType
}

private fun elaraColorScheme(palette: ElaraPalette): ColorScheme =
    (if (palette.isDark) darkColorScheme() else lightColorScheme()).copy(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        secondary = palette.accent,
        onSecondary = palette.onAccent,
        tertiary = palette.accent,
        onTertiary = palette.onAccent,
        background = palette.bg,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.pillFill,
        onSurfaceVariant = palette.textSecondary,
        primaryContainer = palette.accentSoft,
        onPrimaryContainer = palette.accent,
        secondaryContainer = palette.accentSoft,
        onSecondaryContainer = palette.accent,
        outline = palette.divider,
        outlineVariant = palette.divider,
        error = palette.error,
        // Stops Material3 tinting elevated surfaces with the primary hue.
        surfaceTint = Color.Transparent
    )

private val ElaraMaterialTypography = M3Typography(
    displayLarge = ElaraType.display,
    headlineLarge = ElaraType.detailTitle,
    headlineMedium = ElaraType.sectionTitle,
    headlineSmall = ElaraType.sectionTitle,
    titleLarge = ElaraType.sheetTitle,
    titleMedium = ElaraType.rowTitle,
    titleSmall = ElaraType.cardTitle,
    bodyLarge = ElaraType.body,
    bodyMedium = ElaraType.rowSubtitle,
    bodySmall = ElaraType.cardMeta,
    labelLarge = ElaraType.action,
    labelMedium = ElaraType.rowSubtitle,
    labelSmall = ElaraType.pillSmall
)

/**
 * The Elara theme: Light or Dark palette, Inter type, and bar colors matching
 * the active canvas. Follows the phone by default until MainActivity passes the
 * resolved mode.
 */
@Composable
fun ElaraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkElaraPalette else LightElaraPalette
    val colorScheme = elaraColorScheme(palette)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Shell: transparent status bar over the page, chrome nav bar (§3.6).
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = palette.chrome.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !palette.isDark
            controller.isAppearanceLightNavigationBars = !palette.isDark
        }
    }

    CompositionLocalProvider(LocalElaraPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ElaraMaterialTypography,
            content = content
        )
    }
}
