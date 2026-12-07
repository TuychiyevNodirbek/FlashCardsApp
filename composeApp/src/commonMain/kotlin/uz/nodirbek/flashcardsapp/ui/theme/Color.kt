package uz.nodirbek.flashcardsapp.ui.theme

import androidx.compose.ui.graphics.Color

// ── "Paper" palette: warm cream paper + terracotta accent ────────────────────────
// Light mode
val FdBackground   = Color(0xFFFAF7F2)
val FdSurface      = Color(0xFFFFFDF9)
val FdSurface2     = Color(0xFFF3EEE6)
val FdText         = Color(0xFF2B2620)
val FdTextSub      = Color(0xFF6B6157)  // 5.2:1 on surface2 (was 7A7064, 4.2:1)
val FdBorder       = Color(0xFFE6DED2)

val FdPrimary      = Color(0xFFC2562E)
val FdPrimaryDark  = Color(0xFF9E4322)
val FdPrimaryLight = Color(0xFFFBEDE6)

val FdGreen        = Color(0xFF23B26D)
val FdGreenDark    = Color(0xFF1A8A52)
val FdGreenLight   = Color(0xFFE8F8F0)

val FdRed          = Color(0xFFFF4B4B)
val FdRedDark      = Color(0xFFCC2A2A)
val FdRedLight     = Color(0xFFFFF0F0)

val FdOrange       = Color(0xFFFF9600)
val FdOrangeDark   = Color(0xFFCC7200)
val FdOrangeLight  = Color(0xFFFFF4E5)

val FdPurple       = Color(0xFF8F6CF6)
val FdPurpleDark   = Color(0xFF6A4FCC)

// Contrast-safe fills for light-mode M3 roles (white text ≥ 4.5:1).
// Fd* accents above stay bright because screens still use them in both modes.
val FdPrimaryAA    = Color(0xFFB54C25)  // 5.2:1
val FdGreenAA      = Color(0xFF177F4B)  // 5.0:1
val FdRedAA        = Color(0xFFD63A3A)  // 4.6:1
val FdPurpleAA     = Color(0xFF6A4FCC)  // 5.9:1

// Dark mode (updated for contrast 4.5:1+)
val FdDarkBackground  = Color(0xFF1C1A17)
val FdDarkSurface     = Color(0xFF262320)  // Updated from #1A1A22
val FdDarkSurface2    = Color(0xFF2F2B27)  // Updated to match new surface
val FdDarkText        = Color(0xFFEAE6DF)  // Updated from #EEEEEF8 (spec: #EAE6DF)
val FdDarkTextSub     = Color(0xFFA39C92)  // Updated for better contrast
val FdDarkBorder      = Color(0xFF3A352F)  // Updated from #2A2A36 (spec: #302D25)
val FdDarkPrimary     = Color(0xFFF08A5D)  // Updated for better visibility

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
