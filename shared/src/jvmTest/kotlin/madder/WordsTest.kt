package madder

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// words.json is recorded from the web game by shared/tools/export_words.js, and tests/words.js keeps it current.
// A failure here means a word or number in the Kotlin tables differs from the web game.
class WordsTest {
    private val w: J = parseJson(File(System.getProperty("madder.words") ?: "src/jvmTest/resources/words.json").readText())
    private fun strs(x: J?): List<String> = x!!.arr!!.map { it.str!! }
    private fun strMap(x: J?): Map<String, String> = x!!.obj!!.mapValues { it.value.str!! }
    private fun num(x: J?): Double = x!!.num!!

    @Test fun shapesAndSizes() {
        assertEquals(w["sizes"]!!.obj!!.mapValues { it.value.int!! }, SIZES)
        assertEquals(strMap(w["shapeNames"]), SHAPE_NAMES)
        assertEquals(strMap(w["shapeNotes"]), SHAPE_NOTES)
    }

    @Test fun events() {
        val ev = w["events"]!!.arr!!
        assertEquals(ev.size, EVENTS.size)
        for ((i, e) in ev.withIndex()) {
            val k = EVENTS[i]
            assertEquals(e["id"]!!.str, k.id); assertEquals(e["name"]!!.str, k.name); assertEquals(e["m"]!!.int, k.m); assertEquals(e["d"]!!.int, k.d)
            assertEquals(e["text"]!!.str, k.text); assertEquals(strs(e["stops"]), k.stops); assertEquals(strs(e["gifts"]), k.gifts); assertEquals(e["twist"]!!.str, k.twist)
        }
        assertEquals(w["giftAt"]!!.arr!!.map { it.int!! }, GIFT_AT)
    }

    @Test fun chaptersAndPath() {
        val ch = w["chapters"]!!.arr!!
        assertEquals(ch.size, CHAPTERS.size)
        for ((i, c) in ch.withIndex()) {
            val k = CHAPTERS[i]
            assertEquals(c["name"]!!.str, k.name); assertEquals(c["from"]!!.int, k.from); assertEquals(c["to"]!!.int, k.to); assertEquals(num(c["want"]), k.want, 0.0)
            assertEquals(c["shapes"]?.arr?.map { it.str!! }, k.shapes); assertEquals(c["size"]!!.int, k.size); assertEquals(strs(c["stops"]), k.stops)
        }
        assertEquals(w["per"]!!.int, PER); assertEquals(w["locksUntil"]!!.int, LOCKS_UNTIL); assertEquals(w["jar"]!!.int, JAR)
        assertEquals(w["tenFrom"]!!.int, TEN_FROM); assertEquals(num(w["same"]), SAME, 0.0)
        assertEquals(strs(w["strips"]), STRIPS); assertEquals(strs(w["grids"]), GRIDS); assertEquals(strs(w["twistOrder"]), TWIST_ORDER)
    }

    @Test fun twistsOpensAndTips() {
        assertEquals(w["twists"]!!.obj!!.mapValues { it.value["name"]!!.str to it.value["tip"]!!.str }, TWISTS.mapValues { it.value.name to it.value.tip })
        assertEquals(w["opens"]!!.obj!!.mapValues { it.value.int!! }, OPENS)
        assertEquals(w["oldOpens"]!!.obj!!.mapValues { it.value.int!! }, OLD_OPENS)
        assertEquals(w["openText"]!!.obj!!.map { it.key.toInt() to it.value.str!! }.toMap(), OPEN_TEXT)
        // The web table also holds the "A new shape" tips; here the engine adds those, so compare what a board really shows.
        assertEquals(w["tips"]!!.obj!!.map { it.key.toInt() to it.value.str!! }.toMap(), Golden.engine.tips)
        assertEquals(w["reach"]!!.obj!!.mapValues { num(it.value) }, REACH)
    }

    @Test fun setsBackgroundsFinishes() {
        val e = Golden.engine
        val sets = w["sets"]!!.arr!!
        assertEquals(sets.size, SET_DEFS.size)
        for ((i, s) in sets.withIndex()) { assertEquals(s["name"]!!.str, SET_DEFS[i].name); assertEquals(s["text"]!!.str, SET_DEFS[i].text); assertEquals(strs(s["has"]), SET_DEFS[i].has) }
        val bgs = w["bgs"]!!.arr!!
        assertEquals(bgs.size, BGS.size)
        for ((i, b) in bgs.withIndex()) { assertEquals(b["name"]!!.str, BGS[i].name); assertEquals(b["color"]!!.str, BGS[i].color); assertEquals(b["set"]?.int, BGS[i].set); assertEquals(b["endless"]?.int, BGS[i].endless) }
        val fin = w["finishes"]!!.arr!!
        assertEquals(fin.map { it.arr!![0].str to it.arr!![1].int }, FINISHES.map { it.name to it.weekends })
        assertEquals(strs(w["starters"]), e.starters.map { e.pigments[it].n })
    }

    @Test fun howToAndCards() {
        val h = w["howto"]!!.arr!!
        assertEquals(h.map { it.arr!![0].str to it.arr!![1].str }, HOWTO.map { it.title to it.text })
        assertEquals(w["cards"]!!.obj!!.mapValues { strs(it.value) }, CARD_TEXT)
    }

    @Test fun achievements() {
        val a = w["achievements"]!!.arr!!
        assertEquals(a.size, ACHIEVEMENTS.size)
        for ((i, x) in a.withIndex()) {
            val k = ACHIEVEMENTS[i]; val r = x.arr!!
            assertEquals(r[0].str, k.id); assertEquals(r[1].str, k.name); assertEquals(r[2].str, k.text); assertEquals(r[3].int, k.goal)
            assertEquals(r[4].str, k.metric.name.lowercase())
        }
    }
}
