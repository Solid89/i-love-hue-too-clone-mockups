import Foundation

// Colors in OKLab, repeatable randomness and plain calendar days. Each piece does exactly what the web version does,
// so a board made here is the same board the web game makes.

public typealias Lab = [Double]

/// JavaScript's Math.round: halves go up.
@inline(__always) func jsRound(_ x: Double) -> Double { (x + 0.5).rounded(.down) }

func toLin(_ c: Double) -> Double { c <= 0.04045 ? c / 12.92 : pow((c + 0.055) / 1.055, 2.4) }
func toS(_ v: Double) -> Double {
    let c = max(0, min(1, v))
    return c <= 0.0031308 ? 12.92 * c : 1.055 * pow(c, 1 / 2.4) - 0.055
}

public func lab(_ h: String) -> Lab {
    let u = Array(h.utf8)
    func byte(_ i: Int) -> Double {
        func d(_ c: UInt8) -> Int { c <= 57 ? Int(c) - 48 : Int(c | 32) - 97 + 10 }
        return toLin(Double(d(u[i]) * 16 + d(u[i + 1])) / 255)
    }
    let r = byte(1), g = byte(3), b = byte(5)
    let l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
    let m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
    let s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
    return [0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s,
            1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s,
            0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s]
}

public func hex(_ L: Lab) -> String {
    func cube(_ x: Double) -> Double { x * x * x }
    let l = cube(L[0] + 0.3963377774 * L[1] + 0.2158037573 * L[2])
    let m = cube(L[0] - 0.1055613458 * L[1] - 0.0638541728 * L[2])
    let s = cube(L[0] - 0.0894841775 * L[1] - 1.291485548 * L[2])
    let ch = [4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
              -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
              -0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s]
    let digits = Array("0123456789abcdef")
    var out = "#"
    for c in ch {
        let v = Int(jsRound(toS(c) * 255))
        out.append(digits[v >> 4]); out.append(digits[v & 15])
    }
    return out
}

public func mix(_ a: Lab, _ b: Lab, _ t: Double) -> Lab { [a[0] * (1 - t) + b[0] * t, a[1] * (1 - t) + b[1] * t, a[2] * (1 - t) + b[2] * t] }
public func dist(_ a: Lab, _ b: Lab) -> Double { sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])) }
func chroma(_ c: Lab) -> Double { hypot(c[1], c[2]) }

public func ramp(_ stops: [String], _ t: Double) -> Lab {
    let x = max(0, min(1, t)) * Double(stops.count - 1)
    let i = min(stops.count - 2, Int(x.rounded(.down)))
    return mix(lab(stops[i]), lab(stops[i + 1]), x - Double(i))
}

// ---- repeatable randomness, so everyone gets the same daily board

public struct Rng {
    var h: UInt32
    public init(_ s: String) {
        var h: UInt32 = 2166136261
        for u in s.utf16 { h ^= UInt32(u); h = h &* 16777619 }
        self.h = h
    }
    public mutating func next() -> Double {
        h = h &+ 0x6D2B79F5
        var t = (h ^ (h >> 15)) &* (1 | h)
        t = (t &+ ((t ^ (t >> 7)) &* (61 | t))) ^ t
        return Double(t ^ (t >> 14)) / 4294967296
    }
    /// Floor of next() * n.
    mutating func below(_ n: Int) -> Int { Int((next() * Double(n)).rounded(.down)) }
    /// The same shuffle the web game does: walk down from the end.
    mutating func shuffle<T>(_ a: inout [T]) {
        var i = a.count - 1
        while i > 0 { let j = below(i + 1); a.swapAt(i, j); i -= 1 }
    }
}

// ---- days are plain "YYYY-MM-DD" keys

func pad2(_ n: Int) -> String { n < 10 ? "0\(n)" : "\(n)" }

func daysFromCivil(_ y0: Int, _ m: Int, _ d: Int) -> Int {
    let y = m <= 2 ? y0 - 1 : y0
    let era = (y >= 0 ? y : y - 399) / 400
    let yoe = y - era * 400
    let doy = (153 * (m + (m > 2 ? -3 : 9)) + 2) / 5 + d - 1
    let doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097 + doe - 719468
}

func civilFromDays(_ z0: Int) -> (Int, Int, Int) {
    let z = z0 + 719468
    let era = (z >= 0 ? z : z - 146096) / 146097
    let doe = z - era * 146097
    let yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    let doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    let mp = (5 * doy + 2) / 153
    let d = doy - (153 * mp + 2) / 5 + 1
    let m = mp < 10 ? mp + 3 : mp - 9
    return (yoe + era * 400 + (m <= 2 ? 1 : 0), m, d)
}

public func dayNum(_ key: String) -> Int {
    let p = key.split(separator: "-").map { Int($0) ?? 0 }
    return daysFromCivil(p[0], p[1], p[2])
}
public func numKey(_ n: Int) -> String { let (y, m, d) = civilFromDays(n); return "\(y)-\(pad2(m))-\(pad2(d))" }

/// Today by the phone's own calendar.
public func dayKey(_ date: Date = Date(), calendar: Calendar = .current) -> String {
    let c = calendar.dateComponents([.year, .month, .day], from: date)
    return "\(c.year!)-\(pad2(c.month!))-\(pad2(c.day!))"
}

private let weekdays = ["Thursday", "Friday", "Saturday", "Sunday", "Monday", "Tuesday", "Wednesday"]
public let monthNames = ["January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"]
/// "Saturday, 26 December" style text (no locale surprises).
public func dateText(_ key: String, weekday: Bool = true, year: Bool = false) -> String {
    let n = dayNum(key), (y, m, d) = civilFromDays(n)
    var s = "\(d) \(monthNames[m - 1])"
    if year { s += " \(y)" }
    return weekday ? "\(weekdays[((n % 7) + 7) % 7]), \(s)" : s
}
