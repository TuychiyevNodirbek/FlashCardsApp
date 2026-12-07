package uz.nodirbek.flashcardsapp.ui.viewmodel

/**
 * Адаптивный урок для юнита: короткий, с чередованием слов и лестницей сложности.
 *
 * Каждое слово идёт по лестнице: знакомство → выбор ответа → (аудио или сборка слова) → письмо.
 * - Новые слова вводятся небольшими порциями ([window] активных слов одновременно), задания разных
 *   слов перемешиваются — одно и то же слово не идёт два раза подряд, пока есть другие.
 * - Верный ответ с первой попытки на «выборе» пропускает средний шаг: знакомые слова проходятся быстро.
 * - Ошибка опускает слово на ступень ниже (не ниже «выбора») и возвращает его через пару заданий.
 * - После [MAX_MISTAKES] ошибок слово завершается, чтобы урок не зацикливался; оно попадёт в «сложные».
 *
 * Чистая логика без UI и без случайности в ходе урока — легко тестировать и сохранять/восстанавливать.
 */
class LessonEngine private constructor(
    private val words: List<Word>,
    private val window: Int,
    audioEnabled: Boolean,
    private var turn: Int,
    private var lastWordId: String?,
    private var maxProgress: Float,
) {
    enum class Level { INTRO, CHOICE, LISTEN, SCRAMBLE, WRITE }

    data class Task(val cardId: String, val level: Level)

    class Word internal constructor(
        val cardId: String,
        val canScramble: Boolean,
        var level: Level?,          // null — ещё не введено
        var mistakes: Int = 0,
        var answers: Int = 0,
        var firstTryCorrect: Int = 0,
        var done: Boolean = false,
        var nextTurn: Int = 0,
    )

    var audioEnabled: Boolean = audioEnabled
        private set

    val isFinished: Boolean get() = words.all { it.done }

    /** Всех ответов на задания, включая повторы после ошибок (без «знакомства»). */
    val answerCount: Int get() = words.sumOf { it.answers }
    /** Разных заданий (слово × уровень) — знаменатель точности; повторы после ошибки его не раздувают. */
    val totalAnswers: Int get() = words.sumOf { it.triedAt.size }
    /** Верных с первой попытки на каждом задании. */
    val correctAnswers: Int get() = words.sumOf { it.firstTryCorrect }

    /** Карточки с ошибками — «сложные слова» для итога. */
    val hardCardIds: List<String> get() = words.filter { it.mistakes > 0 }.sortedByDescending { it.mistakes }.map { it.cardId }

    /** Оценка для интервального повторения (0=Забыл, 1=Трудно, 2=Хорошо) по числу ошибок. */
    fun qualityFor(cardId: String): Int = when (words.first { it.cardId == cardId }.mistakes) {
        0 -> 2
        1 -> 1
        else -> 0
    }

    /** Прогресс 0..1 по ответам; не уменьшается после ошибок. */
    val progress: Float
        get() {
            val remaining = words.sumOf { remainingSteps(it) }
            val done = words.sumOf { it.answers + if (it.level != null) 1 else 0 }
            val p = if (done + remaining == 0) 1f else done.toFloat() / (done + remaining)
            maxProgress = maxOf(maxProgress, p)
            return maxProgress
        }

    private fun remainingSteps(w: Word): Int {
        if (w.done) return 0
        val ladder = ladderFor(w)
        val idx = w.level?.let { ladder.indexOf(it).coerceAtLeast(0) } ?: 0
        // Для невведённого слова: знакомство + выбор + письмо (оптимистично, без среднего шага).
        return if (w.level == null) 3 else ladder.size - idx - if (w.mistakes == 0 && w.level == Level.CHOICE) 1 else 0
    }

    private fun middleFor(w: Word): Level = when {
        audioEnabled && (!w.canScramble || words.indexOf(w) % 2 == 0) -> Level.LISTEN
        w.canScramble -> Level.SCRAMBLE
        else -> Level.CHOICE
    }

    private fun ladderFor(w: Word): List<Level> =
        listOf(Level.INTRO, Level.CHOICE, middleFor(w), Level.WRITE).distinct()

    /** Следующее задание или null, если урок закончен. */
    fun next(): Task? {
        if (isFinished) return null
        val active = words.filter { it.level != null && !it.done }
        if (active.size < window) {
            words.firstOrNull { it.level == null }?.let { w ->
                // Новое слово вводится, только когда активные слова уже хотя бы раз отработаны.
                if (active.isEmpty() || active.all { it.answers > 0 }) {
                    w.level = Level.INTRO
                    w.nextTurn = turn
                    return Task(w.cardId, Level.INTRO).also { lastWordId = w.cardId }
                }
            }
        }
        val candidates = words.filter { it.level != null && !it.done }
        val pool = candidates.filter { it.cardId != lastWordId }.ifEmpty { candidates }
        val w = pool.minWith(compareBy<Word>({ it.nextTurn }, { words.indexOf(it) }))
        lastWordId = w.cardId
        return Task(w.cardId, w.level!!)
    }

    /** «Знакомство» просмотрено. */
    fun onIntroSeen(cardId: String) {
        val w = word(cardId)
        if (w.level == Level.INTRO) w.level = Level.CHOICE
        turn++
        w.nextTurn = turn + 1
    }

    /** Ответ на задание [level] для [cardId]. */
    fun onAnswer(cardId: String, level: Level, correct: Boolean) {
        val w = word(cardId)
        turn++
        w.answers++
        val firstTryAtThisLevel = !w.triedAt.contains(level)
        w.triedAt += level
        if (correct && firstTryAtThisLevel) w.firstTryCorrect++

        if (correct) {
            val ladder = ladderFor(w)
            w.level = when {
                level == Level.WRITE -> null.also { w.done = true }
                level == Level.CHOICE && w.mistakes == 0 -> Level.WRITE
                else -> ladder.getOrNull(ladder.indexOf(level) + 1) ?: Level.WRITE
            } ?: w.level
            w.nextTurn = turn + 2
        } else {
            w.mistakes++
            if (w.mistakes >= MAX_MISTAKES) {
                w.done = true
            } else {
                val ladder = ladderFor(w)
                val lower = ladder.getOrNull(ladder.indexOf(level) - 1)
                w.level = if (lower == null || lower == Level.INTRO) Level.CHOICE else lower
                w.nextTurn = turn + 2
            }
        }
    }

    /** «Не могу слушать»: аудио-задания заменяются сборкой слова до конца урока. */
    fun disableAudio() {
        audioEnabled = false
        words.filter { it.level == Level.LISTEN }.forEach { it.level = middleFor(it) }
    }

    private fun word(cardId: String) = words.first { it.cardId == cardId }

    private val Word.triedAt: MutableSet<Level> get() = tried.getOrPut(cardId) { mutableSetOf() }
    private val tried = mutableMapOf<String, MutableSet<Level>>()

    /** Компактная строка для сохранения прогресса между запусками. */
    fun encode(): String = buildString {
        append(VERSION).append('|').append(turn).append('|').append(lastWordId ?: "").append('|')
            .append(if (audioEnabled) 1 else 0).append('|').append(maxProgress)
        words.forEach { w ->
            append('\n')
            append(w.cardId).append(';').append(w.level?.name ?: "-").append(';').append(w.mistakes).append(';')
                .append(w.answers).append(';').append(w.firstTryCorrect).append(';').append(if (w.done) 1 else 0)
                .append(';').append(w.nextTurn).append(';').append(w.triedAt.joinToString(",") { it.name })
        }
    }

    companion object {
        const val MAX_MISTAKES = 3
        const val DEFAULT_WINDOW = 3
        private const val VERSION = "v1"

        /** [cards] — пары (id, лицевая сторона); [knownIds] — слова, которые уже повторялись (без «знакомства»). */
        fun start(
            cards: List<Pair<String, String>>,
            knownIds: Set<String> = emptySet(),
            audioEnabled: Boolean = true,
            window: Int = DEFAULT_WINDOW,
        ): LessonEngine {
            val words = cards.map { (id, front) ->
                Word(
                    cardId = id,
                    canScramble = front.count { it.isLetter() } >= 3,
                    level = if (id in knownIds) Level.CHOICE else null,
                )
            }
            return LessonEngine(words, window, audioEnabled, turn = 0, lastWordId = null, maxProgress = 0f)
        }

        /** Восстановить урок; null, если сохранение устарело или не совпадает с карточками юнита. */
        fun decode(text: String, cards: List<Pair<String, String>>): LessonEngine? = runCatching {
            val lines = text.lines()
            val head = lines.first().split('|')
            if (head[0] != VERSION) return null
            val byId = cards.toMap()
            val wordLines = lines.drop(1)
            if (wordLines.map { it.substringBefore(';') }.toSet() != byId.keys) return null
            val engine = LessonEngine(
                words = wordLines.map { line ->
                    val p = line.split(';')
                    Word(
                        cardId = p[0],
                        canScramble = byId.getValue(p[0]).count { it.isLetter() } >= 3,
                        level = p[1].takeIf { it != "-" }?.let(Level::valueOf),
                        mistakes = p[2].toInt(),
                        answers = p[3].toInt(),
                        firstTryCorrect = p[4].toInt(),
                        done = p[5] == "1",
                        nextTurn = p[6].toInt(),
                    )
                },
                window = DEFAULT_WINDOW,
                audioEnabled = head[3] == "1",
                turn = head[1].toInt(),
                lastWordId = head[2].ifEmpty { null },
                maxProgress = head[4].toFloat(),
            )
            wordLines.forEach { line ->
                val p = line.split(';')
                val levels = p.getOrNull(7).orEmpty().split(',').filter { it.isNotEmpty() }.map(Level::valueOf)
                engine.tried[p[0]] = levels.toMutableSet()
            }
            engine
        }.getOrNull()
    }
}
