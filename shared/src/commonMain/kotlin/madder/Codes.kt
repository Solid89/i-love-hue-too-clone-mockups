package madder

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// Moving to another phone: a text code. Loading one adds to what is there and never removes anything.
// The format is the web game's, so a code from either game opens in the other.

private val dayRe = Regex("^\\d{4}-\\d\\d-\\d\\d$")
private val idRe = Regex("^(d:\\d{4}-\\d\\d-\\d\\d:(quick|main|long)|e:(green|noon|harvest|night):\\d{4}:([1-9]|1[0-2])|x:(hat|rhomb|seed|cairo|rose|brick|scale|floret|spiral|glass):\\d+,\\d+,\\d+,\\d+(:[02])?|w:\\d{4}-\\d\\d-\\d\\d:[123]|p:([1-9]|[1-9]\\d|[12]\\d\\d|300)|n:[1-9]\\d{0,4})$")

/** JavaScript's Number.isInteger. */
private val J.whole: Int? get() { val d = (this as? J.Num)?.v ?: return null; return if (d == kotlin.math.floor(d) && abs(d) < 9e15) d.toLong().toInt() else null }
/** JavaScript truthiness for the values a save holds. */
private val J.truthy: Boolean get() = when (this) { J.Null -> false; is J.Bool -> v; is J.Num -> v != 0.0 && !v.isNaN(); is J.Str -> v.isNotEmpty(); else -> true }
/** JavaScript's `x|0`. */
private val J?.int32: Int get() = when (this) {
    is J.Num -> if (v.isFinite()) max(-9e18, min(9e18, v)).toLong().toInt() else 0
    is J.Bool -> if (v) 1 else 0
    else -> 0
}

@OptIn(ExperimentalEncodingApi::class)
fun Engine.packCode(pl: Player): String {
    val o = LinkedHashMap<String, J>()
    o["name"] = J.Str(pl.name); o["since"] = J.Str(pl.since); o["pv"] = J.Num(pl.pv.toDouble())
    pl.had?.let { h -> o["had"] = J.Obj(h.mapValues { J.Num(it.value.toDouble()) }) }
    o["endless"] = J.Num(pl.endless.toDouble()); o["jar"] = J.Num(pl.jar.toDouble())
    o["star"] = J.Obj(pl.star.mapValues { J.Num(it.value.toDouble()) })
    o["open"] = J.Bool(pl.open == true)
    o["found"] = J.Obj(pl.found.mapValues { J.Str(it.value) })
    o["done"] = J.Obj(pl.done.mapValues { J.Num(it.value.toDouble()) })
    val full = pl.toJ().obj!!["prog"]!!
    o["prog"] = full
    return "MADDER1." + Base64.Default.encode(J.Obj(o).write(sorted = true).encodeToByteArray())
}

/** Reads a code into a partial player (name and mix left empty), keeping only what passes every check. */
@OptIn(ExperimentalEncodingApi::class)
fun Engine.readCode(text: String): Player {
    val t = text.filter { !it.isWhitespace() }
    if (!t.startsWith("MADDER1.")) throw NotACode()
    var b64 = t.substring(8)
    while (b64.length % 4 != 0) b64 += "="
    val o: J = try { parseJson(Base64.Default.decode(b64).decodeToString()) } catch (e: Exception) { throw NotACode() }
    if (o.obj == null) throw NotACode()
    val done = o["done"]?.obj ?: emptyMap()
    val r = Player(name = "", since = "", found = mutableMapOf(), mix = MixSetup("seed", 0, emptyList()))
    r.pv = if (o["pv"]?.whole == 2) 2 else 1
    r.had = mutableMapOf()
    o["endless"]?.whole?.let { if (it > 0 && it < 100_000) r.endless = it }
    o["since"]?.str?.let { if (dayRe.matches(it)) r.since = it }
    val op = o["open"]
    r.open = if (op != null) (if (op is J.Bool) op.v else false) else done.isNotEmpty()
    o["jar"]?.whole?.let { if (it > 0 && it < JAR) r.jar = it }
    fun ok(id: String): Boolean {
        if (!idRe.matches(id)) return false
        val a = id.split(":")
        if (a[0] == "w" && ((dayNum(a[1]) % 7) + 7) % 7 != 2) return false
        if (a[0] == "x" && !a[2].split(",").all { it.toInt() < pigments.size }) return false
        return true
    }
    for ((k, v) in o["found"]?.obj ?: emptyMap()) {
        val i = k.toIntOrNull()
        val s = v.str
        if (i != null && i.toString() == k && i < pigments.size && s != null && (s == "" || dayRe.matches(s))) r.found[k] = s
    }
    for ((k, v) in done) if (ok(k)) v.whole?.let { r.done[k] = it }
    for ((k, v) in o["star"]?.obj ?: emptyMap()) if (ok(k) && v.truthy) r.star[k] = 1
    o["had"]?.obj?.let { h -> for (k in OLD_OPENS.keys) if (h[k]?.truthy == true) r.had!![k] = 1 }
    for ((k, v) in o["prog"]?.obj ?: emptyMap()) {
        if (r.pv != 2 && k.startsWith("p:")) continue
        if (!ok(k)) continue
        val pa = v["p"]?.arr ?: continue
        val b = board(k)
        val p = pa.mapNotNull { it.whole }
        if (p.size != pa.size || p.size != b.n || p.toSet().size != b.n || !p.all { it >= 0 && it < b.n } || !b.fix.all { p[it] == it }) continue
        var l: Int? = null
        v["l"]?.whole?.let { if (it > 1) l = it }
        val q = Progress(p, v["m"].int32, v["d"].int32, min(3, max(0, v["u"].int32)), if (v["k"]?.truthy == true) 1 else 0, l)
        if (q.l == null || fits(fitted(k, q.l!!), q.p)) r.prog[k] = q
    }
    upgrade(r)
    return r
}

/** Adds what a code holds to this player. Returns how many new pigments it brought. */
fun Engine.mergeInto(pl: Player, o: Player): Int {
    for ((k, v) in o.star) pl.star[k] = v
    pl.jar = max(pl.jar, o.jar)
    if (o.open == true) pl.open = true
    o.had?.let { h -> val m = pl.had ?: mutableMapOf(); for ((k, v) in h) m[k] = v; pl.had = m }
    pl.endless = max(pl.endless, o.endless)
    o.seen?.let { s -> val u = pl.seen ?: mutableMapOf(); for ((k, v) in s) if (v) u[k] = true; pl.seen = u }
    o.run?.let { r ->
        val l = pl.run
        if (l != null) {
            val newer = if (r.last > l.last || (r.last == l.last && r.n > l.n)) r else l
            pl.run = Streak(newer.last, newer.n, max(l.best, r.best))
        } else pl.run = r
    }
    val n0 = pl.found.size
    for ((k, v) in o.found) if (pl.found[k] == null || (v.isNotEmpty() && v < pl.found[k]!!)) pl.found[k] = v
    for ((k, v) in o.done) if (pl.done[k] == null || v < pl.done[k]!!) pl.done[k] = v
    for ((k, v) in o.prog) if (pl.done[k] == null && (pl.prog[k] == null || pl.prog[k]!!.m < v.m)) pl.prog[k] = v
    for (k in pl.done.keys.toList()) if (o.done[k] != null) pl.prog.remove(k)
    for (k in pl.prog.keys.toList()) if (k.startsWith("n:") && k.substring(2).toInt() <= pl.endless) pl.prog.remove(k)
    if (o.since.isNotEmpty() && o.since < pl.since) pl.since = o.since
    return pl.found.size - n0
}
