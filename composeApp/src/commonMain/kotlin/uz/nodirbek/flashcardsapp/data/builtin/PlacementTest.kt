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
 * Рекомендация — первый уровень, на котором ответов меньше [PASS_SHARE];
 * если пройдены все — последний (C1).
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
                val wrong = words.asSequence().filter { it.second != tr }.shuffled(random).take(3).map { it.second }.toList()
                val options = (wrong + tr).shuffled(random)
                PlacementQuestion(levelIndex, en, options, options.indexOf(tr))
            }
        }

    /** @param correctByLevel сколько правильных ответов на каждом уровне. */
    fun recommend(correctByLevel: IntArray): Int {
        val need = kotlin.math.ceil(PER_LEVEL * PASS_SHARE).toInt()
        val firstFailed = correctByLevel.indexOfFirst { it < need }
        return if (firstFailed == -1) correctByLevel.lastIndex else firstFailed
    }

    /** Тест можно закончить раньше: два уровня подряд почти без верных ответов. */
    fun shouldStop(correctByLevel: IntArray, finishedLevel: Int): Boolean =
        finishedLevel >= 1 && correctByLevel[finishedLevel] <= 1 && correctByLevel[finishedLevel - 1] <= 1
}
