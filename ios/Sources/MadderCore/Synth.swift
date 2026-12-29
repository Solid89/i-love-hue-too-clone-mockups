import Foundation

/// Sound made from numbers. It follows the web game's notes and its slow generated music, and returns plain samples
/// so the same code can be checked on any machine and played with AVAudioEngine on the phone.
public enum Synth {
    public static let rate = 44100.0
    /// Steps from G (196 Hz) that every tile note comes from, lower for darker colors.
    public static let scale = [0, 2, 4, 7, 9, 12, 14, 16, 19, 21, 24]
    public static func frequency(_ step: Int) -> Double { 196 * pow(2, Double(step) / 12) }

    /// The scale step for a color: lighter colors sound higher.
    public static func step(forLightness l: Double) -> Int {
        scale[max(0, min(10, Int(jsRound((l - 0.25) * 14))))]
    }

    /// One soft note: three overtones, a short fade in, then a long fade out. Mirrors the web game's `tone`.
    static func addTone(_ out: inout [Float], step: Int, at: Double, volume: Double, length: Double) {
        let f = frequency(step)
        for (k, g) in [(1.0, 1.0), (2.0, 0.22), (3.0, 0.06)] {
            let v0 = volume * g, t1 = 0.045, t2 = length / pow(k, 0.5)
            let start = Int(at * rate), end = min(out.count, start + Int((length + 0.05) * rate))
            if start >= end { continue }
            let w = 2 * Double.pi * f * k / rate
            for i in start..<end {
                let t = Double(i - start) / rate
                let env: Double = t < t1 ? v0 * t / t1 : t < t2 ? v0 * pow(0.0001 / v0, (t - t1) / (t2 - t1)) : 0
                out[i] += Float(sin(w * Double(i - start)) * env)
            }
        }
    }

    /// The note for one tile. With `right`, a fifth above follows it: the sound of a tile that landed well.
    public static func tile(step: Int, volume: Double = 0.026, right: Bool = false) -> [Float] {
        var out = [Float](repeating: 0, count: Int(rate * (right ? 1.3 : 0.9)))
        addTone(&out, step: step, at: 0, volume: volume, length: 0.8)
        if right { addTone(&out, step: step + 7, at: 0.14, volume: volume * 0.7, length: 1) }
        return out
    }

    /// The win sound: a climb through the board's own lightness, with three high notes more for a star.
    public static func fanfare(lightness: [Double], star: Bool) -> [Float] {
        let n = 7, count = lightness.count
        let order = lightness.enumerated().sorted { $0.element < $1.element }.map { $0.offset }
        var out = [Float](repeating: 0, count: Int(rate * 3.6))
        var last = -1
        for k in 0..<n {
            let idx = order[Int((Double(k) / Double(n - 1) * Double(count - 1)).rounded(.down))]
            let s0 = scale.firstIndex(of: step(forLightness: lightness[idx])) ?? 0
            let s = min(10, max(s0, last + 1))
            last = s
            addTone(&out, step: scale[s], at: 0.2 + Double(k) * 0.15, volume: 0.036, length: 1.7)
        }
        if star { for (s, t) in [(28, 1.4), (31, 1.55), (36, 1.7)] { addTone(&out, step: s, at: t, volume: 0.018, length: 1.8) } }
        return out
    }

    // ---- music: slow chords and stray bells, made up as it plays, in the same key as the tile notes

    /// Steps from G.
    public static let chords: [[Int]] = [[-24, -5, 2, 4, 11], [-27, -3, 4, 7, 14], [-19, -7, 0, 4, 11], [-17, -5, 2, 9, 14], [-24, -1, 7, 9, 14], [-19, -3, 4, 7, 16]]
    public static let next: [[Int]] = [[1, 2, 5], [2, 3, 5], [0, 3, 4], [0, 1, 4], [1, 2, 5], [0, 3, 4]]
    /// Off, Soft, Fuller.
    public static let musicLevels: [Float] = [0, 0.11, 0.24]

    static func triangle(_ x: Double) -> Double {
        var s = 0.0
        for k in 0..<4 { s += (k % 2 == 0 ? 1 : -1) * sin(Double(2 * k + 1) * x) / Double((2 * k + 1) * (2 * k + 1)) }
        return s * 8 / (Double.pi * Double.pi)
    }

    /// One held note with a slow rise, a hold and a long fall (the web's `hum`).
    static func addHum(_ out: inout [Float], step: Int, at: Double, volume: Double, rise: Double, hold: Double, fall: Double, soft: Bool) {
        let f = frequency(step)
        let start = Int(at * rate), end = min(out.count, start + Int((rise + hold + fall * 1.8) * rate))
        if start >= end { return }
        for cents in (soft ? [0.0] : [-5.0, 5.0]) {
            let w = 2 * Double.pi * f * pow(2, cents / 1200) / rate
            for i in start..<end {
                let t = Double(i - start) / rate
                let env: Double
                if t < rise { env = volume * t / rise }
                else if t < rise + hold { env = volume }
                else { env = volume * exp(-(t - rise - hold) / (fall / 4)) }
                let x = w * Double(i - start)
                out[i] += Float((soft ? sin(x) : triangle(x)) * env)
            }
        }
    }

    /// One chord with a few bells, as seconds of dry sound (including its long tail) and how long until the next chord begins.
    public static func phrase(chord k: Int, rng r: inout Rng) -> (samples: [Float], beat: Double) {
        let len = 9 + r.next() * 4
        var out = [Float](repeating: 0, count: Int(rate * (len + 13)))
        for (i, s) in chords[k].enumerated() {
            addHum(&out, step: s, at: Double(i) * 0.35, volume: i == 0 ? 0.05 : 0.028, rise: 3.6, hold: len - 4.2, fall: 6, soft: i == 0)
        }
        let bells = Int((r.next() * 4).rounded(.down))
        for _ in 0..<bells {
            let t = 2.5 + r.next() * (len - 3)
            let s = [12, 14, 16, 19, 21, 24][Int((r.next() * 6).rounded(.down))]
            addHum(&out, step: s, at: t, volume: 0.022, rise: 0.06, hold: 0, fall: 3.4, soft: true)
            if r.next() < 0.35 { addHum(&out, step: s + (s % 12 == 4 ? 3 : -5), at: t + 0.7, volume: 0.013, rise: 0.08, hold: 0, fall: 3.2, soft: true) }
        }
        return (out, len)
    }

    /// Soft room echo: a few feedback delays with the highs rounded off, different on each ear.
    public struct Room {
        var lines: [[[Float]]]   // [channel][line] delay buffers
        var pos: [[Int]]
        var damp: [[Float]]
        var ap: [[[Float]]]
        var apPos: [[Int]]
        static let delays: [[Int]] = [[1687, 1601, 2053, 2251], [1759, 1663, 2111, 2347]]
        static let allpass: [[Int]] = [[556, 441], [579, 463]]
        public init() {
            lines = Self.delays.map { $0.map { [Float](repeating: 0, count: $0) } }
            pos = Self.delays.map { $0.map { _ in 0 } }
            damp = Self.delays.map { $0.map { _ in 0 } }
            ap = Self.allpass.map { $0.map { [Float](repeating: 0, count: $0) } }
            apPos = Self.allpass.map { $0.map { _ in 0 } }
        }
        /// Adds the echo of `dry` to it and returns the two ears. The echo keeps ringing across calls.
        public mutating func process(_ dry: [Float], wet: Float = 0.8) -> (left: [Float], right: [Float]) {
            var ch = [[Float]](repeating: [Float](repeating: 0, count: dry.count), count: 2)
            let fb: Float = 0.86, lp: Float = 0.35
            for c in 0..<2 {
                for i in 0..<dry.count {
                    var s: Float = 0
                    for l in 0..<4 {
                        let p = pos[c][l], y = lines[c][l][p]
                        damp[c][l] += (y - damp[c][l]) * lp
                        lines[c][l][p] = dry[i] * 0.25 + damp[c][l] * fb
                        pos[c][l] = (p + 1) % lines[c][l].count
                        s += y
                    }
                    s *= 0.5
                    for a in 0..<2 {
                        let p = apPos[c][a], d = ap[c][a][p]
                        let y = -s * 0.5 + d
                        ap[c][a][p] = s + d * 0.5
                        apPos[c][a] = (p + 1) % ap[c][a].count
                        s = y
                    }
                    ch[c][i] = dry[i] + s * wet
                }
            }
            return (ch[0], ch[1])
        }
    }

    /// The music, one chord at a time. Each call returns the next stretch of sound, ready to queue after the last.
    public struct Music {
        var rng: Rng
        var chord = 0
        var tail: [Float] = []
        var room = Room()
        var soften: Float = 0
        public init(seed: String) { rng = Rng(seed) }

        public mutating func nextChunk() -> (left: [Float], right: [Float]) {
            let (dry, beat) = Synth.phrase(chord: chord, rng: &rng)
            let q = Synth.next[chord]
            chord = q[Int((rng.next() * Double(q.count)).rounded(.down))]
            var mixed = dry
            for i in 0..<min(tail.count, mixed.count) { mixed[i] += tail[i] }
            let n = Int(beat * Synth.rate)
            tail = Array(mixed[n...])
            let chunk = Array(mixed[0..<n])
            // soften the highs a little, then add the room
            var soft = chunk, y = soften
            for i in 0..<soft.count { y += (soft[i] - y) * 0.45; soft[i] = y }
            soften = y
            return room.process(soft)
        }
    }
}
