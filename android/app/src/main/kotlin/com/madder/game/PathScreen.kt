package com.madder.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import madder.*

private val what = mapOf("shelf" to "your shelf", "mix" to "the mixer", "quick" to "daily boards", "event" to "seasonal events", "main" to "the main daily board", "long" to "the long daily board")

/** A screen that is one column on a phone and two on a tablet. */
@Composable
fun TwoColumn(wide: Boolean, left: @Composable () -> Unit, right: @Composable () -> Unit) {
    if (wide) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 20.dp), horizontalArrangement = Arrangement.spacedBy(36.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) { left() }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) { right() }
        }
    } else {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { left(); right() }
    }
}

@Composable
fun PathScreen(m: AppModel, wide: Boolean) {
    val t = LocalMad.current
    val e = m.e
    val pl = m.pl
    val d = e.pathDone(pl)
    val all = d >= LAST
    val n = if (all) LAST else d + 1
    val id = if (all) "n:${pl.endless + 1}" else "p:$n"
    val b = e.myBoard(pl, id)
    val ch = e.levels[n - 1].ch
    val stars = pl.star.size
    val locked = if (pl.open == true) null else OPENS.filter { !e.isOpen(pl, it.key) }.minByOrNull { it.value }
    val gift = e.nextGift(pl)
    var chapOpen by remember { mutableStateOf<Int?>(null) }

    TwoColumn(wide, left = {
        Title(b.title)
        Body(if (all) "You finished all $LAST levels." else "${CHAPTERS[ch].name}, $d of $LAST levels finished", bold = true, size = 18f)
        if (stars > 0) StarLine("$stars star${if (stars == 1) "" else "s"} for finishing within the target")
        Box(Modifier.fillMaxWidth().height(300.dp).clickable(role = Role.Button) { m.open(id) }.semantics { contentDescription = "Play ${b.title}" }) {
            Mosaic(b, m.look(id), Modifier.fillMaxWidth().height(300.dp))
        }
        PillButton(if (pl.prog[id] != null) "Continue" else if (d > 0 || all) "Play ${b.title.lowercase()}" else "Start", filled = true) { m.open(id) }
        if (!all && e.endlessOpen(pl)) PillButton("Play endless ${pl.endless + 1}") { m.open("n:${pl.endless + 1}") }
        if (locked != null && what[locked.key] != null) Body("Finish level ${locked.value} to open ${what[locked.key]}.")
        if (e.isOpen(pl, "shelf") && gift > 0) Body("Your next pigment on the path is at level $gift.")
    }, right = {
        for (k in CHAPTERS.indices) Chapter(m, k, ch, d, chapOpen ?: ch) { chapOpen = if (it == (chapOpen ?: ch)) -1 else it }
        if (!e.endlessOpen(pl)) Row(Modifier.fillMaxWidth().heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(18.dp).border(2.dp, t.line, CircleShape))
            BasicText("Endless", Modifier.weight(1f), style = mad(18f, FontWeight.SemiBold, t.sub))
            BasicText("After level $LAST", style = mad(16f, color = t.sub))
        }
    })
}

@Composable
private fun Chapter(m: AppModel, k: Int, current: Int, doneCount: Int, at: Int, toggle: (Int) -> Unit) {
    val t = LocalMad.current
    val pl = m.pl
    val c = CHAPTERS[k]
    val first = k * PER + 1
    val fin = (0 until PER).count { pl.done["p:${first + it}"] != null }
    val on = k == at && k <= current
    val isLocked = k > current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.line))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(enabled = !isLocked, role = Role.Button) { toggle(k) }
                .semantics { contentDescription = "${c.name}, ${if (on) "expanded" else "collapsed"}" },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(18.dp).background(if (isLocked) Color.Transparent else colorOf(c.stops[0]), CircleShape).then(if (isLocked) Modifier.border(2.dp, t.line, CircleShape) else Modifier))
            BasicText(c.name, Modifier.weight(1f), style = mad(18f, FontWeight.SemiBold, if (isLocked) t.sub else t.ink))
            BasicText(if (isLocked) "Levels $first to ${first + PER - 1}" else "$fin of $PER", style = mad(16f, color = t.sub))
        }
        if (on) Column(Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (row in 0 until 3) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (col in 0 until 5) {
                    val i = row * 5 + (if (row % 2 == 0) col else 4 - col)
                    Cell(m, first + i, i, c)
                }
            }
        }
    }
}

@Composable
private fun Cell(m: AppModel, n: Int, i: Int, c: madder.Chapter) {
    val t = LocalMad.current
    val pl = m.pl
    val done = pl.done["p:$n"] != null
    val now = n == m.e.pathDone(pl) + 1
    val col = hex(ramp(c.stops, i.toDouble() / (PER - 1)))
    val light = lab(col)[0] > 0.66
    val starred = pl.star["p:$n"] != null
    val label = "Level $n${if (starred) ", star" else ""}${if (done) ", finished" else if (now) ", play next" else ", locked"}"
    Box(Modifier.size(50.dp).semantics { contentDescription = label }) {
        Box(
            Modifier.size(50.dp)
                .background(if (done) colorOf(col) else Color.Transparent, CircleShape)
                .border(if (now) 4.dp else if (done) 0.dp else 2.dp, if (now) t.ink else t.line, CircleShape)
                .clickable(enabled = done || now, role = Role.Button) { m.open("p:$n") },
            contentAlignment = Alignment.Center,
        ) { BasicText("$n", style = mad(18f, FontWeight.SemiBold, if (done) (if (light) colorOf("#161616") else Color.White) else (if (now) t.ink else t.sub))) }
        if (starred) Box(Modifier.align(Alignment.TopEnd).offset(3.dp, (-3).dp).size(14.dp).background(colorOf("#161616"), CircleShape).border(3.dp, colorOf("#ffcf5c"), CircleShape))
    }
}
