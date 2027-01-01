package com.madder.game

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import madder.*

const val SITE = "https://solid89.github.io/i-love-hue-too-clone-mockups"

fun casualText(locking: Boolean): String =
    if (locking) "Casual mode is off. On early boards, a tile you move into the right place gets a dot and stays there."
    else "Casual mode is on. A tile you move into the right place stays free to move again, with no dot and nothing to show it is right. Turn it off if you want correct tiles to lock in place."

@Composable
fun YouScreen(m: AppModel, wide: Boolean) {
    val t = LocalMad.current
    val e = m.e
    val pl = m.pl
    val clip = LocalClipboardManager.current
    val links = LocalUriHandler.current
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val n = pl.done.size + pl.endless
    val ids = m.store.players.keys.sortedBy { it.drop(1).toIntOrNull() ?: 0 }
    val wk = e.weekendsDone(pl)
    val trimmed = name.trim().take(24)

    TwoColumn(wide, left = {
        Title(pl.name, 36f)
        Body("$n board${if (n == 1) "" else "s"} finished, ${pl.found.size} of ${e.pigments.size} pigments found", bold = true)
        if (note.isNotEmpty()) Body(note, bold = true)
        NoteCard {
            Heading("How to play")
            Body("The goal, the controls, stars, pigments and everything else, in short.", size = 15f)
            PillButton("How to play", filled = true) { m.howOpen = true }
        }
        NoteCard {
            Heading("Moving tiles")
            Chips(listOf("Drag", "Tap"), if (pl.tap == true) 1 else 0) { i -> m.update { it.tap = i == 1 } }
            Body(if (pl.tap == true) "Tap one tile, then another, to swap them." else "Drag a tile onto another to swap them.", size = 15f)
        }
        NoteCard {
            Heading("Casual mode")
            Chips(listOf("Off", "On"), if (pl.lock == true) 0 else 1) { i -> m.update { it.lock = i == 0 } }
            Body(casualText(pl.lock == true), size = 15f)
        }
        NoteCard {
            Heading("Reminders")
            Chips(listOf("Off", "On"), if (pl.notify == true) 1 else 0) { i -> m.setNotify(i == 1) }
            Body(
                if (pl.notify == true) "A quiet reminder a day, three days and a week after you last played, at six in the evening. Then nothing more until you play again."
                else "Off. Turn it on for a few gentle reminders when you have been away. They stay on this device.", size = 15f,
            )
            if (m.notifyDenied) Body("Notifications are off for Madder in Android Settings. Turn them on there, then try again.", bold = true, size = 15f)
        }
        NoteCard {
            Heading("Sound")
            Chips(listOf("Tile sounds on", "Tile sounds off"), if (pl.mute == true) 1 else 0) { i -> m.update { it.mute = i == 1 } }
            BasicText("Music", style = mad(16f, FontWeight.SemiBold, t.ink))
            Chips(listOf("Off", "Soft", "Fuller"), pl.music ?: 1) { i -> m.update { it.music = i } }
        }
        NoteCard {
            Heading("Board size")
            Chips(listOf("Matched to me", "Full size"), if (pl.full == true) 1 else 0) { i -> m.update { it.full = i == 1 } }
            Body(
                if (pl.full == true) "Daily, weekend and mixed boards always start with every tile to sort."
                else "Daily, weekend and mixed boards start with fewer tiles to sort, to match how far you are.", size = 15f,
            )
        }
        NoteCard {
            Heading("Finish")
            Body("How a finished board shines. More open as you finish weekend boards.", size = 15f)
            val cur = pl.fin ?: 0
            Chips(
                FINISHES.indices.map { if (e.finOpen(pl, it)) FINISHES[it].name else "${FINISHES[it].name} (${maxOf(0, FINISHES[it].weekends - wk)} more)" },
                if (e.finOpen(pl, cur)) cur else 0,
            ) { i -> if (e.finOpen(pl, i)) m.update { it.fin = i } }
        }
    }, right = {
        NoteCard {
            Heading("Players on this device")
            Body("Each player has their own shelf and boards. Someone with their own phone doesn’t need to be added here.", size = 15f)
            for (k in ids) {
                val p = m.store.players[k] ?: continue
                val on = k == m.store.cur
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .border(if (on) 3.dp else 1.2.dp, t.ink, RoundedCornerShape(14.dp))
                        .semantics { selected = on }
                        .clickable(role = Role.Button) { m.switchPlayer(k) }
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(p.name, style = mad(17f, FontWeight.SemiBold, t.ink))
                    BasicText("${p.found.size} pigments", style = mad(15f, FontWeight.Normal, t.sub))
                }
            }
            Field(name, { name = it }, "Name")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Rename ${pl.name}", small = true, enabled = trimmed.isNotEmpty()) { m.update { it.name = trimmed }; name = "" }
                PillButton("Add player", small = true, enabled = trimmed.isNotEmpty()) { m.addPlayer(trimmed); note = "$trimmed is playing now."; name = "" }
            }
        }
        if (pl.open != true) NoteCard {
            Heading("Skip the path")
            Body("Daily boards, events, the shelf and the mixer open as you finish levels. You can open them all now and still play the path.", size = 15f)
            PillButton("Open everything", small = true) { m.update { it.open = true }; note = "Everything is open." }
        }
        NoteCard {
            Heading("Move or back up progress")
            Body("Progress lives on this device only. Copy your code and keep it somewhere safe, or load it on another phone. Loading adds to what is there and never removes anything.", size = 15f)
            PillButton("Copy my code", small = true) { clip.setText(AnnotatedString(e.packCode(pl))); note = "Your code is copied." }
            BasicText("Load a code", style = mad(16f, FontWeight.SemiBold, t.ink))
            Field(code, { code = it }, "Paste a code here", lines = 3, label = "Code to load")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Paste", small = true) { clip.getText()?.text?.let { code = it } }
                PillButton("Load into ${pl.name}", small = true, enabled = code.isNotBlank()) {
                    val added = m.loadCode(code.trim())
                    note = when { added == null -> "That doesn’t look like a Madder code."; added > 0 -> "Added $added from the code."; else -> "Nothing new in that code." }
                    if (added != null) code = ""
                }
            }
        }
        NoteCard {
            Heading("Backup")
            Body("Your progress and settings are saved with your phone’s Google backup, and come back when you set up a new phone from it. Nothing is sent anywhere else. You can also copy a code above.", size = 15f)
        }
        NoteCard {
            Heading("Play Games")
            val list = e.achievements(pl)
            Body("${list.count { it.done }} of ${list.size} achievements. " + if (m.gamesSignedIn) "Signed in to Google Play Games." else "Not signed in to Google Play Games.", size = 15f)
            if (m.gamesSignedIn) PillButton("Show in Play Games", small = true) { m.gamesClient?.showAchievements() }
            if (m.tabOpen(Tab.Shelf)) PillButton("See all awards", small = true) { m.shelfTab = ShelfTab.Awards; m.tab = Tab.Shelf }
        }
        NoteCard {
            Heading("Privacy and support")
            BasicText("Privacy", Modifier.heightIn(min = 44.dp).clickable(role = Role.Button) { links.openUri("$SITE/privacy.html") }, style = mad(17f, FontWeight.SemiBold, t.ink))
            BasicText("Support", Modifier.heightIn(min = 44.dp).clickable(role = Role.Button) { links.openUri("$SITE/support.html") }, style = mad(17f, FontWeight.SemiBold, t.ink))
        }
        Body("Madder keeps your progress on your devices. It is not sent anywhere.", size = 14f)
    })
}
