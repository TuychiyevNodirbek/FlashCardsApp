package uz.nodirbek.flashcardsapp.analytics

/** Платформенный приёмник событий (Firebase на Android, пока no-op на iOS). */
fun interface AnalyticsBackend {
    fun logEvent(name: String, params: Map<String, Any>)
}

/**
 * Глобальная точка логирования событий. Бэкенд ставится один раз при старте
 * (MainActivity), общий код вызывает только [log] и не зависит от Firebase.
 * Имена событий/параметров: snake_case, ≤ 40 символов (ограничение Firebase).
 */
object Analytics {
    @Volatile
    var backend: AnalyticsBackend = AnalyticsBackend { _, _ -> }

    fun log(name: String, vararg params: Pair<String, Any>) {
        runCatching { backend.logEvent(name, params.toMap()) }
    }
}

object AnalyticsEvents {
    const val ONBOARDING_COMPLETE = "onboarding_complete"
    const val DECK_CREATED = "deck_created"
    const val DECK_IMPORTED = "deck_imported"
    const val DECK_SHARED = "deck_shared"
    const val UNIT_COMPLETE = "unit_complete"
    const val SESSION_COMPLETE = "session_complete"
    const val STREAK_DAY = "streak_day"
    const val ACHIEVEMENT_UNLOCKED = "achievement_unlocked"
    const val PLACEMENT_STARTED = "placement_started"
    const val PLACEMENT_COMPLETE = "placement_complete"
}
