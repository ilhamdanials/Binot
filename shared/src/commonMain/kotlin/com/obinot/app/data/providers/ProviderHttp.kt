package com.obinot.app.data.providers

import com.obinot.core.data.api.GenerateContentRequest
import com.obinot.core.data.api.GenerateContentResponse
import com.obinot.core.data.api.GeminiFile
import com.obinot.core.data.api.GithubRelease
import com.obinot.core.data.api.GroqAudioResponse
import com.obinot.core.data.api.GroqChatRequest
import com.obinot.core.data.api.GroqChatResponse
import com.obinot.core.data.api.UploadResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path

/** HTTP status code of a failed Ktor call, or null when the failure is not an HTTP response. */
fun Throwable.httpStatusOrNull(): Int? = (this as? ResponseException)?.response?.status?.value

/** Body text of a failed Ktor response, or null when the failure is not an HTTP response. */
suspend fun Throwable.httpErrorBodyOrNull(): String? {
    val exception = this as? ResponseException ?: return null
    return runCatching { exception.response.bodyAsText() }.getOrNull()
}

internal fun readFileBytes(path: Path): ByteArray =
    FileSystem.SYSTEM.read(path) { readByteArray() }

internal fun fileSizeBytes(path: Path): Long =
    FileSystem.SYSTEM.metadataOrNull(path)?.size ?: 0L

/**
 * HTTP layer for the AI providers, GitHub updates and the onboarding key check.
 * Runs on Ktor so it can live in commonMain; the platform engine is provided
 * by [platformHttpClientEngine].
 */
internal object ProviderHttp {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    private val client: HttpClient by lazy {
        HttpClient(platformHttpClientEngine()) {
            expectSuccess = true
            install(ContentNegotiation) { json(json) }
            install(HttpTimeout) {
                requestTimeoutMillis = 120_000
                connectTimeoutMillis = 30_000
                socketTimeoutMillis = 90_000
            }
        }
    }

    private const val GEMINI_BASE = "https://generativelanguage.googleapis.com"
    private const val GROQ_BASE = "https://api.groq.com"
    private const val GITHUB_BASE = "https://api.github.com"

    suspend fun geminiGenerateContent(
        apiKey: String,
        model: String,
        request: GenerateContentRequest
    ): GenerateContentResponse =
        client.post("$GEMINI_BASE/v1beta/models/$model:generateContent") {
            parameter("key", apiKey)
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

    suspend fun geminiUploadFile(
        apiKey: String,
        fileBytes: ByteArray,
        mimeType: String
    ): UploadResponse =
        client.post("$GEMINI_BASE/upload/v1beta/files") {
            parameter("key", apiKey)
            header("X-Goog-Upload-Protocol", "raw")
            header("X-Goog-Upload-Header-Content-Length", fileBytes.size.toString())
            header("X-Goog-Upload-Header-Content-Type", mimeType)
            contentType(ContentType.parse(mimeType))
            setBody(fileBytes)
        }.body()

    suspend fun geminiGetFile(apiKey: String, name: String): GeminiFile =
        client.get("$GEMINI_BASE/v1beta/$name") {
            parameter("key", apiKey)
        }.body()

    suspend fun geminiDeleteFile(apiKey: String, name: String) {
        client.delete("$GEMINI_BASE/v1beta/$name") {
            parameter("key", apiKey)
        }
    }

    suspend fun groqChatCompletion(apiKey: String, request: GroqChatRequest): GroqChatResponse =
        client.post("$GROQ_BASE/openai/v1/chat/completions") {
            header(HttpHeaders.Authorization, "Bearer $apiKey")
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

    suspend fun groqTranscribe(apiKey: String, model: String, audioFile: Path): GroqAudioResponse =
        client.submitFormWithBinaryData(
            url = "$GROQ_BASE/openai/v1/audio/transcriptions",
            formData = formData {
                append(
                    "file",
                    readFileBytes(audioFile),
                    Headers.build {
                        append(HttpHeaders.ContentType, "audio/mp4")
                        append(HttpHeaders.ContentDisposition, "filename=\"${audioFile.name}\"")
                    }
                )
                append("model", model)
                append("response_format", "json")
            }
        ) {
            header(HttpHeaders.Authorization, "Bearer $apiKey")
        }.body()

    suspend fun githubLatestRelease(): GithubRelease =
        client.get("$GITHUB_BASE/repos/LexicoON/Obinot/releases/latest") {
            header(HttpHeaders.UserAgent, "ObinotApp")
        }.body()
}
