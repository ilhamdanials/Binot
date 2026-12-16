package com.obinot.app.data

import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.MultipartBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

import com.obinot.core.data.api.*

// --- Retrofit Services ---

interface GeminiApiService {
    /**
     * generateContent ahora recibe el modelo como parámetro.
     * Uso: GeminiModels.FLASH_LITE o GeminiModels.FLASH.
     */
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse

    @POST("upload/v1beta/files")
    suspend fun uploadFile(
        @Query("key") apiKey: String,
        @Header("X-Goog-Upload-Protocol") protocol: String = "raw",
        @Header("X-Goog-Upload-Header-Content-Length") contentLength: Long,
        @Header("X-Goog-Upload-Header-Content-Type") contentType: String,
        @Header("Content-Type") mimeType: String,
        @Body fileBytes: RequestBody
    ): UploadResponse

    @GET("v1beta/{name}")
    suspend fun getFile(
        @Path("name", encoded = true) name: String,
        @Query("key") apiKey: String
    ): GeminiFile

    @DELETE("v1beta/{name}")
    suspend fun deleteFile(
        @Path("name", encoded = true) name: String,
        @Query("key") apiKey: String
    )
}

interface GroqApiService {
    @POST("openai/v1/chat/completions")
    suspend fun generateContent(
        @Header("Authorization") authHeader: String,
        @Body request: GroqChatRequest
    ): GroqChatResponse

    @retrofit2.http.Multipart
    @POST("openai/v1/audio/transcriptions")
    suspend fun transcribeAudio(
        @Header("Authorization") authHeader: String,
        @retrofit2.http.Part file: MultipartBody.Part,
        @retrofit2.http.Part("model") model: RequestBody,
        @retrofit2.http.Part("response_format") responseFormat: RequestBody
    ): GroqAudioResponse
}

interface GithubApiService {
    // El repo pasó de "Binot-fix" a "Obinot". GitHub mantiene redirect automático
    // para clones viejos, pero la API de releases NO redirige entre repos renombrados
    // de forma consistente — por eso hay que apuntar directo al nombre nuevo.
    @Headers("User-Agent: ObinotApp")
    @GET("repos/LexicoON/Obinot/releases/latest")
    suspend fun getLatestRelease(): GithubRelease
}

object RetrofitClient {
    private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/"
    private const val GITHUB_BASE_URL = "https://api.github.com/"
    private const val GROQ_BASE_URL = "https://api.groq.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .build()

    val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(GEMINI_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    val groqService: GroqApiService by lazy {
        Retrofit.Builder()
            .baseUrl(GROQ_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GroqApiService::class.java)
    }

    val githubService: GithubApiService by lazy {
        Retrofit.Builder()
            .baseUrl(GITHUB_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GithubApiService::class.java)
    }
}