import SwiftUI
import MadderCore

struct EventView: View {
    @EnvironmentObject var m: AppModel
    @State private var showAll = false

    var body: some View {
        let e = m.e
        let pl = m.pl
        let ev = e.eventState(m.today)
        let def = ev.e
        let word = def.id == "night" ? "night" : "day"
        let c = e.eventCount(pl, def, String(ev.year))
        let next = (1...max(1, ev.open)).first { ev.live && pl.done[e.eventId(ev, $0)] == nil }
        let wk = e.weekendState(m.today)
        let weekendFirst = !(ev.live && !wk.live)
        let theme = Theme.night

        Screen(left: {
            RoseView(event: ev, showAll: showAll).frame(maxWidth: 520).frame(maxWidth: .infinity)
        }, right: {
            if weekendFirst { WeekendPart() }
            Title(text: def.name)
            Body(text: "\(def.text) Every third one has a twist: \((TWISTS[def.twist]?.name ?? "").lowercased()).")
            Body(text: ev.live ? "A new petal opens each \(word) until \(dateText(ev.last, weekday: false)). The event closes at the end of \(dateText(ev.ends, weekday: false))." : "Opens \(dateText(numKey(ev.start), weekday: false)) and runs for two weeks.", bold: true)
            if ev.live {
                PillButton(title: next != nil ? "Play \(word) \(next!)" : (c == 12 ? "All twelve finished" : "Next petal opens tomorrow"), filled: true, enabled: next != nil) {
                    if let n = next { m.open(e.eventId(ev, n)) }
                }
            }
            PillButton(title: showAll ? "Back to my progress" : "See the whole rose") { showAll.toggle() }
            ForEach(0..<def.gifts.count, id: \.self) { k in
                let g = def.gifts[k]
                let i = e.pigIndex(g)
                let got = pl.found[String(i)] != nil
                HStack(alignment: .top, spacing: 12) {
                    Dot(color: e.pigments[i].h, size: 44)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(g + (got ? " is on your shelf." : " after \(GIFT_AT[k]) petals.")).font(.mad(17, .semibold)).foregroundColor(theme.ink)
                        Text(e.pigments[i].t).font(.mad(16)).foregroundColor(theme.sub)
                    }
                }
            }
            Body(text: "Missed one? It waits for you until the event closes. These pigments come back next year.")
            if !weekendFirst { WeekendPart() }
        })
        .environment(\.theme, theme)
    }
}

/// Three boards each weekend, with one twist for all three.
struct WeekendPart: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme
    var body: some View {
        let e = m.e
        let pl = m.pl
        let w = e.weekendState(m.today)
        NoteCard {
            Heading(text: "Weekend: \(TWISTS[w.tw]?.name ?? "")")
            Body(text: TWISTS[w.tw]?.tip ?? "", size: 16)
            if w.live {
                HStack(alignment: .top, spacing: 12) {
                    ForEach(1...3, id: \.self) { n in
                        let id = e.weekendId(w, n)
                        MiniBoard(id: id, label: "Board \(n)", sub: pl.done[id] != nil ? "Done" : "\(e.room(e.myBoard(pl, id))) to sort")
                    }
                }
                Body(text: "Ends at the end of \(longDay(w.sun)).", size: 15)
            } else {
                Body(text: "Three boards, from \(longDay(w.sat)).", bold: true)
            }
        }
    }
}

/// The twelve-petal rose. A petal lights when its board is finished.
struct RoseView: View {
    @EnvironmentObject var m: AppModel
    let event: EventState
    let showAll: Bool

    var body: some View {
        let e = m.e
        let pl = m.pl
        let ev = event
        GeometryReader { g in
            let side = min(g.size.width, g.size.height)
            let sc = side / 1150
            Canvas { ctx, size in
                let dim = lab("#1b1c36")
                var hot: [(Path, Color, Color, CGFloat)] = []
                for t in e.rose {
                    let c0 = ramp(ev.e.stops, Double(t.n) / 11)
                    let f = Double(t.k) / 5
                    let jitter = Double((t.k * 7 + t.n * 3) % 3 - 1) * 0.014
                    let L: Lab = [c0[0] + 0.05 - 0.1 * (1 - f) + jitter, c0[1] * (1 + 0.15 * f), c0[2] * (1 + 0.15 * f)]
                    let on = showAll || pl.done[e.eventId(ev, t.n + 1)] != nil
                    let open = t.n < ev.open && ev.live
                    let fill = on ? Color(hex: hex(L)) : open ? Color(hex: "#2f3160") : Color(hex: hex(mix(dim, L, 0.28)))
                    let stroke = on ? Color(hex: hex(L)) : open ? Color.white : Color(hex: "#14152a")
                    let width: CGFloat = on ? 1 : open ? 3 : 1.5
                    var path = Path()
                    var i = 0
                    while i + 1 < t.q.count {
                        let p = CGPoint(x: (t.q[i] + 75) * sc, y: (t.q[i + 1] + 75) * sc)
                        if i == 0 { path.move(to: p) } else { path.addLine(to: p) }
                        i += 2
                    }
                    path.closeSubpath()
                    if open && !on { hot.append((path, fill, stroke, width)) }
                    else {
                        ctx.fill(path, with: .color(fill))
                        ctx.stroke(path, with: .color(stroke), style: StrokeStyle(lineWidth: width * sc * 2, lineJoin: .round))
                    }
                }
                for h in hot {
                    ctx.fill(h.0, with: .color(h.1))
                    ctx.stroke(h.0, with: .color(h.2), style: StrokeStyle(lineWidth: h.3 * sc * 2, lineJoin: .round))
                }
                for n in 0..<12 {
                    let a = Double.pi * (2 * Double(n) + 1.5) / 12
                    let x = (500 + 545 * sin(a) + 75) * Double(sc), y = (512 - 545 * cos(a) + 75) * Double(sc)
                    let txt = Text("\(n + 1)").font(.mad(max(10, 36 * sc), .semibold)).foregroundColor(n < ev.open && ev.live ? Color.white : Color(hex: "#9a9cc0"))
                    ctx.draw(txt, at: CGPoint(x: x, y: y))
                }
            }
            .frame(width: side, height: side)
            .contentShape(Rectangle())
            .gesture(SpatialTapGesture().onEnded { v in tap(v.location, scale: sc) })
        }
        .aspectRatio(1, contentMode: .fit)
        .accessibilityLabel("Twelve petals, one for each board")
    }

    private func tap(_ p: CGPoint, scale sc: CGFloat) {
        let ev = event
        guard ev.live else { return }
        for t in m.e.rose where t.n < ev.open {
            var pts: [CGPoint] = []
            var i = 0
            while i + 1 < t.q.count { pts.append(CGPoint(x: (t.q[i] + 75) * sc, y: (t.q[i + 1] + 75) * sc)); i += 2 }
            if inside(p, pts) { m.open(m.e.eventId(ev, t.n + 1)); return }
        }
    }
}

/// Whether a point lies inside a polygon.
func inside(_ p: CGPoint, _ poly: [CGPoint]) -> Bool {
    var c = false
    var j = poly.count - 1
    for i in 0..<poly.count {
        let a = poly[i], b = poly[j]
        if (a.y > p.y) != (b.y > p.y) && p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x { c.toggle() }
        j = i
    }
    return c
}
