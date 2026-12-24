package com.nuvio.tv.core.util

import com.nuvio.tv.LocaleCache
import com.nuvio.tv.SpokenLanguage
import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BilingualTest {
    @get:Rule
    val language = SpokenLanguage("es-PE")

    @Test
    fun `reads the language chosen in the app before the one of the TV`() {
        assertEquals("Buscar", tr("Buscar", "Search"))
        LocaleCache.localeTag = "en"
        assertEquals("Search", tr("Buscar", "Search"))
        LocaleCache.localeTag = "fr"
        assertEquals("Search", tr("Buscar", "Search"))
    }

    @Test
    fun `follows the TV when no language was chosen`() {
        for (none in listOf("", LocaleCache.UNSET)) {
            LocaleCache.localeTag = none
            assertEquals("Buscar", tr("Buscar", "Search"))
        }
        Locale.setDefault(Locale.US)
        assertEquals("Search", tr("Buscar", "Search"))
    }

    /** A text with Spanish letters that is not next to its English one would show in both languages. */
    @Test
    fun `no screen has a text only in spanish`() {
        val sources = File("src/main/java/com/nuvio/tv")
        assertTrue(sources.isDirectory)
        val alone = sources.walkTopDown()
            .filter { it.extension == "kt" && it.name !in recognisers }
            .flatMap { file ->
                val code = file.readText()
                    .replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
                    .replace(Regex("(?m)(^|\\s)//.*$"), "")
                val rest = pair.replace(code, "tr(")
                text.findAll(rest).map { it.value.replace(FOLDER, "") }.filter { spanishLetter.containsMatchIn(it) }.map { "${file.name}: $it" }
            }
            .toList()
        assertEquals(emptyList<String>(), alone)
    }

    /** Whatever the app takes from its resources is also in Spanish. */
    @Test
    fun `every resource text has its spanish one`() {
        fun names(folder: String): Set<String> = File("src/main/res/$folder").listFiles().orEmpty()
            .filter { it.extension == "xml" }
            .flatMap { file ->
                Regex("<(string|plurals|string-array)\\s+name=\"([^\"]+)\"([^>]*)>").findAll(file.readText())
                    .filterNot { "translatable=\"false\"" in it.groupValues[3] }
                    .map { it.groupValues[2] }
                    .toList()
            }
            .toSet()
        assertTrue(names("values").size > 4000)
        assertEquals(emptySet<String>(), names("values") - names("values-es"))
    }

    private companion object {
        /** They read names written by other people, and those can be in any language. */
        val recognisers = setOf(
            "CloudMatcher.kt", "CloudReleaseParser.kt", "CloudSidecarSubtitles.kt", "LibraryMatcher.kt", "LibrarySources.kt",
            "StreamWords.kt", "RowTitles.kt", "SubtitleMojibakeSanitizer.kt", "PlayerSubtitleUtils.kt",
            "SubtitleLanguageMatching.kt", "SearchPanel.kt", "PersonFilmography.kt"
        )
        /** The folder of the TV where the subtitles go: it is called like this in every language. */
        const val FOLDER = "<b>Subtítulos</b>"
        const val LITERAL = "\"(?:[^\"\\\\\\n]|\\\\.)*\""
        val pair = Regex("\\btr\\(\\s*$LITERAL(?:\\s*\\+\\s*$LITERAL)*\\s*,")
        val text = Regex(LITERAL)
        val spanishLetter = Regex("[áéíóúñ¿¡ÁÉÍÓÚÑ«»]")
    }
}
