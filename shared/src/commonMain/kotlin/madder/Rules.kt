package madder

import kotlin.math.max
import kotlin.math.min

class EventState(val live: Boolean, val e: EventDef, val year: Int, val start: Int, var open: Int, val ends: String, val last: String)
class WeekendState(val live: Boolean, val sat: String, val sun: String, val tw: String)
class Move(val from: Int, val to: Int)

class NotACode : Exception("not a Madder code")

// ---- what a player has opened

fun Engine.newPlayer(name: String, today: String): Player {
    val f = LinkedHashMap<String, String>()
    for (i in starters) f[i.toString()] = ""
    val order = listOf(1, 3, 0, 2).map { starters[it] }
    return Player(name = name, since = today, found = f, mix = MixSetup("seed", 0, order))
}

fun Engine.pathDone(pl: Player): Int {
    var n = 0
    while (n < LAST && pl.done["p:${n + 1}"] != null) n++
    return n
}
fun Engine.isOpen(pl: Player, k: String): Boolean = pl.open == true || pl.had?.get(k) != null || OPENS[k] == null || pathDone(pl) >= OPENS[k]!!
fun Engine.tabOpen(pl: Player, t: String): Boolean = isOpen(pl, if (t == "today") "quick" else t)
fun Engine.shapeOpen(pl: Player, s: String): Boolean = s in PLAIN_FIVE || pl.open == true || pathDone(pl) >= (newShapes[s] ?: Int.MAX_VALUE)
fun Engine.endlessOpen(pl: Player): Boolean = pl.open == true || pathDone(pl) >= LAST
fun Engine.heroSize(pl: Player): String = if (isOpen(pl, "main")) "main" else "quick"

/** Version 2 stretched the path from 60 levels to 300. Players keep what the shorter path had opened for them. */
fun Engine.upgrade(pl: Player) {
    if (pl.pv == 2) return
    val n = pathDone(pl)
    val had = pl.had ?: mutableMapOf()
    for ((k, v) in OLD_OPENS) if (n >= v) had[k] = 1
    pl.had = had
    for (id in pl.prog.keys.filter { it.startsWith("p:") }) pl.prog.remove(id)
    pl.pv = 2
}

// ---- boards matched to the player

/** The biggest loose-tile count over the player's last seven path levels, twists left out. */
fun Engine.skill(pl: Player): Double {
    val n = pathDone(pl)
    if (pl.full == true || n >= LAST) return 1e9
    val slice = levels.subList(max(0, n - 6), min(n, levels.size - 1) + 1)
    return (slice.filter { it.tw == null }.maxOfOrNull { it.loose } ?: 2).toDouble()
}
fun Engine.room(b: Board): Int = b.n - b.fix.size

fun Engine.looseFor(pl: Player, id: String): Int {
    val a = id.split(":"); val b = board(id)
    val k = when (a[0]) {
        "d" -> REACH[a[2]]!!
        "e" -> 0.8 + (a[3].toInt() - 1).toDouble() / 11 * 0.7
        "w" -> listOf(0.8, 1.0, 1.25)[a[2].toInt() - 1]
        "x" -> 1.2
        else -> 0.0
    }
    if (k == 0.0) return room(b)
    val want = jsRound(skill(pl) * k * (if (b.tw == "memory") 0.4 else 1.0))
    return min(room(b).toDouble(), max(4.0, want)).toInt()
}

fun Engine.fitted(id: String, loose: Int): Board {
    val b = board(id)
    if (!(loose < room(b))) return b
    val key = "$id/$loose"
    fittedCache[key]?.let { return it }
    var base = b
    if (b.order == null) {
        val r = Rng("order$id")
        val fx = b.fix.toSet()
        val f = b.labs.indices.filter { it !in fx }.toMutableList()
        r.shuffle(f)
        base = b.copy(order = spread(b.labs, f))
        cache[id] = base
    }
    val mv = base.order!!.take(loose).toSet()
    val out = base.copy(fix = base.labs.indices.filter { it !in mv })
    fittedCache[key] = out
    return out
}

/** The board as this player sees it. One already begun keeps the size it began with. */
fun Engine.myBoard(pl: Player, id: String): Board {
    pl.prog[id]?.let { return fitted(id, it.l ?: Int.MAX_VALUE) }
    return fitted(id, looseFor(pl, id))
}

/** Every shuffle can be sorted in one move fewer than its loose tiles. The target leaves some slack. */
fun Engine.target(b: Board): Int { val n = room(b) - 1; return n + kotlin.math.ceil(n.toDouble() * 0.4).toInt() }
fun Engine.fits(b: Board, p: List<Int>): Boolean = p.size == b.n && b.fix.all { p[it] == it }
fun Engine.inPlace(b: Board, p: List<Int>, i: Int): Boolean = p[i] == i || labDist(b.labs[p[i]], b.labs[i]) < SAME
fun Engine.solved(b: Board, p: List<Int>): Boolean = p.indices.all { inPlace(b, p, it) }

/** The swap that puts one more tile right: (from, to). Prefers a misplaced twin over breaking a finished spot. */
fun Engine.helpMove(b: Board, p: List<Int>): Move? {
    val i = p.indices.firstOrNull { !inPlace(b, p, it) } ?: return null
    val k = p.indices.firstOrNull { j -> j != i && !inPlace(b, p, j) && labDist(b.labs[p[j]], b.labs[i]) < SAME }
    return Move(k ?: p.indexOf(i), i)
}

/** A fresh shuffle: every loose tile is out of place. [pick] gives a whole number from 0 up to but not including n. */
fun Engine.shuffled(b: Board, pick: (Int) -> Int): List<Int> {
    val fx = b.fix.toSet()
    val f = (0 until b.n).filter { it !in fx }
    var p: List<Int>
    do {
        val s = f.toMutableList()
        var i = s.size - 1
        while (i > 0) { val j = pick(i + 1); val t = s[i]; s[i] = s[j]; s[j] = t; i-- }
        val q = MutableList(b.n) { it }
        for ((i2, x) in s.withIndex()) q[x] = s[(i2 + 1) % s.size]
        p = q
    } while (solved(b, p) && f.any { labDist(b.labs[it], b.labs[f[0]]) >= SAME })
    return p
}
fun Engine.shuffled(b: Board): List<Int> = shuffled(b) { n -> kotlin.random.Random.nextInt(n) }

// ---- events and weekends

fun Engine.eventState(today: String): EventState {
    val n = dayNum(today); val y = today.substring(0, 4).toInt()
    var next: EventState? = null
    for (yy in listOf(y - 1, y, y + 1)) for (e in EVENTS) {
        val s = dayNum("$yy-${pad2(e.m)}-${pad2(e.d)}")
        val st = EventState(n >= s && n < s + EVENT_DAYS, e, yy, s, if (n >= s) min(12, n - s + 1) else 0, numKey(s + EVENT_DAYS - 1), numKey(s + 11))
        if (st.live) return st
        if (s > n && (next == null || s < next.start)) next = EventState(false, e, yy, s, 0, st.ends, st.last)
    }
    return next!!
}
fun Engine.eventId(ev: EventState, n: Int): String = "e:${ev.e.id}:${ev.year}:$n"
fun Engine.eventCount(pl: Player, e: EventDef, year: String): Int = (1..12).count { (pl.done["e:${e.id}:$year:$it"] ?: 0) > 0 }

fun Engine.weekendState(today: String): WeekendState {
    val n = dayNum(today); val s = saturday(n); val live = n - s < 2; val sat = if (live) s else s + 7
    return WeekendState(live, numKey(sat), numKey(sat + 1), weekendTwist(sat))
}
fun Engine.weekendId(w: WeekendState, n: Int): String = "w:${w.sat}:$n"
fun Engine.weekendCount(pl: Player, w: WeekendState): Int = (1..3).count { pl.done[weekendId(w, it)] != null }
fun Engine.weekendsDone(pl: Player): Int {
    val c = HashMap<String, Int>()
    for (id in pl.done.keys) if (id.startsWith("w")) { val k = id.split(":")[1]; c[k] = (c[k] ?: 0) + 1 }
    return c.values.count { it == 3 }
}

// ---- pigments and gifts

fun Engine.hidden(pl: Player): List<Int> = pigments.indices.filter { pl.found[it.toString()] == null && eventOf[it] == null }
fun Engine.dailyGift(pl: Player, seed: String): Int {
    val h = hidden(pl)
    val r = Rng("gift$seed")
    return if (h.isEmpty()) -1 else h[kotlin.math.floor(r.next() * h.size).toInt()]
}
/** The path's pigments are held back for it, so the last one is found at level 300. Everything else fills the jar. */
fun Engine.stopsLeft(pl: Player): Int = PATH_GIFT_STOPS.count { pl.done["p:$it"] == null }
fun Engine.spare(pl: Player): Int = hidden(pl).size - stopsLeft(pl)
/** With fewer pigments left than gift levels, the gifts are spread out evenly. */
fun Engine.giftDue(left: Int, stops: Int): Boolean {
    if (left < 1 || stops < 1) return false
    val c = (stops + left - 1) / left
    return c == 1 || stops % c == 1
}
fun Engine.nextGift(pl: Player): Int {
    val left = hidden(pl).size
    var stops = stopsLeft(pl)
    for (n in PATH_GIFT_STOPS) {
        if (pl.done["p:$n"] != null) continue
        if (giftDue(left, stops)) return n
        stops -= 1
    }
    return 0
}

/** Records a finished board and returns the pigments it earned. */
fun Engine.finish(pl: Player, id: String, moves: Int, today: String, star: Boolean): List<Int> {
    val a = id.split(":")
    val got = ArrayList<Int>()
    val stops = stopsLeft(pl)
    pl.prog.remove(id)
    if (star) pl.star[id] = 1
    val first: Boolean
    if (a[0] == "n") {
        val n = a[1].toInt()
        first = n > pl.endless
        if (first) pl.endless = n
    } else {
        first = pl.done[id] == null
        if (first || moves < pl.done[id]!!) pl.done[id] = moves
    }
    if (!first) return got
    fun give(i: Int) { if (i >= 0 && pl.found[i.toString()] == null) { pl.found[i.toString()] = today; got.add(i) } }
    if (a[0] == "p" && PATH_GIFT_STOPS.contains(a[1].toInt()) && giftDue(hidden(pl).size, stops)) give(dailyGift(pl, "path" + a[1]))
    if (a[0] in listOf("d", "w", "n") && spare(pl) > 0) {
        pl.jar += 1
        if (pl.jar >= JAR) { pl.jar = 0; give(dailyGift(pl, id)) }
    }
    if (a[0] == "e") {
        val e = EVENTS.first { it.id == a[1] }; val c = eventCount(pl, e, a[2])
        for ((k, n) in GIFT_AT.withIndex()) if (c >= n) give(pigIndex(e.gifts[k]))
    }
    return got
}

// ---- things to earn

fun Engine.setDone(pl: Player, k: Int): Boolean = sets[k].has.all { pl.found[it.toString()] != null }
fun Engine.bgOpen(pl: Player, i: Int): Boolean {
    if (i < 0 || i >= BGS.size) return false
    val b = BGS[i]
    b.set?.let { return setDone(pl, it) }
    b.endless?.let { return pl.endless >= it }
    return true
}
fun Engine.finOpen(pl: Player, i: Int): Boolean = i >= 0 && i < FINISHES.size && weekendsDone(pl) >= FINISHES[i].weekends
/** What a player has opened, by name, so a win can say what is new. */
fun Engine.earned(pl: Player): List<String> {
    val out = ArrayList<String>()
    for (k in sets.indices) if (setDone(pl, k)) {
        val bg = BGS.first { it.set == k }
        out.add("Set finished: ${sets[k].name}. The ${bg.name} background is yours.")
    }
    for ((i, b) in BGS.withIndex()) if (b.endless != null && bgOpen(pl, i)) out.add("The ${b.name} background is yours.")
    for ((i, f) in FINISHES.withIndex()) if (i > 0 && finOpen(pl, i)) out.add("A new finish is yours: ${f.name}. Choose it on the You screen.")
    return out
}

fun Engine.tidy(pl: Player, today: String) {
    val n = dayNum(today); val yr = today.substring(0, 4).toInt()
    for ((id, q) in pl.prog.entries.toList()) {
        val a = id.split(":")
        val old = (a[0] == "d" && dayNum(a[1]) < n - 7) || (a[0] == "x" && n - q.d > 30) || (a[0] == "w" && dayNum(a[1]) < n - 7) || (a[0] == "e" && a[2].toInt() < yr - 1)
        if (old) pl.prog.remove(id)
    }
}
