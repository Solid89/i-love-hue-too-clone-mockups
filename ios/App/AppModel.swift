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
enum ShelfTab { case pigs, sets, awards, gallery }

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
    /// A tutorial card waiting for the player to tap Got it.
    @Published var card: String?
    /// Bumps each time a board opens, so the board view starts fresh.
    @Published var openCount = 0
    var previews: [String: [Int]] = [:]
    /// A swap the board should animate, caused by Undo or Place one.
    struct Flight: Equatable { var n: Int; var a: Int; var b: Int }
    @Published var flight: Flight?
    private var flightCount = 0
    private func fly(_ q: (Int, Int)) { flightCount += 1; flight = Flight(n: flightCount, a: q.0, b: q.1) }
    let sound = SoundPlayer()
    let cloud = CloudSync()
    let notifier = Notifier()
    let gameCenter = GameCenter()
    @Published var gcSignedIn = false
    @Published var notifyDenied = false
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
        cloud.onRemote = { [weak self] data in Task { @MainActor in self?.receive(data) } }
        cloud.start()
        gameCenter.onChange = { [weak self] on in Task { @MainActor in self?.gcSignedIn = on; self?.reportGameCenter() } }
        gameCenter.start()
        refreshReminders()
    }

    /// Joins a save from iCloud with this one.
    private func receive(_ data: Data) {
        let remote = e.decodeStore(data, today: today)
        let joined = e.mergeStores(store, remote)
        if e.encodeStore(joined) == e.encodeStore(store) { return }
        let cur = store.cur
        store = joined
        store.cur = joined.players[cur] != nil ? cur : joined.players.keys.sorted().first!
        previews = [:]
        save()
        applyAudio()
        refreshReminders()
        reportGameCenter()
    }

    func reportGameCenter() { gameCenter.report(e, pl) }

    /// Puts the reminders in line with the setting, counted from now.
    func refreshReminders() { notifier.schedule(e.reminders(pl, today: today)) }

    func setNotify(_ on: Bool) {
        notifyDenied = false
        if !on {
            update { $0.notify = false }
            refreshReminders()
            return
        }
        notifier.requestAccess { [weak self] granted in
            Task { @MainActor in
                guard let self = self else { return }
                self.update { $0.notify = granted }
                self.notifyDenied = !granted
                self.refreshReminders()
            }
        }
    }

    // ---- awards and streak

    func awardIDs(_ p: Player) -> Set<String> { Set(e.achievements(p).filter { $0.done }.map { $0.def.id }) }

    /// Adds a line to the win panel for each achievement the board just earned.
    private func addAwardNews(_ s: inout PlaySession, _ p: Player, _ had: Set<String>) {
        for a in e.achievements(p) where a.done && !had.contains(a.def.id) { s.news.append("Achievement: \(a.def.name)") }
    }

    var streak: Int { e.streak(pl, today: today) }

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
        cloud.push(data)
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
        if on { e.peeked(&s); session = s; markStuckSeen() }
    }

    // ---- tutorial cards. Each shows once, and only for a first the player has not had yet.

    func showCard(_ id: String) { if card == nil { card = id } }
    func dismissCard() {
        guard let id = card else { return }
        card = nil
        update { var s = $0.seen ?? [:]; s[id] = true; $0.seen = s }
    }
    func coachTab(_ t: Tab) { if let id = e.cardForTab(pl, tab: t.rawValue) { showCard(id) } }
    private func coachWin() {
        after(1.6) { [weak self] in
            guard let self = self, let s = self.session, let id = self.e.cardForWin(self.pl, s) else { return }
            self.showCard(id)
        }
    }
    private func coachStuck() {
        after(0.7) { [weak self] in
            guard let self = self, let s = self.session, let id = self.e.cardForStuck(self.pl, s) else { return }
            self.showCard(id)
        }
    }
    /// Someone who has used Peek or Place one already knows about them.
    private func markStuckSeen() {
        if pl.seen?["stuck"] == true { return }
        update { var s = $0.seen ?? [:]; s["stuck"] = true; $0.seen = s }
    }

    /// Swaps two spots. The sounds and the buzz are part of it; the picture is the board view's job.
    @discardableResult
    func swap(_ a: Int, _ b: Int, helped: Bool = false) -> SwapResult {
        guard var s = session else { return .ignored }
        var p = pl
        let had = awardIDs(p)
        let r = e.swap(&s, &p, a, b, helped: helped, today: today)
        if r == .ignored { return r }
        if r == .solved { addAwardNews(&s, p, had) }
        session = s
        pl = p
        let l = s.b.labs[s.p[b]][0]
        if r == .solved {
            reportGameCenter()
            sound.note(lightness: l, volume: 0.026, right: false, after: 0.16)
            Haptics.land()
            let star = s.star
            let board = s.b
            after(0.8) { [weak self] in
                self?.sound.fanfare(board: board, star: star)
                Haptics.win()
            }
            coachWin()
        } else {
            sound.note(lightness: l, volume: 0.026, right: e.stuck(s, b), after: 0.16)
            Haptics.land()
            coachStuck()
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
        let had = awardIDs(p)
        guard let q = e.place(&s, &p, today: today) else { return nil }
        markStuckSeen()
        if s.done { addAwardNews(&s, p, had) }
        // place() already moved the tiles; the session it changed is the one we keep
        session = s
        pl = p
        let l = s.b.labs[s.p[q.1]][0]
        if s.done {
            reportGameCenter()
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
        let before = p.settingsSignature
        change(&p)
        if p.settingsSignature != before { p.mod = Date().timeIntervalSince1970 }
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
