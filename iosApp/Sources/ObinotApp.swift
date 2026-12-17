import SwiftUI
import UIKit
import Shared

@main
struct ObinotApp: App {
    var body: some Scene {
        WindowGroup {
            ComposeView()
                .ignoresSafeArea(.all)
                .onOpenURL { url in
                    Task { await handleIncomingFile(url) }
                }
        }
    }
}

/// Hosts the shared Compose Multiplatform UI (onboarding, record, history,
/// result, trash and settings) inside UIKit.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

/// Opens `.binot` documents shared from the Files app: copies the
/// (security-scoped) URL into a temp file and lets the shared Kotlin layer
/// import it and open the note in Compose.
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
        }
    } catch {
        // No se pudo copiar el archivo entrante; se ignora.
    }
}
