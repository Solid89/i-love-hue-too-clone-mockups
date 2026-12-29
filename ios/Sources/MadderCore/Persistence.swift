import Foundation

extension Engine {
    public func newStore(today: String) -> Store { Store(players: ["p1": newPlayer(name: "Me", today: today)], cur: "p1") }

    /// Reads the saved file. Anything missing or damaged becomes a fresh start; a web game save opens as it is.
    public func decodeStore(_ data: Data?, today: String) -> Store {
        guard let data = data, var s = try? JSONDecoder().decode(Store.self, from: data), s.players[s.cur] != nil else { return newStore(today: today) }
        for k in s.players.keys {
            var p = s.players[k]!
            // Players from before the path existed keep everything they already had open.
            if p.open == nil { p.open = !p.done.isEmpty }
            if p.since.isEmpty { p.since = today }
            if p.mix.cs.count != 4 { p.mix.cs = [1, 3, 0, 2].map { starters[$0] } }
            upgrade(&p)
            s.players[k] = p
        }
        return s
    }

    public func encodeStore(_ s: Store) -> Data {
        let enc = JSONEncoder()
        enc.outputFormatting = [.sortedKeys, .withoutEscapingSlashes]
        return (try? enc.encode(s)) ?? Data()
    }

    /// A key for a new player added on this device.
    public func nextPlayerKey(_ s: Store) -> String { var k = 2; while s.players["p\(k)"] != nil { k += 1 }; return "p\(k)" }
}
