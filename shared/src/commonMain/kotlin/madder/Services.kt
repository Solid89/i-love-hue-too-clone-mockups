package madder

import kotlin.math.min

// Rules for the things that reach outside the game: gentle reminders, cloud backup and Play Games or Game Center.
// Only rules live here, so they can be tested without a phone. Each app does the talking to its own store.

enum class Metric { Streak, Boards, Path, Stars, Pigments, Sets, Endless, Weekends }

class AchievementDef(val id: String, val name: String, val text: String, val goal: Int, val metric: Metric)

/** Achievement ids are what the stores need. Each one fills from 0 to 100 percent as its goal is reached. */
val ACHIEVEMENTS: List<AchievementDef> = listOf(
    AchievementDef("madder.first", "First board", "Finish a board.", 1, Metric.Boards),
    AchievementDef("madder.boards100", "A hundred boards", "Finish 100 boards.", 100, Metric.Boards),
    AchievementDef("madder.boards500", "Five hundred boards", "Finish 500 boards.", 500, Metric.Boards),
    AchievementDef("madder.path15", "First colors", "Finish the first chapter of the path.", 15, Metric.Path),
    AchievementDef("madder.path75", "A quarter of the way", "Finish 75 levels.", 75, Metric.Path),
    AchievementDef("madder.path150", "Halfway", "Finish 150 levels.", 150, Metric.Path),
    AchievementDef("madder.path300", "The whole path", "Finish all 300 levels.", 300, Metric.Path),
    AchievementDef("madder.stars10", "Ten stars", "Earn 10 stars for finishing within the target.", 10, Metric.Stars),
    AchievementDef("madder.stars50", "Fifty stars", "Earn 50 stars.", 50, Metric.Stars),
    AchievementDef("madder.stars150", "A hundred and fifty stars", "Earn 150 stars.", 150, Metric.Stars),
    AchievementDef("madder.pigments10", "Ten pigments", "Find 10 pigments.", 10, Metric.Pigments),
    AchievementDef("madder.pigments25", "Twenty-five pigments", "Find 25 pigments.", 25, Metric.Pigments),
    AchievementDef("madder.pigments46", "Every pigment", "Find all 46 pigments.", 46, Metric.Pigments),
    AchievementDef("madder.set1", "First set", "Finish a pigment set.", 1, Metric.Sets),
    AchievementDef("madder.sets9", "Every set", "Finish all 9 pigment sets.", 9, Metric.Sets),
    AchievementDef("madder.weekend1", "A weekend", "Finish all three boards of a weekend.", 1, Metric.Weekends),
    AchievementDef("madder.weekend6", "Six weekends", "Finish six weekends.", 6, Metric.Weekends),
    AchievementDef("madder.streak3", "Three days running", "Finish a board three days in a row.", 3, Metric.Streak),
    AchievementDef("madder.streak7", "A week running", "Finish a board seven days in a row.", 7, Metric.Streak),
    AchievementDef("madder.streak30", "A month running", "Finish a board thirty days in a row.", 30, Metric.Streak),
    AchievementDef("madder.endless25", "Endless", "Finish 25 endless boards.", 25, Metric.Endless),
)

/** Leaderboards worth ranking: they only ever go up. */
val LEADERBOARDS: List<Pair<String, String>> = listOf("madder.lb.stars" to "Stars", "madder.lb.pigments" to "Pigments found", "madder.lb.endless" to "Endless boards")

class AchievementState(val def: AchievementDef, val value: Int) {
    val percent: Double get() = min(100.0, value.toDouble() * 100 / def.goal.toDouble())
    val done: Boolean get() = value >= def.goal
}

fun Engine.value(m: Metric, pl: Player): Int = when (m) {
    Metric.Streak -> pl.run?.best ?: 0
    Metric.Boards -> pl.done.size + pl.endless
    Metric.Path -> pathDone(pl)
    Metric.Stars -> pl.star.size
    Metric.Pigments -> pl.found.size
    Metric.Sets -> sets.indices.count { setDone(pl, it) }
    Metric.Endless -> pl.endless
    Metric.Weekends -> weekendsDone(pl)
}

fun Engine.achievements(pl: Player): List<AchievementState> = ACHIEVEMENTS.map { AchievementState(it, value(it.metric, pl)) }

/** Scores for the leaderboards, by id. */
fun Engine.leaderboardScores(pl: Player): Map<String, Int> = mapOf("madder.lb.stars" to pl.star.size, "madder.lb.pigments" to pl.found.size, "madder.lb.endless" to pl.endless)

// ---- reminders

data class PlannedReminder(val afterDays: Int, val title: String, val body: String)

/** The reminders to have waiting, counted from the last time the player played.
 *  At most three, a day, three days and a week out. After that, nothing: no nagging. */
fun Engine.reminders(pl: Player, today: String): List<PlannedReminder> {
    if (pl.notify != true) return emptyList()
    val run = streak(pl, today)
    val first = if (run >= 2) PlannedReminder(1, "Keep your streak going", "You are $run days in. One board keeps it.")
    else if (isOpen(pl, "quick")) PlannedReminder(1, "Today’s board is ready", "A fresh board is waiting. It only takes a minute.")
    else PlannedReminder(1, "Your next level is waiting", "Pick up where you left off.")
    val gift = nextGift(pl)
    val second = if (isOpen(pl, "shelf") && gift > 0) PlannedReminder(3, "A pigment is waiting", "Level $gift is where you find the next one.")
    else PlannedReminder(3, "A calm few minutes", "Sort a few colors whenever you like.")
    val third = PlannedReminder(7, "Still here when you are", "Your shelf and your place on the path are kept safe.")
    return listOf(first, second, third)
}

// ---- cloud sync

/** Everything about how the game looks and behaves for this player, as one string. It changes when a setting changes. */
val Player.settingsSignature: String
    get() = "$name|$bg|${full ?: false}|${tap ?: false}|${mute ?: false}|${music ?: 1}|${fin ?: 0}|${lock ?: false}|${cas ?: false}|${notify ?: false}|${mix.shape},${mix.size},${mix.cs.joinToString(",")}"

internal fun Player.takeSettings(o: Player) {
    bg = o.bg; full = o.full; tap = o.tap; mute = o.mute; music = o.music; fin = o.fin; lock = o.lock; notify = o.notify
    if (o.cas == true) cas = true
    mix = o.mix; mod = o.mod
}

/** Joins a save from the cloud with the one on this device. Nothing is ever taken away: progress is added together,
 *  the newest settings win, and two different people who share a key are kept apart. */
fun Engine.mergeStores(local: Store, remote: Store): Store {
    val out = Store(local.players.mapValues { it.value.deepCopy() }.toMutableMap(), local.cur)
    for (k in remote.players.keys.sorted()) {
        val r = remote.players[k]!!
        val l = out.players[k]
        if (l != null) {
            if (l.name.lowercase() == r.name.lowercase()) {
                mergeInto(l, r)
                if ((r.mod ?: 0.0) > (l.mod ?: 0.0)) l.takeSettings(r)
            } else if (out.players.values.none { it.name.lowercase() == r.name.lowercase() }) {
                out.players[nextPlayerKey(out)] = r.deepCopy()
            } else {
                val lk = out.players.entries.firstOrNull { it.value.name.lowercase() == r.name.lowercase() }?.key
                if (lk != null) mergeInto(out.players[lk]!!, r)
            }
        } else {
            val lk = out.players.entries.firstOrNull { it.value.name.lowercase() == r.name.lowercase() }?.key
            if (lk != null) {
                val l2 = out.players[lk]!!
                mergeInto(l2, r)
                if ((r.mod ?: 0.0) > (l2.mod ?: 0.0)) l2.takeSettings(r)
            } else out.players[k] = r.deepCopy()
        }
    }
    return out
}

// ---- streak

/** Call when a board is finished. Today counts once, however many boards are finished. */
fun Engine.playedToday(pl: Player, today: String) {
    val d = dayNum(today)
    val r = pl.run ?: Streak(-1, 0, 0)
    if (r.last == d) return
    val n = if (r.last == d - 1) r.n + 1 else 1
    pl.run = Streak(d, n, maxOf(r.best, n))
}

/** The run now: it holds through today and tomorrow, and is over after that. */
fun Engine.streak(pl: Player, today: String): Int {
    val r = pl.run ?: return 0
    return if (dayNum(today) - r.last <= 1) r.n else 0
}

/** True when the player has finished a board today, so today's run is safe. */
fun Engine.playedOn(pl: Player, today: String): Boolean = pl.run?.last == dayNum(today)

// ---- tutorial cards: only for a genuinely new first

private fun seenCard(pl: Player, id: String): Boolean = pl.seen?.get(id) == true
private fun firstOf(pl: Player, prefix: String): Boolean = pl.done.keys.none { it.startsWith(prefix) }

/** A card for a tab the player has just opened, or null. */
fun Engine.cardForTab(pl: Player, tab: String): String? {
    if (tab == "today" && !seenCard(pl, "daily") && firstOf(pl, "d:")) return "daily"
    if (tab == "event" && !seenCard(pl, "event") && firstOf(pl, "e:") && firstOf(pl, "w:")) return "event"
    return null
}

/** A card for the moment a board is first finished: the first star, or the first pigment a board gave. */
fun Engine.cardForWin(pl: Player, s: PlaySession): String? {
    if (!s.done || !s.fresh) return null
    if (!seenCard(pl, "star") && s.star && pl.star.size == 1) return "star"
    if (!seenCard(pl, "pigment") && s.got.isNotEmpty() && pl.found.values.count { it.isNotEmpty() } == s.got.size) return "pigment"
    return null
}

/** A card when someone has taken twice the target in moves and never asked for help. */
fun Engine.cardForStuck(pl: Player, s: PlaySession): String? {
    if (seenCard(pl, "stuck") || s.done || s.u != 0 || s.k != 0 || s.m < 2 * target(s.b)) return null
    return "stuck"
}

// ---- the saved file

fun Engine.newStore(today: String): Store = Store(mutableMapOf("p1" to newPlayer("Me", today)), "p1")

/** Reads the saved file. Anything missing or damaged becomes a fresh start; a web game save opens as it is. */
fun Engine.decodeStore(text: String?, today: String): Store {
    val s = try { if (text == null) null else Store.fromJson(text) } catch (e: Exception) { null }
    if (s == null || s.players[s.cur] == null) return newStore(today)
    for ((k, p0) in s.players.entries.toList()) {
        var p = p0
        // Players from before the path existed keep everything they already had open.
        if (p.open == null) p.open = p.done.isNotEmpty()
        if (p.since.isEmpty()) p.since = today
        if (p.mix.cs.size != 4) p.mix = p.mix.copy(cs = listOf(1, 3, 0, 2).map { starters[it] })
        upgrade(p)
        s.players[k] = p
    }
    return s
}

fun Engine.encodeStore(s: Store): String = J.Obj(mapOf("players" to J.Obj(s.players.mapValues { it.value.toJ() }), "cur" to J.Str(s.cur))).write(sorted = true)

/** A key for a new player added on this device. */
fun Engine.nextPlayerKey(s: Store): String { var k = 2; while (s.players["p$k"] != null) k += 1; return "p$k" }
