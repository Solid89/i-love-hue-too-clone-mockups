import SwiftUI
import MadderCore

extension Color {
    /// "#rrggbb"
    init(hex: String) {
        let u = Array(hex.utf8)
        func d(_ c: UInt8) -> Double { c <= 57 ? Double(Int(c) - 48) : Double(Int(c | 32) - 97 + 10) }
        if u.count >= 7 {
            let r = (d(u[1]) * 16 + d(u[2])) / 255
            let g = (d(u[3]) * 16 + d(u[4])) / 255
            let b = (d(u[5]) * 16 + d(u[6])) / 255
            self.init(.sRGB, red: r, green: g, blue: b, opacity: 1)
        } else {
            self.init(.sRGB, red: 0.5, green: 0.5, blue: 0.5, opacity: 1)
        }
    }
}

/// The colors a screen is drawn in. Dark backgrounds get light ink.
struct Theme {
    var bg: Color
    var ink: Color
    var sub: Color
    var line: Color
    var dark: Bool
    var bgHex: String

    static func from(hex: String) -> Theme {
        let dark = lab(hex)[0] < 0.6
        if hex == "#c9c9c9" {
            return Theme(bg: Color(hex: hex), ink: Color(hex: "#161616"), sub: Color(hex: "#454545"), line: Color(hex: "#8f8f8f"), dark: false, bgHex: hex)
        }
        return Theme(bg: Color(hex: hex),
                     ink: dark ? Color.white : Color(hex: "#161616"),
                     sub: Color(hex: dark ? "#dcdcdc" : "#454545"),
                     line: Color(hex: dark ? "#a2a2a2" : "#777777"),
                     dark: dark, bgHex: hex)
    }
    static let gray = Theme.from(hex: "#c9c9c9")
    static let night = Theme(bg: Color(hex: "#14152a"), ink: .white, sub: Color(hex: "#cfd0e6"), line: Color(hex: "#6c6e94"), dark: true, bgHex: "#14152a")
}

private struct ThemeKey: EnvironmentKey { static let defaultValue = Theme.gray }
extension EnvironmentValues {
    var theme: Theme {
        get { self[ThemeKey.self] }
        set { self[ThemeKey.self] = newValue }
    }
}

enum MadWeight { case regular, medium, semibold, bold }

extension Font {
    /// Familjen Grotesk, the web game's typeface. If it fails to load, the system font is used instead.
    static func mad(_ size: CGFloat, _ weight: MadWeight = .regular) -> Font {
        let name: String
        switch weight {
        case .regular: name = "FamiljenGrotesk-Regular"
        case .medium: name = "FamiljenGrotesk-Medium"
        case .semibold: name = "FamiljenGrotesk-SemiBold"
        case .bold: name = "FamiljenGrotesk-Bold"
        }
        return Font.custom(name, size: size)
    }
}
