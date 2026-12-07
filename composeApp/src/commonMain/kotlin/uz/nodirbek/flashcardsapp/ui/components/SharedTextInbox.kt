package uz.nodirbek.flashcardsapp.ui.components

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Текст, присланный в приложение через «Поделиться» (Android ACTION_SEND).
 * Платформа кладёт текст сюда, App открывает экран импорта, экран забирает текст через [consume].
 * iOS: TODO — Share Extension пока не реализован.
 */
object SharedTextInbox {
    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending.asStateFlow()

    fun offer(text: String) {
        if (text.isNotBlank()) _pending.value = text
    }

    fun consume(): String? = _pending.value.also { _pending.value = null }
}
