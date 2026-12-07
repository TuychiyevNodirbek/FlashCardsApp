package uz.nodirbek.flashcardsapp.ui.state

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class HomeHeroTest {
    private fun pick(cards: Int = 10, rev: Int = 0, new: Int = 0, streak: Int = 0, today: Int = 0, hour: Int = 10) =
        pickHomeHero(cards, rev, new, streak, today, hour)

    @Test fun emptyWhenNoCards() { assertEquals(HomeHero.Empty, pick(cards = 0, rev = 5)) }
    @Test fun streakRiskInEvening() { assertIs<HomeHero.StreakAtRisk>(pick(rev = 3, streak = 4, hour = 19)) }
    @Test fun noRiskInMorning() { assertIs<HomeHero.Review>(pick(rev = 3, streak = 4, hour = 9)) }
    @Test fun noRiskIfStudiedToday() { assertIs<HomeHero.Review>(pick(rev = 3, streak = 4, today = 1, hour = 21)) }
    @Test fun noRiskWithoutWork() { assertIs<HomeHero.Done>(pick(streak = 4, hour = 21)) }
    @Test fun reviewBeatsNew() { assertEquals(HomeHero.Review(5, 3, 2), pick(rev = 5, new = 3)) }
    @Test fun newWhenNoReviews() { assertEquals(HomeHero.NewWords(8, 2), pick(new = 8)) }
    @Test fun doneWhenNothing() { assertEquals(HomeHero.Done(12, 3), pick(today = 12, streak = 3)) }
    @Test fun minutes() {
        assertEquals(0, estimateMinutes(0)); assertEquals(1, estimateMinutes(1)); assertEquals(3, estimateMinutes(20))
    }
}
