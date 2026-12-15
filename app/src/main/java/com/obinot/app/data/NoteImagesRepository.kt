package com.obinot.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Imagen derivada de una nota, obtenida desde la API pública de Wikipedia /
 * Wikimedia Commons. Nunca se persiste en Room ni en `.binot`/`.binotbak`:
 * es contenido efímero cacheado en memoria + caché de imágenes de Coil.
 */
@Immutable
data class NoteImage(
    val id: String,
    val thumbUrl: String,
    val fullUrl: String,
    val pageUrl: String,
    val caption: String,
    val author: String,
    val license: String,
    val width: Int,
    val height: Int
)

object NoteImagesRepository {

    private const val USER_AGENT = "Obinot/2.3 (Android; https://github.com/LexicoON/Obinot)"
    private const val MAX_RESULTS = 8
    private const val MAX_CACHE_ENTRIES = 16
    private const val MIN_WIDTH = 320
    private const val MIN_HEIGHT = 200

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /** LRU en memoria. Sin dependencias de Android para poder testearlo en JVM. */
    private val cache = object : LinkedHashMap<String, List<NoteImage>>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, List<NoteImage>>?
        ): Boolean = size > MAX_CACHE_ENTRIES
    }

    private val BINOT_META_REGEX = Regex("<!--BINOT_META:.*?-->")
    private val NON_WORD_REGEX = Regex("[^\\p{L}\\p{N}\\s]+")
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val HTML_TAG_REGEX = Regex("<[^>]*>")
    private val NUMERIC_ENTITY_REGEX = Regex("&#(?:x([0-9a-fA-F]+)|([0-9]+));")

    private val SUPPORTED_WIKI_LANGUAGES = setOf(
        "en", "es", "de", "fr", "pt", "it", "ja", "ko", "zh", "ar", "ru",
        "hi", "bn", "ur", "tr", "vi", "th", "nl", "pl", "sv", "ms", "id"
    )

    private val LANGUAGE_NAMES = mapOf(
        "english" to "en", "spanish" to "es", "german" to "de", "french" to "fr",
        "portuguese" to "pt", "italian" to "it", "japanese" to "ja", "korean" to "ko",
        "russian" to "ru", "arabic" to "ar", "hindi" to "hi", "turkish" to "tr",
        "vietnamese" to "vi", "thai" to "th", "dutch" to "nl", "polish" to "pl",
        "swedish" to "sv", "malay" to "ms", "indonesia" to "id"
    )

    private val UNWANTED_TITLE_KEYWORDS = listOf(
        "logo", "icon", "flag", "symbol", "question_book", "ambox", "edit-",
        "disambig", "padlock", "commons-", "wiki-letter", "sound-icon", "folder"
    )

    fun isOnline(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            true
        }
    }

    /** Devuelve el resultado ya cacheado en memoria para esta consulta, si existe. */
    fun cached(title: String, labels: List<String>, language: String): List<NoteImage>? {
        val query = buildWikipediaQuery(title, labels) ?: return null
        val key = "${mapToWikiLanguage(language)}|$query"
        return synchronized(cache) { cache[key] }
    }

    /**
     * Busca imágenes relacionadas con la nota. Devuelve lista vacía si no hay
     * query válida, no hay red o la API falla (la UI simplemente oculta el carrusel).
     */
    suspend fun fetch(
        context: Context,
        title: String,
        labels: List<String>,
        language: String
    ): List<NoteImage> = withContext(Dispatchers.IO) {
        val query = buildWikipediaQuery(title, labels) ?: return@withContext emptyList()
        val wikiLanguage = mapToWikiLanguage(language)
        val cacheKey = "$wikiLanguage|$query"
        synchronized(cache) { cache[cacheKey] }?.let { return@withContext it }
        if (!isOnline(context)) return@withContext emptyList()

        try {
            val url = "https://$wikiLanguage.wikipedia.org/w/api.php".toHttpUrl().newBuilder()
                .addQueryParameter("action", "query")
                .addQueryParameter("format", "json")
                .addQueryParameter("generator", "search")
                .addQueryParameter("gsrnamespace", "6")
                .addQueryParameter("gsrlimit", "12")
                .addQueryParameter("gsrsearch", "filetype:bitmap $query")
                .addQueryParameter("prop", "imageinfo")
                .addQueryParameter("iiprop", "url|extmetadata|mime|size")
                .addQueryParameter("iiurlwidth", "1280")
                .build()
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            val body = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                response.body?.string()
            } ?: return@withContext emptyList()

            val parsed = parseWikipediaResponse(body).take(MAX_RESULTS)
            synchronized(cache) { cache[cacheKey] = parsed }
            parsed
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    suspend fun download(url: String): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                response.body?.bytes()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    internal fun parseWikipediaResponse(json: String): List<NoteImage> {
        val pages = JSONObject(json)
            .optJSONObject("query")
            ?.optJSONObject("pages")
            ?: return emptyList()

        val entries = mutableListOf<Pair<Int, NoteImage>>()
        val keys = pages.keys()
        while (keys.hasNext()) {
            val page = pages.optJSONObject(keys.next()) ?: continue
            val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
            val mime = info.optString("mime").lowercase(Locale.ROOT)
            if (mime != "image/jpeg" && mime != "image/png" && mime != "image/webp") continue

            val width = info.optInt("width")
            val height = info.optInt("height")
            if (width < MIN_WIDTH || height < MIN_HEIGHT) continue

            val title = page.optString("title")
            if (title.isBlank() || isUnwantedImageTitle(title)) continue

            val thumb = info.optString("thumburl").ifBlank { info.optString("url") }
            val full = info.optString("url").ifBlank { thumb }
            val pageUrl = info.optString("descriptionurl")
            if (thumb.isBlank() || pageUrl.isBlank()) continue

            val meta = info.optJSONObject("extmetadata")
            val caption = cleanMetadataText(
                meta?.optJSONObject("ImageDescription")?.optString("value").orEmpty()
            )
            val author = cleanMetadataText(
                meta?.optJSONObject("Artist")?.optString("value").orEmpty()
            )
            val license = cleanMetadataText(
                meta?.optJSONObject("LicenseShortName")?.optString("value").orEmpty()
            )
            val index = page.optInt("index", Int.MAX_VALUE)
            entries.add(
                index to NoteImage(
                    id = title,
                    thumbUrl = thumb,
                    fullUrl = full,
                    pageUrl = pageUrl,
                    caption = caption.ifBlank { title.removePrefix("File:") },
                    author = author,
                    license = license,
                    width = width,
                    height = height
                )
            )
        }
        return entries.sortedBy { it.first }.map { it.second }
    }

    internal fun buildWikipediaQuery(title: String, labels: List<String>): String? {
        val cleanedTitle = title
            .replace(BINOT_META_REGEX, " ")
            .replace(NON_WORD_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
        val titleWords = cleanedTitle.split(" ")
            .filter { it.isNotBlank() }
            .take(6)
            .joinToString(" ")
        if (titleWords.count { it.isLetterOrDigit() } >= 3) return titleWords

        val labelQuery = labels.asSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString(" ")
        return labelQuery.takeIf { it.isNotBlank() }
    }

    internal fun mapToWikiLanguage(language: String): String {
        val normalized = if (language.isBlank() || language.equals("device", ignoreCase = true)) {
            Locale.getDefault().language
        } else {
            language
        }
        val lower = normalized.lowercase(Locale.ROOT)
        LANGUAGE_NAMES[lower]?.let { return it }
        val code = lower.substringBefore('-').substringBefore('_')
        return if (code in SUPPORTED_WIKI_LANGUAGES) code else "en"
    }

    internal fun cleanMetadataText(raw: String): String {
        if (raw.isBlank()) return ""
        var text = raw.replace(HTML_TAG_REGEX, " ")
        text = text
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
        text = NUMERIC_ENTITY_REGEX.replace(text) { match ->
            val code = match.groupValues[1].toIntOrNull(16)
                ?: match.groupValues[2].toIntOrNull(10)
            if (code != null && code in 0..0x10FFFF) String(Character.toChars(code)) else ""
        }
        return text.replace(WHITESPACE_REGEX, " ").trim()
    }

    internal fun isUnwantedImageTitle(title: String): Boolean {
        val lower = title.lowercase(Locale.ROOT)
        return UNWANTED_TITLE_KEYWORDS.any { lower.contains(it) }
    }
}
