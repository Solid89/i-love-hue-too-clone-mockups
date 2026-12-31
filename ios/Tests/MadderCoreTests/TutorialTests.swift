import XCTest
@testable import MadderCore

final class TutorialTests: XCTestCase {
    let e = ParityTests.engine
    func player() -> Player { e.newPlayer(name: "T", today: "2026-12-31") }

    func testLevel46TipNoLongerPromisesADot() {
        XCTAssertFalse(TIP_TEXT[46]!.contains("dot"))
        XCTAssertTrue(TIP_TEXT[46]!.contains("never locked"))
    }

    func testHowToHasEveryPromisedSection() {
        XCTAssertEqual(HOWTO.map { $0.title }, ["The goal", "Moving tiles", "Dotted tiles", "Moves, target and stars", "Undo, peek and place one", "Pigments", "Daily and weekend boards", "Events", "Streak and awards", "Casual mode", "Twists"])
        for t in ["Memory", "Mirror", "One pigment", "Lantern"] { XCTAssertTrue(HOWTO[10].text.contains(t)) }
        XCTAssertEqual(Set(CARD_TEXT.keys), ["star", "pigment", "daily", "event", "stuck"])
        XCTAssertTrue(CARD_TEXT.values.allSatisfy { $0.count >= 2 })
    }

    func testDailyAndEventCardsOnlyForAFirst() {
        var pl = player()
        XCTAssertEqual(e.cardForTab(pl, tab: "today"), "daily")
        XCTAssertEqual(e.cardForTab(pl, tab: "event"), "event")
        XCTAssertNil(e.cardForTab(pl, tab: "shelf"))
        pl.seen = ["daily": true]
        XCTAssertNil(e.cardForTab(pl, tab: "today"), "seen once, never again")
        var old = player()
        old.done["d:2026-12-01:quick"] = 5
        old.done["e:x:1:1"] = 4
        XCTAssertNil(e.cardForTab(old, tab: "today"), "a returning player who played a daily board")
        XCTAssertNil(e.cardForTab(old, tab: "event"), "a returning player who played an event")
    }

    func testStuckCardWaitsForTwiceTheTargetAndNoHelp() {
        var pl = player()
        let b = e.board("p:2")
        var s = PlaySession(b: b, p: Array(0..<b.n))
        let t = e.target(s.b)
        s.m = 2 * t - 1
        XCTAssertNil(e.cardForStuck(pl, s))
        s.m = 2 * t
        XCTAssertEqual(e.cardForStuck(pl, s), "stuck")
        s.u = 1
        XCTAssertNil(e.cardForStuck(pl, s), "someone who has asked for help already knows")
        s.u = 0; pl.seen = ["stuck": true]
        XCTAssertNil(e.cardForStuck(pl, s))
    }

    func testSeenTravelsAndMerges() throws {
        var a = player(), b = player()
        a.seen = ["daily": true]; b.seen = ["star": true]
        _ = e.mergeInto(&a, b)
        XCTAssertEqual(a.seen, ["daily": true, "star": true])
        let data = try JSONEncoder().encode(a)
        let back = try JSONDecoder().decode(Player.self, from: data)
        XCTAssertEqual(back.seen, a.seen)
        let old = try JSONDecoder().decode(Player.self, from: Data("{\"name\":\"Old\"}".utf8))
        XCTAssertNil(old.seen, "a save from before the tutorial still opens")
    }
}
