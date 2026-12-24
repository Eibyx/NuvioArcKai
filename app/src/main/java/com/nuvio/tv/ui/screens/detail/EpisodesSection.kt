package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.core.util.tr
import com.nuvio.tv.core.util.formatRuntimeMinutes
import com.nuvio.tv.ui.util.RtlKeyUtils
import com.nuvio.tv.ui.util.isRtlLayout
import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.ExperimentalFoundationApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.background
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.tv.core.util.parseEpisodeReleaseLocalDate
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.allowRgb565
import coil3.request.crossfade
import coil3.request.transformations
import com.nuvio.tv.R
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.zIndex
import com.nuvio.tv.ui.kai.KaiMargin
import com.nuvio.tv.ui.kai.KaiOption
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiSectionTitle
import com.nuvio.tv.ui.kai.PillShape
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.onPicture
import com.nuvio.tv.ui.kai.kaiNameStyle
import com.nuvio.tv.ui.kai.kaiNoteStyle
import com.nuvio.tv.ui.kai.kaiUnderPicture
import com.nuvio.tv.ui.kai.rememberKaiRowSpec
import com.nuvio.tv.core.tracking.TrackingMediaReference
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.domain.model.EpisodeOptionsOverlayStyle
import com.nuvio.tv.ui.components.FocusMarqueeText
import com.nuvio.tv.ui.components.MonochromePosterPlaceholder
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.components.RewatchMarker
import com.nuvio.tv.ui.components.WatchedMarker
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.domain.model.CardDepthSurface
import com.nuvio.tv.ui.components.LocalCardDepthStyle
import com.nuvio.tv.ui.components.nuvioCardDepth
import android.text.format.DateFormat
import java.util.Locale
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.localizeEpisodeTitle
import com.nuvio.tv.ui.util.SmoothDownscaleTransformation

private const val EPISODE_CARD_CONTENT_TYPE = "episode_card"
private const val EPISODE_SCROLL_REPEAT_THROTTLE_MS = 80L
private const val EPISODE_RESTORE_FALLBACK_MS = 250L
private const val EPISODE_RESTORE_FOCUS_ATTEMPTS = 24
private const val EPISODE_OVERLAY_PREFETCH_DELAY_MS = 120L
private const val SEASON_POSTER_ASPECT = 2f / 3f
private const val EPISODE_CARD_GROWTH = 1.05f
private val SEASON_TAB_POSTER_HEIGHT = 126.dp
private val SEASON_TAB_POSTER_CORNER_RADIUS = 12.dp

@Immutable
data class SeasonPosterTabsStyle(
    val posters: Map<Int, String?>
)

/** Display order of the season tabs: regular seasons ascending, specials (season 0) last. */
internal fun seasonTabOrder(seasons: List<Int>): List<Int> {
    val regularSeasons = seasons.filter { it > 0 }.sorted()
    val specials = seasons.filter { it == 0 }
    return regularSeasons + specials
}

internal fun resolveSeasonPosters(meta: Meta, seasons: List<Int>): Map<Int, String>? {
    val posters = seasons.mapNotNull { season ->
        val poster = meta.videos.firstNotNullOfOrNull { video ->
            video.seasonPoster?.takeIf { video.season == season && it.isNotBlank() }
        } ?: meta.seasonPosters[season]?.takeIf { it.isNotBlank() }
        poster?.let { season to it }
    }.toMap()
    return posters.takeIf { it.isNotEmpty() }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun SeasonTabs(
    seasons: List<Int>,
    selectedSeason: Int,
    onSeasonSelected: (Int) -> Unit,
    onSeasonLongPress: (Int) -> Unit = {},
    selectedTabFocusRequester: FocusRequester,
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    isFocusEnabled: Boolean = true,
    posterStyle: SeasonPosterTabsStyle? = null
) {
    // Move season 0 (specials) to the end
    val sortedSeasons = remember(seasons) { seasonTabOrder(seasons) }

    val isRtl = isRtlLayout()
    val initialSeasonIndex = remember(sortedSeasons, selectedSeason) {
        sortedSeasons.indexOf(selectedSeason).coerceAtLeast(0)
    }
    val lazyListState = rememberLazyListState(initialFirstVisibleItemIndex = initialSeasonIndex)

    var lastAppliedSeason by remember { mutableStateOf(selectedSeason) }
    var lastFocusedSeason by remember { mutableStateOf(selectedSeason) }
    val seasonFocusRequesters = remember { mutableMapOf<Int, FocusRequester>() }
    if (lastAppliedSeason != selectedSeason) {
        lastAppliedSeason = selectedSeason
        lastFocusedSeason = selectedSeason
    }

    var pendingSeason by remember { mutableStateOf<Int?>(null) }
    var seasonRowHasFocus by remember { mutableStateOf(false) }
    var lastHorizontalKeyRepeatTime by remember { mutableStateOf(0L) }
    val currentOnSeasonSelected by rememberUpdatedState(onSeasonSelected)
    val currentOnSeasonLongPress by rememberUpdatedState(onSeasonLongPress)
    val onTabClick: (Int) -> Unit = remember { { season -> currentOnSeasonSelected(season) } }
    val onTabLongPress: (Int) -> Unit = remember { { season -> currentOnSeasonLongPress(season) } }
    val onTabFocused: (Int, Boolean) -> Unit = remember {
        { season, isSelected ->
            lastFocusedSeason = season
            if (!isSelected) {
                pendingSeason = season
            }
        }
    }
    LaunchedEffect(pendingSeason) {
        val target = pendingSeason ?: return@LaunchedEffect
        delay(150)
        if (pendingSeason != target) return@LaunchedEffect
        onSeasonSelected(target)
        if (pendingSeason == target) pendingSeason = null
    }

    LaunchedEffect(sortedSeasons, selectedSeason) {
        val selectedIndex = sortedSeasons.indexOf(selectedSeason)
        if (seasonRowHasFocus || selectedIndex < 0) return@LaunchedEffect
        lazyListState.requestScrollToItem(selectedIndex)
    }

    val restorerRequester = remember(lastFocusedSeason, selectedSeason, selectedTabFocusRequester) {
        when {
            lastFocusedSeason == selectedSeason -> selectedTabFocusRequester
            else -> seasonFocusRequesters.getOrPut(lastFocusedSeason) { FocusRequester() }
        }
    }

    val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
    val rowStartPaddingPx = with(LocalDensity.current) { (if (posterStyle != null) KaiMargin else 16.dp).toPx() }
    val seasonBringIntoViewSpec = remember(defaultBringIntoViewSpec, rowStartPaddingPx, isRtl) {
        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        object : BringIntoViewSpec {
            override val scrollAnimationSpec: AnimationSpec<Float> = defaultBringIntoViewSpec.scrollAnimationSpec

            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
                if (isRtl) {
                    (offset + size) - (containerSize - rowStartPaddingPx)
                } else {
                    offset - rowStartPaddingPx
                }
        }
    }

    val chips: @Composable (Modifier, PaddingValues) -> Unit = { rowModifier, padding ->
    CompositionLocalProvider(LocalBringIntoViewSpec provides seasonBringIntoViewSpec) {
        LazyRow(
            modifier = rowModifier
                .onFocusChanged { seasonRowHasFocus = it.hasFocus }
                .onPreviewKeyEvent { event ->
                    val native = event.nativeKeyEvent
                    val isHorizontalKey = native.keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT ||
                        native.keyCode == AndroidKeyEvent.KEYCODE_DPAD_RIGHT
                    if (
                        isHorizontalKey &&
                        native.action == AndroidKeyEvent.ACTION_DOWN &&
                        native.repeatCount > 0
                    ) {
                        val now = System.currentTimeMillis()
                        if (now - lastHorizontalKeyRepeatTime < EPISODE_SCROLL_REPEAT_THROTTLE_MS) {
                            return@onPreviewKeyEvent true
                        }
                        lastHorizontalKeyRepeatTime = now
                    }
                    false
                }
                .focusRestorer {
                    if (pendingSeason != null) {
                        FocusRequester.Cancel
                    } else {
                        restorerRequester
                    }
                }
                .focusGroup(),
            state = lazyListState,
            contentPadding = padding,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (posterStyle != null) 16.dp else 9.dp)
        ) {
            items(sortedSeasons, key = { it }) { season ->
                val isSelected = season == selectedSeason
                val seasonFocusRequester = if (isSelected) {
                    selectedTabFocusRequester
                } else {
                    remember(season) { seasonFocusRequesters.getOrPut(season) { FocusRequester() } }
                }
                SeasonTab(
                    season = season,
                    isSelected = isSelected,
                    isLeftEdge = if (isRtl) season == sortedSeasons.last() else season == sortedSeasons.first(),
                    isRightEdge = if (isRtl) season == sortedSeasons.first() else season == sortedSeasons.last(),
                    isFocusEnabled = isFocusEnabled,
                    rowHasFocus = isSelected && seasonRowHasFocus,
                    isPosterMode = posterStyle != null,
                    posterUrl = posterStyle?.posters?.get(season),
                    focusRequester = seasonFocusRequester,
                    upFocusRequester = upFocusRequester,
                    downFocusRequester = downFocusRequester,
                    onClick = onTabClick,
                    onLongPress = onTabLongPress,
                    onFocused = onTabFocused
                )
            }
        }
    }
    }
    val heading: @Composable () -> Unit = {
        KaiSectionTitle(tr("Episodios", "Episodes"))
    }
    if (posterStyle != null) {
        Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Box(Modifier.padding(start = KaiMargin, bottom = 10.dp)) { heading() }
            chips(Modifier.fillMaxWidth(), PaddingValues(horizontal = KaiMargin, vertical = 6.dp))
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = KaiMargin),
            verticalAlignment = Alignment.CenterVertically
        ) {
            heading()
            chips(Modifier.weight(1f), PaddingValues(start = 16.dp, end = KaiMargin, top = 6.dp, bottom = 6.dp))
        }
    }
}

@Composable
private fun SeasonTab(
    season: Int,
    isSelected: Boolean,
    isLeftEdge: Boolean,
    isRightEdge: Boolean,
    isFocusEnabled: Boolean,
    rowHasFocus: Boolean,
    isPosterMode: Boolean,
    posterUrl: String?,
    focusRequester: FocusRequester,
    upFocusRequester: FocusRequester?,
    downFocusRequester: FocusRequester?,
    onClick: (Int) -> Unit,
    onLongPress: (Int) -> Unit,
    onFocused: (Int, Boolean) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val label = if (season == 0) tr("Especiales", "Specials") else tr("Temporada $season", "Season $season")
    val focusModifier = Modifier
        .focusRequester(focusRequester)
        .focusProperties {
            canFocus = isFocusEnabled
            if (isRightEdge) right = FocusRequester.Cancel
            if (isLeftEdge) left = FocusRequester.Cancel
            if (isSelected && downFocusRequester != null) down = downFocusRequester
            if (upFocusRequester != null) up = upFocusRequester
        }
        .semantics {
            role = Role.Tab
            selected = isSelected
        }
    val onFocus: (Boolean) -> Unit = { focused ->
        isFocused = focused
        if (focused) onFocused(season, isSelected)
    }
    if (!isPosterMode) {
        KaiPill(
            text = label,
            selected = isSelected && (isFocused || !rowHasFocus),
            onClick = { onClick(season) },
            onLongClick = { onLongPress(season) },
            onFocus = onFocus,
            modifier = focusModifier
        )
        return
    }
    val shape = remember { RoundedCornerShape(SEASON_TAB_POSTER_CORNER_RADIUS) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        KaiPressable(
            onClick = { onClick(season) },
            onLongClick = { onLongPress(season) },
            onFocus = onFocus,
            shape = shape,
            focusedScale = 1.04f,
            modifier = focusModifier
        ) {
            SeasonPosterImage(posterUrl = posterUrl, shape = shape)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.Medium
            ).onPicture(),
            color = kaiInk().copy(alpha = if (isFocused || isSelected) 1f else 0.7f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .kaiUnderPicture(isFocused, SEASON_TAB_POSTER_HEIGHT, 1.06f)
                .width(SEASON_TAB_POSTER_HEIGHT * SEASON_POSTER_ASPECT)
                .padding(top = 9.dp)
        )
    }
}

@Composable
private fun SeasonPosterImage(posterUrl: String?, shape: Shape) {
    val context = LocalContext.current
    val cardDepthStyle = LocalCardDepthStyle.current
    val density = LocalDensity.current
    val height = SEASON_TAB_POSTER_HEIGHT
    val width = height * SEASON_POSTER_ASPECT
    val imageRequest = remember(posterUrl, density) {
        posterUrl?.let { url ->
            val widthPx = with(density) { width.roundToPx() }.coerceAtLeast(1)
            val heightPx = with(density) { height.roundToPx() }.coerceAtLeast(1)
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(true)
                .size(width = widthPx * 2, height = heightPx * 2)
                .allowRgb565(false)
                .transformations(SmoothDownscaleTransformation(widthPx, heightPx))
                .build()
        }
    }
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(shape)
            .background(NuvioTheme.colors.BackgroundCard)
            .nuvioCardDepth(
                shape = shape,
                surface = CardDepthSurface.POSTERS,
                style = cardDepthStyle
            )
    ) {
        if (imageRequest == null) {
            MonochromePosterPlaceholder(modifier = Modifier.fillMaxSize())
        } else {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun EpisodesRow(
    episodes: List<Video>,
    episodeProgressMap: Map<Pair<Int, Int>, com.nuvio.tv.domain.model.WatchProgress> = emptyMap(),
    episodeRatings: Map<Pair<Int, Int>, Double> = emptyMap(),
    watchedEpisodes: Set<Pair<Int, Int>> = emptySet(),
    rewatchedEpisodes: Set<Pair<Int, Int>> = emptySet(),
    episodeWatchedPendingKeys: Set<String> = emptySet(),
    blurUnwatchedEpisodes: Boolean = false,
    episodeOptionsOverlayStyle: EpisodeOptionsOverlayStyle = EpisodeOptionsOverlayStyle.ARTWORK,
    posterCardCornerRadiusDp: Int = 12,
    onEpisodeClick: (Video) -> Unit,
    canPlayEpisode: (Video) -> Boolean = { true },
    onEpisodeManualPlayClick: (Video) -> Unit = onEpisodeClick,
    onEpisodeStartFromBeginningClick: (Video) -> Unit = onEpisodeClick,
    onToggleEpisodeWatched: (Video) -> Unit,
    onMarkEpisodeRewatched: (Video) -> Unit = {},
    onUnmarkEpisodeRewatched: (Video) -> Unit = {},
    showManualPlayOption: Boolean = false,
    onMarkSeasonWatched: (Int) -> Unit = {},
    onMarkSeasonUnwatched: (Int) -> Unit = {},
    isSeasonFullyWatched: Boolean = false,
    selectedSeason: Int = 1,
    onOpenEpisodeComments: (Video) -> Unit = {},
    showOpenEpisodeComments: Boolean = false,
    onMarkPreviousEpisodesWatched: (Video) -> Unit = {},
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    episodeFocusRequesters: MutableMap<String, FocusRequester> = mutableMapOf(),
    restoreEpisodeId: String? = null,
    restoreFocusToken: Int = 0,
    onRestoreFocusHandled: () -> Unit = {},
    onEpisodeFocused: (episodeId: String) -> Unit = {},
    scrollToEpisodeId: String? = null,
    onScrollToEpisodeHandled: () -> Unit = {},
    anchorEpisodeId: String? = null,
    windowResetKey: String? = null,
    ratingMedia: (Video) -> TrackingMediaReference? = { null },
    /**
     * Called when the user moves past the row's start (direction = -1) or end (direction = 1).
     * Return true if a season switch was triggered.
     */
    onSeasonEdgeReached: (direction: Int) -> Boolean = { false },
    /**
     * False while this row is animating out after a season change. Its cards stay focusable so the
     * focused card keeps focus until the new row takes it, but it no longer triggers season switches.
     */
    isInteractive: Boolean = true
) {
    val dedupedEpisodes = remember(episodes) { episodes.distinctBy { it.id } }
    var focusedEpisodeId by remember { mutableStateOf<String?>(null) }
    var optionsEpisode by remember { mutableStateOf<Video?>(null) }
    val isOverlayOpen = optionsEpisode != null
    val cardMetrics = rememberEpisodeCardMetrics(posterCardCornerRadiusDp)
    val density = LocalDensity.current
    val rowPrefetchStrategy = remember { LazyListPrefetchStrategy(nestedPrefetchItemCount = 2) }
    val initialEpisodeIndex = remember(dedupedEpisodes, restoreEpisodeId, scrollToEpisodeId, anchorEpisodeId) {
        val initialEpisodeId = restoreEpisodeId ?: scrollToEpisodeId ?: anchorEpisodeId
        val targetIndex = dedupedEpisodes.indexOfFirst { it.id == initialEpisodeId }
        if (restoreEpisodeId != null) {
            (targetIndex - 1).coerceAtLeast(0)
        } else {
            targetIndex.coerceAtLeast(0)
        }
    }
    val lazyListState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialEpisodeIndex,
        prefetchStrategy = rowPrefetchStrategy
    )
    val episodeWindowIds = remember(dedupedEpisodes) { dedupedEpisodes.map { it.id } }
    lazyListState.keepDetailRowWindow(
        itemIds = episodeWindowIds,
        lazyKeyAt = { index -> dedupedEpisodes.getOrNull(index)?.id },
        resetKey = windowResetKey
    )
    var lastHorizontalKeyRepeatTime by remember { mutableStateOf(0L) }
    val episodeIds = remember(dedupedEpisodes) { dedupedEpisodes.mapTo(mutableSetOf()) { it.id } }
    LaunchedEffect(episodeIds, episodeFocusRequesters) {
        episodeFocusRequesters.keys.retainAll(episodeIds)
    }

    LaunchedEffect(restoreFocusToken, restoreEpisodeId, dedupedEpisodes) {
        if (restoreFocusToken <= 0 || restoreEpisodeId.isNullOrBlank()) return@LaunchedEffect
        if (dedupedEpisodes.none { it.id == restoreEpisodeId }) {
            if (dedupedEpisodes.isEmpty()) return@LaunchedEffect
            delay(EPISODE_RESTORE_FALLBACK_MS)
            if (dedupedEpisodes.none { it.id == restoreEpisodeId }) {
                onRestoreFocusHandled()
            }
            return@LaunchedEffect
        }
        val index = dedupedEpisodes.indexOfFirst { it.id == restoreEpisodeId }
        if (index >= 0) {
            val offsetPx = with(density) { (cardMetrics.cardWidth * 2f / 3f - cardMetrics.itemSpacing).roundToPx() }
            lazyListState.scrollToItem(index, scrollOffset = -offsetPx)
        }
        repeat(EPISODE_RESTORE_FOCUS_ATTEMPTS) {
            val requester = episodeFocusRequesters[restoreEpisodeId]
            if (requester != null && requester.requestFocusAfterFrames(frames = 1)) {
                delay(EPISODE_RESTORE_FALLBACK_MS)
                onRestoreFocusHandled()
                return@LaunchedEffect
            }
            withFrameNanos { }
        }
    }

    LaunchedEffect(scrollToEpisodeId, dedupedEpisodes) {
        if (scrollToEpisodeId.isNullOrBlank()) return@LaunchedEffect
        val index = dedupedEpisodes.indexOfFirst { it.id == scrollToEpisodeId }
        if (index < 0) return@LaunchedEffect
        val offsetPx = with(density) { (cardMetrics.cardWidth * 2f / 3f - cardMetrics.itemSpacing).roundToPx() }
        lazyListState.scrollToItem(index, scrollOffset = -offsetPx)
        onScrollToEpisodeHandled()
    }

    var anchorPlaced by remember { mutableStateOf(false) }
    LaunchedEffect(dedupedEpisodes) {
        if (anchorPlaced) return@LaunchedEffect
        if (!restoreEpisodeId.isNullOrBlank() || !scrollToEpisodeId.isNullOrBlank()) {
            anchorPlaced = true
            return@LaunchedEffect
        }
        val anchor = anchorEpisodeId ?: run {
            anchorPlaced = true
            return@LaunchedEffect
        }
        val index = dedupedEpisodes.indexOfFirst { it.id == anchor }
        if (index < 0) return@LaunchedEffect
        snapshotFlow { lazyListState.layoutInfo.visibleItemsInfo.map { it.index } }
            .first { it.isNotEmpty() }
        if (index !in lazyListState.layoutInfo.visibleItemsInfo.map { it.index }) {
            lazyListState.scrollToItem(index)
        }
        anchorPlaced = true
    }

    val endKey = RtlKeyUtils.endDpadKey(isRtlLayout())
    CompositionLocalProvider(LocalBringIntoViewSpec provides rememberKaiRowSpec()) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                val isHorizontalKey = native.keyCode == AndroidKeyEvent.KEYCODE_DPAD_LEFT ||
                    native.keyCode == AndroidKeyEvent.KEYCODE_DPAD_RIGHT
                if (
                    isHorizontalKey &&
                    native.action == AndroidKeyEvent.ACTION_DOWN &&
                    native.repeatCount == 0
                ) {
                    val towardEnd = native.keyCode == endKey
                    val edgeEpisodeId = if (towardEnd) {
                        dedupedEpisodes.lastOrNull()?.id
                    } else {
                        dedupedEpisodes.firstOrNull()?.id
                    }
                    if (isInteractive && edgeEpisodeId != null && focusedEpisodeId == edgeEpisodeId) {
                        val direction = if (towardEnd) 1 else -1
                        if (onSeasonEdgeReached(direction)) return@onPreviewKeyEvent true
                    }
                }
                if (
                    isHorizontalKey &&
                    native.action == AndroidKeyEvent.ACTION_DOWN &&
                    native.repeatCount > 0
                ) {
                    val now = System.currentTimeMillis()
                    if (now - lastHorizontalKeyRepeatTime < EPISODE_SCROLL_REPEAT_THROTTLE_MS) {
                        return@onPreviewKeyEvent true
                    }
                    lastHorizontalKeyRepeatTime = now
                }
                false
            },
        state = lazyListState,
        contentPadding = PaddingValues(
            horizontal = cardMetrics.rowHorizontalPadding,
            vertical = cardMetrics.rowVerticalPadding
        ),
        horizontalArrangement = Arrangement.spacedBy(cardMetrics.itemSpacing)
    ) {
        items(
            items = dedupedEpisodes,
            key = { it.id },
            contentType = { EPISODE_CARD_CONTENT_TYPE }
        ) { episode ->
            val seasonEp = remember(episode.season, episode.episode) { episode.season?.let { s -> episode.episode?.let { e -> s to e } } }
            val progress = remember(seasonEp, episodeProgressMap) { seasonEp?.let { episodeProgressMap[it] } }
            val imdbRating = remember(seasonEp, episodeRatings) { seasonEp?.let { episodeRatings[it] } }
            val isMarkedWatched = remember(seasonEp, watchedEpisodes) { seasonEp?.let { watchedEpisodes.contains(it) } ?: false }
            val isMarkedRewatched = remember(seasonEp, rewatchedEpisodes) { seasonEp?.let { rewatchedEpisodes.contains(it) } ?: false }
            val episodeFocusRequester = remember(episode.id) { episodeFocusRequesters.getOrPut(episode.id) { FocusRequester() } }
            val episodeOnClick = remember(episode, onEpisodeClick) { { onEpisodeClick(episode) } }
            val episodeOnLongPress = remember(episode.id) { { optionsEpisode = episode } }
            val episodeOnFocused = remember(episode.id) {
                {
                    focusedEpisodeId = episode.id
                    onEpisodeFocused(episode.id)
                }
            }
            val isRestoreTarget = episode.id == restoreEpisodeId
            val episodeOnFocusRestored = remember(isRestoreTarget, onRestoreFocusHandled) {
                if (isRestoreTarget) onRestoreFocusHandled else null
            }
            EpisodeCard(
                episode = episode,
                watchProgress = progress,
                imdbRating = imdbRating,
                isMarkedWatched = isMarkedWatched,
                isMarkedRewatched = isMarkedRewatched,
                blurUnwatched = blurUnwatchedEpisodes,
                suppressMarquee = isOverlayOpen,
                cardMetrics = cardMetrics,
                onClick = episodeOnClick,
                onLongPress = episodeOnLongPress,
                upFocusRequester = upFocusRequester,
                downFocusRequester = downFocusRequester,
                focusRequester = episodeFocusRequester,
                isFocusEnabled = restoreEpisodeId.isNullOrBlank() || isRestoreTarget,
                onFocused = episodeOnFocused,
                onFocusRestored = episodeOnFocusRestored
            )
        }
    }
    }

    optionsEpisode?.let { selectedEpisode ->
        val selectedWatched = selectedEpisode.season?.let { season ->
            selectedEpisode.episode?.let { episode ->
                episodeProgressMap[season to episode]?.isCompleted() == true
                    || watchedEpisodes.contains(season to episode)
            }
        } ?: false
        val isPending = episodeWatchedPendingKeys.contains(episodePendingKey(selectedEpisode))
        val isSelectedPlayEnabled = canPlayEpisode(selectedEpisode)
        val firstEpisodeInSeason = dedupedEpisodes.minByOrNull { it.episode ?: Int.MAX_VALUE }
        val hasPreviousEpisodes = selectedEpisode.episode != null &&
            firstEpisodeInSeason?.episode != null &&
            selectedEpisode.episode > firstEpisodeInSeason.episode

        EpisodeOptionsOverlay(
            episode = selectedEpisode,
            imdbRating = selectedEpisode.season?.let { season ->
                selectedEpisode.episode?.let { episode -> episodeRatings[season to episode] }
            },
            isWatched = selectedWatched,
            isRewatched = selectedEpisode.season?.let { season ->
                selectedEpisode.episode?.let { episode -> rewatchedEpisodes.contains(season to episode) }
            } ?: false,
            hasActiveRewatch = rewatchedEpisodes.isNotEmpty(),
            blurUnwatchedEpisodes = blurUnwatchedEpisodes,
            style = episodeOptionsOverlayStyle,
            isPending = isPending,
            isSeasonFullyWatched = isSeasonFullyWatched,
            hasPreviousEpisodes = hasPreviousEpisodes,
            hasProgress = selectedEpisode.season?.let { season ->
                selectedEpisode.episode?.let { episode ->
                    episodeProgressMap[season to episode]?.let { progress ->
                        !progress.isCompleted() && progress.position > 0
                    }
                }
            } ?: false,
            onDismiss = { optionsEpisode = null },
            onNavigateEpisode = { step ->
                adjacentEpisode(dedupedEpisodes, selectedEpisode, step)?.let { optionsEpisode = it }
            },
            isPlayEnabled = isSelectedPlayEnabled,
            onPlay = {
                onEpisodeClick(selectedEpisode)
                optionsEpisode = null
            },
            onStartFromBeginning = {
                onEpisodeStartFromBeginningClick(selectedEpisode)
                optionsEpisode = null
            },
            onOpenEpisodeComments = {
                onOpenEpisodeComments(selectedEpisode)
                optionsEpisode = null
            },
            showOpenEpisodeComments = showOpenEpisodeComments,
            onPlayManually = {
                onEpisodeManualPlayClick(selectedEpisode)
                optionsEpisode = null
            },
            showPlayManually = showManualPlayOption && isSelectedPlayEnabled,
            onToggleWatched = {
                onToggleEpisodeWatched(selectedEpisode)
                optionsEpisode = null
            },
            onMarkRewatched = {
                onMarkEpisodeRewatched(selectedEpisode)
                optionsEpisode = null
            },
            onUnmarkRewatched = {
                onUnmarkEpisodeRewatched(selectedEpisode)
                optionsEpisode = null
            },
            onMarkSeasonWatched = {
                onMarkSeasonWatched(selectedSeason)
                optionsEpisode = null
            },
            onMarkSeasonUnwatched = {
                onMarkSeasonUnwatched(selectedSeason)
                optionsEpisode = null
            },
            onMarkPreviousEpisodesWatched = {
                onMarkPreviousEpisodesWatched(selectedEpisode)
                optionsEpisode = null
            },
            ratingMedia = ratingMedia(selectedEpisode)
        )
    }
}

@Composable
private fun EpisodeCard(
    episode: Video,
    watchProgress: com.nuvio.tv.domain.model.WatchProgress? = null,
    imdbRating: Double? = null,
    isMarkedWatched: Boolean = false,
    isMarkedRewatched: Boolean = false,
    blurUnwatched: Boolean = false,
    suppressMarquee: Boolean = false,
    cardMetrics: EpisodeCardMetrics,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    focusRequester: FocusRequester,
    isFocusEnabled: Boolean = true,
    onFocused: (() -> Unit)? = null,
    onFocusRestored: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val ink = kaiInk()
    val isWatched = remember(watchProgress, isMarkedWatched) { watchProgress?.isCompleted() == true || isMarkedWatched }
    val shouldBlur = remember(blurUnwatched, isWatched) { blurUnwatched && !isWatched }
    val showProgress = remember(watchProgress) { watchProgress?.isInProgress() == true }
    val isUnavailable = episode.available == false
    // What is not out yet says when it comes; the rest says how long it is.
    val length = remember(episode.runtime, episode.released, isUnavailable) {
        val date = episode.released?.let(::formatEpisodeCardDate)?.takeIf { it.isNotBlank() }
        val runtime = episode.runtime?.takeIf { it > 0 }?.let(::formatEpisodeRuntime)
        if (isUnavailable) date ?: tr("Aún no sale", "Not out yet") else runtime ?: date.orEmpty()
    }
    val ratingLabel = remember(imdbRating) {
        imdbRating?.takeIf { it > 0.0 }?.let { String.format(Locale.getDefault(), "%.1f", it) }
    }
    val description = remember(episode.overview) { episode.overview?.trim().orEmpty() }
    val title = remember(episode.title, episode.episode) {
        val name = episode.title.localizeEpisodeTitle(context)
        episode.episode?.takeIf { name.any(Char::isLetter) && !name.endsWith(" $it") }
            ?.let { "$it. $name" }
            ?: name
    }
    var isFocused by remember { mutableStateOf(false) }
    val shape = remember(cardMetrics.cornerRadius) { RoundedCornerShape(cardMetrics.cornerRadius) }

    val thumbnailWidthPx = with(density) { cardMetrics.cardWidth.roundToPx() }
    val thumbnailHeightPx = with(density) { cardMetrics.cardHeight.roundToPx() }
    val thumbnailRequest = remember(context, episode.thumbnail, thumbnailWidthPx, thumbnailHeightPx, shouldBlur) {
        ImageRequest.Builder(context)
            .data(episode.thumbnail)
            .crossfade(160)
            .size(width = thumbnailWidthPx, height = thumbnailHeightPx)
            .apply {
                if (shouldBlur) {
                    transformations(com.nuvio.tv.ui.util.BlurTransformation())
                }
            }
            .build()
    }
    val overlayBackdropWidthPx = with(density) { configuration.screenWidthDp.dp.roundToPx() }
    val overlayBackdropHeightPx = with(density) { configuration.screenHeightDp.dp.roundToPx() }
    val imageLoader = context.imageLoader
    val overlayPrefetchUrl = remember(episode.thumbnail, shouldBlur) {
        if (shouldBlur) {
            episode.thumbnail?.takeIf { it.isNotBlank() }
        } else {
            episodeOverlayBackdropUrl(episode.thumbnail)
        }
    }
    LaunchedEffect(
        isFocused,
        overlayPrefetchUrl,
        overlayBackdropWidthPx,
        overlayBackdropHeightPx,
        shouldBlur
    ) {
        if (!isFocused) return@LaunchedEffect
        val url = overlayPrefetchUrl ?: return@LaunchedEffect
        if (overlayBackdropWidthPx <= 0 || overlayBackdropHeightPx <= 0) return@LaunchedEffect
        delay(EPISODE_OVERLAY_PREFETCH_DELAY_MS)
        val (decodeWidthPx, decodeHeightPx) = episodeOverlayBackdropDecodeSize(
            overlayBackdropWidthPx,
            overlayBackdropHeightPx,
            shouldBlur
        )
        val cacheKey = episodeOverlayBackdropMemoryCacheKey(
            url,
            decodeWidthPx,
            decodeHeightPx,
            shouldBlur
        )
        if (imageLoader.memoryCache?.get(MemoryCache.Key(cacheKey)) != null) return@LaunchedEffect
        imageLoader.enqueue(
            episodeOverlayBackdropRequest(
                context,
                url,
                overlayBackdropWidthPx,
                overlayBackdropHeightPx,
                blur = shouldBlur
            )
        )
    }

    Column(
        modifier = Modifier
            .zIndex(if (isFocused) 1f else 0f)
            .width(cardMetrics.cardWidth)
    ) {
        KaiPressable(
            onClick = onClick,
            onLongClick = onLongPress,
            shape = shape,
            focusedScale = EPISODE_CARD_GROWTH,
            onFocus = { focused ->
                isFocused = focused
                if (focused) {
                    onFocused?.invoke()
                    onFocusRestored?.invoke()
                }
            },
            modifier = Modifier
                .focusRequester(focusRequester)
                .focusProperties {
                    canFocus = isFocusEnabled
                    if (upFocusRequester != null) up = upFocusRequester
                    if (downFocusRequester != null) down = downFocusRequester
                }
        ) {
            Box(
                modifier = Modifier
                    .size(cardMetrics.cardWidth, cardMetrics.cardHeight)
                    .clip(shape)
                    .background(ink.copy(alpha = 0.10f))
            ) {
                if (episode.thumbnail.isNullOrBlank()) {
                    MonochromePosterPlaceholder(modifier = Modifier.fillMaxSize())
                } else {
                    AsyncImage(
                        model = thumbnailRequest,
                        // The name of the episode is read from the text under the picture.
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = if (isUnavailable) 0.45f else 1f },
                        contentScale = ContentScale.Crop
                    )
                }
                if (ratingLabel != null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(7.dp)
                            .background(Color.Black.copy(alpha = 0.55f), PillShape)
                            .padding(horizontal = 7.dp, vertical = 2.5.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = ratingLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
                if (isWatched) {
                    Row(
                        modifier = Modifier.align(Alignment.TopEnd).padding(7.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // The check marks any watched episode. The R beside it only appears when the
                        // running rewatch has covered this exact episode.
                        if (isMarkedRewatched) RewatchMarker(size = 19.dp, iconSize = 16.dp)
                        WatchedMarker(size = 19.dp, iconSize = 13.dp)
                    }
                }
                if (showProgress) {
                    val part = watchProgress?.progressPercentage ?: 0f
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 9.dp, vertical = 8.dp)
                            .fillMaxWidth()
                            .height(3.5.dp)
                            .drawBehind {
                                val corner = CornerRadius(size.height / 2f)
                                drawRoundRect(Color.White.copy(alpha = 0.38f), cornerRadius = corner)
                                drawRoundRect(
                                    Color.White,
                                    size = androidx.compose.ui.geometry.Size(
                                        (size.width * part.coerceIn(0f, 1f)).coerceAtLeast(size.height),
                                        size.height
                                    ),
                                    cornerRadius = corner
                                )
                            }
                    )
                }
            }
        }
        Column(Modifier.kaiUnderPicture(isFocused, cardMetrics.cardHeight, EPISODE_CARD_GROWTH)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 9.dp, start = 2.dp, end = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FocusMarqueeText(
                    text = title,
                    focused = isFocused && !suppressMarquee,
                    style = kaiNameStyle().onPicture(),
                    color = ink,
                    modifier = Modifier.weight(1f)
                )
                if (length.isNotEmpty()) {
                    Text(text = length, style = kaiNoteStyle().onPicture(), color = ink.copy(alpha = 0.78f), maxLines = 1)
                }
            }
            if (description.isNotBlank()) {
                Text(
                    text = description,
                    style = kaiNoteStyle().copy(textDirection = description.contentTextDirection()).onPicture(),
                    color = ink.copy(alpha = 0.80f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp, start = 2.dp, end = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SeasonOptionsDialog(
    season: Int,
    isFullyWatched: Boolean,
    hasPreviousSeasons: Boolean = false,
    onDismiss: () -> Unit,
    onMarkSeasonWatched: () -> Unit,
    onMarkSeasonUnwatched: () -> Unit,
    onMarkPreviousSeasonsWatched: () -> Unit = {}
) {
    val primaryFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        primaryFocusRequester.requestFocus()
    }

    NuvioDialog(
        onDismiss = onDismiss,
        title = if (season == 0) tr("Especiales", "Specials") else tr("Temporada $season", "Season $season"),
        width = 520.dp
    ) {
        KaiOption(
            name = if (isFullyWatched) tr("Quitar la marca de vista", "Unmark as watched") else tr("Marcar la temporada como vista", "Mark the season as watched"),
            explanation = if (isFullyWatched) {
                tr("Todos sus episodios vuelven a quedar por ver.", "All its episodes go back to unwatched.")
            } else {
                tr("Pone el visto en todos sus episodios de una vez.", "Marks all its episodes as watched at once.")
            },
            icon = if (isFullyWatched) Icons.Rounded.RemoveDone else Icons.Rounded.DoneAll,
            onClick = if (isFullyWatched) onMarkSeasonUnwatched else onMarkSeasonWatched,
            modifier = Modifier.fillMaxWidth().focusRequester(primaryFocusRequester)
        )
        if (hasPreviousSeasons && season > 0) {
            KaiOption(
                name = tr("Marcar como vistas las anteriores", "Mark the earlier ones as watched"),
                explanation = tr("Pone el visto en todas las temporadas que van antes de esta.", "Marks every season before this one as watched."),
                icon = Icons.Rounded.History,
                onClick = onMarkPreviousSeasonsWatched,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private data class EpisodeCardMetrics(
    val rowHorizontalPadding: Dp,
    val rowVerticalPadding: Dp,
    val itemSpacing: Dp,
    val cardWidth: Dp,
    val cardHeight: Dp,
    val cornerRadius: Dp
)

@Composable
private fun rememberEpisodeCardMetrics(posterCardCornerRadiusDp: Int = 12): EpisodeCardMetrics =
    remember(posterCardCornerRadiusDp) {
        EpisodeCardMetrics(
            rowHorizontalPadding = KaiMargin,
            rowVerticalPadding = 12.dp,
            itemSpacing = 17.dp,
            cardWidth = 176.dp,
            cardHeight = 99.dp,
            cornerRadius = posterCardCornerRadiusDp.coerceIn(0, 22).dp
        )
    }

private fun formatEpisodeRuntime(runtimeMinutes: Int): String {
    return formatRuntimeMinutes(runtimeMinutes).orEmpty()
}

private fun formatEpisodeCardDate(isoDate: String): String {
    val locale = Locale.getDefault()
    // Short, or it takes the place of the name of the episode.
    val bestPattern = if (locale.language == "es") "d MMM y" else android.text.format.DateFormat.getBestDateTimePattern(locale, "dMMMy")
    val formatter = java.time.format.DateTimeFormatter.ofPattern(bestPattern, locale)
    val localDate = parseEpisodeReleaseLocalDate(isoDate) ?: return ""
    return formatter.format(localDate)
}

private fun isSelectKey(keyCode: Int): Boolean {
    return keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
        keyCode == AndroidKeyEvent.KEYCODE_ENTER ||
        keyCode == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER
}

private fun episodePendingKey(video: Video): String {
    return "${video.id}:${video.season ?: -1}:${video.episode ?: -1}"
}
