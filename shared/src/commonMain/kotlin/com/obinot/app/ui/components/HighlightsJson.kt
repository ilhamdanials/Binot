package com.obinot.app.ui.components

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Parses the JSON stored in NoteEntity.highlightsInfo:
 * an array of {"text": "...", "note": "...", "line": Int?, "start": Int?, "end": Int?}.
 * Pure kotlinx.serialization so it works on every platform (replaces org.json).
 */
fun parseHighlights(json: String?): List<HighlightItem> {
    if (json.isNullOrBlank() || json == "[]") return emptyList()
    return try {
        Json.parseToJsonElement(json).jsonArray.mapNotNull { element ->
            val obj = element.jsonObject
            val text = obj["text"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val note = obj["note"]?.jsonPrimitive?.content ?: ""
            HighlightItem(
                text = text,
                note = note,
                line = obj["line"]?.jsonPrimitive?.intOrNull ?: -1,
                start = obj["start"]?.jsonPrimitive?.intOrNull ?: -1,
                end = obj["end"]?.jsonPrimitive?.intOrNull ?: -1
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

/** Lenient entry of highlightsInfo used by the raw-transcript highlight rendering. */
data class RawHighlight(
    val text: String,
    val note: String,
    val line: Int,
    val start: Int,
    val end: Int
)

fun parseRawHighlights(json: String?): List<RawHighlight> {
    if (json.isNullOrBlank() || json == "[]") return emptyList()
    return try {
        Json.parseToJsonElement(json).jsonArray.mapNotNull { element ->
            val obj = element.jsonObject
            RawHighlight(
                text = obj["text"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null,
                note = obj["note"]?.jsonPrimitive?.contentOrNull ?: "",
                line = obj["line"]?.jsonPrimitive?.intOrNull ?: -1,
                start = obj["start"]?.jsonPrimitive?.intOrNull ?: -1,
                end = obj["end"]?.jsonPrimitive?.intOrNull ?: -1
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}
