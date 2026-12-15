package com.obinot.core.data.api

import kotlinx.serialization.Serializable

object GeminiModels {
    const val FLASH_LITE = "gemini-3.5-flash-lite"
    const val FLASH = "gemini-3.8-flash"
}

object GroqModels {
    const val GPT_OSS_20B = "openai/gpt-oss-20b"
    const val GPT_OSS_120B = "openai/gpt-oss-120b"
    const val WHISPER = "whisper-large-v3-turbo"
}

@Serializable
data class GenerateContentRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null
)

@Serializable
data class Content(
    val parts: List<Part>
)

@Serializable
data class Part(
    val text: String? = null,
    val fileData: FileData? = null
)

@Serializable
data class FileData(
    val mimeType: String,
    val fileUri: String
)

@Serializable
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null,
    val error: GeminiError? = null
)

@Serializable
data class Candidate(
    val content: Content? = null
)

@Serializable
data class GeminiError(
    val message: String? = null
)

@Serializable
data class UploadResponse(
    val file: GeminiFile? = null,
    val error: GeminiError? = null
)

@Serializable
data class GeminiFile(
    val name: String,
    val uri: String,
    val mimeType: String,
    val state: String
)

@Serializable
data class GroqChatRequest(
    val model: String,
    val messages: List<GroqMessage>
)

@Serializable
data class GroqMessage(
    val role: String,
    val content: String
)

@Serializable
data class GroqChatResponse(
    val choices: List<GroqChoice>? = null
)

@Serializable
data class GroqChoice(
    val message: GroqMessage? = null
)

@Serializable
data class GroqAudioResponse(
    val text: String? = null
)

@Serializable
data class GithubRelease(
    val tag_name: String,
    val name: String? = null,
    val body: String? = null,
    val html_url: String? = null,
    val assets: List<GithubAsset>? = null,
    val published_at: String? = null
)

@Serializable
data class GithubAsset(
    val browser_download_url: String? = null
)
