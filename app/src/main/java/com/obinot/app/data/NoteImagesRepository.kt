package com.obinot.app.data

import android.util.Log
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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

    const val USER_AGENT = "Obinot/2.3 (Android; https://github.com/LexicoON/Obinot)"
    private const val TAG = "NoteImagesRepository"
    private const val MAX_RESULTS = 8
    private const val MAX_KEYWORDS = 5
    private const val MAX_RESULTS_PER_KEYWORD = 10
    private const val MAX_CACHE_ENTRIES = 32
    private const val MIN_WIDTH = 320
    private const val MIN_HEIGHT = 200
    private const val SUMMARY_KEYWORD_CHARS = 1200

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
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
    private val MD_HEADING_PREFIX_REGEX = Regex("^#{1,6}\\s+")
    private val MD_LIST_PREFIX_REGEX = Regex("^(?:[-*+]\\s+|\\d+\\.\\s+)")
    private val MD_CODE_FENCE_REGEX = Regex("```[\\s\\S]*?```")
    private val MD_LINK_REGEX = Regex("\\[([^\\]]+)]\\([^)]*\\)")
    private val URL_REGEX = Regex("https?://\\S+|www\\.\\S+", RegexOption.IGNORE_CASE)
    private val BOLD_REGEX = Regex("\\*\\*([^*]+)\\*\\*|__([^_]+)__")
    private val WORD_REGEX = Regex("[\\p{L}][\\p{L}\\p{N}]*")

    /**
     * Palabras vacías (artículos, preposiciones, conectores) y términos
     * estructurales típicos de un resumen. No aportan nada a una búsqueda de
     * imágenes y contaminan los resultados de Wikipedia/Commons.
     */
    private val KEYWORD_STOP_WORDS = setOf(
        // Inglés
        "the", "and", "for", "that", "this", "with", "from", "into", "onto", "about", "over",
        "under", "between", "through", "during", "before", "after", "above", "below", "such",
        "than", "then", "them", "they", "their", "there", "these", "those", "have", "has",
        "had", "was", "were", "are", "is", "be", "been", "being", "can", "could", "should",
        "would", "will", "shall", "may", "might", "must", "not", "but", "also", "more", "most",
        "some", "any", "all", "each", "every", "other", "another", "using", "used", "use",
        "uses", "via", "per", "its", "it", "as", "at", "by", "in", "of", "on", "or", "to",
        "an", "we", "you", "your", "our", "us", "he", "she", "his", "her", "who", "whom",
        "which", "what", "when", "where", "why", "how",
        // Español
        "que", "qué", "los", "las", "una", "unos", "unas", "del", "por", "para", "con", "sin",
        "como", "cómo", "más", "mas", "pero", "este", "esta", "estos", "estas", "ese", "esa",
        "esos", "esas", "sus", "son", "fue", "fueron", "ser", "han", "hay", "cada", "todo",
        "toda", "todos", "todas", "entre", "sobre", "desde", "hasta", "cuando", "cuándo",
        "donde", "dónde", "porque", "sino", "también", "tambien", "según", "segun", "hace",
        "puede", "pueden", "debe", "deben", "tiene", "tienen", "mediante", "través", "traves",
        "otro", "otra", "otros", "otras", "muy", "nos", "les", "ello", "ellos", "ellas",
        // Portugués
        "os", "as", "um", "uma", "uns", "umas", "de", "do", "da", "dos", "das", "e", "é",
        "em", "no", "na", "nos", "nas", "com", "ao", "aos", "à", "às", "se", "seu", "sua",
        // Francés
        "le", "la", "les", "des", "du", "et", "est", "pour", "dans", "avec", "sur", "par",
        "au", "aux", "ce", "cette", "ces", "qui", "dont", "où", "une", "un",
        // Alemán
        "der", "die", "das", "den", "dem", "ein", "eine", "einen", "einem", "einer", "und",
        "ist", "für", "mit", "von", "zu", "im", "auf", "aus", "als", "auch", "nicht",
        // Italiano
        "il", "lo", "gli", "di", "del", "della", "dei", "delle", "è", "per", "con", "da",
        "che",
        // Estructura de notas/resúmenes
        "summary", "resumen", "introduction", "introduccion", "introducción", "conclusion",
        "conclusión", "conclusiones", "overview", "example", "examples", "ejemplo", "ejemplos",
        "note", "notes", "nota", "notas", "point", "points", "punto", "puntos", "key", "clave",
        "claves", "main", "principal", "principales", "important", "importante", "importantes",
        "concept", "concepts", "concepto", "conceptos", "definition", "definicion", "definición",
        "characteristic", "characteristics", "caracteristica", "caracteristicas",
        "característica", "características", "advantage", "advantages", "ventaja", "ventajas",
        "disadvantage", "disadvantages", "desventaja", "desventajas", "application",
        "applications", "aplicacion", "aplicación", "aplicaciones", "function", "functions",
        "funcion", "función", "funciones", "type", "types", "tipo", "tipos", "process",
        "processes", "proceso", "procesos", "section", "seccion", "sección"
    )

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

    /** true si hay al menos una palabra clave útil (título, labels o resumen). */
    fun canSearch(title: String, labels: List<String>, summary: String): Boolean =
        buildSearchQueries(title, labels, summary).isNotEmpty()

    private fun noteKey(lang: String, keywords: List<String>): String =
        "$lang|note|" + keywords.joinToString("|") { it.lowercase(Locale.ROOT) }

    private fun keywordKey(lang: String, keyword: String): String =
        "$lang|kw|${keyword.lowercase(Locale.ROOT)}"

    /** Devuelve el resultado ya cacheado en memoria para esta nota, si existe. */
    fun cached(
        title: String,
        labels: List<String>,
        summary: String,
        language: String
    ): List<NoteImage>? {
        val keywords = buildSearchQueries(title, labels, summary)
        if (keywords.isEmpty()) return null
        for (lang in candidateLanguages(language)) {
            synchronized(cache) { cache[noteKey(lang, keywords)] }?.let { return it }
        }
        return null
    }

    private fun candidateLanguages(language: String): List<String> =
        listOf(mapToWikiLanguage(language), "en").distinct()

    /**
     * Extrae hasta 5 palabras clave de la nota y busca imágenes para cada una
     * en paralelo dentro de la Wikipedia del idioma. Luego combina y ordena los
     * resultados dando más peso a las palabras principales (título/labels).
     * Nunca lanza: si no hay red o la API falla devuelve lista vacía y la UI
     * oculta el carrusel.
     */
    suspend fun fetch(
        title: String,
        labels: List<String>,
        summary: String,
        language: String
    ): List<NoteImage> = withContext(Dispatchers.IO) {
        val keywords = buildSearchQueries(title, labels, summary)
        if (keywords.isEmpty()) return@withContext emptyList()

        for (lang in candidateLanguages(language)) {
            val noteCacheKey = noteKey(lang, keywords)
            synchronized(cache) { cache[noteCacheKey] }?.let { return@withContext it }

            val perKeyword = coroutineScope {
                keywords.mapIndexed { index, keyword ->
                    async(Dispatchers.IO) {
                        val kwCacheKey = keywordKey(lang, keyword)
                        synchronized(cache) { cache[kwCacheKey] }?.let {
                            return@async index to it
                        }
                        val result = searchOnce(lang, keyword)
                        if (result.isNotEmpty()) {
                            synchronized(cache) { cache[kwCacheKey] = result }
                        }
                        index to result
                    }
                }.awaitAll()
            }

            val merged = mergeKeywordResults(keywords, perKeyword)
            if (merged.isNotEmpty()) {
                synchronized(cache) { cache[noteCacheKey] = merged }
                return@withContext merged
            }
        }
        emptyList()
    }

    private fun mergeKeywordResults(
        keywords: List<String>,
        resultsByKeyword: List<Pair<Int, List<NoteImage>>>
    ): List<NoteImage> {
        // El primer término (título/label más importante) domina el ranking;
        // los demás solo completan si la búsqueda principal devuelve pocas.
        val weights = doubleArrayOf(20.0, 2.0, 1.2, 0.8, 0.5)
        val scores = HashMap<String, Double>()
        val images = HashMap<String, NoteImage>()

        for ((queryIndex, results) in resultsByKeyword) {
            val weight = weights.getOrElse(queryIndex) { 1.0 }
            val keyword = keywords.getOrNull(queryIndex)?.lowercase(Locale.ROOT).orEmpty()
            results.forEachIndexed { rank, image ->
                var score = weight * (results.size - rank).coerceAtLeast(1)
                val haystack = (image.id + " " + image.caption).lowercase(Locale.ROOT)
                if (keyword.isNotBlank() && haystack.contains(keyword)) {
                    score *= 1.6
                }
                images.putIfAbsent(image.id, image)
                scores[image.id] = (scores[image.id] ?: 0.0) + score
            }
        }

        return images.keys
            .sortedWith(compareByDescending<String> { scores[it] ?: 0.0 })
            .take(MAX_RESULTS)
            .mapNotNull { images[it] }
    }

    private fun searchOnce(wikiLanguage: String, keyword: String): List<NoteImage> {
        return try {
            val url = "https://$wikiLanguage.wikipedia.org/w/api.php".toHttpUrl().newBuilder()
                .addQueryParameter("action", "query")
                .addQueryParameter("format", "json")
                .addQueryParameter("generator", "search")
                .addQueryParameter("gsrnamespace", "6")
                .addQueryParameter("gsrlimit", MAX_RESULTS_PER_KEYWORD.toString())
                // Sin `filetype:bitmap`: filtramos MIME y tamaño en cliente para
                // no perder resultados por restricciones del motor de búsqueda.
                .addQueryParameter("gsrsearch", keyword)
                .addQueryParameter("prop", "imageinfo")
                .addQueryParameter("iiprop", "url|extmetadata|mime|size")
                .addQueryParameter("iiurlwidth", "1280")
                .build()
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "Wikipedia search HTTP ${response.code} (lang=$wikiLanguage, keyword=$keyword)")
                    return@use emptyList<NoteImage>()
                }
                val body = response.body?.string() ?: return@use emptyList<NoteImage>()
                val parsed = parseWikipediaResponse(body).take(MAX_RESULTS_PER_KEYWORD)
                Log.d(TAG, "Wikipedia search lang=$wikiLanguage keyword=\"$keyword\" -> ${parsed.size} images")
                parsed
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Wikipedia search failed lang=$wikiLanguage keyword=\"$keyword\": ${e.message}")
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

    private fun cleanKeywordText(raw: String): String {
        var text = raw.replace(BINOT_META_REGEX, " ")
        text = text.replace(MD_CODE_FENCE_REGEX, " ")
        text = text.replace(URL_REGEX, " ")
        text = MD_LINK_REGEX.replace(text) { match -> match.groupValues[1] }
        text = text.replace(HTML_TAG_REGEX, " ")
        text = text.replace(NON_WORD_REGEX, " ")
        return text.replace(WHITESPACE_REGEX, " ").trim()
    }

    /**
     * Algoritmo ligero de extracción de palabras clave (sin IA ni red):
     * pondera título > labels > encabezados/negritas del resumen > cuerpo, y
     * descarta stopwords y términos de estructura. Devuelve hasta 5 términos
     * en orden de importancia para usarlos como consultas de imágenes.
     */
    internal fun extractKeywords(
        title: String,
        labels: List<String>,
        summary: String = ""
    ): List<String> {
        val scores = LinkedHashMap<String, Double>()
        val firstSeen = HashMap<String, Int>()
        val originals = HashMap<String, String>()
        var order = 0

        fun addText(rawText: String, weight: Double, maxOccurrences: Int = Int.MAX_VALUE) {
            if (rawText.isBlank()) return
            val cleaned = cleanKeywordText(rawText)
            val occurrences = HashMap<String, Int>()
            for (match in WORD_REGEX.findAll(cleaned)) {
                val raw = match.value
                val key = raw.lowercase(Locale.ROOT)
                if (key in KEYWORD_STOP_WORDS) continue
                val isAcronym = raw.length in 2..5 && raw.all { it.isUpperCase() || it.isDigit() }
                if (key.length < 3 && !isAcronym) continue
                val count = (occurrences[key] ?: 0) + 1
                if (count > maxOccurrences) continue
                occurrences[key] = count
                originals.putIfAbsent(key, raw)
                if (!scores.containsKey(key)) firstSeen[key] = order++
                scores[key] = (scores[key] ?: 0.0) + weight
            }
        }

        addText(title, 5.0)
        labels.forEach { addText(it, 4.0) }

        val summaryClean = summary.replace(BINOT_META_REGEX, " ")
        summaryClean.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("#") }
            .take(16)
            .forEach { addText(it, 2.5, maxOccurrences = 2) }
        BOLD_REGEX.findAll(summaryClean).take(16).forEach { match ->
            val bold = match.groups[1]?.value ?: match.groups[2]?.value ?: ""
            addText(bold, 2.0)
        }
        addText(summaryClean.take(SUMMARY_KEYWORD_CHARS), 0.4, maxOccurrences = 3)

        return scores.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Double>> { it.value }
                    .thenBy { firstSeen[it.key] ?: Int.MAX_VALUE }
            )
            .take(MAX_KEYWORDS)
            .map { originals[it.key] ?: it.key }
    }

    /**
     * Consultas candidatas: hasta 5 palabras clave extraídas de la nota,
     * deduplicadas y ordenadas por importancia.
     */
    internal fun buildSearchQueries(
        title: String,
        labels: List<String>,
        summary: String = ""
    ): List<String> =
        extractKeywords(title, labels, summary)
            .distinctBy { it.lowercase(Locale.ROOT) }
            .take(MAX_KEYWORDS)

    internal fun buildSummaryQuery(summary: String): String? {
        if (summary.isBlank()) return null
        val clean = summary.replace(BINOT_META_REGEX, " ")
        val line = clean.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map {
                it.replace(MD_HEADING_PREFIX_REGEX, "")
                    .replace(MD_LIST_PREFIX_REGEX, "")
                    .replace(NON_WORD_REGEX, " ")
                    .replace(WHITESPACE_REGEX, " ")
                    .trim()
            }
            .firstOrNull { candidate -> candidate.count { it.isLetterOrDigit() } >= 3 }
            ?: return null
        val words = line.split(" ").filter { it.isNotBlank() }.take(6).joinToString(" ")
        return words.takeIf { it.isNotBlank() }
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
