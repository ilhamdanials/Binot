import SwiftUI

/// Provisional plain-Swift model for the native Settings screen (5c-3).
/// Field names mirror the shared `SettingsRepository` keys so the host can map
/// `SettingsViewModel.state` (via SKIE) onto this struct without touching the view.
struct SettingsModel: Equatable {
    var providerId: String = "openai"
    var modelName: String = ""
    var apiKey: String = ""
    var language: String = "es"
    var summaryDetail: String = "medium"
    var customPrompt: String = ""
    var blurEnabled: Bool = true
    var duoMode: Bool = false
}

/// Native Settings screen (5c-3): pure presentation, all persistence is done by
/// the caller (`onChange` closure) so wiring to the shared ViewModel is one line.
struct SettingsView: View {
    @Binding var model: SettingsModel
    let apiKeyConfigured: Bool
    let appVersion: String

    let onChange: (SettingsModel) -> Void
    let onSaveApiKey: (String) -> Void
    let onExportAll: () -> Void
    let onImportBackup: () -> Void
    let onDeleteAllNotes: () -> Void

    @State private var showDeleteConfirm = false
    @State private var draftApiKey = ""

    private static let providers: [(id: String, name: String)] = [
        ("openai", "OpenAI"),
        ("anthropic", "Anthropic"),
        ("gemini", "Google Gemini"),
        ("mistral", "Mistral"),
        ("groq", "Groq"),
        ("openrouter", "OpenRouter"),
        ("ollama", "Ollama (local)")
    ]

    private static let languages: [(id: String, name: String)] = [
        ("es", "Español"),
        ("en", "English"),
        ("de", "Deutsch")
    ]

    private static let summaryDetails: [(id: String, name: String)] = [
        ("short", "Breve"),
        ("medium", "Media"),
        ("long", "Detallada")
    ]

    var body: some View {
        Form {
            aiSection
            appearanceSection
            dataSection
            aboutSection
        }
        .navigationTitle("Ajustes")
        .onChange(of: model) { newValue in
            onChange(newValue)
        }
        .confirmationDialog(
            "¿Borrar todas las notas?",
            isPresented: $showDeleteConfirm,
            titleVisibility: .visible
        ) {
            Button("Borrar todo", role: .destructive) { onDeleteAllNotes() }
            Button("Cancelar", role: .cancel) {}
        } message: {
            Text("Esta acción no se puede deshacer.")
        }
    }

    private var aiSection: some View {
        Section("Asistente de IA") {
            Picker("Proveedor", selection: $model.providerId) {
                ForEach(Self.providers, id: \.id) { item in
                    Text(item.name).tag(item.id)
                }
            }
            TextField("Modelo", text: $model.modelName)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
            SecureField("Clave API", text: $draftApiKey)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
            Button {
                onSaveApiKey(draftApiKey)
                draftApiKey = ""
            } label: {
                Text(apiKeyConfigured ? "Guardar nueva clave" : "Guardar clave")
            }
            .disabled(draftApiKey.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            Picker("Nivel de resumen", selection: $model.summaryDetail) {
                ForEach(Self.summaryDetails, id: \.id) { item in
                    Text(item.name).tag(item.id)
                }
            }
            TextField("Instrucciones personalizadas", text: $model.customPrompt, axis: .vertical)
                .lineLimit(3...6)
            Picker("Idioma de resúmenes", selection: $model.language) {
                ForEach(Self.languages, id: \.id) { item in
                    Text(item.name).tag(item.id)
                }
            }
        }
    }

    private var appearanceSection: some View {
        Section("Apariencia") {
            Toggle("Efecto esmerilado", isOn: $model.blurEnabled)
            Toggle("Modo dúo", isOn: $model.duoMode)
        }
    }

    private var dataSection: some View {
        Section("Datos") {
            Button("Exportar todas las notas (.binot)") { onExportAll() }
            Button("Importar copia de seguridad") { onImportBackup() }
            Button("Borrar todas las notas", role: .destructive) {
                showDeleteConfirm = true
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
        SettingsView(
            model: .constant(SettingsModel()),
            apiKeyConfigured: false,
            appVersion: "3.0 (6)",
            onChange: { _ in },
            onSaveApiKey: { _ in },
            onExportAll: {},
            onImportBackup: {},
            onDeleteAllNotes: {}
        )
    }
}
