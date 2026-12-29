import Foundation

/// JavaScript's Math.hypot (V8's scaled, compensated sum), so near-ties go the same way in both games.
func hyp(_ v: [Double]) -> Double {
    var mx = 0.0
    for x in v { mx = max(mx, abs(x)) }
    if mx == 0 { return 0 }
    var sum = 0.0, comp = 0.0
    for x in v {
        let n = abs(x) / mx
        let summand = n * n - comp
        let pre = sum + summand
        comp = (pre - sum) - summand
        sum = pre
    }
    return sqrt(sum) * mx
}
func hyp(_ a: Double, _ b: Double) -> Double { hyp([a, b]) }
func labDist(_ a: Lab, _ b: Lab) -> Double { hyp([a[0] - b[0], a[1] - b[1], a[2] - b[2]]) }

public struct Lay: Equatable {
    public var shape: String
    public var size: Int?
    public init(_ shape: String, _ size: Int? = nil) { self.shape = shape; self.size = size }
}

public struct LevelSpec {
    public var lay: Lay
    public var loose: Int
    public var want: Double
    public var rest: Bool
    public var ch: Int
    public var tw: String?
}

/// Builds every board from its id alone, the same way for every player and on every device.
public final class Engine {
    public let pigments: [Pigment]
    public let shapeKeys: [String]
    public let hat: Hat
    public let wall: Wall
    public let rose: [RoseTile]
    let shapes: [String: [ShapeSize]]
    var plain: [String: ShapeSize] = [:]
    var geos: [String: Geo] = [:]
    var cache: [String: Board] = [:]
    var fittedCache: [String: Board] = [:]
    let pigIndexByName: [String: Int]
    public let eventOf: [Int: Int]
    public let starters: [Int]
    let usable: [Int]
    public private(set) var levels: [LevelSpec] = []
    public private(set) var newShapes: [String: Int] = [:]
    public private(set) var tips: [Int: String] = [:]
    public private(set) var sets: [(name: String, text: String, has: [Int])] = []

    public init() {
        let file = try! JSONDecoder().decode(DataFile.self, from: Data(madderDataJSON.utf8))
        pigments = file.pigments
        shapeKeys = file.shapes.map { $0.k }
        hat = file.hat
        wall = file.wall
        rose = file.rose
        var s: [String: [ShapeSize]] = [:]
        for f in file.shapes { s[f.k] = f.sizes }
        shapes = s
        var idx: [String: Int] = [:]
        for (i, p) in file.pigments.enumerated() { idx[p.n] = i }
        pigIndexByName = idx
        var eo: [Int: Int] = [:]
        for (k, e) in EVENTS.enumerated() { for g in e.gifts { if let i = idx[g] { eo[i] = k } } }
        eventOf = eo
        starters = STARTER_NAMES.map { idx[$0]! }
        usable = file.pigments.indices.filter { !["Lamp black", "Lead white"].contains(file.pigments[$0].n) }
        sets = SET_DEFS.map { ($0.name, $0.text, $0.has.map { idx[$0]! }) }
        buildLevels()
    }

    public func pigIndex(_ name: String) -> Int { pigIndexByName[name] ?? -1 }

    // ---- tile layouts

    func centerOf(_ q: [Double]) -> [Double] {
        var A = 0.0, X = 0.0, Y = 0.0
        var i = 0
        while i < q.count {
            let j = (i + 2) % q.count
            let c = q[i] * q[j + 1] - q[j] * q[i + 1]
            A += c; X += (q[i] + q[j]) * c; Y += (q[i + 1] + q[j + 1]) * c
            i += 2
        }
        return [X / (3 * A), Y / (3 * A)]
    }

    func layout(_ k: String) -> ShapeSize {
        if let p = plain[k] { return p }
        var t: [[Double]] = []
        let w = 1000.0
        var h: Double
        if k.first == "s" {
            let n = Double(Int(k.dropFirst())!), s = 60.0, x = (w - s) / n
            h = min(420, x * 2.1)
            for i in 0..<Int(n) {
                let fi = Double(i)
                t.append([fi * x, 0, (fi + 1) * x, 0, (fi + 1) * x + s, h / 2, (fi + 1) * x, h, fi * x, h, fi * x + s, h / 2])
            }
        } else {
            let u = Array(k.utf8), c = Int(u[1]) - 48, r = Int(u[2]) - 48, x = w / Double(c)
            h = x * Double(r)
            for j in 0..<r { for i in 0..<c {
                let fi = Double(i), fj = Double(j)
                t.append([fi * x, fj * x, (fi + 1) * x, fj * x, (fi + 1) * x, (fj + 1) * x, fi * x, (fj + 1) * x])
            } }
        }
        let S = ShapeSize(w: w, h: h, t: t)
        plain[k] = S
        return S
    }

    public func geo(_ shape: String, _ size: Int? = nil) -> Geo {
        let key = shape + "/" + (size.map(String.init) ?? "-")
        if let g = geos[key] { return g }
        let S = size == nil ? layout(shape) : shapes[shape]![size!]
        let c = S.t.map(centerOf)
        let X = c.map { $0[0] }, Y = c.map { $0[1] }
        let x0 = X.min()!, x1 = X.max()!, y0 = Y.min()!, y1 = Y.max()!
        func at(_ u: Double, _ v: Double) -> Int {
            let x = x0 + u * (x1 - x0), y = y0 + v * (y1 - y0)
            var b = 0
            for i in c.indices where hyp(c[i][0] - x, c[i][1] - y) < hyp(c[b][0] - x, c[b][1] - y) { b = i }
            return b
        }
        var spots: [(Double, Double)] = [(0, 0), (1, 0), (0, 1), (1, 1)]
        if S.t.count > 60 { spots += [(0.5, 0), (0.5, 1), (0, 0.5), (1, 0.5)] }
        var fix: [Int] = []
        for s in spots { let b = at(s.0, s.1); if !fix.contains(b) { fix.append(b) } }
        let uv = c.map { [($0[0] - x0) / (x1 - x0), y1 - y0 < 1 ? 0 : ($0[1] - y0) / (y1 - y0)] }
        let g = Geo(S: S, c: c, uv: uv, fix: fix)
        geos[key] = g
        return g
    }

    public func roomFor(_ shape: String, _ size: Int?) -> Int { let g = geo(shape, size); return g.S.t.count - g.fix.count }

    // ---- the level path

    func buildLevels() {
        var out: [LevelSpec] = []
        for (k, c) in CHAPTERS.enumerated() {
            for i in 0..<PER {
                let rest = i == 5 || i == 10, t = Double(i) / Double(PER - 1)
                var loose = Int(jsRound((Double(c.from) + Double(c.to - c.from) * t) * (rest ? 0.7 : 1)))
                var lay: Lay
                if k == 0 { lay = Lay(STRIPS[i]); loose = STRIP_LOOSE[i] }
                else if k == 1 { lay = Lay(GRIDS[i]) }
                else {
                    let sh = c.shapes!, n = sh.count
                    let shape = (n == 1 || i < 2 || (i % 2 == 1 && n < 5)) ? sh[0] : sh[(n < 5 ? 1 : 0) + (n < 5 ? (i >> 1) % (n - 1) : i % n)]
                    var size = c.size
                    while size < 2 && roomFor(shape, size) < loose { size += 1 }
                    while size > 0 && c.size == 0 && roomFor(shape, size - 1) >= loose { size -= 1 }
                    lay = Lay(shape, size)
                }
                if k == 2 && i > 1 && i % 2 == 0 { lay = Lay(i < 8 ? "g44" : "g54") }
                let tw: String? = k < 2 ? nil : i == 7 ? TWIST_ORDER[(k - 2) % 4] : (i == 12 && k > 5) ? TWIST_ORDER[k % 4] : nil
                if tw == "memory" { loose = min(9, 4 + (k - 2) / 3); lay = k < 6 ? Lay("g44") : Lay(lay.shape, 0) }
                if tw == "mirror" || tw == "single" { loose = min(loose, tw == "mirror" ? 24 : 30) }
                out.append(LevelSpec(lay: lay, loose: max(2, loose), want: c.want * (rest ? 1.25 : 1), rest: rest, ch: k, tw: tw))
            }
        }
        levels = out
        for (k, c) in CHAPTERS.enumerated() where k > 1 {
            let first = c.shapes![0]
            if !CHAPTERS[0..<k].contains(where: { $0.shapes?.contains(first) ?? false }) { newShapes[first] = k * PER + 1 }
        }
        tips = TIP_TEXT
        for (k, n) in newShapes where tips[n] == nil { tips[n] = "A new shape: " + SHAPE_NAMES[k]!.lowercased() + "." }
    }

    // ---- colors for boards

    func blend(_ g: Geo, _ L: [Lab]) -> [Lab] {
        g.uv.map { mix(mix(L[0], L[1], $0[0]), mix(L[2], L[3], $0[0]), $0[1]) }
    }

    public func closest(_ cols: [Lab]) -> Double {
        var m = 9.0
        for i in cols.indices { for j in 0..<i { m = min(m, labDist(cols[i], cols[j])) } }
        return m
    }

    public func dailyShapes(_ day: Int) -> (main: String, quick: String, long: String) {
        if day >= TEN_FROM {
            var r = Rng("ten" + String((day - TEN_FROM) / 10))
            var k = shapeKeys
            r.shuffle(&k)
            let o = (day - TEN_FROM) % 10
            return (k[o], k[(o + 3) % 10], k[(o + 7) % 10])
        }
        var r = Rng("shapes" + String(Int((Double(day) / 5).rounded(.down))))
        var k = Array(shapeKeys[0..<5])
        r.shuffle(&k)
        let o = ((day % 5) + 5) % 5
        return (k[o], k[(o + 2) % 5], k[(o + 3) % 5])
    }

    func pickFour(_ r: inout Rng) -> [Int] {
        var pick: [Int] = []
        while pick.count < 4 {
            let i = usable[r.below(usable.count)]
            if !pick.contains(i) { pick.append(i) }
        }
        return pick
    }

    func labsOf(_ pick: [Int]) -> [Lab] { pick.map { lab(pigments[$0].h) } }
    func vividness(_ labs: [Lab]) -> Double { labs.reduce(0.0) { $0 + hyp($1[1], $1[2]) } / Double(labs.count) }

    /// Orders tiles so that the first few are the easiest to tell apart. With strict, look-alike pairs are left out.
    func spread(_ labs: [Lab], _ free: [Int], _ strict: Bool = false) -> [Int] {
        var out: [Int] = []
        let ths: [Double] = strict ? [0.06, 0.045, 0.034, 0.028] : [0.09, 0.06, 0.045, 0.034, 0.026, 0.018, 0.012, 0]
        for th in ths {
            for i in free where !out.contains(i) {
                let ok = out.allSatisfy { j in let d = labDist(labs[i], labs[j]); return d >= th || (strict && d < SAME * 0.7) }
                if ok { out.append(i) }
            }
        }
        return out
    }

    func inGamut(_ c: Lab) -> Lab {
        var q = c
        var i = 0
        while i < 30 && labDist(lab(hex(q)), q) > 0.01 { q = [q[0], q[1] * 0.93, q[2] * 0.93]; i += 1 }
        return q
    }

    /// Colors for a twisted board, and its loose tiles from easiest to hardest.
    func twisted(_ g: Geo, _ L: [Lab], _ free: [Int], _ tw: String?, _ cap: Int) -> (labs: [Lab], order: [Int]) {
        if tw == "mirror" {
            let labs = g.uv.map { uv -> Lab in let f = abs(2 * uv[0] - 1); return mix(mix(L[0], L[1], f), mix(L[2], L[3], f), uv[1]) }
            return (labs, spread(labs, free, true))
        }
        if tw == "single" {
            let a = L[0][1], b = L[0][2], k = 0.17 / max(0.05, hyp(a, b))
            func c(_ l: Double, _ s: Double) -> Lab { inGamut([l, a * k * s, b * k * s]) }
            let labs = blend(g, [c(0.9, 0.12), c(0.76, 1), c(0.36, 0.1), c(0.44, 0.95)])
            return (labs, spread(labs, free))
        }
        let labs = blend(g, L), order = spread(labs, free)
        if tw != "memory" { return (labs, order) }
        let o = Array(order.prefix(cap)); var out = labs
        let s = max(1, o.count >> 1)
        for (i, x) in o.enumerated() { out[x] = labs[o[(i + s) % o.count]] }
        return (out, o)
    }

    func pack(_ id: String, _ g: Geo, _ o: (labs: [Lab], order: [Int]), title: String, note: String, tip: String, tw: String?, lock: Bool, level: Int? = nil, endless: Int? = nil) -> Board {
        let ord = Set(o.order)
        return Board(id: id, geo: g, labs: o.labs, cols: o.labs.map(hex), order: o.order, fix: o.labs.indices.filter { !ord.contains($0) }, names: nil, n: o.labs.count, title: title, note: note, tip: tip, tw: tw, lock: lock, level: level, endless: endless)
    }

    // ---- boards

    public func board(_ id: String) -> Board {
        if let b = cache[id] { return b }
        let a = id.split(separator: ":", omittingEmptySubsequences: false).map(String.init)
        let b: Board
        switch a[0] {
        case "p": b = levelBoard(id, Int(a[1])!)
        case "n": b = endlessBoard(id, Int(a[1])!)
        case "w": b = weekendBoard(id, a[1], Int(a[2])!)
        default: b = plainBoard(id, a)
        }
        cache[id] = b
        return b
    }

    func plainBoard(_ id: String, _ a: [String]) -> Board {
        let shape: String, size: Int
        var L: [Lab] = [], names: [Int]? = nil
        var title = "", note = ""
        if a[0] == "d" {
            let day = dayNum(a[1])
            shape = {
                let s = dailyShapes(day)
                return a[2] == "main" ? s.main : a[2] == "quick" ? s.quick : s.long
            }()
            size = SIZES[a[2]]!
            let g = geo(shape, size)
            var best = -1.0
            for k in 0..<14 {
                var r = Rng(id + "/" + String(k))
                let pick = pickFour(&r)
                let l = labsOf(pick), cols = blend(g, l)
                let score = min(closest(cols), 0.022) + vividness(cols) * 0.12
                if score > best { best = score; L = l; names = pick }
            }
            title = SHAPE_NAMES[shape]!; note = SHAPE_NOTES[shape]!
        } else if a[0] == "e" {
            let e = EVENTS.first { $0.id == a[1] }!, n = Int(a[3])!, t = Double(n - 1) / 11
            shape = ["seed", "rhomb", "hat", "rose", "cairo"][n % 5]
            size = n < 9 ? (n % 3 == 0 ? 1 : n < 4 ? 0 : 1) : 2
            func sh(_ c: Lab, _ d: Double) -> Lab { [c[0] + d, c[1], c[2]] }
            L = [sh(ramp(e.stops, t - 0.12), -0.08), ramp(e.stops, t + 0.2), ramp(e.stops, t - 0.2), sh(ramp(e.stops, t + 0.1), 0.1)]
            title = (e.id == "night" ? "Night " : "Day ") + String(n); note = e.name
            if n % 3 == 0 {
                let g = geo(shape, size)
                var r = Rng(id)
                var free = g.c.indices.filter { !g.fix.contains($0) }
                r.shuffle(&free)
                let o = twisted(g, e.twist == "single" ? [ramp(e.stops, t)] : L, free, e.twist, 9)
                return pack(id, g, o, title: title, note: note, tip: TWISTS[e.twist]!.tip, tw: e.twist, lock: e.twist == "memory")
            }
        } else {
            shape = a[1]; size = a.count > 3 ? Int(a[3])! : 1
            names = a[2].split(separator: ",").map { Int($0)! }
            L = names!.map { lab(pigments[$0].h) }
            title = "Your board"; note = "Mixed from your own shelf."
        }
        let g = geo(shape, size), labs = blend(g, L)
        return Board(id: id, geo: g, labs: labs, cols: labs.map(hex), order: nil, fix: g.fix, names: names, n: g.S.t.count, title: title, note: note)
    }

    func makeBoard(_ id: String, lay: Lay, loose: Int, want: Double, tw: String?, title: String = "", note: String = "", tip: String = "", lock: Bool = false, level: Int? = nil, endless: Int? = nil) -> Board {
        let g = geo(lay.shape, lay.size), N = g.S.t.count
        var ends: [Int] = []
        for i in (lay.shape.first == "s" && lay.size == nil ? [0, N - 1] : g.fix) where !ends.contains(i) { ends.append(i) }
        if let tw = tw, tw != "lantern" {
            var best = -1e9
            var out: (labs: [Lab], order: [Int])! = nil
            for c in 0..<12 {
                var r = Rng(id + "/t" + String(c))
                let pick = pickFour(&r)
                var free = g.c.indices.filter { !ends.contains($0) }
                r.shuffle(&free)
                var o = twisted(g, labsOf(pick), free, tw, loose)
                o.order = Array(o.order.prefix(loose))
                let vivid = o.labs.reduce(0.0) { $0 + hyp($1[1], $1[2]) } / Double(N)
                let score = Double(o.order.count) / Double(loose) * 3 + (tw == "mirror" ? 0 : min(closest(o.order.map { o.labs[$0] }) / want, 1)) + vivid * 2
                if score > best { best = score; out = o }
            }
            return pack(id, g, out, title: title, note: note, tip: tip, tw: tw, lock: lock || tw == "memory", level: level, endless: endless)
        }
        var best = -1e9
        var out: (labs: [Lab], mv: [Int])! = nil
        for c in 0..<40 {
            var r = Rng(id + "/" + String(c))
            let pick = pickFour(&r)
            let labs = blend(g, labsOf(pick))
            var free = labs.indices.filter { !ends.contains($0) }
            r.shuffle(&free)
            let mv = Array(free.prefix(loose)), near = closest(mv.map { labs[$0] })
            let vivid = vividness(labs)
            let pen = (id == "p:1" && mv.count > 1 && abs(mv[0] - mv[1]) < 2) ? 9.0 : 0
            let score = min(near / want, 1) + vivid * 2 - pen
            if score > best { best = score; out = (labs, mv) }
        }
        let mvs = Set(out.mv)
        return Board(id: id, geo: g, labs: out.labs, cols: out.labs.map(hex), order: nil, fix: out.labs.indices.filter { !mvs.contains($0) }, names: nil, n: N, title: title, note: note, tip: tip, tw: tw, lock: lock, level: level, endless: endless)
    }

    func levelBoard(_ id: String, _ n: Int) -> Board {
        let s = levels[n - 1]
        return makeBoard(id, lay: s.lay, loose: s.loose, want: s.want, tw: s.tw, title: "Level \(n)", note: CHAPTERS[s.ch].name, tip: tips[n] ?? (s.tw.map { TWISTS[$0]!.tip } ?? ""), lock: n <= LOCKS_UNTIL, level: n)
    }

    /// Endless: every board can be made from its number alone. Five steps up, then back to an easier one.
    public func endlessSpec(_ n: Int) -> (lay: Lay, loose: Int, want: Double) {
        var k = shapeKeys
        var r = Rng("order" + String((n - 1) / 10))
        r.shuffle(&k)
        let step = (n - 1) % 5, shape = k[(n - 1) % 10], size = step < 2 ? 1 : 2
        return (Lay(shape, size), min([24, 34, 46, 58, 72][step], roomFor(shape, size)), [0.026, 0.022, 0.02, 0.018, 0.016][step])
    }
    func endlessBoard(_ id: String, _ n: Int) -> Board {
        let s = endlessSpec(n)
        return makeBoard(id, lay: s.lay, loose: s.loose, want: s.want, tw: nil, title: "Endless \(n)", note: "Endless", endless: n)
    }

    // ---- weekends

    public func saturday(_ n: Int) -> Int { n - ((n + 5) % 7) }
    public func weekendTwist(_ sat: Int) -> String { TWIST_ORDER[(((sat - 2) / 7) % 4 + 4) % 4] }
    func weekendBoard(_ id: String, _ key: String, _ n: Int) -> Board {
        let tw = weekendTwist(dayNum(key))
        var k = shapeKeys
        var r0 = Rng("week" + key)
        r0.shuffle(&k)
        let size = (n == 1 || tw == "memory") ? 0 : 1
        let g = geo(k[n], size)
        let loose = tw == "memory" ? [5, 7, 9][n - 1] : g.S.t.count - g.fix.count
        var b = makeBoard(id, lay: Lay(k[n], size), loose: loose, want: 0.03, tw: tw)
        b.lock = tw == "memory"; b.title = "Weekend \(n)"; b.note = "Weekend: " + TWISTS[tw]!.name; b.tip = TWISTS[tw]!.tip
        return b
    }
}
