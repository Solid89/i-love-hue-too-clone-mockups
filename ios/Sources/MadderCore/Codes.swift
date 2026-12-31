import Foundation

// Moving to another phone: a text code. Loading one adds to what is there and never removes anything.
// The format is the web game's, so a code from either game opens in the other.

private let dayRe = try! NSRegularExpression(pattern: "^\\d{4}-\\d\\d-\\d\\d$")
private let idRe = try! NSRegularExpression(pattern: "^(d:\\d{4}-\\d\\d-\\d\\d:(quick|main|long)|e:(green|noon|harvest|night):\\d{4}:([1-9]|1[0-2])|x:(hat|rhomb|seed|cairo|rose|brick|scale|floret|spiral|glass):\\d+,\\d+,\\d+,\\d+(:[02])?|w:\\d{4}-\\d\\d-\\d\\d:[123]|p:([1-9]|[1-9]\\d|[12]\\d\\d|300)|n:[1-9]\\d{0,4})$")
private func matches(_ re: NSRegularExpression, _ s: String) -> Bool { re.firstMatch(in: s, range: NSRange(s.startIndex..., in: s)) != nil }

/// Loose JSON, so a code is read as strictly as the web game reads it.
enum J: Decodable {
    case null, bool(Bool), num(Double), str(String), arr([J]), obj([String: J])
    init(from d: Decoder) throws {
        let c = try d.singleValueContainer()
        if c.decodeNil() { self = .null }
        else if let b = try? c.decode(Bool.self) { self = .bool(b) }
        else if let n = try? c.decode(Double.self) { self = .num(n) }
        else if let s = try? c.decode(String.self) { self = .str(s) }
        else if let a = try? c.decode([J].self) { self = .arr(a) }
        else { self = .obj(try c.decode([String: J].self)) }
    }
    subscript(_ k: String) -> J? { if case .obj(let o) = self { return o[k] }; return nil }
    var object: [String: J]? { if case .obj(let o) = self { return o }; return nil }
    var array: [J]? { if case .arr(let a) = self { return a }; return nil }
    var string: String? { if case .str(let s) = self { return s }; return nil }
    /// JavaScript's Number.isInteger.
    var whole: Int? { if case .num(let d) = self, d == d.rounded(), abs(d) < 9e15 { return Int(d) }; return nil }
    /// JavaScript truthiness for the values a save holds.
    var truthy: Bool {
        switch self { case .null: return false; case .bool(let b): return b; case .num(let d): return d != 0 && d == d; case .str(let s): return !s.isEmpty; default: return true }
    }
    /// JavaScript's `x|0`.
    var int32: Int {
        switch self {
        case .num(let d): return d.isFinite ? Int(Int32(truncatingIfNeeded: Int64(max(-9e18, min(9e18, d)).rounded(.towardZero)))) : 0
        case .bool(let b): return b ? 1 : 0
        default: return 0
        }
    }
}

extension Engine {
    public func packCode(_ pl: Player) -> String {
        struct Out: Codable {
            var name: String, since: String, pv: Int
            var had: [String: Int]?
            var endless: Int, jar: Int
            var star: [String: Int]
            var open: Bool
            var found: [String: String]
            var done: [String: Int]
            var prog: [String: Progress]
        }
        let o = Out(name: pl.name, since: pl.since, pv: pl.pv, had: pl.had, endless: pl.endless, jar: pl.jar, star: pl.star, open: pl.open == true, found: pl.found, done: pl.done, prog: pl.prog)
        let enc = JSONEncoder()
        enc.outputFormatting = [.sortedKeys, .withoutEscapingSlashes]
        return "MADDER1." + (try! enc.encode(o)).base64EncodedString()
    }

    /// Reads a code into a partial player (name and mix left empty), keeping only what passes every check.
    public func readCode(_ text: String) throws -> Player {
        let t = text.filter { !$0.isWhitespace }
        guard t.hasPrefix("MADDER1.") else { throw CodeError.notACode }
        var b64 = String(t.dropFirst(8))
        while b64.count % 4 != 0 { b64 += "=" }
        guard let data = Data(base64Encoded: b64), let o = try? JSONDecoder().decode(J.self, from: data), o.object != nil else { throw CodeError.notACode }
        let done = o["done"]?.object ?? [:]
        var r = Player(name: "", since: "", found: [:], mix: MixSetup(shape: "seed", size: 0, cs: []))
        r.pv = o["pv"]?.whole == 2 ? 2 : 1
        r.had = [:]
        if let e = o["endless"]?.whole, e > 0, e < 100_000 { r.endless = e }
        if let s = o["since"]?.string, matches(dayRe, s) { r.since = s }
        if let op = o["open"] { if case .bool(let b) = op { r.open = b } else { r.open = false } } else { r.open = !done.isEmpty }
        if let j = o["jar"]?.whole, j > 0, j < JAR { r.jar = j }
        func ok(_ id: String) -> Bool {
            guard matches(idRe, id) else { return false }
            let a = id.split(separator: ":").map(String.init)
            if a[0] == "w" && ((dayNum(a[1]) % 7) + 7) % 7 != 2 { return false }
            if a[0] == "x" && !a[2].split(separator: ",").allSatisfy({ Int($0)! < pigments.count }) { return false }
            return true
        }
        for (k, v) in (o["found"]?.object ?? [:]) {
            if let i = Int(k), String(i) == k, i < pigments.count, let s = v.string, s == "" || matches(dayRe, s) { r.found[k] = s }
        }
        for (k, v) in done where ok(k) { if let n = v.whole { r.done[k] = n } }
        for (k, v) in (o["star"]?.object ?? [:]) where ok(k) && v.truthy { r.star[k] = 1 }
        if let h = o["had"]?.object { for k in OLD_OPENS.keys where h[k]?.truthy == true { r.had![k] = 1 } }
        for (k, v) in (o["prog"]?.object ?? [:]) {
            if r.pv != 2 && k.hasPrefix("p:") { continue }
            guard ok(k), let pa = v["p"]?.array else { continue }
            let b = board(k)
            let p = pa.compactMap { $0.whole }
            guard p.count == pa.count, p.count == b.n, Set(p).count == b.n, p.allSatisfy({ $0 >= 0 && $0 < b.n }), b.fix.allSatisfy({ p[$0] == $0 }) else { continue }
            var q = Progress(p: p, m: v["m"]?.int32 ?? 0, d: v["d"]?.int32 ?? 0, u: min(3, max(0, v["u"]?.int32 ?? 0)), k: v["k"]?.truthy == true ? 1 : 0, l: nil)
            if let l = v["l"]?.whole, l > 1 { q.l = l }
            if q.l == nil || fits(fitted(k, q.l!), q.p) { r.prog[k] = q }
        }
        upgrade(&r)
        return r
    }

    /// Adds what a code holds to this player. Returns how many new pigments it brought.
    @discardableResult
    public func mergeInto(_ pl: inout Player, _ o: Player) -> Int {
        for (k, v) in o.star { pl.star[k] = v }
        pl.jar = max(pl.jar, o.jar)
        if o.open == true { pl.open = true }
        if let h = o.had { var m = pl.had ?? [:]; for (k, v) in h { m[k] = v }; pl.had = m }
        pl.endless = max(pl.endless, o.endless)
        if let s = o.seen { var u = pl.seen ?? [:]; for (k, v) in s where v { u[k] = true }; pl.seen = u }
        if let r = o.run {
            if let l = pl.run {
                let newer = r.last > l.last || (r.last == l.last && r.n > l.n) ? r : l
                pl.run = Streak(last: newer.last, n: newer.n, best: max(l.best, r.best))
            } else { pl.run = r }
        }
        let n0 = pl.found.count
        for (k, v) in o.found where pl.found[k] == nil || (!v.isEmpty && v < pl.found[k]!) { pl.found[k] = v }
        for (k, v) in o.done where pl.done[k] == nil || v < pl.done[k]! { pl.done[k] = v }
        for (k, v) in o.prog where pl.done[k] == nil && (pl.prog[k] == nil || pl.prog[k]!.m < v.m) { pl.prog[k] = v }
        for k in pl.done.keys where o.done[k] != nil { pl.prog[k] = nil }
        for k in pl.prog.keys where k.hasPrefix("n:") && Int(k.dropFirst(2))! <= pl.endless { pl.prog[k] = nil }
        if !o.since.isEmpty && o.since < pl.since { pl.since = o.since }
        return pl.found.count - n0
    }
}
