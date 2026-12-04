package uz.nodirbek.flashcardsapp.data.quests

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import uz.nodirbek.flashcardsapp.analytics.Analytics
import uz.nodirbek.flashcardsapp.shared.data.local.PreferencesDataStore
import uz.nodirbek.flashcardsapp.shared.scheduler.RateCardUseCase

/** Прогресс заданий за один день. */
data class QuestProgress(
    val date: String,
    val units: Int = 0,
    val words: Int = 0,
    val perfectUnits: Int = 0,
    val bonusGiven: Boolean = false
) {
    val quests: List<Quest>
        get() = listOf(
            Quest("unit", "Пройти юнит", units, UNITS_GOAL),
            Quest("words", "Выучить $WORDS_GOAL слов", words, WORDS_GOAL),
            Quest("perfect", "Юнит без ошибок", perfectUnits, PERFECT_GOAL)
        )
    val allDone: Boolean get() = quests.all { it.completed }

    companion object {
        const val UNITS_GOAL = 1
        const val WORDS_GOAL = 20
        const val PERFECT_GOAL = 1
        const val BONUS_XP = 30L
    }
}

data class Quest(val id: String, val title: String, val done: Int, val goal: Int) {
    val completed: Boolean get() = done >= goal
    val fraction: Float get() = (done.toFloat() / goal).coerceIn(0f, 1f)
}

/**
 * Три задания на день, прогресс копится при завершении юнита.
 * Когда выполнены все три — один раз за день начисляется бонус XP.
 * Состояние хранится строкой «дата|юниты|слова|идеальные|бонус»; чужой день считается пустым.
 */
class DailyQuests(private val preferences: PreferencesDataStore) {

    val progress: Flow<QuestProgress> = preferences.questState.map { parse(it) }

    /** Записывает завершённый юнит. @return начисленный бонус XP (0, если бонуса не было). */
    suspend fun recordUnit(correct: Int, total: Int): Long {
        var bonus = 0L
        preferences.updateQuestState { raw ->
            val p = parse(raw)
            val perfect = total > 0 && correct == total
            var next = p.copy(
                units = p.units + 1,
                words = p.words + total,
                perfectUnits = p.perfectUnits + if (perfect) 1 else 0
            )
            if (next.allDone && !next.bonusGiven) {
                next = next.copy(bonusGiven = true)
                bonus = QuestProgress.BONUS_XP
            }
            encode(next)
        }
        if (bonus > 0) {
            preferences.addXp(bonus)
            Analytics.log("daily_quests_complete", "bonus_xp" to bonus)
        }
        return bonus
    }

    private fun parse(raw: String?): QuestProgress {
        val today = RateCardUseCase.getTodayDate()
        val parts = raw?.split('|') ?: return QuestProgress(today)
        if (parts.size < 5 || parts[0] != today) return QuestProgress(today)
        return QuestProgress(
            date = today,
            units = parts[1].toIntOrNull() ?: 0,
            words = parts[2].toIntOrNull() ?: 0,
            perfectUnits = parts[3].toIntOrNull() ?: 0,
            bonusGiven = parts[4] == "1"
        )
    }

    private fun encode(p: QuestProgress) =
        "${p.date}|${p.units}|${p.words}|${p.perfectUnits}|${if (p.bonusGiven) 1 else 0}"
}
