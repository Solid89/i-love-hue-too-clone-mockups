import SwiftUI
import MadderCore

/// Short answers about every part of the game. Open from You, any time.
struct HowToView: View {
    @Environment(\.dismiss) var dismiss
    @Environment(\.theme) var theme

    var body: some View {
        ZStack {
            theme.bg.ignoresSafeArea()
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Title(text: "How to play", size: 36)
                    Body(text: "Short answers. Nothing here is needed to start.", bold: true)
                    ForEach(Array(HOWTO.enumerated()), id: \.offset) { _, s in
                        NoteCard {
                            Heading(text: s.title)
                            Body(text: s.text, size: 16)
                        }
                    }
                    PillButton(title: "Back to You", filled: false) { dismiss() }
                }
                .frame(maxWidth: 640)
                .padding(.horizontal, 20).padding(.top, 20).padding(.bottom, 40)
                .frame(maxWidth: .infinity)
            }
        }
    }
}
