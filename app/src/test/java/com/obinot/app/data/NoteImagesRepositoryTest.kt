package com.obinot.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NoteImagesRepositoryTest {

    @Test
    fun buildQuery_stripsMetaAndPunctuation() {
        val query = NoteImagesRepository.buildWikipediaQuery(
            title = "<!--BINOT_META:Spanish_summary_detailed-->¿Qué es la fotosíntesis? 🌱",
            labels = emptyList()
        )
        assertEquals("Qué es la fotosíntesis", query)
    }

    @Test
    fun buildQuery_limitsToSixWords() {
        val query = NoteImagesRepository.buildWikipediaQuery(
            title = "one two three four five six seven eight",
            labels = emptyList()
        )
        assertEquals("one two three four five six", query)
    }

    @Test
    fun buildQuery_fallsBackToLabelsWhenTitleHasNoSubstance() {
        val query = NoteImagesRepository.buildWikipediaQuery(
            title = "🌱",
            labels = listOf("Biology", "Plants", "Extra")
        )
        assertEquals("Biology Plants", query)
    }

    @Test
    fun buildQuery_returnsNullWhenNothingUsable() {
        assertNull(NoteImagesRepository.buildWikipediaQuery("", emptyList()))
        assertNull(NoteImagesRepository.buildWikipediaQuery("??", listOf(" ")))
    }

    @Test
    fun extractKeywords_prioritizesTitleSkipsStopwordsAndCapsAtFive() {
        val keywords = NoteImagesRepository.extractKeywords(
            title = "Photosynthesis: The Process That Powers Life",
            labels = listOf("Biology", "Plants"),
            summary = "## Leaf structure\nChlorophyll absorbs light; chlorophyll captures energy."
        )
        assertTrue(keywords.isNotEmpty())
        assertTrue(keywords.size <= 5)
        assertEquals("Photosynthesis", keywords.first())
        assertFalse(keywords.any { it.equals("the", ignoreCase = true) })
        assertFalse(keywords.any { it.equals("that", ignoreCase = true) })
        assertFalse(keywords.any { it.equals("process", ignoreCase = true) })
        assertTrue(keywords.any { it.equals("Biology", ignoreCase = true) })
    }

    @Test
    fun extractKeywords_bodyRepetitionDoesNotOutrankTitle() {
        val keywords = NoteImagesRepository.extractKeywords(
            title = "Mitochondria",
            labels = emptyList(),
            summary = "cell ".repeat(100) + "ATP energy"
        )
        assertEquals("Mitochondria", keywords.first())
    }

    @Test
    fun buildSearchQueries_returnsUpToFiveUniqueKeywords() {
        val queries = NoteImagesRepository.buildSearchQueries(
            title = "Photosynthesis light reaction",
            labels = listOf("Biology", "Plants", "Chlorophyll"),
            summary = "## Calvin cycle\nATP glucose"
        )
        assertTrue(queries.size <= 5)
        assertEquals("Photosynthesis", queries.first())
        assertEquals(queries.size, queries.distinctBy { it.lowercase() }.size)
    }

    @Test
    fun buildSearchQueries_usesLabelsAsPrimaryWhenTitleIsEmoji() {
        val queries = NoteImagesRepository.buildSearchQueries(
            title = "🌱",
            labels = listOf("Biology", "Plants"),
            summary = ""
        )
        assertEquals(listOf("Biology", "Plants"), queries)
    }

    @Test
    fun buildSearchQueries_emptyWhenNothingUsable() {
        assertTrue(NoteImagesRepository.buildSearchQueries("", emptyList(), "").isEmpty())
        assertFalse(NoteImagesRepository.canSearch("🌱", listOf(" "), "<!--BINOT_META:x-->"))
    }

    @Test
    fun buildSummaryQuery_stripsMarkdownAndSkipsMetaLines() {
        val query = NoteImagesRepository.buildSummaryQuery(
            "<!--BINOT_META:Spanish_summary_detailed-->\n\n## **La célula** vegetal\nDetalles"
        )
        assertEquals("La célula vegetal", query)
        assertNull(NoteImagesRepository.buildSummaryQuery(""))
    }

    @Test
    fun mapToWikiLanguage_handlesCodesAndNames() {
        assertEquals("es", NoteImagesRepository.mapToWikiLanguage("es"))
        assertEquals("es", NoteImagesRepository.mapToWikiLanguage("es-MX"))
        assertEquals("es", NoteImagesRepository.mapToWikiLanguage("Spanish"))
        assertEquals("de", NoteImagesRepository.mapToWikiLanguage("DE"))
        assertEquals("en", NoteImagesRepository.mapToWikiLanguage("klingon"))
    }

    @Test
    fun cleanMetadataText_stripsHtmlAndDecodesEntities() {
        val cleaned = NoteImagesRepository.cleanMetadataText(
            "<a href=\"x\">Photo</a>&nbsp;by <b>Jane</b> &amp; Co. &#39;24 &#x2014; ok"
        )
        assertEquals("Photo by Jane & Co. '24 — ok", cleaned)
    }

    @Test
    fun isUnwantedImageTitle_filtersLogosAndIcons() {
        assertTrue(NoteImagesRepository.isUnwantedImageTitle("File:Commons-logo.svg"))
        assertTrue(NoteImagesRepository.isUnwantedImageTitle("File:Flag of Spain.svg"))
        assertFalse(NoteImagesRepository.isUnwantedImageTitle("File:Photosynthesis overview.jpg"))
    }

    @Test
    fun parseResponse_filtersAndSorts() {
        val json = """
            {
              "query": {
                "pages": {
                  "2": {
                    "index": 2,
                    "title": "File:Commons-logo.svg",
                    "imageinfo": [{
                      "mime": "image/svg+xml",
                      "width": 1024,
                      "height": 1024,
                      "thumburl": "https://x/logo.png",
                      "url": "https://x/logo.svg",
                      "descriptionurl": "https://commons/logo"
                    }]
                  },
                  "3": {
                    "index": 1,
                    "title": "File:Leaf structure.jpg",
                    "imageinfo": [{
                      "mime": "image/jpeg",
                      "width": 1200,
                      "height": 800,
                      "thumburl": "https://x/leaf_thumb.jpg",
                      "url": "https://x/leaf.jpg",
                      "descriptionurl": "https://commons/leaf",
                      "extmetadata": {
                        "ImageDescription": {"value": "<b>Leaf</b> anatomy &amp; veins"},
                        "Artist": {"value": "Jane Doe"},
                        "LicenseShortName": {"value": "CC BY-SA 4.0"}
                      }
                    }]
                  },
                  "4": {
                    "index": 0,
                    "title": "File:Too small.jpg",
                    "imageinfo": [{
                      "mime": "image/jpeg",
                      "width": 100,
                      "height": 80,
                      "thumburl": "https://x/small.jpg",
                      "url": "https://x/small.jpg",
                      "descriptionurl": "https://commons/small"
                    }]
                  }
                }
              }
            }
        """.trimIndent()

        val images = NoteImagesRepository.parseWikipediaResponse(json)
        assertEquals(1, images.size)
        val image = images.first()
        assertEquals("File:Leaf structure.jpg", image.id)
        assertEquals("Leaf anatomy & veins", image.caption)
        assertEquals("Jane Doe", image.author)
        assertEquals("CC BY-SA 4.0", image.license)
        assertEquals("https://x/leaf_thumb.jpg", image.thumbUrl)
        assertEquals("https://commons/leaf", image.pageUrl)
    }
}
