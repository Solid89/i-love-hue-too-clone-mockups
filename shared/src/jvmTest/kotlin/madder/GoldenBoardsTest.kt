package madder

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals

// The expected values were recorded from the web game (ios/tools/export_golden.js).
// A failure here means the Kotlin rules have drifted from the web rules.
object Golden {
    val engine = Engine()
    val j: J = parseJson(File(System.getProperty("madder.golden") ?: "../ios/Tests/MadderCoreTests/golden.json").readText())
}

class GoldenBoardsTest {
    private val e = Golden.engine
    private val g = Golden.j

    private fun ints(x: J?): List<Int>? = x?.arr?.map { it.int!! }

    @Test fun everyBoardMatches() {
        val bad = ArrayList<String>()
        val boards = g["boards"]!!.obj!!
        for ((id, w) in boards.entries.sortedBy { it.key }) {
            val b = e.board(id)
            val why = ArrayList<String>()
            if (b.n != w["n"]!!.int) why.add("n ${b.n} vs ${w["n"]!!.int}")
            if (b.fix != ints(w["fix"])) why.add("fix")
            val cols = w["cols"]!!.arr!!.map { it.str!! }
            if (b.cols != cols) why.add("cols ${b.cols.zip(cols).count { it.first != it.second }} differ")
            if (b.order != ints(w["order"])) why.add("order")
            if (b.tw != w["tw"]?.str) why.add("tw")
            if (b.title != w["title"]!!.str || b.note != w["note"]!!.str || b.tip != w["tip"]!!.str) why.add("text")
            if (b.lock != w["lock"]!!.bool) why.add("lock")
            if (b.names != ints(w["names"])) why.add("names")
            if (b.geo.S.t.size != w["geoN"]!!.int || b.geo.fix != ints(w["geoFix"])) why.add("geo")
            val l0 = w["lab0"]!!.arr!!.map { it.num!! }; val l1 = w["labLast"]!!.arr!!.map { it.num!! }
            for (i in 0 until 3) if (kotlin.math.abs(b.labs[0][i] - l0[i]) > 1e-9 || kotlin.math.abs(b.labs.last()[i] - l1[i]) > 1e-9) { why.add("lab"); break }
            if (why.isNotEmpty()) bad.add("$id: ${why.joinToString(", ")}")
        }
        assertTrue(bad.isEmpty(), "${bad.size} of ${boards.size} boards differ:\n" + bad.take(25).joinToString("\n"))
    }

    @Test fun fittedBoards() {
        for ((key, w) in g["fitted"]!!.obj!!) {
            val i = key.lastIndexOf('/')
            val b = e.fitted(key.substring(0, i), key.substring(i + 1).toInt())
            assertEquals(ints(w["fix"]), b.fix, key)
            assertEquals(ints(w["order"]), b.order, key)
        }
    }

    @Test fun dailyShapesAndDays() {
        for ((k, w) in g["shapes"]!!.obj!!) {
            val s = e.dailyShapes(k.toInt())
            assertEquals(w["main"]!!.str, s.main, k); assertEquals(w["quick"]!!.str, s.quick, k); assertEquals(w["long"]!!.str, s.long, k)
        }
        for ((k, n) in g["days"]!!.obj!!) { assertEquals(n.int, dayNum(k), k); assertEquals(k, numKey(n.int!!)) }
    }

    @Test fun eventsWeekendsEndless() {
        for ((k, w) in g["events"]!!.obj!!) {
            val s = e.eventState(k)
            assertEquals(w["live"]!!.bool, s.live, k); assertEquals(w["id"]!!.str, s.e.id, k); assertEquals(w["year"]!!.int, s.year, k)
            assertEquals(w["start"]!!.int, s.start, k); assertEquals(w["open"]!!.int, s.open, k); assertEquals(w["ends"]!!.str, s.ends, k); assertEquals(w["last"]!!.str, s.last, k)
        }
        for ((k, w) in g["weekends"]!!.obj!!) {
            val s = e.weekendState(k)
            assertEquals(w["live"]!!.bool, s.live, k); assertEquals(w["sat"]!!.str, s.sat, k); assertEquals(w["sun"]!!.str, s.sun, k); assertEquals(w["tw"]!!.str, s.tw, k)
        }
        for ((k, w) in g["endless"]!!.obj!!) {
            val s = e.endlessSpec(k.toInt())
            val lay = w["lay"]!!.arr!!
            assertEquals(lay[0].str, s.first.shape, k); assertEquals(lay[1].int, s.first.size, k)
            assertEquals(w["loose"]!!.int, s.second, k); assertEquals(w["want"]!!.num!!, s.third, 0.0, k)
        }
    }
}
