package uz.nodirbek.flashcardsapp.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * "Tetrad" design-system tokens (Ink & Paper brand).
 * Screens should take colours, shapes, spacing and timings from here
 * instead of hardcoding values.
 */

/** One semantic colour role for a tactile 3D component: fill, content on it, its "lip", soft container. */
@Immutable
data class ToneColors(
    val base: Color,
    val onBase: Color,
    val lip: Color,
    val container: Color,
    val onContainer: Color,
)

@Immutable
data class TetradColors(
    val primary: ToneColors,
    val accent: ToneColors,   // coral: streaks, highlights, secondary CTA
    val success: ToneColors,
    val danger: ToneColors,
    val xp: ToneColors,       // sun / gold
    val neutral: ToneColors,  // secondary (white) buttons
    val disabled: ToneColors,
)

val LightTetradColors = TetradColors(
    primary  = ToneColors(FdPrimaryAA, Color.White, FdPrimaryDark, FdPrimaryLight, Color(0xFF1B1A7A)),
    accent   = ToneColors(FdCoralAA, Color.White, Color(0xFF9C3015), FdOrangeLight, Color(0xFF5C1D0A)),
    success  = ToneColors(FdGreenAA, Color.White, Color(0xFF05593B), FdGreenLight, Color(0xFF053D28)),
    danger   = ToneColors(FdRedAA, Color.White, FdRedDark, FdRedLight, Color(0xFF6B1216)),
    xp       = ToneColors(FdSun, FdText, FdSunDark, Color(0xFFFFF6DB), Color(0xFF5C4200)),
    neutral  = ToneColors(Color.White, FdText, Color(0xFFD9D3E3), FdSurface2, FdText),
    disabled = ToneColors(Color(0xFFE9E5EF), Color(0xFF9C96A8), Color(0xFFD6D1DE), Color(0xFFF2EFF5), Color(0xFF9C96A8)),
)

val DarkTetradColors = TetradColors(
    primary  = ToneColors(FdDarkPrimary, FdDarkBackground, FdDarkPrimaryLip, Color(0xFF2B2A6B), Color(0xFFE0E0FF)),
    accent   = ToneColors(FdDarkCoral, FdDarkBackground, FdDarkCoralLip, Color(0xFF4A2014), Color(0xFFFFD9CC)),
    success  = ToneColors(FdDarkGreen, FdDarkBackground, FdDarkGreenLip, Color(0xFF0E3D2B), Color(0xFFB4F2D8)),
    danger   = ToneColors(FdDarkRed, FdDarkBackground, FdDarkRedLip, Color(0xFF4F1A1C), Color(0xFFFFDADA)),
    xp       = ToneColors(FdDarkSun, FdDarkBackground, FdDarkSunLip, Color(0xFF3D3214), Color(0xFFFFE9A8)),
    neutral  = ToneColors(FdDarkSurface2, FdDarkText, Color(0xFF110F15), FdDarkSurface, FdDarkText),
    disabled = ToneColors(Color(0xFF2A2633), Color(0xFF6E687A), Color(0xFF1A1820), FdDarkSurface, Color(0xFF6E687A)),
)

val LocalTetradColors = staticCompositionLocalOf { LightTetradColors }

object TetradTheme {
    val colors: TetradColors
        @Composable @ReadOnlyComposable get() = LocalTetradColors.current
}

/** Shape scale: 5 radii (replaces the 14 ad-hoc radii found by the audit). */
val TetradShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small      = RoundedCornerShape(8.dp),
    medium     = RoundedCornerShape(12.dp),
    large      = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** 4dp grid. */
object Spacing {
    val xxs = 4.dp; val xs = 8.dp; val sm = 12.dp; val md = 16.dp
    val lg = 20.dp; val xl = 24.dp; val xxl = 32.dp; val xxxl = 48.dp
    val screen = 20.dp
}

object Sizes {
    val buttonLarge = 56.dp; val buttonMedium = 48.dp; val buttonSmall = 40.dp
    val minTouch = 48.dp; val icon = 24.dp; val iconSmall = 20.dp
    val lip = 4.dp
}

object Motion {
    const val SHORT = 150; const val MEDIUM = 250; const val LONG = 400
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}
