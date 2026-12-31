package madder

// What the game holds: pigments, tile shapes, boards, and everything one player keeps.

class ShapeSize(val w: Double, val h: Double, val t: List<List<Double>>)
class Pigment(val n: String, val h: String, val g: Int, val t: String)
/** One tile of the event rose: petal n (0 to 11), ring k (0 to 5), and its outline. */
class RoseTile(val n: Int, val k: Int, val q: List<Double>)
/** The single hat tile, as one flat list of x, y pairs. */
class Hat(val w: Double, val h: Double, val t: List<Double>)
/** The shelf wall: one tile per pigment. a[i] is the pigment that tile i shows. */
class Wall(val w: Double, val h: Double, val t: List<List<Double>>, val a: List<Int>)

/** A tile layout with the extras the rules need: tile centers, where each tile sits from 0 to 1, and the tiles that are always right. */
class Geo(val S: ShapeSize, val c: List<List<Double>>, val uv: List<List<Double>>, val fix: List<Int>)

data class Board(
    val id: String,
    val geo: Geo,
    val labs: List<Lab>,
    val cols: List<String>,
    var order: List<Int>?,
    var fix: List<Int>,
    val names: List<Int>?,
    val n: Int,
    var title: String,
    var note: String,
    var tip: String = "",
    val tw: String? = null,
    var lock: Boolean = false,
    val level: Int? = null,
    val endless: Int? = null,
) {
    val room: Int get() = n - fix.size
}

/** A board as it was left half-finished. */
data class Progress(val p: List<Int>, val m: Int, val d: Int, val u: Int, val k: Int, val l: Int?)

data class MixSetup(val shape: String, val size: Int, val cs: List<Int>)

/** Days in a row with at least one board finished. last: day number of the latest day played; n: length of the run that ended on last. */
data class Streak(val last: Int, val n: Int, val best: Int)

/** Everything one player keeps. The keys match the web game's saved player, so one can be read as the other. */
data class Player(
    var name: String,
    var pv: Int = 2,
    var endless: Int = 0,
    var jar: Int = 0,
    var star: MutableMap<String, Int> = mutableMapOf(),
    var since: String,
    var found: MutableMap<String, String>,
    var done: MutableMap<String, Int> = mutableMapOf(),
    var prog: MutableMap<String, Progress> = mutableMapOf(),
    var mix: MixSetup,
    var bg: Int = 0,
    var had: MutableMap<String, Int>? = null,
    var open: Boolean? = null,
    var full: Boolean? = null,
    var tap: Boolean? = null,
    var mute: Boolean? = null,
    var music: Int? = null,
    var fin: Int? = null,
    /** "Lock correct tiles": on early boards a tile moved into place gets a dot and stays. Off unless the player turns it on. */
    var lock: Boolean? = null,
    /** The casual mode card has been shown. */
    var cas: Boolean? = null,
    /** Gentle reminders on this device. Off until the player turns them on. */
    var notify: Boolean? = null,
    /** When settings last changed (seconds since 1970), so the newest settings win across devices. */
    var mod: Double? = null,
    var run: Streak? = null,
    /** Tutorial cards this player has already seen. */
    var seen: MutableMap<String, Boolean>? = null,
) {
    fun deepCopy(): Player = copy(
        star = star.toMutableMap(), found = found.toMutableMap(), done = done.toMutableMap(), prog = prog.toMutableMap(),
        had = had?.toMutableMap(), seen = seen?.toMutableMap(),
    )

    fun toJ(): J {
        val o = LinkedHashMap<String, J>()
        o["name"] = J.Str(name); o["pv"] = J.Num(pv.toDouble()); o["endless"] = J.Num(endless.toDouble()); o["jar"] = J.Num(jar.toDouble())
        o["star"] = J.Obj(star.mapValues { J.Num(it.value.toDouble()) })
        o["since"] = J.Str(since)
        o["found"] = J.Obj(found.mapValues { J.Str(it.value) })
        o["done"] = J.Obj(done.mapValues { J.Num(it.value.toDouble()) })
        o["prog"] = J.Obj(prog.mapValues { (_, q) ->
            val m = LinkedHashMap<String, J>()
            m["p"] = J.Arr(q.p.map { J.Num(it.toDouble()) }); m["m"] = J.Num(q.m.toDouble()); m["d"] = J.Num(q.d.toDouble())
            m["u"] = J.Num(q.u.toDouble()); m["k"] = J.Num(q.k.toDouble()); q.l?.let { m["l"] = J.Num(it.toDouble()) }
            J.Obj(m)
        })
        o["mix"] = J.Obj(mapOf("shape" to J.Str(mix.shape), "size" to J.Num(mix.size.toDouble()), "cs" to J.Arr(mix.cs.map { J.Num(it.toDouble()) })))
        o["bg"] = J.Num(bg.toDouble())
        had?.let { h -> o["had"] = J.Obj(h.mapValues { J.Num(it.value.toDouble()) }) }
        open?.let { o["open"] = J.Bool(it) }; full?.let { o["full"] = J.Bool(it) }; tap?.let { o["tap"] = J.Bool(it) }
        mute?.let { o["mute"] = J.Bool(it) }; music?.let { o["music"] = J.Num(it.toDouble()) }; fin?.let { o["fin"] = J.Num(it.toDouble()) }
        lock?.let { o["lock"] = J.Bool(it) }; cas?.let { o["cas"] = J.Bool(it) }; notify?.let { o["notify"] = J.Bool(it) }
        mod?.let { o["mod"] = J.Num(it) }
        run?.let { o["run"] = J.Obj(mapOf("last" to J.Num(it.last.toDouble()), "n" to J.Num(it.n.toDouble()), "best" to J.Num(it.best.toDouble()))) }
        seen?.let { s -> o["seen"] = J.Obj(s.mapValues { J.Bool(it.value) }) }
        return J.Obj(o)
    }

    companion object {
        fun fromJ(j: J): Player {
            fun ints(x: J?): MutableMap<String, Int> = x?.obj?.mapNotNull { (k, v) -> v.int?.let { k to it } }?.toMap()?.toMutableMap() ?: mutableMapOf()
            val mixJ = j["mix"]
            return Player(
                name = j["name"]?.str ?: "Me",
                pv = j["pv"]?.int ?: 1,
                endless = j["endless"]?.int ?: 0,
                jar = j["jar"]?.int ?: 0,
                star = ints(j["star"]),
                since = j["since"]?.str ?: "",
                found = j["found"]?.obj?.mapNotNull { (k, v) -> v.str?.let { k to it } }?.toMap()?.toMutableMap() ?: mutableMapOf(),
                done = ints(j["done"]),
                prog = j["prog"]?.obj?.mapNotNull { (k, v) ->
                    val p = v["p"]?.arr?.mapNotNull { it.int } ?: return@mapNotNull null
                    k to Progress(p, v["m"]?.int ?: 0, v["d"]?.int ?: 0, v["u"]?.int ?: 0, v["k"]?.int ?: 0, v["l"]?.int)
                }?.toMap()?.toMutableMap() ?: mutableMapOf(),
                mix = MixSetup(mixJ?.get("shape")?.str ?: "seed", mixJ?.get("size")?.int ?: 0, mixJ?.get("cs")?.arr?.mapNotNull { it.int } ?: emptyList()),
                bg = j["bg"]?.int ?: 0,
                had = j["had"]?.let { ints(it) },
                open = j["open"]?.bool, full = j["full"]?.bool, tap = j["tap"]?.bool, mute = j["mute"]?.bool,
                music = j["music"]?.int, fin = j["fin"]?.int, lock = j["lock"]?.bool, cas = j["cas"]?.bool, notify = j["notify"]?.bool,
                mod = j["mod"]?.num,
                run = j["run"]?.let { r -> val l = r["last"]?.int; val n = r["n"]?.int; val b = r["best"]?.int; if (l != null && n != null && b != null) Streak(l, n, b) else null },
                seen = j["seen"]?.obj?.mapNotNull { (k, v) -> v.bool?.let { k to it } }?.toMap()?.toMutableMap(),
            )
        }
    }
}

/** The saved file: every player on the device and who is playing now. */
class Store(var players: MutableMap<String, Player>, var cur: String) {
    fun toJson(): String = J.Obj(mapOf("players" to J.Obj(players.mapValues { it.value.toJ() }), "cur" to J.Str(cur))).write()

    companion object {
        fun fromJson(text: String): Store {
            val j = parseJson(text)
            val ps = j["players"]?.obj ?: throw JsonError("no players")
            return Store(ps.mapValues { Player.fromJ(it.value) }.toMutableMap(), j["cur"]?.str ?: ps.keys.first())
        }
    }
}
