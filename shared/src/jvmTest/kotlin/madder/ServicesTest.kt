package madder

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ServicesTest {
    private val e = Golden.engine

    @Test fun achievementsFillWithProgress() {
        val pl = e.newPlayer("Me", "2026-12-26")
        assertEquals(21, ACHIEVEMENTS.size)
        assertEquals(0, e.achievements(pl).count { it.done })
        e.finish(pl, "p:1", 4, "2026-12-26", true)
        e.playedToday(pl, "2026-12-26")
        val s = e.achievements(pl).associateBy { it.def.id }
        assertTrue(s["madder.first"]!!.done); assertEquals(1.0, s["madder.boards100"]!!.percent, 1e-9)
        assertEquals(mapOf("madder.lb.stars" to 1, "madder.lb.pigments" to 4, "madder.lb.endless" to 0), e.leaderboardScores(pl))
    }

    @Test fun streakHoldsThroughTomorrowThenEnds() {
        val pl = e.newPlayer("Me", "2026-12-26")
        e.playedToday(pl, "2026-12-26"); e.playedToday(pl, "2026-12-26"); e.playedToday(pl, "2026-12-27")
        assertEquals(2, e.streak(pl, "2026-12-28")); assertEquals(0, e.streak(pl, "2026-12-29"))
        e.playedToday(pl, "2026-12-29"); assertEquals(1, e.streak(pl, "2026-12-29")); assertEquals(2, pl.run!!.best)
    }

    @Test fun remindersAreOptInAndAtMostThree() {
        val pl = e.newPlayer("Me", "2026-12-26")
        assertTrue(e.reminders(pl, "2026-12-26").isEmpty())
        pl.notify = true
        assertEquals(listOf(1, 3, 7), e.reminders(pl, "2026-12-26").map { it.afterDays })
    }

    @Test fun syncKeepsEverythingAndKeepsPeopleApart() {
        val local = e.newStore("2026-12-26"); val remote = e.newStore("2026-12-26")
        local.players["p1"]!!.done["p:1"] = 5
        remote.players["p1"]!!.done["p:2"] = 6; remote.players["p1"]!!.mod = 10.0; remote.players["p1"]!!.bg = 2
        val m = e.mergeStores(local, remote)
        assertEquals(setOf("p:1", "p:2"), m.players["p1"]!!.done.keys); assertEquals(2, m.players["p1"]!!.bg)
        remote.players["p1"]!!.name = "Friend"
        assertEquals(2, e.mergeStores(local, remote).players.size)
    }

    @Test fun tutorialCardsOnlyForNewFirsts() {
        val pl = e.newPlayer("Me", "2026-12-26")
        assertEquals("daily", e.cardForTab(pl, "today"))
        pl.seen = mutableMapOf("daily" to true)
        assertEquals(null, e.cardForTab(pl, "today"))
        pl.done["d:2026-12-26:main"] = 3
        pl.seen = null
        assertEquals(null, e.cardForTab(pl, "today"))
    }
}
