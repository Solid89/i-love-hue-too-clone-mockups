import Foundation

/// One board being played. The screens draw this; every rule lives in the Engine methods below.
public struct PlaySession {
    public var b: Board
    /// p[i] is the tile now sitting in spot i. The solved arrangement is 0, 1, 2, ...
    public var p: [Int]
    public var m = 0
    /// Times the player asked for help (Place one).
    public var u = 0
    /// 1 once the player has peeked at a memory board.
    public var k = 0
    public var h: [(Int, Int)] = []
    public var done = false
    public var got: [Int] = []
    public var news: [String] = []
    public var star = false
    /// True only for the moment a board is finished, not when an old one is reopened.
    public var fresh = false
    /// A memory board shows its answer first.
    public var showing = false
    public var last = 0
    /// Copied from the player when the board opens.
    public var lockOn = false
    public static let places = 3
    public var placesLeft: Int { max(0, Self.places - u) }
}

public enum SwapResult { case ignored, moved, solved }

extension Engine {
    /// Opens a board. A board already begun carries on from where it was left.
    public func openBoard(_ pl: inout Player, _ id: String, again: Bool = false, preview: [Int]? = nil) -> PlaySession {
        if again || (pl.prog[id] != nil && !fits(myBoard(pl, id), pl.prog[id]!.p)) { pl.prog[id] = nil }
        let b = myBoard(pl, id), q = pl.prog[id]
        let seen = id.hasPrefix("n:") ? (b.endless.map { $0 <= pl.endless } ?? false) : false
        let done = (pl.done[id] != nil || seen) && q == nil && !again
        var p: [Int]
        if done { p = Array(0..<b.n) }
        else if let q = q { p = q.p }
        else if !again, let pv = preview, fits(b, pv) { p = pv }
        else { p = shuffled(b) }
        var s = PlaySession(b: b, p: p)
        s.lockOn = pl.lock == true
        s.m = q?.m ?? 0; s.u = q?.u ?? 0; s.k = q?.k ?? 0; s.done = done
        if b.tw == "memory" && !done && s.m == 0 { s.showing = true }
        return s
    }

    /// Tiles that cannot be moved: the dotted ones, and on locked boards any tile already right.
    public func stuck(_ s: PlaySession, _ i: Int) -> Bool { s.b.fix.contains(i) || (s.b.lock && s.lockOn && inPlace(s.b, s.p, i)) }

    /// How long a memory board shows its answer, in seconds.
    public func lookSeconds(_ s: PlaySession) -> Double { 3.5 + Double(room(s.b)) * 0.6 }

    public func endLook(_ s: inout PlaySession) { s.showing = false }
    public func peeked(_ s: inout PlaySession) { if s.b.tw == "memory" { s.k = 1 } }

    public func keepPlace(_ pl: inout Player, _ s: PlaySession, today: String) {
        pl.prog[s.b.id] = Progress(p: s.p, m: s.m, d: dayNum(today), u: s.u, k: s.k, l: room(s.b))
    }

    /// Swaps two tiles. When that finishes the board, the player's record is updated and the session says what was earned.
    @discardableResult
    public func swap(_ s: inout PlaySession, _ pl: inout Player, _ a: Int, _ b: Int, helped: Bool = false, today: String) -> SwapResult {
        if s.done || s.showing || a == b || a < 0 || b < 0 || a >= s.b.n || b >= s.b.n || stuck(s, a) || stuck(s, b) { return .ignored }
        s.p.swapAt(a, b)
        s.m += 1
        if helped { s.u += 1; s.h = [] } else { s.h.append((a, b)) }
        s.last = b
        if solved(s.b, s.p) {
            s.p = Array(0..<s.b.n)
            let was = pathDone(pl), had = earned(pl)
            playedToday(&pl, today: today)
            s.star = s.m <= target(s.b) && s.u == 0 && s.k == 0
            s.got = finish(&pl, s.b.id, moves: s.m, today: today, star: s.star)
            let now = pathDone(pl)
            var news: [String] = []
            if now > was && pl.open != true {
                let already = pl.had != nil && OPENS.contains { $0.value == now && pl.had![$0.key] != nil }
                if let t = OPEN_TEXT[now], !already { news.append(t) }
                for (k, at) in newShapes.sorted(by: { $0.value < $1.value }) where at == now && isOpen(pl, "mix") && !PLAIN_FIVE.contains(k) {
                    let name = SHAPE_NAMES[k]!
                    news.append(name + (name.hasSuffix("s") && k != "glass" ? " are" : " is") + " in the mixer now.")
                }
            }
            news += earned(pl).filter { !had.contains($0) }
            s.news = news
            s.done = true; s.fresh = true
            return .solved
        }
        keepPlace(&pl, s, today: today)
        return .moved
    }

    /// Takes back the last move that was not a help. Returns the two spots swapped back.
    @discardableResult
    public func undo(_ s: inout PlaySession, _ pl: inout Player, today: String) -> (Int, Int)? {
        guard !s.done, let q = s.h.popLast() else { return nil }
        s.p.swapAt(q.0, q.1)
        s.m -= 1
        keepPlace(&pl, s, today: today)
        return q
    }

    /// Puts one more tile right, up to three times a board. Returns the two spots swapped.
    @discardableResult
    public func place(_ s: inout PlaySession, _ pl: inout Player, today: String) -> (Int, Int)? {
        guard !s.done, !s.showing, s.u < PlaySession.places, let q = helpMove(s.b, s.p) else { return nil }
        return swap(&s, &pl, q.0, q.1, helped: true, today: today) == .ignored ? nil : q
    }

    /// What the finished screen offers next: a board id and the words on its button.
    public func nextBoard(_ pl: Player, _ s: PlaySession, today: String) -> (id: String, label: String)? {
        let a = s.b.id.split(separator: ":").map(String.init)
        switch a[0] {
        case "p":
            let n = Int(a[1])! + 1
            if n > LAST { return ("n:\(pl.endless + 1)", "Play endless") }
            return n <= pathDone(pl) + 1 ? ("p:\(n)", "Next level") : nil
        case "n": return ("n:\(pl.endless + 1)", "Next board")
        case "w":
            let w = weekendState(today)
            if let n = (1...3).first(where: { pl.done[weekendId(w, $0)] == nil }), w.live && w.sat == a[1] { return (weekendId(w, n), "Play weekend board \(n)") }
            return nil
        case "d":
            for sz in ["main", "quick", "long"] {
                let i = "d:\(a[1]):\(sz)"
                if isOpen(pl, sz) && pl.done[i] == nil { return (i, sz == "main" ? "Play the main board" : "Play the \(sz) board") }
            }
            return nil
        case "e":
            let ev = eventState(today)
            if ev.live && isOpen(pl, "event") {
                for n in 1...max(1, ev.open) where pl.done[eventId(ev, n)] == nil { return (eventId(ev, n), "Play \(ev.e.id == "night" ? "night " : "day ")\(n)") }
            }
            return nil
        default: return nil
        }
    }

    /// The picture a board shows before it is opened: the saved arrangement, nothing for a finished one, else a fixed shuffle.
    public func lookOf(_ pl: Player, _ id: String, previews: inout [String: [Int]]) -> [Int]? {
        let b = myBoard(pl, id)
        let finished = pl.done[id] != nil || (id.hasPrefix("n:") && Int(id.dropFirst(2))! <= pl.endless)
        if finished && pl.prog[id] == nil { return nil }
        if let q = pl.prog[id], fits(b, q.p) { return q.p }
        if let p = previews[id] { return p }
        let p = shuffled(b)
        previews[id] = p
        return p
    }
}
