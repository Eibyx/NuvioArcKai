package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.core.tmdb.TmdbEpisodeEnrichment
import com.nuvio.tv.domain.model.TmdbSettings
import com.nuvio.tv.domain.model.Video
import org.junit.Assert.assertEquals
import org.junit.Test

class SeasonDetailsTest {
    private fun episode(season: Int?, number: Int?, title: String = "E$number") = Video(
        id = "s$season-e$number",
        title = title,
        released = null,
        thumbnail = null,
        season = season,
        episode = number,
        overview = null
    )

    private val series = listOf(episode(0, 1), episode(1, 1), episode(1, 2), episode(2, 1), episode(3, 1))

    @Test
    fun `only the season on screen is asked for`() {
        assertEquals(listOf(2), seasonsToAsk(series, onScreen = 2, everySeason = false))
    }

    @Test
    fun `without a season on screen the first one that is not of specials is asked for`() {
        assertEquals(listOf(1), seasonsToAsk(series, onScreen = null, everySeason = false))
        assertEquals(listOf(1), seasonsToAsk(series, onScreen = 9, everySeason = false))
        assertEquals(listOf(0), seasonsToAsk(listOf(episode(0, 1)), onScreen = null, everySeason = false))
    }

    @Test
    fun `the posters of the seasons need all of them`() {
        assertEquals(listOf(0, 1, 2, 3), seasonsToAsk(series, onScreen = 2, everySeason = true))
    }

    @Test
    fun `a film has no seasons`() {
        assertEquals(emptyList<Int>(), seasonsToAsk(emptyList(), onScreen = null, everySeason = false))
        assertEquals(emptyList<Int>(), seasonsToAsk(listOf(episode(null, null)), onScreen = 1, everySeason = true))
    }

    @Test
    fun `an episode takes what TMDB has and keeps the rest`() {
        val found = mapOf((1 to 1) to TmdbEpisodeEnrichment(
            title = "El comienzo", overview = null, thumbnail = "foto", airDate = "2020-01-01", runtimeMinutes = 24
        ))
        val shown = series.map { it.copy(overview = "del add-on") }.withEpisodeDetails(found, TmdbSettings())
        val first = shown.first { it.season == 1 && it.episode == 1 }
        assertEquals("El comienzo", first.title)
        assertEquals("del add-on", first.overview)
        assertEquals("foto", first.thumbnail)
        assertEquals(24, first.runtime)
        assertEquals("E2", shown.first { it.season == 1 && it.episode == 2 }.title)
    }

    @Test
    fun `with the episodes turned off their texts are not touched`() {
        val found = mapOf((1 to 1) to TmdbEpisodeEnrichment(
            title = "Otro", overview = "Otro", thumbnail = "foto", airDate = null, runtimeMinutes = 24
        ))
        assertEquals(series, series.withEpisodeDetails(found, TmdbSettings(useEpisodes = false)))
    }

    @Test
    fun `details that arrive late do not undo the season that was chosen meanwhile`() {
        val shown = series.map { if (it.season == 2) it.copy(title = "ya llegado") else it }
        val late = series.map { if (it.season == 1) it.copy(title = "tarde") else it }
        val result = episodesAfterLateDetails(shown, late, arrived = listOf(1))
        assertEquals(listOf("E1", "tarde", "tarde", "ya llegado", "E1"), result.map { it.title })
    }
}
