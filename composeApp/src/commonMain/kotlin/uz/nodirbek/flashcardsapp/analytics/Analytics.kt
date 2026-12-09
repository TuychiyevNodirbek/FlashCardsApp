package uz.nodirbek.flashcardsapp.analytics

/** Платформенный приёмник событий (Firebase на Android, пока no-op на iOS). */
fun interface AnalyticsBackend {
    fun logEvent(name: String, params: Map<String, Any>)

    /** Свойство пользователя для разрезов в отчётах (≤ 24 символа в имени, ≤ 36 в значении). */
    fun setUserProperty(name: String, value: String?) {}
}

/**
 * Глобальная точка логирования событий. Бэкенд ставится один раз при старте
 * (MainActivity), общий код вызывает только [log] и не зависит от Firebase.
 * Имена событий/параметров: snake_case, ≤ 40 символов (ограничение Firebase).
 */
object Analytics {
    @kotlin.concurrent.Volatile
    var backend: AnalyticsBackend = AnalyticsBackend { _, _ -> }

    fun log(name: String, vararg params: Pair<String, Any>) {
        runCatching { backend.logEvent(name, params.toMap()) }
    }

    fun setUserProperty(name: String, value: String?) {
        runCatching { backend.setUserProperty(name, value) }
    }
}

object AnalyticsUserProps {
    const val CEFR_LEVEL = "cefr_level"
    const val TRANSLATION_LANG = "translation_lang"
    const val LEARNING_GOAL = "learning_goal"
}

object AnalyticsEvents {
    const val ONBOARDING_COMPLETE = "onboarding_complete"
    const val HOME_HERO_SHOWN = "home_hero_shown"
    const val HOME_HERO_CLICKED = "home_hero_clicked"
    const val TIP_CLICKED = "tip_clicked"
    const val TIP_DISMISSED = "tip_dismissed"
    const val DECK_CREATED = "deck_created"
    const val DECK_IMPORTED = "deck_imported"
    const val IMPORT_STARTED = "import_started"
    const val IMPORT_PREVIEW_SHOWN = "import_preview_shown"
    const val IMPORT_CONFIRMED = "import_confirmed"
    const val IMPORT_UNDONE = "import_undone"
    const val IMPORT_FAILED = "import_failed"
    const val DECK_SHARED = "deck_shared"
    const val UNIT_COMPLETE = "unit_complete"
    const val UNIT_STARTED = "unit_started"
    const val UNIT_LESSON_COMPLETE = "unit_lesson_complete"
    const val UNIT_EXITED = "unit_exited"
    const val UNIT_CANT_LISTEN = "unit_cant_listen"
    const val SESSION_COMPLETE = "session_complete"
    const val STREAK_DAY = "streak_day"
    const val ACHIEVEMENT_UNLOCKED = "achievement_unlocked"
    const val PLACEMENT_STARTED = "placement_started"
    const val PLACEMENT_COMPLETE = "placement_complete"
    const val PLACEMENT_ABANDONED = "placement_abandoned"
    const val ONBOARDING_STEP = "onboarding_step"
    const val SESSION_START = "session_start"
    const val SESSION_ABANDONED = "session_abandoned"
    const val COURSE_SELECTED = "course_selected"
}
