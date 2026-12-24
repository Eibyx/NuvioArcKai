package com.nuvio.tv.ui.screens.library

import com.nuvio.tv.core.util.tr
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.artwork.withChosenArtwork
import com.nuvio.tv.core.cloud.CloudLibraryItem
import com.nuvio.tv.core.cloud.CloudLibraryItemType
import com.nuvio.tv.core.cloud.CloudLibraryPlaybackInfo
import com.nuvio.tv.data.anilist.isUnresolvedAniListEntry
import com.nuvio.tv.data.local.PlayerPreference
import com.nuvio.tv.domain.model.LibrarySourceMode
import com.nuvio.tv.domain.model.PosterShape
import com.nuvio.tv.ui.components.GridContentCard
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.components.PosterCardDefaults
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.KaiTextField
import com.nuvio.tv.ui.kai.PillShape
import com.nuvio.tv.ui.kai.kaiDialog
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.screens.home.HeroBackdropState
import com.nuvio.tv.ui.screens.settings.TrackingSettingsViewModel
import com.nuvio.tv.ui.screens.stream.PlayerChoiceDialog
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.localizedContentType
import com.nuvio.tv.ui.util.localizedGenreLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val KEY_REPEAT_THROTTLE_MS = 80L

private enum class LibraryViewMode {
    Saved,
    Cloud,
    Servers
}

@Composable
private fun localizedTypeLabel(key: String): String = when (key.lowercase()) {
    LibraryTypeTab.ALL_KEY -> stringResource(R.string.library_type_all)
    else -> localizedContentType(key)
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel = hiltViewModel(),
    serversViewModel: LibraryServersViewModel = hiltViewModel(),
    trackingViewModel: TrackingSettingsViewModel = hiltViewModel(),
    showBuiltInHeader: Boolean = true,
    onNavigateToDetail: (String, String, String?) -> Unit,
    onNavigateToCatalogSeeAll: (String, String, String) -> Unit = { _, _, _ -> },
    onCloudPlaybackResolved: (CloudLibraryPlaybackInfo) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val tracking by trackingViewModel.uiState.collectAsState()
    val watchedMovieIds by viewModel.watchedMovieIds.collectAsState()
    val watchedSeriesIds by viewModel.watchedSeriesIds.collectAsState()
    val activityContext = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDeleteConfirm by remember(uiState.showManageDialog) { mutableStateOf(false) }
    var selectedViewMode by rememberSaveable { mutableStateOf(LibraryViewMode.Saved) }
    val servers by serversViewModel.servers.collectAsState()
    val serverShelves by serversViewModel.shelves.collectAsState()
    val hasServers = servers.enabledConnections.isNotEmpty()
    val viewModes = LibraryViewMode.entries.filter { it != LibraryViewMode.Servers || hasServers }
    val viewMode = selectedViewMode.takeIf { it in viewModes } ?: LibraryViewMode.Saved
    var activeCloudItem by remember { mutableStateOf<CloudLibraryItem?>(null) }
    var pendingCloudPlayback by remember { mutableStateOf<CloudLibraryPlaybackInfo?>(null) }
    var showCloudPlayerChoice by remember { mutableStateOf(false) }
    val primaryFocusRequester = remember { FocusRequester() }
    val selectorFocusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    var pendingPrimaryFocus by remember { mutableStateOf(true) }
    var serverFocusTarget by remember {
        mutableStateOf(serversViewModel.focusedShelfKey?.let { key -> serversViewModel.focusedIndexes[key]?.let { key to it } })
    }
    var lastFocusedPosterKey by rememberSaveable { mutableStateOf<String?>(null) }
    val visibleItemKeys = remember(uiState.visibleItems) {
        uiState.visibleItems.map { "${it.type}:${it.id}" }
    }
    val visibleItemIndexByKey = remember(visibleItemKeys) {
        visibleItemKeys.withIndex().associate { (index, key) -> key to index }
    }
    val posterFocusRequesters = remember(visibleItemKeys) {
        visibleItemKeys.associateWith { FocusRequester() }
    }
    val layoutDirection = LocalLayoutDirection.current
    val firstVisiblePosterKey = visibleItemKeys.firstOrNull()
    val firstVisibleCardKey = visibleItemKeys.let { keys ->
        if (layoutDirection == LayoutDirection.Rtl) {
            keys.lastOrNull()  // Last in logical order = rightmost in RTL
        } else {
            keys.firstOrNull() // First in logical order = leftmost in LTR
        }
    }
    // Eight in a row with the usual size, more or fewer with the size chosen in the settings.
    val posterWidth = (uiState.posterCardWidthDp * LIBRARY_POSTER_PART).dp
    val posterCardStyle = PosterCardDefaults.Style.copy(
        width = posterWidth,
        height = posterWidth * 1.5f,
        cornerRadius = uiState.posterCardCornerRadiusDp.dp
    )

    val routeCloudPlayback: (CloudLibraryPlaybackInfo) -> Unit = { info ->
        scope.launch {
            when (viewModel.getPlayerPreference()) {
                PlayerPreference.INTERNAL -> onCloudPlaybackResolved(info)
                PlayerPreference.EXTERNAL -> {
                    viewModel.launchCloudPlaybackExternally(info, activityContext)
                }
                PlayerPreference.ASK_EVERY_TIME -> {
                    pendingCloudPlayback = info
                    showCloudPlayerChoice = true
                }
            }
        }
    }

    LaunchedEffect(viewMode, uiState.cloudLibrary.isEnabled, uiState.cloudLibrary.isLoaded, uiState.cloudLibrarySettingsVersion) {
        if (viewMode == LibraryViewMode.Cloud) {
            viewModel.ensureCloudLibraryLoaded()
        }
    }

    LaunchedEffect(viewMode, servers.revision) {
        if (viewMode == LibraryViewMode.Servers) serversViewModel.load()
    }

    LaunchedEffect(uiState.isLoading) {
        if (uiState.isLoading) {
            pendingPrimaryFocus = true
        }
    }

    LaunchedEffect(uiState.isLoading, uiState.sourceMode, uiState.listTabs.size) {
        if (!uiState.isLoading && pendingPrimaryFocus && viewMode == LibraryViewMode.Servers && serverFocusTarget != null) {
            pendingPrimaryFocus = false
        }
        if (!uiState.isLoading && pendingPrimaryFocus) {
            val restoreKey = lastFocusedPosterKey
            val restoreIndex = restoreKey?.let { visibleItemIndexByKey[it] }
            val restoreRequester = restoreKey?.let { posterFocusRequesters[it] }

            var focused = false
            if (restoreIndex != null && restoreRequester != null) {
                if (gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0) {
                    runCatching { gridState.scrollToItem(restoreIndex) }
                }
                focused = runCatching { restoreRequester.requestFocus() }.isSuccess
                if (!focused) {
                    delay(16)
                    focused = runCatching { restoreRequester.requestFocus() }.isSuccess
                }
            }

            if (!focused) {
                focused = runCatching { primaryFocusRequester.requestFocus() }.isSuccess
            }
            if (!focused) {
                delay(16)
                runCatching { primaryFocusRequester.requestFocus() }
            }
            pendingPrimaryFocus = false
        }
    }

    LaunchedEffect(uiState.sortSelectionVersion, firstVisiblePosterKey) {
        if (uiState.sortSelectionVersion <= 0L) return@LaunchedEffect
        val targetKey = firstVisiblePosterKey ?: return@LaunchedEffect
        runCatching { gridState.scrollToItem(0) }
        var focused = false
        repeat(6) {
            focused = posterFocusRequesters[targetKey]
                ?.let { requester -> runCatching { requester.requestFocus() }.isSuccess }
                ?: false
            if (focused) return@LaunchedEffect
            delay(24)
        }
    }

    if (uiState.isLoading) {
        val loadingFocusRequester = remember { FocusRequester() }
        val loadingLabel = stringResource(R.string.library_syncing_library)
        LaunchedEffect(uiState.isLoading) {
            loadingFocusRequester.requestFocus()
        }

        Box(
            modifier = Modifier
                .fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(loadingFocusRequester)
                    .semantics { contentDescription = loadingLabel }
                    .focusable()
            )
            Column(
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LoadingIndicator()
                Text(
                    text = tr("Trayendo tu biblioteca", "Getting your library"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = kaiInk().copy(alpha = 0.8f)
                )
            }
        }
        return
    }

    val lastKeyRepeatTime = remember { longArrayOf(0L) }

    val globalLandscape = com.nuvio.tv.ui.components.LocalLandscapePosterMode.current

    LazyVerticalGrid(
        columns = GridCells.Adaptive(
            minSize = if (globalLandscape) posterCardStyle.height else posterCardStyle.width
        ),
        state = gridState,
        modifier = Modifier
            .fillMaxSize()
            .focusRestorer {
                val lastKey = lastFocusedPosterKey
                (if (lastKey != null && lastKey in posterFocusRequesters) {
                    posterFocusRequesters[lastKey]
                } else {
                    posterFocusRequesters[firstVisibleCardKey]
                }) ?: FocusRequester()
            }
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                if (native.action == AndroidKeyEvent.ACTION_DOWN && native.repeatCount > 0) {
                    val now = System.currentTimeMillis()
                    if (now - lastKeyRepeatTime[0] < KEY_REPEAT_THROTTLE_MS) {
                        return@onPreviewKeyEvent true
                    }
                    lastKeyRepeatTime[0] = now
                }
                false
            },
        contentPadding = PaddingValues(start = 36.dp, end = 36.dp, top = 28.dp, bottom = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            val sources = tracking.availableLibrarySourceModes.ifEmpty { listOf(uiState.sourceMode) }
            val places = sources.sortedBy { it == LibrarySourceMode.LOCAL }.map { LibraryPlace.Lists(it) } +
                LibraryPlace.Cloud +
                if (hasServers) listOf(LibraryPlace.Servers) else emptyList()
            LibraryHeader(
                places = places,
                selected = when (viewMode) {
                    LibraryViewMode.Saved -> LibraryPlace.Lists(uiState.sourceMode)
                    LibraryViewMode.Cloud -> LibraryPlace.Cloud
                    LibraryViewMode.Servers -> LibraryPlace.Servers
                },
                cloudName = uiState.cloudLibrary.providers.singleOrNull()?.providerName ?: "TorBox".takeIf { uiState.cloudLibrary.providers.isEmpty() },
                primaryFocusRequester = primaryFocusRequester,
                onSelected = { place ->
                    when (place) {
                        is LibraryPlace.Lists -> {
                            selectedViewMode = LibraryViewMode.Saved
                            if (place.source != uiState.sourceMode) trackingViewModel.selectLibrarySourceMode(place.source)
                        }
                        LibraryPlace.Cloud -> selectedViewMode = LibraryViewMode.Cloud
                        LibraryPlace.Servers -> selectedViewMode = LibraryViewMode.Servers
                    }
                }
            )
        }

        if (viewMode == LibraryViewMode.Saved) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                val counts = remember(uiState.allItems, uiState.listTabs) {
                    uiState.listTabs.associate { tab -> tab.key to uiState.allItems.count { tab.key in it.listKeys } }
                }
                val everything = LibraryTypeTab.ALL_KEY
                LibraryPills(
                    lists = if (uiState.sourceMode == LibrarySourceMode.LOCAL) {
                        emptyList()
                    } else {
                        uiState.listTabs.map { LibraryChoice(it.key, it.inSpanish(), counts[it.key]) }
                    },
                    selectedList = uiState.selectedListKey,
                    onSelectList = viewModel::onSelectListTab,
                    filters = buildList {
                        if (uiState.availableSortOptions.isNotEmpty()) add {
                            LibraryFilter(
                                name = tr("Orden", "Order"),
                                choices = uiState.availableSortOptions.map { LibraryChoice(it.key, it.inWords()) },
                                selected = uiState.selectedSortOption.key,
                                neutral = null,
                                onSelect = { key ->
                                    uiState.availableSortOptions.firstOrNull { it.key == key }?.let(viewModel::onSelectSortOption)
                                }
                            )
                        }
                        if (uiState.availableTypeTabs.size > 2) add {
                            LibraryFilter(
                                name = tr("Tipo", "Type"),
                                choices = uiState.availableTypeTabs.map { tab ->
                                    LibraryChoice(
                                        value = tab.key,
                                        name = if (tab.key == everything) tr("Todo", "All") else tab.key.typeInWords(),
                                        count = tab.label.substringAfterLast("(", "").removeSuffix(")").toIntOrNull()
                                    )
                                },
                                selected = uiState.selectedTypeTab?.key ?: everything,
                                neutral = everything,
                                onSelect = { key ->
                                    uiState.availableTypeTabs.firstOrNull { it.key == key }?.let(viewModel::onSelectTypeTab)
                                }
                            )
                        }
                        if (uiState.availableGenres.isNotEmpty()) add {
                            LibraryFilter(
                                name = tr("Género", "Genre"),
                                choices = listOf(LibraryChoice(everything, tr("Todos", "All"))) +
                                    uiState.availableGenres.map { LibraryChoice(it.key, localizedGenreLabel(it.label), it.count) },
                                selected = uiState.selectedGenre ?: everything,
                                neutral = everything,
                                onSelect = { viewModel.onSelectGenre(it.takeIf { key -> key != everything }) }
                            )
                        }
                        if (uiState.availableYears.isNotEmpty()) add {
                            LibraryFilter(
                                name = tr("Año", "Year"),
                                choices = listOf(LibraryChoice(everything, tr("Todos", "All"))) +
                                    uiState.availableYears.map { LibraryChoice(it.key, it.label, it.count) },
                                selected = uiState.selectedYear ?: everything,
                                neutral = everything,
                                onSelect = { viewModel.onSelectYear(it.takeIf { key -> key != everything }) }
                            )
                        }
                        add {
                            LibraryFilter(
                                name = tr("Visto", "Watched"),
                                choices = LibraryWatchedFilter.entries.map {
                                    LibraryChoice(
                                        it.key,
                                        when (it) {
                                            LibraryWatchedFilter.ALL -> tr("Todo", "All")
                                            LibraryWatchedFilter.WATCHED -> tr("Solo lo que ya vi", "Only what I have watched")
                                            LibraryWatchedFilter.UNWATCHED -> tr("Solo lo que no he visto", "Only what I have not watched")
                                        }
                                    )
                                },
                                selected = uiState.selectedWatchedFilter.key,
                                neutral = LibraryWatchedFilter.ALL.key,
                                onSelect = { key ->
                                    LibraryWatchedFilter.entries.firstOrNull { it.key == key }?.let(viewModel::onSelectWatchedFilter)
                                }
                            )
                        }
                        if (uiState.listManagement != null && uiState.isTrackingAuthenticated) {
                            add {
                                KaiPill(
                                    text = tr("Mis listas", "My lists"),
                                    icon = Icons.Rounded.Edit,
                                    onClick = viewModel::onOpenManageLists,
                                    enabled = !uiState.pendingOperation && !uiState.isSyncing
                                )
                            }
                            add {
                                KaiPill(
                                    text = if (uiState.isSyncing) tr("Actualizando", "Updating") else tr("Actualizar", "Update"),
                                    icon = Icons.Rounded.Refresh,
                                    onClick = viewModel::onRefresh,
                                    enabled = !uiState.pendingOperation && !uiState.isSyncing
                                )
                            }
                        }
                    }
                )
            }

            if (uiState.visibleItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    val service = when (uiState.sourceMode) {
                        LibrarySourceMode.TRAKT -> "Trakt"
                        LibrarySourceMode.SIMKL -> "Simkl"
                        LibrarySourceMode.ANILIST -> "AniList"
                        LibrarySourceMode.MDBLIST -> "MDBList"
                        LibrarySourceMode.LOCAL -> null
                    }
                    if (service != null && !uiState.isTrackingAuthenticated) {
                        LibraryNote(tr("Conecta tu cuenta de $service", "Connect your $service account"), tr("Entra a Ajustes, Seguimiento, y conecta $service para ver aquí tus listas.", "Go to Settings, Tracking, and connect $service to see your lists here."))
                    } else if (uiState.allItems.isEmpty()) {
                        LibraryNote(
                            tr("Tu biblioteca está vacía", "Your library is empty"),
                            if (service == null) {
                                tr("Abre una serie o película y presiona Mi lista. También puedes mantener presionado OK sobre un póster.", "Open a series or movie and press My list. You can also hold OK on a poster.")
                            } else {
                                tr("Lo que agregues en $service, desde aquí o desde el celular, aparecerá en esta pantalla.", "Whatever you add on $service, from here or from your phone, shows on this screen.")
                            }
                        )
                    } else {
                        LibraryNote(tr("Aquí no hay nada", "There is nothing here"), tr("Prueba con otra lista o quita alguno de los filtros de arriba.", "Try another list or remove one of the filters above."))
                    }
                }
            }

            items(uiState.visibleItems, key = { "${it.type}:${it.id}" }) { item ->
                val focusKey = "${item.type}:${item.id}"
                val isSeries = item.type.equals("series", ignoreCase = true) || item.type.equals("tv", ignoreCase = true)
                val previewForLongPress = remember(item) {
                    item.toMetaPreview().copy(posterShape = PosterShape.POSTER)
                }
                val onFocused = remember(item) {
                    {
                        lastFocusedPosterKey = focusKey
                        viewModel.prefetchMetaOnFocus(item.id, item.type)
                    }
                }
                val onClick = remember(item) {
                    {
                        lastFocusedPosterKey = focusKey
                        // NuvioArcKai: an AniList entry with no MAL/Kitsu/IMDb id is listed but opens no empty detail page.
                        if (item.isUnresolvedAniListEntry()) {
                            android.widget.Toast.makeText(activityContext, activityContext.getString(R.string.kai_anilist_unresolved_entry), android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            val backdrop = viewModel.getCachedBackdrop(item.id, item.type)
                            HeroBackdropState.update(backdrop)
                            onNavigateToDetail(item.id, item.type, item.addonBaseUrl)
                        }
                    }
                }
                val onLongPress = remember(item) {
                    {
                        lastFocusedPosterKey = focusKey
                        viewModel.posterOptions.show(previewForLongPress, item.addonBaseUrl)
                    }
                }
                val advance = item.episodesWatched
                Column {
                    GridContentCard(
                        item = previewForLongPress.withChosenArtwork(),
                        posterCardStyle = posterCardStyle,
                        isWatched = if (isSeries) item.id in watchedSeriesIds else item.id in watchedMovieIds,
                        focusRequester = posterFocusRequesters[focusKey],
                        // With progress to show, the picture already says which one it is.
                        showLabel = advance == null,
                        onFocused = onFocused,
                        onClick = onClick,
                        onLongPress = onLongPress
                    )
                    if (advance != null) LibraryAdvance(advance, item.episodesTotal, Modifier.width(posterWidth))
                }
            }
        } else if (viewMode == LibraryViewMode.Servers) {
            libraryServerContent(
                shelves = serverShelves,
                posterCardStyle = posterCardStyle,
                rowInset = 36.dp,
                focusTarget = serverFocusTarget,
                focusedIndexes = serversViewModel.focusedIndexes,
                onItemFocused = { shelfKey, index ->
                    val target = serverFocusTarget
                    if (target == null || target == shelfKey to index) {
                        serverFocusTarget = null
                        serversViewModel.onItemFocused(shelfKey, index)
                    }
                },
                isWatched = { item ->
                    val isSeries = item.apiType.equals("series", ignoreCase = true) || item.apiType.equals("tv", ignoreCase = true)
                    if (isSeries) item.id in watchedSeriesIds else item.id in watchedMovieIds
                },
                onItemClick = { itemId, itemType, addonBaseUrl -> onNavigateToDetail(itemId, itemType, addonBaseUrl) },
                onSeeAll = { row -> onNavigateToCatalogSeeAll(row.catalogId, row.addonId, row.apiType) },
                onItemLongPress = { item, addonBaseUrl -> viewModel.posterOptions.show(item, addonBaseUrl) }
            )
        } else {
            item(span = { GridItemSpan(maxLineSpan) }) {
                val everything = "__all__"
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KaiTextField(
                        value = uiState.cloudSearchQuery,
                        onValueChange = viewModel::onCloudSearchQueryChange,
                        hint = tr("Buscar en mis archivos", "Search my files"),
                        icon = Icons.Rounded.Search,
                        height = 38.dp,
                        modifier = Modifier.width(300.dp)
                    )
                    LibraryPills(
                        lists = emptyList(),
                        selectedList = null,
                        onSelectList = {},
                        modifier = Modifier.weight(1f),
                        filters = buildList {
                            if (uiState.availableCloudProviders.size > 1) add {
                                LibraryFilter(
                                    name = tr("Nube", "Cloud"),
                                    choices = listOf(LibraryChoice(everything, tr("Todas", "All"))) +
                                        uiState.availableCloudProviders.map { LibraryChoice(it.key, it.label, it.count) },
                                    selected = uiState.selectedCloudProviderId ?: everything,
                                    neutral = everything,
                                    onSelect = { viewModel.onSelectCloudProvider(it.takeIf { key -> key != everything }) }
                                )
                            }
                            if (uiState.availableCloudTypes.size > 1) add {
                                LibraryFilter(
                                    name = tr("Tipo", "Type"),
                                    choices = listOf(LibraryChoice(everything, tr("Todo", "All"))) + uiState.availableCloudTypes.map { option ->
                                        val type = CloudLibraryItemType.entries.firstOrNull { it.name == option.key }
                                        LibraryChoice(option.key, type?.inWords() ?: option.label, option.count)
                                    },
                                    selected = uiState.selectedCloudType?.name ?: everything,
                                    neutral = everything,
                                    onSelect = { key -> viewModel.onSelectCloudType(CloudLibraryItemType.entries.firstOrNull { it.name == key }) }
                                )
                            }
                            add {
                                KaiPill(
                                    text = if (uiState.cloudLibrary.isRefreshing) tr("Actualizando", "Updating") else tr("Actualizar", "Update"),
                                    icon = Icons.Rounded.Refresh,
                                    onClick = viewModel::refreshCloudLibrary,
                                    enabled = !uiState.cloudLibrary.isRefreshing
                                )
                            }
                        }
                    )
                }
            }

            if (uiState.visibleCloudItems.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    when {
                        uiState.cloudLibrary.isRefreshing -> Box(
                            Modifier.fillMaxWidth().height(260.dp),
                            contentAlignment = androidx.compose.ui.Alignment.Center
                        ) { LoadingIndicator() }
                        !uiState.cloudLibrary.isEnabled -> LibraryNote(
                            tr("Tu nube está apagada", "Your cloud is off"),
                            tr("Enciéndela en Ajustes, Complementos y servicios, para ver aquí todo lo que guardas.", "Turn it on in Settings, Add-ons and services, to see everything you keep here.")
                        )
                        !uiState.cloudLibrary.hasConnectedProvider -> LibraryNote(
                            tr("Conecta tu TorBox", "Connect your TorBox"),
                            tr("Entra a Ajustes, Complementos y servicios, y pon la clave de tu cuenta. Aquí saldrán tus descargas.", "Go to Settings, Add-ons and services, and enter the key of your account. Your downloads will show here.")
                        )
                        uiState.cloudSearchQuery.isNotBlank() -> LibraryNote(tr("No encontré ese archivo", "That file was not found"), tr("Prueba con menos letras o con otra parte del nombre.", "Try fewer letters or another part of the name."))
                        else -> LibraryNote(tr("Tu nube está vacía", "Your cloud is empty"), tr("Lo que descargues en TorBox aparecerá aquí, listo para ver.", "What you download on TorBox shows here, ready to watch."))
                    }
                }
            }

            items(
                items = uiState.visibleCloudItems,
                key = { it.stableKey },
                span = { GridItemSpan(maxLineSpan) }
            ) { item ->
                val onClick = remember(item) {
                    {
                        val playableFiles = item.playableFiles
                        when (playableFiles.size) {
                            0 -> viewModel.onCloudItemHasNoPlayableFiles()
                            1 -> viewModel.resolveCloudPlayback(item, playableFiles.first(), routeCloudPlayback)
                            else -> activeCloudItem = item
                        }
                    }
                }
                CloudRow(
                    item = item,
                    opening = uiState.resolvingCloudFileKey?.startsWith(item.stableKey) == true,
                    onClick = onClick
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) { Spacer(modifier = Modifier.height(NuvioTheme.spacing.sm)) }
    }

    if (uiState.showManageDialog && uiState.listManagement != null) {
        ManageListsDialog(
            capabilities = requireNotNull(uiState.listManagement),
            tabs = uiState.listTabs,
            selectedKey = uiState.manageSelectedListKey,
            errorMessage = uiState.errorMessage,
            pending = uiState.pendingOperation,
            onSelect = viewModel::onSelectManageList,
            onCreate = viewModel::onStartCreateList,
            onEdit = viewModel::onStartEditList,
            onMoveUp = viewModel::onMoveSelectedListUp,
            onMoveDown = viewModel::onMoveSelectedListDown,
            onDelete = { showDeleteConfirm = true },
            onDismiss = viewModel::onCloseManageLists
        )
    }

    if (showDeleteConfirm && uiState.showManageDialog) {
        ConfirmDeleteDialog(
            pending = uiState.pendingOperation,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.onDeleteSelectedList()
            },
            onCancel = { showDeleteConfirm = false }
        )
    }

    val listEditor = uiState.listEditorState
    if (listEditor != null && uiState.showManageDialog && uiState.listManagement != null) {
        ListEditorDialog(
            capabilities = requireNotNull(uiState.listManagement),
            state = listEditor,
            pending = uiState.pendingOperation,
            onNameChanged = viewModel::onUpdateEditorName,
            onDescriptionChanged = viewModel::onUpdateEditorDescription,
            onPrivacyChanged = viewModel::onUpdateEditorPrivacy,
            onSave = viewModel::onSubmitEditor,
            onCancel = viewModel::onCancelEditor
        )
    }

    activeCloudItem?.let { item ->
        CloudFilesDialog(
            item = item,
            openingKey = uiState.resolvingCloudFileKey,
            onPlay = { file ->
                viewModel.resolveCloudPlayback(item, file) { info ->
                    activeCloudItem = null
                    routeCloudPlayback(info)
                }
            },
            onDismiss = { activeCloudItem = null }
        )
    }

    if (showCloudPlayerChoice && pendingCloudPlayback != null) {
        PlayerChoiceDialog(
            onInternalSelected = {
                showCloudPlayerChoice = false
                pendingCloudPlayback?.let(onCloudPlaybackResolved)
                pendingCloudPlayback = null
            },
            onExternalSelected = {
                showCloudPlayerChoice = false
                val info = pendingCloudPlayback
                pendingCloudPlayback = null
                if (info != null) {
                    scope.launch { viewModel.launchCloudPlaybackExternally(info, activityContext) }
                }
            },
            onDismiss = {
                showCloudPlayerChoice = false
                pendingCloudPlayback = null
            }
        )
    }

    val transientMessage = uiState.transientMessage
    if (!transientMessage.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.TopCenter
        ) {
            Text(
                text = transientMessage,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                color = kaiInk(),
                modifier = Modifier
                    .padding(top = 24.dp)
                    .kaiDialog(PillShape)
                    .padding(horizontal = 20.dp, vertical = 11.dp)
            )
        }
    }

    val posterOptionsState by viewModel.posterOptions.state.collectAsState()
    com.nuvio.tv.ui.components.posteroptions.PosterOptionsHost(
        state = posterOptionsState,
        controller = viewModel.posterOptions,
        onNavigateToDetail = { id, type, addonBaseUrl ->
            onNavigateToDetail(id, type, addonBaseUrl.takeIf { it.isNotBlank() })
        }
    )
}

@Composable
private fun ConfirmDeleteDialog(pending: Boolean, onConfirm: () -> Unit, onCancel: () -> Unit) {
    NuvioDialog(
        onDismiss = onCancel,
        title = tr("¿Borrar esta lista?", "Delete this list?"),
        subtitle = tr("Se borra también en tu cuenta. Las series y películas que tenía no se borran de tus otras listas.", "It is deleted from your account too. Its series and movies stay in your other lists."),
        width = 460.dp
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KaiPill(text = tr("No, conservarla", "No, keep it"), onClick = onCancel, height = 40.dp, fontSize = 14.sp)
            KaiPill(text = tr("Borrar lista", "Delete list"), icon = Icons.Rounded.Delete, onClick = onConfirm, enabled = !pending, height = 40.dp, fontSize = 14.sp)
        }
    }
}

private const val LIBRARY_POSTER_PART = 0.78f

private fun String.typeInWords(): String = when (lowercase()) {
    "movie" -> tr("Películas", "Movies")
    "series", "tv" -> "Series"
    "anime" -> "Anime"
    else -> replaceFirstChar(Char::uppercase)
}

private fun LibrarySortOption.inWords(): String = when (this) {
    LibrarySortOption.DEFAULT -> tr("Como en mi cuenta", "As in my account")
    LibrarySortOption.ADDED_DESC -> tr("Lo último primero", "Latest first")
    LibrarySortOption.ADDED_ASC -> tr("Lo más antiguo primero", "Oldest first")
    LibrarySortOption.RELEASED_DESC -> tr("Estrenos recientes", "Newest releases")
    LibrarySortOption.RELEASED_ASC -> tr("Estrenos antiguos", "Oldest releases")
    LibrarySortOption.TITLE_ASC -> tr("De la A a la Z", "A to Z")
    LibrarySortOption.TITLE_DESC -> tr("De la Z a la A", "Z to A")
}
