import SwiftUI
import MadderCore

// ---- shapes

/// A polygon whose points are already in the drawing area's own coordinates.
struct PolyShape: Shape {
    var pts: [CGPoint]
    func path(in rect: CGRect) -> Path {
        var p = Path()
        guard let first = pts.first else { return p }
        p.move(to: first)
        for q in pts.dropFirst() { p.addLine(to: q) }
        p.closeSubpath()
        return p
    }
}

struct StarShape: Shape {
    func path(in rect: CGRect) -> Path {
        let raw: [(Double, Double)] = [(12, 1.8), (15.1, 8.4), (22.3, 9.3), (17, 14.3), (18.4, 21.4), (12, 17.9), (5.6, 21.4), (7, 14.3), (1.7, 9.3), (8.9, 8.4)]
        var p = Path()
        for (i, q) in raw.enumerated() {
            let pt = CGPoint(x: rect.minX + rect.width * q.0 / 24, y: rect.minY + rect.height * q.1 / 24)
            if i == 0 { p.move(to: pt) } else { p.addLine(to: pt) }
        }
        p.closeSubpath()
        return p
    }
}

struct StarIcon: View {
    var size: CGFloat = 18
    var body: some View { StarShape().fill(Color(hex: "#7a4600")).frame(width: size, height: size) }
}

// ---- mosaics

/// Maps tile coordinates into a box, with the same 6-unit margin as the web game. A wide board can turn on its side.
struct BoardFrame {
    let scale: CGFloat
    let origin: CGPoint
    let turn: Bool
    let sw: CGFloat
    let sh: CGFloat

    init(shape S: ShapeSize, size: CGSize, turn: Bool) {
        self.turn = turn
        sw = CGFloat(S.w); sh = CGFloat(S.h)
        let w = turn ? sh : sw, h = turn ? sw : sh
        scale = max(0.0001, min(size.width / (w + 12), size.height / (h + 12)))
        origin = CGPoint(x: (size.width - (w + 12) * scale) / 2 + 6 * scale, y: (size.height - (h + 12) * scale) / 2 + 6 * scale)
    }
    func point(_ x: Double, _ y: Double) -> CGPoint {
        let px = turn ? sh - CGFloat(y) : CGFloat(x)
        let py = turn ? CGFloat(x) : CGFloat(y)
        return CGPoint(x: origin.x + px * scale, y: origin.y + py * scale)
    }
    /// The tile coordinates under a point on screen.
    func unpoint(_ p: CGPoint) -> CGPoint {
        let px = (p.x - origin.x) / scale, py = (p.y - origin.y) / scale
        return turn ? CGPoint(x: py, y: sh - px) : CGPoint(x: px, y: py)
    }
    func poly(_ q: [Double]) -> [CGPoint] {
        var out: [CGPoint] = []
        var i = 0
        while i + 1 < q.count { out.append(point(q[i], q[i + 1])); i += 2 }
        return out
    }
}

/// Whether a board should lie on its side to fill a box better.
func shouldTurn(_ S: ShapeSize, in size: CGSize) -> Bool {
    if abs(S.w / S.h - 1) <= 0.05 { return false }
    return (S.w > S.h) != (size.width > size.height)
}

/// A still picture of a board, in the order `perm` gives (or solved).
struct MosaicView: View {
    let board: Board
    var perm: [Int]? = nil
    var turn: Bool? = nil

    var body: some View {
        Canvas { ctx, size in
            let S = board.geo.S
            let t = turn ?? false
            let f = BoardFrame(shape: S, size: size, turn: t)
            for (i, q) in S.t.enumerated() {
                let pts = f.poly(q)
                guard let first = pts.first else { continue }
                var path = Path()
                path.move(to: first)
                for p in pts.dropFirst() { path.addLine(to: p) }
                path.closeSubpath()
                let c = Color(hex: board.cols[perm?[i] ?? i])
                ctx.fill(path, with: .color(c))
                ctx.stroke(path, with: .color(c), style: StrokeStyle(lineWidth: 1.5 * f.scale, lineJoin: .round))
            }
        }
    }
}

/// A mosaic that decides by itself whether to turn.
struct AutoMosaic: View {
    let board: Board
    var perm: [Int]? = nil
    var canTurn = true
    var body: some View {
        GeometryReader { g in
            MosaicView(board: board, perm: perm, turn: canTurn && shouldTurn(board.geo.S, in: g.size))
        }
    }
}

/// The hat tile, filled with a pigment or drawn dashed when not found yet.
struct HatView: View {
    let hat: Hat
    var color: String
    var open = false
    var body: some View {
        Canvas { ctx, size in
            let w = CGFloat(hat.w), h = CGFloat(hat.h)
            let s = min(size.width / (w + 12), size.height / (h + 12))
            let ox = (size.width - (w + 12) * s) / 2 + 6 * s, oy = (size.height - (h + 12) * s) / 2 + 6 * s
            var path = Path()
            var i = 0
            while i + 1 < hat.t.count {
                let p = CGPoint(x: ox + CGFloat(hat.t[i]) * s, y: oy + CGFloat(hat.t[i + 1]) * s)
                if i == 0 { path.move(to: p) } else { path.addLine(to: p) }
                i += 2
            }
            path.closeSubpath()
            ctx.fill(path, with: .color(Color(hex: color)))
            if open { ctx.stroke(path, with: .color(Color(hex: "#6a6a6a")), style: StrokeStyle(lineWidth: 3 * s, lineJoin: .round, dash: [12 * s, 10 * s])) }
        }
    }
}

struct Dot: View {
    var color: String
    var size: CGFloat = 24
    var square = false
    var body: some View {
        Group {
            if square { RoundedRectangle(cornerRadius: 7).fill(Color(hex: color)) }
            else { Circle().fill(Color(hex: color)) }
        }
        .frame(width: size, height: size)
        .overlay(Group { if square { RoundedRectangle(cornerRadius: 7).stroke(Color.black.opacity(0.25), lineWidth: 1) } else { Circle().stroke(Color.black.opacity(0.25), lineWidth: 1) } })
    }
}

// ---- controls

struct PillButton: View {
    @Environment(\.theme) var theme
    let title: String
    var filled = false
    var small = false
    var enabled = true
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.mad(small ? 16 : 18, .semibold))
                .foregroundColor(filled ? theme.bg : theme.ink)
                .multilineTextAlignment(.center)
                .frame(maxWidth: small ? nil : .infinity, minHeight: small ? 44 : 54)
                .padding(.horizontal, small ? 18 : 22)
                .background(Capsule().fill(filled ? theme.ink : Color.clear))
                .overlay(Capsule().stroke(theme.ink, lineWidth: 2))
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .opacity(enabled ? 1 : 0.45)
    }
}

/// A row of choices where one is on.
struct Chips: View {
    @Environment(\.theme) var theme
    let items: [String]
    let selected: Int
    let action: (Int) -> Void
    var body: some View {
        FlowLayout(spacing: 8) {
            ForEach(items.indices, id: \.self) { i in
                Button(action: { action(i) }) {
                    Text(items[i])
                        .font(.mad(16, .semibold))
                        .foregroundColor(i == selected ? theme.bg : theme.ink)
                        .padding(.horizontal, 18)
                        .frame(minHeight: 44)
                        .background(Capsule().fill(i == selected ? theme.ink : Color.clear))
                        .overlay(Capsule().stroke(theme.ink, lineWidth: 2))
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(i == selected ? .isSelected : [])
            }
        }
    }
}

/// Lays children out left to right and wraps them.
struct FlowLayout: Layout {
    var spacing: CGFloat = 8
    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let maxW = proposal.width ?? 10000
        var x: CGFloat = 0, y: CGFloat = 0, rowH: CGFloat = 0, widest: CGFloat = 0
        for v in subviews {
            let s = v.sizeThatFits(.unspecified)
            if x > 0 && x + s.width > maxW { x = 0; y += rowH + spacing; rowH = 0 }
            x += s.width + spacing
            rowH = max(rowH, s.height)
            widest = max(widest, x - spacing)
        }
        return CGSize(width: widest, height: y + rowH)
    }
    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        var x = bounds.minX, y = bounds.minY, rowH: CGFloat = 0
        for v in subviews {
            let s = v.sizeThatFits(.unspecified)
            if x > bounds.minX && x + s.width > bounds.maxX { x = bounds.minX; y += rowH + spacing; rowH = 0 }
            v.place(at: CGPoint(x: x, y: y), proposal: ProposedViewSize(s))
            x += s.width + spacing
            rowH = max(rowH, s.height)
        }
    }
}

/// A bordered group, like the web game's note cards.
struct NoteCard<Content: View>: View {
    @Environment(\.theme) var theme
    let content: Content
    init(@ViewBuilder _ content: () -> Content) { self.content = content() }
    var body: some View {
        VStack(alignment: .leading, spacing: 10) { content }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(16)
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(theme.line, lineWidth: 2))
    }
}

struct Title: View {
    @Environment(\.theme) var theme
    let text: String
    var size: CGFloat = 40
    var body: some View {
        Text(text)
            .font(.mad(size, .bold))
            .tracking(-size * 0.03)
            .foregroundColor(theme.ink)
            .lineSpacing(-2)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
            .accessibilityAddTraits(.isHeader)
    }
}
struct Body: View {
    @Environment(\.theme) var theme
    let text: String
    var bold = false
    var size: CGFloat = 17
    var body: some View {
        Text(text)
            .font(.mad(size, bold ? .semibold : .regular))
            .foregroundColor(bold ? theme.ink : theme.sub)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
    }
}
struct Heading: View {
    @Environment(\.theme) var theme
    let text: String
    var body: some View {
        Text(text).font(.mad(20, .semibold)).foregroundColor(theme.ink).frame(maxWidth: .infinity, alignment: .leading).accessibilityAddTraits(.isHeader)
    }
}

/// The pigment jar: six slots that fill, one per daily, weekend or endless board.
struct JarView: View {
    let filled: Int
    private let colors = ["#cf3a68", "#e4472f", "#f0a81f", "#43a99a", "#3b93c6", "#7a3f9c"]
    var body: some View {
        HStack(spacing: 5) {
            ForEach(0..<JAR, id: \.self) { i in
                Capsule()
                    .fill(i < filled ? Color(hex: colors[i % 6]) : Color.clear)
                    .overlay(Capsule().stroke(i < filled ? Color(hex: colors[i % 6]) : Color(hex: "#8f8f8f"), lineWidth: 2))
                    .frame(height: 14)
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Pigment jar, \(filled) of \(JAR) full")
    }
}

/// A small board with a label under it, that opens the board.
struct MiniBoard: View {
    @Environment(\.theme) var theme
    @EnvironmentObject var m: AppModel
    let id: String
    let label: String
    var sub: String? = nil
    var starred = false
    var showSolved = false
    var body: some View {
        let pl = m.pl
        let b = m.e.board(id)
        let look: [Int]? = showSolved ? nil : m.look(id)
        Button(action: { m.open(id) }) {
            VStack(spacing: 6) {
                MosaicView(board: b, perm: look, turn: false).frame(height: 86)
                HStack(spacing: 4) {
                    Text(label).font(.mad(15, .semibold)).foregroundColor(theme.ink)
                    if starred || pl.star[id] != nil { StarIcon(size: 14) }
                }
                if let s = sub { Text(s).font(.mad(14)).foregroundColor(theme.sub) }
            }
            .frame(maxWidth: .infinity)
        }
        .buttonStyle(.plain)
        .accessibilityLabel("\(label). \(sub ?? (pl.done[id] != nil ? "Finished" : "Open"))")
    }
}

/// A scrolling screen with room at the bottom, and two columns on a wide screen.
struct Screen<Left: View, Right: View>: View {
    @Environment(\.horizontalSizeClass) var hsc
    let left: Left
    let right: Right
    init(@ViewBuilder left: () -> Left, @ViewBuilder right: () -> Right) { self.left = left(); self.right = right() }
    var body: some View {
        ScrollView {
            if hsc == .regular {
                HStack(alignment: .top, spacing: 36) {
                    VStack(alignment: .leading, spacing: 14) { left }.frame(maxWidth: .infinity)
                    VStack(alignment: .leading, spacing: 14) { right }.frame(maxWidth: .infinity)
                }
                .padding(.horizontal, 32).padding(.top, 20).padding(.bottom, 40)
            } else {
                VStack(alignment: .leading, spacing: 14) { left; right }
                    .padding(.horizontal, 20).padding(.top, 14).padding(.bottom, 40)
            }
        }
    }
}

/// The move target: a large number in a black pill with a white outline.
struct TargetPill: View {
    let number: Int
    var body: some View {
        Text("\(number)")
            .font(.mad(28, .bold))
            .foregroundColor(.white)
            .frame(minWidth: 56, minHeight: 42)
            .padding(.horizontal, 16)
            .background(Capsule().fill(Color(hex: "#161616")))
            .overlay(Capsule().stroke(Color.white, lineWidth: 2))
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("Target \(number) moves")
    }
}
