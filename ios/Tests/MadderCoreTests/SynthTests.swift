import XCTest
@testable import MadderCore

final class SynthTests: XCTestCase {
    func peak(_ a: [Float]) -> Float { a.map { abs($0) }.max() ?? 0 }
    func biggestJump(_ a: [Float]) -> Float { zip(a, a.dropFirst()).map { abs($1 - $0) }.max() ?? 0 }

    func testTileNotesAreSoftAndEndQuietly() {
        for step in Synth.scale {
            for right in [false, true] {
                let s = Synth.tile(step: step, right: right)
                XCTAssertTrue(s.allSatisfy { $0.isFinite })
                XCTAssertGreaterThan(peak(s), 0.01); XCTAssertLessThan(peak(s), 0.06)
                XCTAssertEqual(s.first!, 0, accuracy: 1e-6, "fade in, no click")
                XCTAssertLessThan(abs(s.last!), 1e-4)
                XCTAssertLessThan(biggestJump(s), 0.01)
            }
        }
    }
    func testLighterColorsSoundHigher() {
        XCTAssertLessThan(Synth.step(forLightness: 0.2), Synth.step(forLightness: 0.9))
        XCTAssertEqual(Synth.step(forLightness: 0), 0); XCTAssertEqual(Synth.step(forLightness: 1), 24)
    }
    func testFanfareClimbsAndStaysGentle() {
        let l = (0..<40).map { Double($0) / 39 * 0.8 + 0.1 }
        let plain = Synth.fanfare(lightness: l, star: false), starred = Synth.fanfare(lightness: l, star: true)
        XCTAssertTrue(plain.allSatisfy { $0.isFinite }); XCTAssertLessThan(peak(starred), 0.25); XCTAssertGreaterThan(peak(plain), 0.02)
        XCTAssertGreaterThan(starred.enumerated().reduce(Float(0)) { $0 + ($1.offset > Int(1.4 * Synth.rate) ? abs($1.element) : 0) },
                             plain.enumerated().reduce(Float(0)) { $0 + ($1.offset > Int(1.4 * Synth.rate) ? abs($1.element) : 0) }, "a star adds high notes")
    }
    func testMusicIsContinuousQuietAndNeverSilent() {
        var m = Synth.Music(seed: "test")
        var all: [Float] = [], bounds: [Int] = []
        var seconds = 0.0
        while seconds < 70 { let c = m.nextChunk(); all += c.left; bounds.append(all.count); seconds += Double(c.left.count) / Synth.rate; XCTAssertEqual(c.left.count, c.right.count) }
        XCTAssertTrue(all.allSatisfy { $0.isFinite })
        XCTAssertLessThan(peak(all), 0.6, "never loud; the player scales it down further")
        XCTAssertGreaterThan(peak(all), 0.05)
        let jumps = zip(all, all.dropFirst()).map { abs($1 - $0) }
        // Where one chunk meets the next the wave must carry on as smoothly as it does everywhere else.
        for b in bounds.dropLast() {
            let around = (jumps[(b - 3000)..<(b - 2)] + jumps[(b + 2)..<(b + 3000)]).max()!
            XCTAssertLessThanOrEqual(jumps[b - 1], around * 1.25, "click where chunks meet at \(Double(b) / Synth.rate)s")
        }
        // never a silent gap: every second after the first few has some sound
        let sec = Int(Synth.rate)
        for s in 3..<Int(seconds) - 1 { let w = Array(all[(s * sec)..<((s + 1) * sec)]); XCTAssertGreaterThan(peak(w), 0.004, "silent at \(s)s") }
        // loudness swells slowly, not in jumps
        let rms = (0..<Int(seconds) - 1).map { s -> Double in let w = all[(s * sec)..<((s + 1) * sec)]; return sqrt(w.reduce(0.0) { $0 + Double($1 * $1) } / Double(sec)) }
        let steps = zip(rms.dropFirst(5), rms.dropFirst(6)).map { abs(20 * log10(max($1, 1e-9) / max($0, 1e-9))) }
        XCTAssertLessThan(steps.max() ?? 0, 6, "loudness changes by under 6 dB between seconds")
    }
    func rms(_ a: ArraySlice<Float>) -> Double { sqrt(a.reduce(0.0) { $0 + Double($1 * $1) } / Double(max(1, a.count))) }
    func testSoftMusicSitsBelowTileNotes() {
        var m = Synth.Music(seed: "level"); var all: [Float] = []
        for _ in 0..<5 { all += m.nextChunk().left }
        let music = rms(all[Int(15 * Synth.rate)..<Int(30 * Synth.rate)]), tile = rms(Synth.tile(step: 12)[0..<17640])
        XCTAssertLessThan(music * Double(Synth.musicLevels[1]), tile, "Soft music stays under a tile note")
        XCTAssertGreaterThan(Synth.musicLevels[2], Synth.musicLevels[1])
    }
    func testMusicIsRepeatableFromItsSeed() {
        var a = Synth.Music(seed: "x"), b = Synth.Music(seed: "x")
        XCTAssertEqual(a.nextChunk().left, b.nextChunk().left)
    }
}
