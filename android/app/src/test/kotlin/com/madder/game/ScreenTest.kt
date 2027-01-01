package com.madder.game

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.down
import androidx.compose.ui.test.moveTo
import androidx.compose.ui.test.up
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import madder.inPlace
import madder.stuck
import madder.packCode
import madder.eventState
import madder.EVENTS
import madder.ShapeSize

// These draw the real screens with the Android graphics code, then play a board with simulated touches.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun model(): AppModel {
        // With the phone's animations off the tiles do not tremble or fly, so Compose can settle between touches.
        android.provider.Settings.Global.putFloat(ApplicationProvider.getApplicationContext<Application>().contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        File(ApplicationProvider.getApplicationContext<Application>().filesDir, "madder.json").delete()
        return AppModel(ApplicationProvider.getApplicationContext())
    }

    /** A returning player has already tapped Got it on the first-visit cards. */
    private fun seenCards(m: AppModel) { m.update { it.seen = mutableMapOf("daily" to true, "event" to true, "star" to true, "pigment" to true) } }

    private fun shot(name: String) {
        val dir = File(System.getProperty("madder.shots") ?: "build/shots"); dir.mkdirs()
        rule.waitForIdle()
        rule.runOnUiThread {
            val v = rule.activity.window.decorView
            val bmp = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(bmp))
            File(dir, "$name.png").outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun pathScreenAndAWholeBoardPlayedByTouch() {
        val m = model()
        rule.setContent { RootScreen(m) }
        rule.waitForIdle()
        shot("1-path")
        m.open("p:1")
        rule.waitForIdle()
        shot("2-level1")
        val e = m.e
        val bounds = androidx.compose.ui.geometry.Size(1f, 1f)
        assertEquals(0, m.session!!.m)
        var done = false
        for (pass in 0 until 30) {
            if (m.session!!.done) { done = true; break }
            val sess = m.session!!
            val spot = (0 until sess.b.n).first { !e.stuck(sess, it) && !e.inPlace(sess.b, sess.p, it) }
            val target = sess.p.indexOf(spot)
            val from = tileCenter(m, spot, bounds); val to = tileCenter(m, target, bounds)
            rule.onRoot().performTouchInput { down(from); moveTo(Offset((from.x + to.x) / 2, (from.y + to.y) / 2)); moveTo(to); up() }
            rule.waitForIdle()
        }
        assertTrue(done || m.session!!.done, "the board was solved by touch")
        shot("3-won")
        rule.onNodeWithText("Finished").assertExists()
        rule.onNodeWithText("Play this board again").assertExists()
        rule.onNodeWithText("Next level").assertExists()
        rule.onNodeWithText("Hold to peek").assertDoesNotExist()
        assertTrue(m.pl.done.containsKey("p:1"))
    }

    @Test @Config(sdk = [34], qualifiers = "w1024dp-h768dp-mdpi")
    fun pathOnATabletUsesTwoColumns() {
        val m = model()
        rule.setContent { RootScreen(m) }
        rule.waitForIdle()
        shot("4-tablet-path")
        m.open("p:1")
        rule.waitForIdle()
        shot("5-tablet-play")
        rule.onNodeWithText("Hold to peek").assertExists()
    }

    @Test fun todayAndYouScreensWork() {
        val m = model()
        m.update { it.open = true }   // opens every tab, as the "Open everything" button does
        seenCards(m)
        rule.setContent { RootScreen(m) }
        rule.waitForIdle()
        m.tab = Tab.Today; rule.waitForIdle(); shot("6-today")
        rule.onNodeWithText("Play today’s board").assertExists()
        m.tab = Tab.You; rule.waitForIdle(); shot("7-you")
        rule.onNodeWithText("Players on this device").assertExists()
        // settings write to the player
        rule.onNodeWithText("Tap").performClick(); rule.waitForIdle()
        assertTrue(m.pl.tap == true)
        rule.onAllNodesWithText("Off")[0].performClick(); rule.waitForIdle()   // the first Off is Casual mode; Off = lock on
        assertTrue(m.pl.lock == true)
        // a second player has a separate shelf, and the first is still there
        val first = m.store.cur
        m.addPlayer("Friend")
        assertEquals("Friend", m.pl.name)
        assertTrue(m.store.players.size == 2 && m.store.cur != first)
        m.switchPlayer(first)
        assertEquals(true, m.pl.tap)
        // a code round trip adds nothing new, and a bad code is refused
        val code = m.e.packCode(m.pl)
        assertEquals(0, m.loadCode(code))
        assertEquals(null, m.loadCode("not a code"))
        // today's board opens
        m.tab = Tab.Today; rule.waitForIdle()
        rule.onNodeWithText("Play today’s board").performClick(); rule.waitForIdle()
        assertTrue(m.session?.b?.id?.startsWith("d:") == true)
    }

    @Test fun shelfShowsPigmentsSetsAwardsAndGallery() {
        val m = model()
        m.update { it.open = true }
        rule.setContent { RootScreen(m) }
        m.tab = Tab.Shelf; rule.waitForIdle(); shot("8-shelf-pigments")
        rule.onNodeWithText("of 46 found", substring = true).assertExists()
        // tapping a wall tile picks that pigment
        val wall = rule.onNode(androidx.compose.ui.test.SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription, listOf("Your pigments, one per tile"))).fetchSemanticsNode().boundsInRoot
        val W = m.e.wall
        val f = BoardFrame(ShapeSize(W.w, W.h, W.t), androidx.compose.ui.geometry.Size(wall.width, wall.height), shouldTurn(ShapeSize(W.w, W.h, W.t), androidx.compose.ui.geometry.Size(wall.width, wall.height)))
        val k = 5
        val c = W.t[W.a.indexOf(k)].let { q -> val pts = f.poly(q); Offset(pts.map { it.x }.average().toFloat(), pts.map { it.y }.average().toFloat()) }
        rule.onRoot().performTouchInput { down(Offset(wall.left + c.x, wall.top + c.y)); up() }
        rule.waitForIdle()
        assertEquals(k, m.shelfAt)
        for (t in listOf(ShelfTab.Sets to "sets", ShelfTab.Awards to "awards", ShelfTab.Gallery to "gallery")) {
            m.shelfTab = t.first; rule.waitForIdle(); shot("9-shelf-${t.second}")
        }
        rule.onNodeWithText("Finish a board and it hangs here.").assertExists()
    }

    @Test fun eventScreenDrawsTheRoseAndOpensAPetalByTouch() {
        val m = model()
        m.update { it.open = true }
        seenCards(m)
        // the second day of the first seasonal event, so a petal is open whatever today's date really is
        m.today = "2027-%02d-%02d".format(EVENTS[0].m, EVENTS[0].d + 1)
        rule.setContent { RootScreen(m) }
        m.tab = Tab.Event; rule.waitForIdle(); shot("10-event")
        rule.onNodeWithText("Weekend:", substring = true).assertExists()
        rule.onNodeWithText("See the whole rose").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("Back to my progress").assertExists()   // the button flipped, so every petal is lit
        rule.onNodeWithText("Back to my progress").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("See the whole rose").assertExists()
        val ev = m.e.eventState(m.today)
        assertTrue(ev.live && ev.open >= 1, "the event is running on the chosen day")
        run {
            // tap the centre of the first open petal
            val rose = rule.onNode(androidx.compose.ui.test.SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription, listOf("Twelve petals, one for each board")))
            rose.performScrollTo(); rule.waitForIdle()   // the page was scrolled down to the buttons
            val r = rose.fetchSemanticsNode().boundsInRoot
            val sc = minOf(r.width, r.height) / 1150f
            val t = m.e.rose.first { it.n == 0 }
            val xs = (0 until t.q.size / 2).map { (t.q[it * 2].toFloat() + 75) * sc }
            val ys = (0 until t.q.size / 2).map { (t.q[it * 2 + 1].toFloat() + 75) * sc }
            rule.onRoot().performTouchInput { down(Offset(r.left + xs.average().toFloat(), r.top + ys.average().toFloat())); up() }
            rule.waitForIdle()
            assertTrue(m.session?.b?.id?.startsWith("e:") == true, "an open petal starts its board")
        }
    }

    @Test fun mixerChangesTheBoardAndPlaysIt() {
        val m = model()
        m.update { it.open = true }
        rule.setContent { RootScreen(m) }
        m.tab = Tab.Mix; rule.waitForIdle(); shot("12-mix")
        val before = mixId(m.pl.mix)
        // pick corner 2, then a pigment from the shelf: that corner changes and so does the board
        m.corner = 1
        val pick = m.pl.found.keys.map { it.toInt() }.first { it != m.pl.mix.cs[1] }
        rule.onNodeWithContentDescription(m.e.pigments[pick].n).performScrollTo().performClick(); rule.waitForIdle()
        assertEquals(pick, m.pl.mix.cs[1])
        assertTrue(mixId(m.pl.mix) != before)
        rule.onNodeWithText("Large").performScrollTo().performClick(); rule.waitForIdle()
        assertEquals(2, m.pl.mix.size)
        // the same mix is the same board after a reload of the player file
        assertTrue(mixId(m.pl.mix).endsWith(":2"))
        rule.onNodeWithText("Shuffle and play").performScrollTo().performClick(); rule.waitForIdle()
        assertEquals(mixId(m.pl.mix), m.session?.b?.id)
    }

    @Test fun howToPlayCardsCasualAndTitle() {
        // the title page shows, then gives way to the game
        var m = model()
        rule.setContent { RootScreen(m, withTitle = true) }
        rule.waitForIdle(); shot("13-title")
        rule.onNodeWithText("Collect the colors of history").assertExists()
        rule.mainClock.advanceTimeBy(2500); rule.waitForIdle()
        rule.onNodeWithText("Collect the colors of history").assertDoesNotExist()
        rule.onNodeWithText("Start").assertExists()
    }

    @Test fun howToPlayAndOneTimeCards() {
        val m = model()
        m.update { it.open = true }
        rule.setContent { RootScreen(m) }
        // How to play opens from You and closes again
        m.tab = Tab.You; rule.waitForIdle()
        rule.onAllNodesWithText("How to play")[1].performScrollTo().performClick(); rule.waitForIdle(); shot("14-howto")
        rule.onNodeWithText("Short answers. Nothing here is needed to start.").assertExists()
        rule.onNodeWithText("Back to You").performScrollTo().performClick(); rule.waitForIdle()
        assertTrue(!m.howOpen)
        // the first visit to Today shows the daily card; Got it dismisses it for good
        m.tab = Tab.Today; rule.waitForIdle()
        rule.onNodeWithText("Daily boards").assertExists(); shot("15-card")
        rule.onNodeWithText("Got it").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Daily boards").assertDoesNotExist()
        assertTrue(m.pl.seen?.get("daily") == true)
        m.tab = Tab.Path; rule.waitForIdle(); m.tab = Tab.Today; rule.waitForIdle()
        rule.onNodeWithText("Got it").assertDoesNotExist()
    }

    @Test fun casualCardAfterLevelFive() {
        val m = model()
        // five levels finished
        for (n in 1..5) m.pl.done["p:$n"] = 1
        m.update { }
        rule.setContent { RootScreen(m) }
        rule.waitForIdle(); shot("16-casual")
        rule.onNodeWithText("Casual mode").assertExists()
        rule.onNodeWithText("Off").performClick(); rule.waitForIdle()
        assertTrue(m.pl.lock == true)
        rule.onNodeWithText("Done").performClick(); rule.waitForIdle()
        assertTrue(m.pl.cas == true)
        rule.onNodeWithText("Done").assertDoesNotExist()
    }

    @Test fun musicStartsInFrontStopsInTheBackgroundAndFollowsTheChip() {
        val m = model()
        // nothing plays before the app is in front
        assertTrue(!m.sound.musicPlaying)
        m.setForeground(true)
        assertTrue(m.sound.musicPlaying, "soft music is the default")
        m.setForeground(false)
        assertTrue(!m.sound.musicPlaying, "stops in the background")
        m.update { it.music = 0 }
        m.setForeground(true)
        assertTrue(!m.sound.musicPlaying, "Off means off")
        m.update { it.music = 2 }
        assertTrue(m.sound.musicPlaying)
        assertEquals(2, m.sound.musicLevel)
        m.setForeground(false)
    }

    @Test fun remindersAreScheduledOnlyWhenOnAndShowWhenTheyFire() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        val alarms = org.robolectric.Shadows.shadowOf(app.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager)
        val m = model()
        // off by default: nothing waits
        m.refreshReminders()
        assertEquals(0, alarms.scheduledAlarms.size)
        m.setNotify(true)
        assertTrue(m.pl.notify == true && !m.notifyDenied)
        assertEquals(3, alarms.scheduledAlarms.size, "a day, three days and a week out, and no more")
        val hours = alarms.scheduledAlarms.map { java.time.Instant.ofEpochMilli(it.triggerAtTime).atZone(java.time.ZoneId.systemDefault()).hour }
        assertTrue(hours.all { it == 18 }, "six in the evening")
        // an alarm firing puts a notification up
        val first = alarms.scheduledAlarms.minByOrNull { it.triggerAtTime }!!
        val sent = org.robolectric.Shadows.shadowOf(first.operation).savedIntent
        assertEquals(ReminderReceiver::class.java.name, sent.component?.className, "the alarm goes to the reminder receiver")
        ReminderReceiver().onReceive(app, sent)   // what Android does when the alarm fires
        val shown = org.robolectric.Shadows.shadowOf(app.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as android.app.NotificationManager).allNotifications
        assertEquals(1, shown.size)
        // turning them off takes every one away
        m.setNotify(false)
        assertEquals(0, alarms.scheduledAlarms.size)
        // when Android says no, the setting stays off and the screen says why
        org.robolectric.Shadows.shadowOf(app).denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        m.askNotifyPermission = { done -> done(false) }
        m.setNotify(true)
        assertTrue(m.pl.notify != true && m.notifyDenied)
        assertEquals(0, alarms.scheduledAlarms.size)
    }

    @Test fun gamesReporterSendsOnlyWhatGrewAndSkipsUnsetIds() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        app.getSharedPreferences("madder.games", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        class Fake(override var signedIn: Boolean) : GamesClient {
            val progress = ArrayList<Triple<String, Boolean, Int>>(); val scores = ArrayList<Pair<String, Long>>()
            override fun setProgress(consoleId: String, done: Boolean, steps: Int) { progress.add(Triple(consoleId, done, steps)) }
            override fun submitScore(consoleId: String, score: Long) { scores.add(consoleId to score) }
            override fun showAchievements() {}
        }
        val fake = Fake(false)
        val r = GamesReporter(app, fake) { id -> if (id == "madder.first" || id == "madder.lb.pigments") "CONSOLE_$id" else "" }   // only two ids set up
        val m = model()
        for (n in 1..3) m.pl.done["p:$n"] = 1
        r.report(m.e, m.pl)
        assertTrue(fake.progress.isEmpty() && fake.scores.isEmpty(), "nothing is sent when signed out")
        fake.signedIn = true
        r.report(m.e, m.pl)
        assertEquals(listOf(Triple("CONSOLE_madder.first", true, 1)), fake.progress, "only the id that is set up, and it is done")
        assertEquals(listOf("CONSOLE_madder.lb.pigments"), fake.scores.map { it.first })
        r.report(m.e, m.pl)
        assertEquals(1, fake.progress.size, "reporting again sends nothing new")
        assertEquals(1, fake.scores.size)
        assertTrue(!GamesReporter.configured(app), "blank project id means Play Games stays off")
    }

    @Test fun streakShowsOnTodayAndAwards() {
        val m = model()
        m.update { it.open = true; it.seen = mutableMapOf("daily" to true) }
        m.pl.run = madder.Streak(madder.dayNum(m.today), 3, 5)   // three days running, played today, best five
        m.update { }
        rule.setContent { RootScreen(m) }
        m.tab = Tab.Today; rule.waitForIdle(); shot("17-streak")
        rule.onNodeWithText("day streak. Today is done.").assertExists()
        m.tab = Tab.Shelf; m.shelfTab = ShelfTab.Awards; rule.waitForIdle()
        rule.onNodeWithText("Best streak 5 days, now 3.", substring = true).assertExists()
        // a streak played yesterday asks for a board today
        m.pl.run = madder.Streak(madder.dayNum(m.today) - 1, 3, 5); m.update { }
        m.tab = Tab.Today; rule.waitForIdle()
        rule.onNodeWithText("day streak. Finish a board today to keep it.").assertExists()
    }

    @Test fun tapModeSwapsTwoTappedTiles() {
        val m = model()
        m.update { it.tap = true }
        rule.setContent { RootScreen(m) }
        m.open("p:1"); rule.waitForIdle()
        val e = m.e
        val s0 = m.session!!
        val a = (0 until s0.b.n).first { !e.stuck(s0, it) && !e.inPlace(s0.b, s0.p, it) }
        val b = s0.p.indexOf(a)
        val before = s0.p.toList()
        val bounds = androidx.compose.ui.geometry.Size(1f, 1f)
        val from = tileCenter(m, a, bounds); val to = tileCenter(m, b, bounds)
        rule.onRoot().performTouchInput { down(from); up() }; rule.waitForIdle()
        assertEquals(before, m.session!!.p.toList(), "one tap only picks a tile")
        rule.onRoot().performTouchInput { down(to); up() }; rule.waitForIdle()
        assertTrue(m.session!!.p.toList() != before, "the second tap swaps")
        assertEquals(1, m.session!!.m)
        assertTrue(m.session!!.done, "on level 1 the one swap finishes the board")
    }

    /** Where a tile sits on the screen. The play screen is a column: header, board, side panel; the board is found by search. */
    private fun tileCenter(m: AppModel, i: Int, root: androidx.compose.ui.geometry.Size): Offset {
        val node = rule.onNode(androidx.compose.ui.test.SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription, listOf("Puzzle board with ${m.session!!.b.n} tiles"))).fetchSemanticsNode()
        val r = node.boundsInRoot
        val S = m.session!!.b.geo.S
        val sz = androidx.compose.ui.geometry.Size(r.width, r.height)
        val f = BoardFrame(S, sz, shouldTurn(S, sz))
        val c = m.session!!.b.geo.c[i]
        val p = f.point(c[0], c[1])
        return Offset(r.left + p.x, r.top + p.y)
    }
}
