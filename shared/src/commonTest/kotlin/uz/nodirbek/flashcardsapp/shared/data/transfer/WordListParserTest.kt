package uz.nodirbek.flashcardsapp.shared.data.transfer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WordListParserTest {

    private fun pairs(text: String) = parseWordList(text).rows.map { it.front to it.back }

    @Test fun emDashWithNumbering() {
        val r = parseWordList("1. abandon — tashlab ketmoq\n2. abundant — mo'l")
        assertEquals(listOf("abandon" to "tashlab ketmoq", "abundant" to "mo'l"), r.rows.map { it.front to it.back })
        assertEquals("—", r.delimiter)
    }

    @Test fun enDash() = assertEquals(listOf("vivid" to "yorqin", "scarce" to "kam"), pairs("vivid – yorqin\nscarce – kam"))

    @Test fun hyphenOnlyWithSpaces() {
        assertEquals(listOf("well-known" to "известный", "up-to-date" to "современный"),
            pairs("well-known - известный\nup-to-date - современный"))
    }

    @Test fun tabFromExcel() = assertEquals(listOf("acquire" to "egallamoq", "adjacent" to "qo'shni"), pairs("acquire\tegallamoq\nadjacent\tqo'shni"))

    @Test fun colon() = assertEquals(listOf("acquire" to "приобретать"), pairs("• acquire: приобретать"))

    @Test fun equalsSign() = assertEquals(listOf("bold" to "смелый", "brief" to "краткий"), pairs("bold = смелый\nbrief = краткий"))

    @Test fun semicolon() = assertEquals(listOf("cease" to "прекращать"), pairs("cease; прекращать"))

    @Test fun commaWhenNothingElse() = assertEquals(listOf("dense" to "плотный", "eager" to "жаждущий"), pairs("dense, плотный\neager, жаждущий"))

    @Test fun translationKeepsInnerCommasAndDashes() {
        assertEquals(listOf("just" to "просто, только что - иногда"), pairs("just — просто, только что - иногда"))
    }

    @Test fun telegramPostWithEmojiHashtagsHeaderAndLink() {
        val post = """
            📚 IELTS words for today, save it
            1️⃣ vivid – yorqin
            2️⃣ scarce – kam
            ✅ fragile – mo'rt
            #ielts #vocabulary
            https://t.me/somechannel
        """.trimIndent()
        assertEquals(listOf("vivid" to "yorqin", "scarce" to "kam", "fragile" to "mo'rt"), pairs(post))
    }

    @Test fun parenthesizedNumbering() = assertEquals(listOf("keen" to "увлечённый"), pairs("1) keen — увлечённый"))

    @Test fun wordsWithoutTranslation() {
        val r = parseWordList("adjacent\naffluent\nambiguous")
        assertNull(r.delimiter)
        assertEquals(3, r.rows.size)
        assertTrue(r.rows.all { it.status == RowStatus.NO_TRANSLATION && it.back == null })
    }

    @Test fun mixedSomeWithoutTranslation() {
        val r = parseWordList("vivid — yorqin\nadjacent\nscarce — kam")
        assertEquals(RowStatus.NO_TRANSLATION, r.rows[1].status)
        assertEquals(2, r.okCount)
        assertEquals(1, r.warnCount)
    }

    @Test fun duplicatesInsideListAndDeck() {
        val r = parseWordList("vivid — yorqin\nVivid — yorqin\nscarce — kam", existingFronts = setOf("scarce"))
        assertEquals(listOf(RowStatus.OK, RowStatus.DUPLICATE, RowStatus.DUPLICATE), r.rows.map { it.status })
    }

    @Test fun detectsSwappedColumnsAndSwaps() {
        val text = "яркий — vivid\nредкий — scarce"
        assertTrue(parseWordList(text).looksSwapped)
        val swapped = parseWordList(text, swap = true)
        assertFalse(swapped.looksSwapped)
        assertEquals(listOf("vivid" to "яркий", "scarce" to "редкий"), swapped.rows.map { it.front to it.back })
    }

    @Test fun uzbekTranslationIsNotSwapped() = assertFalse(parseWordList("vivid — yorqin\nscarce — kam").looksSwapped)

    @Test fun forcedDelimiter() {
        val r = parseWordList("a:b — c", forcedDelimiter = "—")
        assertEquals("a:b" to "c", r.rows.single().let { it.front to it.back })
    }

    @Test fun blankAndJunkLinesIgnored() {
        assertEquals(listOf("vivid" to "yorqin"), pairs("\n   \n---\n🔥🔥\nvivid — yorqin\n\n"))
    }

    @Test fun emptyInput() {
        val r = parseWordList("   ")
        assertTrue(r.rows.isEmpty())
        assertNull(r.delimiter)
    }
}
