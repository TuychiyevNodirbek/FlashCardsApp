package uz.nodirbek.flashcardsapp.shared.data.transfer

import uz.nodirbek.flashcardsapp.shared.data.transfer.CsvImportParser.Delimiter
import uz.nodirbek.flashcardsapp.shared.data.transfer.CsvImportParser.Script
import uz.nodirbek.flashcardsapp.shared.data.transfer.CsvImportParser.SkipReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CsvImportParserTest {

    @Test
    fun commaSeparated() {
        val r = CsvImportParser.parse("apple,яблоко\nbanana,банан")
        assertEquals(Delimiter.COMMA, r.delimiter)
        assertEquals(listOf("apple" to "яблоко", "banana" to "банан"), r.rows.map { it.front to it.back })
    }

    @Test
    fun semicolonWinsOverCommaInsideTranslation() {
        val r = CsvImportParser.parse("apple;яблоко, фрукт\nhello;привет")
        assertEquals(Delimiter.SEMICOLON, r.delimiter)
        assertEquals("яблоко, фрукт", r.rows[0].back)
    }

    @Test
    fun tabSeparated() {
        val r = CsvImportParser.parse("cat\tкошка\ndog\tсобака")
        assertEquals(Delimiter.TAB, r.delimiter)
        assertEquals(2, r.rows.size)
    }

    @Test
    fun dashSeparatedPastedList() {
        val r = CsvImportParser.parse("well-known — известный\nhello - привет")
        assertEquals(Delimiter.DASH, r.delimiter)
        assertEquals("well-known", r.rows[0].front)
        assertEquals("привет", r.rows[1].back)
    }

    @Test
    fun commaInsideTranslationWithCommaDelimiterIsKept() {
        val r = CsvImportParser.parse("apple,яблоко, фрукт", Delimiter.COMMA)
        assertEquals("яблоко, фрукт", r.rows.single().back)
    }

    @Test
    fun quotedFields() {
        val r = CsvImportParser.parse("\"to be, or not\",\"быть \"\"или\"\" нет\"", Delimiter.COMMA)
        assertEquals("to be, or not", r.rows.single().front)
        assertEquals("быть \"или\" нет", r.rows.single().back)
    }

    @Test
    fun blankLinesIgnoredAndLineNumbersKept() {
        val r = CsvImportParser.parse("﻿a,б\n\n   \nbad line\nc,")
        assertEquals(1, r.rows.size)
        assertEquals(listOf(4 to SkipReason.NO_SEPARATOR, 5 to SkipReason.EMPTY_SIDE), r.skipped.map { it.lineNumber to it.reason })
    }

    @Test
    fun lineLimit() {
        val text = (1..CsvImportParser.MAX_LINES + 1).joinToString("\n") { "w$it,с$it" }
        val r = CsvImportParser.parse(text)
        assertTrue(r.tooLarge)
        assertTrue(r.rows.isEmpty())
        assertFalse(CsvImportParser.parse((1..CsvImportParser.MAX_LINES).joinToString("\n") { "w$it,с$it" }).tooLarge)
    }

    @Test
    fun duplicatesAgainstDeckAndWithinFile() {
        val r = CsvImportParser.parse("Apple,яблоко\ncat,кошка\ncat ,кот")
        val dupes = CsvImportParser.findDuplicates(r.rows, listOf("apple"))
        assertEquals(setOf(1, 3), dupes)
    }

    @Test
    fun swappedSidesDetected() {
        val r = CsvImportParser.parse("яблоко,apple\nкошка,cat")
        assertEquals(Script.CYRILLIC, r.frontScript)
        assertEquals(Script.LATIN, r.backScript)
        assertTrue(r.looksSwapped)
        assertFalse(CsvImportParser.parse("apple,яблоко").looksSwapped)
        assertFalse(CsvImportParser.parse("apple,olma").looksSwapped)
    }
}
