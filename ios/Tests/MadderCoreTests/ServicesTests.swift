import XCTest
@testable import MadderCore

final class ServicesTests: XCTestCase {
    let e = ParityTests.engine

    func testAchievementsFillWithProgress() {
        var pl = e.newPlayer(name: "T", today: "2026-12-30")
        XCTAssertEqual(e.achievements(pl).filter { $0.done }.count, 0)
        pl.done["p:1"] = 1
        for n in 1...20 { pl.done["p:\(n)"] = 3 }
        let a = Dictionary(uniqueKeysWithValues: e.achievements(pl).map { ($0.def.id, $0) })
        XCTAssertTrue(a["madder.first"]!.done)
        XCTAssertTrue(a["madder.path15"]!.done)
        XCTAssertEqual(a["madder.path75"]!.percent, 20 * 100 / 75, accuracy: 0.001)
        XCTAssertEqual(Set(ACHIEVEMENTS.map { $0.id }).count, ACHIEVEMENTS.count, "ids are unique")
        XCTAssertTrue(ACHIEVEMENTS.allSatisfy { $0.goal > 0 })
    }

    func testLeaderboardScores() {
        var pl = e.newPlayer(name: "T", today: "2026-12-30")
        pl.star["p:1"] = 1; pl.endless = 4
        let s = e.leaderboardScores(pl)
        XCTAssertEqual(s["madder.lb.stars"], 1)
        XCTAssertEqual(s["madder.lb.endless"], 4)
        XCTAssertEqual(Set(s.keys), Set(LEADERBOARDS.map { $0.id }))
    }

    func testRemindersAreOptInAndNeverMoreThanThree() {
        var pl = e.newPlayer(name: "T", today: "2026-12-30")
        XCTAssertTrue(e.reminders(pl).isEmpty)
        pl.notify = true
        let r = e.reminders(pl)
        XCTAssertEqual(r.map { $0.afterDays }, [1, 3, 7])
        XCTAssertEqual(r[0].title, "Your next level is waiting", "today is not open yet")
        pl.open = true
        XCTAssertEqual(e.reminders(pl)[0].title, "Today’s board is ready")
        XCTAssertTrue(r.allSatisfy { !$0.title.isEmpty && !$0.body.isEmpty })
    }

    func testMergeNeverLosesProgress() {
        var a = e.newStore(today: "2026-12-30"), b = e.newStore(today: "2026-12-30")
        a.players["p1"]!.done["p:1"] = 5; a.players["p1"]!.endless = 2
        b.players["p1"]!.done["p:1"] = 3; b.players["p1"]!.done["p:2"] = 7; b.players["p1"]!.star["p:2"] = 1
        let m = e.mergeStores(a, b).players["p1"]!
        XCTAssertEqual(m.done["p:1"], 3, "the better score wins")
        XCTAssertEqual(m.done["p:2"], 7)
        XCTAssertEqual(m.endless, 2)
        XCTAssertEqual(m.star["p:2"], 1)
        let flip = e.mergeStores(b, a).players["p1"]!
        XCTAssertEqual(flip.done, m.done)
        XCTAssertEqual(flip.endless, m.endless)
    }

    func testMergeSettingsFollowTheNewest() {
        var a = e.newStore(today: "2026-12-30"), b = e.newStore(today: "2026-12-30")
        a.players["p1"]!.tap = false; a.players["p1"]!.mod = 100
        b.players["p1"]!.tap = true; b.players["p1"]!.mod = 200; b.players["p1"]!.music = 2
        let m = e.mergeStores(a, b).players["p1"]!
        XCTAssertEqual(m.tap, true); XCTAssertEqual(m.music, 2)
        let m2 = e.mergeStores(b, a).players["p1"]!
        XCTAssertEqual(m2.tap, true)
    }

    func testMergeKeepsDifferentPeopleApart() {
        var a = e.newStore(today: "2026-12-30"), b = e.newStore(today: "2026-12-30")
        a.players["p1"]!.name = "Kelly"
        b.players["p1"]!.name = "Friend"
        b.players["p1"]!.done["p:1"] = 4
        let m = e.mergeStores(a, b)
        XCTAssertEqual(m.players.count, 2)
        XCTAssertNil(m.players["p1"]!.done["p:1"], "Kelly's player did not take the friend's progress")
        XCTAssertEqual(m.players.values.first { $0.name == "Friend" }!.done["p:1"], 4)
    }

    func testSaveSizeStaysUnderICloudLimit() throws {
        var st = e.newStore(today: "2026-12-30")
        var pl = st.players["p1"]!
        for n in 1...300 { pl.done["p:\(n)"] = 12; pl.star["p:\(n)"] = 1 }
        for n in 1...400 { pl.done["d:2026-01-\(n % 28 + 1):main\(n)"] = 9 }
        for i in 0..<46 { pl.found[String(i)] = "2026-12-01" }
        st.players["p1"] = pl
        XCTAssertLessThan(e.encodeStore(st).count, 200_000, "iCloud's key-value store holds 1 MB in all")
    }
}
