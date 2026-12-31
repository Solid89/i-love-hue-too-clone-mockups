package com.madder.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import madder.Engine

class BoardFrameTest {
    private val e = Engine()

    @Test fun pointsMapBackToTileCoordinates() {
        for (id in listOf("p:1", "p:100", "d:2026-12-28:main")) {
            val S = e.board(id).geo.S
            for (size in listOf(Size(400f, 700f), Size(900f, 500f))) {
                val f = BoardFrame(S, size, shouldTurn(S, size))
                val c = e.board(id).geo.c[0]
                val back = f.unpoint(f.point(c[0], c[1]))
                assertEquals(c[0].toFloat(), back.x, 0.01f); assertEquals(c[1].toFloat(), back.y, 0.01f)
            }
        }
    }

    @Test fun everyTileCenterIsInsideItsOwnTile() {
        for (id in listOf("p:1", "p:46", "p:200", "n:3")) {
            val b = e.board(id)
            val size = Size(500f, 500f)
            val f = BoardFrame(b.geo.S, size, shouldTurn(b.geo.S, size))
            for ((i, q) in b.geo.S.t.withIndex()) {
                val c = b.geo.c[i]
                assertTrue(inside(f.point(c[0], c[1]), f.poly(q)), "$id tile $i")
            }
        }
    }

    @Test fun aBoardFitsInsideItsBox() {
        val b = e.board("p:30"); val size = Size(360f, 600f)
        val f = BoardFrame(b.geo.S, size, shouldTurn(b.geo.S, size))
        for (q in b.geo.S.t) for (p in f.poly(q)) { assertTrue(p.x >= 0f && p.x <= size.width && p.y >= 0f && p.y <= size.height) }
    }

    @Test fun pointInPolygon() {
        val sq = listOf(Offset(0f, 0f), Offset(10f, 0f), Offset(10f, 10f), Offset(0f, 10f))
        assertTrue(inside(Offset(5f, 5f), sq)); assertFalse(inside(Offset(11f, 5f), sq))
    }

    @Test fun themeFollowsBackground() {
        assertTrue(MadTheme.from("#0d0d0d").dark); assertFalse(MadTheme.from("#ffffff").dark)
        assertEquals(colorOf("#c9c9c9"), MadTheme.from("#c9c9c9").bg)
    }
}
