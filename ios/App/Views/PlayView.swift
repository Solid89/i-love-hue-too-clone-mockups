import SwiftUI
import MadderCore

struct PlayView: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme

    var body: some View {
        if let s = m.session {
            GeometryReader { g in
                let wide = g.size.width > g.size.height * 1.1
                if wide {
                    HStack(alignment: .top, spacing: 28) {
                        BoardView(s: s).id(m.openCount).frame(maxWidth: .infinity, maxHeight: .infinity)
                        ScrollView { Side(s: s, wide: true).padding(.vertical, 10) }
                            .frame(width: min(400, g.size.width * 0.38))
                    }
                    .padding(.horizontal, 24).padding(.vertical, 16)
                } else {
                    VStack(spacing: 8) {
                        header(s)
                        BoardView(s: s).id(m.openCount).frame(maxWidth: .infinity, maxHeight: .infinity)
                        ScrollView { Side(s: s, wide: false) }
                            .frame(maxHeight: g.size.height * (s.done ? 0.5 : 0.34))
                    }
                    .padding(.horizontal, 16).padding(.top, 8).padding(.bottom, 8)
                }
            }
        }
    }

    private func header(_ s: PlaySession) -> some View {
        HStack {
            Text(s.b.title).font(.mad(24, .bold)).foregroundColor(theme.ink).lineLimit(1).minimumScaleFactor(0.7)
            Spacer()
            if !s.done { moves(s).font(.mad(16, .semibold)) }
            PillButton(title: "Close", small: true) { m.close() }
        }
    }

    private func moves(_ s: PlaySession) -> some View {
        HStack(spacing: 6) {
            Text("\(s.m) \(s.m == 1 ? "move" : "moves")").foregroundColor(theme.ink)
            TargetPill(number: m.e.target(s.b))
        }
    }
}

private struct Side: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme
    let s: PlaySession
    let wide: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            if s.done { won } else { playing }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    // ---- while playing

    @ViewBuilder
    private var playing: some View {
        let b = s.b
        let pl = m.pl
        if wide {
            HStack {
                Text(b.title).font(.mad(36, .bold)).tracking(-1).foregroundColor(theme.ink)
                Spacer()
                PillButton(title: "Close", small: true) { m.close() }
            }
        }
        if !b.tip.isEmpty { Body(text: b.tip, bold: true) }
        else if b.level == nil && wide {
            Body(text: (pl.tap == true ? "Tap one tile, then another, to swap them." : "Drag a tile onto another to swap them.") + " Dotted tiles are already right.")
        }
        if wide {
            HStack(spacing: 8) {
                Text("\(s.m) \(s.m == 1 ? "move" : "moves")").font(.mad(18, .semibold)).foregroundColor(theme.ink)
                TargetPill(number: m.e.target(b))
            }
        }
        if s.showing {
            PillButton(title: "I’m ready", filled: true) { m.endLook() }
            Body(text: "Look at the colors, then they are shuffled.", size: 15)
        } else {
            if (b.level ?? 99) >= 11 { backgrounds }
            if m.e.room(b) > m.e.looseFor(pl, b.id) {
                PillButton(title: "Start again with \(m.e.looseFor(pl, b.id)) tiles to sort", small: true) { m.again() }
            }
            tools
            if wide { PillButton(title: "Shuffle again", small: true) { m.again() } }
        }
    }

    private var tools: some View {
        HStack(spacing: 8) {
            PillButton(title: "Undo", small: true, enabled: !s.h.isEmpty) { m.undo() }
            peekButton
            PillButton(title: s.placesLeft < 1 ? "None left" : "Place one (\(s.placesLeft))", small: true, enabled: s.placesLeft > 0) { m.place() }
        }
    }

    /// Holding this shows the finished picture. Letting go hides it.
    private var peekButton: some View {
        Text(m.peek ? "Release" : "Hold to peek")
            .font(.mad(16, .semibold))
            .foregroundColor(m.peek ? theme.bg : theme.ink)
            .frame(minHeight: 44).padding(.horizontal, 14)
            .background(Capsule().fill(m.peek ? theme.ink : Color.clear))
            .overlay(Capsule().stroke(theme.ink, lineWidth: 2))
            .gesture(DragGesture(minimumDistance: 0).onChanged { _ in m.setPeek(true) }.onEnded { _ in m.setPeek(false) })
            .accessibilityAddTraits(.isButton)
            .accessibilityLabel("Hold to peek at the finished picture")
    }

    private var backgrounds: some View {
        let pl = m.pl
        return VStack(alignment: .leading, spacing: 6) {
            Text("Background").font(.mad(18, .semibold)).foregroundColor(theme.ink)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(0..<BGS.count, id: \.self) { i in
                        if m.e.bgOpen(pl, i) {
                            Button(action: { m.update { $0.bg = i } }) {
                                Circle().fill(Color(hex: BGS[i].color)).frame(width: 40, height: 40)
                                    .overlay(Circle().stroke(theme.ink, lineWidth: pl.bg == i ? 4 : 0))
                                    .overlay(Circle().stroke(Color.black.opacity(0.2), lineWidth: 1))
                            }
                            .buttonStyle(.plain)
                            .accessibilityLabel("\(BGS[i].name) background")
                            .accessibilityAddTraits(pl.bg == i ? .isSelected : [])
                        }
                    }
                }
                .padding(.vertical, 4)
            }
        }
    }

    // ---- after the win

    @ViewBuilder
    private var won: some View {
        let b = s.b
        let pl = m.pl
        let next = m.e.nextBoard(pl, s, today: m.today)
        if !s.got.isEmpty {
            ForEach(s.got, id: \.self) { i in
                HStack(spacing: 14) {
                    HatView(hat: m.e.hat, color: m.e.pigments[i].h).frame(width: 90, height: 70)
                    Text(m.e.pigments[i].n).font(.mad(32, .bold)).tracking(-1).foregroundColor(theme.ink)
                }
                Body(text: m.e.pigments[i].t)
            }
            Body(text: (s.got.count > 1 ? "Both are" : "It is") + " on your shelf now.", bold: true)
        } else {
            Title(text: s.fresh ? "Finished" : b.title, size: 36)
        }
        if pl.star[b.id] != nil {
            HStack(spacing: 8) {
                StarIcon()
                Text(s.fresh && s.star ? "Within the target of \(m.e.target(b))" : "Finished within the target").font(.mad(17, .semibold)).foregroundColor(theme.ink)
            }
        }
        Body(text: summary(b, pl))
        if s.fresh, m.streak >= 2 { Body(text: "\(m.streak) days in a row.", bold: true) }
        ForEach(s.news, id: \.self) { Body(text: $0, bold: true) }
        VStack(spacing: 10) {
            if let n = next { PillButton(title: n.label, filled: true) { m.open(n.id) } }
            PillButton(title: "Play this board again") { m.again() }
            PillButton(title: "Close", small: true) { m.close() }
        }
        .padding(.top, 6)
    }

    private func summary(_ b: Board, _ pl: Player) -> String {
        if s.fresh {
            var t = "Solved in \(s.m) \(s.m == 1 ? "move" : "moves")."
            if !s.star { t += (s.u > 0 || s.k > 0) ? " Finish without help to earn a star." : " The target is \(m.e.target(b))." }
            return t
        }
        let best = pl.done[b.id] ?? s.m
        return "Best: \(best) \(best == 1 ? "move" : "moves")."
    }
}
