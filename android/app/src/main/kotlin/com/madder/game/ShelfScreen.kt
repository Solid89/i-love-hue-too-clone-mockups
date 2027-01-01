package com.madder.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import madder.*

private val groupNames = listOf("All", "Earth and mineral", "Plant and animal", "Man-made")

@Composable
fun ShelfScreen(m: AppModel, wide: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp)) {
            Chips(ShelfTab.entries.map { it.title }, m.shelfTab.ordinal) { m.shelfTab = ShelfTab.entries[it] }
        }
        when (m.shelfTab) {
            ShelfTab.Pigs -> PigmentsPart(m, wide)
            ShelfTab.Sets -> SetsPart(m)
            ShelfTab.Awards -> AwardsPart(m)
            ShelfTab.Gallery -> GalleryPart(m)
        }
    }
}

private fun newestPigment(pl: Player): Int =
    pl.found.entries.sortedWith(compareBy({ it.value }, { -(it.key.toIntOrNull() ?: 0) })).lastOrNull()?.key?.toIntOrNull() ?: 0

private fun foundLine(got: Boolean, whenFound: String, ev: Int?): String {
    if (got) return if (whenFound.isEmpty()) "You started with this one" else "Found ${dateText(whenFound, weekday = false, year = true)}"
    if (ev != null) { val d = EVENTS[ev]; return "Only in ${d.name}, from ${d.d} ${monthNames[d.m - 1]}" }
    return "Waiting on the path, or in your pigment jar"
}

@Composable
private fun PigmentsPart(m: AppModel, wide: Boolean) {
    val t = LocalMad.current
    val e = m.e
    val pl = m.pl
    var group by remember { mutableIntStateOf(-1) }
    val at = m.shelfAt ?: newestPigment(pl)
    val p = e.pigments[at]
    val got = pl.found[at.toString()] != null
    val ev = e.eventOf[at]
    TwoColumn(wide, left = {
        Wall(m, at, group, turn = !wide)
        Chips(groupNames, group + 1) { group = it - 1 }
    }, right = {
        Body("${pl.found.size} of ${e.pigments.size} found", bold = true, size = 18f)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
            Hat(e.hat, if (got) p.h else "#bdbdbd", !got, Modifier.width(120.dp).height(90.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BasicText(p.n, style = mad(34f, FontWeight.Bold, t.ink, -1f))
                Body(if (got) p.t else "Its color and story stay hidden until you find it.")
                Body(foundLine(got, pl.found[at.toString()] ?: "", ev), bold = true)
            }
        }
        if (got && m.tabOpen(Tab.Mix)) PillButton("Mix a board with it", filled = true) {
            m.update { it.mix = it.mix.copy(cs = it.mix.cs.toMutableList().also { c -> c[m.corner.coerceIn(0, c.size - 1)] = at }) }
            m.tab = Tab.Mix
        } else if (!got && ev != null) PillButton("See the event") { m.tab = Tab.Event }
    })
}

/** The hat tile, filled with a pigment or drawn dashed when not found yet. */
@Composable
fun Hat(hat: madder.Hat, hex: String, open: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val s = minOf(size.width / (hat.w.toFloat() + 12), size.height / (hat.h.toFloat() + 12))
        val ox = (size.width - (hat.w.toFloat() + 12) * s) / 2 + 6 * s
        val oy = (size.height - (hat.h.toFloat() + 12) * s) / 2 + 6 * s
        val pts = (0 until hat.t.size / 2).map { Offset(ox + hat.t[it * 2].toFloat() * s, oy + hat.t[it * 2 + 1].toFloat() * s) }
        val path = polyPath(pts)
        drawPath(path, colorOf(hex))
        if (open) drawPath(path, colorOf("#6a6a6a"), style = Stroke(3 * s, join = StrokeJoin.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12 * s, 10 * s))))
    }
}

/** One tile for each pigment. Found ones show their color. Tap a tile to pick it. */
@Composable
private fun Wall(m: AppModel, selected: Int, group: Int, turn: Boolean) {
    val e = m.e
    val pl = m.pl
    val W = e.wall
    val S = ShapeSize(W.w, W.h, W.t)
    val ratio = if (turn) (W.h / W.w).toFloat() else (W.w / W.h).toFloat()
    var box by remember { mutableStateOf(Size.Zero) }
    Canvas(
        Modifier.fillMaxWidth().aspectRatio(ratio)
            .semantics { contentDescription = "Your pigments, one per tile" }
            .pointerInput(turn, box) {
                detectTapGestures { at ->
                    val f = BoardFrame(S, Size(size.width.toFloat(), size.height.toFloat()), turn)
                    for (i in W.t.indices) if (inside(at, f.poly(W.t[i]))) { m.shelfAt = W.a[i]; break }
                }
            },
    ) {
        box = size
        val f = BoardFrame(S, size, turn)
        val order = W.t.indices.sortedBy { if (W.a[it] == selected) 1 else 0 }
        for (i in order) {
            val k = W.a[i]
            val found = pl.found[k.toString()] != null
            val sel = k == selected
            val path = polyPath(f.poly(W.t[i]))
            val dim = !(sel || group < 0 || e.pigments[k].g == group)
            val fill = if (found) colorOf(e.pigments[k].h) else colorOf("#bdbdbd")
            val edge = if (sel) colorOf("#161616") else if (found) colorOf(e.pigments[k].h) else colorOf("#a0a0a0")
            val a = if (dim) 0.18f else 1f
            drawPath(path, fill, alpha = a)
            drawPath(path, edge, alpha = a, style = Stroke((if (sel) 8f else 1.5f) * f.scale, join = StrokeJoin.Round))
        }
    }
}

@Composable
private fun Column1(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { content() }
}

@Composable
private fun SetsPart(m: AppModel) {
    val t = LocalMad.current
    val e = m.e
    val pl = m.pl
    val finished = e.sets.indices.count { e.setDone(pl, it) }
    Column1 {
        Title("Sets", 36f)
        Body("$finished of ${e.sets.size} finished. Each one opens a new background to play on.", bold = true)
        for ((k, s) in e.sets.withIndex()) {
            val n = s.has.count { pl.found[it.toString()] != null }
            val bg = BGS.firstOrNull { it.set == k }
            NoteCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Heading(s.name)
                }
                BasicText("$n of ${s.has.size}", style = mad(17f, FontWeight.SemiBold, t.ink))
                Body(s.text, size = 16f)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in s.has) {
                        if (pl.found[i.toString()] != null) Box(Modifier.semantics { contentDescription = e.pigments[i].n }) { Dot(e.pigments[i].h, 26f) }
                        else Box(Modifier.size(26.dp).border(2.dp, colorOf("#8f8f8f"), CircleShape).semantics { contentDescription = "Not found yet" })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(24.dp).background(colorOf(bg?.color ?: "#cccccc"), RoundedCornerShape(4.dp)))
                    BasicText("${bg?.name ?: ""} background" + if (n == s.has.size) ", yours to use" else "", style = mad(16f, FontWeight.Normal, t.sub))
                }
            }
        }
        NoteCard {
            Heading("Endless")
            Body(if (e.endlessOpen(pl)) "${pl.endless} endless board${if (pl.endless == 1) "" else "s"} finished." else "Opens after level $LAST.")
            for (b in BGS.filter { it.endless != null }) Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(24.dp).background(colorOf(b.color), RoundedCornerShape(4.dp)))
                BasicText("${b.name} background" + if (pl.endless >= (b.endless ?: 0)) ", yours to use" else " after ${b.endless} boards", style = mad(16f, FontWeight.Normal, t.sub))
            }
        }
    }
}

@Composable
private fun AwardsPart(m: AppModel) {
    val t = LocalMad.current
    val list = m.e.achievements(m.pl)
    val got = list.count { it.done }
    val best = m.pl.run?.best ?: 0
    Column1 {
        Title("Awards", 36f)
        Body("$got of ${list.size} earned. Best streak $best ${if (best == 1) "day" else "days"}, now ${m.streak}.", bold = true)
        for (a in list) Column(
            Modifier.fillMaxWidth().border(if (a.done) 2.5.dp else 1.5.dp, if (a.done) t.ink else t.line, RoundedCornerShape(14.dp)).padding(14.dp)
                .semantics(mergeDescendants = true) { contentDescription = "${a.def.name}. ${a.def.text} " + if (a.done) "Earned" else "${minOf(a.value, a.def.goal)} of ${a.def.goal}" },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BasicText(a.def.name, style = mad(18f, FontWeight.SemiBold, t.ink))
                if (a.done) StarIcon(18f) else BasicText("${minOf(a.value, a.def.goal)} of ${a.def.goal}", style = mad(15f, FontWeight.Normal, t.sub))
            }
            BasicText(a.def.text, style = mad(15f, FontWeight.Normal, t.sub))
            Box(Modifier.fillMaxWidth().height(10.dp).border(1.5.dp, t.line, CircleShape)) {
                Box(Modifier.fillMaxWidth((a.percent / 100).toFloat().coerceIn(0f, 1f)).height(10.dp).background(t.ink, CircleShape))
            }
        }
    }
}

private val kindNames = listOf("p" to "Path", "d" to "Daily", "w" to "Weekend", "e" to "Seasons", "x" to "Mixed", "n" to "Endless")

fun galleryIds(pl: Player): Map<String, List<String>> {
    val all = LinkedHashMap<String, MutableList<String>>()
    for (id in pl.done.keys.sorted()) all.getOrPut(id.take(1)) { mutableListOf() }.add(id)
    if (pl.endless > 0) all["n"] = (1..pl.endless).map { "n:$it" }.toMutableList()
    all["p"]?.sortBy { it.drop(2).toIntOrNull() ?: 0 }
    return all
}

fun galleryLabel(id: String): String {
    val a = id.split(":")
    return when (a[0]) {
        "p" -> "Level ${a[1]}"
        "n" -> "Endless ${a[1]}"
        "x" -> SHAPE_NAMES[a[1]] ?: "Mixed"
        "e" -> "${EVENTS.firstOrNull { it.id == a[1] }?.name ?: "Event"} ${a.getOrElse(3) { "" }}"
        else -> dateText(a[1], weekday = false).split(" ").take(2).joinToString(" ") + ", " + a.getOrElse(2) { "" }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GalleryPart(m: AppModel) {
    val all = galleryIds(m.pl)
    val kinds = kindNames.filter { all.containsKey(it.first) }
    var kind by remember { mutableStateOf("") }
    var more by remember { mutableIntStateOf(24) }
    val cur = if (all.containsKey(kind)) kind else (kinds.firstOrNull()?.first ?: "")
    val ids = (all[cur] ?: emptyList()).reversed()
    Column1 {
        Title("Gallery", 36f)
        Body(if (ids.isEmpty()) "Finish a board and it hangs here." else "Every board you finish hangs here.", bold = true)
        if (kinds.size > 1) Chips(kinds.map { it.second }, kinds.indexOfFirst { it.first == cur }.coerceAtLeast(0)) { kind = kinds[it].first; more = 24 }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            for (id in ids.take(more)) GalleryCell(m, id)
        }
        if (ids.size > more) PillButton("Show more") { more += 24 }
    }
}

@Composable
private fun GalleryCell(m: AppModel, id: String) {
    val t = LocalMad.current
    val b = m.e.myBoard(m.pl, id)
    Column(Modifier.width(104.dp).semantics { contentDescription = "${galleryLabel(id)}, finished" }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Mosaic(b, null, Modifier.fillMaxWidth().height(96.dp))
        BasicText(galleryLabel(id), style = mad(14f, FontWeight.SemiBold, t.ink))
    }
}
