package com.obinot.app.platform

/**
 * iOS [AppStrings]: Spanish templates mirroring the shared Compose resources
 * (`values-es/strings.xml`). Android resolves these from R.string; on iOS the
 * ViewModels would otherwise show raw keys. Unknown keys echo themselves.
 * Supports sequential `%1$s` / `%1$d` / `%%` placeholders.
 */
internal object IosAppStrings : AppStrings {
    private val templates: Map<String, String> = mapOf(
        "backup_failed" to "Falló el respaldo: %1\$s",
        "backup_legacy_failed" to "Falló el respaldo heredado: %1\$s",
        "backup_legacy_successful" to "¡Respaldo heredado exitoso!",
        "backup_successful" to "¡Respaldo exitoso!",
        "error_ai_empty_text" to "La IA no pudo procesar. Respuesta vacía del servidor.",
        "error_ai_empty_transcript" to "La IA no pudo procesar. Respuesta vacía del servidor.",
        "error_api_key_missing" to "Falta la clave API. Configurala en Ajustes.",
        "error_api_key_required_engine" to "Falta la clave API. Configurala en Ajustes.",
        "error_api_key_required_transcribe" to "Falta la clave API. Configurala en Ajustes.",
        "error_audio_cannot_fit_groq" to "Aun comprimido, este audio no entra en Groq. Cambiá a Gemini o a Dinámico.",
        "error_audio_not_found_pending" to "No se encontró el audio.",
        "error_explain_failed" to "No se pudo generar la explicación. Respuesta vacía.",
        "error_file_exceeds_groq" to "Archivo mayor a 25MB. Activá Compresión o cambiá a Gemini.",
        "error_file_ready" to "¡Archivo listo!",
        "error_generate_binot_failed" to "No se pudo generar el .binot",
        "error_no_audio_to_reanalyze" to "No hay audio para reanalizar.",
        "error_no_speech_detected" to "No se detectó voz clara en la grabación.",
        "error_note_empty" to "¡La nota está vacía!",
        "http_400" to "Solicitud incorrecta (400). Formato o datos no reconocidos.",
        "http_401" to "Clave API inválida (401). Verificala en Ajustes.",
        "http_402" to "Pago requerido (402). Revisá los datos de facturación de tu API.",
        "http_403" to "Acceso denegado (403). Tu clave no tiene permiso.",
        "http_404" to "No encontrado (404). Modelo o endpoint no encontrado. Revisá la configuración del proveedor.",
        "http_408" to "Tiempo de espera agotado (408). La solicitud tardó demasiado. Probá de nuevo.",
        "http_413" to "Carga muy grande (413). El archivo es muy grande.",
        "http_415" to "Tipo de medio no soportado (415). Probá con otro archivo de audio.",
        "http_422" to "Entidad no procesable (422). El servidor no pudo procesar la solicitud. Probá de nuevo o acortá el texto.",
        "http_429" to "Límite excedido (429). Demasiadas solicitudes. Esperá.",
        "http_500" to "Error del servidor (500). Problema del proveedor. Probá después.",
        "http_502" to "Bad Gateway (502). Probá de nuevo en un momento.",
        "http_503" to "Servicio no disponible (503). Servidor de IA sobrecargado.",
        "http_504" to "Timeout del gateway (504). El servidor tardó demasiado en responder.",
        "http_generic" to "Error HTTP: %1\$d — Verificá tu conexión o clave API.",
        "loading_ai_structuring" to "La IA está estructurando tu nota…",
        "loading_compressing" to "Comprimiendo audio…",
        "loading_compressing_pct" to "Comprimiendo… %1\$d%%",
        "loading_generating_binot" to "Generando .binot seguro…",
        "loading_transcribing_groq" to "Transcribiendo con Groq…",
        "loading_uploading_google" to "Subiendo audio a Google…",
        "processing_failed" to "Falló el procesamiento: %1\$s",
        "restore_failed" to "Falló la restauración: %1\$s",
        "restore_invalid" to "Archivo de respaldo inválido.",
        "restore_successful" to "¡Restauración exitosa!",
        "restore_successful_legacy" to "¡Restauración exitosa! (formato heredado)",
        "result_export_markdown_failed" to "No se pudo exportar Markdown",
        "result_export_markdown_success" to "Archivo Markdown listo",
        "result_share_binot_not_saved" to "Listo para compartir (no se pudo guardar en Documentos)",
        "result_share_binot_saved" to "Guardado en Documentos y listo para compartir",
        "update_download_failed" to "El sistema falló al descargar",
        "update_http_error" to "Error HTTP: %1\$d",
        "update_install_failed" to "Falló la instalación",
        "update_network_error" to "Error de red (verificá internet)",
        "update_no_apk" to "No se encontró APK en el release",
        "update_no_release" to "No hay releases disponibles",
        "update_server_limit" to "Límite del servidor (probá en 1 hora)"
    )

    override fun get(key: String, vararg args: Any?): String {
        val template = templates[key] ?: return key
        if (args.isEmpty()) return template.replace("%%", "%")
        var out = template
        args.forEachIndexed { index, arg ->
            val value = arg?.toString() ?: ""
            out = out.replace("%${index + 1}\$s", value)
            out = out.replace("%${index + 1}\$d", value)
        }
        return out.replace("%%", "%")
    }
}
