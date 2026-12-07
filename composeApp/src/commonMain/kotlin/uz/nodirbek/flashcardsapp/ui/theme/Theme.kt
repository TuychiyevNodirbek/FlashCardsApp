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
    primary = FdPrimaryAA, onPrimary = Color.White,
    primaryContainer = FdPrimaryLight, onPrimaryContainer = Color(0xFF1B1A7A),
    secondary = FdGreenAA, onSecondary = Color.White,
    secondaryContainer = FdGreenLight, onSecondaryContainer = Color(0xFF053D28),
    tertiary = FdCoralAA, onTertiary = Color.White,
    tertiaryContainer = FdOrangeLight, onTertiaryContainer = Color(0xFF5C1D0A),
    error = FdRedAA, onError = Color.White,
    errorContainer = FdRedLight, onErrorContainer = Color(0xFF6B1216),
    background = FdBackground, onBackground = FdText,
    surface = FdSurface, onSurface = FdText,
    surfaceVariant = FdSurface2, onSurfaceVariant = FdTextSub,
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFCFAF7),
    surfaceContainer = Color(0xFFF6F3F8), surfaceContainerHigh = FdSurface2,
    surfaceContainerHighest = Color(0xFFE9E4F0),
    outline = Color(0xFF8E879B), outlineVariant = FdBorder,
    inverseSurface = Color(0xFF2A2633), inverseOnSurface = Color(0xFFEDEAF5),
    inversePrimary = FdDarkPrimary, scrim = Color.Black
)

private val DarkColors = darkColorScheme(
    primary = FdDarkPrimary, onPrimary = FdDarkBackground,
    primaryContainer = Color(0xFF2B2A6B), onPrimaryContainer = Color(0xFFE0E0FF),
    secondary = FdDarkGreen, onSecondary = Color(0xFF052A1C),
    secondaryContainer = Color(0xFF0E3D2B), onSecondaryContainer = Color(0xFFB4F2D8),
    tertiary = FdDarkCoral, onTertiary = Color(0xFF3A1206),
    tertiaryContainer = Color(0xFF4A2014), onTertiaryContainer = Color(0xFFFFD9CC),
    error = FdDarkRed, onError = Color(0xFF3D0A0C),
    errorContainer = Color(0xFF4F1A1C), onErrorContainer = Color(0xFFFFDADA),
    background = FdDarkBackground, onBackground = FdDarkText,
    surface = FdDarkSurface, onSurface = FdDarkText,
    surfaceVariant = FdDarkSurface2, onSurfaceVariant = FdDarkTextSub,
    surfaceContainerLowest = Color(0xFF100E14), surfaceContainerLow = Color(0xFF1A1820),
    surfaceContainer = FdDarkSurface, surfaceContainerHigh = FdDarkSurface2,
    surfaceContainerHighest = Color(0xFF353040),
    outline = Color(0xFF7D768A), outlineVariant = FdDarkBorder,
    inverseSurface = FdDarkText, inverseOnSurface = Color(0xFF2A2633),
    inversePrimary = FdPrimary, scrim = Color.Black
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
    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalTetradColors provides if (darkTheme) DarkTetradColors else LightTetradColors
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            shapes = TetradShapes,
            content = content
        )
    }
}
