import Foundation

public struct EventState {
    public var live: Bool
    public var e: EventDef
    public var year: Int
    public var start: Int
    public var open: Int
    public var ends: String
    public var last: String
}
public struct WeekendState { public var live: Bool; public var sat: String; public var sun: String; public var tw: String }

public enum CodeError: Error { case notACode }

extension Engine {
    // ---- what a player has opened

    public func newPlayer(name: String, today: String) -> Player {
        var f: [String: String] = [:]
        for i in starters { f[String(i)] = "" }
        let order = [1, 3, 0, 2].map { starters[$0] }
        return Player(name: name, since: today, found: f, mix: MixSetup(shape: "seed", size: 0, cs: order))
    }

    public func pathDone(_ pl: Player) -> Int {
        var n = 0
        while n < LAST && pl.done["p:\(n + 1)"] != nil { n += 1 }
        return n
    }
    public func isOpen(_ pl: Player, _ k: String) -> Bool {
        pl.open == true || (pl.had?[k] != nil) || OPENS[k] == nil || pathDone(pl) >= OPENS[k]!
    }
    public func tabOpen(_ pl: Player, _ t: String) -> Bool { isOpen(pl, t == "today" ? "quick" : t) }
    public func shapeOpen(_ pl: Player, _ s: String) -> Bool {
        PLAIN_FIVE.contains(s) || pl.open == true || pathDone(pl) >= (newShapes[s] ?? Int.max)
    }
    public func endlessOpen(_ pl: Player) -> Bool { pl.open == true || pathDone(pl) >= LAST }
    public func heroSize(_ pl: Player) -> String { isOpen(pl, "main") ? "main" : "quick" }

    /// Version 2 stretched the path from 60 levels to 300. Players keep what the shorter path had opened for them.
    public func upgrade(_ pl: inout Player) {
        if pl.pv == 2 { return }
        let n = pathDone(pl)
        var had = pl.had ?? [:]
        for (k, v) in OLD_OPENS where n >= v { had[k] = 1 }
        pl.had = had
        for id in pl.prog.keys where id.hasPrefix("p:") { pl.prog[id] = nil }
        pl.pv = 2
    }

    // ---- boards matched to the player

    /// The biggest loose-tile count over the player's last seven path levels, twists left out.
    public func skill(_ pl: Player) -> Double {
        let n = pathDone(pl)
        if pl.full == true || n >= LAST { return 1e9 }
        let slice = levels[max(0, n - 6)...min(n, levels.count - 1)]
        return Double(slice.filter { $0.tw == nil }.map { $0.loose }.max() ?? 2)
    }
    public func room(_ b: Board) -> Int { b.n - b.fix.count }

    public func looseFor(_ pl: Player, _ id: String) -> Int {
        let a = id.split(separator: ":").map(String.init), b = board(id)
        let k: Double
        switch a[0] {
        case "d": k = REACH[a[2]]!
        case "e": k = 0.8 + Double(Int(a[3])! - 1) / 11 * 0.7
        case "w": k = [0.8, 1, 1.25][Int(a[2])! - 1]
        case "x": k = 1.2
        default: k = 0
        }
        if k == 0 { return room(b) }
        let want = jsRound(skill(pl) * k * (b.tw == "memory" ? 0.4 : 1))
        return Int(min(Double(room(b)), max(4, want)))
    }

    public func fitted(_ id: String, _ loose: Int) -> Board {
        var b = board(id)
        if !(loose < room(b)) { return b }
        let key = id + "/" + String(loose)
        if let c = fittedCache[key] { return c }
        if b.order == nil {
            var r = Rng("order" + id)
            let fx = Set(b.fix)
            var f = b.labs.indices.filter { !fx.contains($0) }
            r.shuffle(&f)
            b.order = spread(b.labs, f)
            cache[id] = b
        }
        let mv = Set(b.order!.prefix(loose))
        b.fix = b.labs.indices.filter { !mv.contains($0) }
        fittedCache[key] = b
        return b
    }

    /// The board as this player sees it. One already begun keeps the size it began with.
    public func myBoard(_ pl: Player, _ id: String) -> Board {
        if let q = pl.prog[id] { return fitted(id, q.l ?? Int.max) }
        return fitted(id, looseFor(pl, id))
    }

    /// Every shuffle can be sorted in one move fewer than its loose tiles. The target leaves some slack.
    public func target(_ b: Board) -> Int { let n = room(b) - 1; return n + Int((Double(n) * 0.4).rounded(.up)) }
    public func fits(_ b: Board, _ p: [Int]) -> Bool { p.count == b.n && b.fix.allSatisfy { p[$0] == $0 } }
    public func inPlace(_ b: Board, _ p: [Int], _ i: Int) -> Bool { p[i] == i || labDist(b.labs[p[i]], b.labs[i]) < SAME }
    public func solved(_ b: Board, _ p: [Int]) -> Bool { p.indices.allSatisfy { inPlace(b, p, $0) } }

    /// The swap that puts one more tile right: (from, to). Prefers a misplaced twin over breaking a finished spot.
    public func helpMove(_ b: Board, _ p: [Int]) -> (Int, Int)? {
        guard let i = p.indices.first(where: { !inPlace(b, p, $0) }) else { return nil }
        let k = p.indices.first { j in j != i && !inPlace(b, p, j) && labDist(b.labs[p[j]], b.labs[i]) < SAME }
        return (k ?? p.firstIndex(of: i)!, i)
    }

    public func shuffled<G: RandomNumberGenerator>(_ b: Board, using g: inout G) -> [Int] {
        let fx = Set(b.fix)
        let f = (0..<b.n).filter { !fx.contains($0) }
        var p: [Int]
        repeat {
            var s = f
            var i = s.count - 1
            while i > 0 { let j = Int.random(in: 0...i, using: &g); s.swapAt(i, j); i -= 1 }
            p = Array(0..<b.n)
            for (i, x) in s.enumerated() { p[x] = s[(i + 1) % s.count] }
        } while solved(b, p) && f.contains(where: { labDist(b.labs[$0], b.labs[f[0]]) >= SAME })
        return p
    }
    public func shuffled(_ b: Board) -> [Int] { var g = SystemRandomNumberGenerator(); return shuffled(b, using: &g) }

    // ---- events and weekends

    public func eventState(_ today: String) -> EventState {
        let n = dayNum(today), y = Int(today.prefix(4))!
        var next: EventState? = nil
        for yy in [y - 1, y, y + 1] { for e in EVENTS {
            let s = dayNum("\(yy)-\(pad2(e.m))-\(pad2(e.d))")
            let st = EventState(live: n >= s && n < s + EVENT_DAYS, e: e, year: yy, start: s, open: n >= s ? min(12, n - s + 1) : 0, ends: numKey(s + EVENT_DAYS - 1), last: numKey(s + 11))
            if st.live { return st }
            if s > n && (next == nil || s < next!.start) { var q = st; q.open = 0; next = q }
        } }
        return next!
    }
    public func eventId(_ ev: EventState, _ n: Int) -> String { "e:\(ev.e.id):\(ev.year):\(n)" }
    public func eventCount(_ pl: Player, _ e: EventDef, _ year: String) -> Int {
        (1...12).filter { (pl.done["e:\(e.id):\(year):\($0)"] ?? 0) > 0 }.count
    }

    public func weekendState(_ today: String) -> WeekendState {
        let n = dayNum(today), s = saturday(n), live = n - s < 2, sat = live ? s : s + 7
        return WeekendState(live: live, sat: numKey(sat), sun: numKey(sat + 1), tw: weekendTwist(sat))
    }
    public func weekendId(_ w: WeekendState, _ n: Int) -> String { "w:\(w.sat):\(n)" }
    public func weekendCount(_ pl: Player, _ w: WeekendState) -> Int { (1...3).filter { pl.done[weekendId(w, $0)] != nil }.count }
    public func weekendsDone(_ pl: Player) -> Int {
        var c: [String: Int] = [:]
        for id in pl.done.keys where id.hasPrefix("w") { c[String(id.split(separator: ":")[1]), default: 0] += 1 }
        return c.values.filter { $0 == 3 }.count
    }

    // ---- pigments and gifts

    public func hidden(_ pl: Player) -> [Int] { pigments.indices.filter { pl.found[String($0)] == nil && eventOf[$0] == nil } }
    public func dailyGift(_ pl: Player, _ seed: String) -> Int {
        let h = hidden(pl)
        var r = Rng("gift" + seed)
        return h.isEmpty ? -1 : h[Int((r.next() * Double(h.count)).rounded(.down))]
    }
    /// The path's pigments are held back for it, so the last one is found at level 300. Everything else fills the jar.
    public func stopsLeft(_ pl: Player) -> Int { PATH_GIFT_STOPS.filter { pl.done["p:\($0)"] == nil }.count }
    public func spare(_ pl: Player) -> Int { hidden(pl).count - stopsLeft(pl) }
    /// With fewer pigments left than gift levels, the gifts are spread out evenly.
    public func giftDue(_ left: Int, _ stops: Int) -> Bool {
        if left < 1 || stops < 1 { return false }
        let c = (stops + left - 1) / left
        return c == 1 || stops % c == 1
    }
    public func nextGift(_ pl: Player) -> Int {
        let left = hidden(pl).count
        var stops = stopsLeft(pl)
        for n in PATH_GIFT_STOPS {
            if pl.done["p:\(n)"] != nil { continue }
            if giftDue(left, stops) { return n }
            stops -= 1
        }
        return 0
    }

    /// Records a finished board and returns the pigments it earned.
    @discardableResult
    public func finish(_ pl: inout Player, _ id: String, moves: Int, today: String, star: Bool) -> [Int] {
        let a = id.split(separator: ":").map(String.init)
        var got: [Int] = []
        let stops = stopsLeft(pl)
        pl.prog[id] = nil
        if star { pl.star[id] = 1 }
        var first: Bool
        if a[0] == "n" {
            let n = Int(a[1])!
            first = n > pl.endless
            if first { pl.endless = n }
        } else {
            first = pl.done[id] == nil
            if first || moves < pl.done[id]! { pl.done[id] = moves }
        }
        if !first { return got }
        func give(_ i: Int) { if i >= 0 && pl.found[String(i)] == nil { pl.found[String(i)] = today; got.append(i) } }
        if a[0] == "p" && PATH_GIFT_STOPS.contains(Int(a[1])!) && giftDue(hidden(pl).count, stops) { give(dailyGift(pl, "path" + a[1])) }
        if ["d", "w", "n"].contains(a[0]) && spare(pl) > 0 {
            pl.jar += 1
            if pl.jar >= JAR { pl.jar = 0; give(dailyGift(pl, id)) }
        }
        if a[0] == "e" {
            let e = EVENTS.first { $0.id == a[1] }!, c = eventCount(pl, e, a[2])
            for (k, n) in GIFT_AT.enumerated() where c >= n { give(pigIndex(e.gifts[k])) }
        }
        return got
    }

    // ---- things to earn

    public func setDone(_ pl: Player, _ k: Int) -> Bool { sets[k].has.allSatisfy { pl.found[String($0)] != nil } }
    public func bgOpen(_ pl: Player, _ i: Int) -> Bool {
        guard i >= 0 && i < BGS.count else { return false }
        let b = BGS[i]
        if let s = b.set { return setDone(pl, s) }
        if let e = b.endless { return pl.endless >= e }
        return true
    }
    public func finOpen(_ pl: Player, _ i: Int) -> Bool { i >= 0 && i < FINISHES.count && weekendsDone(pl) >= FINISHES[i].weekends }
    /// What a player has opened, by name, so a win can say what is new.
    public func earned(_ pl: Player) -> [String] {
        var out: [String] = []
        for k in sets.indices where setDone(pl, k) {
            let bg = BGS.first { $0.set == k }!
            out.append("Set finished: \(sets[k].name). The \(bg.name) background is yours.")
        }
        for (i, b) in BGS.enumerated() where b.endless != nil && bgOpen(pl, i) { out.append("The \(b.name) background is yours.") }
        for (i, f) in FINISHES.enumerated() where i > 0 && finOpen(pl, i) { out.append("A new finish is yours: \(f.name). Choose it on the You screen.") }
        return out
    }

    public func tidy(_ pl: inout Player, _ today: String) {
        let n = dayNum(today), yr = Int(today.prefix(4))!
        for (id, q) in pl.prog {
            let a = id.split(separator: ":").map(String.init)
            let old = (a[0] == "d" && dayNum(a[1]) < n - 7) || (a[0] == "x" && n - q.d > 30) || (a[0] == "w" && dayNum(a[1]) < n - 7) || (a[0] == "e" && Int(a[2])! < yr - 1)
            if old { pl.prog[id] = nil }
        }
    }
}
