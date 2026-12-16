import SwiftUI

/// Native Settings screen (5c-3), backed by `SettingsBridge` (shared DataStore).
/// Every field writes through to the same persisted settings the Compose
/// screens and the Android app use, so changes apply to both worlds.
struct SettingsView: View {
    @ObservedObject var bridge: SettingsBridge
    let appVersion: String

    @State private var geminiKeyDraft = ""
    @State private var groqKeyDraft = ""
    @State private var showDeleteConfirm = false
    @State private var deletedAll = false

    private struct IntOption: Identifiable {
        let id: Int
        let name: String
    }

    private struct StringOption: Identifiable {
        let id: String
        let name: String
    }

    // Values mirror the shared SettingsRepository / SettingsViewModel constants.
    private static let providers: [IntOption] = [
        IntOption(id: 0, name: "Google Gemini"),
        IntOption(id: 1, name: "Groq"),
        IntOption(id: 2, name: "Dinámico (fallback)")
    ]

    private static let aiLanguages: [StringOption] = [
        "System", "English", "Indonesia", "Spanish", "French", "German",
        "Chinese (Simplified)", "Chinese (Traditional)", "Japanese", "Korean",
        "Arabic", "Russian", "Portuguese", "Italian", "Hindi", "Bengali", "Urdu",
        "Turkish", "Vietnamese", "Thai", "Dutch", "Polish", "Swedish", "Malay"
    ].map { StringOption(id: $0, name: $0 == "System" ? "Idioma del sistema" : $0) }

    private static let colorStyles: [IntOption] = [
        IntOption(id: 0, name: "Tonal Spot"),
        IntOption(id: 1, name: "Vibrant"),
        IntOption(id: 2, name: "Expressive"),
        IntOption(id: 3, name: "Fruit Salad"),
        IntOption(id: 4, name: "Neutral"),
        IntOption(id: 5, name: "Fidelity"),
        IntOption(id: 6, name: "Monochrome"),
        IntOption(id: 7, name: "Duo Mode")
    ]

    private static let themeModes: [IntOption] = [
        IntOption(id: 0, name: "Sistema"),
        IntOption(id: 1, name: "Claro"),
        IntOption(id: 2, name: "Oscuro"),
        IntOption(id: 3, name: "AMOLED")
    ]

    private static let appLanguages: [StringOption] = [
        StringOption(id: "device", name: "Idioma del dispositivo"),
        StringOption(id: "es", name: "Español"),
        StringOption(id: "en", name: "English"),
        StringOption(id: "de", name: "Deutsch")
    ]

    var body: some View {
        Form {
            aiSection
            appearanceSection
            profileSection
            dataSection
            aboutSection
        }
        .navigationTitle("Ajustes")
        .task {
            if !bridge.isLoaded { await bridge.load() }
        }
        .onChange(of: bridge.isLoaded) { loaded in
            guard loaded else { return }
            geminiKeyDraft = bridge.geminiKey
            groqKeyDraft = bridge.groqKey
        }
        // Persist each field as soon as it changes (only after load(), so the
        // defaults are never written over the stored values).
        .onChange(of: bridge.aiProvider) { value in
            guard bridge.isLoaded else { return }
            Task { await bridge.saveAiProvider(value) }
        }
        .onChange(of: bridge.aiLanguage) { value in
            guard bridge.isLoaded else { return }
            Task { await bridge.saveAiLanguage(value) }
        }
        .onChange(of: bridge.blurEnabled) { value in
            guard bridge.isLoaded else { return }
            Task { await bridge.saveBlurEnabled(value) }
        }
        .onChange(of: bridge.colorStyle) { value in
            guard bridge.isLoaded else { return }
            Task { await bridge.saveColorStyle(value) }
        }
        .onChange(of: bridge.themeMode) { value in
            guard bridge.isLoaded else { return }
            Task { await bridge.saveThemeMode(value) }
        }
        .onChange(of: bridge.userName) { value in
            guard bridge.isLoaded else { return }
            Task { await bridge.saveUserName(value) }
        }
        .onChange(of: bridge.appLanguage) { value in
            guard bridge.isLoaded else { return }
            Task { await bridge.saveAppLanguage(value) }
        }
        .confirmationDialog(
            "¿Borrar todas las notas?",
            isPresented: $showDeleteConfirm,
            titleVisibility: .visible
        ) {
            Button("Borrar todo", role: .destructive) {
                Task {
                    await bridge.deleteAllNotes()
                    deletedAll = true
                }
            }
            Button("Cancelar", role: .cancel) {}
        } message: {
            Text("Esta acción no se puede deshacer.")
        }
    }

    private var aiSection: some View {
        Section("Asistente de IA") {
            Picker("Proveedor", selection: $bridge.aiProvider) {
                ForEach(Self.providers) { item in
                    Text(item.name).tag(item.id)
                }
            }
            Picker("Idioma de resúmenes", selection: $bridge.aiLanguage) {
                ForEach(Self.aiLanguages) { item in
                    Text(item.name).tag(item.id)
                }
            }
            SecureField("Clave de Gemini", text: $geminiKeyDraft)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
            HStack {
                Button("Guardar clave de Gemini") {
                    let key = geminiKeyDraft
                    Task { await bridge.saveGeminiKey(key) }
                }
                .disabled(geminiKeyDraft.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                Spacer()
                Text(bridge.hasGeminiKey ? "Configurada" : "Sin configurar")
                    .font(.footnote)
                    .foregroundStyle(bridge.hasGeminiKey ? Color.green : Color.secondary)
            }
            SecureField("Clave de Groq", text: $groqKeyDraft)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
            HStack {
                Button("Guardar clave de Groq") {
                    let key = groqKeyDraft
                    Task { await bridge.saveGroqKey(key) }
                }
                .disabled(groqKeyDraft.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                Spacer()
                Text(bridge.hasGroqKey ? "Configurada" : "Sin configurar")
                    .font(.footnote)
                    .foregroundStyle(bridge.hasGroqKey ? Color.green : Color.secondary)
            }
        }
    }

    private var appearanceSection: some View {
        Section("Apariencia") {
            Picker("Tema", selection: $bridge.themeMode) {
                ForEach(Self.themeModes) { item in
                    Text(item.name).tag(item.id)
                }
            }
            Picker("Estilo de color", selection: $bridge.colorStyle) {
                ForEach(Self.colorStyles) { item in
                    Text(item.name).tag(item.id)
                }
            }
            Toggle("Efecto esmerilado", isOn: $bridge.blurEnabled)
        }
    }

    private var profileSection: some View {
        Section("Perfil e idioma") {
            TextField("Tu nombre", text: $bridge.userName)
                .textInputAutocapitalization(.words)
            Picker("Idioma de la app", selection: $bridge.appLanguage) {
                ForEach(Self.appLanguages) { item in
                    Text(item.name).tag(item.id)
                }
            }
        }
    }

    private var dataSection: some View {
        Section("Datos") {
            Button("Borrar todas las notas", role: .destructive) {
                showDeleteConfirm = true
            }
            if deletedAll {
                Text("Todas las notas fueron borradas.")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
        }
    }

    private var aboutSection: some View {
        Section("Acerca de") {
            LabeledContent("Versión", value: appVersion)
            Text("Obinot · Licencia Apache 2.0")
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
    }
}

#Preview {
    NavigationStack {
        SettingsView(bridge: SettingsBridge(), appVersion: "3.0 (6)")
    }
}