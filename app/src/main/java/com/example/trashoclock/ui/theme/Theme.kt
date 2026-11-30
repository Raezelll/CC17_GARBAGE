package com.example.trashoclock.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

// Dynamic color isn't used: it would replace the Figma palette
private fun colorScheme(p: AppPalette, dark: Boolean) =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = p.green,
        secondary = p.greenMuted,
        background = p.mint,
        onBackground = p.greenDark,
        surface = p.surface,
        onSurface = p.ink,
        surfaceContainer = p.surface,
        surfaceContainerHigh = p.surface,
        error = p.errorRed,
    )

private val LightScheme = colorScheme(LightPalette, dark = false)
private val DarkScheme = colorScheme(DarkPalette, dark = true)

/** [darkTheme] is the Dark Mode switch in Settings (not the phone's setting). */
@Composable
fun TrashOClockTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPalette provides if (darkTheme) DarkPalette else LightPalette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = Typography,
            content = content
        )
    }
}
