import XCTest
@testable import MadderCore

final class PlayTests: XCTestCase {
    let e = ParityTests.engine
    let today = "2026-12-28"

    /// Solves a session by swapping each wrong tile with the one that belongs there.
    func solveByHand(_ s: inout PlaySession, _ pl: inout Player) {
        var guardCount = 0
        while !s.done && guardCount < 500 {
            guardCount += 1
            guard let i = s.p.indices.first(where: { !e.inPlace(s.b, s.p, $0) }) else { break }
            let j = s.p.firstIndex(of: i)!
            XCTAssertNotEqual(e.swap(&s, &pl, i, j, today: today), .ignored)
        }
    }

    func testSolvingEarnsStarAndRecordsProgress() {
        var pl = e.newPlayer(name: "Me", today: today)
        var s = e.openBoard(&pl, "p:1")
        XCTAssertEqual(s.m, 0); XCTAssertFalse(s.done)
        solveByHand(&s, &pl)
        XCTAssertTrue(s.done); XCTAssertTrue(s.fresh); XCTAssertEqual(s.p, Array(0..<s.b.n))
        XCTAssertNotNil(pl.done["p:1"]); XCTAssertNil(pl.prog["p:1"])
        XCTAssertTrue(s.star, "level 1 solved without help should earn a star")
        XCTAssertEqual(pl.star["p:1"], 1)
    }

    func testHelpCostsTheStarAndIsLimited() {
        var pl = e.newPlayer(name: "Me", today: today)
        var s = e.openBoard(&pl, "p:10")
        XCTAssertNotNil(e.place(&s, &pl, today: today))
        XCTAssertEqual(s.u, 1); XCTAssertEqual(s.placesLeft, 2)
        _ = e.place(&s, &pl, today: today); _ = e.place(&s, &pl, today: today)
        XCTAssertEqual(s.placesLeft, 0)
        XCTAssertNil(e.place(&s, &pl, today: today), "a fourth help is refused")
        solveByHand(&s, &pl)
        XCTAssertTrue(s.done); XCTAssertFalse(s.star)
        XCTAssertNil(pl.star["p:10"])
    }

    func testUndoTakesBackOnlyOwnMoves() {
        var pl = e.newPlayer(name: "Me", today: today)
        var s = e.openBoard(&pl, "p:12")
        let free = s.p.indices.filter { !e.stuck(s, $0) }
        let before = s.p
        XCTAssertEqual(e.swap(&s, &pl, free[0], free[1], today: today), .moved)
        XCTAssertEqual(s.m, 1)
        XCTAssertNotNil(e.undo(&s, &pl, today: today))
        XCTAssertEqual(s.p, before); XCTAssertEqual(s.m, 0)
        XCTAssertNil(e.undo(&s, &pl, today: today), "nothing left to undo")
        XCTAssertNotNil(pl.prog["p:12"], "an unfinished board is kept")
    }

    func testFixedTilesAndBadSwapsAreIgnored() {
        var pl = e.newPlayer(name: "Me", today: today)
        var s = e.openBoard(&pl, "p:30")
        let fixed = s.b.fix[0], free = s.p.indices.first { !e.stuck(s, $0) }!
        XCTAssertEqual(e.swap(&s, &pl, fixed, free, today: today), .ignored)
        XCTAssertEqual(e.swap(&s, &pl, free, free, today: today), .ignored)
        XCTAssertEqual(e.swap(&s, &pl, -1, free, today: today), .ignored)
        XCTAssertEqual(s.m, 0)
    }

    func testResumeKeepsPlaceAndSize() {
        var pl = e.newPlayer(name: "Me", today: today)
        var s = e.openBoard(&pl, "d:2026-12-28:main")
        let free = s.p.indices.filter { !e.stuck(s, $0) }
        e.swap(&s, &pl, free[0], free[1], today: today)
        let again = e.openBoard(&pl, "d:2026-12-28:main")
        XCTAssertEqual(again.p, s.p); XCTAssertEqual(again.m, 1); XCTAssertEqual(again.b.fix, s.b.fix)
        let fresh = e.openBoard(&pl, "d:2026-12-28:main", again: true)
        XCTAssertEqual(fresh.m, 0); XCTAssertNil(pl.prog["d:2026-12-28:main"])
    }

    func testLevelThreeOpensTheShelf() {
        var pl = e.newPlayer(name: "Me", today: today)
        var news: [String] = []
        for n in 1...3 {
            var s = e.openBoard(&pl, "p:\(n)")
            solveByHand(&s, &pl)
            news = s.news
        }
        XCTAssertEqual(news, [OPEN_TEXT[3]!])
        XCTAssertTrue(e.isOpen(pl, "shelf"))
    }

    func testMemoryBoardsShowTheirAnswerFirst() {
        var pl = e.newPlayer(name: "Me", today: today)
        let id = (1...300).map { "p:\($0)" }.first { e.levels[Int($0.dropFirst(2))! - 1].tw == "memory" }!
        var s = e.openBoard(&pl, id)
        XCTAssertTrue(s.showing); XCTAssertGreaterThan(e.lookSeconds(s), 4)
        let free = s.p.indices.first { !e.stuck(s, $0) }!, other = s.p.indices.last { !e.stuck(s, $0) }!
        XCTAssertEqual(e.swap(&s, &pl, free, other, today: today), .ignored, "no moves while the answer is showing")
        e.endLook(&s); e.peeked(&s)
        XCTAssertEqual(s.k, 1)
    }

    func testNextBoardWalksThePath() {
        var pl = e.newPlayer(name: "Me", today: today)
        var s = e.openBoard(&pl, "p:1")
        solveByHand(&s, &pl)
        XCTAssertEqual(e.nextBoard(pl, s, today: today)?.id, "p:2")
        var s5 = e.openBoard(&pl, "p:2"); solveByHand(&s5, &pl)
        let again = e.openBoard(&pl, "p:1")
        XCTAssertTrue(again.done, "a finished board reopens as finished")
        XCTAssertEqual(e.nextBoard(pl, again, today: today)?.id, "p:2")
    }

    func testPreviewIsStableUntilUsed() {
        var pl = e.newPlayer(name: "Me", today: today)
        var previews: [String: [Int]] = [:]
        let a = e.lookOf(pl, "p:5", previews: &previews)!, b = e.lookOf(pl, "p:5", previews: &previews)!
        XCTAssertEqual(a, b)
        let s = e.openBoard(&pl, "p:5", preview: a)
        XCTAssertEqual(s.p, a, "the board opens as the picture showed")
    }

    func testEveryKindOfBoardCanBePlayedToTheEnd() {
        var pl = e.newPlayer(name: "Me", today: today); pl.open = true
        for id in ["p:20", "p:57", "p:83", "p:125", "p:300", "n:3", "d:2026-12-28:long", "w:2026-12-26:1", "w:2026-12-26:2", "w:2026-12-26:3", "e:night:2026:3", "e:green:2026:6", "x:seed:1,3,0,2:0"] {
            var s = e.openBoard(&pl, id)
            let wasShowing = s.showing
            if wasShowing { e.endLook(&s) }
            solveByHand(&s, &pl)
            XCTAssertTrue(s.done, id)
        }
    }
}

final class LockTests: XCTestCase {
    /// Level 5 is an early board: tiles that land right are free by default and pinned only when the player asks.
    func testLockIsOffByDefaultAndFollowsTheSetting() {
        let e = ParityTests.engine
        var pl = e.newPlayer(name: "T", today: "2026-12-30")
        XCTAssertNil(pl.lock)
        var s = e.openBoard(&pl, "p:5")
        XCTAssertTrue(s.b.lock)
        let pinned0 = s.p.indices.filter { e.stuck(s, $0) }.count
        XCTAssertEqual(pinned0, s.b.fix.count)
        // put one tile in place by hand
        let i = s.p.indices.first { !e.stuck(s, $0) && s.p[$0] != $0 }!
        let j = s.p.firstIndex(of: i)!
        s.p.swapAt(i, j)
        XCTAssertTrue(e.inPlace(s.b, s.p, i))
        XCTAssertFalse(e.stuck(s, i))
        s.lockOn = true
        XCTAssertTrue(e.stuck(s, i))
        pl.lock = true
        XCTAssertTrue(e.openBoard(&pl, "p:5").lockOn)
    }
    func testLockSurvivesSaving() {
        let e = ParityTests.engine
        var st = e.newStore(today: "2026-12-30")
        st.players[st.cur]!.lock = true
        let back = e.decodeStore(e.encodeStore(st), today: "2026-12-30")
        XCTAssertEqual(back.players[back.cur]!.lock, true)
    }
}

final class CasualCardTests: XCTestCase {
    func testCardFlagSurvivesSaving() {
        let e = ParityTests.engine
        var st = e.newStore(today: "2026-12-30")
        XCTAssertNil(st.players[st.cur]!.cas)
        st.players[st.cur]!.cas = true
        let back = e.decodeStore(e.encodeStore(st), today: "2026-12-30")
        XCTAssertEqual(back.players[back.cur]!.cas, true)
    }
}
