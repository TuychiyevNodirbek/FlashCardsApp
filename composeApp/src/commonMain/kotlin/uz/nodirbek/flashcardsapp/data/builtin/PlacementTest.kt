package uz.nodirbek.flashcardsapp.data.builtin

/** Один вопрос теста: английское слово и 4 варианта перевода. */
data class PlacementQuestion(
    val levelIndex: Int,
    val word: String,
    val options: List<String>,
    val correct: Int
)

/**
 * Тест на уровень: по [PER_LEVEL] слов с каждого уровня, от лёгкого к сложному.
 * Рекомендация — число сданных уровней (сдан = не меньше [PASS_SHARE] верных),
 * а не «первый проваленный»: одна случайная осечка на раннем уровне не занижает результат.
 * Неправильные варианты подбираются той же части речи и похожей длины, чтобы ответ
 * нельзя было угадать по форме.
 */
object PlacementTest {
    const val PER_LEVEL = 4
    private const val PASS_SHARE = 0.75

    suspend fun build(lang: TranslationLang, random: kotlin.random.Random = kotlin.random.Random): List<PlacementQuestion> =
        BuiltInDecks.levels.flatMapIndexed { levelIndex, deck ->
            val words = BuiltInDecks.words(deck, lang)
                // Однословные пункты: так тест проверяет словарь, а не угадывание по длине фразы.
                .filter { (en, tr) -> ' ' !in en && tr.length <= 40 }
                .distinctBy { it.second }
            val picked = words.shuffled(random).take(PER_LEVEL)
            picked.map { (en, tr) ->
                val wrong = pickDistractors(tr, words.map { it.second }, random)
                val options = (wrong + tr).shuffled(random)
                PlacementQuestion(levelIndex, en, options, options.indexOf(tr))
            }
        }

    /**
     * @param correctByLevel сколько правильных ответов на каждом уровне (не пройденные из-за
     *   ранней остановки уровни = 0). Возвращает индекс рекомендуемого уровня.
     */
    fun recommend(correctByLevel: IntArray): Int {
        val need = kotlin.math.ceil(PER_LEVEL * PASS_SHARE).toInt()
        val passed = correctByLevel.count { it >= need }
        return passed.coerceAtMost(correctByLevel.lastIndex)
    }

    /** Грубая «часть речи» по переводу: глаголы в ru кончаются на -ть/-ться/-чь, в uz — на -moq. */
    internal fun isVerbTranslation(tr: String): Boolean {
        val first = tr.substringBefore(',').trim().lowercase()
        return first.endsWith("ть") || first.endsWith("ться") || first.endsWith("чь") ||
            first.endsWith("чься") || first.endsWith("moq")
    }

    internal fun pickDistractors(
        correct: String,
        pool: List<String>,
        random: kotlin.random.Random,
        count: Int = 3
    ): List<String> {
        val verb = isVerbTranslation(correct)
        val candidates = pool.filter { it != correct }
        val samePos = candidates.filter { isVerbTranslation(it) == verb }
        // Сначала та же часть речи и похожая длина, потом просто та же часть речи, потом любые.
        val similar = samePos.filter { kotlin.math.abs(it.length - correct.length) <= maxOf(4, correct.length / 2) }
        val ordered = similar.shuffled(random) + samePos.shuffled(random) + candidates.shuffled(random)
        return ordered.distinct().take(count)
    }

    /** Тест можно закончить раньше: два уровня подряд почти без верных ответов. */
    fun shouldStop(correctByLevel: IntArray, finishedLevel: Int): Boolean =
        finishedLevel >= 1 && correctByLevel[finishedLevel] <= 1 && correctByLevel[finishedLevel - 1] <= 1
}
