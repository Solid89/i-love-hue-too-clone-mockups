import Foundation
import UIKit
import UserNotifications
import GameKit
import MadderCore

// ---- iCloud

/// Keeps the save in iCloud's key-value store. The game joins what it finds there with what is on the device, never replacing it.
final class CloudSync {
    private let kv = NSUbiquitousKeyValueStore.default
    private let key = "madder.store.v1"
    private var lastPushed: Data?
    /// Called on the main queue when iCloud has a save to join.
    var onRemote: ((Data) -> Void)?
    /// Said in Settings when something stops sync.
    private(set) var problem = ""

    var available: Bool { FileManager.default.ubiquityIdentityToken != nil }

    func start() {
        NotificationCenter.default.addObserver(forName: NSUbiquitousKeyValueStore.didChangeExternallyNotification, object: kv, queue: .main) { [weak self] _ in
            self?.pull()
        }
        kv.synchronize()
        pull()
    }

    func pull() {
        guard available, let d = kv.data(forKey: key) else { return }
        onRemote?(d)
    }

    func push(_ data: Data) {
        guard available, data != lastPushed else { return }
        if data.count > 900_000 {
            problem = "The save is too big for iCloud sync."
            return
        }
        problem = ""
        lastPushed = data
        kv.set(data, forKey: key)
        kv.synchronize()
    }
}

// ---- reminders

/// Local reminders only: nothing leaves the phone, and nothing is sent unless the player turned them on.
final class Notifier {
    func requestAccess(_ done: @escaping (Bool) -> Void) {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert]) { granted, _ in
            DispatchQueue.main.async { done(granted) }
        }
    }

    /// Replaces whatever is waiting with this plan, counted from now, at six in the evening.
    func schedule(_ plan: [PlannedReminder], hour: Int = 18) {
        let center = UNUserNotificationCenter.current()
        center.removePendingNotificationRequests(withIdentifiers: ["madder.1", "madder.3", "madder.7"])
        if plan.isEmpty { return }
        center.getNotificationSettings { settings in
            guard settings.authorizationStatus == .authorized || settings.authorizationStatus == .provisional else { return }
            let cal = Calendar.current
            for r in plan {
                guard let day = cal.date(byAdding: .day, value: r.afterDays, to: Date()) else { continue }
                var dc = cal.dateComponents([.year, .month, .day], from: day)
                dc.hour = hour
                dc.minute = 0
                let content = UNMutableNotificationContent()
                content.title = r.title
                content.body = r.body
                let req = UNNotificationRequest(identifier: "madder.\(r.afterDays)", content: content, trigger: UNCalendarNotificationTrigger(dateMatching: dc, repeats: false))
                center.add(req)
            }
        }
    }
}

// ---- Game Center

/// Signs in to Game Center and reports achievements and scores. The rules for what counts are in MadderCore.
final class GameCenter {
    private let defaults = UserDefaults.standard
    var onChange: ((Bool) -> Void)?
    private(set) var signedIn = false

    func start() {
        GKLocalPlayer.local.authenticateHandler = { [weak self] vc, _ in
            DispatchQueue.main.async {
                if let vc = vc { GameCenter.present(vc) }
                self?.signedIn = GKLocalPlayer.local.isAuthenticated
                self?.onChange?(self?.signedIn ?? false)
            }
        }
    }

    private static func present(_ vc: UIViewController) {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        var top = scenes.flatMap { $0.windows }.first { $0.isKeyWindow }?.rootViewController
        while let next = top?.presentedViewController { top = next }
        top?.present(vc, animated: true)
    }

    func report(_ e: Engine, _ pl: Player) {
        guard signedIn, GKLocalPlayer.local.isAuthenticated else { return }
        let fresh = e.achievements(pl).filter { $0.percent > defaults.double(forKey: "gc.a.\($0.def.id)") }
        if !fresh.isEmpty {
            let items: [GKAchievement] = fresh.map { st in
                let a = GKAchievement(identifier: st.def.id)
                a.percentComplete = st.percent
                a.showsCompletionBanner = true
                return a
            }
            GKAchievement.report(items) { [defaults] error in
                if error == nil { for st in fresh { defaults.set(st.percent, forKey: "gc.a.\(st.def.id)") } }
            }
        }
        for (id, score) in e.leaderboardScores(pl) where score > defaults.integer(forKey: "gc.s.\(id)") {
            GKLeaderboard.submitScore(score, context: 0, player: GKLocalPlayer.local, leaderboardIDs: [id]) { [defaults] error in
                if error == nil { defaults.set(score, forKey: "gc.s.\(id)") }
            }
        }
    }

    func showAchievements() {
        GKAccessPoint.shared.trigger(state: .achievements) {}
    }
}
