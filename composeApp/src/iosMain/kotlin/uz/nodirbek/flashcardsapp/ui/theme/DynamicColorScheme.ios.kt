package uz.nodirbek.flashcardsapp.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

actual val isDynamicColorSupported: Boolean = false

@Composable
actual fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme? = null
