package uz.nodirbek.flashcardsapp.ui.theme

import androidx.compose.ui.graphics.Color

// ── "Ink & Paper" brand palette ──────────────────────────────────────────────────
// Notebook paper + ink indigo, coral accent. Contrast-checked (see docs/UI_REDESIGN_PLAN.md).
// Fd* names are kept so existing screens pick up the new brand without edits;
// new code should use MaterialTheme.colorScheme / TetradTheme.colors instead.

// Light mode
val FdBackground   = Color(0xFFFAF7F2)  // paper
val FdSurface      = Color(0xFFFFFFFF)
val FdSurface2     = Color(0xFFF2EEF7)  // cool paper tint
val FdText         = Color(0xFF1A1726)  // ink
val FdTextSub      = Color(0xFF6B6478)  // 5.3:1 on paper
val FdBorder       = Color(0xFFE4DFEC)

val FdPrimary      = Color(0xFF3D3BF3)  // ink indigo, white text 6.7:1
val FdPrimaryDark  = Color(0xFF2F2DC4)  // 3D lip
val FdPrimaryLight = Color(0xFFE8E6FF)

val FdGreen        = Color(0xFF0A8A5E)  // mint, white 4.4:1 / on dark 4.2:1
val FdGreenDark    = Color(0xFF06603F)
val FdGreenLight   = Color(0xFFE3F7EE)

val FdRed          = Color(0xFFDE4046)  // tomato, white 4.3:1 / on dark 4.3:1
val FdRedDark      = Color(0xFFA8262B)
val FdRedLight     = Color(0xFFFDE8E8)

val FdOrange       = Color(0xFFE8532F)  // coral: streak / accent
val FdOrangeDark   = Color(0xFFB03A1C)
val FdOrangeLight  = Color(0xFFFFEBE3)

val FdPurple       = Color(0xFF7A5AF8)
val FdPurpleDark   = Color(0xFF5B3FD6)

val FdSun          = Color(0xFFFFC53D)  // XP / gold, use ink text
val FdSunDark      = Color(0xFFD99A0F)

// Contrast-safe fills for M3 light roles (white text ≥ 4.5:1)
val FdPrimaryAA    = Color(0xFF3D3BF3)  // 6.7
val FdGreenAA      = Color(0xFF087A52)  // 5.4
val FdRedAA        = Color(0xFFD93A40)  // 4.5
val FdPurpleAA     = Color(0xFF5B3FD6)
val FdCoralAA      = Color(0xFFCC4420)  // 4.8

// Dark mode (ink night)
val FdDarkBackground  = Color(0xFF15131A)
val FdDarkSurface     = Color(0xFF1F1C26)
val FdDarkSurface2    = Color(0xFF2A2633)
val FdDarkText        = Color(0xFFEDEAF5)
val FdDarkTextSub     = Color(0xFFA8A2B5)  // 6.8:1 on surface
val FdDarkBorder      = Color(0xFF3A3545)
val FdDarkPrimary     = Color(0xFF9C9EFF)  // ink text on it 7.7:1
val FdDarkPrimaryLip  = Color(0xFF6C6EE0)
val FdDarkGreen       = Color(0xFF3DD9A0)
val FdDarkGreenLip    = Color(0xFF1FA676)
val FdDarkRed         = Color(0xFFFF7A7E)
val FdDarkRedLip      = Color(0xFFD6484D)
val FdDarkCoral       = Color(0xFFFF8A6B)
val FdDarkCoralLip    = Color(0xFFD65F40)
val FdDarkSun         = Color(0xFFFFD666)
val FdDarkSunLip      = Color(0xFFD9A92E)

// Legacy aliases kept for old code that references them
val Accent500 = FdPrimary
val Neutral900 = FdText
val Neutral200 = FdBorder
val Neutral500 = FdTextSub
val Neutral100 = FdSurface2
val ErrorColor = FdRed
val SuccessColor = FdGreen

/** Мультиплатформенная замена android.graphics.Color.parseColor — только "#RRGGBB"/"#AARRGGBB". */
fun parseHexColor(hex: String): Color {
    val cleaned = hex.removePrefix("#")
    val colorLong = cleaned.toLong(16)
    return if (cleaned.length == 8) Color(colorLong) else Color(0xFF000000L or colorLong)
}
