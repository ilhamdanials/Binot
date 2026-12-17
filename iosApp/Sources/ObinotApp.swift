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

/// Hybrid shell: Compose hosts the core screens (History, Result, Trash) while
/// SwiftUI hosts the native ones (recording sheet, settings).
struct RootView: View {
    @StateObject private var settingsBridge = SettingsBridge()
    @State private var selectedTab = 0

    var body: some View {
        TabView(selection: $selectedTab) {
            ComposeView()
                .ignoresSafeArea(.all)
                .tabItem { Label("Notas", systemImage: "list.bullet") }
                .tag(0)

            RecordingTab(onRecordingReady: { selectedTab = 0 })
                .tabItem { Label("Grabar", systemImage: "mic.fill") }
                .tag(1)

            NavigationStack {
                SettingsView(
                    bridge: settingsBridge,
                    appVersion: RootView.appVersion
                )
            }
            .tabItem { Label("Ajustes", systemImage: "gearshape.fill") }
            .tag(2)
        }
        .task {
            if !settingsBridge.isLoaded { await settingsBridge.load() }
        }
        .onOpenURL { url in
            Task { await handleIncomingFile(url) }
        }
    }

    /// Opens `.binot` documents shared from the Files app: copies the
    /// (security-scoped) URL into a temp file, imports it through the shared
    /// Kotlin layer and switches to the notes tab so Compose can show it.
    @MainActor
    private func handleIncomingFile(_ url: URL) async {
        let scoped = url.startAccessingSecurityScopedResource()
        defer { if scoped { url.stopAccessingSecurityScopedResource() } }

        let tmp = FileManager.default.temporaryDirectory
            .appendingPathComponent("obinot-incoming-\(UUID().uuidString)-\(url.lastPathComponent)")
        do {
            try? FileManager.default.removeItem(at: tmp)
            try FileManager.default.copyItem(at: url, to: tmp)
            defer { try? FileManager.default.removeItem(at: tmp) }
            if let boxed = try await IosAppBridge.shared.importBinotFile(filePath: tmp.path) {
                _ = Int(truncating: boxed)
                selectedTab = 0
            }
        } catch {
            // No se pudo copiar el archivo entrante; se ignora silenciosamente.
        }
    }

    private static var appVersion: String {
        let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "?"
        let build = Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? "?"
        return "\(version) (\(build))"
    }
}

/// Native record tab hosting the RecordingSheet. Finished recordings are handed
/// to the shared Kotlin bridge (copy to `Documents/audio_records`, pending note
/// + transcription), and the temp file is removed only after a successful import.
struct RecordingTab: View {
    let onRecordingReady: () -> Void

    @State private var finishedURL: URL?
    @State private var showSheet = false
    @State private var isImporting = false
    @State private var errorMessage: String?

    var body: some View {
        VStack(spacing: 16) {
            if isImporting {
                ProgressView()
                Text("Procesando grabación…")
                    .font(.headline)
                Text("Transcribiendo tu nota…")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            } else if let url = finishedURL {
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

            if let message = errorMessage {
                Text(message)
                    .font(.footnote)
                    .foregroundStyle(.red)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, 24)
            }
        }
        .padding(.horizontal, 16)
        .sheet(isPresented: $showSheet) {
            RecordingSheet(
                onFinish: { url in
                    showSheet = false
                    Task { await importRecording(url) }
                },
                onCancel: { showSheet = false }
            )
        }
    }

    @MainActor
    private func importRecording(_ url: URL) async {
        isImporting = true
        errorMessage = nil
        defer { isImporting = false }
        do {
            if let boxed = try await IosAppBridge.shared.importRecording(filePath: url.path) {
                _ = Int(truncating: boxed)
                // Solo borrar el temporal después de importar correctamente.
                try? FileManager.default.removeItem(at: url)
                finishedURL = nil
                onRecordingReady()
            } else {
                finishedURL = url
                errorMessage = "No se pudo importar la grabación. Intentá de nuevo."
            }
        } catch {
            finishedURL = url
            errorMessage = "No se pudo importar la grabación: \(error.localizedDescription)"
        }
    }
}
