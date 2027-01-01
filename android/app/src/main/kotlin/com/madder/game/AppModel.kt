package com.madder.game

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import madder.*

enum class ShelfTab(val title: String) { Pigs("Pigments"), Sets("Sets"), Awards("Awards"), Gallery("Gallery") }

enum class Tab(val title: String) { Path("Path"), Today("Today"), Event("Event"), Shelf("Shelf"), Mix("Mix"), You("You") }

/** The game's state. The rules live in the shared engine; this holds the player's file and the board being played. */
class AppModel(app: Application) : AndroidViewModel(app) {
    val e = Engine()
    /** Bumps whenever the player or the session changes, so screens that read it redraw. */
    private var version by mutableIntStateOf(0)
    private fun bump() { version++ }

    var today = dayKey(); internal set
    var store: Store; private set
    var tab by mutableStateOf(Tab.Path)
    var shelfTab by mutableStateOf(ShelfTab.Pigs)
    /** The pigment picked on the shelf wall, or null to show the newest one found. */
    /** Which corner of the mixer the next pigment goes to. */
    var corner by mutableIntStateOf(0)
    /** A tutorial card waiting for the player to tap Got it. */
    var card by mutableStateOf<String?>(null); private set
    /** The How to play page, opened from You. */
    var howOpen by mutableStateOf(false)
    var shelfAt by mutableStateOf<Int?>(null)
    var peek by mutableStateOf(false); private set
    var openCount by mutableIntStateOf(0); private set
    /** A swap the board should animate, caused by Undo or Place one. */
    class Flight(val n: Int, val a: Int, val b: Int)
    var flight by mutableStateOf<Flight?>(null); private set
    private var flightCount = 0
    val sound = SoundPlayer()
    private val previews = HashMap<String, List<Int>>()
    private val file = File(app.filesDir, "madder.json")
    private var lookJob: Job? = null

    /** True until the activity says it is in front, so nothing plays before then. */
    private var backgrounded = true

    init {
        val text = try { if (file.exists()) file.readText() else null } catch (_: Exception) { null }
        store = e.decodeStore(text, today)
        e.tidy(pl, today)
        save()
        applyAudio()
    }

    private var sessionRef: PlaySession? = null
    val session: PlaySession? get() { version; return sessionRef }

    val pl: Player get() { version; return store.players[store.cur] ?: e.newPlayer("Me", today) }

    fun save() {
        try {
            val tmp = File(file.parentFile, "madder.json.tmp")
            tmp.writeText(e.encodeStore(store))
            if (!tmp.renameTo(file)) { file.writeText(tmp.readText()); tmp.delete() }
        } catch (_: Exception) { /* the next change tries again */ }
    }

    fun update(change: (Player) -> Unit) {
        val p = pl
        val before = p.settingsSignature
        change(p)
        if (p.settingsSignature != before) p.mod = System.currentTimeMillis() / 1000.0
        sessionRef?.lockOn = p.lock == true
        save(); bump()
        applyAudio()
    }

    fun applyAudio() { sound.muted = pl.mute == true; sound.setMusic(pl.music ?: 1, !backgrounded) }

    /** Music stops when the app is not in front. */
    fun setForeground(on: Boolean) { backgrounded = !on; applyAudio() }

    val streak: Int get() = e.streak(pl, today)

    /** Called when the app comes back to the front: a new day tidies old boards away. */
    fun refreshDay() {
        val k = dayKey()
        if (k != today) { today = k; e.tidy(pl, today); save(); bump() }
    }

    // ---- boards

    /** The picture a board shows before it is opened. */
    fun look(id: String): List<Int>? { version; return e.lookOf(pl, id, previews) }

    fun open(id: String, again: Boolean = false) {
        lookJob?.cancel()
        val s = e.openBoard(pl, id, again, previews[id])
        previews.remove(id)
        peek = false
        openCount++
        sessionRef = s
        save(); bump()
        if (s.showing) {
            val secs = e.lookSeconds(s)
            lookJob = viewModelScope.launch { delay((secs * 1000).toLong()); endLook() }
        }
    }

    fun again() { sessionRef?.let { open(it.b.id, again = true) } }

    fun close() { lookJob?.cancel(); sessionRef = null; peek = false; bump() }

    fun endLook() { val s = sessionRef ?: return; if (!s.showing) return; lookJob?.cancel(); e.endLook(s); bump() }

    fun holdPeek(on: Boolean) {
        val s = sessionRef ?: return
        if (s.done || s.showing || peek == on) return
        peek = on
        if (on) { e.peeked(s); markStuckSeen() }
        bump()
    }

    private fun markStuckSeen() { if (pl.seen?.get("stuck") != true) update { val m = it.seen ?: mutableMapOf(); m["stuck"] = true; it.seen = m } }

    private fun fly(q: Move) { flightCount++; flight = Flight(flightCount, q.from, q.to) }

    /** Swaps two spots. The sound is part of it; the picture is the board view's job. */
    fun swap(a: Int, b: Int): SwapResult {
        val s = sessionRef ?: return SwapResult.Ignored
        val r = e.swap(s, pl, a, b, today)
        if (r == SwapResult.Ignored) return r
        val l = s.b.labs[s.p[b]][0]
        save(); bump()
        if (r == SwapResult.Solved) {
            reportGames()
            sound.note(l, 0.026, false, 0.16)
            val star = s.star; val board = s.b
            viewModelScope.launch { delay(800); sound.fanfare(board, star) }
            coachWin()
        } else { sound.note(l, 0.026, e.stuck(s, b), 0.16); coachStuck() }
        return r
    }

    fun undo() {
        val s = sessionRef ?: return
        val q = e.undo(s, pl, today) ?: return
        sound.note(s.b.labs[s.p[q.from]][0], 0.02, false, 0.16)
        save(); bump(); fly(q)
    }

    fun place() {
        val s = sessionRef ?: return
        val q = e.place(s, pl, today) ?: return
        markStuckSeen()
        if (s.done) { val star = s.star; val board = s.b; viewModelScope.launch { delay(800); sound.fanfare(board, star) }; coachWin() }
        else sound.note(s.b.labs[s.p[q.to]][0], 0.026, false, 0.16)
        save(); bump(); fly(q)
    }

    // ---- Play Games

    var games: GamesReporter? = null
    var gamesClient: GamesClient? = null
    var gamesSignedIn by mutableStateOf(false)
    /** Tells Play Games about anything that has grown since last time. */
    fun reportGames() { games?.report(e, pl) }
    fun gamesChanged(signedIn: Boolean) { gamesSignedIn = signedIn; reportGames() }

    // ---- reminders

    var notifyDenied by mutableStateOf(false); private set
    /** Set by the activity: asks Android for permission to show notifications, then reports the answer. */
    var askNotifyPermission: ((onAnswer: (Boolean) -> Unit) -> Unit)? = null

    /** Puts the reminders in line with the setting, counted from today. */
    fun refreshReminders() { Notifier.schedule(getApplication(), e.reminders(pl, today)) }

    fun setNotify(on: Boolean) {
        notifyDenied = false
        if (!on) { update { it.notify = false }; refreshReminders(); return }
        val finish = { granted: Boolean -> update { it.notify = granted }; notifyDenied = !granted; refreshReminders() }
        val ask = askNotifyPermission
        if (Notifier.canPost(getApplication()) || ask == null) finish(Notifier.canPost(getApplication())) else ask(finish)
    }

    // ---- tutorial cards. Each shows once, and only for a first the player has not had yet.

    private fun showCard(id: String) { if (card == null) card = id }
    fun dismissCard() {
        val id = card ?: return
        card = null
        update { val s = it.seen ?: mutableMapOf(); s[id] = true; it.seen = s }
    }
    fun coachTab(t: Tab) { e.cardForTab(pl, t.name.lowercase())?.let { showCard(it) } }
    private fun coachWin() { viewModelScope.launch { delay(1600); sessionRef?.let { s -> e.cardForWin(pl, s)?.let { showCard(it) } } } }
    private fun coachStuck() { viewModelScope.launch { delay(700); sessionRef?.let { s -> e.cardForStuck(pl, s)?.let { showCard(it) } } } }

    // ---- players and codes

    fun switchPlayer(key: String) {
        if (store.players[key] == null || key == store.cur) return
        lookJob?.cancel(); sessionRef = null; peek = false; previews.clear()
        store.cur = key
        e.tidy(pl, today)
        save(); bump(); applyAudio()
    }

    fun addPlayer(name: String) {
        val key = e.nextPlayerKey(store)
        store.players[key] = e.newPlayer(name, today)
        switchPlayer(key)
    }

    /** Adds what a code holds to the current player. Returns how much was added, or null if it is not a Madder code. */
    fun loadCode(text: String): Int? {
        val other = try { e.readCode(text) } catch (_: Exception) { return null }
        var added = 0
        update { added = e.mergeInto(it, other) }
        return added
    }

    fun tabOpen(t: Tab): Boolean = e.tabOpen(pl, t.name.lowercase())
}

fun dayKey(): String = LocalDate.now().toString()
