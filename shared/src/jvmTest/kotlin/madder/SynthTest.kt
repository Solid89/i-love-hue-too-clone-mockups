package madder

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class SynthTest {
    private fun peak(a: FloatArray) = a.maxOf { abs(it) }

    @Test fun tileNotesAreSoftAndEndQuietly() {
        for (step in Synth.scale) for (right in listOf(false, true)) {
            val s = Synth.tile(step, right = right)
            assertTrue(s.all { it.isFinite() })
            assertTrue(peak(s) > 0.01f && peak(s) < 0.06f)
            assertTrue(abs(s[0]) < 1e-6f); assertTrue(abs(s.last()) < 1e-4f)
            assertTrue((1 until s.size).maxOf { abs(s[it] - s[it - 1]) } < 0.01f)
        }
    }

    @Test fun lighterColorsSoundHigher() {
        assertTrue(Synth.step(0.2) < Synth.step(0.9)); assertTrue(Synth.step(0.0) == 0 && Synth.step(1.0) == 24)
    }

    @Test fun fanfareGetsStarNotes() {
        val l = (0 until 40).map { it / 39.0 * 0.8 + 0.1 }
        val plain = Synth.fanfare(l, false); val starred = Synth.fanfare(l, true)
        assertTrue(peak(starred) < 0.25f && peak(plain) > 0.02f)
        fun late(a: FloatArray) = (1.4 * Synth.rate).toInt().let { from -> (from until a.size).sumOf { abs(a[it]).toDouble() } }
        assertTrue(late(starred) > late(plain))
    }

    @Test fun musicIsContinuousQuietAndNeverSilent() {
        val m = Synth.Music("test")
        val all = ArrayList<Float>(); val bounds = ArrayList<Int>()
        var seconds = 0.0
        while (seconds < 40) { val c = m.nextChunk(); for (x in c.left) all.add(x); bounds.add(all.size); seconds += c.left.size / Synth.rate; assertTrue(c.left.size == c.right.size) }
        assertTrue(all.all { it.isFinite() }); assertTrue(all.maxOf { abs(it) } < 0.6f); assertTrue(all.maxOf { abs(it) } > 0.05f)
        val sec = Synth.rate.toInt()
        for (s in 3 until seconds.toInt() - 1) assertTrue(all.subList(s * sec, (s + 1) * sec).maxOf { abs(it) } > 0.004f, "silent at ${s}s")
        val jumps = (1 until all.size).map { abs(all[it] - all[it - 1]) }
        for (b in bounds.dropLast(1)) {
            val around = (jumps.subList(b - 3000, b - 2) + jumps.subList(b + 2, b + 3000)).max()
            assertTrue(jumps[b - 1] <= around * 1.25f, "click where chunks meet at ${b / Synth.rate}s")
        }
    }
}
