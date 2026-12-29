import XCTest
@testable import MadderCore

// Every expected value here was recorded from the web game's core.js (ios/tools/export_golden.js).
// If a test fails, the Swift rules have drifted from the web rules.

struct GBoard: Codable { var n: Int; var fix: [Int]; var cols: [String]; var order: [Int]?; var tw: String?; var title: String; var note: String; var tip: String; var lock: Bool; var names: [Int]?; var geoN: Int; var geoFix: [Int]; var lab0: [Double]; var labLast: [Double] }
struct GFit: Codable { var fix: [Int]; var order: [Int]? }
struct GShapes: Codable { var main: String; var quick: String; var long: String }
struct GEvent: Codable { var live: Bool; var id: String; var year: Int; var start: Int; var open: Int; var ends: String; var last: String }
struct GWeekend: Codable { var live: Bool; var sat: String; var sun: String; var tw: String }
struct GEndless: Codable { var lay: [JSONAny]; var loose: Int; var want: Double }
struct GColor: Codable { var lab: [Double]; var back: String }
struct GSnap: Codable { var found: Int; var done: Int; var endless: Int; var pathDone: Int; var next: Int; var stops: Int; var spare: Int; var skill: Double; var loose: [Int]; var earned: [String]; var open: [Bool]; var shapes: [Bool]; var bg: [Bool]; var fin: [Bool]; var wk: Int; var endlessOpen: Bool }
struct GStep: Codable { var got: [Int]; var jar: Int; var snap: GSnap? }
struct GCode: Codable { var text: String; var pl: Player; var read: Player }
struct GHostile: Decodable { var text: String; var read: Player?
    init(from d: Decoder) throws { let c = try d.container(keyedBy: K.self); text = try c.decode(String.self, forKey: .text); read = try? c.decode(Player.self, forKey: .read) }
    enum K: String, CodingKey { case text, read } }
struct GMerge: Codable { var gained: Int; var result: Player }
struct GHelp: Decodable { var q: [Int]; var move: [Int]?; var solved: Bool; var solvedId: Bool; var target: Int; var room: Int; var fits: Bool }
struct GOp: Decodable { var id: String; var moves: Int; var star: Bool; var today: String
    init(from d: Decoder) throws { var c = try d.unkeyedContainer(); id = try c.decode(String.self); moves = try c.decode(Int.self); star = try c.decode(Int.self) != 0; today = try c.decode(String.self) } }
struct Golden: Decodable {
    var boards: [String: GBoard]; var fitted: [String: GFit]; var shapes: [String: GShapes]; var days: [String: Int]
    var events: [String: GEvent]; var weekends: [String: GWeekend]; var endless: [String: GEndless]; var colors: [String: GColor]
    var rng: [String: [Double]]; var ops: [GOp]; var steps: [GStep]; var final: Player; var code: GCode; var hostile: [GHostile]; var merge: GMerge; var help: [String: GHelp]
}
/// A JSON value we only need to read back.
enum JSONAny: Codable { case s(String), n(Double)
    init(from d: Decoder) throws { let c = try d.singleValueContainer(); if let v = try? c.decode(Double.self) { self = .n(v) } else { self = .s(try c.decode(String.self)) } }
    func encode(to e: Encoder) throws { var c = e.singleValueContainer(); switch self { case .s(let v): try c.encode(v); case .n(let v): try c.encode(v) } } }

final class ParityTests: XCTestCase {
    static let engine = Engine()
    static let golden: Golden = {
        let url = Bundle.module.url(forResource: "golden", withExtension: "json")!
        return try! JSONDecoder().decode(Golden.self, from: Data(contentsOf: url))
    }()
    var e: Engine { Self.engine }
    var g: Golden { Self.golden }

    func testColors() {
        for (h, c) in g.colors {
            let L = lab(h)
            for i in 0..<3 { XCTAssertEqual(L[i], c.lab[i], accuracy: 1e-12, h) }
            XCTAssertEqual(hex(c.lab), c.back, h)
        }
    }
    func testRandomness() {
        for (s, v) in g.rng { var r = Rng(s); for x in v { XCTAssertEqual(r.next(), x, accuracy: 0, s) } }
    }
    func testDays() {
        for (k, n) in g.days { XCTAssertEqual(dayNum(k), n, k); XCTAssertEqual(numKey(n), k) }
    }

    func testEveryBoardMatches() {
        var bad: [String] = []
        for (id, w) in g.boards.sorted(by: { $0.key < $1.key }) {
            let b = e.board(id)
            var why: [String] = []
            if b.n != w.n { why.append("n \(b.n) vs \(w.n)") }
            if b.fix != w.fix { why.append("fix") }
            if b.cols != w.cols { why.append("cols \(zip(b.cols, w.cols).filter { $0 != $1 }.count) differ") }
            if b.order != w.order { why.append("order") }
            if b.tw != w.tw { why.append("tw") }
            if b.title != w.title || b.note != w.note || b.tip != w.tip { why.append("text '\(b.title)|\(b.note)|\(b.tip)' vs '\(w.title)|\(w.note)|\(w.tip)'") }
            if b.lock != w.lock { why.append("lock") }
            if b.names != w.names { why.append("names") }
            if b.geo.S.t.count != w.geoN || b.geo.fix != w.geoFix { why.append("geo") }
            for i in 0..<3 where abs(b.labs[0][i] - w.lab0[i]) > 1e-9 || abs(b.labs.last![i] - w.labLast[i]) > 1e-9 { why.append("lab"); break }
            if !why.isEmpty { bad.append(id + ": " + why.joined(separator: ", ")) }
        }
        XCTAssertTrue(bad.isEmpty, "\(bad.count) of \(g.boards.count) boards differ:\n" + bad.prefix(25).joined(separator: "\n"))
    }

    func testFittedBoards() {
        for (key, w) in g.fitted {
            let parts = key.split(separator: "/").map(String.init)
            let id = parts[0], loose = Int(parts[1])!
            let f = e.fitted(id, loose)
            XCTAssertEqual(f.fix, w.fix, key)
            XCTAssertEqual(e.board(id).order, w.order, key)
        }
    }

    func testDailyShapes() {
        for (d, w) in g.shapes { let s = e.dailyShapes(Int(d)!); XCTAssertEqual([s.main, s.quick, s.long], [w.main, w.quick, w.long], d) }
    }
    func testEndlessSpecs() {
        for (n, w) in g.endless {
            let s = e.endlessSpec(Int(n)!)
            if case .s(let shape) = w.lay[0], case .n(let size) = w.lay[1] { XCTAssertEqual(s.lay.shape, shape, n); XCTAssertEqual(s.lay.size, Int(size), n) } else { XCTFail(n) }
            XCTAssertEqual(s.loose, w.loose, n); XCTAssertEqual(s.want, w.want, n)
        }
    }
    func testEventsAndWeekends() {
        for (k, w) in g.events {
            let s = e.eventState(k)
            XCTAssertEqual([s.live == w.live, s.e.id == w.id, s.year == w.year, s.start == w.start, s.open == w.open, s.ends == w.ends, s.last == w.last], Array(repeating: true, count: 7), k)
        }
        for (k, w) in g.weekends { let s = e.weekendState(k); XCTAssertEqual([s.sat, s.sun, s.tw], [w.sat, w.sun, w.tw], k); XCTAssertEqual(s.live, w.live, k) }
    }

    func testLongPlayThrough() {
        var pl = e.newPlayer(name: "Me", today: "2026-12-26")
        XCTAssertEqual(g.ops.count, g.steps.count)
        var bad: [String] = []
        for (i, op) in g.ops.enumerated() {
            let got = e.finish(&pl, op.id, moves: op.moves, today: op.today, star: op.star)
            let w = g.steps[i]
            if got != w.got || pl.jar != w.jar { bad.append("op \(i) \(op.id): got \(got) jar \(pl.jar), want \(w.got) jar \(w.jar)") }
            if let s = w.snap {
                let mine = [e.skill(pl) == s.skill, pl.found.count == s.found, pl.done.count == s.done, pl.endless == s.endless, e.pathDone(pl) == s.pathDone, e.nextGift(pl) == s.next, e.stopsLeft(pl) == s.stops, e.spare(pl) == s.spare,
                            ["d:2026-12-28:main", "w:2026-12-26:2", "e:night:2026:5", "x:seed:1,3,0,2:0", "n:5", "p:1"].map { e.looseFor(pl, $0) } == s.loose, e.earned(pl) == s.earned,
                            ["shelf", "mix", "quick", "event", "main", "long"].map { e.isOpen(pl, $0) } == s.open, e.newShapes.keys.sorted().map { e.shapeOpen(pl, $0) }.count == s.shapes.count,
                            BGS.indices.map { e.bgOpen(pl, $0) } == s.bg, FINISHES.indices.map { e.finOpen(pl, $0) } == s.fin, e.weekendsDone(pl) == s.wk, e.endlessOpen(pl) == s.endlessOpen]
                if mine.contains(false) { bad.append("op \(i) snapshot \(mine.enumerated().filter { !$0.element }.map { $0.offset })") }
            }
            if bad.count > 15 { break }
        }
        XCTAssertTrue(bad.isEmpty, bad.joined(separator: "\n"))
        XCTAssertEqual(pl, g.final)
        XCTAssertEqual(pl.found.count, g.final.found.count)
    }

    func testCodesRoundTrip() throws {
        // A code made by the web game opens here.
        let r = try e.readCode(g.code.text)
        XCTAssertEqual(r.found, g.code.read.found); XCTAssertEqual(r.done, g.code.read.done); XCTAssertEqual(r.star, g.code.read.star)
        XCTAssertEqual(r.prog, g.code.read.prog); XCTAssertEqual(r.jar, g.code.read.jar); XCTAssertEqual(r.endless, g.code.read.endless)
        XCTAssertEqual(r.open, g.code.read.open); XCTAssertEqual(r.had, g.code.read.had); XCTAssertEqual(r.pv, g.code.read.pv); XCTAssertEqual(r.since, g.code.read.since)
        XCTAssertFalse(r.prog.isEmpty)
        // And a code made here opens here, with nothing lost.
        let made = e.packCode(g.code.pl)
        if let out = ProcessInfo.processInfo.environment["MADDER_CODE_OUT"] { try made.write(toFile: out, atomically: true, encoding: .utf8) }
        let again = try e.readCode(made)
        XCTAssertEqual(again.found, r.found); XCTAssertEqual(again.done, r.done); XCTAssertEqual(again.prog, r.prog)
    }
    func testHostileCodes() throws {
        for (i, h) in g.hostile.enumerated() {
            guard let w = h.read else { XCTAssertThrowsError(try e.readCode(h.text)); continue }
            let r = try e.readCode(h.text)
            XCTAssertEqual(r.found, w.found, "found \(i)"); XCTAssertEqual(r.done, w.done, "done \(i)"); XCTAssertEqual(r.star, w.star, "star \(i)")
            XCTAssertEqual(r.prog, w.prog, "prog \(i)"); XCTAssertEqual(r.jar, w.jar, "jar \(i)"); XCTAssertEqual(r.endless, w.endless, "endless \(i)")
            XCTAssertEqual(r.open, w.open, "open \(i)"); XCTAssertEqual(r.had, w.had, "had \(i)"); XCTAssertEqual(r.pv, w.pv, "pv \(i)"); XCTAssertEqual(r.since, w.since, "since \(i)")
        }
        XCTAssertThrowsError(try e.readCode("hello"))
        XCTAssertThrowsError(try e.readCode("MADDER1.!!!"))
    }
    func testMerge() {
        var a = e.newPlayer(name: "A", today: "2026-12-26")
        a.done = ["p:1": 9, "p:2": 4]; a.found["3"] = "2026-12-30"; a.jar = 1
        let sh = e.shuffled(e.board("d:2026-12-28:main"))
        a.prog["d:2026-12-28:main"] = Progress(p: sh, m: 2, d: 1, u: 0, k: 0, l: nil)
        var b = e.newPlayer(name: "B", today: "2026-12-20")
        b.done = ["p:1": 5, "p:3": 8, "d:2026-12-28:main": 6]; b.found["3"] = "2026-12-27"; b.found["5"] = "2026-12-28"; b.endless = 4; b.jar = 4; b.star = ["p:1": 1]
        b.prog["n:2"] = Progress(p: [0], m: 1, d: 1, u: 0, k: 0, l: nil)
        let gained = e.mergeInto(&a, b)
        XCTAssertEqual(gained, g.merge.gained)
        XCTAssertEqual(a.done, g.merge.result.done); XCTAssertEqual(a.found, g.merge.result.found); XCTAssertEqual(a.star, g.merge.result.star)
        XCTAssertEqual(a.jar, g.merge.result.jar); XCTAssertEqual(a.endless, g.merge.result.endless); XCTAssertEqual(a.since, g.merge.result.since)
        XCTAssertEqual(a.prog.keys.sorted(), g.merge.result.prog.keys.sorted())
    }
    func testHelpers() {
        for (id, w) in g.help {
            let b = e.board(id), p = w.q
            XCTAssertEqual(e.solved(b, p), w.solved, id); XCTAssertEqual(e.solved(b, Array(0..<b.n)), w.solvedId, id)
            XCTAssertEqual(e.target(b), w.target, id); XCTAssertEqual(e.room(b), w.room, id); XCTAssertEqual(e.fits(b, p), w.fits, id)
            let m = e.helpMove(b, p); XCTAssertEqual(m.map { [$0.0, $0.1] }, w.move, id)
        }
    }
    func testShuffleIsAlwaysAPuzzle() {
        for id in ["p:5", "p:60", "d:2026-12-28:long", "n:7"] {
            let b = e.board(id)
            for _ in 0..<20 {
                let p = e.shuffled(b)
                XCTAssertEqual(Set(p).count, b.n); XCTAssertTrue(b.fix.allSatisfy { p[$0] == $0 }); XCTAssertFalse(e.solved(b, p), id)
            }
        }
    }
}
