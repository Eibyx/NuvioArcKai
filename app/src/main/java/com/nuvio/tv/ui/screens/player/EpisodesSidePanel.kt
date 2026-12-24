@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.nuvio.tv.ui.screens.player

import com.nuvio.tv.core.util.tr
import com.nuvio.tv.ui.kai.rememberStreamAdvice
import com.nuvio.tv.ui.kai.KaiStreamRowsLoading
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.kaiUnderPicture
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nuvio.tv.ui.util.isRtlLayout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics

import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.SourceChipStatus
import com.nuvio.tv.ui.screens.detail.EpisodeOptionsOverlay
import com.nuvio.tv.ui.screens.detail.adjacentEpisode
import com.nuvio.tv.ui.screens.detail.formatReleaseDate
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import androidx.compose.ui.platform.LocalContext
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.localizeEpisodeTitle
import kotlinx.coroutines.delay
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch as coroutineLaunch
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun BoxScope.EpisodesSidePanel(
    uiState: PlayerUiState,
    runtimeMinutes: Int?,
    episodesFocusRequester: FocusRequester,
    streamsFocusRequester: FocusRequester,
    onClose: () -> Unit,
    onBackToEpisodes: () -> Unit,
    onReloadEpisodeStreams: () -> Unit,
    onSeasonSelected: (Int) -> Unit,
    onAddonFilterSelected: (String?) -> Unit,
    onEpisodeSelected: (Video) -> Unit,
    onEpisodeManualPlay: (Video) -> Unit,
    onStreamSelected: (Stream) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(
        uiState.showEpisodeStreams
    ) {
        try {
            if (!uiState.showEpisodeStreams) {
                episodesFocusRequester.requestFocus()
            }
        } catch (_: Exception) {
            // Focus requester may not be ready yet
        }
    }

    if (uiState.showEpisodeStreams) {
        val season = uiState.episodeStreamsSeason
        val episode = uiState.episodeStreamsEpisode
        val name = uiState.episodeStreamsTitle?.takeIf { it.isNotBlank() }
        val backFocusRequester = remember { FocusRequester() }
        val chipsFocusRequester = remember { FocusRequester() }
        KaiPlayerPanel(
            title = tr("Elige de dónde verlo", "Choose where to watch it from"),
            width = 760.dp,
            modifier = modifier,
            height = 492.dp,
            note = listOfNotNull(
                if (season != null && episode != null) tr("Temporada $season, episodio $episode", "Season $season, episode $episode") else null,
                name
            ).joinToString(". "),
            trailing = {
                KaiPill(
                    text = tr("Volver", "Back"),
                    onClick = onBackToEpisodes,
                    modifier = Modifier
                        .focusRequester(backFocusRequester)
                        .focusProperties { down = chipsFocusRequester }
                )
            }
        ) {
            Column(Modifier.weight(1f).fillMaxWidth()) {
                EpisodeStreamsView(
                    uiState = uiState,
                    runtimeMinutes = runtimeMinutes,
                    backButtonFocusRequester = backFocusRequester,
                    chipsFocusRequester = chipsFocusRequester,
                    onReload = onReloadEpisodeStreams,
                    onAddonFilterSelected = onAddonFilterSelected,
                    onStreamSelected = onStreamSelected
                )
            }
        }
    } else {
        EpisodesStrip(
            uiState = uiState,
            episodesFocusRequester = episodesFocusRequester,
            onSeasonSelected = onSeasonSelected,
            onEpisodeSelected = onEpisodeSelected,
            onEpisodeManualPlay = onEpisodeManualPlay,
            onClose = onClose,
            modifier = modifier.align(Alignment.BottomCenter)
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun EpisodeStreamsView(
    uiState: PlayerUiState,
    runtimeMinutes: Int?,
    backButtonFocusRequester: FocusRequester,
    chipsFocusRequester: FocusRequester,
    onReload: () -> Unit,
    onAddonFilterSelected: (String?) -> Unit,
    onStreamSelected: (Stream) -> Unit
) {
    val isRtl = isRtlLayout()
    val streamListState = rememberLazyListState()
    var userMovedFromFirstResult by remember { mutableStateOf(false) }
    var firstResultFocusAssigned by remember { mutableStateOf(false) }
    var firstStreamFocusRequestId by remember { mutableStateOf(0) }
    var listHasFocus by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var focusJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val advice = rememberStreamAdvice(uiState.episodeFilteredStreams, runtimeMinutes)

    val orderedAddonNames = remember(uiState.episodeAvailableAddons, uiState.episodeSourceChips) {
        buildList {
            addAll(uiState.episodeAvailableAddons)
            uiState.episodeSourceChips.forEach { if (it.name !in this) add(it.name) }
        }
    }
    val refreshFocusRequester = remember { FocusRequester() }
    val allFocusRequester = remember { FocusRequester() }
    val addonFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val chipFocusRequesters = remember(orderedAddonNames) {
        // Remove stale entries for addons that no longer exist
        addonFocusRequesters.keys.retainAll(orderedAddonNames.toSet())
        buildList {
            add(refreshFocusRequester)
            add(allFocusRequester)
            orderedAddonNames.forEach { addon ->
                add(addonFocusRequesters.getOrPut(addon) { FocusRequester() })
            }
        }
    }

    val streamKeys = remember(uiState.episodeFilteredStreams) {
        val seen = mutableMapOf<String, Int>()
        uiState.episodeFilteredStreams.map { stream ->
            val base = stream.stableKey(0)
            val count = seen.getOrDefault(base, 0)
            seen[base] = count + 1
            stream.stableKey(count)
        }
    }
    val firstStreamKey = streamKeys.firstOrNull()
    val streamFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    streamKeys.forEach { key ->
        streamFocusRequesters.getOrPut(key) { FocusRequester() }
    }
    var firstCardHasFocus by remember(firstStreamKey) { mutableStateOf(false) }

    var focusedStreamKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(streamKeys, focusedStreamKey, userMovedFromFirstResult) {
        if (!userMovedFromFirstResult) return@LaunchedEffect
        val key = focusedStreamKey ?: return@LaunchedEffect
        val newIndex = streamKeys.indexOf(key)
        if (newIndex < 0) return@LaunchedEffect
        val firstVisible = streamListState.firstVisibleItemIndex
        val lastVisible = streamListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: firstVisible
        if (newIndex < firstVisible || newIndex > lastVisible) {
            streamListState.scrollToItem(newIndex)
        }
        if (!listHasFocus) return@LaunchedEffect
        val requester = streamFocusRequesters[key]
        if (requester != null) {
            withFrameNanos { }
            runCatching { requester.requestFocus() }
        }
    }

    LaunchedEffect(uiState.isLoadingEpisodeStreams, firstStreamKey, userMovedFromFirstResult, firstResultFocusAssigned) {
        if (!uiState.isLoadingEpisodeStreams && firstStreamKey != null &&
            !userMovedFromFirstResult && !firstResultFocusAssigned
        ) {
            firstResultFocusAssigned = true
            firstStreamFocusRequestId += 1
        }
    }

    var trackedFirstStreamKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(firstStreamKey, uiState.episodeSelectedAddonFilter, listHasFocus) {
        if (uiState.episodeSelectedAddonFilter != null) {
            trackedFirstStreamKey = firstStreamKey
            return@LaunchedEffect
        }
        if (firstStreamKey != null && trackedFirstStreamKey != null &&
            firstStreamKey != trackedFirstStreamKey &&
            listHasFocus && !userMovedFromFirstResult
        ) {
            firstStreamFocusRequestId += 1
        }
        trackedFirstStreamKey = firstStreamKey
    }

    LaunchedEffect(firstStreamFocusRequestId) {
        val requestedKey = firstStreamKey
        if (firstStreamFocusRequestId <= 0 || requestedKey == null) return@LaunchedEffect
        streamListState.scrollToItem(0)
        repeat(30) {
            withFrameNanos { }
            if (firstCardHasFocus) return@LaunchedEffect
            runCatching { streamFocusRequesters.getValue(requestedKey).requestFocus() }
        }
    }

    val chipListState = rememberLazyListState()
    fun requestChipFocus(index: Int) {
        if (index !in chipFocusRequesters.indices) return
        userMovedFromFirstResult = true
        focusJob?.cancel()
        focusJob = scope.coroutineLaunch {
            withFrameNanos { }
            chipListState.focusChip(index, chipFocusRequesters)
        }
    }

    fun onAddonFilterSelectedGuarded(addon: String?) {
        userMovedFromFirstResult = true
        val targetRequester = if (addon == null) {
            chipFocusRequesters.getOrNull(1)
        } else {
            addonFocusRequesters[addon]
        }
        focusJob?.cancel()
        // Focus the chip before the results change: once the focused card is gone,
        // Compose would otherwise park focus on another chip first.
        focusJob = scope.coroutineLaunch(start = CoroutineStart.UNDISPATCHED) {
            chipListState.focusChip(chipFocusRequesters.indexOf(targetRequester), chipFocusRequesters)
        }
        onAddonFilterSelected(addon)
    }

    LaunchedEffect(uiState.episodeSelectedAddonFilter) {
        streamListState.scrollToItem(0)
    }

    // --- Filter chips ---
    AnimatedVisibility(
        visible = uiState.episodeSourceChips.isNotEmpty() || uiState.episodeAvailableAddons.isNotEmpty(),
        enter = fadeIn(animationSpec = tween(200)),
        exit = fadeOut(animationSpec = tween(120))
    ) {
        Box(modifier = Modifier.focusRequester(chipsFocusRequester)) {
            AddonFilterChips(
                addons = uiState.episodeAvailableAddons,
                sourceChips = uiState.episodeSourceChips,
                selectedAddon = uiState.episodeSelectedAddonFilter,
                isStillFetching = uiState.isLoadingEpisodeStreams ||
                    uiState.episodeSourceChips.any { it.status == SourceChipStatus.LOADING },
                onRefresh = {
                    userMovedFromFirstResult = false
                    firstResultFocusAssigned = false
                    onReload()
                },
                onAddonSelected = { onAddonFilterSelected(it) },
                externalFocusRequesters = chipFocusRequesters,
                externalOrderedNames = orderedAddonNames,
                chipListState = chipListState,
                alignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
                onUpKey = {
                    try { backButtonFocusRequester.requestFocus() } catch (_: Exception) {}
                },
                debugTag = "EpisodeSidePanel"
            )
        }
    }

    Spacer(modifier = Modifier.height(4.dp))

    // --- Content ---
    when {
        uiState.isLoadingEpisodeStreams ->
            KaiStreamRowsLoading(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), count = 5)

        uiState.episodeStreamsError != null -> {
            Text(
                text = uiState.episodeStreamsError,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f)
            )
        }

        uiState.episodeFilteredStreams.isEmpty() -> {
            Text(
                text = tr("Ningún complemento encontró fuentes para este episodio.", "No add-on found sources for this episode."),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        else -> {
            val lastKeyRepeatDispatchRef = remember { java.util.concurrent.atomic.AtomicLong(0L) }

            LazyColumn(
                state = streamListState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxHeight()
                    .onFocusChanged { listHasFocus = it.hasFocus }
                    .onKeyEvent { event ->
                        if (event.nativeKeyEvent.action != KeyEvent.ACTION_DOWN) return@onKeyEvent false

                        if (event.nativeKeyEvent.repeatCount > 0) {
                            val now = android.os.SystemClock.uptimeMillis()
                            if (now - lastKeyRepeatDispatchRef.get() < 112L) return@onKeyEvent true
                            lastKeyRepeatDispatchRef.set(now)
                        }

                        if (event.key == androidx.compose.ui.input.key.Key.DirectionDown) {
                            userMovedFromFirstResult = true
                        }

                        if (orderedAddonNames.isEmpty()) return@onKeyEvent false
                        val allOptions = listOf<String?>(null) + orderedAddonNames
                        val currentIdx = allOptions.indexOf(uiState.episodeSelectedAddonFilter)
                        when (event.key) {
                            androidx.compose.ui.input.key.Key.DirectionLeft -> {
                                if (isRtl) {
                                    if (currentIdx < allOptions.lastIndex) {
                                        onAddonFilterSelectedGuarded(allOptions[currentIdx + 1])
                                        true
                                    } else { true }
                                } else {
                                    if (currentIdx > 0) {
                                        onAddonFilterSelectedGuarded(allOptions[currentIdx - 1])
                                        true
                                    } else {
                                        true
                                    }
                                }
                            }
                            androidx.compose.ui.input.key.Key.DirectionRight -> {
                                if (isRtl) {
                                    if (currentIdx > 0) {
                                        onAddonFilterSelectedGuarded(allOptions[currentIdx - 1])
                                        true
                                    } else {
                                        true
                                    }
                                } else {
                                    if (currentIdx < allOptions.lastIndex) {
                                        onAddonFilterSelectedGuarded(allOptions[currentIdx + 1])
                                        true
                                    } else { true }
                                }
                            }
                            else -> false
                        }
                    }
            ) {
                itemsIndexed(uiState.episodeFilteredStreams, key = { index, _ ->
                    streamKeys[index]
                }) { index, stream ->
                    StreamItem(
                        stream = stream,
                        focusRequester = streamFocusRequesters.getValue(streamKeys[index]),
                        showFileSizeBadges = uiState.showFileSizeBadges,
                        showAddonLogo = uiState.showAddonLogo,
                        advice = advice,
                        runtimeMinutes = runtimeMinutes,
                        onClick = { onStreamSelected(stream) },
                        onFocusChanged = { focused ->
                            if (focused) {
                                focusedStreamKey = streamKeys[index]
                            }
                            if (index == 0) {
                                firstCardHasFocus = focused
                            }
                        },
                        onUpKey = if (index == 0 && chipFocusRequesters.isNotEmpty()) {{
                            val idx = if (uiState.episodeSelectedAddonFilter == null) 1
                                      else orderedAddonNames.indexOf(uiState.episodeSelectedAddonFilter) + 2
                            requestChipFocus(idx)
                        }} else null
                    )
                }
            }
        }
    }
}

/** Seasons on top and the episodes of the chosen one side by side, with the one playing in the middle. */
@Composable
private fun EpisodesStrip(
    uiState: PlayerUiState,
    episodesFocusRequester: FocusRequester,
    onSeasonSelected: (Int) -> Unit,
    onEpisodeSelected: (Video) -> Unit,
    onEpisodeManualPlay: (Video) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val seasonTabFocusRequester = remember { FocusRequester() }
    val episodesListState = rememberLazyListState()
    var seasonTabsFocused by remember { mutableStateOf(false) }
    var detailsEpisode by remember { mutableStateOf<Video?>(null) }
    val isEpisodeWatched: (Video) -> Boolean = { episode ->
        val episodeKey = episode.season?.let { s -> episode.episode?.let { e -> s to e } }
        episodeKey != null && (
            uiState.episodeWatchProgressMap[episodeKey]?.isCompleted() == true ||
                uiState.watchedEpisodeKeys.contains(episodeKey)
            )
    }
    val lastOpenedEpisodeIndex = remember(
        uiState.episodes,
        uiState.episodeStreamsForVideoId
    ) {
        val targetId = uiState.episodeStreamsForVideoId
        if (targetId.isNullOrBlank()) -1
        else uiState.episodes.indexOfFirst { it.id == targetId }
    }
    val currentEpisodeIndex = remember(uiState.episodes, uiState.currentSeason, uiState.currentEpisode) {
        uiState.episodes.indexOfFirst { episode ->
            episode.season == uiState.currentSeason && episode.episode == uiState.currentEpisode
        }
    }

    LaunchedEffect(uiState.showEpisodeStreams, uiState.episodes, currentEpisodeIndex) {
        if (uiState.showEpisodeStreams || uiState.episodes.isEmpty()) return@LaunchedEffect

        val targetIndex = when {
            lastOpenedEpisodeIndex >= 0 -> lastOpenedEpisodeIndex
            currentEpisodeIndex >= 0 -> currentEpisodeIndex
            else -> 0
        }
        runCatching {
            episodesListState.scrollToItem((targetIndex - 1).coerceAtLeast(0))
            // Focusing a tab loads its season and re-runs this effect, so pulling focus down here would drag the user off the tab row while browsing.
            if (seasonTabsFocused) return@runCatching
            delay(32)
            episodesFocusRequester.requestFocus()
        }
    }

    val sortedSeasons = remember(uiState.episodesAvailableSeasons) {
        val regular = uiState.episodesAvailableSeasons.filter { it > 0 }.sorted()
        val specials = uiState.episodesAvailableSeasons.filter { it == 0 }
        regular + specials
    }
    var focusedEpisode by remember { mutableStateOf<Video?>(null) }

    Column(
        modifier = modifier.fillMaxWidth().padding(bottom = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KaiPanelTitle(tr("Episodios", "Episodes"))
        if (sortedSeasons.isNotEmpty()) {
            // hasFocus covers the whole row, so this stays true while moving between tabs and clears only once focus leaves for the list.
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .onFocusChanged { seasonTabsFocused = it.hasFocus }
            ) {
                EpisodesSeasonTabs(
                    seasons = sortedSeasons,
                    selectedSeason = uiState.episodesSelectedSeason,
                    selectedTabFocusRequester = seasonTabFocusRequester,
                    onSeasonSelected = onSeasonSelected
                )
            }
        }

        when {
            uiState.isLoadingEpisodes -> StripMessage { LoadingIndicator() }
            uiState.episodesError != null -> StripMessage { StripText(uiState.episodesError) }
            uiState.episodes.isEmpty() -> StripMessage { StripText(tr("Esta temporada todavía no tiene episodios.", "This season has no episodes yet.")) }
            else -> LazyRow(
                state = episodesListState,
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 48.dp, vertical = 18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusProperties { up = seasonTabFocusRequester }
                    .onPreviewKeyEvent { event ->
                        // Down goes back to the video, the way the strip came.
                        val native = event.nativeKeyEvent
                        if (native.keyCode != KeyEvent.KEYCODE_DPAD_DOWN) return@onPreviewKeyEvent false
                        if (native.action == KeyEvent.ACTION_DOWN && native.repeatCount == 0) onClose()
                        true
                    }
            ) {
                itemsIndexed(uiState.episodes, key = { index, episode -> "${episode.id}#$index" }) { index, episode ->
                    val isCurrent = episode.season == uiState.currentSeason &&
                        episode.episode == uiState.currentEpisode
                    val requestInitialFocus = when {
                        lastOpenedEpisodeIndex >= 0 -> index == lastOpenedEpisodeIndex
                        currentEpisodeIndex >= 0 -> isCurrent
                        else -> index == 0
                    }
                    EpisodeCard(
                        episode = episode,
                        isCurrent = isCurrent,
                        isWatched = isEpisodeWatched(episode),
                        seen = episode.season?.let { s -> episode.episode?.let { e -> s to e } }
                            ?.let { uiState.episodeWatchProgressMap[it] }
                            ?.progressPercentage,
                        blurUnwatched = uiState.blurUnwatchedEpisodes,
                        modifier = Modifier
                            .then(if (requestInitialFocus) Modifier.focusRequester(episodesFocusRequester) else Modifier)
                            .seasonKeys(
                                first = index == 0,
                                last = index == uiState.episodes.lastIndex,
                                seasons = sortedSeasons,
                                selected = uiState.episodesSelectedSeason,
                                onSeason = onSeasonSelected
                            ),
                        onFocus = { focused -> if (focused) focusedEpisode = episode },
                        onClick = { onEpisodeSelected(episode) },
                        onLongClick = { detailsEpisode = episode }
                    )
                }
            }
        }

        // What the episode in focus is about, always in the same place.
        Box(Modifier.width(640.dp).height(40.dp), contentAlignment = Alignment.TopCenter) {
            val overview = focusedEpisode?.overview?.takeIf { it.isNotBlank() }
            if (overview != null) {
                Text(
                    text = overview,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        textDirection = overview.contentTextDirection()
                    ),
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    detailsEpisode?.let { episode ->
        EpisodeOptionsOverlay(
            episode = episode,
            isWatched = isEpisodeWatched(episode),
            blurUnwatchedEpisodes = uiState.blurUnwatchedEpisodes,
            style = uiState.episodeOptionsOverlayStyle,
            isPending = false,
            showWatchedActions = false,
            isCurrentlyPlaying = episode.season == uiState.currentSeason &&
                episode.episode == uiState.currentEpisode,
            showPlayManually = episode.season != uiState.currentSeason ||
                episode.episode != uiState.currentEpisode,
            onDismiss = { detailsEpisode = null },
            onNavigateEpisode = { step ->
                adjacentEpisode(uiState.episodes, episode, step)?.let { detailsEpisode = it }
            },
            onPlay = {
                detailsEpisode = null
                onEpisodeSelected(episode)
            },
            onPlayManually = {
                detailsEpisode = null
                onEpisodeManualPlay(episode)
            },
            onToggleWatched = {}
        )
    }
}

// Matches the debounce the details screen uses for the same focus-driven season switch.
private const val SeasonFocusSelectDelayMillis = 150L

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun EpisodesSeasonTabs(
    seasons: List<Int>,
    selectedSeason: Int?,
    selectedTabFocusRequester: FocusRequester,
    onSeasonSelected: (Int) -> Unit
) {
    val seasonTabsListState = rememberLazyListState()
    // Falls back to the first tab for an unknown season, so the focus requester always has a tab to attach to.
    val focusEntryIndex = remember(seasons, selectedSeason) {
        seasons.indexOf(selectedSeason).coerceAtLeast(0)
    }

    LaunchedEffect(selectedSeason, seasons) {
        val targetIndex = seasons.indexOf(selectedSeason)
        if (seasonTabsListState.layoutInfo.visibleItemsInfo.any { it.index == targetIndex }) return@LaunchedEffect
        if (targetIndex >= 0) {
            runCatching { seasonTabsListState.animateScrollToItem(targetIndex) }
        }
    }

    // Debounced so holding the D-pad across the row does not load every season it passes through.
    var pendingSeason by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(pendingSeason) {
        val target = pendingSeason ?: return@LaunchedEffect
        delay(SeasonFocusSelectDelayMillis)
        onSeasonSelected(target)
        pendingSeason = null
    }

    LazyRow(
        state = seasonTabsListState,
        modifier = Modifier
            .fillMaxWidth()
            .focusRestorer(selectedTabFocusRequester),
        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
        contentPadding = PaddingValues(horizontal = 48.dp, vertical = 7.dp)
    ) {
        itemsIndexed(seasons, key = { _, season -> season }) { index, season ->
            val isSelected = selectedSeason == season
            KaiPill(
                text = if (season == 0) tr("Especiales", "Specials") else tr("Temporada $season", "Season $season"),
                onClick = { onSeasonSelected(season) },
                selected = isSelected,
                modifier = Modifier
                    .then(if (index == focusEntryIndex) Modifier.focusRequester(selectedTabFocusRequester) else Modifier)
                    .semantics {
                        role = Role.Tab
                        this.selected = isSelected
                    },
                onFocus = { focused -> if (focused && season != selectedSeason) pendingSeason = season }
            )
        }
    }
}

@Composable
private fun StripMessage(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().height(196.dp), contentAlignment = Alignment.Center, content = content)
}

@Composable
private fun StripText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.8f))
}

/** Going past the last episode opens the next season, and before the first one, the previous. */
@Composable
private fun Modifier.seasonKeys(
    first: Boolean,
    last: Boolean,
    seasons: List<Int>,
    selected: Int?,
    onSeason: (Int) -> Unit
): Modifier {
    if (!first && !last) return this
    val isRtl = isRtlLayout()
    return onPreviewKeyEvent { event ->
        val native = event.nativeKeyEvent
        if (native.action != KeyEvent.ACTION_DOWN || native.repeatCount > 0) return@onPreviewKeyEvent false
        val back = native.keyCode == if (isRtl) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        val forward = native.keyCode == if (isRtl) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        val at = seasons.indexOf(selected)
        if (at < 0) return@onPreviewKeyEvent false
        val target = when {
            back && first -> seasons.getOrNull(at - 1)
            forward && last -> seasons.getOrNull(at + 1)
            else -> null
        } ?: return@onPreviewKeyEvent false
        onSeason(target)
        true
    }
}

@Composable
private fun EpisodeCard(
    episode: Video,
    isCurrent: Boolean,
    isWatched: Boolean,
    seen: Float?,
    blurUnwatched: Boolean,
    modifier: Modifier,
    onFocus: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    val colors = rememberKaiPlayerColors()
    val shape = RoundedCornerShape(14.dp)
    val shouldBlur = blurUnwatched && !isWatched
    val name = episode.title.localizeEpisodeTitle(context).ifBlank { tr("Episodio", "Episode") }
    var focused by remember { mutableStateOf(false) }
    val model = remember(context, episode.thumbnail, shouldBlur) {
        ImageRequest.Builder(context)
            .data(episode.thumbnail)
            .size(448, 252)
            .crossfade(true)
            .apply { if (shouldBlur) transformations(com.nuvio.tv.ui.util.BlurTransformation()) }
            .build()
    }
    Column(Modifier.width(EPISODE_WIDTH)) {
        KaiPressable(
            onClick = onClick,
            onLongClick = onLongClick,
            shape = shape,
            focusedScale = 1.05f,
            onFocus = {
                focused = it
                onFocus(it)
            },
            modifier = modifier
        ) {
            Box(
                Modifier
                    .width(EPISODE_WIDTH)
                    .height(EPISODE_WIDTH * 9 / 16)
                    .clip(shape)
                    .background(Color.White.copy(alpha = 0.10f))
            ) {
                AsyncImage(
                    model = model,
                    contentDescription = name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                if (isWatched && !isCurrent) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(7.dp)
                            .size(20.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.fill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Check, tr("Visto", "Watched"), tint = colors.onGradient, modifier = Modifier.size(13.dp))
                    }
                }
                val part = seen?.takeIf { it > 0.01f && it < 0.95f }
                if (part != null) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 9.dp, vertical = 8.dp)
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.34f))
                    ) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(part).background(Color.White))
                    }
                }
            }
        }
        Column(Modifier.kaiUnderPicture(focused, EPISODE_WIDTH * 9 / 16, 1.09f, space = 12.dp)) {
            Text(
                text = listOfNotNull(episode.episode?.let { "$it." }, name).joinToString(" "),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 12.dp, start = 3.dp)
            )
            val state = when {
                isCurrent -> tr("Viendo ahora", "Watching now")
                seen != null && seen > 0.01f && seen < 0.95f -> tr("Lo dejaste a medias", "You left it halfway")
                isWatched -> tr("Visto", "Watched")
                else -> remember(episode.released) {
                    episode.released?.let { formatReleaseDate(it) }?.takeIf { it.isNotBlank() }
                }
            }
            Text(
                text = state.orEmpty(),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = if (isCurrent) colors.glow else Color.White.copy(alpha = 0.62f),
                maxLines = 1,
                modifier = Modifier.padding(start = 3.dp)
            )
        }
    }
}

private val EPISODE_WIDTH = 200.dp
