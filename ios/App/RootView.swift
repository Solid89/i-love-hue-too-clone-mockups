import SwiftUI
import MadderCore

@main
struct MadderApp: App {
    @StateObject private var model = AppModel()
    @Environment(\.scenePhase) private var phase

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(model)
                .onChange(of: phase) { p in
                    if p == .active { model.refreshDay(); model.applyAudio() }
                    else { model.pauseAudio(); model.save() }
                }
        }
    }
}

struct RootView: View {
    @EnvironmentObject var m: AppModel

    private var theme: Theme {
        let pl = m.pl
        if m.session != nil { return Theme.from(hex: m.e.bgOpen(pl, pl.bg) ? BGS[pl.bg].color : "#c9c9c9") }
        if m.tab == .event { return Theme.night }
        return Theme.gray
    }

    var body: some View {
        let t = theme
        ZStack {
            t.bg.ignoresSafeArea()
            if m.session != nil {
                PlayView()
            } else {
                VStack(spacing: 0) {
                    Group {
                        switch current {
                        case .path: PathView()
                        case .today: TodayView()
                        case .event: EventView()
                        case .shelf: ShelfView()
                        case .mix: MixView()
                        case .you: YouView()
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    TabBar(current: current)
                }
            }
        }
        .environment(\.theme, t)
        .preferredColorScheme(t.dark ? .dark : .light)
        .animation(.easeInOut(duration: 0.35), value: t.bgHex)
        .font(.mad(17))
    }

    /// The tab shown now. A tab that is not open yet falls back to the path.
    private var current: Tab { m.tabOpen(m.tab) || m.tab == .you || m.tab == .path ? m.tab : .path }
}

struct TabBar: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme
    let current: Tab

    var body: some View {
        let tabs: [Tab] = [.path] + m.openTabs.filter { $0 != .path } + [.you]
        VStack(spacing: 0) {
            Rectangle().fill(theme.line).frame(height: 1)
            HStack(spacing: 0) {
                ForEach(tabs, id: \.self) { t in
                    Button(action: { m.tab = t; if t != .shelf { m.shelfAt = nil } }) {
                        Text(t.title)
                            .font(.mad(16, t == current ? .bold : .regular))
                            .foregroundColor(t == current ? theme.ink : theme.sub)
                            .frame(maxWidth: .infinity, minHeight: 52)
                            .overlay(alignment: .top) { if t == current { Rectangle().fill(theme.ink).frame(height: 3) } }
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(t == current ? .isSelected : [])
                }
            }
        }
        .background(theme.bg)
    }
}
