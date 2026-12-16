import SwiftUI
import UIKit
import Shared

@main
struct ObinotApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    @AppStorage("obinot.onboarding_done") private var onboardingDone = false

    var body: some View {
        if onboardingDone {
            RootView()
        } else {
            OnboardingView { onboardingDone = true }
        }
    }
}

/// Hybrid shell (5c-4): the Compose entry hosts the core screens while SwiftUI
/// hosts the native ones (recording sheet, settings).
struct RootView: View {
    @State private var settings = SettingsModel()

    var body: some View {
        TabView {
            ComposeView()
                .ignoresSafeArea(.all)
                .tabItem { Label("Notas", systemImage: "list.bullet") }

            RecordingTab()
                .tabItem { Label("Grabar", systemImage: "mic.fill") }

            NavigationStack {
                SettingsView(
                    model: $settings,
                    apiKeyConfigured: !settings.apiKey.isEmpty,
                    appVersion: RootView.appVersion,
                    onChange: { _ in },
                    onSaveApiKey: { settings.apiKey = $0 },
                    onExportAll: {},
                    onImportBackup: {},
                    onDeleteAllNotes: {}
                )
            }
            .tabItem { Label("Ajustes", systemImage: "gearshape.fill") }
        }
    }

    private static var appVersion: String {
        let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "?"
        let build = Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? "?"
        return "\(version) (\(build))"
    }
}

/// Native record tab hosting the RecordingSheet. The finished file URL is kept
/// until the Kotlin bridge (transcription + note creation) is wired in.
struct RecordingTab: View {
    @State private var finishedURL: URL?
    @State private var showSheet = false

    var body: some View {
        VStack(spacing: 16) {
            if let url = finishedURL {
                Image(systemName: "checkmark.circle.fill")
                    .font(.system(size: 44))
                    .foregroundStyle(.green)
                Text("Grabación guardada")
                    .font(.headline)
                Text(url.lastPathComponent)
                    .font(.caption)
                    .foregroundStyle(.secondary)
                Button("Grabar otra") {
                    finishedURL = nil
                    showSheet = true
                }
                .buttonStyle(.borderedProminent)
            } else {
                Image(systemName: "waveform")
                    .font(.system(size: 44))
                    .foregroundStyle(.secondary)
                Text("Notas de voz")
                    .font(.headline)
                Button("Grabar nota") { showSheet = true }
                    .buttonStyle(.borderedProminent)
            }
        }
        .sheet(isPresented: $showSheet) {
            RecordingSheet(
                onFinish: { url in
                    finishedURL = url
                    showSheet = false
                },
                onCancel: { showSheet = false }
            )
        }
    }
}
