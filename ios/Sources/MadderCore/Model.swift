import Foundation

public struct ShapeSize: Codable {
    public var w: Double, h: Double
    public var t: [[Double]]
    public init(w: Double, h: Double, t: [[Double]]) { self.w = w; self.h = h; self.t = t }
}
struct ShapeFamily: Codable { var k: String; var sizes: [ShapeSize] }
public struct Pigment: Codable { public var n: String, h: String, g: Int, t: String }
struct DataFile: Codable { var pigments: [Pigment]; var shapes: [ShapeFamily]; var hat: Hat; var wall: Wall; var rose: [RoseTile] }
/// One tile of the event rose: petal `n` (0 to 11), ring `k` (0 to 5), and its outline.
public struct RoseTile: Codable { public var n: Int, k: Int; public var q: [Double] }
/// The single hat tile, as one flat list of x, y pairs.
public struct Hat: Codable { public var w: Double, h: Double; public var t: [Double] }
/// The shelf wall: one tile per pigment. `a[i]` is the pigment that tile `i` shows.
public struct Wall: Codable { public var w: Double, h: Double; public var t: [[Double]]; public var a: [Int] }

/// A tile layout with the extras the rules need: tile centers, where each tile sits from 0 to 1, and the tiles that are always right.
public struct Geo {
    public let S: ShapeSize
    public let c: [[Double]]
    public let uv: [[Double]]
    public let fix: [Int]
}

public struct Board {
    public var id: String
    public var geo: Geo
    public var labs: [Lab]
    public var cols: [String]
    public var order: [Int]?
    public var fix: [Int]
    public var names: [Int]?
    public var n: Int
    public var title: String
    public var note: String
    public var tip: String = ""
    public var tw: String?
    public var lock: Bool = false
    public var level: Int?
    public var endless: Int?
    public var room: Int { n - fix.count }
}

/// A board as it was left half-finished.
public struct Progress: Codable, Equatable {
    public var p: [Int]
    public var m: Int
    public var d: Int
    public var u: Int
    public var k: Int
    public var l: Int?
    public init(p: [Int], m: Int, d: Int, u: Int, k: Int, l: Int?) { self.p = p; self.m = m; self.d = d; self.u = u; self.k = k; self.l = l }
}

public struct MixSetup: Codable, Equatable {
    public var shape: String
    public var size: Int
    public var cs: [Int]
    public init(shape: String, size: Int, cs: [Int]) { self.shape = shape; self.size = size; self.cs = cs }
    enum CodingKeys: String, CodingKey { case shape, size, cs }
    public init(from d: Decoder) throws {
        let c = try d.container(keyedBy: CodingKeys.self)
        shape = try c.decodeIfPresent(String.self, forKey: .shape) ?? "seed"
        size = try c.decodeIfPresent(Int.self, forKey: .size) ?? 0
        cs = try c.decodeIfPresent([Int].self, forKey: .cs) ?? []
    }
}

/// Days in a row with at least one board finished.
public struct Streak: Codable, Equatable {
    public var last: Int   // day number of the latest day played
    public var n: Int      // length of the run that ended on `last`
    public var best: Int
    public init(last: Int, n: Int, best: Int) { self.last = last; self.n = n; self.best = best }
}

/// Everything one player keeps. The keys match the web game's saved player, so one can be read as the other.
public struct Player: Codable, Equatable {
    public var name: String
    public var pv: Int = 2
    public var endless: Int = 0
    public var jar: Int = 0
    public var star: [String: Int] = [:]
    public var since: String
    public var found: [String: String]
    public var done: [String: Int] = [:]
    public var prog: [String: Progress] = [:]
    public var mix: MixSetup
    public var bg: Int = 0
    public var had: [String: Int]?
    public var open: Bool?
    public var full: Bool?
    public var tap: Bool?
    public var mute: Bool?
    public var music: Int?
    public var fin: Int?
    /// "Lock correct tiles": on early boards a tile moved into place gets a dot and stays. Off unless the player turns it on.
    public var lock: Bool?
    /// The casual mode card has been shown.
    public var cas: Bool?
    /// Gentle reminders on this device. Off until the player turns them on.
    public var notify: Bool?
    /// When settings last changed (seconds since 1970), so the newest settings win across devices.
    public var mod: Double?
    public var run: Streak?
    /// Tutorial cards this player has already seen.
    public var seen: [String: Bool]?

    public init(name: String, since: String, found: [String: String], mix: MixSetup) {
        self.name = name; self.since = since; self.found = found; self.mix = mix
    }

    enum CodingKeys: String, CodingKey { case name, pv, endless, jar, star, since, found, done, prog, mix, bg, had, open, full, tap, mute, music, fin, lock, cas, notify, mod, run, seen }

    public init(from d: Decoder) throws {
        let c = try d.container(keyedBy: CodingKeys.self)
        name = try c.decodeIfPresent(String.self, forKey: .name) ?? "Me"
        pv = try c.decodeIfPresent(Int.self, forKey: .pv) ?? 1
        endless = try c.decodeIfPresent(Int.self, forKey: .endless) ?? 0
        jar = try c.decodeIfPresent(Int.self, forKey: .jar) ?? 0
        star = try c.decodeIfPresent([String: Int].self, forKey: .star) ?? [:]
        since = try c.decodeIfPresent(String.self, forKey: .since) ?? ""
        found = try c.decodeIfPresent([String: String].self, forKey: .found) ?? [:]
        done = try c.decodeIfPresent([String: Int].self, forKey: .done) ?? [:]
        prog = try c.decodeIfPresent([String: Progress].self, forKey: .prog) ?? [:]
        mix = try c.decodeIfPresent(MixSetup.self, forKey: .mix) ?? MixSetup(shape: "seed", size: 0, cs: [])
        bg = try c.decodeIfPresent(Int.self, forKey: .bg) ?? 0
        had = try c.decodeIfPresent([String: Int].self, forKey: .had)
        open = try c.decodeIfPresent(Bool.self, forKey: .open)
        full = try c.decodeIfPresent(Bool.self, forKey: .full)
        tap = try c.decodeIfPresent(Bool.self, forKey: .tap)
        mute = try c.decodeIfPresent(Bool.self, forKey: .mute)
        music = try c.decodeIfPresent(Int.self, forKey: .music)
        fin = try c.decodeIfPresent(Int.self, forKey: .fin)
        lock = try c.decodeIfPresent(Bool.self, forKey: .lock)
        cas = try c.decodeIfPresent(Bool.self, forKey: .cas)
        notify = try c.decodeIfPresent(Bool.self, forKey: .notify)
        mod = try c.decodeIfPresent(Double.self, forKey: .mod)
        run = try c.decodeIfPresent(Streak.self, forKey: .run)
        seen = try c.decodeIfPresent([String: Bool].self, forKey: .seen)
    }
}

/// The saved file: every player on the device and who is playing now.
public struct Store: Codable {
    public var players: [String: Player]
    public var cur: String
    public init(players: [String: Player], cur: String) { self.players = players; self.cur = cur }
}
