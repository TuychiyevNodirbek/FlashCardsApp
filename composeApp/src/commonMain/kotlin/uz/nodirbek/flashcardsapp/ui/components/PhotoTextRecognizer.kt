package uz.nodirbek.flashcardsapp.ui.components

import androidx.compose.runtime.Composable

/**
 * Распознавание текста со снимка (страница учебника, список слов) для импорта.
 * Результат идёт в тот же предпросмотр, что и вставленный текст.
 *
 * TODO: реализация — отдельная задача (Android: ML Kit Text Recognition, iOS: Vision).
 * Пока на обеих платформах [isAvailable] = false, и экран показывает «Скоро».
 */
interface PhotoTextRecognizer {
    val isAvailable: Boolean
    fun launch()
}

sealed interface PhotoTextOutcome {
    data class Text(val content: String) : PhotoTextOutcome
    data class Error(val message: String) : PhotoTextOutcome
}

@Composable
expect fun rememberPhotoTextRecognizer(onResult: (PhotoTextOutcome) -> Unit): PhotoTextRecognizer
