import SwiftUI
import MadderCore

struct PathView: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme
    @State private var chapOpen: Int? = nil

    private let what: [String: String] = ["shelf": "your shelf", "mix": "the mixer", "quick": "daily boards", "event": "seasonal events", "main": "the main daily board", "long": "the long daily board"]

    var body: some View {
        let e = m.e
        let pl = m.pl
        let d = e.pathDone(pl)
        let all = d >= LAST
        let n = all ? LAST : d + 1
        let id = all ? "n:\(pl.endless + 1)" : "p:\(n)"
        let b = e.myBoard(pl, id)
        let ch = e.levels[n - 1].ch
        let stars = pl.star.count
        let locked = lockedFeatures(pl)
        let gift = e.nextGift(pl)

        Screen(left: {
            Title(text: b.title)
            Body(text: all ? "You finished all \(LAST) levels." : "\(CHAPTERS[ch].name), \(d) of \(LAST) levels finished", bold: true, size: 18)
            if stars > 0 {
                HStack(spacing: 6) {
                    StarIcon()
                    Text("\(stars) star\(stars == 1 ? "" : "s") for finishing within the target").font(.mad(17)).foregroundColor(theme.sub)
                }
            }
            Button(action: { m.open(id) }) {
                AutoMosaic(board: b, perm: m.look(id))
                    .frame(height: 300)
            }
            .buttonStyle(.plain)
            .accessibilityLabel("Play \(b.title)")
            PillButton(title: pl.prog[id] != nil ? "Continue" : (d > 0 || all ? "Play \(b.title.lowercased())" : "Start"), filled: true) { m.open(id) }
            if !all && e.endlessOpen(pl) {
                PillButton(title: "Play endless \(pl.endless + 1)") { m.open("n:\(pl.endless + 1)") }
            }
            if let first = locked.first, let w = what[first.key] {
                Body(text: "Finish level \(first.value) to open \(w).")
            }
            if e.isOpen(pl, "shelf") && gift > 0 {
                Body(text: "Your next pigment on the path is at level \(gift).")
            }
        }, right: {
            ForEach(0..<CHAPTERS.count, id: \.self) { k in
                chapter(k, current: ch, doneCount: d, pl: pl)
            }
            if !e.endlessOpen(pl) {
                HStack(spacing: 12) {
                    Circle().stroke(theme.line, lineWidth: 2).frame(width: 18, height: 18)
                    Text("Endless").font(.mad(18, .semibold)).foregroundColor(theme.sub)
                    Spacer()
                    Text("After level \(LAST)").font(.mad(16)).foregroundColor(theme.sub)
                }
                .frame(minHeight: 50)
            }
        })
    }

    private func lockedFeatures(_ pl: Player) -> [(key: String, value: Int)] {
        if pl.open == true { return [] }
        return OPENS.filter { !m.e.isOpen(pl, $0.key) }.sorted { $0.value < $1.value }
    }

    @ViewBuilder
    private func chapter(_ k: Int, current ch: Int, doneCount d: Int, pl: Player) -> some View {
        let c = CHAPTERS[k]
        let first = k * PER + 1
        let fin = (0..<PER).filter { pl.done["p:\(first + $0)"] != nil }.count
        let at = chapOpen ?? ch
        let on = k == at && k <= ch
        let isLocked = k > ch
        VStack(alignment: .leading, spacing: 10) {
            Divider().background(theme.line)
            Button(action: { chapOpen = (k == at) ? -1 : k }) {
                HStack(spacing: 12) {
                    Circle().fill(isLocked ? Color.clear : Color(hex: c.stops[0])).overlay(Circle().stroke(theme.line, lineWidth: isLocked ? 2 : 0)).frame(width: 18, height: 18)
                    Text(c.name).font(.mad(18, .semibold)).foregroundColor(isLocked ? theme.sub : theme.ink)
                    Spacer()
                    Text(isLocked ? "Levels \(first) to \(first + PER - 1)" : "\(fin) of \(PER)").font(.mad(16)).foregroundColor(theme.sub)
                }
                .frame(minHeight: 44)
            }
            .buttonStyle(.plain)
            .disabled(isLocked)
            .accessibilityValue(on ? "expanded" : "collapsed")
            if on { trail(k, chapter: c, first: first, doneCount: d, pl: pl) }
        }
    }

    private func trail(_ k: Int, chapter c: Chapter, first: Int, doneCount d: Int, pl: Player) -> some View {
        VStack(spacing: 12) {
            ForEach(0..<3, id: \.self) { row in
                HStack {
                    ForEach(0..<5, id: \.self) { col in
                        let i = row * 5 + (row % 2 == 0 ? col : 4 - col)
                        cell(level: first + i, index: i, chapter: c, doneCount: d, pl: pl)
                        if col < 4 { Spacer(minLength: 0) }
                    }
                }
            }
        }
        .padding(.vertical, 6)
    }

    private func cell(level n: Int, index i: Int, chapter c: Chapter, doneCount d: Int, pl: Player) -> some View {
        let done = pl.done["p:\(n)"] != nil
        let now = n == d + 1
        let col = hex(ramp(c.stops, Double(i) / Double(PER - 1)))
        let light = lab(col)[0] > 0.66
        let starred = pl.star["p:\(n)"] != nil
        return Button(action: { if done || now { m.open("p:\(n)") } }) {
            Text("\(n)")
                .font(.mad(18, .semibold))
                .foregroundColor(done ? (light ? Color(hex: "#161616") : Color.white) : (now ? theme.ink : theme.sub))
                .frame(width: 50, height: 50)
                .background(Circle().fill(done ? Color(hex: col) : Color.clear))
                .overlay(Circle().stroke(now ? theme.ink : theme.line, lineWidth: now ? 4 : (done ? 0 : 2)))
                .overlay(alignment: .topTrailing) {
                    if starred { Circle().fill(Color(hex: "#161616")).frame(width: 14, height: 14).overlay(Circle().stroke(Color(hex: "#ffcf5c"), lineWidth: 3)).offset(x: 3, y: -3) }
                }
        }
        .buttonStyle(.plain)
        .disabled(!(done || now))
        .accessibilityLabel("Level \(n)\(starred ? ", star" : "")\(done ? ", finished" : now ? ", play next" : ", locked")")
    }
}
