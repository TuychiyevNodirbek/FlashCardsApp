package uz.nodirbek.flashcardsapp.ui.state

/**
 * Одно «следующее действие» для главной карточки. Вместо карусели баннеров
 * показывается только самое важное на текущий момент.
 */
sealed interface HomeHero {
    val id: String

    /** Серия есть, сегодня ни одного ответа, уже вечер. */
    data class StreakAtRisk(val streak: Int, val dueCount: Int) : HomeHero { override val id = "streak_risk" }
    /** Есть карточки на повтор. */
    data class Review(val reviewCount: Int, val newCount: Int, val minutes: Int) : HomeHero { override val id = "review" }
    /** Повторов нет, есть новые слова. */
    data class NewWords(val newCount: Int, val minutes: Int) : HomeHero { override val id = "new_words" }
    /** Цель дня выполнена или работы нет. */
    data class Done(val reviewedToday: Int, val streak: Int) : HomeHero { override val id = "done" }
    /** Карточек нет совсем. */
    data object Empty : HomeHero { override val id = "empty" }
}

/** С какого часа незакрытая серия считается под угрозой. */
const val STREAK_RISK_HOUR = 18

/** Примерно 8 секунд на карточку. */
fun estimateMinutes(cards: Int): Int = if (cards <= 0) 0 else maxOf(1, (cards * 8 + 59) / 60)

fun pickHomeHero(
    cardCount: Int,
    reviewCount: Int,
    newCount: Int,
    streak: Int,
    reviewedToday: Int,
    hour: Int
): HomeHero {
    if (cardCount == 0) return HomeHero.Empty
    val due = reviewCount + newCount
    if (streak > 0 && reviewedToday == 0 && hour >= STREAK_RISK_HOUR && due > 0)
        return HomeHero.StreakAtRisk(streak, due)
    if (reviewCount > 0) return HomeHero.Review(reviewCount, newCount, estimateMinutes(due))
    if (newCount > 0) return HomeHero.NewWords(newCount, estimateMinutes(newCount))
    return HomeHero.Done(reviewedToday, streak)
}
