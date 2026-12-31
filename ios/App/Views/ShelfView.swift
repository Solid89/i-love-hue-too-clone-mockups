import SwiftUI
import MadderCore

private let groupNames = ["All", "Earth and mineral", "Plant and animal", "Man-made"]

struct ShelfView: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Chips(items: ["Pigments", "Sets", "Awards", "Gallery"], selected: m.shelfTab == .pigs ? 0 : m.shelfTab == .sets ? 1 : m.shelfTab == .awards ? 2 : 3) { i in
                    m.shelfTab = i == 0 ? .pigs : i == 1 ? .sets : i == 2 ? .awards : .gallery
                }
                Spacer(minLength: 0)
            }
            .padding(.horizontal, 20).padding(.top, 14).padding(.bottom, 4)
            switch m.shelfTab {
            case .pigs: PigmentsView()
            case .sets: SetsView()
            case .awards: AwardsView()
            case .gallery: GalleryView()
            }
        }
    }
}

struct PigmentsView: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme
    @Environment(\.horizontalSizeClass) var hsc
    @State private var group = -1

    var body: some View {
        let e = m.e
        let pl = m.pl
        let at = m.shelfAt ?? defaultPigment(pl)
        let p = e.pigments[at]
        let got = pl.found[String(at)] != nil
        let when = pl.found[String(at)] ?? ""
        let evIndex = e.eventOf[at]

        Screen(left: {
            WallView(selected: at, group: group, turn: hsc != .regular)
            Chips(items: groupNames, selected: group + 1) { group = $0 - 1 }
        }, right: {
            Body(text: "\(pl.found.count) of \(e.pigments.count) found", bold: true, size: 18)
            HStack(alignment: .top, spacing: 16) {
                HatView(hat: e.hat, color: got ? p.h : "#bdbdbd", open: !got).frame(width: 120, height: 90)
                VStack(alignment: .leading, spacing: 8) {
                    Text(p.n).font(.mad(34, .bold)).tracking(-1).foregroundColor(theme.ink).fixedSize(horizontal: false, vertical: true)
                    Body(text: got ? p.t : "Its color and story stay hidden until you find it.")
                    Body(text: foundLine(got: got, when: when, ev: evIndex), bold: true)
                }
            }
            if got {
                PillButton(title: "Mix a board with it", filled: true) {
                    m.update { $0.mix.cs[m.corner] = at }
                    m.tab = .mix
                }
            } else if evIndex != nil {
                PillButton(title: "See the event") { m.tab = .event }
            }
        })
    }

    private func defaultPigment(_ pl: Player) -> Int {
        let sorted = pl.found.sorted { a, b in a.value == b.value ? (Int(a.key) ?? 0) < (Int(b.key) ?? 0) : a.value > b.value }
        return Int(sorted.first?.key ?? "0") ?? 0
    }

    private func foundLine(got: Bool, when: String, ev: Int?) -> String {
        if got { return when.isEmpty ? "You started with this one" : "Found \(dateText(when, weekday: false, year: true))" }
        if let k = ev {
            let d = EVENTS[k]
            return "Only in \(d.name), from \(d.d) \(monthNames[d.m - 1])"
        }
        return "Waiting on the path, or in your pigment jar"
    }
}

/// One tile for each pigment. Found ones show their color.
struct WallView: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme
    let selected: Int
    let group: Int
    let turn: Bool

    var body: some View {
        let e = m.e
        let pl = m.pl
        let W = e.wall
        GeometryReader { g in
            let S = ShapeSize(w: W.w, h: W.h, t: W.t)
            let f = BoardFrame(shape: S, size: g.size, turn: turn)
            Canvas { ctx, size in
                var order = Array(0..<W.t.count)
                order.sort { (W.a[$0] == selected ? 1 : 0) < (W.a[$1] == selected ? 1 : 0) }
                for i in order {
                    let k = W.a[i]
                    let found = pl.found[String(k)] != nil
                    let sel = k == selected
                    let pts = f.poly(W.t[i])
                    guard let first = pts.first else { continue }
                    var path = Path()
                    path.move(to: first)
                    for q in pts.dropFirst() { path.addLine(to: q) }
                    path.closeSubpath()
                    let fillC = found ? Color(hex: e.pigments[k].h) : Color(hex: "#bdbdbd")
                    let dim = !(sel || group < 0 || e.pigments[k].g == group)
                    let strokeC = sel ? Color(hex: "#161616") : (found ? Color(hex: e.pigments[k].h) : Color(hex: "#a0a0a0"))
                    ctx.opacity = dim ? 0.18 : 1
                    ctx.fill(path, with: .color(fillC))
                    ctx.stroke(path, with: .color(strokeC), style: StrokeStyle(lineWidth: (sel ? 8 : 1.5) * f.scale, lineJoin: .round))
                }
            }
            .contentShape(Rectangle())
            .gesture(SpatialTapGesture().onEnded { v in
                for i in 0..<W.t.count where inside(v.location, f.poly(W.t[i])) { m.shelfAt = W.a[i]; break }
            })
        }
        .aspectRatio(turn ? CGFloat(W.h / W.w) : CGFloat(W.w / W.h), contentMode: .fit)
        .accessibilityLabel("Your pigments, one per tile")
    }
}

struct SetsView: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme
    var body: some View {
        let e = m.e
        let pl = m.pl
        let open = e.sets.indices.filter { e.setDone(pl, $0) }.count
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Title(text: "Sets", size: 36)
                Body(text: "\(open) of \(e.sets.count) finished. Each one opens a new background to play on.", bold: true)
                ForEach(0..<e.sets.count, id: \.self) { k in setCard(k, pl) }
                NoteCard {
                    Heading(text: "Endless")
                    Body(text: e.endlessOpen(pl) ? "\(pl.endless) endless board\(pl.endless == 1 ? "" : "s") finished." : "Opens after level \(LAST).")
                    ForEach(BGS.filter { $0.endless != nil }, id: \.name) { b in
                        HStack(spacing: 10) {
                            Dot(color: b.color, size: 24, square: true)
                            Text("\(b.name) background\(pl.endless >= (b.endless ?? 0) ? ", yours to use" : " after \(b.endless ?? 0) boards")").font(.mad(16)).foregroundColor(theme.sub)
                        }
                    }
                }
            }
            .padding(.horizontal, 20).padding(.top, 10).padding(.bottom, 40)
            .frame(maxWidth: 700)
            .frame(maxWidth: .infinity)
        }
    }

    private func setCard(_ k: Int, _ pl: Player) -> some View {
        let e = m.e
        let s = e.sets[k]
        let n = s.has.filter { pl.found[String($0)] != nil }.count
        let bg = BGS.first { $0.set == k }
        let done = n == s.has.count
        return NoteCard {
            HStack {
                Heading(text: s.name)
                Text("\(n) of \(s.has.count)").font(.mad(17, .semibold)).foregroundColor(theme.ink)
            }
            Body(text: s.text, size: 16)
            HStack(spacing: 8) {
                ForEach(s.has, id: \.self) { i in
                    if pl.found[String(i)] != nil { Dot(color: e.pigments[i].h, size: 26).accessibilityLabel(e.pigments[i].n) }
                    else { Circle().stroke(Color(hex: "#8f8f8f"), style: StrokeStyle(lineWidth: 2, dash: [3, 3])).frame(width: 26, height: 26).accessibilityLabel("Not found yet") }
                }
            }
            HStack(spacing: 10) {
                Dot(color: bg?.color ?? "#cccccc", size: 24, square: true)
                Text("\(bg?.name ?? "") background\(done ? ", yours to use" : "")").font(.mad(16)).foregroundColor(theme.sub)
            }
        }
    }
}

private let kindNames: [(String, String)] = [("p", "Path"), ("d", "Daily"), ("w", "Weekend"), ("e", "Seasons"), ("x", "Mixed"), ("n", "Endless")]

struct GalleryView: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme
    @State private var kind = ""
    @State private var more = 24

    var body: some View {
        let e = m.e
        let pl = m.pl
        let all = galleryIds(pl)
        let kinds = kindNames.filter { all[$0.0] != nil }
        let cur = all[kind] != nil ? kind : (kinds.first?.0 ?? "")
        let ids = Array((all[cur] ?? []).reversed())
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Title(text: "Gallery", size: 36)
                Body(text: ids.isEmpty ? "Finish a board and it hangs here." : "Every board you finish hangs here.", bold: true)
                if kinds.count > 1 {
                    Chips(items: kinds.map { $0.1 }, selected: kinds.firstIndex { $0.0 == cur } ?? 0) { i in kind = kinds[i].0; more = 24 }
                }
                LazyVGrid(columns: [GridItem(.adaptive(minimum: 104), spacing: 12, alignment: .top)], spacing: 14) {
                    ForEach(ids.prefix(more), id: \.self) { id in
                        MiniBoard(id: id, label: label(id), showSolved: true)
                    }
                }
                if ids.count > more { PillButton(title: "Show more") { more += 24 } }
            }
            .padding(.horizontal, 20).padding(.top, 10).padding(.bottom, 40)
            .frame(maxWidth: 800).frame(maxWidth: .infinity)
        }
        .onAppear { _ = e }
    }

    /// Boards can be redrawn from their names alone, so the gallery needs no storage of its own.
    private func galleryIds(_ pl: Player) -> [String: [String]] {
        var all: [String: [String]] = [:]
        for id in pl.done.keys.sorted() { all[String(id.prefix(1)), default: []].append(id) }
        if pl.endless > 0 { all["n"] = (1...pl.endless).map { "n:\($0)" } }
        // Path boards in level order
        all["p"] = all["p"]?.sorted { (Int($0.dropFirst(2)) ?? 0) < (Int($1.dropFirst(2)) ?? 0) }
        return all
    }

    private func label(_ id: String) -> String {
        let a = id.split(separator: ":").map(String.init)
        switch a[0] {
        case "p": return "Level \(a[1])"
        case "n": return "Endless \(a[1])"
        case "x": return SHAPE_NAMES[a[1]] ?? "Mixed"
        case "e": return "\(EVENTS.first { $0.id == a[1] }?.name ?? "Event") \(a[3])"
        default: return dateText(a[1], weekday: false).components(separatedBy: " ").prefix(2).joined(separator: " ") + ", " + a[2]
        }
    }
}

struct AwardsView: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme
    var body: some View {
        let list = m.e.achievements(m.pl)
        let got = list.filter { $0.done }.count
        let run = m.e.streak(m.pl, today: m.today)
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Title(text: "Awards", size: 36)
                Body(text: "\(got) of \(list.count) earned. Best streak \(m.pl.run?.best ?? 0) \((m.pl.run?.best ?? 0) == 1 ? "day" : "days"), now \(run).", bold: true)
                ForEach(0..<list.count, id: \.self) { k in
                    let a = list[k]
                    VStack(alignment: .leading, spacing: 6) {
                        HStack {
                            Text(a.def.name).font(.mad(18, .semibold)).foregroundColor(theme.ink)
                            Spacer()
                            if a.done { StarIcon(size: 18) } else { Text("\(min(a.value, a.def.goal)) of \(a.def.goal)").font(.mad(15)).foregroundColor(theme.sub) }
                        }
                        Text(a.def.text).font(.mad(15)).foregroundColor(theme.sub)
                        GeometryReader { g in
                            ZStack(alignment: .leading) {
                                Capsule().stroke(theme.line, lineWidth: 1.5)
                                Capsule().fill(theme.ink).frame(width: max(0, g.size.width * CGFloat(a.percent / 100)))
                            }
                        }
                        .frame(height: 10)
                    }
                    .padding(14)
                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(a.done ? theme.ink : theme.line, lineWidth: a.done ? 2.5 : 1.5))
                    .accessibilityElement(children: .combine)
                    .accessibilityLabel("\(a.def.name). \(a.def.text) \(a.done ? "Earned" : "\(min(a.value, a.def.goal)) of \(a.def.goal)")")
                }
            }
            .padding(.horizontal, 20).padding(.top, 10).padding(.bottom, 40)
            .frame(maxWidth: 700).frame(maxWidth: .infinity)
        }
    }
}
