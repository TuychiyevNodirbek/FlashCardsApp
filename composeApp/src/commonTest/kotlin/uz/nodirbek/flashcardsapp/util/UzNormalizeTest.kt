package uz.nodirbek.flashcardsapp.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class UzNormalizeTest {

    @Test
    fun replacesAsciiApostropheAfterOAndG() {
        assertEquals("oʻqish", "o'qish".normalizeUzOkina())
        assertEquals("togʻ", "tog'".normalizeUzOkina())
    }

    @Test
    fun handlesAllApostropheVariantsAndUppercase() {
        assertEquals("Oʻzbek", "O‘zbek".normalizeUzOkina())
        assertEquals("Gʻayrat", "G’ayrat".normalizeUzOkina())
        assertEquals("soʻz", "so`z".normalizeUzOkina())
        assertEquals("soʻz", "soʼz".normalizeUzOkina())
    }

    @Test
    fun keepsOtherApostrophes() {
        assertEquals("ma'no", "ma'no".normalizeUzOkina())
        assertEquals("don't", "don't".normalizeUzOkina())
    }

    @Test
    fun keepsLengthSoCursorStays() {
        val s = "o'g'il bo'ldi"
        assertEquals(s.length, s.normalizeUzOkina().length)
        assertEquals("oʻgʻil boʻldi", s.normalizeUzOkina())
    }

    @Test
    fun returnsSameInstanceWhenNothingToChange() {
        val s = "просто, только что"
        assertSame(s, s.normalizeUzOkina())
        assertEquals("'start", "'start".normalizeUzOkina())
    }
}
