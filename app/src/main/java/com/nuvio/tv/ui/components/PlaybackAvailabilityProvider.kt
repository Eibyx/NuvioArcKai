package com.nuvio.tv.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.compositionLocalOf
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.R
import com.nuvio.tv.core.build.AppFeaturePolicy
import com.nuvio.tv.core.streams.PlaybackAvailability
import com.nuvio.tv.core.usenet.UsenetSourceSettings
import com.nuvio.tv.core.util.tr
import com.nuvio.tv.data.local.PluginDataStore
import com.nuvio.tv.data.mediaserver.ServerRepository
import com.nuvio.tv.data.mediaserver.ServerStreams
import com.nuvio.tv.domain.repository.AddonRepository
import com.nuvio.tv.domain.repository.MetaRepository
import com.nuvio.tv.ui.screens.home.ContinueWatchingItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

internal val LocalPlaybackAvailability = compositionLocalOf { PlaybackAvailability() }

@HiltViewModel
internal class PlaybackAvailabilityViewModel @Inject constructor(
    addonRepository: AddonRepository,
    pluginDataStore: PluginDataStore,
    metaRepository: MetaRepository,
    usenetSettings: UsenetSourceSettings,
    serverRepository: ServerRepository,
    serverStreams: ServerStreams
) : ViewModel() {
    private val enabledScrapers = if (AppFeaturePolicy.pluginsEnabled) {
        combine(pluginDataStore.scrapers, pluginDataStore.pluginsEnabled) { scrapers, enabled ->
            if (enabled) scrapers.filter { it.enabled } else emptyList()
        }
    } else {
        flowOf(emptyList())
    }

    // Reading the settings decrypts them: keep it off the main thread, and only pass on changes.
    private val usenetReady = usenetSettings.snapshots.map { (_, result) -> result.getOrNull()?.ready == true }
        .distinctUntilChanged().flowOn(Dispatchers.IO)

    val availability = combine(
        addonRepository.getInstalledAddons(),
        enabledScrapers,
        serverRepository.uiState,
        usenetReady
    ) { addons, scrapers, _, usenet ->
        PlaybackAvailability(
            addons,
            scrapers,
            isLoaded = true,
            usenetReady = usenet,
            cachedMeta = metaRepository::getCachedMeta,
            serverStreams = serverStreams::canServe,
            askSilentAddons = addonRepository::askSilentAddonsAgain
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaybackAvailability())
}

@Composable
internal fun PlaybackAvailabilityProvider(content: @Composable () -> Unit) {
    val viewModel: PlaybackAvailabilityViewModel = hiltViewModel()
    val availability by viewModel.availability.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalPlaybackAvailability provides availability, content = content)
}

/** Says why the title cannot be played. When it is only that the add-ons have not answered, they are asked again. */
internal fun PlaybackAvailability.explainUnavailable(context: Context) {
    val waiting = waitsForAddons
    if (waiting) askSilentAddons()
    val text = if (waiting) {
        tr(
            "Tus complementos todavía no responden. Ya les volví a preguntar: prueba otra vez en unos segundos.",
            "Your add-ons have not answered yet. They have been asked again: try once more in a few seconds."
        )
    } else {
        context.getString(R.string.playback_unavailable_message)
    }
    Toast.makeText(context, text, if (waiting) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
}

internal fun PlaybackAvailability.canStream(item: ContinueWatchingItem): Boolean = when (item) {
    is ContinueWatchingItem.InProgress -> canStream(
        item.progress.contentType, item.progress.videoId, item.progress.contentId
    )
    is ContinueWatchingItem.NextUp -> canStream(
        item.info.contentType, item.info.videoId, item.info.contentId
    )
}
