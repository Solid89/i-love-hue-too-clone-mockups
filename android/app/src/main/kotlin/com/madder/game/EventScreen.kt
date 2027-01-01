package com.madder.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import madder.*

/** The event pages are drawn on midnight blue, whatever background the player chose. */
val NightTheme = MadTheme(colorOf("#14152a"), Color.White, colorOf("#cfd0e6"), colorOf("#6c6e94"), true, "#14152a")

@Composable
fun EventScreen(m: AppModel, wide: Boolean) {
    val e = m.e
    val pl = m.pl
    val ev = e.eventState(m.today)
    val def = ev.e
    val word = if (def.id == "night") "night" else "day"
    val c = e.eventCount(pl, def, ev.year.toString())
    val next = (1..maxOf(1, ev.open)).firstOrNull { ev.live && pl.done[e.eventId(ev, it)] == null }
    val wk = e.weekendState(m.today)
    val weekendFirst = !(ev.live && !wk.live)
    var showAll by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalMad provides NightTheme) {
        Box(Modifier.fillMaxWidth().background(NightTheme.bg)) {
            TwoColumn(wide, left = {
                Box(Modifier.widthIn(max = 520.dp).fillMaxWidth()) { Rose(m, ev, showAll) }
            }, right = {
                if (weekendFirst) WeekendPart(m)
                Title(def.name)
                Body("${def.text} Every third one has a twist: ${(TWISTS[def.twist]?.name ?: "").lowercase()}.")
                Body(
                    if (ev.live) "A new petal opens each $word until ${dateText(ev.last, weekday = false)}. The event closes at the end of ${dateText(ev.ends, weekday = false)}."
                    else "Opens ${dateText(numKey(ev.start), weekday = false)} and runs for two weeks.", bold = true,
                )
                if (ev.live) PillButton(
                    if (next != null) "Play $word $next" else if (c == 12) "All twelve finished" else "Next petal opens tomorrow",
                    filled = true, enabled = next != null,
                ) { next?.let { m.open(e.eventId(ev, it)) } }
                PillButton(if (showAll) "Back to my progress" else "See the whole rose") { showAll = !showAll }
                for ((k, g) in def.gifts.withIndex()) {
                    val i = e.pigIndex(g)
                    val got = pl.found[i.toString()] != null
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        Dot(e.pigments[i].h, 44f)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(g + if (got) " is on your shelf." else " after ${GIFT_AT[k]} petals.", style = mad(17f, FontWeight.SemiBold, NightTheme.ink))
                            BasicText(e.pigments[i].t, style = mad(16f, FontWeight.Normal, NightTheme.sub))
                        }
                    }
                }
                Body("Missed one? It waits for you until the event closes. These pigments come back next year.")
                if (!weekendFirst) WeekendPart(m)
            })
        }
    }
}

/** Three boards each weekend, with one twist for all three. */
@Composable
fun WeekendPart(m: AppModel) {
    val e = m.e
    val pl = m.pl
    val w = e.weekendState(m.today)
    NoteCard {
        Heading("Weekend: ${TWISTS[w.tw]?.name ?: ""}")
        Body(TWISTS[w.tw]?.tip ?: "", size = 16f)
        if (w.live) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                for (n in 1..3) {
                    val id = e.weekendId(w, n)
                    MiniBoard(m, id, "Board $n", if (pl.done[id] != null) "Done" else "${e.room(e.myBoard(pl, id))} to sort", Modifier.weight(1f))
                }
            }
            Body("Ends at the end of ${longDay(w.sun)}.", size = 15f)
        } else Body("Three boards, from ${longDay(w.sat)}.", bold = true)
    }
}

private fun petal(q: List<Double>, sc: Float): List<Offset> = (0 until q.size / 2).map { Offset((q[it * 2].toFloat() + 75) * sc, (q[it * 2 + 1].toFloat() + 75) * sc) }

/** The twelve-petal rose. A petal lights when its board is finished; open petals can be tapped to play. */
@Composable
private fun Rose(m: AppModel, ev: EventState, showAll: Boolean) {
    val e = m.e
    val pl = m.pl
    Canvas(
        Modifier.fillMaxWidth().aspectRatio(1f)
            .semantics { contentDescription = "Twelve petals, one for each board" }
            .pointerInput(ev.open, ev.live) {
                detectTapGestures { at ->
                    if (!ev.live) return@detectTapGestures
                    val sc = min(size.width, size.height) / 1150f
                    for (t in e.rose) if (t.n < ev.open && inside(at, petal(t.q, sc))) { m.open(e.eventId(ev, t.n + 1)); break }
                }
            },
    ) {
        val sc = min(size.width, size.height) / 1150f
        val dim = lab("#1b1c36")
        val hot = ArrayList<Triple<androidx.compose.ui.graphics.Path, Color, Color>>()
        for (t in e.rose) {
            val c0 = ramp(ev.e.stops, t.n / 11.0)
            val f = t.k / 5.0
            val jitter = ((t.k * 7 + t.n * 3) % 3 - 1) * 0.014
            val L = listOf(c0[0] + 0.05 - 0.1 * (1 - f) + jitter, c0[1] * (1 + 0.15 * f), c0[2] * (1 + 0.15 * f))
            val on = showAll || pl.done[e.eventId(ev, t.n + 1)] != null
            val open = t.n < ev.open && ev.live
            val fill = colorOf(if (on) hex(L) else if (open) "#2f3160" else hex(mix(dim, L, 0.28)))
            val stroke = if (on) colorOf(hex(L)) else if (open) Color.White else colorOf("#14152a")
            val width = (if (on) 1f else if (open) 3f else 1.5f) * sc * 2
            val path = polyPath(petal(t.q, sc))
            if (open && !on) hot.add(Triple(path, fill, stroke)) else {
                drawPath(path, fill); drawPath(path, stroke, style = Stroke(width, join = StrokeJoin.Round))
            }
        }
        // open petals are drawn last so their white outline is not covered by a neighbour
        for ((p, f, s) in hot) { drawPath(p, f); drawPath(p, s, style = Stroke(3f * sc * 2, join = StrokeJoin.Round)) }
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            textSize = maxOf(10f, 36f * sc) * 1.0f * density
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        for (n in 0 until 12) {
            val a = PI * (2 * n + 1.5) / 12
            val x = ((500 + 545 * sin(a) + 75) * sc).toFloat()
            val y = ((512 - 545 * cos(a) + 75) * sc).toFloat()
            paint.color = (if (n < ev.open && ev.live) Color.White else colorOf("#9a9cc0")).toArgb()
            drawContext.canvas.nativeCanvas.drawText("${n + 1}", x, y + paint.textSize / 3, paint)
        }
    }
}
