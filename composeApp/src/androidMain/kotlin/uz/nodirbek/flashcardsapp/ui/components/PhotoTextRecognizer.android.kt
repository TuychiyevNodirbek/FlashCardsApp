package uz.nodirbek.flashcardsapp.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

// TODO: распознавание фото — отдельная задача.
private object UnavailablePhotoTextRecognizer : PhotoTextRecognizer {
    override val isAvailable: Boolean = false
    override fun launch() = Unit
}

@Composable
actual fun rememberPhotoTextRecognizer(onResult: (PhotoTextOutcome) -> Unit): PhotoTextRecognizer =
    remember { UnavailablePhotoTextRecognizer }
