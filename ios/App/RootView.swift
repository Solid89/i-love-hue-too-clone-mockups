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
                    if p == .active { model.refreshDay(); model.applyAudio(); model.cloud.pull(); model.reportGameCenter() }
                    else { model.pauseAudio(); model.save(); model.refreshReminders() }
                }
        }
    }
}

struct RootView: View {
    @EnvironmentObject var m: AppModel
    @State private var showTitle = true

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
                if showCasual { CasualCard() }
            }
        }
        .overlay { if let id = m.card, !showTitle { TutorialCard(id: id).transition(.opacity) } }
        .overlay { if showTitle { TitleView { showTitle = false }.transition(.opacity) } }
        .environment(\.theme, t)
        .preferredColorScheme(t.dark ? .dark : .light)
        .animation(.easeInOut(duration: 0.35), value: t.bgHex)
        .font(.mad(17))
        .onChange(of: current) { m.coachTab($0) }
        .onChange(of: m.session == nil) { if $0 { m.coachTab(current) } }
    }

    /// Once, after level 5, on the path.
    private var showCasual: Bool { m.session == nil && current == .path && m.e.pathDone(m.pl) >= 5 && m.pl.cas != true }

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

/// A card that explains casual mode and lets the player turn it on or off.
struct CasualCard: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme
    var body: some View {
        let locking = m.pl.lock == true
        ZStack {
            Color.black.opacity(0.5).ignoresSafeArea()
            VStack(alignment: .leading, spacing: 12) {
                Text("Casual mode").font(.mad(30, .bold)).foregroundColor(theme.ink).accessibilityAddTraits(.isHeader)
                Body(text: "Tiles you move into the right place stay free, with no dot and no lock. You can move them again any time, and nothing tells you they are right.")
                Body(text: "Turn casual mode off and a correct tile gets a dot and locks in place on early boards.")
                Chips(items: ["Off", "On"], selected: locking ? 0 : 1) { i in m.update { $0.lock = i == 0 } }
                PillButton(title: "Done", filled: true) { m.update { $0.cas = true } }
                Body(text: "You can change this any time in You, under Casual mode.", size: 14)
            }
            .padding(24)
            .frame(maxWidth: 420)
            .background(RoundedRectangle(cornerRadius: 24).fill(theme.bg))
            .overlay(RoundedRectangle(cornerRadius: 24).stroke(theme.ink, lineWidth: 2))
            .padding(20)
        }
        .accessibilityAddTraits(.isModal)
    }
}

/// A one-time tutorial card. It comes back for nobody who has tapped Got it.
struct TutorialCard: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.theme) var theme
    let id: String
    var body: some View {
        let t = CARD_TEXT[id] ?? ["", ""]
        ZStack {
            Color.black.opacity(0.5).ignoresSafeArea()
            VStack(alignment: .leading, spacing: 12) {
                Text(t[0]).font(.mad(30, .bold)).foregroundColor(theme.ink).accessibilityAddTraits(.isHeader)
                ForEach(Array(t.dropFirst().enumerated()), id: \.offset) { _, p in Body(text: p) }
                PillButton(title: "Got it", filled: true) { m.dismissCard() }
            }
            .padding(24)
            .frame(maxWidth: 420)
            .background(RoundedRectangle(cornerRadius: 24).fill(theme.bg))
            .overlay(RoundedRectangle(cornerRadius: 24).stroke(theme.ink, lineWidth: 2))
            .padding(20)
        }
        .accessibilityAddTraits(.isModal)
    }
}

/// The page shown for a moment when the game opens. Tap to go straight in.
struct TitleView: View {
    @EnvironmentObject var m: AppModel
    @Environment(\.accessibilityReduceMotion) var calm
    let done: () -> Void
    @State private var shown = false
    @State private var turn = 0

    private let colors = ["#f3b32a", "#e4472f", "#d9477f", "#3338ad"]

    var body: some View {
        ZStack {
            Color(hex: "#a05679").ignoresSafeArea()
            VStack(spacing: 22) {
                HatView(hat: m.e.hat, color: colors[turn % colors.count])
                    .frame(width: 190, height: 150)
                    .scaleEffect(shown || calm ? 1 : 0.7)
                Text("Madder").font(.mad(56, .bold)).tracking(-2).foregroundColor(.white)
                Text("Collect the colors of history").font(.mad(18)).foregroundColor(Color.white.opacity(0.9))
            }
            .opacity(shown || calm ? 1 : 0)
        }
        .contentShape(Rectangle())
        .onTapGesture { done() }
        .accessibilityElement(children: .combine)
        .accessibilityLabel("Madder. Tap to start.")
        .accessibilityAddTraits(.isButton)
        .task {
            if !calm { withAnimation(.spring(response: 0.7, dampingFraction: 0.7)) { shown = true } }
            for _ in 0..<3 {
                try? await Task.sleep(nanoseconds: 450_000_000)
                withAnimation(.easeInOut(duration: 0.3)) { turn += 1 }
            }
            try? await Task.sleep(nanoseconds: 350_000_000)
            withAnimation(.easeOut(duration: 0.4)) { done() }
        }
    }
}
