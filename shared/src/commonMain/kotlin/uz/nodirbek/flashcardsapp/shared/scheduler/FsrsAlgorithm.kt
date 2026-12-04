package uz.nodirbek.flashcardsapp.shared.scheduler

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import uz.nodirbek.flashcardsapp.shared.model.Card
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * FSRS-5 (Free Spaced Repetition Scheduler) — предсказывает вероятность вспомнить карточку
 * (retrievability) на основе "прочности" памяти (stability) и сложности карточки (difficulty),
 * и выбирает следующий интервал так, чтобы к моменту повторения retrievability была около
 * [REQUEST_RETENTION]. Точнее классического SM-2, т.к. учитывает фактическое время, прошедшее
 * с последнего повторения, а не только номер повторения.
 *
 * Все формулы и веса — одной версии, FSRS-5 (open-spaced-repetition): степенная кривая забывания
 * R = (1 + FACTOR·t/S)^DECAY, DECAY = −0.5, FACTOR = 19/81, и 19 весов w0..w18, где w17/w18 —
 * краткосрочная стабильность для повторов в тот же день.
 */
class FsrsAlgorithm(
    private val requestRetention: Double = 0.9,
    private val w: DoubleArray = DEFAULT_WEIGHTS
) : SpacedRepetitionAlgorithm {

    override fun rate(card: Card, quality: Int, todayDate: String): Card {
        val grade = quality + 1 // FSRS: 1=Again, 2=Hard, 3=Good, 4=Easy

        val isFirstReview = card.lastReviewed == null
        val elapsedDays = if (isFirstReview) 0 else daysBetween(card.lastReviewed!!, todayDate).coerceAtLeast(0)

        val newDifficulty: Double
        val newStability: Double

        if (isFirstReview) {
            newDifficulty = initDifficulty(grade)
            newStability = initStability(grade)
        } else {
            val oldStability = card.stability.toDouble().coerceAtLeast(0.1)
            val oldDifficulty = card.difficulty.toDouble().let { if (it <= 0.0) initDifficulty(3) else it }
            val retrievability = retrievability(elapsedDays, oldStability)

            newDifficulty = nextDifficulty(oldDifficulty, grade)
            newStability = if (elapsedDays == 0) {
                // Повтор в тот же день (после «Забыл» или повторного показа): FSRS-5 short-term.
                shortTermStability(oldStability, grade)
            } else if (grade == 1) {
                nextForgetStability(oldDifficulty, oldStability, retrievability)
            } else {
                nextRecallStability(oldDifficulty, oldStability, retrievability, grade)
            }
        }

        val intervalDays = nextIntervalDays(newStability)
        val newDueDate = RateCardUseCase.addDays(todayDate, intervalDays)

        return card.copy(
            reps = card.reps + 1,
            interval = intervalDays,
            dueDate = newDueDate,
            lastReviewed = todayDate,
            lapses = if (grade == 1) card.lapses + 1 else card.lapses,
            stability = newStability.toFloat(),
            difficulty = newDifficulty.toFloat()
        ).let {
            // При "Забыл" карточка уходит на сегодня, как и в SM-2, но stability/difficulty
            // из FSRS сохраняются — они отражают долгосрочную память, а не сбрасываются.
            if (grade == 1) it.copy(interval = 0, dueDate = todayDate, reps = 0) else it
        }
    }

    // --- FSRS formulas ---

    private fun initStability(grade: Int): Double = w[grade - 1].coerceAtLeast(0.1)

    private fun initDifficulty(grade: Int): Double =
        (w[4] - exp(w[5] * (grade - 1)) + 1).coerceIn(1.0, 10.0)

    private fun nextDifficulty(oldDifficulty: Double, grade: Int): Double {
        val delta = -w[6] * (grade - 3)
        val d = oldDifficulty + delta * (10 - oldDifficulty) / 9
        val meanReversionTarget = initDifficulty(4)
        return (w[7] * meanReversionTarget + (1 - w[7]) * d).coerceIn(1.0, 10.0)
    }

    private fun retrievability(elapsedDays: Int, stability: Double): Double =
        (1 + FACTOR * elapsedDays / stability).pow(DECAY)

    private fun shortTermStability(stability: Double, grade: Int): Double =
        (stability * exp(w[17] * (grade - 3 + w[18]))).coerceAtLeast(0.1)

    private fun nextRecallStability(difficulty: Double, stability: Double, retrievability: Double, grade: Int): Double {
        val hardPenalty = if (grade == 2) w[15] else 1.0
        val easyBonus = if (grade == 4) w[16] else 1.0
        val factor = exp(w[8]) *
            (11 - difficulty) *
            stability.pow(-w[9]) *
            (exp((1 - retrievability) * w[10]) - 1) *
            hardPenalty * easyBonus
        return stability * (1 + factor)
    }

    private fun nextForgetStability(difficulty: Double, stability: Double, retrievability: Double): Double {
        val longTerm = w[11] *
            difficulty.pow(-w[12]) *
            ((stability + 1).pow(w[13]) - 1) *
            exp((1 - retrievability) * w[14])
        // FSRS-5: после забывания стабильность не может вырасти выше S / e^(w17·w18).
        val cap = stability / exp(w[17] * w[18])
        return minOf(longTerm, cap).coerceAtLeast(0.1)
    }

    private fun nextIntervalDays(stability: Double): Int {
        val days = stability / FACTOR * (requestRetention.pow(1.0 / DECAY) - 1.0)
        return days.roundToInt().coerceIn(1, 36500)
    }

    private fun daysBetween(fromDate: String, toDate: String): Int {
        val a = LocalDate.parse(fromDate)
        val b = LocalDate.parse(toDate)
        return a.daysUntil(b)
    }

    companion object {
        const val DECAY = -0.5
        const val FACTOR = 19.0 / 81.0 // так, чтобы R(t = S) = 0.9

        /** Дефолтные веса FSRS-5 (w0..w18). */
        val DEFAULT_WEIGHTS = doubleArrayOf(
            0.40255, 1.18385, 3.173, 15.69105, 7.1949, 0.5345, 1.4604, 0.0046, 1.54575,
            0.1192, 1.01925, 1.9395, 0.11, 0.29605, 2.2698, 0.2315, 2.9898, 0.51655, 0.6621
        )
    }
}
