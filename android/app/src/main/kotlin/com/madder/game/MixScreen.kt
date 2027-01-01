package com.madder.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.hypot
import madder.*

private val thumbCounts = mapOf("hat" to 3, "rhomb" to 9, "seed" to 12, "cairo" to 8, "rose" to 28, "brick" to 8, "scale" to 8, "floret" to 7, "spiral" to 25, "glass" to 9)
private val shapeLabels = mapOf("hat" to "Hat", "rhomb" to "Rhomb", "seed" to "Seed", "cairo" to "Cairo", "rose" to "Rose", "brick" to "Brick", "scale" to "Scale", "floret" to "Floret", "spiral" to "Spiral", "glass" to "Glass")

/** The board id a mix makes, so the same mix is always the same board. */
fun mixId(mx: MixSetup): String = "x:${mx.shape}:${mx.cs.joinToString(",")}" + if (mx.size == 1) "" else ":${mx.size}"

private fun hueOf(e: Engine, i: Int): Double {
    val l = lab(e.pigments[i].h)
    return (atan2(l[2], l[1]) + 6.28) % 6.28
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MixScreen(m: AppModel, wide: Boolean) {
    val t = LocalMad.current
    val e = m.e
    val pl = m.pl
    val mx = pl.mix
    val id = mixId(mx)
    val b = e.myBoard(pl, id)
    val mine = pl.found.keys.mapNotNull { it.toIntOrNull() }.sortedBy { hueOf(e, it) }
    val corner = m.corner.coerceIn(0, mx.cs.size - 1)

    TwoColumn(wide, left = {
        Title("Mix your own board")
        Body("Pick a corner, then a pigment from your shelf.")
        Mosaic(b, null, Modifier.fillMaxWidth().height(280.dp))
    }, right = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (row in (0 until minOf(4, mx.cs.size)).chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (i in row) {
                    val k = mx.cs[i]
                    val on = corner == i
                    Row(
                        Modifier.weight(1f).heightIn(min = 54.dp)
                            .border(if (on) 3.dp else 1.5.dp, if (on) t.ink else t.line, RoundedCornerShape(14.dp))
                            .semantics { selected = on }
                            .clickable(role = Role.Button) { m.corner = i }
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Dot(e.pigments[k].h, 30f)
                        BasicText(e.pigments[k].n, maxLines = 1, style = mad(16f, FontWeight.SemiBold, t.ink))
                    }
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (k in mine) {
                val on = mx.cs[corner] == k
                Column(
                    Modifier.size(44.dp).background(colorOf(e.pigments[k].h), CircleShape)
                        .border(if (on) 4.dp else 1.dp, if (on) t.ink else Color.Black.copy(alpha = 0.2f), CircleShape)
                        .semantics { contentDescription = e.pigments[k].n; selected = on }
                        .clickable(role = Role.Button) { m.update { it.mix = it.mix.copy(cs = it.mix.cs.toMutableList().also { c -> c[corner] = k }) } },
                ) {}
            }
        }
        Heading("Tile shape")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (k in e.shapeKeys.filter { e.shapeOpen(pl, it) }) {
                val on = mx.shape == k
                Column(
                    Modifier.border(if (on) 3.dp else 1.5.dp, if (on) t.ink else t.line, RoundedCornerShape(14.dp))
                        .semantics { contentDescription = "${shapeLabels[k] ?: k} tiles"; selected = on }
                        .clickable(role = Role.Button) { m.update { it.mix = it.mix.copy(shape = k) } }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ShapeThumb(e, k, Modifier.size(64.dp))
                    BasicText(shapeLabels[k] ?: k, style = mad(14f, FontWeight.Medium, t.ink))
                }
            }
        }
        Heading("Size")
        Chips(listOf("Small", "Medium", "Large"), mx.size) { i -> m.update { it.mix = it.mix.copy(size = i) } }
        PillButton(if (pl.prog[id] != null) "Continue" else "Shuffle and play", filled = true) { m.open(id) }
        Body("${e.room(b)} tiles to sort" + (if (pl.full == true) "" else ", matched to your level") + ".")
    })
}

/** The middle of a shape's tiling, drawn as outlines. */
@Composable
fun ShapeThumb(e: Engine, shape: String, modifier: Modifier) {
    Canvas(modifier) {
        val g = e.geo(shape, 0)
        val S = g.S
        val cx = S.w / 2; val cy = S.h / 2
        val near = g.c.indices.sortedBy { hypot(g.c[it][0] - cx, g.c[it][1] - cy) }.take(thumbCounts[shape] ?: 8)
        val xs = ArrayList<Double>(); val ys = ArrayList<Double>()
        for (i in near) { var k = 0; while (k + 1 < S.t[i].size) { xs.add(S.t[i][k]); ys.add(S.t[i][k + 1]); k += 2 } }
        if (xs.isEmpty()) return@Canvas
        val x0 = xs.min(); val y0 = ys.min()
        val w = maxOf(xs.max() - x0, ys.max() - y0)
        val sc = (minOf(size.width, size.height) / (w * 1.06)).toFloat()
        for (i in near) {
            val pts = (0 until S.t[i].size / 2).map { Offset(((S.t[i][it * 2] - x0 + w * 0.03) * sc).toFloat(), ((S.t[i][it * 2 + 1] - y0 + w * 0.03) * sc).toFloat()) }
            drawPath(polyPath(pts), colorOf("#161616"), style = Stroke(maxOf(1f, (w * 0.03 * sc).toFloat()), join = StrokeJoin.Round))
        }
    }
}
