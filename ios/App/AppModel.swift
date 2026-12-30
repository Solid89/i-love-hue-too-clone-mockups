import SwiftUI
import MadderCore

enum Tab: String, CaseIterable {
    case path, today, event, shelf, mix, you
    var title: String {
        switch self {
        case .path: return "Path"
        case .today: return "Today"
        case .event: return "Event"
        case .shelf: return "Shelf"
        case .mix: return "Mix"
        case .you: return "You"
        }
    }
}
enum ShelfTab { case pigs, sets, gallery }

@MainActor
final class AppModel: ObservableObject {
    let e: Engine
    @Published var store: Store
    @Published var today: String
    @Published var tab: Tab = .path
    @Published var session: PlaySession?
    @Published var flash = ""
    @Published var shelfAt: Int?
    @Published var shelfTab: ShelfTab = .pigs
    /// Which corner of the mixer the next pigment goes to.
    @Published var corner = 0
    @Published var peek = false
    /// Bumps each time a board opens, so the board view starts fresh.
    @Published var openCount = 0
    var previews: [String: [Int]] = [:]
    /// A swap the board should animate, caused by Undo or Place one.
    struct Flight: Equatable { var n: Int; var a: Int; var b: Int }
    @Published var flight: Flight?
    private var flightCount = 0
    private func fly(_ q: (Int, Int)) { flightCount += 1; flight = Flight(n: flightCount, a: q.0, b: q.1) }
    let sound = SoundPlayer()
    private let fileURL: URL
    private var lookTask: Task<Void, Never>?
    var canSave = true

    init() {
        let engine = Engine()
        e = engine
        let dir = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        fileURL = dir.appendingPathComponent("madder.json")
        let t = dayKey()
        today = t
        store = engine.decodeStore(try? Data(contentsOf: fileURL), today: t)
        var p = store.players[store.cur]!
        engine.tidy(&p, t)
        store.players[store.cur] = p
        save()
        applyAudio()
    }

    /// Runs something on the main actor a little later.
    private func after(_ seconds: Double, _ block: @escaping @MainActor () -> Void) {
        Task { @MainActor in
            try? await Task.sleep(nanoseconds: UInt64(seconds * 1_000_000_000))
            block()
        }
    }

    // ---- the player

    var pl: Player {
        get { store.players[store.cur] ?? e.newPlayer(name: "Me", today: today) }
        set { store.players[store.cur] = newValue; save() }
    }

    func save() {
        let data = e.encodeStore(store)
        do { try data.write(to: fileURL, options: .atomic) } catch { canSave = false }
    }

    func tabOpen(_ t: Tab) -> Bool { e.tabOpen(pl, t.rawValue) }
    var openTabs: [Tab] { Tab.allCases.filter { tabOpen($0) } }

    // ---- days

    func refreshDay() {
        let k = dayKey()
        if k != today {
            today = k
            var p = pl
            e.tidy(&p, today)
            pl = p
        }
    }

    // ---- boards

    /// The picture a board shows before it is opened.
    func look(_ id: String) -> [Int]? { e.lookOf(pl, id, previews: &previews) }

    func open(_ id: String, again: Bool = false) {
        lookTask?.cancel()
        var p = pl
        let s = e.openBoard(&p, id, again: again, preview: previews[id])
        previews[id] = nil
        pl = p
        peek = false
        openCount += 1
        session = s
        if s.showing { startLook(s) }
    }

    func again() { if let s = session { open(s.b.id, again: true) } }

    func close() {
        lookTask?.cancel()
        session = nil
        peek = false
    }

    private func startLook(_ s: PlaySession) {
        let secs = e.lookSeconds(s)
        lookTask = Task { [weak self] in
            try? await Task.sleep(nanoseconds: UInt64(secs * 1_000_000_000))
            if Task.isCancelled { return }
            self?.endLook()
        }
    }

    func endLook() {
        guard var s = session, s.showing else { return }
        lookTask?.cancel()
        e.endLook(&s)
        session = s
    }

    func setPeek(_ on: Bool) {
        guard var s = session, !s.done, !s.showing, peek != on else { return }
        peek = on
        if on { e.peeked(&s); session = s }
    }

    /// Swaps two spots. The sounds and the buzz are part of it; the picture is the board view's job.
    @discardableResult
    func swap(_ a: Int, _ b: Int, helped: Bool = false) -> SwapResult {
        guard var s = session else { return .ignored }
        var p = pl
        let r = e.swap(&s, &p, a, b, helped: helped, today: today)
        if r == .ignored { return r }
        session = s
        pl = p
        let l = s.b.labs[s.p[b]][0]
        if r == .solved {
            sound.note(lightness: l, volume: 0.026, right: false, after: 0.16)
            Haptics.land()
            let star = s.star
            let board = s.b
            after(0.8) { [weak self] in
                self?.sound.fanfare(board: board, star: star)
                Haptics.win()
            }
        } else {
            sound.note(lightness: l, volume: 0.026, right: e.stuck(s, b), after: 0.16)
            Haptics.land()
        }
        return r
    }

    @discardableResult
    func undo() -> (Int, Int)? {
        guard var s = session else { return nil }
        var p = pl
        guard let q = e.undo(&s, &p, today: today) else { return nil }
        session = s
        pl = p
        sound.note(lightness: s.b.labs[s.p[q.0]][0], volume: 0.02, right: false, after: 0.16)
        fly(q)
        return q
    }

    @discardableResult
    func place() -> (Int, Int)? {
        guard var s = session else { return nil }
        var p = pl
        guard let q = e.place(&s, &p, today: today) else { return nil }
        // place() already moved the tiles; the session it changed is the one we keep
        session = s
        pl = p
        let l = s.b.labs[s.p[q.1]][0]
        if s.done {
            let star = s.star, board = s.b
            after(0.8) { [weak self] in
                self?.sound.fanfare(board: board, star: star)
                Haptics.win()
            }
        } else {
            sound.note(lightness: l, volume: 0.026, right: false, after: 0.16)
        }
        Haptics.land()
        fly(q)
        return q
    }

    // ---- settings

    func applyAudio() {
        sound.muted = pl.mute == true
        sound.setMusic(level: pl.music ?? 1, active: true)
    }
    func pauseAudio() { sound.setMusic(level: pl.music ?? 1, active: false) }

    func update(_ change: (inout Player) -> Void) {
        var p = pl
        change(&p)
        pl = p
        session?.lockOn = p.lock == true
    }

    func switchPlayer(_ key: String) {
        guard store.players[key] != nil else { return }
        store.cur = key
        shelfAt = nil
        previews = [:]
        save()
        applyAudio()
    }

    func addPlayer(_ name: String) {
        let key = e.nextPlayerKey(store)
        store.players[key] = e.newPlayer(name: name, today: today)
        store.cur = key
        shelfAt = nil
        previews = [:]
        save()
        applyAudio()
    }
}
