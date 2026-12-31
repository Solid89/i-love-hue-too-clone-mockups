package madder

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GoldenPlayTest {
    private val e = Golden.engine
    private val g = Golden.j

    private fun ints(x: J?): List<Int>? = x?.arr?.map { it.int!! }

    @Test fun longPlayThrough() {
        val pl = e.newPlayer("Me", "2026-12-26")
        val ops = g["ops"]!!.arr!!; val steps = g["steps"]!!.arr!!
        assertEquals(ops.size, steps.size)
        val bad = ArrayList<String>()
        for ((i, op) in ops.withIndex()) {
            val a = op.arr!!
            val got = e.finish(pl, a[0].str!!, a[1].int!!, a[3].str!!, a[2].int != 0)
            val w = steps[i]
            if (got != ints(w["got"]) || pl.jar != w["jar"]!!.int) bad.add("op $i ${a[0].str}: got $got jar ${pl.jar}, want ${ints(w["got"])} jar ${w["jar"]!!.int}")
            val s = w["snap"]
            if (s != null && s !is J.Null) {
                val mine = listOf(
                    e.skill(pl) == s["skill"]!!.num, pl.found.size == s["found"]!!.int, pl.done.size == s["done"]!!.int, pl.endless == s["endless"]!!.int,
                    e.pathDone(pl) == s["pathDone"]!!.int, e.nextGift(pl) == s["next"]!!.int, e.stopsLeft(pl) == s["stops"]!!.int, e.spare(pl) == s["spare"]!!.int,
                    listOf("d:2026-12-28:main", "w:2026-12-26:2", "e:night:2026:5", "x:seed:1,3,0,2:0", "n:5", "p:1").map { e.looseFor(pl, it) } == ints(s["loose"]),
                    e.earned(pl) == s["earned"]!!.arr!!.map { it.str!! },
                    listOf("shelf", "mix", "quick", "event", "main", "long").map { e.isOpen(pl, it) } == s["open"]!!.arr!!.map { it.bool!! },
                    BGS.indices.map { e.bgOpen(pl, it) } == s["bg"]!!.arr!!.map { it.bool!! },
                    FINISHES.indices.map { e.finOpen(pl, it) } == s["fin"]!!.arr!!.map { it.bool!! },
                    e.weekendsDone(pl) == s["wk"]!!.int, e.endlessOpen(pl) == s["endlessOpen"]!!.bool,
                )
                if (false in mine) bad.add("op $i snapshot ${mine.withIndex().filter { !it.value }.map { it.index }}")
            }
            if (bad.size > 15) break
        }
        assertTrue(bad.isEmpty(), bad.joinToString("\n"))
        assertEquals(Player.fromJ(g["final"]!!), pl)
    }

    private fun sameCode(r: Player, w: Player, tag: String) {
        assertEquals(w.found, r.found, "found $tag"); assertEquals(w.done, r.done, "done $tag"); assertEquals(w.star, r.star, "star $tag")
        assertEquals(w.prog, r.prog, "prog $tag"); assertEquals(w.jar, r.jar, "jar $tag"); assertEquals(w.endless, r.endless, "endless $tag")
        assertEquals(w.open, r.open, "open $tag"); assertEquals(w.had, r.had, "had $tag"); assertEquals(w.pv, r.pv, "pv $tag"); assertEquals(w.since, r.since, "since $tag")
    }

    @Test fun codesRoundTrip() {
        // A code made by the web game opens here.
        val c = g["code"]!!
        val r = e.readCode(c["text"]!!.str!!)
        sameCode(r, Player.fromJ(c["read"]!!), "web")
        assertFalse(r.prog.isEmpty())
        // And a code made here opens here, with nothing lost.
        val made = e.packCode(Player.fromJ(c["pl"]!!))
        System.getProperty("MADDER_CODE_OUT")?.let { File(it).writeText(made) }
        val again = e.readCode(made)
        assertEquals(r.found, again.found); assertEquals(r.done, again.done); assertEquals(r.prog, again.prog)
    }

    @Test fun aCodeMadeBySwiftOpens() {
        val path = System.getProperty("MADDER_SWIFT_CODE") ?: return
        val r = e.readCode(File(path).readText())
        val w = Player.fromJ(g["code"]!!["read"]!!)
        assertEquals(w.found, r.found); assertEquals(w.done, r.done); assertEquals(w.prog, r.prog)
    }

    @Test fun hostileCodes() {
        for ((i, h) in g["hostile"]!!.arr!!.withIndex()) {
            val w = h["read"]
            if (w == null || w is J.Null) { assertFailsWith<NotACode> { e.readCode(h["text"]!!.str!!) }; continue }
            sameCode(e.readCode(h["text"]!!.str!!), Player.fromJ(w), "hostile $i")
        }
        assertFailsWith<NotACode> { e.readCode("hello") }
        assertFailsWith<NotACode> { e.readCode("MADDER1.!!!") }
    }

    @Test fun merge() {
        val a = e.newPlayer("A", "2026-12-26")
        a.done = mutableMapOf("p:1" to 9, "p:2" to 4); a.found["3"] = "2026-12-30"; a.jar = 1
        val sh = e.shuffled(e.board("d:2026-12-28:main"))
        a.prog["d:2026-12-28:main"] = Progress(sh, 2, 1, 0, 0, null)
        val b = e.newPlayer("B", "2026-12-20")
        b.done = mutableMapOf("p:1" to 5, "p:3" to 8, "d:2026-12-28:main" to 6); b.found["3"] = "2026-12-27"; b.found["5"] = "2026-12-28"; b.endless = 4; b.jar = 4; b.star = mutableMapOf("p:1" to 1)
        b.prog["n:2"] = Progress(listOf(0), 1, 1, 0, 0, null)
        val gained = e.mergeInto(a, b)
        val m = g["merge"]!!; val w = Player.fromJ(m["result"]!!)
        assertEquals(m["gained"]!!.int, gained)
        assertEquals(w.done, a.done); assertEquals(w.found, a.found); assertEquals(w.star, a.star); assertEquals(w.jar, a.jar)
        assertEquals(w.endless, a.endless); assertEquals(w.since, a.since); assertEquals(w.prog.keys.sorted(), a.prog.keys.sorted())
    }

    @Test fun helpers() {
        for ((id, w) in g["help"]!!.obj!!) {
            val b = e.board(id); val p = ints(w["q"])!!
            assertEquals(w["solved"]!!.bool, e.solved(b, p), id); assertEquals(w["solvedId"]!!.bool, e.solved(b, List(b.n) { it }), id)
            assertEquals(w["target"]!!.int, e.target(b), id); assertEquals(w["room"]!!.int, e.room(b), id); assertEquals(w["fits"]!!.bool, e.fits(b, p), id)
            assertEquals(ints(w["move"]), e.helpMove(b, p)?.let { listOf(it.from, it.to) }, id)
        }
    }

    @Test fun shuffleIsAlwaysAPuzzle() {
        for (id in listOf("p:5", "p:60", "d:2026-12-28:long", "n:7")) {
            val b = e.board(id)
            repeat(20) {
                val p = e.shuffled(b)
                assertEquals(b.n, p.toSet().size); assertTrue(b.fix.all { p[it] == it }); assertFalse(e.solved(b, p), id)
            }
        }
    }

    @Test fun aWholeBoardCanBePlayed() {
        val pl = e.newPlayer("Me", "2026-12-26")
        val s = e.openBoard(pl, "p:1")
        assertFalse(s.done)
        var guard = 0
        while (!s.done && guard++ < 20) assertNotNull(e.place(s, pl, "2026-12-26").takeIf { true } ?: if (s.done) Move(0, 0) else null)
        assertTrue(s.done); assertTrue(pl.done.containsKey("p:1")); assertEquals(1, pl.run!!.n)
    }

    @Test fun storeSurvivesSaveAndLoad() {
        val s = e.newStore("2026-12-26")
        val pl = s.players["p1"]!!
        e.finish(pl, "p:1", 4, "2026-12-26", true); pl.open = true
        val back = e.decodeStore(e.encodeStore(s), "2026-12-27")
        assertEquals(pl, back.players["p1"])
        assertEquals("p1", e.decodeStore("not json", "2026-12-27").cur)
    }
}
