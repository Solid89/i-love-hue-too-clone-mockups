package com.madder.game

import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import madder.*

private class Held(val i: Int) {
    var t by mutableStateOf(Offset.Zero)
    var over by mutableStateOf<Int?>(null)
    var moved by mutableStateOf(false)
}

/** True when the phone's animations are turned off. Then tiles do not tremble or fly; they just change. */
@Composable
fun rememberCalm(): Boolean {
    val ctx = LocalContext.current
    return remember { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** The board in play. The model changes at once; the offsets here only carry the eye from the old place to the new one. */
@Composable
fun BoardView(m: AppModel, modifier: Modifier = Modifier) {
    // The session is one object that changes; reading it through the model is what makes this redraw.
    val s = m.session ?: return
    val theme = LocalMad.current
    val calm = rememberCalm()
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val key = m.openCount
    val off = remember(key) { mutableStateMapOf<Int, Animatable<Offset, AnimationVector2D>>() }
    val pops = remember(key) { mutableStateMapOf<Int, Animatable<Float, AnimationVector1D>>() }
    val lifted = remember(key) { mutableStateMapOf<Int, Boolean>() }
    var held by remember(key) { mutableStateOf<Held?>(null) }
    var back by remember(key) { mutableStateOf<Held?>(null) }
    var sel by remember(key) { mutableStateOf<Int?>(null) }
    var lamp by remember(key) { mutableStateOf<Offset?>(null) }
    var grabbed by remember(key) { mutableStateOf(false) }
    var box by remember { mutableStateOf(IntSize.Zero) }
    var clock by remember { mutableLongStateOf(0L) }

    fun frame(): BoardFrame { val sz = Size(box.width.toFloat(), box.height.toFloat()); return BoardFrame(s.b.geo.S, sz, shouldTurn(s.b.geo.S, sz)) }
    fun centers(f: BoardFrame): List<Offset> = s.b.geo.c.map { f.point(it[0], it[1]) }

    val jiggle: Int? = if (s.b.level == 1 && !grabbed && s.m == 0 && !s.done && !s.showing) (0 until s.b.n).firstOrNull { !m.e.stuck(s, it) && !m.e.inPlace(s.b, s.p, it) } else null
    LaunchedEffect(jiggle != null && !calm) {
        if (jiggle != null && !calm) while (true) { androidx.compose.runtime.withFrameNanos { clock = it }; }
    }

    fun tick() { if (!calm) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    fun land() { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }

    fun nudge(b: Int, c: List<Offset>) {
        val o = c[b]
        val near = c.indices.filter { it != b }.sortedBy { hypot(c[it].x - o.x, c[it].y - o.y) }.take(5)
        for (k in near) scope.launch {
            delay(140)
            val a = pops.getOrPut(k) { Animatable(1f) }
            a.animateTo(0.955f, tween(140))
            a.animateTo(1f, spring(0.5f, 120f))
        }
    }

    /** Both tiles of a swap. The tile now in [b] starts where the finger left it; the other one hops over. */
    fun trade(a: Int, b: Int, start: Offset?, c: List<Offset>) {
        if (calm || a >= c.size || b >= c.size) return
        val A = c[a]; val B = c[b]; val t = start ?: Offset.Zero
        val ob = Animatable(Offset(A.x + t.x - B.x, A.y + t.y - B.y), Offset.VectorConverter)
        val oa = Animatable(Offset(B.x - A.x, B.y - A.y), Offset.VectorConverter)
        off[b] = ob; off[a] = oa; lifted[a] = true; lifted[b] = true
        scope.launch { ob.animateTo(Offset.Zero, spring(0.58f, 187f)) }
        scope.launch { oa.animateTo(Offset.Zero, spring(0.8f, 110f)) }
        scope.launch { delay(750); lifted.remove(a); lifted.remove(b) }
        nudge(b, c)
    }

    LaunchedEffect(m.flight?.n) {
        val fl = m.flight ?: return@LaunchedEffect
        if (box.width > 0) trade(fl.a, fl.b, null, centers(frame()))
    }

    // tiles arrive one after another when a board opens
    LaunchedEffect(key, box.width > 0) {
        if (calm || box.width == 0 || pops.isNotEmpty()) return@LaunchedEffect
        val S = s.b.geo.S; val c = s.b.geo.c
        for (i in c.indices) pops[i] = Animatable(0.5f)
        for (i in c.indices) scope.launch {
            delay((hypot(c[i][0] - S.w / 2, c[i][1] - S.h / 2) * 0.5).toLong())
            pops[i]!!.animateTo(1f, spring(0.7f, 150f))
        }
    }

    // the finish: a wave goes over the board in the style the player chose
    LaunchedEffect(s.done && s.fresh) {
        if (!(s.done && s.fresh) || calm) return@LaunchedEffect
        val pl = m.pl; val S = s.b.geo.S; val c = s.b.geo.c
        val style = if (m.e.finOpen(pl, pl.fin ?: 0)) (pl.fin ?: 0) else 0
        val L = c[min(s.last, c.size - 1)]
        for (i in c.indices) {
            val ms = when (style) {
                1 -> (c[i][0] + c[i][1]) * 0.65
                2 -> (atan2(c[i][1] - S.h / 2, c[i][0] - S.w / 2) + PI) * 200
                3 -> hypot(c[i][0] - S.w / 2, c[i][1] - S.h / 2) * 1.5
                else -> hypot(c[i][0] - L[0], c[i][1] - L[1]) * 1.1
            }
            scope.launch {
                delay((250 + ms).toLong())
                val a = pops.getOrPut(i) { Animatable(1f) }
                a.animateTo(if (style == 3) 0.2f else 0.9f, tween(120))
                a.animateTo(1f, spring(0.45f, 130f))
            }
        }
    }

    fun lantern(i: Int): Float {
        if (s.b.tw != "lantern" || s.done || m.peek) return 1f
        val S = s.b.geo.S
        val at = lamp?.let { Offset(it.x, it.y) } ?: s.b.geo.c[s.b.fix.firstOrNull() ?: 0].let { Offset(it[0].toFloat(), it[1].toFloat()) }
        val R = max(S.w, S.h) * 0.3
        val c = s.b.geo.c[i]
        val d = hypot(c[0] - at.x, c[1] - at.y)
        return max(0.07, min(1.0, 2.1 - d / R * 1.2)).toFloat()
    }

    fun tremble(): Float {
        val t = ((clock / 1_000_000_000.0) % 2.6) / 2.6
        return if (t < 0.38) (2.4 * (1 - t / 0.38) * sin(t * 80)).toFloat() else 0f
    }

    Canvas(
        modifier.fillMaxSize()
            .onSizeChanged { box = it }
            .semantics { contentDescription = "Puzzle board with ${s.b.n} tiles" }
            .pointerInput(key, s.b.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val sz = Size(size.width.toFloat(), size.height.toFloat())
                    val f = BoardFrame(s.b.geo.S, sz, shouldTurn(s.b.geo.S, sz))
                    val polys = s.b.geo.S.t.map { f.poly(it) }
                    val c = centers(f)
                    fun spotAt(p: Offset): Int? { for (i in polys.indices) if (inside(p, polys[i])) return i; return null }
                    if (s.b.tw == "lantern" && !s.done) lamp = f.unpoint(down.position)
                    var h: Held? = null
                    val i0 = spotAt(down.position)
                    if (!(s.done || s.showing || back != null) && i0 != null && !m.e.stuck(s, i0)) {
                        h = Held(i0); held = h; grabbed = true
                        m.sound.note(s.b.labs[s.p[i0]][0], 0.014)
                        tick()
                    }
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (s.b.tw == "lantern" && !s.done) lamp = f.unpoint(ch.position)
                        if (!ch.pressed) {
                            if (h != null) {
                                held = null
                                if (!h.moved) {
                                    if (m.pl.tap == true) {
                                        val a = sel
                                        if (a != null && a != h.i) { sel = null; if (m.swap(a, h.i) != SwapResult.Ignored) { land(); trade(a, h.i, null, c) } }
                                        else sel = if (a == h.i) null else h.i
                                    }
                                } else {
                                    sel = null
                                    val j = h.over
                                    if (j != null) {
                                        if (m.swap(h.i, j) != SwapResult.Ignored) { land(); trade(h.i, j, h.t, c) }
                                    } else {
                                        back = h
                                        val hh = h
                                        scope.launch {
                                            val a = Animatable(hh.t, Offset.VectorConverter)
                                            a.animateTo(Offset.Zero, spring(0.7f, 275f)) { hh.t = value }
                                            back = null
                                        }
                                    }
                                }
                            }
                            break
                        }
                        ch.consume()
                        if (h != null) {
                            val t = ch.position - down.position
                            h.t = t
                            if (hypot(t.x, t.y) > 8f * density) h.moved = true
                            val j = if (h.moved) spotAt(ch.position) else null
                            h.over = if (j != null && j != h.i && !m.e.stuck(s, j)) j else null
                        }
                    }
                }
            },
    ) {
        val f = BoardFrame(s.b.geo.S, size, shouldTurn(s.b.geo.S, size))
        val polys = s.b.geo.S.t.map { f.poly(it) }
        val cs = centers(f)
        val cur = held ?: back
        val showSolved = m.peek || s.showing
        val order = polys.indices.sortedBy { if (lifted[it] == true) 1 else 0 }
        for (i in order) {
            val gone = cur?.moved == true && cur.i == i
            val col = colorOf(if (gone) "#bdbdbd" else s.b.cols[if (showSolved) i else s.p[i]]).copy(alpha = lantern(i))
            val o = off[i]?.value ?: Offset.Zero
            val pop = pops[i]?.value ?: 1f
            translate(o.x, o.y) {
                scale(pop, pop, cs[i]) {
                    if (jiggle == i && !calm) rotate(tremble(), cs[i]) { fillTile(polys[i], col, f.scale) }
                    else {
                        fillTile(polys[i], col, f.scale)
                        if (jiggle == i && calm) drawPath(polyPath(polys[i]), theme.ink, style = Stroke(6f * f.scale, join = StrokeJoin.Round))
                    }
                }
            }
        }
        if (!s.done) {
            val r = (if (s.b.n < 21) 14f else if (s.b.fix.size > 12) 7f else 9f) * f.scale
            for (i in polys.indices) if (m.e.stuck(s, i)) drawCircle((if (s.b.labs[i][0] > 0.45) colorOf("#161616") else Color.White).copy(alpha = lantern(i)), r, cs[i])
        }
        held?.over?.let { o -> drawPath(polyPath(polys[o]), theme.ink, style = Stroke(7f * f.scale, join = StrokeJoin.Round)) }
        val sl = sel
        if (sl != null && held == null && !s.done && !m.peek) drawPath(polyPath(polys[sl]), theme.ink, style = Stroke(7f * f.scale, join = StrokeJoin.Round))
        if (cur != null && !m.peek && !s.done && cur.i < polys.size) {
            val k = if (cur.moved) 1.06f else 1f
            translate(cur.t.x, cur.t.y) {
                scale(k, k, cs[cur.i]) {
                    drawPath(polyPath(polys[cur.i]), colorOf(s.b.cols[s.p[cur.i]]))
                    drawPath(polyPath(polys[cur.i]), theme.ink, style = Stroke(7f * f.scale, join = StrokeJoin.Round))
                }
            }
        }
    }
}
