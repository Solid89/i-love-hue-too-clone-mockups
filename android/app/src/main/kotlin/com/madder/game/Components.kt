package com.madder.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import madder.Board

fun polyPath(pts: List<Offset>): Path {
    val p = Path()
    if (pts.isEmpty()) return p
    p.moveTo(pts[0].x, pts[0].y)
    for (i in 1 until pts.size) p.lineTo(pts[i].x, pts[i].y)
    p.close()
    return p
}

fun DrawScope.fillTile(pts: List<Offset>, color: Color, scale: Float) = fillTile(polyPath(pts), color, scale)

fun DrawScope.fillTile(path: Path, color: Color, scale: Float) {
    drawPath(path, color, style = Fill)
    drawPath(path, color, style = Stroke(width = 1.5f * scale, join = StrokeJoin.Round))
}

// ---- text

@Composable
fun Title(text: String, size: Float = 40f) {
    val t = LocalMad.current
    BasicText(text, Modifier.fillMaxWidth().semantics { contentDescription = text }, style = mad(size, FontWeight.Bold, t.ink, -size * 0.03f))
}

@Composable
fun Body(text: String, bold: Boolean = false, size: Float = 17f) {
    val t = LocalMad.current
    BasicText(text, Modifier.fillMaxWidth(), style = mad(size, if (bold) FontWeight.SemiBold else FontWeight.Normal, if (bold) t.ink else t.sub))
}

// ---- controls

@Composable
fun PillButton(title: String, filled: Boolean = false, small: Boolean = false, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = LocalMad.current
    val shape = CircleShape
    Box(
        modifier
            .then(if (small) Modifier else Modifier.fillMaxWidth())
            .alpha(if (enabled) 1f else 0.45f)
            .heightIn(min = if (small) 44.dp else 54.dp)
            .background(if (filled) t.ink else Color.Transparent, shape)
            .border(2.dp, t.ink, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = if (small) 18.dp else 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(title, style = mad(if (small) 16f else 18f, FontWeight.SemiBold, if (filled) t.bg else t.ink).copy(textAlign = TextAlign.Center))
    }
}

/** The move target: a large number in a black pill with a white outline. */
@Composable
fun TargetPill(number: Int) {
    Box(
        Modifier.widthIn(min = 56.dp).heightIn(min = 42.dp)
            .background(colorOf("#161616"), CircleShape).border(2.dp, Color.White, CircleShape)
            .padding(horizontal = 16.dp)
            .semantics { contentDescription = "Target $number moves" },
        contentAlignment = Alignment.Center,
    ) { BasicText("$number", style = mad(28f, FontWeight.Bold, Color.White)) }
}

@Composable
fun StarIcon(size: Float = 18f) {
    Canvas(Modifier.size(size.dp)) {
        val raw = listOf(12f to 1.8f, 15.1f to 8.4f, 22.3f to 9.3f, 17f to 14.3f, 18.4f to 21.4f, 12f to 17.9f, 5.6f to 21.4f, 7f to 14.3f, 1.7f to 9.3f, 8.9f to 8.4f)
        drawPath(polyPath(raw.map { Offset(this.size.width * it.first / 24, this.size.height * it.second / 24) }), colorOf("#7a4600"))
    }
}

@Composable
fun StarLine(text: String, bold: Boolean = false) {
    val t = LocalMad.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        StarIcon()
        BasicText(text, style = mad(17f, if (bold) FontWeight.SemiBold else FontWeight.Normal, if (bold) t.ink else t.sub))
    }
}

// ---- mosaics

/** A still picture of a board, in the order [perm] gives (or solved). */
@Composable
fun Mosaic(board: Board, perm: List<Int>? = null, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val S = board.geo.S
        val f = BoardFrame(S, size, shouldTurn(S, size))
        for ((i, q) in S.t.withIndex()) fillTile(f.poly(q), colorOf(board.cols[perm?.get(i) ?: i]), f.scale)
    }
}
