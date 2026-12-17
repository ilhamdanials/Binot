import Foundation
import Shared

/// Thin Swift wrapper around the shared Kotlin `IosAppBridge` (5c-3).
/// SKIE exposes the Kotlin `suspend fun`s as Swift `async` functions, so this
/// class can load/save the real persisted settings (DataStore) with `await`.
///
/// Note: SKIE boxes primitive return values of `async` functions in
/// `KotlinInt` / `KotlinBoolean` (both `NSNumber` subclasses), hence the
/// `Int(truncating:)` and `.boolValue` conversions when reading.
@MainActor
final class SettingsBridge: ObservableObject {
    @Published var geminiKey: String = ""
    @Published var groqKey: String = ""
    @Published var aiProvider: Int = 0
    @Published var aiLanguage: String = "System"
    @Published var blurEnabled: Bool = true
    @Published var colorStyle: Int = 7
    @Published var themeMode: Int = 0
    @Published var userName: String = ""
    @Published var appLanguage: String = "device"

    /// True once `load()` finished, so `.onChange` handlers don't write the
    /// defaults back to DataStore while the persisted values are being read.
    @Published private(set) var isLoaded = false

    var hasGeminiKey: Bool {
        !geminiKey.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    var hasGroqKey: Bool {
        !groqKey.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    /// Loads the persisted settings from the shared layer (call from `.task {}`).
    func load() async {
        do {
            geminiKey = try await IosAppBridge.shared.readGeminiKey()
            groqKey = try await IosAppBridge.shared.readGroqKey()
            aiProvider = Int(truncating: try await IosAppBridge.shared.readAiProvider())
            aiLanguage = try await IosAppBridge.shared.readAiLanguage()
            blurEnabled = try await IosAppBridge.shared.readBlurEnabled().boolValue
            let rawStyle = Int(truncating: try await IosAppBridge.shared.readColorStyle())
            // iOS exposes two themes: Duotone (7) and Material (0).
            colorStyle = rawStyle == 7 ? 7 : 0
            themeMode = Int(truncating: try await IosAppBridge.shared.readThemeMode())
            userName = try await IosAppBridge.shared.readUserName()
            appLanguage = try await IosAppBridge.shared.readAppLanguage()
        } catch {
            // Keep defaults; settings remain usable for the session.
        }
        isLoaded = true
    }

    /// Immediate theme change: updates Compose via the shared event flow and
    /// persists to DataStore for the next launch.
    func setThemeMode(_ mode: Int) {
        themeMode = mode
        IosAppBridge.shared.setThemeModeEvent(mode: Int32(mode))
        Task { try? await IosAppBridge.shared.saveThemeMode(mode: Int32(mode)) }
    }

    func setColorStyle(_ style: Int) {
        colorStyle = style == 7 ? 7 : 0
        IosAppBridge.shared.setColorStyleEvent(style: Int32(colorStyle))
        Task { try? await IosAppBridge.shared.saveColorStyle(style: Int32(colorStyle)) }
    }

    func saveGeminiKey(_ key: String) async {
        let trimmed = key.trimmingCharacters(in: .whitespacesAndNewlines)
        geminiKey = trimmed
        try? await IosAppBridge.shared.saveGeminiKey(key: trimmed)
    }

    func saveGroqKey(_ key: String) async {
        let trimmed = key.trimmingCharacters(in: .whitespacesAndNewlines)
        groqKey = trimmed
        try? await IosAppBridge.shared.saveGroqKey(key: trimmed)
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

    func deleteAllNotes() async {
        try? await IosAppBridge.shared.deleteAllNotes()
    }
}