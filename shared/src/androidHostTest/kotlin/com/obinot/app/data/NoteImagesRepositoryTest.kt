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

    private val fungiSummary = """
        <!--BINOT_META:Spanish_summary_detailed-->

        ## Reproducción asexual

        Los hongos se reproducen mediante esporas, que pueden ser asexuales o sexuales. Las esporas viajan por el aire.
    """.trimIndent()

    // ---------------------------------------------------------------- plan

    @Test
    fun buildSearchPlan_usesTitleAndFirstBodySentence() {
        val plan = NoteImagesRepository.buildSearchPlan(
            title = "Reproducción de los hongos",
            labels = listOf("Biología"),
            summary = fungiSummary
        )
        assertEquals("Reproducción de los hongos", plan.exactTitle)
        assertTrue(plan.contentQuery.orEmpty().startsWith("Los hongos se reproducen mediante esporas"))
        assertFalse(plan.isEmpty)
    }

    @Test
    fun buildSearchPlan_emojiTitleFallsBackToLabelsAndContent() {
        val plan = NoteImagesRepository.buildSearchPlan(
            title = "🌱",
            labels = listOf("Biología"),
            summary = "Los hongos se reproducen mediante esporas."
        )
        assertNull(plan.exactTitle)
        assertTrue(plan.keywordQuery.orEmpty().contains("Biología", ignoreCase = true))
        assertTrue(plan.contentQuery.orEmpty().contains("hongos", ignoreCase = true))
    }

    @Test
    fun buildSearchPlan_emptyWhenNothingUsable() {
        val plan = NoteImagesRepository.buildSearchPlan("🌱", listOf(" "), "<!--BINOT_META:x-->")
        assertTrue(plan.isEmpty)
        assertFalse(NoteImagesRepository.canSearch("🌱", listOf(" "), "<!--BINOT_META:x-->"))
    }

    @Test
    fun buildSearchPlan_canSearchWithTitleOnly() {
        assertTrue(NoteImagesRepository.canSearch("Fotosíntesis", emptyList(), ""))
    }

    // ------------------------------------------------------- content query

    @Test
    fun buildContentQuery_stripsMetaHeadingsAndMarkdown() {
        val query = NoteImagesRepository.buildContentQuery(fungiSummary)
        assertTrue(query!!.startsWith("Los hongos se reproducen mediante esporas"))
        assertFalse(query.contains("BINOT_META"))
        assertFalse(query.contains("#"))
        assertFalse(query.contains("**"))
    }

    @Test
    fun buildContentQuery_returnsNullForBlankOrMetaOnly() {
        assertNull(NoteImagesRepository.buildContentQuery(""))
        assertNull(NoteImagesRepository.buildContentQuery("<!--BINOT_META:Spanish_summary_detailed-->"))
    }

    @Test
    fun buildContentQuery_capsLengthOnWordBoundary() {
        val sentence = "Los hongos se reproducen mediante esporas que viajan por el aire y colonizan nuevos sustratos, y luego germinan."
        val query = NoteImagesRepository.buildContentQuery(sentence.repeat(4))!!
        assertTrue(query.length <= 120)
        assertTrue(query.split(" ").size <= 10)
        assertFalse(query.endsWith(" "))
        assertTrue(query.split(" ").none { it.isEmpty() })
    }

    @Test
    fun buildContentQuery_stopsAtFirstClauseToAvoidZeroHitQueries() {
        val query = NoteImagesRepository.buildContentQuery(fungiSummary)
        assertEquals("Los hongos se reproducen mediante esporas", query)
    }

    // ---------------------------------------------------------- keyphrases

    @Test
    fun extractKeyphrases_prioritizesTitleSkipsStopwordsAndCapsAtFive() {
        val phrases = NoteImagesRepository.extractKeyphrases(
            title = "Photosynthesis: The Process That Powers Life",
            labels = listOf("Biology", "Plants"),
            summary = "## Leaf structure\nChlorophyll absorbs light; chlorophyll captures energy."
        )
        assertTrue(phrases.isNotEmpty())
        assertTrue(phrases.size <= 5)
        assertEquals("Photosynthesis", phrases.first())
        assertFalse(phrases.any { it.equals("the", ignoreCase = true) })
        assertFalse(phrases.any { it.equals("that", ignoreCase = true) })
        assertFalse(phrases.any { it.equals("process", ignoreCase = true) })
        assertTrue(phrases.any { it.equals("Biology", ignoreCase = true) })
    }

    @Test
    fun extractKeyphrases_fungalReproductionTitleKeepsBothContentWords() {
        val phrases = NoteImagesRepository.extractKeyphrases(
            title = "Reproducción de los hongos",
            labels = listOf("Biología"),
            summary = fungiSummary
        )
        assertTrue(phrases.any { it.equals("hongos", ignoreCase = true) })
        assertTrue(phrases.any { it.equals("Biología", ignoreCase = true) })
        assertFalse(phrases.any { it.equals("de", ignoreCase = true) || it.equals("los", ignoreCase = true) })
    }

    @Test
    fun extractKeyphrases_bodyRepetitionDoesNotOutrankTitle() {
        val phrases = NoteImagesRepository.extractKeyphrases(
            title = "Mitochondria",
            labels = emptyList(),
            summary = "cell ".repeat(100) + "ATP energy"
        )
        assertEquals("Mitochondria", phrases.first())
    }

    @Test
    fun extractKeyphrases_capturesMultiWordHeadings() {
        val phrases = NoteImagesRepository.extractKeyphrases(
            title = "Reproducción de los hongos",
            labels = emptyList(),
            summary = "## Reproducción asexual\n\n## Reproducción asexual\n\nLas esporas son células."
        )
        assertTrue(phrases.any { it.equals("Reproducción asexual", ignoreCase = true) })
    }

    @Test
    fun buildKeywordQuery_joinsKeyphrasesIntoOneQuery() {
        val query = NoteImagesRepository.buildKeywordQuery(
            title = "Reproducción de los hongos",
            labels = listOf("Biología"),
            summary = fungiSummary
        )!!
        val tokens = query.split(" ")
        assertTrue(tokens.size <= 6)
        assertTrue(tokens.any { it.equals("hongos", ignoreCase = true) })
        assertTrue(tokens.any { it.equals("Biología", ignoreCase = true) })
    }

    // ---------------------------------------------------------- API parsing

    @Test
    fun parseArticleLookup_returnsCanonicalTitleAndLeadImage() {
        val json = """
            {
              "query": {
                "pages": {
                  "7271": {
                    "pageid": 7271,
                    "ns": 0,
                    "title": "Fotosíntesis",
                    "pageimage": "Photosynthesis_es.svg",
                    "contentmodel": "wikitext"
                  }
                }
              }
            }
        """.trimIndent()
        assertEquals(
            ArticleHit(title = "Fotosíntesis", leadImage = "Photosynthesis_es.svg"),
            NoteImagesRepository.parseArticleLookup(json)
        )
    }

    @Test
    fun parseArticleLookup_returnsNullWhenMissing() {
        val json = """
            {
              "query": {
                "pages": {
                  "-1": {"ns": 0, "title": "Reproducción de los hongos", "missing": ""}
                }
              }
            }
        """.trimIndent()
        assertNull(NoteImagesRepository.parseArticleLookup(json))
    }

    @Test
    fun parseArticleLookup_returnsNullForInvalidJson() {
        assertNull(NoteImagesRepository.parseArticleLookup("not json"))
    }

    @Test
    fun parseSearchArticles_ordersByIndexAndKeepsLeadImage() {
        val json = """
            {
              "query": {
                "pages": {
                  "10": {"pageid": 10, "index": 2, "ns": 0, "title": "Conidio", "pageimage": "Hyaloperonospora-parasitica-conidiophore.jpg"},
                  "11": {"pageid": 11, "index": 1, "ns": 0, "title": "Fungi", "pageimage": "Fungi_collage.jpg"},
                  "12": {"pageid": 12, "index": 3, "ns": 0, "title": "Basidiomycota"}
                }
              }
            }
        """.trimIndent()
        assertEquals(
            listOf(
                ArticleHit(title = "Fungi", leadImage = "Fungi_collage.jpg"),
                ArticleHit(title = "Conidio", leadImage = "Hyaloperonospora-parasitica-conidiophore.jpg"),
                ArticleHit(title = "Basidiomycota", leadImage = null)
            ),
            NoteImagesRepository.parseSearchArticles(json)
        )
    }

    @Test
    fun parseSearchArticles_emptyOnMalformedResponse() {
        assertTrue(NoteImagesRepository.parseSearchArticles("{}").isEmpty())
    }

    @Test
    fun fileKey_normalizesLocalizedFilePrefixAndUnderscores() {
        assertEquals(
            NoteImagesRepository.fileKey("Archivo:Fungi collage.jpg"),
            NoteImagesRepository.fileKey("Fungi_collage.jpg")
        )
    }

    @Test
    fun imageMatchesTerms_rejectsTangentialGalleryImages() {
        val arthritisImage = NoteImage(
            id = "Archivo:X-ray of rheumatoid arthritis.jpg",
            thumbUrl = "t",
            fullUrl = "f",
            pageUrl = "p",
            caption = "Hand radiograph showing rheumatoid arthritis",
            author = "",
            license = "",
            width = 800,
            height = 600
        )
        val immuneTerms = listOf("inmunitario", "linfocitos", "anticuerpos")
        assertFalse(NoteImagesRepository.imageMatchesTerms(arthritisImage, immuneTerms))

        val matched = arthritisImage.copy(
            id = "Archivo:Linfocitos T.jpg",
            caption = "Linfocitos T citotóxicos"
        )
        assertTrue(NoteImagesRepository.imageMatchesTerms(matched, immuneTerms))
    }

    // -------------------------------------------------- metadata and filters

    @Test
    fun cleanMetadataText_stripsHtmlAndDecodesEntities() {
        val cleaned = NoteImagesRepository.cleanMetadataText(
            "<a href=\"x\">Photo</a>&nbsp;by <b>Jane</b> &amp; Co. &#39;24 &#x2014; ok"
        )
        assertEquals("Photo by Jane & Co. '24 — ok", cleaned)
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
