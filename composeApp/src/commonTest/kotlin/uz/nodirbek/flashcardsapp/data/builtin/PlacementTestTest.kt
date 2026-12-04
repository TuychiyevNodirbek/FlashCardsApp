package uz.nodirbek.flashcardsapp.data.builtin

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlacementTestTest {

    @Test
    fun `one slip on an early level does not cap the result`() {
        // A1 3/4, A2 2/4 (осечка), B1 3/4, B2 3/4, дальше провал
        val result = PlacementTest.recommend(intArrayOf(3, 2, 3, 3, 1, 0, 0))
        assertEquals(3, result) // сдано 3 уровня → рекомендуем 4-й (индекс 3), а не A2
    }

    @Test
    fun `all levels passed recommends the last level`() {
        assertEquals(6, PlacementTest.recommend(intArrayOf(4, 4, 4, 4, 4, 4, 4)))
    }

    @Test
    fun `nothing passed recommends the first level`() {
        assertEquals(0, PlacementTest.recommend(intArrayOf(1, 0, 0, 0, 0, 0, 0)))
    }

    @Test
    fun `verb detection by translation`() {
        assertTrue(PlacementTest.isVerbTranslation("покидать, бросать"))
        assertTrue(PlacementTest.isVerbTranslation("tashlab ketmoq"))
        assertFalse(PlacementTest.isVerbTranslation("дом"))
        assertFalse(PlacementTest.isVerbTranslation("uy"))
    }

    @Test
    fun `distractors share the part of speech of the answer`() {
        val pool = listOf("бежать", "читать", "писать", "плавать", "стол", "окно", "книга", "дверь")
        repeat(20) { seed ->
            val wrong = PlacementTest.pickDistractors("прыгать", pool, Random(seed))
            assertEquals(3, wrong.size)
            assertTrue(wrong.all { PlacementTest.isVerbTranslation(it) }, "$wrong")
            assertFalse("прыгать" in wrong)
        }
    }
}
