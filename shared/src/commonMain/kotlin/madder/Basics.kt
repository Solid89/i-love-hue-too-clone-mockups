package madder

import kotlin.math.cbrt
import kotlin.math.hypot
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

// Colors in OKLab, repeatable randomness and plain calendar days. Each piece does exactly what the web version does,
// so a board made here is the same board the web game makes.

typealias Lab = List<Double>

/** JavaScript's Math.round: halves go up. */
internal fun jsRound(x: Double): Double = floor(x + 0.5)

internal fun toLin(c: Double): Double = if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
internal fun toS(v: Double): Double {
    val c = max(0.0, min(1.0, v))
    return if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1 / 2.4) - 0.055
}

fun lab(h: String): Lab {
    fun d(c: Char): Int = if (c <= '9') c - '0' else (c.code or 32) - 'a'.code + 10
    fun byte(i: Int): Double = toLin((d(h[i]) * 16 + d(h[i + 1])) / 255.0)
    val r = byte(1); val g = byte(3); val b = byte(5)
    val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
    val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
    val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
    return listOf(
        0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s,
        1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s,
        0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s,
    )
}

fun hex(L: Lab): String {
    fun cube(x: Double) = x * x * x
    val l = cube(L[0] + 0.3963377774 * L[1] + 0.2158037573 * L[2])
    val m = cube(L[0] - 0.1055613458 * L[1] - 0.0638541728 * L[2])
    val s = cube(L[0] - 0.0894841775 * L[1] - 1.291485548 * L[2])
    val ch = listOf(
        4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
        -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
        -0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s,
    )
    val digits = "0123456789abcdef"
    val out = StringBuilder("#")
    for (c in ch) {
        val v = jsRound(toS(c) * 255).toInt()
        out.append(digits[v shr 4]); out.append(digits[v and 15])
    }
    return out.toString()
}

fun mix(a: Lab, b: Lab, t: Double): Lab = listOf(a[0] * (1 - t) + b[0] * t, a[1] * (1 - t) + b[1] * t, a[2] * (1 - t) + b[2] * t)
fun dist(a: Lab, b: Lab): Double = sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]))
internal fun chroma(c: Lab): Double = hypot(c[1], c[2])

fun ramp(stops: List<String>, t: Double): Lab {
    val x = max(0.0, min(1.0, t)) * (stops.size - 1).toDouble()
    val i = min(stops.size - 2, floor(x).toInt())
    return mix(lab(stops[i]), lab(stops[i + 1]), x - i.toDouble())
}

// ---- repeatable randomness, so everyone gets the same daily board

class Rng(s: String) {
    private var h: UInt

    init {
        var v = 2166136261u
        for (ch in s) { v = v xor ch.code.toUInt(); v *= 16777619u }
        h = v
    }

    fun next(): Double {
        h += 0x6D2B79F5u
        var t = (h xor (h shr 15)) * (1u or h)
        t = (t + ((t xor (t shr 7)) * (61u or t))) xor t
        return (t xor (t shr 14)).toDouble() / 4294967296.0
    }

    /** Floor of next() * n. */
    fun below(n: Int): Int = floor(next() * n).toInt()

    /** The same shuffle the web game does: walk down from the end. */
    fun <T> shuffle(a: MutableList<T>) {
        var i = a.size - 1
        while (i > 0) { val j = below(i + 1); val x = a[i]; a[i] = a[j]; a[j] = x; i-- }
    }
}

// ---- days are plain "YYYY-MM-DD" keys

internal fun pad2(n: Int): String = if (n < 10) "0$n" else "$n"

internal fun daysFromCivil(y0: Int, m: Int, d: Int): Int {
    val y = if (m <= 2) y0 - 1 else y0
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097 + doe - 719468
}

internal fun civilFromDays(z0: Int): Triple<Int, Int, Int> {
    val z = z0 + 719468
    val era = (if (z >= 0) z else z - 146096) / 146097
    val doe = z - era * 146097
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = if (mp < 10) mp + 3 else mp - 9
    return Triple(yoe + era * 400 + (if (m <= 2) 1 else 0), m, d)
}

fun dayNum(key: String): Int {
    val p = key.split("-").map { it.toIntOrNull() ?: 0 }
    return daysFromCivil(p[0], p[1], p[2])
}

fun numKey(n: Int): String { val (y, m, d) = civilFromDays(n); return "$y-${pad2(m)}-${pad2(d)}" }

private val weekdays = listOf("Thursday", "Friday", "Saturday", "Sunday", "Monday", "Tuesday", "Wednesday")
val monthNames = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

/** "Saturday, 26 December" style text (no locale surprises). */
fun dateText(key: String, weekday: Boolean = true, year: Boolean = false): String {
    val n = dayNum(key)
    val (y, m, d) = civilFromDays(n)
    var s = "$d ${monthNames[m - 1]}"
    if (year) s += " $y"
    return if (weekday) "${weekdays[((n % 7) + 7) % 7]}, $s" else s
}
