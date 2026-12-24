package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.LocaleCache
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MDBListRatings
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.MetaCompany
import com.nuvio.tv.domain.model.PosterShape
import com.nuvio.tv.domain.model.Video
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TitleFactsTest {
    private val language = LocaleCache.localeTag
    private val locale = Locale.getDefault()

    @Before
    fun inSpanish() {
        LocaleCache.localeTag = "es"
        Locale.setDefault(Locale.forLanguageTag("es-PE"))
    }

    @After
    fun back() {
        LocaleCache.localeTag = language
        Locale.setDefault(locale)
    }

    private fun title(
        series: Boolean = true,
        genres: List<String> = listOf("Animación", "Comedia"),
        country: String? = "Japan",
        years: String? = "2026-",
        networks: List<MetaCompany> = emptyList(),
        studios: List<MetaCompany> = emptyList()
    ) = Meta(
        id = "tt1", type = if (series) ContentType.SERIES else ContentType.MOVIE, name = "Título", poster = null,
        posterShape = PosterShape.POSTER, background = null, logo = null, description = "La sinopsis",
        releaseInfo = years, status = "returning series", imdbRating = 7.4f, genres = genres, runtime = "24",
        director = emptyList(), cast = emptyList(), videos = emptyList(), networks = networks, productionCompanies = studios,
        ageRating = "14+", country = country, awards = null, language = "ja", links = emptyList(), released = "2026-10-05T00:00:00.000Z"
    )

    private fun details(meta: Meta, seasons: Int = 1, fullDate: Boolean = true) =
        moreFacts(meta, seasons, fullDate) { it }.toMap()

    @Test
    fun `the line under the logo says when, what and how long`() {
        assertEquals(listOf("Desde 2026", "Animación, comedia", "1 temporada"), heroFacts(title(), 1) { it })
        assertEquals(listOf("2020-2024", "Animación, comedia", "3 temporadas"), heroFacts(title(years = "2020-2024"), 3) { it })
        assertEquals(listOf("2026", "Animación, comedia", "24 min"), heroFacts(title(series = false, years = "2026"), 0) { it })
    }

    @Test
    fun `the details neither repeat the top nor lose anything`() {
        val meta = title(genres = listOf("Animación", "Comedia", "Drama", "Misterio", "Romance"))
        val top = heroFacts(meta, 1) { it }
        val end = details(meta)
        assertEquals("Animación, comedia, drama", top[1])
        assertEquals("Misterio, Romance", end["Más géneros"])
        assertEquals("5 de octubre de 2026", end["Estreno"])
        assertEquals("En emisión", end["Estado"])
        assertEquals("14+", end["Edad"])
        assertEquals("Japonés", end["Idioma"])
        assertTrue(end.values.none { it in top })
        assertFalse(end.values.any { it.contains("La sinopsis") })
    }

    @Test
    fun `the length is said once, on top for a film and below for a series`() {
        val series = title()
        assertTrue(details(series).containsKey("Cada episodio"))
        val film = title(series = false, years = "2026")
        assertEquals(3, heroFacts(film, 0) { it }.size)
        assertFalse(details(film, seasons = 0).containsKey("Cada episodio"))
    }

    @Test
    fun `a country is read in the language of the app however it was written`() {
        assertEquals("Japón", details(title(country = "Japan"))["País"])
        assertEquals("Japón", details(title(country = "JP"))["País"])
        assertEquals("Japón", details(title(country = "jpn"))["País"])
        assertEquals("Estados Unidos, Corea del Sur", details(title(country = "usa, kor"))["País"])
        assertEquals("xyz", details(title(country = "xyz"))["País"])
        assertEquals("Japón, Estados Unidos", details(title(country = "JP, Japan, United States of America"))["País"])
        assertEquals("Atlantis", details(title(country = "Atlantis"))["País"])
        LocaleCache.localeTag = "en"
        assertEquals("Japan", details(title(country = "JP"))["Country"])
    }

    @Test
    fun `without the full date there is no release line, because the year is on top`() {
        assertFalse(details(title(), fullDate = false).containsKey("Estreno"))
    }

    @Test
    fun `imdb leads the ratings and each one has its logo`() {
        val sites = siteRatings(
            imdb = null, tmdb = null, order = listOf("mal", "trakt", "imdb", "tomatoes"),
            all = MDBListRatings(imdb = 7.4, trakt = 79.0, tmdb = 71.0, tomatoes = 88.0, mal = 7.8)
        )
        assertEquals(listOf("imdb", "mal", "trakt", "tomatoes", "tmdb"), sites.map { it.key })
        assertEquals(listOf("7.4", "7.8", "79 %", "88 %", "71 %"), sites.map { it.value.replace(',', '.') })
        assertTrue(sites.all { it.icon != null })
    }

    @Test
    fun `the block of ratings by episode only exists with something in it`() {
        val episode = Video(id = "a", title = "Uno", released = null, thumbnail = null, season = 1, episode = 1, overview = null)
        assertFalse(hasEpisodeRatingsToShow(listOf(episode), emptyMap(), isLoading = false))
        assertTrue(hasEpisodeRatingsToShow(listOf(episode), mapOf((1 to 1) to 8.0), isLoading = false))
        assertTrue(hasEpisodeRatingsToShow(listOf(episode), emptyMap(), isLoading = true))
        assertFalse(hasEpisodeRatingsToShow(listOf(episode.copy(season = 0)), mapOf((0 to 1) to 8.0), isLoading = false))
    }

    @Test
    fun `a channel and a studio with the same number stay apart`() {
        val meta = title(
            networks = listOf(MetaCompany(name = "Canal", logo = null, tmdbId = 7)),
            studios = listOf(MetaCompany(name = "Estudio", logo = null, tmdbId = 7))
        )
        val inSeries = titleCompanies(meta, isTvShow = true)
        assertEquals(listOf("Canal", "Estudio"), inSeries.map { it.company.name })
        assertEquals(2, inSeries.mapNotNull { it.returnId }.toSet().size)
        assertEquals(listOf("Estudio", "Canal"), titleCompanies(meta, isTvShow = false).map { it.company.name })
    }
}
