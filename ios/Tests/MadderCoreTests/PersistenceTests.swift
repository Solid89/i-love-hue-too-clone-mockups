import XCTest
@testable import MadderCore

final class PersistenceTests: XCTestCase {
    let e = ParityTests.engine

    func testRoundTripKeepsEverything() {
        var s = e.newStore(today: "2026-12-26")
        var pl = s.players["p1"]!
        var play = e.openBoard(&pl, "p:1")
        e.swap(&play, &pl, play.p.indices.first { !e.stuck(play, $0) }!, play.p.indices.last { !e.stuck(play, $0) }!, today: "2026-12-26")
        pl.tap = true; pl.music = 2; pl.bg = 3; pl.fin = 1
        s.players["p1"] = pl
        s.players["p2"] = e.newPlayer(name: "Friend", today: "2026-12-27")
        let back = e.decodeStore(e.encodeStore(s), today: "2026-12-28")
        var expected = pl; if expected.open == nil { expected.open = !pl.done.isEmpty }
        XCTAssertEqual(back.players["p1"], expected); XCTAssertEqual(back.players["p2"]?.name, "Friend"); XCTAssertEqual(back.cur, "p1")
        XCTAssertEqual(e.nextPlayerKey(back), "p3")
    }

    func testDamagedFilesStartFresh() {
        for bad in [nil, Data(), Data("nonsense".utf8), Data("{\"players\":{},\"cur\":\"p1\"}".utf8), Data("{\"players\":{\"p1\":{}},\"cur\":\"zz\"}".utf8)] {
            let s = e.decodeStore(bad, today: "2026-12-28")
            XCTAssertEqual(s.cur, "p1"); XCTAssertEqual(s.players["p1"]?.found.count, 4); XCTAssertEqual(s.players["p1"]?.since, "2026-12-28")
        }
    }

    /// The web game's own save (localStorage "madder:v1") opens here: same keys, same meaning.
    func testWebSaveOpens() throws {
        let web = """
        {"players":{"p1":{"name":"Me","pv":1,"since":"2026-12-23","found":{"0":"","2":"","8":"2026-12-24"},"done":{"p:1":4,"p:2":5,"p:3":6,"d:2026-12-24:quick":9},
        "prog":{"p:9":{"p":[0,1],"m":2,"d":20800,"u":0,"k":0}},"mix":{"shape":"seed","cs":[1,3,0,2]},"bg":0,"tap":true}},"cur":"p1"}
        """
        let s = e.decodeStore(Data(web.utf8), today: "2026-12-29")
        let p = s.players["p1"]!
        XCTAssertEqual(p.found.count, 3); XCTAssertEqual(p.done["p:2"], 5); XCTAssertEqual(p.tap, true)
        XCTAssertEqual(p.mix.size, 0, "older saves had no mix size")
        XCTAssertEqual(p.open, true, "a player who had finished boards keeps everything open")
        XCTAssertEqual(p.pv, 2, "upgraded from the 60-level path")
        XCTAssertNil(p.prog["p:9"], "old path progress is dropped, as on the web")
        XCTAssertEqual(p.had?["shelf"], 1)
        XCTAssertEqual(p.mix.cs, [1, 3, 0, 2])
    }
}
