package com.madder.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import madder.*

fun longDay(k: String): String = dateText(k).replace(", ", " ")

/** "Thu 24" from a day key. */
fun shortDay(k: String): String {
    val p = dateText(k).split(", ")
    return p[0].take(3) + " " + (p.getOrNull(1)?.substringBefore(" ") ?: "")
}

/** The days shown under "Earlier this week": from when the player started, at most seven back. */
fun earlierDays(since: String, today: String): List<String> {
    val from = maxOf(dayNum(since), dayNum(today) - 7)
    val to = dayNum(today)
    return if (from >= to) emptyList() else (from until to).map { numKey(it) }
}

@Composable
fun StreakLine(n: Int, safe: Boolean) {
    if (n <= 0) return
    val t = LocalMad.current
    val text = if (safe) "day streak. Today is done." else "day streak. Finish a board today to keep it."
    Row(
        Modifier.semantics(mergeDescendants = true) { contentDescription = "$n $text" },
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        TargetPill(n)
        BasicText(text, Modifier.weight(1f), style = mad(16f, FontWeight.SemiBold, t.ink))
    }
}

@Composable
private fun MiniBoard(m: AppModel, id: String, label: String, sub: String? = null, modifier: Modifier = Modifier) {
    val t = LocalMad.current
    val b = m.e.myBoard(m.pl, id)
    val done = m.pl.done[id] != null
    Column(
        modifier.clickable(role = Role.Button) { m.open(id) }.semantics { contentDescription = "$label board" + if (done) ", finished" else "" },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Mosaic(b, m.look(id), Modifier.fillMaxWidth().height(110.dp))
        BasicText(label, style = mad(15f, FontWeight.SemiBold, t.ink))
        if (sub != null) BasicText(sub, style = mad(14f, FontWeight.Normal, t.sub))
    }
}

@Composable
private fun EventBanner(title: String, line: String, fill: String, sub: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(colorOf(fill), RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BasicText(title, style = mad(20f, FontWeight.Bold, Color.White))
        BasicText(line, style = mad(16f, FontWeight.Normal, colorOf(sub)))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(m: AppModel, wide: Boolean) {
    val t = LocalMad.current
    val e = m.e
    val pl = m.pl
    val today = m.today
    val hs = e.heroSize(pl)
    val id = "d:$today:$hs"
    val b = e.myBoard(pl, id)
    val done = pl.done[id] != null
    val more = e.spare(pl) > 0
    val parts = dateText(today).split(", ")
    val rest = listOf("quick", "long").filter { it != hs && e.isOpen(pl, it) }
    val allDone = listOf("quick", "main", "long").all { pl.done["d:$today:$it"] != null }
    val days = earlierDays(pl.since, today)

    TwoColumn(wide, left = {
        Title((parts.firstOrNull() ?: "") + ",\n" + (parts.getOrNull(1) ?: ""), 36f)
        StreakLine(m.streak, e.playedOn(pl, today))
        Box(Modifier.clickable(role = Role.Button) { m.open(id) }.semantics { contentDescription = "Open today's board" }) {
            Mosaic(b, m.look(id), Modifier.fillMaxWidth().height(300.dp))
        }
        PillButton(if (done) "See today’s board" else if (pl.prog[id] != null) "Continue" else "Play today’s board", filled = true) { m.open(id) }
        Body(
            if (allDone) "You finished all of today’s boards. New ones arrive at midnight."
            else if (done) "New boards arrive at midnight."
            else "${e.room(b)} tiles to sort" + (if (pl.full == true) "" else ", matched to your level") + ".",
        )
        if (more) {
            Body("Pigment jar: ${pl.jar} of $JAR. Each daily, weekend or endless board adds one. Fill it to find a pigment.", size = 15f)
        } else if (e.hidden(pl).isNotEmpty()) Body("The rest of your pigments are waiting on the path.")
        Body(b.note)
        b.names?.let { names ->
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in names) Row(
                    Modifier.heightIn(min = 36.dp).border(1.5.dp, t.line, CircleShape).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Dot(e.pigments[i].h)
                    BasicText(e.pigments[i].n, style = mad(15f, FontWeight.Medium, t.ink))
                }
            }
        }
        if (rest.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            for (s in rest) {
                val i = "d:$today:$s"
                MiniBoard(m, i, if (s == "quick") "Quick" else "Long", if (pl.done[i] != null) "Done" else "${e.room(e.myBoard(pl, i))} to sort", Modifier.weight(1f))
            }
        }
        if (!e.isOpen(pl, "long")) Body(if (hs == "quick") "The main daily board opens after level ${OPENS["main"]} on the path." else "The long daily board opens after level ${OPENS["long"]} on the path.")
    }, right = {
        if (days.isNotEmpty()) {
            Heading("Earlier this week")
            SideRow { for (k in days.reversed()) MiniBoard(m, "d:$k:$hs", shortDay(k), null, Modifier.width(96.dp)) }
        }
        if (m.tabOpen(Tab.Event)) {
            val w = e.weekendState(today)
            val c = e.weekendCount(pl, w)
            EventBanner(
                "Weekend: ${TWISTS[w.tw]?.name ?: ""}",
                if (w.live) (if (c == 3) "All three finished." else "$c of 3 finished. Ends ${longDay(w.sun)}.") else "Starts ${longDay(w.sat)}.",
                "#4b2d26", "#f0ddd6",
            ) { m.tab = Tab.Event }
            val ev = e.eventState(today)
            EventBanner(
                ev.e.name,
                if (ev.live) "${e.eventCount(pl, ev.e, ev.year.toString())} of 12 finished. Ends ${dateText(ev.ends, weekday = false)}." else "Starts ${dateText(numKey(ev.start), weekday = false)}.",
                "#14152a", "#cfd0e6",
            ) { m.tab = Tab.Event }
        }
    })
}
