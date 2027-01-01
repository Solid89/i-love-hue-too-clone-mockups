package com.madder.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import madder.ShapeSize

/** Maps tile coordinates into a box, with the same 6-unit margin as the web game. A wide board can turn on its side. */
class BoardFrame(S: ShapeSize, size: Size, val turn: Boolean) {
    private val sw = S.w.toFloat()
    private val sh = S.h.toFloat()
    val scale: Float
    private val origin: Offset

    init {
        val w = if (turn) sh else sw
        val h = if (turn) sw else sh
        scale = max(0.0001f, min(size.width / (w + 12), size.height / (h + 12)))
        origin = Offset((size.width - (w + 12) * scale) / 2 + 6 * scale, (size.height - (h + 12) * scale) / 2 + 6 * scale)
    }

    fun point(x: Double, y: Double): Offset {
        val px = if (turn) sh - y.toFloat() else x.toFloat()
        val py = if (turn) x.toFloat() else y.toFloat()
        return Offset(origin.x + px * scale, origin.y + py * scale)
    }

    /** The tile coordinates under a point on screen. */
    fun unpoint(p: Offset): Offset {
        val px = (p.x - origin.x) / scale
        val py = (p.y - origin.y) / scale
        return if (turn) Offset(py, sh - px) else Offset(px, py)
    }

    fun poly(q: List<Double>): List<Offset> {
        val out = ArrayList<Offset>(q.size / 2)
        var i = 0
        while (i + 1 < q.size) { out.add(point(q[i], q[i + 1])); i += 2 }
        return out
    }
}

/** Whether a board should lie on its side to fill a box better. */
fun shouldTurn(S: ShapeSize, size: Size): Boolean {
    if (abs(S.w / S.h - 1) <= 0.05) return false
    return (S.w > S.h) != (size.width > size.height)
}

/** True when [p] is inside the polygon (even-odd rule). */
fun inside(p: Offset, poly: List<Offset>): Boolean {
    var c = false
    var j = poly.size - 1
    for (i in poly.indices) {
        val a = poly[i]; val b = poly[j]
        if ((a.y > p.y) != (b.y > p.y) && p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x) c = !c
        j = i
    }
    return c
}

/** Where every tile of a board sits in a box. Built once per board and box size, then reused by drawing and touch. */
class TileLayout(val frame: BoardFrame, val polys: List<List<Offset>>, val centers: List<Offset>) {
    val paths: List<androidx.compose.ui.graphics.Path> = polys.map { polyPath(it) }

    companion object {
        fun of(b: madder.Board, box: Size): TileLayout {
            val S = b.geo.S
            val f = BoardFrame(S, box, shouldTurn(S, box))
            return TileLayout(f, S.t.map { f.poly(it) }, b.geo.c.map { f.point(it[0], it[1]) })
        }
    }
}
