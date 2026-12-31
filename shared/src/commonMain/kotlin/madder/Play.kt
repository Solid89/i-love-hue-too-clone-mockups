package madder

import kotlin.math.max

/** One board being played. The screens draw this; every rule lives in the Engine functions below. */
class PlaySession(var b: Board, var p: MutableList<Int>) {
    var m = 0
    /** Times the player asked for help (Place one). */
    var u = 0
    /** 1 once the player has peeked at a memory board. */
    var k = 0
    val h = ArrayList<Move>()
    var done = false
    var got: List<Int> = emptyList()
    var news: List<String> = emptyList()
    var star = false
    /** True only for the moment a board is finished, not when an old one is reopened. */
    var fresh = false
    /** A memory board shows its answer first. */
    var showing = false
    var last = 0
    /** Copied from the player when the board opens. */
    var lockOn = false
    val placesLeft: Int get() = max(0, PLACES - u)
    companion object { const val PLACES = 3 }
}

enum class SwapResult { Ignored, Moved, Solved }
class NextBoard(val id: String, val label: String)

/** Opens a board. A board already begun carries on from where it was left. */
fun Engine.openBoard(pl: Player, id: String, again: Boolean = false, preview: List<Int>? = null): PlaySession {
    if (again || (pl.prog[id] != null && !fits(myBoard(pl, id), pl.prog[id]!!.p))) pl.prog.remove(id)
    val b = myBoard(pl, id); val q = pl.prog[id]
    val seen = if (id.startsWith("n:")) (b.endless?.let { it <= pl.endless } ?: false) else false
    val done = (pl.done[id] != null || seen) && q == null && !again
    val p: List<Int> = when {
        done -> List(b.n) { it }
        q != null -> q.p
        !again && preview != null && fits(b, preview) -> preview
        else -> shuffled(b)
    }
    val s = PlaySession(b, p.toMutableList())
    s.lockOn = pl.lock == true
    s.m = q?.m ?: 0; s.u = q?.u ?: 0; s.k = q?.k ?: 0; s.done = done
    if (b.tw == "memory" && !done && s.m == 0) s.showing = true
    return s
}

/** Tiles that cannot be moved: the dotted ones, and on locked boards any tile already right. */
fun Engine.stuck(s: PlaySession, i: Int): Boolean = i in s.b.fix || (s.b.lock && s.lockOn && inPlace(s.b, s.p, i))

/** How long a memory board shows its answer, in seconds. */
fun Engine.lookSeconds(s: PlaySession): Double = 3.5 + room(s.b).toDouble() * 0.6
fun Engine.endLook(s: PlaySession) { s.showing = false }
fun Engine.peeked(s: PlaySession) { if (s.b.tw == "memory") s.k = 1 }

fun Engine.keepPlace(pl: Player, s: PlaySession, today: String) {
    pl.prog[s.b.id] = Progress(s.p.toList(), s.m, dayNum(today), s.u, s.k, room(s.b))
}

/** Swaps two tiles. When that finishes the board, the player's record is updated and the session says what was earned. */
fun Engine.swap(s: PlaySession, pl: Player, a: Int, b: Int, today: String, helped: Boolean = false): SwapResult {
    if (s.done || s.showing || a == b || a < 0 || b < 0 || a >= s.b.n || b >= s.b.n || stuck(s, a) || stuck(s, b)) return SwapResult.Ignored
    val t = s.p[a]; s.p[a] = s.p[b]; s.p[b] = t
    s.m += 1
    if (helped) { s.u += 1; s.h.clear() } else s.h.add(Move(a, b))
    s.last = b
    if (solved(s.b, s.p)) {
        s.p = MutableList(s.b.n) { it }
        val was = pathDone(pl); val had = earned(pl)
        playedToday(pl, today)
        s.star = s.m <= target(s.b) && s.u == 0 && s.k == 0
        s.got = finish(pl, s.b.id, s.m, today, s.star)
        val now = pathDone(pl)
        val news = ArrayList<String>()
        if (now > was && pl.open != true) {
            val already = pl.had != null && OPENS.any { it.value == now && pl.had!![it.key] != null }
            OPEN_TEXT[now]?.let { if (!already) news.add(it) }
            for ((k, at) in newShapes.entries.sortedBy { it.value }) if (at == now && isOpen(pl, "mix") && k !in PLAIN_FIVE) {
                val name = SHAPE_NAMES[k]!!
                news.add(name + (if (name.endsWith("s") && k != "glass") " are" else " is") + " in the mixer now.")
            }
        }
        news += earned(pl).filter { it !in had }
        s.news = news
        s.done = true; s.fresh = true
        return SwapResult.Solved
    }
    keepPlace(pl, s, today)
    return SwapResult.Moved
}

/** Takes back the last move that was not a help. Returns the two spots swapped back. */
fun Engine.undo(s: PlaySession, pl: Player, today: String): Move? {
    if (s.done || s.h.isEmpty()) return null
    val q = s.h.removeAt(s.h.size - 1)
    val t = s.p[q.from]; s.p[q.from] = s.p[q.to]; s.p[q.to] = t
    s.m -= 1
    keepPlace(pl, s, today)
    return q
}

/** Puts one more tile right, up to three times a board. Returns the two spots swapped. */
fun Engine.place(s: PlaySession, pl: Player, today: String): Move? {
    if (s.done || s.showing || s.u >= PlaySession.PLACES) return null
    val q = helpMove(s.b, s.p) ?: return null
    return if (swap(s, pl, q.from, q.to, today, helped = true) == SwapResult.Ignored) null else q
}

/** What the finished screen offers next: a board id and the words on its button. */
fun Engine.nextBoard(pl: Player, s: PlaySession, today: String): NextBoard? {
    val a = s.b.id.split(":")
    when (a[0]) {
        "p" -> {
            val n = a[1].toInt() + 1
            if (n > LAST) return NextBoard("n:${pl.endless + 1}", "Play endless")
            return if (n <= pathDone(pl) + 1) NextBoard("p:$n", "Next level") else null
        }
        "n" -> return NextBoard("n:${pl.endless + 1}", "Next board")
        "w" -> {
            val w = weekendState(today)
            val n = (1..3).firstOrNull { pl.done[weekendId(w, it)] == null }
            if (n != null && w.live && w.sat == a[1]) return NextBoard(weekendId(w, n), "Play weekend board $n")
            return null
        }
        "d" -> {
            for (sz in listOf("main", "quick", "long")) {
                val i = "d:${a[1]}:$sz"
                if (isOpen(pl, sz) && pl.done[i] == null) return NextBoard(i, if (sz == "main") "Play the main board" else "Play the $sz board")
            }
            return null
        }
        "e" -> {
            val ev = eventState(today)
            if (ev.live && isOpen(pl, "event")) {
                for (n in 1..max(1, ev.open)) if (pl.done[eventId(ev, n)] == null) return NextBoard(eventId(ev, n), "Play ${if (ev.e.id == "night") "night " else "day "}$n")
            }
            return null
        }
        else -> return null
    }
}

/** The picture a board shows before it is opened: the saved arrangement, nothing for a finished one, else a fixed shuffle. */
fun Engine.lookOf(pl: Player, id: String, previews: MutableMap<String, List<Int>>): List<Int>? {
    val b = myBoard(pl, id)
    val finished = pl.done[id] != null || (id.startsWith("n:") && id.substring(2).toInt() <= pl.endless)
    if (finished && pl.prog[id] == null) return null
    pl.prog[id]?.let { if (fits(b, it.p)) return it.p }
    previews[id]?.let { return it }
    val p = shuffled(b)
    previews[id] = p
    return p
}
