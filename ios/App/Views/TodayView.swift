import SwiftUI
import MadderCore

func longDay(_ k: String) -> String { dateText(k).replacingOccurrences(of: ", ", with: " ") }

struct TodayView: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme

    var body: some View {
        let e = m.e
        let pl = m.pl
        let today = m.today
        let hs = e.heroSize(pl)
        let id = "d:\(today):\(hs)"
        let b = e.myBoard(pl, id)
        let done = pl.done[id] != nil
        let ev = e.eventState(today)
        let more = e.spare(pl) > 0
        let parts = dateText(today).components(separatedBy: ", ")
        let rest = ["quick", "long"].filter { $0 != hs && e.isOpen(pl, $0) }
        let allDone = ["quick", "main", "long"].allSatisfy { pl.done["d:\(today):\($0)"] != nil }
        let days = earlierDays(since: pl.since, today: today)

        Screen(left: {
            Title(text: (parts.first ?? "") + ",\n" + (parts.count > 1 ? parts[1] : ""), size: 36)
            streakLine(pl)
            Button(action: { m.open(id) }) { AutoMosaic(board: b, perm: m.look(id)).frame(height: 300) }
                .buttonStyle(.plain)
                .accessibilityLabel("Open today's board")
            PillButton(title: done ? "See today’s board" : (pl.prog[id] != nil ? "Continue" : "Play today’s board"), filled: true) { m.open(id) }
            Body(text: allDone ? "You finished all of today’s boards. New ones arrive at midnight." : done ? "New boards arrive at midnight." : "\(e.room(b)) tiles to sort\(pl.full == true ? "" : ", matched to your level").")
            if more {
                JarView(filled: pl.jar)
                Body(text: "Pigment jar: \(pl.jar) of \(JAR). Each daily, weekend or endless board adds one. Fill it to find a pigment.", size: 15)
            } else if !e.hidden(pl).isEmpty {
                Body(text: "The rest of your pigments are waiting on the path.")
            }
            Body(text: b.note)
            if let names = b.names {
                FlowLayout(spacing: 8) {
                    ForEach(names, id: \.self) { i in
                        HStack(spacing: 8) {
                            Dot(color: e.pigments[i].h, size: 20)
                            Text(e.pigments[i].n).font(.mad(15, .medium)).foregroundColor(theme.ink)
                        }
                        .padding(.horizontal, 12).frame(minHeight: 36)
                        .overlay(Capsule().stroke(theme.line, lineWidth: 1.5))
                    }
                }
            }
            if !rest.isEmpty {
                HStack(alignment: .top, spacing: 12) {
                    ForEach(rest, id: \.self) { s in
                        let i = "d:\(today):\(s)"
                        MiniBoard(id: i, label: s == "quick" ? "Quick" : "Long", sub: pl.done[i] != nil ? "Done" : "\(e.room(e.myBoard(pl, i))) to sort")
                    }
                }
            }
            if !e.isOpen(pl, "long") {
                Body(text: hs == "quick" ? "The main daily board opens after level \(OPENS["main"]!) on the path." : "The long daily board opens after level \(OPENS["long"]!) on the path.")
            }
        }, right: {
            if !days.isEmpty {
                Heading(text: "Earlier this week")
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(alignment: .top, spacing: 12) {
                        ForEach(days.reversed(), id: \.self) { k in
                            MiniBoard(id: "d:\(k):\(hs)", label: shortDay(k)).frame(width: 96)
                        }
                    }
                }
            }
            if m.tabOpen(.event) {
                weekendCard(pl)
                Button(action: { m.tab = .event }) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(ev.e.name).font(.mad(20, .bold)).foregroundColor(.white)
                        Text(ev.live ? "\(e.eventCount(pl, ev.e, String(ev.year))) of 12 finished. Ends \(dateText(ev.ends, weekday: false))." : "Starts \(dateText(numKey(ev.start), weekday: false)).")
                            .font(.mad(16)).foregroundColor(Color(hex: "#cfd0e6"))
                    }
                    .frame(maxWidth: .infinity, alignment: .leading).padding(.horizontal, 18).padding(.vertical, 14)
                    .background(RoundedRectangle(cornerRadius: 16).fill(Color(hex: "#14152a")))
                }
                .buttonStyle(.plain)
            }
        })
    }

    @ViewBuilder
    private func streakLine(_ pl: Player) -> some View {
        let n = m.e.streak(pl, today: m.today)
        let safe = m.e.playedOn(pl, today: m.today)
        if n > 0 {
            HStack(spacing: 10) {
                Text("\(n)").font(.mad(28, .bold)).foregroundColor(.white)
                    .frame(minWidth: 56, minHeight: 42).padding(.horizontal, 16)
                    .background(Capsule().fill(Color(hex: "#161616")))
                    .overlay(Capsule().stroke(Color.white, lineWidth: 2))
                Text(safe ? "day streak. Today is done." : "day streak. Finish a board today to keep it.")
                    .font(.mad(16, .semibold)).foregroundColor(theme.ink)
            }
            .accessibilityElement(children: .combine)
            .accessibilityLabel("\(n) day streak. \(safe ? "Today is done." : "Finish a board today to keep it.")")
        }
    }

    private func earlierDays(since: String, today: String) -> [String] {
        let from = max(dayNum(since), dayNum(today) - 7)
        let to = dayNum(today)
        if from >= to { return [] }
        return (from..<to).map { numKey($0) }
    }

    private func shortDay(_ k: String) -> String {
        let t = dateText(k)   // "Thursday, 24 December"
        let p = t.components(separatedBy: ", ")
        let day = (p.first ?? "").prefix(3)
        let num = (p.count > 1 ? p[1] : "").components(separatedBy: " ").first ?? ""
        return "\(day) \(num)"
    }

    @ViewBuilder
    private func weekendCard(_ pl: Player) -> some View {
        let w = m.e.weekendState(m.today)
        let c = m.e.weekendCount(pl, w)
        let name = TWISTS[w.tw]?.name ?? ""
        Button(action: { m.tab = .event }) {
            VStack(alignment: .leading, spacing: 4) {
                Text("Weekend: \(name)").font(.mad(20, .bold)).foregroundColor(.white)
                Text(w.live ? (c == 3 ? "All three finished." : "\(c) of 3 finished. Ends \(longDay(w.sun)).") : "Starts \(longDay(w.sat)).")
                    .font(.mad(16)).foregroundColor(Color(hex: "#f0ddd6"))
            }
            .frame(maxWidth: .infinity, alignment: .leading).padding(.horizontal, 18).padding(.vertical, 14)
            .background(RoundedRectangle(cornerRadius: 16).fill(Color(hex: "#4b2d26")))
        }
        .buttonStyle(.plain)
    }
}
