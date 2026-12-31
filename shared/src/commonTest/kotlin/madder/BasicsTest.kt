package madder

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Values below come from the web game's own functions (core.js), so a match means the same boards.
class BasicsTest {
    @Test fun randomnessMatchesTheWebGame() {
        val r = Rng("shapes123")
        val want = listOf(0.08990502310916781, 0.9759580923710018, 0.37877258798107505, 0.145544296130538)
        for (w in want) assertEquals(w, r.next(), 0.0)
    }

    @Test fun colorsMatchTheWebGame() {
        val L = lab("#cf3a68")
        assertEquals(0.581295311450314, L[0], 1e-12)
        assertEquals(0.18569326762555483, L[1], 1e-12)
        assertEquals(0.021994567683933597, L[2], 1e-12)
        assertEquals("#cf3a68", hex(L))
        assertEquals("#2f7d57", hex(lab("#2f7d57")))
    }

    @Test fun daysAndText() {
        assertEquals(20818, dayNum("2026-12-31"))
        assertEquals("2026-12-31", numKey(20818))
        assertEquals("Thursday, 31 December", dateText("2026-12-31"))
        assertEquals("2028-02-29", numKey(dayNum("2028-02-29")))
    }

    @Test fun tablesAreWhole() {
        assertEquals(300, LAST)
        assertEquals(20, CHAPTERS.size)
        assertEquals(4, EVENTS.size)
        assertEquals(9, SET_DEFS.size)
        assertEquals(11, HOWTO.size)
        assertEquals(5, CARD_TEXT.size)
        assertTrue(HOWTO[10].text.contains("Lantern: Your finger carries the light."))
        assertEquals(46, parseJson(madderDataJson)["pigments"]!!.arr!!.size)
    }

    @Test fun jsonRoundTrips() {
        val text = """{"a":[1,2.5,"x\n\"y"],"b":{"c":true,"d":null},"e":"é"}"""
        assertEquals(text, parseJson(text).write())
    }
}
