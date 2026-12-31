import SwiftUI
import MadderCore

private struct Held {
    var i: Int
    var t: CGSize = .zero
    var over: Int? = nil
    var moved = false
}

/// The board in play. The model changes at once; the offsets here only carry the eye from the old place to the new one.
struct BoardView: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme
    @Environment(\.accessibilityReduceMotion) var calm
    let s: PlaySession

    @State private var off: [Int: CGSize] = [:]
    @State private var lifted: Set<Int> = []
    @State private var held: Held? = nil
    @State private var back: Held? = nil
    @State private var sel: Int? = nil
    @State private var lamp: CGPoint? = nil
    @State private var pops: [Int: CGFloat] = [:]
    @State private var arrived = false
    /// Level 1: one tile trembles until the player first grabs a tile.
    @State private var grabbed = false

    var body: some View {
        GeometryReader { g in
            let S = s.b.geo.S
            let f = BoardFrame(shape: S, size: g.size, turn: shouldTurn(S, in: g.size))
            let polys: [[CGPoint]] = S.t.map { f.poly($0) }
            let centers: [CGPoint] = s.b.geo.c.map { f.point($0[0], $0[1]) }
            let cur = held ?? back
            ZStack {
                ForEach(0..<polys.count, id: \.self) { i in
                    tile(i, polys[i], centers[i], g.size, f)
                }
                if !s.done {
                    ForEach(0..<polys.count, id: \.self) { i in
                        if m.e.stuck(s, i) {
                            Circle()
                                .fill(s.b.labs[i][0] > 0.45 ? Color(hex: "#161616") : Color.white)
                                .frame(width: dotSize(f) * 2, height: dotSize(f) * 2)
                                .position(centers[i])
                                .opacity(lantern(i))
                                .allowsHitTesting(false)
                        }
                    }
                }
                if let o = held?.over {
                    PolyShape(pts: polys[o]).stroke(theme.ink, style: StrokeStyle(lineWidth: 7 * f.scale, lineJoin: .round)).allowsHitTesting(false)
                }
                if let sl = sel, held == nil, !s.done, !m.peek {
                    PolyShape(pts: polys[sl]).stroke(theme.ink, style: StrokeStyle(lineWidth: 7 * f.scale, lineJoin: .round)).allowsHitTesting(false)
                }
                if let h = cur, !m.peek, !s.done, h.i < polys.count {
                    PolyShape(pts: polys[h.i])
                        .fill(Color(hex: s.b.cols[s.p[h.i]]))
                        .overlay(PolyShape(pts: polys[h.i]).stroke(theme.ink, style: StrokeStyle(lineWidth: 7 * f.scale, lineJoin: .round)))
                        .scaleEffect(h.moved ? 1.06 : 1, anchor: anchor(centers[h.i], g.size))
                        .offset(h.t)
                        .allowsHitTesting(false)
                }
            }
            .frame(width: g.size.width, height: g.size.height)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { v in changed(v, polys, f) }
                    .onEnded { v in ended(v, polys, f, centers) }
            )
            .onChange(of: m.flight) { fl in
                guard let fl = fl, fl.a < centers.count, fl.b < centers.count else { return }
                trade(fl.a, fl.b, start: nil, centers: centers)
            }
            .onChange(of: s.done) { d in
                if d && s.fresh { pop(centers, S, g.size) }
            }
            .onAppear { arrive(centers, S, g.size) }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Puzzle board with \(s.b.n) tiles")
    }

    // ---- drawing

    @ViewBuilder
    private func tile(_ i: Int, _ pts: [CGPoint], _ c: CGPoint, _ size: CGSize, _ f: BoardFrame) -> some View {
        let showSolved = m.peek || s.showing
        let gone = (cur?.moved == true && cur?.i == i)
        let col = Color(hex: gone ? "#bdbdbd" : s.b.cols[showSolved ? i : s.p[i]])
        let shape = PolyShape(pts: pts)
            .fill(col)
            .overlay(PolyShape(pts: pts).stroke(col, style: StrokeStyle(lineWidth: 1.5 * f.scale, lineJoin: .round)))
            .overlay {
                // With reduced motion the tile that needs moving is outlined instead of trembling.
                if jiggleTile == i && calm { PolyShape(pts: pts).stroke(theme.ink, style: StrokeStyle(lineWidth: 6 * f.scale, lineJoin: .round)) }
            }
            .opacity(lantern(i))
            .scaleEffect(pops[i] ?? 1, anchor: anchor(c, size))
            .offset(off[i] ?? .zero)
        Group {
            if jiggleTile == i && !calm {
                TimelineView(.animation) { ctx in
                    shape.rotationEffect(.degrees(tremble(ctx.date)), anchor: anchor(c, size))
                }
            } else {
                shape
            }
        }
        .zIndex(lifted.contains(i) ? 1 : 0)
        .allowsHitTesting(false)
    }

    /// Level 1 only: the first tile that is in the wrong place, until the player grabs a tile or makes a move.
    private var jiggleTile: Int? {
        guard s.b.level == 1, !grabbed, s.m == 0, !s.done, !s.showing else { return nil }
        return (0..<s.b.n).first { !m.e.stuck(s, $0) && !m.e.inPlace(s.b, s.p, $0) }
    }

    /// A short tremble, then a rest, again and again.
    private func tremble(_ date: Date) -> Double {
        let t = date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: 2.6) / 2.6
        return t < 0.38 ? 2.4 * (1 - t / 0.38) * sin(t * 80) : 0
    }

    private var cur: Held? { held ?? back }

    private func anchor(_ c: CGPoint, _ size: CGSize) -> UnitPoint {
        UnitPoint(x: c.x / max(1, size.width), y: c.y / max(1, size.height))
    }

    private func dotSize(_ f: BoardFrame) -> CGFloat {
        let b = s.b
        let r: CGFloat = b.n < 21 ? 14 : (b.fix.count > 12 ? 7 : 9)
        return r * f.scale
    }

    /// Lantern boards: only tiles near the last touch are bright.
    private func lantern(_ i: Int) -> Double {
        guard s.b.tw == "lantern", !s.done, !m.peek else { return 1 }
        let S = s.b.geo.S
        let at: CGPoint
        if let l = lamp { at = l } else {
            let c = s.b.geo.c[s.b.fix.first ?? 0]
            at = CGPoint(x: c[0], y: c[1])
        }
        let R = max(S.w, S.h) * 0.3
        let c = s.b.geo.c[i]
        let d = hypot(c[0] - Double(at.x), c[1] - Double(at.y))
        return max(0.07, min(1, 2.1 - d / R * 1.2))
    }

    // ---- touch

    private func spotAt(_ p: CGPoint, _ polys: [[CGPoint]]) -> Int? {
        for i in 0..<polys.count where inside(p, polys[i]) { return i }
        return nil
    }

    private func changed(_ v: DragGesture.Value, _ polys: [[CGPoint]], _ f: BoardFrame) {
        if s.b.tw == "lantern", !s.done { lamp = f.unpoint(v.location) }
        if held == nil {
            if s.done || s.showing || back != nil { return }
            guard let i = spotAt(v.startLocation, polys), !m.e.stuck(s, i) else { return }
            held = Held(i: i)
            grabbed = true
            m.sound.note(lightness: s.b.labs[s.p[i]][0], volume: 0.014)
            Haptics.pick()
        }
        guard var h = held else { return }
        h.t = v.translation
        if hypot(v.translation.width, v.translation.height) > 8 { h.moved = true }
        if h.moved, let j = spotAt(v.location, polys), j != h.i, !m.e.stuck(s, j) { h.over = j } else { h.over = nil }
        held = h
    }

    private func ended(_ v: DragGesture.Value, _ polys: [[CGPoint]], _ f: BoardFrame, _ centers: [CGPoint]) {
        guard let h = held else { return }
        held = nil
        if !h.moved {
            if m.pl.tap == true { tapped(h.i, centers) }
            return
        }
        sel = nil
        if let j = h.over {
            commit(h.i, j, start: h.t, centers: centers)
        } else {
            back = h
            DispatchQueue.main.async {
                withAnimation(.spring(response: 0.38, dampingFraction: 0.7)) { back?.t = .zero }
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.45) { back = nil }
            }
        }
    }

    private func tapped(_ i: Int, _ centers: [CGPoint]) {
        if let a = sel, a != i { sel = nil; commit(a, i, start: nil, centers: centers) }
        else { sel = (sel == i) ? nil : i }
    }

    private func commit(_ a: Int, _ b: Int, start: CGSize?, centers: [CGPoint]) {
        if m.swap(a, b) == .ignored { return }
        trade(a, b, start: start, centers: centers)
    }

    // ---- motion

    /// Both tiles of a swap. The tile now in `b` starts where the finger left it; the other one hops over.
    private func trade(_ a: Int, _ b: Int, start: CGSize?, centers: [CGPoint]) {
        if calm { return }
        let A = centers[a], B = centers[b]
        let t = start ?? .zero
        var tr = Transaction()
        tr.disablesAnimations = true
        withTransaction(tr) {
            off[b] = CGSize(width: A.x + t.width - B.x, height: A.y + t.height - B.y)
            off[a] = CGSize(width: B.x - A.x, height: B.y - A.y)
            lifted.insert(a); lifted.insert(b)
        }
        DispatchQueue.main.async {
            withAnimation(.spring(response: 0.46, dampingFraction: 0.58)) { off[b] = .zero }
            withAnimation(.spring(response: 0.6, dampingFraction: 0.8)) { off[a] = .zero }
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.75) { lifted.remove(a); lifted.remove(b) }
        }
        nudgeNeighbours(b, centers)
    }

    /// Tiles beside a landing give a little.
    private func nudgeNeighbours(_ b: Int, _ centers: [CGPoint]) {
        let o = centers[b]
        let near = centers.indices.filter { $0 != b }.sorted { hypot(centers[$0].x - o.x, centers[$0].y - o.y) < hypot(centers[$1].x - o.x, centers[$1].y - o.y) }.prefix(5)
        for k in near {
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.14) {
                withAnimation(.easeOut(duration: 0.14)) { pops[k] = 0.955 }
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.14) {
                    withAnimation(.spring(response: 0.4, dampingFraction: 0.5)) { pops[k] = 1 }
                }
            }
        }
    }

    /// Tiles arrive one after another when a board opens.
    private func arrive(_ centers: [CGPoint], _ S: ShapeSize, _ size: CGSize) {
        if arrived || calm { return }
        arrived = true
        var tr = Transaction()
        tr.disablesAnimations = true
        withTransaction(tr) { for i in centers.indices { pops[i] = 0.5 } }
        let c = s.b.geo.c
        DispatchQueue.main.async {
            for i in centers.indices {
                let d = hypot(c[i][0] - S.w / 2, c[i][1] - S.h / 2) * 0.5 / 1000
                withAnimation(.spring(response: 0.5, dampingFraction: 0.7).delay(d)) { pops[i] = 1 }
            }
        }
    }

    /// The finish: a wave goes over the board in the style the player chose.
    private func pop(_ centers: [CGPoint], _ S: ShapeSize, _ size: CGSize) {
        if calm { return }
        let pl = m.pl
        let style = m.e.finOpen(pl, pl.fin ?? 0) ? (pl.fin ?? 0) : 0
        let L = s.b.geo.c[min(s.last, s.b.geo.c.count - 1)]
        let c = s.b.geo.c
        for i in c.indices {
            let ms: Double
            switch style {
            case 1: ms = (c[i][0] + c[i][1]) * 0.65
            case 2: ms = (atan2(c[i][1] - S.h / 2, c[i][0] - S.w / 2) + Double.pi) * 200
            case 3: ms = hypot(c[i][0] - S.w / 2, c[i][1] - S.h / 2) * 1.5
            default: ms = hypot(c[i][0] - L[0], c[i][1] - L[1]) * 1.1
            }
            let delay = (250 + ms) / 1000
            DispatchQueue.main.asyncAfter(deadline: .now() + delay) {
                withAnimation(.easeOut(duration: 0.12)) { pops[i] = style == 3 ? 0.2 : 0.9 }
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.12) {
                    withAnimation(.spring(response: 0.55, dampingFraction: 0.45)) { pops[i] = 1 }
                }
            }
        }
    }
}
