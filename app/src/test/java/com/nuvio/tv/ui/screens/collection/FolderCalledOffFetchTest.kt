package com.nuvio.tv.ui.screens.collection

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.nuvio.tv.core.network.NetworkResult
import com.nuvio.tv.data.local.LayoutPreferenceDataStore
import com.nuvio.tv.data.local.TmdbSettingsDataStore
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PosterShape
import com.nuvio.tv.domain.model.TmdbSettings
import com.nuvio.tv.domain.repository.MetaRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

/** Going fast along the titles of a folder calls off what was being asked for the ones left behind. */
class FolderCalledOffFetchTest {
    private var created: FolderDetailViewModel? = null

    @Before
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @After
    fun tearDown() {
        created?.viewModelScope?.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `a title passed over quickly is asked for again when it is visited`() = runBlocking {
        val visits = AtomicInteger()
        val metaRepository = mockk<MetaRepository>(relaxed = true) {
            // What is fetched ahead for the page of the title.
            every { getMetaFromAllAddons(any(), any()) } returns flowOf(NetworkResult.Error("no", 404))
            every { getMetaFromAllAddons(any(), "tt1", "https://catalog.example") } returns flow {
                if (visits.incrementAndGet() == 1) awaitCancellation()
                emit(NetworkResult.Error("no", 404))
            }
        }
        val viewModel = viewModel(metaRepository)

        viewModel.onItemFocused(item("tt1"))
        awaitAtLeast(visits, 1)
        viewModel.onItemFocused(item("tt2"))
        delay(100)
        viewModel.onItemFocused(item("tt1"))

        awaitAtLeast(visits, 2)
    }

    private suspend fun awaitAtLeast(counter: AtomicInteger, expected: Int) {
        val reached = runCatching { withTimeout(5_000) { while (counter.get() < expected) delay(25) } }.isSuccess
        assertEquals("expected at least $expected requests", true, reached)
    }

    private fun item(id: String) = MetaPreview(
        id = id, type = ContentType.SERIES, name = "Test Item", poster = null, posterShape = PosterShape.POSTER,
        background = null, logo = null, description = null, releaseInfo = null, imdbRating = null,
        genres = emptyList(), sourceAddonBaseUrl = "https://catalog.example"
    )

    private fun viewModel(metaRepository: MetaRepository) = FolderDetailViewModel(
        appContext = mockk(relaxed = true),
        savedStateHandle = SavedStateHandle(),
        collectionsDataStore = mockk(relaxed = true) { every { collections } returns flowOf(emptyList()) },
        addonRepository = mockk(relaxed = true),
        catalogRepository = mockk(relaxed = true),
        layoutPreferenceDataStore = mockk<LayoutPreferenceDataStore>(relaxed = true) {
            every { preferExternalMetaAddonDetail } returns MutableStateFlow(true)
        },
        watchProgressRepository = mockk(relaxed = true),
        watchedSeriesStateHolder = mockk(relaxed = true),
        tmdbService = mockk(relaxed = true),
        tmdbMetadataService = mockk(relaxed = true),
        tmdbSettingsDataStore = mockk<TmdbSettingsDataStore>(relaxed = true) {
            every { settings } returns MutableStateFlow(TmdbSettings(enabled = false))
        },
        mdbListRepository = mockk(relaxed = true),
        mdbListSettingsDataStore = mockk(relaxed = true),
        metaRepository = metaRepository,
        trailerService = mockk(relaxed = true),
        tmdbCollectionSourceResolver = mockk(relaxed = true),
        traktPublicListSourceResolver = mockk(relaxed = true),
        trailerPlayerPool = mockk(relaxed = true),
        backgroundTrailerController = mockk(relaxed = true),
        posterOptions = mockk(relaxed = true)
    ).also { created = it }
}
