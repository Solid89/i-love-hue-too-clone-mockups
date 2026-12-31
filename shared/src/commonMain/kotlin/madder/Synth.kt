package madder

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Sound made from numbers. It follows the web game's notes and its slow generated music, and returns plain samples
 *  so the same code can be checked on any machine and played with AudioTrack on Android or AVAudioEngine on iPhone. */
object Synth {
    const val rate = 44100.0
    /** Steps from G (196 Hz) that every tile note comes from, lower for darker colors. */
    val scale = listOf(0, 2, 4, 7, 9, 12, 14, 16, 19, 21, 24)
    fun frequency(step: Int): Double = 196 * 2.0.pow(step.toDouble() / 12)

    /** The scale step for a color: lighter colors sound higher. */
    fun step(forLightness: Double): Int = scale[max(0, min(10, jsRound((forLightness - 0.25) * 14).toInt()))]

    /** One soft note: three overtones, a short fade in, then a long fade out. Mirrors the web game's `tone`. */
    internal fun addTone(out: FloatArray, step: Int, at: Double, volume: Double, length: Double) {
        val f = frequency(step)
        for ((k, g) in listOf(1.0 to 1.0, 2.0 to 0.22, 3.0 to 0.06)) {
            val v0 = volume * g; val t1 = 0.045; val t2 = length / k.pow(0.5)
            val start = (at * rate).toInt(); val end = min(out.size, start + ((length + 0.05) * rate).toInt())
            if (start >= end) continue
            val w = 2 * PI * f * k / rate
            for (i in start until end) {
                val t = (i - start).toDouble() / rate
                val env = if (t < t1) v0 * t / t1 else if (t < t2) v0 * (0.0001 / v0).pow((t - t1) / (t2 - t1)) else 0.0
                out[i] += (sin(w * (i - start).toDouble()) * env).toFloat()
            }
        }
    }

    /** The note for one tile. With [right], a fifth above follows it: the sound of a tile that landed well. */
    fun tile(step: Int, volume: Double = 0.026, right: Boolean = false): FloatArray {
        val out = FloatArray((rate * (if (right) 1.3 else 0.9)).toInt())
        addTone(out, step, 0.0, volume, 0.8)
        if (right) addTone(out, step + 7, 0.14, volume * 0.7, 1.0)
        return out
    }

    /** The win sound: a climb through the board's own lightness, with three high notes more for a star. */
    fun fanfare(lightness: List<Double>, star: Boolean): FloatArray {
        val n = 7; val count = lightness.size
        val order = lightness.withIndex().sortedBy { it.value }.map { it.index }
        val out = FloatArray((rate * 3.6).toInt())
        var last = -1
        for (k in 0 until n) {
            val idx = order[kotlin.math.floor(k.toDouble() / (n - 1) * (count - 1)).toInt()]
            val s0 = max(0, scale.indexOf(step(lightness[idx])))
            val s = min(10, max(s0, last + 1))
            last = s
            addTone(out, scale[s], 0.2 + k * 0.15, 0.036, 1.7)
        }
        if (star) for ((s, t) in listOf(28 to 1.4, 31 to 1.55, 36 to 1.7)) addTone(out, s, t, 0.018, 1.8)
        return out
    }

    // ---- music: slow chords and stray bells, made up as it plays, in the same key as the tile notes

    /** Steps from G. */
    val chords = listOf(listOf(-24, -5, 2, 4, 11), listOf(-27, -3, 4, 7, 14), listOf(-19, -7, 0, 4, 11), listOf(-17, -5, 2, 9, 14), listOf(-24, -1, 7, 9, 14), listOf(-19, -3, 4, 7, 16))
    val next = listOf(listOf(1, 2, 5), listOf(2, 3, 5), listOf(0, 3, 4), listOf(0, 1, 4), listOf(1, 2, 5), listOf(0, 3, 4))
    /** Off, Soft, Fuller. */
    val musicLevels = floatArrayOf(0f, 0.11f, 0.24f)

    internal fun triangle(x: Double): Double {
        var s = 0.0
        for (k in 0 until 4) s += (if (k % 2 == 0) 1 else -1) * sin((2 * k + 1) * x) / ((2 * k + 1) * (2 * k + 1)).toDouble()
        return s * 8 / (PI * PI)
    }

    /** One held note with a slow rise, a hold and a long fall (the web's `hum`). */
    internal fun addHum(out: FloatArray, step: Int, at: Double, volume: Double, rise: Double, hold: Double, fall: Double, soft: Boolean) {
        val f = frequency(step)
        val start = (at * rate).toInt(); val end = min(out.size, start + ((rise + hold + fall * 1.8) * rate).toInt())
        if (start >= end) return
        for (cents in if (soft) listOf(0.0) else listOf(-5.0, 5.0)) {
            val w = 2 * PI * f * 2.0.pow(cents / 1200) / rate
            for (i in start until end) {
                val t = (i - start).toDouble() / rate
                val env = if (t < rise) volume * t / rise else if (t < rise + hold) volume else volume * exp(-(t - rise - hold) / (fall / 4))
                val x = w * (i - start).toDouble()
                out[i] += ((if (soft) sin(x) else triangle(x)) * env).toFloat()
            }
        }
    }

    class Phrase(val samples: FloatArray, val beat: Double)

    /** One chord with a few bells, as seconds of dry sound (including its long tail) and how long until the next chord begins. */
    fun phrase(chord: Int, r: Rng): Phrase {
        val len = 9 + r.next() * 4
        val out = FloatArray((rate * (len + 13)).toInt())
        for ((i, s) in chords[chord].withIndex()) addHum(out, s, i * 0.35, if (i == 0) 0.05 else 0.028, 3.6, len - 4.2, 6.0, i == 0)
        val bells = kotlin.math.floor(r.next() * 4).toInt()
        repeat(bells) {
            val t = 2.5 + r.next() * (len - 3)
            val s = listOf(12, 14, 16, 19, 21, 24)[kotlin.math.floor(r.next() * 6).toInt()]
            addHum(out, s, t, 0.022, 0.06, 0.0, 3.4, true)
            if (r.next() < 0.35) addHum(out, s + (if (s % 12 == 4) 3 else -5), t + 0.7, 0.013, 0.08, 0.0, 3.2, true)
        }
        return Phrase(out, len)
    }

    class Ears(val left: FloatArray, val right: FloatArray)

    /** Soft room echo: a few feedback delays with the highs rounded off, different on each ear. */
    class Room {
        private val delays = listOf(listOf(1687, 1601, 2053, 2251), listOf(1759, 1663, 2111, 2347))
        private val allpass = listOf(listOf(556, 441), listOf(579, 463))
        private val lines = delays.map { d -> d.map { FloatArray(it) } }
        private val pos = delays.map { d -> IntArray(d.size) }
        private val damp = delays.map { d -> FloatArray(d.size) }
        private val ap = allpass.map { d -> d.map { FloatArray(it) } }
        private val apPos = allpass.map { d -> IntArray(d.size) }

        /** Adds the echo of [dry] to it and returns the two ears. The echo keeps ringing across calls. */
        fun process(dry: FloatArray, wet: Float = 0.8f): Ears {
            val ch = Array(2) { FloatArray(dry.size) }
            val fb = 0.86f; val lp = 0.35f
            for (c in 0 until 2) {
                for (i in dry.indices) {
                    var s = 0f
                    for (l in 0 until 4) {
                        val p = pos[c][l]; val y = lines[c][l][p]
                        damp[c][l] += (y - damp[c][l]) * lp
                        lines[c][l][p] = dry[i] * 0.25f + damp[c][l] * fb
                        pos[c][l] = (p + 1) % lines[c][l].size
                        s += y
                    }
                    s *= 0.5f
                    for (a in 0 until 2) {
                        val p = apPos[c][a]; val d = ap[c][a][p]
                        val y = -s * 0.5f + d
                        ap[c][a][p] = s + d * 0.5f
                        apPos[c][a] = (p + 1) % ap[c][a].size
                        s = y
                    }
                    ch[c][i] = dry[i] + s * wet
                }
            }
            return Ears(ch[0], ch[1])
        }
    }

    /** The music, one chord at a time. Each call returns the next stretch of sound, ready to queue after the last. */
    class Music(seed: String) {
        private val rng = Rng(seed)
        private var chord = 0
        private var tail = FloatArray(0)
        private val room = Room()
        private var soften = 0f

        fun nextChunk(): Ears {
            val ph = phrase(chord, rng)
            val q = next[chord]
            chord = q[kotlin.math.floor(rng.next() * q.size).toInt()]
            val mixed = ph.samples
            for (i in 0 until min(tail.size, mixed.size)) mixed[i] += tail[i]
            val n = (ph.beat * rate).toInt()
            tail = mixed.copyOfRange(n, mixed.size)
            val soft = mixed.copyOfRange(0, n)
            var y = soften
            for (i in soft.indices) { y += (soft[i] - y) * 0.45f; soft[i] = y }
            soften = y
            return room.process(soft)
        }
    }
}
