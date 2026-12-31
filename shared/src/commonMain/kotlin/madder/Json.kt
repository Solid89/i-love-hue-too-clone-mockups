package madder

// A small JSON reader and writer. It keeps the shared engine free of outside libraries, and it reads and writes
// numbers the way the web game does (whole numbers stay whole).

sealed class J {
    object Null : J()
    data class Bool(val v: Boolean) : J()
    data class Num(val v: Double) : J()
    data class Str(val v: String) : J()
    data class Arr(val v: List<J>) : J()
    data class Obj(val v: Map<String, J>) : J()

    val str: String? get() = (this as? Str)?.v
    val num: Double? get() = (this as? Num)?.v
    val int: Int? get() = (this as? Num)?.v?.toInt()
    val bool: Boolean? get() = (this as? Bool)?.v
    val arr: List<J>? get() = (this as? Arr)?.v
    val obj: Map<String, J>? get() = (this as? Obj)?.v
    operator fun get(k: String): J? = obj?.get(k)
}

class JsonError(msg: String) : Exception(msg)

fun parseJson(text: String): J {
    var i = 0
    fun ws() { while (i < text.length && text[i].isWhitespace()) i++ }
    fun fail(m: String): Nothing = throw JsonError("$m at $i")
    fun str(): String {
        if (text[i] != '"') fail("string expected")
        i++
        val b = StringBuilder()
        while (i < text.length && text[i] != '"') {
            val c = text[i]
            if (c == '\\') {
                i++
                when (val e = text[i]) {
                    'n' -> b.append('\n'); 't' -> b.append('\t'); 'r' -> b.append('\r'); 'b' -> b.append('\b'); 'f' -> b.append('\u000c')
                    'u' -> { b.append(text.substring(i + 1, i + 5).toInt(16).toChar()); i += 4 }
                    else -> b.append(e)
                }
            } else b.append(c)
            i++
        }
        if (i >= text.length) fail("unterminated string")
        i++
        return b.toString()
    }
    fun value(): J {
        ws()
        if (i >= text.length) fail("unexpected end")
        return when (val c = text[i]) {
            '{' -> {
                i++; val m = LinkedHashMap<String, J>(); ws()
                if (text[i] == '}') { i++; return J.Obj(m) }
                while (true) { ws(); val k = str(); ws(); if (text[i] != ':') fail("colon expected"); i++; m[k] = value(); ws(); if (text[i] == ',') { i++; continue }; if (text[i] == '}') { i++; break }; fail("bad object") }
                J.Obj(m)
            }
            '[' -> {
                i++; val l = ArrayList<J>(); ws()
                if (text[i] == ']') { i++; return J.Arr(l) }
                while (true) { l.add(value()); ws(); if (text[i] == ',') { i++; continue }; if (text[i] == ']') { i++; break }; fail("bad array") }
                J.Arr(l)
            }
            '"' -> J.Str(str())
            't' -> { i += 4; J.Bool(true) }
            'f' -> { i += 5; J.Bool(false) }
            'n' -> { i += 4; J.Null }
            else -> {
                if (c != '-' && !c.isDigit()) fail("unexpected '$c'")
                val s = i; i++
                while (i < text.length && (text[i].isDigit() || text[i] in ".eE+-")) i++
                J.Num(text.substring(s, i).toDouble())
            }
        }
    }
    val v = value(); ws()
    if (i != text.length) fail("extra text")
    return v
}

fun J.write(sorted: Boolean = false): String {
    val b = StringBuilder()
    fun num(d: Double) { if (d == kotlin.math.floor(d) && kotlin.math.abs(d) < 1e15) b.append(d.toLong()) else b.append(d) }
    fun s(x: String) {
        b.append('"')
        for (c in x) when (c) { '"' -> b.append("\\\""); '\\' -> b.append("\\\\"); '\n' -> b.append("\\n"); '\r' -> b.append("\\r"); '\t' -> b.append("\\t"); else -> if (c < ' ') b.append("\\u" + c.code.toString(16).padStart(4, '0')) else b.append(c) }
        b.append('"')
    }
    fun go(j: J) {
        when (j) {
            J.Null -> b.append("null")
            is J.Bool -> b.append(j.v)
            is J.Num -> num(j.v)
            is J.Str -> s(j.v)
            is J.Arr -> { b.append('['); j.v.forEachIndexed { k, x -> if (k > 0) b.append(','); go(x) }; b.append(']') }
            is J.Obj -> { b.append('{'); var f = true; for ((k, x) in (if (sorted) j.v.toSortedMap() else j.v)) { if (!f) b.append(','); f = false; s(k); b.append(':'); go(x) }; b.append('}') }
        }
    }
    go(this)
    return b.toString()
}
