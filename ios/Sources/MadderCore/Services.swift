import Foundation

// Rules for the three things that reach outside the game: gentle reminders, iCloud sync and Game Center.
// Only rules live here, so they can be tested without a phone. The app does the talking to Apple.

// ---- Game Center

public enum Metric { case streak, boards, path, stars, pigments, sets, endless, weekends }

public struct AchievementDef {
    public let id: String, name: String, text: String
    public let goal: Int
    public let metric: Metric
}

/// Achievement ids are what App Store Connect needs. Each one fills from 0 to 100 percent as its goal is reached.
public let ACHIEVEMENTS: [AchievementDef] = [
    AchievementDef(id: "madder.first", name: "First board", text: "Finish a board.", goal: 1, metric: .boards),
    AchievementDef(id: "madder.boards100", name: "A hundred boards", text: "Finish 100 boards.", goal: 100, metric: .boards),
    AchievementDef(id: "madder.boards500", name: "Five hundred boards", text: "Finish 500 boards.", goal: 500, metric: .boards),
    AchievementDef(id: "madder.path15", name: "First colors", text: "Finish the first chapter of the path.", goal: 15, metric: .path),
    AchievementDef(id: "madder.path75", name: "A quarter of the way", text: "Finish 75 levels.", goal: 75, metric: .path),
    AchievementDef(id: "madder.path150", name: "Halfway", text: "Finish 150 levels.", goal: 150, metric: .path),
    AchievementDef(id: "madder.path300", name: "The whole path", text: "Finish all 300 levels.", goal: 300, metric: .path),
    AchievementDef(id: "madder.stars10", name: "Ten stars", text: "Earn 10 stars for finishing within the target.", goal: 10, metric: .stars),
    AchievementDef(id: "madder.stars50", name: "Fifty stars", text: "Earn 50 stars.", goal: 50, metric: .stars),
    AchievementDef(id: "madder.stars150", name: "A hundred and fifty stars", text: "Earn 150 stars.", goal: 150, metric: .stars),
    AchievementDef(id: "madder.pigments10", name: "Ten pigments", text: "Find 10 pigments.", goal: 10, metric: .pigments),
    AchievementDef(id: "madder.pigments25", name: "Twenty-five pigments", text: "Find 25 pigments.", goal: 25, metric: .pigments),
    AchievementDef(id: "madder.pigments46", name: "Every pigment", text: "Find all 46 pigments.", goal: 46, metric: .pigments),
    AchievementDef(id: "madder.set1", name: "First set", text: "Finish a pigment set.", goal: 1, metric: .sets),
    AchievementDef(id: "madder.sets9", name: "Every set", text: "Finish all 9 pigment sets.", goal: 9, metric: .sets),
    AchievementDef(id: "madder.weekend1", name: "A weekend", text: "Finish all three boards of a weekend.", goal: 1, metric: .weekends),
    AchievementDef(id: "madder.weekend6", name: "Six weekends", text: "Finish six weekends.", goal: 6, metric: .weekends),
    AchievementDef(id: "madder.streak3", name: "Three days running", text: "Finish a board three days in a row.", goal: 3, metric: .streak),
    AchievementDef(id: "madder.streak7", name: "A week running", text: "Finish a board seven days in a row.", goal: 7, metric: .streak),
    AchievementDef(id: "madder.streak30", name: "A month running", text: "Finish a board thirty days in a row.", goal: 30, metric: .streak),
    AchievementDef(id: "madder.endless25", name: "Endless", text: "Finish 25 endless boards.", goal: 25, metric: .endless),
]

/// Leaderboards worth ranking: they only ever go up.
public let LEADERBOARDS: [(id: String, name: String)] = [
    ("madder.lb.stars", "Stars"),
    ("madder.lb.pigments", "Pigments found"),
    ("madder.lb.endless", "Endless boards"),
]

public struct AchievementState {
    public let def: AchievementDef
    public let value: Int
    public var percent: Double { min(100, Double(value) * 100 / Double(def.goal)) }
    public var done: Bool { value >= def.goal }
}

extension Engine {
    public func value(_ m: Metric, _ pl: Player) -> Int {
        switch m {
        case .streak: return pl.run?.best ?? 0
        case .boards: return pl.done.count + pl.endless
        case .path: return pathDone(pl)
        case .stars: return pl.star.count
        case .pigments: return pl.found.count
        case .sets: return sets.indices.filter { setDone(pl, $0) }.count
        case .endless: return pl.endless
        case .weekends: return weekendsDone(pl)
        }
    }

    public func achievements(_ pl: Player) -> [AchievementState] {
        ACHIEVEMENTS.map { AchievementState(def: $0, value: value($0.metric, pl)) }
    }

    /// Scores for the leaderboards, by id.
    public func leaderboardScores(_ pl: Player) -> [String: Int] {
        ["madder.lb.stars": pl.star.count, "madder.lb.pigments": pl.found.count, "madder.lb.endless": pl.endless]
    }
}

// ---- reminders

public struct PlannedReminder: Equatable {
    public let afterDays: Int
    public let title: String
    public let body: String
}

extension Engine {
    /// The reminders to have waiting, counted from the last time the player played.
    /// At most three, a day, three days and a week out. After that, nothing: no nagging.
    public func reminders(_ pl: Player, today: String) -> [PlannedReminder] {
        if pl.notify != true { return [] }
        let run = streak(pl, today: today)
        let first = run >= 2
            ? PlannedReminder(afterDays: 1, title: "Keep your streak going", body: "You are \(run) days in. One board keeps it.")
            : isOpen(pl, "quick")
            ? PlannedReminder(afterDays: 1, title: "Today’s board is ready", body: "A fresh board is waiting. It only takes a minute.")
            : PlannedReminder(afterDays: 1, title: "Your next level is waiting", body: "Pick up where you left off.")
        let gift = nextGift(pl)
        let second = isOpen(pl, "shelf") && gift > 0
            ? PlannedReminder(afterDays: 3, title: "A pigment is waiting", body: "Level \(gift) is where you find the next one.")
            : PlannedReminder(afterDays: 3, title: "A calm few minutes", body: "Sort a few colors whenever you like.")
        let third = PlannedReminder(afterDays: 7, title: "Still here when you are", body: "Your shelf and your place on the path are kept safe.")
        return [first, second, third]
    }
}

// ---- iCloud

extension Player {
    /// Everything about how the game looks and behaves for this player, as one string. It changes when a setting changes.
    public var settingsSignature: String {
        "\(name)|\(bg)|\(full ?? false)|\(tap ?? false)|\(mute ?? false)|\(music ?? 1)|\(fin ?? 0)|\(lock ?? false)|\(cas ?? false)|\(notify ?? false)|\(mix.shape),\(mix.size),\(mix.cs.map(String.init).joined(separator: ","))"
    }

    mutating func takeSettings(from o: Player) {
        bg = o.bg; full = o.full; tap = o.tap; mute = o.mute; music = o.music; fin = o.fin; lock = o.lock; notify = o.notify
        if o.cas == true { cas = true }
        mix = o.mix; mod = o.mod
    }
}

extension Engine {
    /// Joins a save from iCloud with the one on this device. Nothing is ever taken away: progress is added together,
    /// the newest settings win, and two different people who share a key are kept apart.
    public func mergeStores(_ local: Store, _ remote: Store) -> Store {
        var out = local
        for k in remote.players.keys.sorted() {
            let r = remote.players[k]!
            if var l = out.players[k] {
                if l.name.lowercased() == r.name.lowercased() {
                    mergeInto(&l, r)
                    if (r.mod ?? 0) > (l.mod ?? 0) { l.takeSettings(from: r) }
                    out.players[k] = l
                } else if !out.players.values.contains(where: { $0.name.lowercased() == r.name.lowercased() }) {
                    out.players[nextPlayerKey(out)] = r
                } else if let lk = out.players.first(where: { $0.value.name.lowercased() == r.name.lowercased() })?.key {
                    var l2 = out.players[lk]!
                    mergeInto(&l2, r)
                    out.players[lk] = l2
                }
            } else if let lk = out.players.first(where: { $0.value.name.lowercased() == r.name.lowercased() })?.key {
                var l = out.players[lk]!
                mergeInto(&l, r)
                if (r.mod ?? 0) > (l.mod ?? 0) { l.takeSettings(from: r) }
                out.players[lk] = l
            } else {
                out.players[k] = r
            }
        }
        return out
    }
}

// ---- streak

extension Engine {
    /// Call when a board is finished. Today counts once, however many boards are finished.
    public func playedToday(_ pl: inout Player, today: String) {
        let d = dayNum(today)
        var r = pl.run ?? Streak(last: -1, n: 0, best: 0)
        if r.last == d { return }
        r.n = r.last == d - 1 ? r.n + 1 : 1
        r.last = d
        r.best = max(r.best, r.n)
        pl.run = r
    }

    /// The run now: it holds through today and tomorrow, and is over after that.
    public func streak(_ pl: Player, today: String) -> Int {
        guard let r = pl.run, dayNum(today) - r.last <= 1 else { return 0 }
        return r.n
    }

    /// True when the player has finished a board today, so today's run is safe.
    public func playedOn(_ pl: Player, today: String) -> Bool { pl.run?.last == dayNum(today) }
}

// ---- tutorial cards: only for a genuinely new first
extension Engine {
    private func seenCard(_ pl: Player, _ id: String) -> Bool { pl.seen?[id] == true }
    private func firstOf(_ pl: Player, _ prefix: String) -> Bool { !pl.done.keys.contains { $0.hasPrefix(prefix) } }

    /// A card for a tab the player has just opened, or nil.
    public func cardForTab(_ pl: Player, tab: String) -> String? {
        if tab == "today", !seenCard(pl, "daily"), firstOf(pl, "d:") { return "daily" }
        if tab == "event", !seenCard(pl, "event"), firstOf(pl, "e:"), firstOf(pl, "w:") { return "event" }
        return nil
    }

    /// A card for the moment a board is first finished: the first star, or the first pigment a board gave.
    public func cardForWin(_ pl: Player, _ s: PlaySession) -> String? {
        guard s.done, s.fresh else { return nil }
        if !seenCard(pl, "star"), s.star, pl.star.count == 1 { return "star" }
        if !seenCard(pl, "pigment"), !s.got.isEmpty, pl.found.values.filter({ !$0.isEmpty }).count == s.got.count { return "pigment" }
        return nil
    }

    /// A card when someone has taken twice the target in moves and never asked for help.
    public func cardForStuck(_ pl: Player, _ s: PlaySession) -> String? {
        guard !seenCard(pl, "stuck"), !s.done, s.u == 0, s.k == 0, s.m >= 2 * target(s.b) else { return nil }
        return "stuck"
    }
}
