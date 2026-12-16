import SwiftUI

/// Native onboarding (5c-3): three pages, no shared-Kotlin dependency yet.
/// The host passes `onFinish` and (optionally) `onOpenSettings`; strings are
/// inline Spanish for now and will move to the shared string table in 5c-4.
struct OnboardingView: View {
    let onFinish: () -> Void

    @State private var page = 0

    private let pages: [Page] = [
        Page(
            symbol: "mic.fill",
            title: "Graba tus ideas",
            body: "Graba notas de voz y Obinot las transcribe y las organiza por ti."
        ),
        Page(
            symbol: "sparkles",
            title: "Resúmenes con IA",
            body: "Obtén resúmenes claros, preguntas de repaso y etiquetas automáticas de cada nota."
        ),
        Page(
            symbol: "tray.and.arrow.down.fill",
            title: "Todo en tu dispositivo",
            body: "Tus notas se guardan localmente. Puedes exportarlas o respaldarlas cuando quieras."
        )
    ]

    var body: some View {
        VStack(spacing: 0) {
            TabView(selection: $page) {
                ForEach(Array(pages.enumerated()), id: \.offset) { index, item in
                    VStack(spacing: 20) {
                        Spacer()
                        Image(systemName: item.symbol)
                            .font(.system(size: 56, weight: .semibold))
                            .foregroundStyle(Color.accentColor)
                            .frame(height: 72)
                        Text(item.title)
                            .font(.title.bold())
                            .multilineTextAlignment(.center)
                        Text(item.body)
                            .font(.body)
                            .foregroundStyle(.secondary)
                            .multilineTextAlignment(.center)
                            .padding(.horizontal, 28)
                        Spacer()
                    }
                    .tag(index)
                    .padding(.bottom, 40)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .always))

            Button {
                if page < pages.count - 1 {
                    withAnimation(.easeInOut(duration: 0.25)) { page += 1 }
                } else {
                    onFinish()
                }
            } label: {
                Text(page < pages.count - 1 ? "Continuar" : "Empezar")
                    .font(.headline)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 14)
            }
            .buttonStyle(.borderedProminent)
            .padding(.horizontal, 24)
            .padding(.bottom, 20)
        }
        .interactiveDismissDisabled()
    }

    private struct Page {
        let symbol: String
        let title: String
        let body: String
    }
}

#Preview {
    OnboardingView(onFinish: {})
}
