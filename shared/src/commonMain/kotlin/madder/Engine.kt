package madder

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** JavaScript's Math.hypot (V8's scaled, compensated sum), so near-ties go the same way in every game. */
internal fun hyp(v: List<Double>): Double {
    var mx = 0.0
    for (x in v) mx = max(mx, abs(x))
    if (mx == 0.0) return 0.0
    var sum = 0.0; var comp = 0.0
    for (x in v) {
        val n = abs(x) / mx
        val summand = n * n - comp
        val pre = sum + summand
        comp = (pre - sum) - summand
        sum = pre
    }
    return sqrt(sum) * mx
}
internal fun hyp(a: Double, b: Double): Double = hyp(listOf(a, b))
internal fun labDist(a: Lab, b: Lab): Double = hyp(listOf(a[0] - b[0], a[1] - b[1], a[2] - b[2]))

data class Lay(val shape: String, val size: Int? = null)
class LevelSpec(val lay: Lay, val loose: Int, val want: Double, val rest: Boolean, val ch: Int, val tw: String?)
class Dailies(val main: String, val quick: String, val long: String)
class Twisted(val labs: List<Lab>, var order: List<Int>)

/** Builds every board from its id alone, the same way for every player and on every device. */
class Engine {
    val pigments: List<Pigment>
    val shapeKeys: List<String>
    val hat: Hat
    val wall: Wall
    val rose: List<RoseTile>
    internal val shapes: Map<String, List<ShapeSize>>
    internal val plain = HashMap<String, ShapeSize>()
    internal val geos = HashMap<String, Geo>()
    internal val cache = HashMap<String, Board>()
    internal val fittedCache = HashMap<String, Board>()
    internal val pigIndexByName: Map<String, Int>
    val eventOf: Map<Int, Int>
    val starters: List<Int>
    internal val usable: List<Int>
    var levels: List<LevelSpec> = emptyList(); private set
    var newShapes: Map<String, Int> = emptyMap(); private set
    var tips: Map<Int, String> = emptyMap(); private set
    val sets: List<EngineSet>

    class EngineSet(val name: String, val text: String, val has: List<Int>)

    init {
        val j = parseJson(madderDataJson)
        fun nums(x: J): List<Double> = x.arr!!.map { it.num!! }
        fun size(x: J) = ShapeSize(x["w"]!!.num!!, x["h"]!!.num!!, x["t"]!!.arr!!.map { nums(it) })
        pigments = j["pigments"]!!.arr!!.map { Pigment(it["n"]!!.str!!, it["h"]!!.str!!, it["g"]!!.int!!, it["t"]!!.str!!) }
        val fam = j["shapes"]!!.arr!!
        shapeKeys = fam.map { it["k"]!!.str!! }
        shapes = fam.associate { it["k"]!!.str!! to it["sizes"]!!.arr!!.map { s -> size(s) } }
        hat = Hat(j["hat"]!!["w"]!!.num!!, j["hat"]!!["h"]!!.num!!, nums(j["hat"]!!["t"]!!))
        wall = Wall(j["wall"]!!["w"]!!.num!!, j["wall"]!!["h"]!!.num!!, j["wall"]!!["t"]!!.arr!!.map { nums(it) }, j["wall"]!!["a"]!!.arr!!.map { it.int!! })
        rose = j["rose"]!!.arr!!.map { RoseTile(it["n"]!!.int!!, it["k"]!!.int!!, nums(it["q"]!!)) }
        pigIndexByName = pigments.mapIndexed { i, p -> p.n to i }.toMap()
        val eo = HashMap<Int, Int>()
        EVENTS.forEachIndexed { k, e -> for (g in e.gifts) pigIndexByName[g]?.let { eo[it] = k } }
        eventOf = eo
        starters = STARTER_NAMES.map { pigIndexByName[it]!! }
        usable = pigments.indices.filter { pigments[it].n !in listOf("Lamp black", "Lead white") }
        sets = SET_DEFS.map { EngineSet(it.name, it.text, it.has.map { n -> pigIndexByName[n]!! }) }
        buildLevels()
    }

    fun pigIndex(name: String): Int = pigIndexByName[name] ?: -1

    // ---- tile layouts

    internal fun centerOf(q: List<Double>): List<Double> {
        var A = 0.0; var X = 0.0; var Y = 0.0
        var i = 0
        while (i < q.size) {
            val j = (i + 2) % q.size
            val c = q[i] * q[j + 1] - q[j] * q[i + 1]
            A += c; X += (q[i] + q[j]) * c; Y += (q[i + 1] + q[j + 1]) * c
            i += 2
        }
        return listOf(X / (3 * A), Y / (3 * A))
    }

    internal fun layout(k: String): ShapeSize {
        plain[k]?.let { return it }
        val t = ArrayList<List<Double>>()
        val w = 1000.0
        val h: Double
        if (k[0] == 's') {
            val n = k.substring(1).toInt().toDouble(); val s = 60.0; val x = (w - s) / n
            h = min(420.0, x * 2.1)
            for (i in 0 until n.toInt()) {
                val fi = i.toDouble()
                t.add(listOf(fi * x, 0.0, (fi + 1) * x, 0.0, (fi + 1) * x + s, h / 2, (fi + 1) * x, h, fi * x, h, fi * x + s, h / 2))
            }
        } else {
            val c = k[1] - '0'; val r = k[2] - '0'; val x = w / c
            h = x * r
            for (j in 0 until r) for (i in 0 until c) {
                val fi = i.toDouble(); val fj = j.toDouble()
                t.add(listOf(fi * x, fj * x, (fi + 1) * x, fj * x, (fi + 1) * x, (fj + 1) * x, fi * x, (fj + 1) * x))
            }
        }
        val S = ShapeSize(w, h, t)
        plain[k] = S
        return S
    }

    fun geo(shape: String, size: Int? = null): Geo {
        val key = shape + "/" + (size?.toString() ?: "-")
        geos[key]?.let { return it }
        val S = if (size == null) layout(shape) else shapes[shape]!![size]
        val c = S.t.map { centerOf(it) }
        val X = c.map { it[0] }; val Y = c.map { it[1] }
        val x0 = X.min(); val x1 = X.max(); val y0 = Y.min(); val y1 = Y.max()
        fun at(u: Double, v: Double): Int {
            val x = x0 + u * (x1 - x0); val y = y0 + v * (y1 - y0)
            var b = 0
            for (i in c.indices) if (hyp(c[i][0] - x, c[i][1] - y) < hyp(c[b][0] - x, c[b][1] - y)) b = i
            return b
        }
        val spots = mutableListOf(0.0 to 0.0, 1.0 to 0.0, 0.0 to 1.0, 1.0 to 1.0)
        if (S.t.size > 60) spots += listOf(0.5 to 0.0, 0.5 to 1.0, 0.0 to 0.5, 1.0 to 0.5)
        val fix = ArrayList<Int>()
        for (s in spots) { val b = at(s.first, s.second); if (b !in fix) fix.add(b) }
        val uv = c.map { listOf((it[0] - x0) / (x1 - x0), if (y1 - y0 < 1) 0.0 else (it[1] - y0) / (y1 - y0)) }
        val g = Geo(S, c, uv, fix)
        geos[key] = g
        return g
    }

    fun roomFor(shape: String, size: Int?): Int { val g = geo(shape, size); return g.S.t.size - g.fix.size }

    // ---- the level path

    private fun buildLevels() {
        val out = ArrayList<LevelSpec>()
        for ((k, c) in CHAPTERS.withIndex()) {
            for (i in 0 until PER) {
                val rest = i == 5 || i == 10
                val t = i.toDouble() / (PER - 1).toDouble()
                var loose = jsRound((c.from.toDouble() + (c.to - c.from).toDouble() * t) * (if (rest) 0.7 else 1.0)).toInt()
                var lay: Lay
                if (k == 0) { lay = Lay(STRIPS[i]); loose = STRIP_LOOSE[i] }
                else if (k == 1) lay = Lay(GRIDS[i])
                else {
                    val sh = c.shapes!!; val n = sh.size
                    val shape = if (n == 1 || i < 2 || (i % 2 == 1 && n < 5)) sh[0] else sh[(if (n < 5) 1 else 0) + (if (n < 5) (i shr 1) % (n - 1) else i % n)]
                    var size = c.size
                    while (size < 2 && roomFor(shape, size) < loose) size += 1
                    while (size > 0 && c.size == 0 && roomFor(shape, size - 1) >= loose) size -= 1
                    lay = Lay(shape, size)
                }
                if (k == 2 && i > 1 && i % 2 == 0) lay = Lay(if (i < 8) "g44" else "g54")
                val tw: String? = if (k < 2) null else if (i == 7) TWIST_ORDER[(k - 2) % 4] else if (i == 12 && k > 5) TWIST_ORDER[k % 4] else null
                if (tw == "memory") { loose = min(9, 4 + (k - 2) / 3); lay = if (k < 6) Lay("g44") else Lay(lay.shape, 0) }
                if (tw == "mirror" || tw == "single") loose = min(loose, if (tw == "mirror") 24 else 30)
                out.add(LevelSpec(lay, max(2, loose), c.want * (if (rest) 1.25 else 1.0), rest, k, tw))
            }
        }
        levels = out
        val ns = LinkedHashMap<String, Int>()
        for ((k, c) in CHAPTERS.withIndex()) if (k > 1) {
            val first = c.shapes!![0]
            if (CHAPTERS.subList(0, k).none { it.shapes?.contains(first) ?: false }) ns[first] = k * PER + 1
        }
        newShapes = ns
        val tp = TIP_TEXT.toMutableMap()
        for ((k, n) in ns) if (tp[n] == null) tp[n] = "A new shape: " + SHAPE_NAMES[k]!!.lowercase() + "."
        tips = tp
    }

    // ---- colors for boards

    internal fun blend(g: Geo, L: List<Lab>): List<Lab> = g.uv.map { mix(mix(L[0], L[1], it[0]), mix(L[2], L[3], it[0]), it[1]) }

    fun closest(cols: List<Lab>): Double {
        var m = 9.0
        for (i in cols.indices) for (j in 0 until i) m = min(m, labDist(cols[i], cols[j]))
        return m
    }

    fun dailyShapes(day: Int): Dailies {
        if (day >= TEN_FROM) {
            val r = Rng("ten" + ((day - TEN_FROM) / 10).toString())
            val k = shapeKeys.toMutableList()
            r.shuffle(k)
            val o = (day - TEN_FROM) % 10
            return Dailies(k[o], k[(o + 3) % 10], k[(o + 7) % 10])
        }
        val r = Rng("shapes" + floor(day.toDouble() / 5).toInt().toString())
        val k = shapeKeys.subList(0, 5).toMutableList()
        r.shuffle(k)
        val o = ((day % 5) + 5) % 5
        return Dailies(k[o], k[(o + 2) % 5], k[(o + 3) % 5])
    }

    internal fun pickFour(r: Rng): List<Int> {
        val pick = ArrayList<Int>()
        while (pick.size < 4) {
            val i = usable[r.below(usable.size)]
            if (i !in pick) pick.add(i)
        }
        return pick
    }

    internal fun labsOf(pick: List<Int>): List<Lab> = pick.map { lab(pigments[it].h) }
    internal fun vividness(labs: List<Lab>): Double { var s = 0.0; for (l in labs) s += hyp(l[1], l[2]); return s / labs.size }

    /** Orders tiles so that the first few are the easiest to tell apart. With strict, look-alike pairs are left out. */
    internal fun spread(labs: List<Lab>, free: List<Int>, strict: Boolean = false): List<Int> {
        val out = ArrayList<Int>()
        val ths = if (strict) listOf(0.06, 0.045, 0.034, 0.028) else listOf(0.09, 0.06, 0.045, 0.034, 0.026, 0.018, 0.012, 0.0)
        for (th in ths) {
            for (i in free) if (i !in out) {
                val ok = out.all { j -> val d = labDist(labs[i], labs[j]); d >= th || (strict && d < SAME * 0.7) }
                if (ok) out.add(i)
            }
        }
        return out
    }

    internal fun inGamut(c: Lab): Lab {
        var q = c
        var i = 0
        while (i < 30 && labDist(lab(hex(q)), q) > 0.01) { q = listOf(q[0], q[1] * 0.93, q[2] * 0.93); i += 1 }
        return q
    }

    /** Colors for a twisted board, and its loose tiles from easiest to hardest. */
    internal fun twisted(g: Geo, L: List<Lab>, free: List<Int>, tw: String?, cap: Int): Twisted {
        if (tw == "mirror") {
            val labs = g.uv.map { uv -> val f = abs(2 * uv[0] - 1); mix(mix(L[0], L[1], f), mix(L[2], L[3], f), uv[1]) }
            return Twisted(labs, spread(labs, free, true))
        }
        if (tw == "single") {
            val a = L[0][1]; val b = L[0][2]; val k = 0.17 / max(0.05, hyp(a, b))
            fun c(l: Double, s: Double): Lab = inGamut(listOf(l, a * k * s, b * k * s))
            val labs = blend(g, listOf(c(0.9, 0.12), c(0.76, 1.0), c(0.36, 0.1), c(0.44, 0.95)))
            return Twisted(labs, spread(labs, free))
        }
        val labs = blend(g, L); val order = spread(labs, free)
        if (tw != "memory") return Twisted(labs, order)
        val o = order.take(cap); val out = labs.toMutableList()
        val s = max(1, o.size shr 1)
        for ((i, x) in o.withIndex()) out[x] = labs[o[(i + s) % o.size]]
        return Twisted(out, o)
    }

    internal fun pack(id: String, g: Geo, o: Twisted, title: String, note: String, tip: String, tw: String?, lock: Boolean, level: Int? = null, endless: Int? = null): Board {
        val ord = o.order.toSet()
        return Board(id, g, o.labs, o.labs.map { hex(it) }, o.order, o.labs.indices.filter { it !in ord }, null, o.labs.size, title, note, tip, tw, lock, level, endless)
    }

    // ---- boards

    fun board(id: String): Board {
        cache[id]?.let { return it }
        val a = id.split(":")
        val b = when (a[0]) {
            "p" -> levelBoard(id, a[1].toInt())
            "n" -> endlessBoard(id, a[1].toInt())
            "w" -> weekendBoard(id, a[1], a[2].toInt())
            else -> plainBoard(id, a)
        }
        cache[id] = b
        return b
    }

    internal fun plainBoard(id: String, a: List<String>): Board {
        val shape: String; val size: Int
        var L: List<Lab> = emptyList(); var names: List<Int>? = null
        val title: String; val note: String
        if (a[0] == "d") {
            val day = dayNum(a[1])
            val s = dailyShapes(day)
            shape = if (a[2] == "main") s.main else if (a[2] == "quick") s.quick else s.long
            size = SIZES[a[2]]!!
            val g = geo(shape, size)
            var best = -1.0
            for (k in 0 until 14) {
                val r = Rng("$id/$k")
                val pick = pickFour(r)
                val l = labsOf(pick); val cols = blend(g, l)
                val score = min(closest(cols), 0.022) + vividness(cols) * 0.12
                if (score > best) { best = score; L = l; names = pick }
            }
            title = SHAPE_NAMES[shape]!!; note = SHAPE_NOTES[shape]!!
        } else if (a[0] == "e") {
            val e = EVENTS.first { it.id == a[1] }; val n = a[3].toInt(); val t = (n - 1).toDouble() / 11
            shape = listOf("seed", "rhomb", "hat", "rose", "cairo")[n % 5]
            size = if (n < 9) (if (n % 3 == 0) 1 else if (n < 4) 0 else 1) else 2
            fun sh(c: Lab, d: Double): Lab = listOf(c[0] + d, c[1], c[2])
            L = listOf(sh(ramp(e.stops, t - 0.12), -0.08), ramp(e.stops, t + 0.2), ramp(e.stops, t - 0.2), sh(ramp(e.stops, t + 0.1), 0.1))
            val ttl = (if (e.id == "night") "Night " else "Day ") + n.toString(); val nt = e.name
            if (n % 3 == 0) {
                val g = geo(shape, size)
                val r = Rng(id)
                val free = g.c.indices.filter { it !in g.fix }.toMutableList()
                r.shuffle(free)
                val o = twisted(g, if (e.twist == "single") listOf(ramp(e.stops, t)) else L, free, e.twist, 9)
                return pack(id, g, o, ttl, nt, TWISTS[e.twist]!!.tip, e.twist, e.twist == "memory")
            }
            title = ttl; note = nt
        } else {
            shape = a[1]; size = if (a.size > 3) a[3].toInt() else 1
            names = a[2].split(",").map { it.toInt() }
            L = names.map { lab(pigments[it].h) }
            title = "Your board"; note = "Mixed from your own shelf."
        }
        val g = geo(shape, size); val labs = blend(g, L)
        return Board(id, g, labs, labs.map { hex(it) }, null, g.fix, names, g.S.t.size, title, note)
    }

    internal fun makeBoard(id: String, lay: Lay, loose: Int, want: Double, tw: String?, title: String = "", note: String = "", tip: String = "", lock: Boolean = false, level: Int? = null, endless: Int? = null): Board {
        val g = geo(lay.shape, lay.size); val N = g.S.t.size
        val ends = ArrayList<Int>()
        for (i in (if (lay.shape[0] == 's' && lay.size == null) listOf(0, N - 1) else g.fix)) if (i !in ends) ends.add(i)
        if (tw != null && tw != "lantern") {
            var best = -1e9
            var out: Twisted? = null
            for (c in 0 until 12) {
                val r = Rng("$id/t$c")
                val pick = pickFour(r)
                val free = g.c.indices.filter { it !in ends }.toMutableList()
                r.shuffle(free)
                val o = twisted(g, labsOf(pick), free, tw, loose)
                o.order = o.order.take(loose)
                var vs = 0.0; for (l in o.labs) vs += hyp(l[1], l[2])
                val vivid = vs / N
                val score = o.order.size.toDouble() / loose * 3 + (if (tw == "mirror") 0.0 else min(closest(o.order.map { o.labs[it] }) / want, 1.0)) + vivid * 2
                if (score > best) { best = score; out = o }
            }
            return pack(id, g, out!!, title, note, tip, tw, lock || tw == "memory", level, endless)
        }
        var best = -1e9
        var outLabs: List<Lab> = emptyList(); var outMv: List<Int> = emptyList()
        for (c in 0 until 40) {
            val r = Rng("$id/$c")
            val pick = pickFour(r)
            val labs = blend(g, labsOf(pick))
            val free = labs.indices.filter { it !in ends }.toMutableList()
            r.shuffle(free)
            val mv = free.take(loose); val near = closest(mv.map { labs[it] })
            val vivid = vividness(labs)
            val pen = if (id == "p:1" && mv.size > 1 && abs(mv[0] - mv[1]) < 2) 9.0 else 0.0
            val score = min(near / want, 1.0) + vivid * 2 - pen
            if (score > best) { best = score; outLabs = labs; outMv = mv }
        }
        val mvs = outMv.toSet()
        return Board(id, g, outLabs, outLabs.map { hex(it) }, null, outLabs.indices.filter { it !in mvs }, null, N, title, note, tip, tw, lock, level, endless)
    }

    internal fun levelBoard(id: String, n: Int): Board {
        val s = levels[n - 1]
        return makeBoard(id, s.lay, s.loose, s.want, s.tw, "Level $n", CHAPTERS[s.ch].name, tips[n] ?: (s.tw?.let { TWISTS[it]!!.tip } ?: ""), n <= LOCKS_UNTIL, n)
    }

    /** Endless: every board can be made from its number alone. Five steps up, then back to an easier one. */
    fun endlessSpec(n: Int): Triple<Lay, Int, Double> {
        val k = shapeKeys.toMutableList()
        val r = Rng("order" + ((n - 1) / 10).toString())
        r.shuffle(k)
        val step = (n - 1) % 5; val shape = k[(n - 1) % 10]; val size = if (step < 2) 1 else 2
        return Triple(Lay(shape, size), min(listOf(24, 34, 46, 58, 72)[step], roomFor(shape, size)), listOf(0.026, 0.022, 0.02, 0.018, 0.016)[step])
    }

    internal fun endlessBoard(id: String, n: Int): Board {
        val s = endlessSpec(n)
        return makeBoard(id, s.first, s.second, s.third, null, "Endless $n", "Endless", endless = n)
    }

    // ---- weekends

    fun saturday(n: Int): Int = n - ((n + 5) % 7)
    fun weekendTwist(sat: Int): String = TWIST_ORDER[(((sat - 2) / 7) % 4 + 4) % 4]

    internal fun weekendBoard(id: String, key: String, n: Int): Board {
        val tw = weekendTwist(dayNum(key))
        val k = shapeKeys.toMutableList()
        val r0 = Rng("week$key")
        r0.shuffle(k)
        val size = if (n == 1 || tw == "memory") 0 else 1
        val g = geo(k[n], size)
        val loose = if (tw == "memory") listOf(5, 7, 9)[n - 1] else g.S.t.size - g.fix.size
        val b = makeBoard(id, Lay(k[n], size), loose, 0.03, tw)
        b.lock = tw == "memory"; b.title = "Weekend $n"; b.note = "Weekend: " + TWISTS[tw]!!.name; b.tip = TWISTS[tw]!!.tip
        return b
    }
}
