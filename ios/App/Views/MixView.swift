import SwiftUI
import MadderCore

private let thumbCounts: [String: Int] = ["hat": 3, "rhomb": 9, "seed": 12, "cairo": 8, "rose": 28, "brick": 8, "scale": 8, "floret": 7, "spiral": 25, "glass": 9]
private let shapeLabels: [String: String] = ["hat": "Hat", "rhomb": "Rhomb", "seed": "Seed", "cairo": "Cairo", "rose": "Rose", "brick": "Brick", "scale": "Scale", "floret": "Floret", "spiral": "Spiral", "glass": "Glass"]

struct MixView: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme

    var body: some View {
        let e = m.e
        let pl = m.pl
        let mx = pl.mix
        let id = "x:\(mx.shape):\(mx.cs.map(String.init).joined(separator: ","))" + (mx.size == 1 ? "" : ":\(mx.size)")
        let b = e.myBoard(pl, id)
        let mine = pl.found.keys.compactMap { Int($0) }.sorted { hue(e, $0) < hue(e, $1) }

        Screen(left: {
            Title(text: "Mix your own board")
            Body(text: "Pick a corner, then a pigment from your shelf.")
            AutoMosaic(board: b, perm: nil).frame(height: 280)
        }, right: {
            LazyVGrid(columns: [GridItem(.flexible(), spacing: 10), GridItem(.flexible(), spacing: 10)], spacing: 10) {
                ForEach(0..<min(4, mx.cs.count), id: \.self) { i in
                    let k = mx.cs[i]
                    Button(action: { m.corner = i }) {
                        HStack(spacing: 10) {
                            Dot(color: e.pigments[k].h, size: 30)
                            Text(e.pigments[k].n).font(.mad(16, .semibold)).foregroundColor(theme.ink).lineLimit(1).minimumScaleFactor(0.7)
                            Spacer(minLength: 0)
                        }
                        .padding(.horizontal, 12).frame(minHeight: 54)
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(m.corner == i ? theme.ink : theme.line, lineWidth: m.corner == i ? 3 : 1.5))
                    }
                    .buttonStyle(.plain)
                }
            }
            FlowLayout(spacing: 10) {
                ForEach(mine, id: \.self) { k in
                    Button(action: { m.update { $0.mix.cs[m.corner] = k } }) {
                        Circle().fill(Color(hex: e.pigments[k].h)).frame(width: 44, height: 44)
                            .overlay(Circle().stroke(theme.ink, lineWidth: mx.cs[m.corner] == k ? 4 : 0))
                            .overlay(Circle().stroke(Color.black.opacity(0.2), lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(e.pigments[k].n)
                }
            }
            Heading(text: "Tile shape")
            FlowLayout(spacing: 10) {
                ForEach(e.shapeKeys.filter { e.shapeOpen(pl, $0) }, id: \.self) { k in
                    Button(action: { m.update { $0.mix.shape = k } }) {
                        VStack(spacing: 4) {
                            ShapeThumb(engine: e, shape: k).frame(width: 64, height: 64)
                            Text(shapeLabels[k] ?? k).font(.mad(14, .medium)).foregroundColor(theme.ink)
                        }
                        .padding(8)
                        .overlay(RoundedRectangle(cornerRadius: 14).stroke(mx.shape == k ? theme.ink : theme.line, lineWidth: mx.shape == k ? 3 : 1.5))
                    }
                    .buttonStyle(.plain)
                }
            }
            Heading(text: "Size")
            Chips(items: ["Small", "Medium", "Large"], selected: mx.size) { i in m.update { $0.mix.size = i } }
            PillButton(title: pl.prog[id] != nil ? "Continue" : "Shuffle and play", filled: true) { m.open(id) }
            Body(text: "\(e.room(b)) tiles to sort\(pl.full == true ? "" : ", matched to your level").")
        })
    }

    private func hue(_ e: Engine, _ i: Int) -> Double {
        let l = lab(e.pigments[i].h)
        let a = atan2(l[2], l[1]) + 6.28
        return a.truncatingRemainder(dividingBy: 6.28)
    }
}

/// The middle of a shape's tiling, drawn as outlines.
struct ShapeThumb: View {
    @Environment(\.theme) var theme
    let engine: Engine
    let shape: String
    var body: some View {
        Canvas { ctx, size in
            let g = engine.geo(shape, 0)
            let S = g.S
            let cx = S.w / 2, cy = S.h / 2
            let near = g.c.indices.sorted { hyp2(g.c[$0], cx, cy) < hyp2(g.c[$1], cx, cy) }.prefix(thumbCounts[shape] ?? 8)
            var xs: [Double] = [], ys: [Double] = []
            for i in near {
                var k = 0
                while k + 1 < S.t[i].count { xs.append(S.t[i][k]); ys.append(S.t[i][k + 1]); k += 2 }
            }
            guard let x0 = xs.min(), let y0 = ys.min(), let x1 = xs.max(), let y1 = ys.max() else { return }
            let w = max(x1 - x0, y1 - y0)
            let sc = min(size.width, size.height) / (w * 1.06)
            for i in near {
                var path = Path()
                var k = 0
                while k + 1 < S.t[i].count {
                    let p = CGPoint(x: (S.t[i][k] - x0 + w * 0.03) * sc, y: (S.t[i][k + 1] - y0 + w * 0.03) * sc)
                    if k == 0 { path.move(to: p) } else { path.addLine(to: p) }
                    k += 2
                }
                path.closeSubpath()
                ctx.stroke(path, with: .color(Color(hex: "#161616")), style: StrokeStyle(lineWidth: max(1, w * 0.03 * sc), lineJoin: .round))
            }
        }
    }
    private func hyp2(_ c: [Double], _ x: Double, _ y: Double) -> Double { ((c[0] - x) * (c[0] - x) + (c[1] - y) * (c[1] - y)).squareRoot() }
}
