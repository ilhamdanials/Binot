import SwiftUI
import Shared

@main
struct ObinotApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}

struct ContentView: View {
    var body: some View {
        VStack(spacing: 18) {
            Image(systemName: "waveform")
                .font(.system(size: 56, weight: .bold))
                .foregroundStyle(.primary)
            Text("Obinot")
                .font(.largeTitle.bold())
            Text("Shared core connected")
                .font(.headline)
            Text(SharedCoreKt.sharedCoreVersion())
                .font(.footnote.monospaced())
                .foregroundStyle(.secondary)
        }
        .padding(32)
    }
}
