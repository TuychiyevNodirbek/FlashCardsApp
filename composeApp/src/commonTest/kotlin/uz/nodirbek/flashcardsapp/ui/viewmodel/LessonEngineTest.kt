package uz.nodirbek.flashcardsapp.ui.viewmodel

import uz.nodirbek.flashcardsapp.ui.viewmodel.LessonEngine.Level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LessonEngineTest {

    private val cards = (1..10).map { "c$it" to "word$it" }

    /** Прогнать урок до конца; [answer] решает, верен ли ответ. */
    private fun run(engine: LessonEngine, answer: (LessonEngine.Task) -> Boolean = { true }): List<LessonEngine.Task> {
        val log = mutableListOf<LessonEngine.Task>()
        while (true) {
            val t = engine.next() ?: break
            log += t
            if (t.level == Level.INTRO) engine.onIntroSeen(t.cardId) else engine.onAnswer(t.cardId, t.level, answer(t))
            check(log.size < 500) { "урок зациклился" }
        }
        return log
    }

    @Test
    fun perfectLessonIsShort() {
        val e = LessonEngine.start(cards)
        val log = run(e)
        assertTrue(e.isFinished)
        // знакомство + выбор + письмо на каждое слово, без среднего шага
        assertEquals(30, log.size)
        assertEquals(20, e.totalAnswers)
        assertEquals(20, e.correctAnswers)
        assertEquals(1f, e.progress)
        assertTrue(e.hardCardIds.isEmpty())
    }

    @Test
    fun everyWordFollowsLadder() {
        val log = run(LessonEngine.start(cards))
        cards.forEach { (id, _) ->
            assertEquals(listOf(Level.INTRO, Level.CHOICE, Level.WRITE), log.filter { it.cardId == id }.map { it.level })
        }
    }

    @Test
    fun sameWordNotTwiceInARowExceptRightAfterIntro() {
        val log = run(LessonEngine.start(cards))
        // Подряд одно слово допускается только сразу после знакомства и в самом конце,
        // когда другого незавершённого слова уже нет.
        val repeats = log.zipWithNext().withIndex()
            .filter { (_, p) -> p.first.cardId == p.second.cardId && p.first.level != Level.INTRO }
        assertTrue(repeats.all { it.index >= log.size - 3 }, "повторы подряд: $repeats")
    }

    @Test
    fun newWordsAreIntroducedGradually() {
        val log = run(LessonEngine.start(cards))
        val firstIntroOfLast = log.indexOfFirst { it.cardId == "c10" }
        assertTrue(firstIntroOfLast > 10, "последнее слово должно появиться не в начале")
    }

    @Test
    fun mistakeAddsMiddleStepAndRetry() {
        val e = LessonEngine.start(listOf("a" to "apple", "b" to "banana"))
        var failedOnce = false
        val log = run(e) { t ->
            if (t.cardId == "a" && t.level == Level.WRITE && !failedOnce) { failedOnce = true; false } else true
        }
        val aLevels = log.filter { it.cardId == "a" }.map { it.level }
        // ошибка на письме → шаг ниже (аудио/сборка) → снова письмо
        assertEquals(Level.WRITE, aLevels.last())
        assertTrue(aLevels.count { it == Level.WRITE } == 2)
        assertTrue(Level.LISTEN in aLevels || Level.SCRAMBLE in aLevels)
        assertEquals(1, e.qualityFor("a"))
        assertEquals(2, e.qualityFor("b"))
        assertEquals(listOf("a"), e.hardCardIds)
        assertTrue(e.correctAnswers < e.totalAnswers)
    }

    @Test
    fun retriesDoNotInflateAccuracyDenominator() {
        val e = LessonEngine.start(listOf("a" to "apple", "b" to "banana"))
        var failed = false
        run(e) { t -> if (t.cardId == "a" && t.level == Level.CHOICE && !failed) { failed = true; false } else true }
        // a: выбор (ошибка, потом верно) → средний шаг → письмо; b: выбор → письмо
        assertEquals(5, e.totalAnswers)
        assertEquals(6, e.answerCount)
        assertEquals(4, e.correctAnswers)
    }

    @Test
    fun alwaysWrongStillFinishes() {
        val e = LessonEngine.start(cards)
        run(e) { false }
        assertTrue(e.isFinished)
        cards.forEach { assertEquals(0, e.qualityFor(it.first)) }
    }

    @Test
    fun knownWordsSkipIntro() {
        val e = LessonEngine.start(cards, knownIds = setOf("c1", "c2"))
        val log = run(e)
        assertFalse(log.any { it.cardId == "c1" && it.level == Level.INTRO })
        assertTrue(log.any { it.cardId == "c3" && it.level == Level.INTRO })
    }

    @Test
    fun cantListenReplacesAudio() {
        val e = LessonEngine.start(listOf("a" to "apple", "b" to "banana"))
        val log = run(e) { t -> !(t.level == Level.CHOICE && e.audioEnabled.also { if (it) e.disableAudio() }) }
        assertFalse(log.any { it.level == Level.LISTEN })
    }

    @Test
    fun progressNeverDecreases() {
        val e = LessonEngine.start(cards)
        var last = 0f
        var i = 0
        while (true) {
            val t = e.next() ?: break
            if (t.level == Level.INTRO) e.onIntroSeen(t.cardId) else e.onAnswer(t.cardId, t.level, i++ % 3 != 0)
            val p = e.progress
            assertTrue(p >= last)
            last = p
        }
        assertEquals(1f, last)
    }

    @Test
    fun encodeDecodeResumesExactly() {
        val e = LessonEngine.start(cards)
        repeat(9) {
            val t = e.next()!!
            if (t.level == Level.INTRO) e.onIntroSeen(t.cardId) else e.onAnswer(t.cardId, t.level, it % 4 != 0)
        }
        val restored = assertNotNull(LessonEngine.decode(e.encode(), cards))
        assertEquals(e.encode(), restored.encode())
        assertEquals(run(e), run(restored))
    }

    @Test
    fun decodeRejectsOtherCards() {
        val e = LessonEngine.start(cards)
        assertNull(LessonEngine.decode(e.encode(), cards.drop(1)))
        assertNull(LessonEngine.decode("garbage", cards))
        assertNotEquals(null, LessonEngine.decode(e.encode(), cards.reversed()))
    }
}
