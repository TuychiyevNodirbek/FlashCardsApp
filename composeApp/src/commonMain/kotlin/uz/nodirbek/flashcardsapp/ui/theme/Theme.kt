package uz.nodirbek.flashcardsapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// True when the APP theme (user preference, not just system) is dark.
val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val LightColors = lightColorScheme(
    primary         = FdPrimary,
    onPrimary       = Color.White,
    primaryContainer = FdPrimaryLight,
    secondary       = FdGreen,
    onSecondary     = Color.White,
    tertiary        = FdPurple,
    onTertiary      = Color.White,
    background      = FdBackground,
    onBackground    = FdText,
    surface         = FdSurface,
    onSurface       = FdText,
    surfaceVariant  = FdSurface2,
    onSurfaceVariant = FdTextSub,
    outline         = FdBorder,
    error           = FdRed,
    onError         = Color.White
)

private val DarkColors = darkColorScheme(
    primary         = FdDarkPrimary,
    onPrimary       = Color(0xFF1C1A17),  // dark text on light terracotta
    primaryContainer = Color(0xFF4A2A1C),
    secondary       = Color(0xFF4FD897),  // Lighter green for dark mode
    onSecondary     = FdDarkText,
    tertiary        = Color(0xFFA78BFA),
    onTertiary      = FdDarkText,
    background      = FdDarkBackground,
    onBackground    = FdDarkText,
    surface         = FdDarkSurface,
    onSurface       = FdDarkText,
    surfaceVariant  = FdDarkSurface2,
    onSurfaceVariant = FdDarkTextSub,
    outline         = FdDarkBorder,
    error           = Color(0xFFFF8F8F),
    onError         = FdDarkText
)

/**
 * Material You colour scheme from the system wallpaper (Android 12+).
 * Returns null where unsupported (older Android, iOS) — caller falls back to the paper palette.
 */
@Composable
expect fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme?

/** Whether this device can produce Material You colours (to show/hide the setting). */
expect val isDynamicColorSupported: Boolean

@Composable
fun FlashCardsAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = (if (dynamicColor) platformDynamicColorScheme(darkTheme) else null)
        ?: if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            content = content
        )
    }
}
