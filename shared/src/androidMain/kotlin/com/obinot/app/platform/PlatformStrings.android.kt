package com.obinot.app.platform

import android.content.Context
import com.obinot.core.R

/**
 * [AppStrings] backed by Android string resources. The key is the resource
 * name (e.g. "processing_failed"); unknown keys echo themselves.
 */
private class AndroidAppStrings(private val context: Context) : AppStrings {
    override fun get(key: String, vararg args: Any?): String {
        val resId = when (key) {
            "backup_failed" -> R.string.backup_failed
            "backup_legacy_failed" -> R.string.backup_legacy_failed
            "backup_legacy_successful" -> R.string.backup_legacy_successful
            "backup_successful" -> R.string.backup_successful
            "error_ai_empty_text" -> R.string.error_ai_empty_text
            "error_ai_empty_transcript" -> R.string.error_ai_empty_transcript
            "error_api_key_missing" -> R.string.error_api_key_missing
            "error_api_key_required_engine" -> R.string.error_api_key_required_engine
            "error_api_key_required_transcribe" -> R.string.error_api_key_required_transcribe
            "error_audio_cannot_fit_groq" -> R.string.error_audio_cannot_fit_groq
            "error_audio_not_found_pending" -> R.string.error_audio_not_found_pending
            "error_explain_failed" -> R.string.error_explain_failed
            "error_file_exceeds_groq" -> R.string.error_file_exceeds_groq
            "error_file_ready" -> R.string.error_file_ready
            "error_generate_binot_failed" -> R.string.error_generate_binot_failed
            "error_no_audio_to_reanalyze" -> R.string.error_no_audio_to_reanalyze
            "error_no_speech_detected" -> R.string.error_no_speech_detected
            "error_note_empty" -> R.string.error_note_empty
            "http_400" -> R.string.http_400
            "http_401" -> R.string.http_401
            "http_402" -> R.string.http_402
            "http_403" -> R.string.http_403
            "http_404" -> R.string.http_404
            "http_408" -> R.string.http_408
            "http_413" -> R.string.http_413
            "http_415" -> R.string.http_415
            "http_422" -> R.string.http_422
            "http_429" -> R.string.http_429
            "http_500" -> R.string.http_500
            "http_502" -> R.string.http_502
            "http_503" -> R.string.http_503
            "http_504" -> R.string.http_504
            "http_generic" -> R.string.http_generic
            "loading_ai_structuring" -> R.string.loading_ai_structuring
            "loading_compressing" -> R.string.loading_compressing
            "loading_compressing_pct" -> R.string.loading_compressing_pct
            "loading_generating_binot" -> R.string.loading_generating_binot
            "loading_transcribing_groq" -> R.string.loading_transcribing_groq
            "loading_uploading_google" -> R.string.loading_uploading_google
            "processing_failed" -> R.string.processing_failed
            "restore_failed" -> R.string.restore_failed
            "restore_invalid" -> R.string.restore_invalid
            "restore_successful" -> R.string.restore_successful
            "restore_successful_legacy" -> R.string.restore_successful_legacy
            "result_export_markdown_failed" -> R.string.result_export_markdown_failed
            "result_export_markdown_success" -> R.string.result_export_markdown_success
            "result_share_binot_not_saved" -> R.string.result_share_binot_not_saved
            "result_share_binot_saved" -> R.string.result_share_binot_saved
            "update_download_failed" -> R.string.update_download_failed
            "update_http_error" -> R.string.update_http_error
            "update_install_failed" -> R.string.update_install_failed
            "update_network_error" -> R.string.update_network_error
            "update_no_apk" -> R.string.update_no_apk
            "update_no_release" -> R.string.update_no_release
            "update_server_limit" -> R.string.update_server_limit
            else -> return key
        }
        return if (args.isEmpty()) {
            context.getString(resId)
        } else {
            context.getString(resId, *args.map { it ?: "" }.toTypedArray())
        }
    }
}

actual fun appStrings(context: PlatformContext): AppStrings = AndroidAppStrings(context)
