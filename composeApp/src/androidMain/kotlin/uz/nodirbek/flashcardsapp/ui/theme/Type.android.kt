package uz.nodirbek.flashcardsapp.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import uz.nodirbek.flashcardsapp.composeapp.R

private val provider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

// Brand display face = Onest (Cyrillic-first). Symbol name kept to avoid touching 300+ call sites.
actual val OutfitFamily: FontFamily = FontFamily(
    Font(GoogleFont("Onest"), provider, FontWeight.Normal),
    Font(GoogleFont("Onest"), provider, FontWeight.Medium),
    Font(GoogleFont("Onest"), provider, FontWeight.SemiBold),
    Font(GoogleFont("Onest"), provider, FontWeight.Bold),
    Font(GoogleFont("Onest"), provider, FontWeight.ExtraBold),
    Font(GoogleFont("Onest"), provider, FontWeight.Black)
)

actual val InterFamily: FontFamily = FontFamily(
    Font(GoogleFont("Inter"), provider, FontWeight.Normal),
    Font(GoogleFont("Inter"), provider, FontWeight.Medium),
    Font(GoogleFont("Inter"), provider, FontWeight.SemiBold)
)
