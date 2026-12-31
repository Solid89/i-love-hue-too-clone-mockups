package com.madder.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import madder.*

@Composable
fun PlayScreen(m: AppModel) {
    val s = m.session ?: return
    val t = LocalMad.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val mw = maxWidth
        val mh = maxHeight
        val wide = mw > mh * 1.1f
        if (wide) {
            Row(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight()) { BoardView(m) }
                Column(Modifier.width(minOf(400.dp, mw * 0.38f)).verticalScroll(rememberScrollState()).padding(vertical = 10.dp)) { Side(m, true) }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BasicText(s.b.title, Modifier.weight(1f), maxLines = 1, style = mad(24f, FontWeight.Bold, t.ink))
                    if (!s.done) {
                        BasicText("${s.m} ${if (s.m == 1) "move" else "moves"}", style = mad(16f, FontWeight.SemiBold, t.ink))
                        TargetPill(m.e.target(s.b))
                    }
                    PillButton("Close", small = true) { m.close() }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) { BoardView(m) }
                Column(Modifier.fillMaxWidth().heightIn(max = mh * (if (s.done) 0.5f else 0.34f)).verticalScroll(rememberScrollState())) { Side(m, false) }
            }
        }
    }
}

@Composable
private fun Side(m: AppModel, wide: Boolean) {
    // Read the session here, not from a parameter: it is one object that changes, so a parameter would never look new.
    val s = m.session ?: return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (s.done) Won(m) else Playing(m, wide)
    }
}

@Composable
private fun Playing(m: AppModel, wide: Boolean) {
    val s = m.session ?: return
    val t = LocalMad.current
    val b = s.b
    val pl = m.pl
    if (wide) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BasicText(b.title, Modifier.weight(1f), style = mad(36f, FontWeight.Bold, t.ink, -1f))
        PillButton("Close", small = true) { m.close() }
    }
    if (b.tip.isNotEmpty()) Body(b.tip, bold = true)
    else if (b.level == null && wide) Body((if (pl.tap == true) "Tap one tile, then another, to swap them." else "Drag a tile onto another to swap them.") + " Dotted tiles are already right.")
    if (wide) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText("${s.m} ${if (s.m == 1) "move" else "moves"}", style = mad(18f, FontWeight.SemiBold, t.ink))
        TargetPill(m.e.target(b))
    }
    if (s.showing) {
        PillButton("I’m ready", filled = true) { m.endLook() }
        Body("Look at the colors, then they are shuffled.", size = 15f)
    } else {
        if ((b.level ?: 99) >= 11) Backgrounds(m)
        val want = m.e.looseFor(pl, b.id)
        if (m.e.room(b) > want) PillButton("Start again with $want tiles to sort", small = true) { m.again() }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PillButton("Undo", small = true, enabled = s.h.isNotEmpty()) { m.undo() }
            PeekButton(m)
            PillButton(if (s.placesLeft < 1) "None left" else "Place one (${s.placesLeft})", small = true, enabled = s.placesLeft > 0) { m.place() }
        }
        if (wide) PillButton("Shuffle again", small = true) { m.again() }
    }
}

/** Holding this shows the finished picture. Letting go hides it. */
@Composable
private fun PeekButton(m: AppModel) {
    val t = LocalMad.current
    Box(
        Modifier.heightIn(min = 44.dp)
            .background(if (m.peek) t.ink else Color.Transparent, CircleShape)
            .border(2.dp, t.ink, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    m.holdPeek(true)
                    waitForUpOrCancellation()
                    m.holdPeek(false)
                }
            }
            .semantics { contentDescription = "Hold to peek at the finished picture" }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { BasicText(if (m.peek) "Release" else "Hold to peek", style = mad(16f, FontWeight.SemiBold, if (m.peek) t.bg else t.ink)) }
}

@Composable
private fun Backgrounds(m: AppModel) {
    val t = LocalMad.current
    val pl = m.pl
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText("Background", style = mad(18f, FontWeight.SemiBold, t.ink))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in BGS.indices) if (m.e.bgOpen(pl, i)) {
                Box(
                    Modifier.size(40.dp).background(colorOf(BGS[i].color), CircleShape)
                        .border(if (pl.bg == i) 4.dp else 1.dp, if (pl.bg == i) t.ink else Color.Black.copy(alpha = 0.2f), CircleShape)
                        .clickable { m.update { it.bg = i } }
                        .semantics { contentDescription = "${BGS[i].name} background" },
                )
            }
        }
    }
}

@Composable
private fun Won(m: AppModel) {
    val s = m.session ?: return
    val t = LocalMad.current
    val b = s.b
    val pl = m.pl
    val next = m.e.nextBoard(pl, s, m.today)
    if (s.got.isNotEmpty()) {
        for (i in s.got) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(56.dp).background(colorOf(m.e.pigments[i].h), CircleShape).border(1.dp, Color.Black.copy(alpha = 0.25f), CircleShape))
                BasicText(m.e.pigments[i].n, style = mad(32f, FontWeight.Bold, t.ink, -1f))
            }
            Body(m.e.pigments[i].t)
        }
        Body((if (s.got.size > 1) "Both are" else "It is") + " on your shelf now.", bold = true)
    } else Title(if (s.fresh) "Finished" else b.title, 36f)
    if (pl.star[b.id] != null) StarLine(if (s.fresh && s.star) "Within the target of ${m.e.target(b)}" else "Finished within the target", bold = true)
    Body(summary(m, s))
    if (s.fresh && m.streak >= 2) Body("${m.streak} days in a row.", bold = true)
    for (n in s.news) Body(n, bold = true)
    Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (next != null) PillButton(next.label, filled = true) { m.open(next.id) }
        PillButton("Play this board again") { m.again() }
        PillButton("Close", small = true) { m.close() }
    }
}

private fun summary(m: AppModel, s: PlaySession): String {
    if (s.fresh) {
        var t = "Solved in ${s.m} ${if (s.m == 1) "move" else "moves"}."
        if (!s.star) t += if (s.u > 0 || s.k > 0) " Finish without help to earn a star." else " The target is ${m.e.target(s.b)}."
        return t
    }
    val best = m.pl.done[s.b.id] ?: s.m
    return "Best: $best ${if (best == 1) "move" else "moves"}."
}
