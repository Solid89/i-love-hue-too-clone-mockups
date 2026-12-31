import SwiftUI
import MadderCore
import UIKit

struct YouView: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme
    @State private var name = ""
    @State private var code = ""
    @State private var note = ""
    @State private var showHow = false

    var body: some View {
        let e = m.e
        let pl = m.pl
        let n = pl.done.count + pl.endless
        let ids = m.store.players.keys.sorted { (Int($0.dropFirst()) ?? 0) < (Int($1.dropFirst()) ?? 0) }
        let wk = e.weekendsDone(pl)

        Screen(left: {
            Title(text: pl.name, size: 36)
            Body(text: "\(n) board\(n == 1 ? "" : "s") finished, \(pl.found.count) of \(e.pigments.count) pigments found", bold: true)
            if !note.isEmpty { Body(text: note, bold: true) }
            if !m.canSave { Body(text: "This device would not let the game save. Your progress may be lost when you close it.", bold: true) }

            NoteCard {
                Heading(text: "How to play")
                Body(text: "The goal, the controls, stars, pigments and everything else, in short.", size: 15)
                PillButton(title: "How to play", filled: true) { showHow = true }
            }
            NoteCard {
                Heading(text: "Moving tiles")
                Chips(items: ["Drag", "Tap"], selected: pl.tap == true ? 1 : 0) { i in m.update { $0.tap = i == 1 } }
                Body(text: pl.tap == true ? "Tap one tile, then another, to swap them." : "Drag a tile onto another to swap them.", size: 15)
            }
            NoteCard {
                Heading(text: "Casual mode")
                Chips(items: ["Off", "On"], selected: pl.lock == true ? 0 : 1) { i in m.update { $0.lock = i == 0 } }
                Body(text: casualText(pl.lock == true), size: 15)
            }
            NoteCard {
                Heading(text: "Reminders")
                Chips(items: ["Off", "On"], selected: pl.notify == true ? 1 : 0) { i in m.setNotify(i == 1) }
                Body(text: pl.notify == true ? "A quiet reminder a day, three days and a week after you last played, at six in the evening. Then nothing more until you play again." : "Off. Turn it on for a few gentle reminders when you have been away. They stay on this device.", size: 15)
                if m.notifyDenied { Body(text: "Notifications are off for Madder in iOS Settings. Turn them on there, then try again.", bold: true, size: 15) }
            }
            NoteCard {
                Heading(text: "Sound")
                Chips(items: ["Tile sounds on", "Tile sounds off"], selected: pl.mute == true ? 1 : 0) { i in
                    m.update { $0.mute = i == 1 }
                    m.applyAudio()
                }
                Body(text: "Music", bold: true, size: 16)
                Chips(items: ["Off", "Soft", "Fuller"], selected: pl.music ?? 1) { i in
                    m.update { $0.music = i }
                    m.applyAudio()
                }
            }
            NoteCard {
                Heading(text: "Board size")
                Chips(items: ["Matched to me", "Full size"], selected: pl.full == true ? 1 : 0) { i in m.update { $0.full = i == 1 } }
                Body(text: pl.full == true ? "Daily, weekend and mixed boards always start with every tile to sort." : "Daily, weekend and mixed boards start with fewer tiles to sort, to match how far you are.", size: 15)
            }
            NoteCard {
                Heading(text: "Finish")
                Body(text: "How a finished board shines. More open as you finish weekend boards.", size: 15)
                Chips(items: FINISHES.indices.map { e.finOpen(pl, $0) ? FINISHES[$0].name : "\(FINISHES[$0].name) (\(max(0, FINISHES[$0].weekends - wk)) more)" }, selected: e.finOpen(pl, pl.fin ?? 0) ? (pl.fin ?? 0) : 0) { i in
                    if e.finOpen(pl, i) { m.update { $0.fin = i } }
                }
            }
        }, right: {
            NoteCard {
                Heading(text: "Players on this device")
                Body(text: "Each player has their own shelf and boards. Someone with their own phone doesn’t need to be added here.", size: 15)
                ForEach(ids, id: \.self) { k in
                    let p = m.store.players[k]!
                    Button(action: { m.switchPlayer(k) }) {
                        HStack {
                            Text(p.name).font(.mad(17, .semibold)).foregroundColor(theme.ink)
                            Spacer()
                            Text("\(p.found.count) pigments").font(.mad(15)).foregroundColor(theme.sub)
                        }
                        .padding(.horizontal, 14).frame(minHeight: 48)
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(theme.ink, lineWidth: k == m.store.cur ? 3 : 1.2))
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(k == m.store.cur ? .isSelected : [])
                }
                TextField("Name", text: $name)
                    .font(.mad(17)).padding(12)
                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(theme.line, lineWidth: 1.5))
                    .foregroundColor(theme.ink)
                    .submitLabel(.done)
                HStack(spacing: 10) {
                    PillButton(title: "Rename \(pl.name)", small: true, enabled: !trimmed.isEmpty) {
                        m.update { $0.name = trimmed }
                        name = ""
                    }
                    PillButton(title: "Add player", small: true, enabled: !trimmed.isEmpty) {
                        let n = trimmed
                        m.addPlayer(n)
                        note = "\(n) is playing now."
                        name = ""
                    }
                }
            }
            if pl.open != true {
                NoteCard {
                    Heading(text: "Skip the path")
                    Body(text: "Daily boards, events, the shelf and the mixer open as you finish levels. You can open them all now and still play the path.", size: 15)
                    PillButton(title: "Open everything", small: true) {
                        m.update { $0.open = true }
                        note = "Everything is open."
                    }
                }
            }
            NoteCard {
                Heading(text: "Move or back up progress")
                Body(text: "Progress lives on this device only. Copy your code and keep it somewhere safe, or load it on another phone. Loading adds to what is there and never removes anything.", size: 15)
                PillButton(title: "Copy my code", small: true) {
                    UIPasteboard.general.string = e.packCode(pl)
                    note = "Your code is copied."
                }
                Text("Load a code").font(.mad(16, .semibold)).foregroundColor(theme.ink)
                TextEditor(text: $code)
                    .font(.mad(14)).frame(height: 90)
                    .scrollContentBackground(.hidden)
                    .padding(6)
                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(theme.line, lineWidth: 1.5))
                    .foregroundColor(theme.ink)
                    .autocorrectionDisabled(true)
                    .textInputAutocapitalization(.never)
                HStack(spacing: 10) {
                    PillButton(title: "Paste", small: true) { code = UIPasteboard.general.string ?? code }
                    PillButton(title: "Load into \(pl.name)", small: true, enabled: !code.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty) { load() }
                }
            }
            NoteCard {
                Heading(text: "iCloud")
                Body(text: m.cloud.available ? "Your progress and settings follow you to your other iPhone and iPad signed in to the same iCloud account. Nothing is ever replaced: progress from each device is added together." : "Signed out of iCloud, so progress stays on this device. Sign in under iOS Settings to sync.", size: 15)
                if !m.cloud.problem.isEmpty { Body(text: m.cloud.problem, bold: true, size: 15) }
            }
            NoteCard {
                Heading(text: "Game Center")
                let list = e.achievements(pl)
                Body(text: "\(list.filter { $0.done }.count) of \(list.count) achievements. " + (m.gcSignedIn ? "Signed in to Game Center." : "Not signed in to Game Center."), size: 15)
                if m.gcSignedIn { PillButton(title: "Show in Game Center", small: true) { m.gameCenter.showAchievements() } }
                if m.tabOpen(.shelf) { PillButton(title: "See all awards", small: true) { m.shelfTab = .awards; m.tab = .shelf } }
            }
            NoteCard {
                Heading(text: "Privacy and support")
                Link("Privacy", destination: URL(string: "https://solid89.github.io/i-love-hue-too-clone-mockups/privacy.html")!)
                    .font(.mad(17, .semibold)).foregroundColor(theme.ink)
                Link("Support", destination: URL(string: "https://solid89.github.io/i-love-hue-too-clone-mockups/support.html")!)
                    .font(.mad(17, .semibold)).foregroundColor(theme.ink)
            }
            Body(text: "Madder keeps your progress on your devices. It is not sent anywhere except your own iCloud and Game Center, if you use them.", size: 14)
        })
        .sheet(isPresented: $showHow) { HowToView().environment(\.theme, theme) }
    }

    private var trimmed: String { String(name.trimmingCharacters(in: .whitespacesAndNewlines).prefix(24)) }

    private func load() {
        do {
            let other = try m.e.readCode(code)
            var added = 0
            m.update { added = m.e.mergeInto(&$0, other) }
            code = ""
            note = added > 0 ? "Added \(added) from the code." : "Nothing new in that code."
        } catch {
            note = "That doesn’t look like a Madder code."
        }
    }
}

func casualText(_ locking: Bool) -> String {
    locking
        ? "Casual mode is off. On early boards, a tile you move into the right place gets a dot and stays there."
        : "Casual mode is on. A tile you move into the right place stays free to move again, with no dot and nothing to show it is right. Turn it off if you want correct tiles to lock in place."
}
