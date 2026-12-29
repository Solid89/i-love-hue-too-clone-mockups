import AVFoundation
import UIKit
import MadderCore

/// Plays the notes and music that MadderCore's Synth makes. Everything is quiet and mixes with whatever else is playing.
final class SoundPlayer {
    private let engine = AVAudioEngine()
    private let mono = AVAudioFormat(standardFormatWithSampleRate: Synth.rate, channels: 1)!
    private let stereo = AVAudioFormat(standardFormatWithSampleRate: Synth.rate, channels: 2)!
    private var voices: [AVAudioPlayerNode] = []
    private var nextVoice = 0
    private var cache: [String: AVAudioPCMBuffer] = [:]
    private let musicNode = AVAudioPlayerNode()
    private let musicMixer = AVAudioMixerNode()
    private let queue = DispatchQueue(label: "madder.music", qos: .utility)
    private var music = Synth.Music(seed: UUID().uuidString)
    private var queuedSeconds = 0.0
    private var wantMusic = false
    private var built = false

    var muted = false
    private(set) var musicLevel = 1

    private func build() {
        if built { return }
        built = true
        for _ in 0..<6 {
            let n = AVAudioPlayerNode()
            engine.attach(n)
            engine.connect(n, to: engine.mainMixerNode, format: mono)
            voices.append(n)
        }
        engine.attach(musicNode)
        engine.attach(musicMixer)
        engine.connect(musicNode, to: musicMixer, format: stereo)
        engine.connect(musicMixer, to: engine.mainMixerNode, format: stereo)
        musicMixer.outputVolume = 0
        NotificationCenter.default.addObserver(forName: AVAudioSession.interruptionNotification, object: nil, queue: .main) { [weak self] note in
            guard let self = self else { return }
            let raw = note.userInfo?[AVAudioSessionInterruptionTypeKey] as? UInt ?? 0
            if raw == AVAudioSession.InterruptionType.ended.rawValue { self.resume() }
        }
    }

    private func start() -> Bool {
        build()
        if engine.isRunning { return true }
        do {
            try AVAudioSession.sharedInstance().setCategory(.ambient, mode: .default, options: [.mixWithOthers])
            try AVAudioSession.sharedInstance().setActive(true)
            try engine.start()
            return true
        } catch {
            return false
        }
    }

    private func buffer(_ key: String, _ make: () -> [Float]) -> AVAudioPCMBuffer? {
        if let b = cache[key] { return b }
        let s = make()
        guard let buf = AVAudioPCMBuffer(pcmFormat: mono, frameCapacity: AVAudioFrameCount(s.count)) else { return nil }
        buf.frameLength = AVAudioFrameCount(s.count)
        if let p = buf.floatChannelData?[0] { for i in 0..<s.count { p[i] = s[i] } }
        cache[key] = buf
        return buf
    }

    private func play(_ buf: AVAudioPCMBuffer, after delay: Double) {
        let go = { [weak self] in
            guard let self = self, self.start() else { return }
            let v = self.voices[self.nextVoice % self.voices.count]
            self.nextVoice += 1
            v.stop()
            v.scheduleBuffer(buf, at: nil, options: [], completionHandler: nil)
            v.play()
        }
        if delay > 0 { DispatchQueue.main.asyncAfter(deadline: .now() + delay, execute: go) } else { go() }
    }

    /// One tile's note: higher for lighter colors.
    func note(lightness: Double, volume: Double = 0.026, right: Bool = false, after: Double = 0) {
        if muted { return }
        let step = Synth.step(forLightness: lightness)
        let key = "n\(step)/\(Int(volume * 1000))/\(right)"
        if let b = buffer(key, { Synth.tile(step: step, volume: volume, right: right) }) { play(b, after: after) }
    }

    func chord() {
        if muted { return }
        for (i, s) in [0, 7, 12].enumerated() {
            if let b = buffer("c\(s)", { Synth.tile(step: s, volume: 0.05) }) { play(b, after: Double(i) * 0.1) }
        }
    }

    func fanfare(board: Board, star: Bool) {
        if muted { return }
        let l = board.labs.map { $0[0] }
        if let b = buffer("f\(board.id)/\(star)", { Synth.fanfare(lightness: l, star: star) }) { play(b, after: 0) }
    }

    // ---- music

    func setMusic(level: Int, active: Bool) {
        musicLevel = level
        let on = level > 0 && active
        if on {
            if !start() { return }
            musicMixer.outputVolume = Synth.musicLevels[min(level, Synth.musicLevels.count - 1)]
            if !wantMusic { wantMusic = true; queue.async { [weak self] in self?.fill() } }
        } else if wantMusic {
            wantMusic = false
            musicMixer.outputVolume = 0
            musicNode.stop()
            queue.async { [weak self] in self?.queuedSeconds = 0 }
        }
    }

    func resume() {
        if wantMusic { wantMusic = false; setMusic(level: musicLevel, active: true) }
    }

    private func fill() {
        while wantMusic && queuedSeconds < 22 {
            let c = music.nextChunk()
            let n = c.left.count
            guard wantMusic, let buf = AVAudioPCMBuffer(pcmFormat: stereo, frameCapacity: AVAudioFrameCount(n)) else { return }
            buf.frameLength = AVAudioFrameCount(n)
            if let ch = buf.floatChannelData {
                for i in 0..<n { ch[0][i] = c.left[i]; ch[1][i] = c.right[i] }
            }
            let seconds = Double(n) / Synth.rate
            queuedSeconds += seconds
            musicNode.scheduleBuffer(buf, at: nil, options: [], completionHandler: { [weak self] in
                self?.queue.async {
                    guard let self = self else { return }
                    self.queuedSeconds = max(0, self.queuedSeconds - seconds)
                    self.fill()
                }
            })
            if !musicNode.isPlaying { musicNode.play() }
        }
    }
}

@MainActor
enum Haptics {
    static func pick() { UIImpactFeedbackGenerator(style: .light).impactOccurred(intensity: 0.6) }
    static func land() { UIImpactFeedbackGenerator(style: .soft).impactOccurred(intensity: 0.8) }
    static func win() { UINotificationFeedbackGenerator().notificationOccurred(.success) }
}
