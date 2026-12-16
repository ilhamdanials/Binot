import Foundation
import Shared

/// Thin Swift wrapper around the shared Kotlin `IosAppBridge` (5c-3).
/// SKIE exposes the Kotlin `suspend fun`s as Swift `async` functions, so this
/// class can load/save the real persisted settings (DataStore) with `await`.
@MainActor
final class SettingsBridge: ObservableObject {
    @Published var geminiKey: String = ""
    @Published var groqKey: String = ""
    @Published var aiProvider: Int = 0
    @Published var aiLanguage: String = "system"
    @Published var blurEnabled: Bool = true
    @Published var colorStyle: Int = 7
    @Published var themeMode: Int = 0
    @Published var userName: String = ""
    @Published var appLanguage: String = "device"

    /// Loads the persisted settings from the shared layer (call from `.task {}`).
    func load() async {
        do {
            geminiKey = try await IosAppBridge.shared.readGeminiKey()
            groqKey = try await IosAppBridge.shared.readGroqKey()
            aiProvider = Int(try await IosAppBridge.shared.readAiProvider())
            aiLanguage = try await IosAppBridge.shared.readAiLanguage()
            blurEnabled = try await IosAppBridge.shared.readBlurEnabled()
            colorStyle = Int(try await IosAppBridge.shared.readColorStyle())
            themeMode = Int(try await IosAppBridge.shared.readThemeMode())
            userName = try await IosAppBridge.shared.readUserName()
            appLanguage = try await IosAppBridge.shared.readAppLanguage()
        } catch {
            // Keep defaults; settings remain usable for the session.
        }
    }

    func saveGeminiKey(_ key: String) async {
        try? await IosAppBridge.shared.saveGeminiKey(key: key)
    }

    func saveGroqKey(_ key: String) async {
        try? await IosAppBridge.shared.saveGroqKey(key: key)
    }

    func saveAiProvider(_ provider: Int) async {
        try? await IosAppBridge.shared.saveAiProvider(provider: Int32(provider))
    }

    func saveAiLanguage(_ language: String) async {
        try? await IosAppBridge.shared.saveAiLanguage(language: language)
    }

    func saveBlurEnabled(_ enabled: Bool) async {
        try? await IosAppBridge.shared.saveBlurEnabled(enabled: enabled)
    }

    func saveColorStyle(_ style: Int) async {
        try? await IosAppBridge.shared.saveColorStyle(style: Int32(style))
    }

    func saveThemeMode(_ mode: Int) async {
        try? await IosAppBridge.shared.saveThemeMode(mode: Int32(mode))
    }

    func saveUserName(_ name: String) async {
        try? await IosAppBridge.shared.saveUserName(name: name)
    }

    func saveAppLanguage(_ lang: String) async {
        try? await IosAppBridge.shared.saveAppLanguage(lang: lang)
    }
}
