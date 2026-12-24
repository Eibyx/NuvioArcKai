package com.nuvio.tv.data.repository

import com.nuvio.tv.data.remote.api.SeriesGraphApi
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class ImdbEpisodeRatingsRepositoryTest {
    private val api = mockk<SeriesGraphApi> { coEvery { getSeasonRatings(any()) } returns Response.success(emptyList()) }

    private suspend fun ask(hasServer: Boolean) = ImdbEpisodeRatingsRepository(api)
        .apply { this.hasServer = hasServer }
        .getEpisodeRatings(imdbId = "tt1", tmdbId = 7, addonEpisodes = emptyList())

    @Test
    fun `without a server nobody is asked`() = runTest {
        assertTrue(ask(hasServer = false).isEmpty())
        coVerify(exactly = 0) { api.getSeasonRatings(any()) }
    }

    @Test
    fun `with one the series is asked for`() = runTest {
        ask(hasServer = true)
        coVerify(exactly = 1) { api.getSeasonRatings(7) }
    }
}
