package uz.nodirbek.flashcardsapp.ui.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeTipTest {
    private val today = "2026-12-07"
    private fun pick(cards: Int = 10, reminder: Boolean = false, xp: Long = 0, reviewed: Int = 1, d: Map<String, String> = emptyMap()) =
        pickHomeTip(cards, reminder, xp, reviewed, d, today)

    @Test fun noneWithoutCards() { assertNull(pick(cards = 0)) }
    @Test fun reminderFirst() { assertEquals(HomeTip.REMINDER, pick(xp = 90)) }
    @Test fun reminderOnlyAfterStudy() { assertEquals(HomeTip.IMPORT, pick(reviewed = 0)) }
    @Test fun levelWhenClose() { assertEquals(HomeTip.LEVEL_UP, pick(reminder = true, xp = 175)) }
    @Test fun importFallback() { assertEquals(HomeTip.IMPORT, pick(reminder = true, xp = 10)) }
    @Test fun dismissedSkipsToNext() {
        assertEquals(HomeTip.IMPORT, pick(xp = 10, d = mapOf("reminder" to "2026-12-05")))
    }
    @Test fun allDismissed() {
        assertNull(pick(reminder = true, d = mapOf("import" to "2026-12-07")))
    }
    @Test fun snoozeExpiresAfterWeek() {
        assertFalse(isTipSnoozed(HomeTip.IMPORT, mapOf("import" to "2026-11-30"), today))
        assertTrue(isTipSnoozed(HomeTip.IMPORT, mapOf("import" to "2026-12-01"), today))
    }
}
