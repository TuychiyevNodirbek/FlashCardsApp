package uz.nodirbek.flashcardsapp.ui.state

import kotlinx.datetime.LocalDate

/** Контекстная подсказка с крестиком: не больше одной на экран. */
enum class HomeTip(val id: String) {
    REMINDER("reminder"),
    LEVEL_UP("level_up"),
    IMPORT("import"),
    PLACEMENT("placement")
}

/** Закрытая подсказка не возвращается столько дней. */
const val TIP_SNOOZE_DAYS = 7

/** До уровня осталось не больше стольких XP — показываем «почти уровень». */
const val LEVEL_TIP_XP = 30

fun isTipSnoozed(tip: HomeTip, dismissals: Map<String, String>, today: String): Boolean {
    val at = dismissals[tip.id] ?: return false
    return runCatching {
        LocalDate.parse(today).toEpochDays() - LocalDate.parse(at).toEpochDays() < TIP_SNOOZE_DAYS
    }.getOrDefault(false)
}

/** Подсказка для главной: напоминания → почти уровень → импорт. */
fun pickHomeTip(
    cardCount: Int,
    reminderEnabled: Boolean,
    xp: Long,
    reviewedToday: Int,
    dismissals: Map<String, String>,
    today: String
): HomeTip? {
    if (cardCount == 0) return null // главная карточка уже ведёт в импорт
    val xpLeft = 100 - (xp % 100).toInt()
    return listOfNotNull(
        HomeTip.REMINDER.takeIf { !reminderEnabled && reviewedToday > 0 },
        HomeTip.LEVEL_UP.takeIf { xpLeft <= LEVEL_TIP_XP },
        HomeTip.IMPORT
    ).firstOrNull { !isTipSnoozed(it, dismissals, today) }
}
