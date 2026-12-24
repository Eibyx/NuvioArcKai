package com.nuvio.tv.ui.screens.detail

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewResponder
import androidx.compose.foundation.relocation.bringIntoViewResponder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.tv.core.artwork.withChosenArtwork
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.ui.kai.KaiCoverCard
import com.nuvio.tv.ui.kai.KaiMargin
import com.nuvio.tv.ui.kai.KaiSection
import com.nuvio.tv.ui.kai.rememberKaiRowSpec

private val POSTER_WIDTH = 97.dp
private val POSTER_HEIGHT = 145.dp

/** A row of covers of the detail page: similar titles, or the films of the same saga. */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun DetailPosterRow(
    title: String,
    items: List<MetaPreview>,
    listState: LazyListState,
    onItemClick: (MetaPreview) -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
    cornerRadius: Dp = 14.dp,
    sectionFocusRequester: FocusRequester? = null,
    restoreItemId: String? = null,
    blockDefaultRestore: Boolean = false,
    lastFocusedItemId: String? = null,
    onLastFocusedItemIdChange: (String) -> Unit = {},
    onRestoreFocusHandled: () -> Unit = {},
    onItemLongPress: (MetaPreview) -> Unit = {},
    isItemWatched: (MetaPreview) -> Boolean = { false },
    windowResetKey: String? = null
) {
    if (items.isEmpty()) return

    val itemIds = remember(items) { items.map { it.id } }
    listState.keepDetailRowWindow(
        itemIds = itemIds,
        lazyKeyAt = { index ->
            items.getOrNull(index)?.let { previewRowLazyKey(index, it.id, it.name) }
        },
        resetKey = windowResetKey
    )

    val firstItemFocusRequester = remember { FocusRequester() }
    val restoreFocusRequester = remember { FocusRequester() }
    val itemFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val lastFocusedRequester = remember(lastFocusedItemId, items, restoreItemId) {
        when {
            lastFocusedItemId == null -> firstItemFocusRequester
            lastFocusedItemId == restoreItemId -> restoreFocusRequester
            lastFocusedItemId == items.firstOrNull()?.id -> firstItemFocusRequester
            else -> itemFocusRequesters.getOrPut(lastFocusedItemId) { FocusRequester() }
        }
    }
    LaunchedEffect(items) {
        val validIds = items.mapTo(mutableSetOf()) { it.id }
        itemFocusRequesters.keys.retainAll(validIds)
    }

    val restoring = !restoreItemId.isNullOrBlank()
    var restorePending by remember(restoreItemId) { mutableStateOf(restoring) }
    var placedFocused by remember(restoreItemId) { mutableStateOf(false) }
    LaunchedEffect(restoreItemId) {
        if (restoreItemId.isNullOrBlank()) return@LaunchedEffect
        restoreFocusRequester.requestFocusAfterFrames(frames = 0)
    }

    KaiSection(title = title, note = note, modifier = modifier) {
        CompositionLocalProvider(LocalBringIntoViewSpec provides rememberKaiRowSpec()) {
            LazyRow(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (sectionFocusRequester != null) Modifier.focusRequester(sectionFocusRequester) else Modifier)
                    .focusRestorer {
                        when {
                            restorePending -> restoreFocusRequester
                            blockDefaultRestore -> FocusRequester.Cancel
                            else -> lastFocusedRequester
                        }
                    }
                    .focusGroup(),
                contentPadding = PaddingValues(horizontal = KaiMargin, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                itemsIndexed(
                    items = items,
                    key = { index, item -> previewRowLazyKey(index, item.id, item.name) },
                    contentType = { _, _ -> "poster" }
                ) { index, original ->
                    // Read here, so a poster chosen for this title shows as soon as it is chosen.
                    val item = original.withChosenArtwork()
                    val isRestoreTarget = item.id == restoreItemId
                    val focusRequester = when {
                        isRestoreTarget -> restoreFocusRequester
                        index == 0 -> firstItemFocusRequester
                        else -> remember(item.id) { itemFocusRequesters.getOrPut(item.id) { FocusRequester() } }
                    }
                    Box(
                        Modifier.stillWhile(restoring).then(
                            if (isRestoreTarget && restoring) {
                                Modifier.onPlaced {
                                    if (placedFocused) return@onPlaced
                                    placedFocused = true
                                    runCatching { focusRequester.requestFocus() }
                                }
                            } else {
                                Modifier
                            }
                        )
                    ) {
                        KaiCoverCard(
                            image = item.uprightPoster(),
                            fallback = item.poster ?: item.background,
                            name = item.name,
                            width = POSTER_WIDTH,
                            height = POSTER_HEIGHT,
                            cornerRadius = cornerRadius,
                            growth = 1.06f,
                            showName = false,
                            watched = isItemWatched(item),
                            onClick = { onItemClick(item) },
                            onLongClick = { onItemLongPress(item) },
                            focusModifier = Modifier.focusRequester(focusRequester),
                            onFocus = { focused ->
                                if (focused) {
                                    onLastFocusedItemIdChange(item.id)
                                    if (isRestoreTarget) {
                                        restorePending = false
                                        onRestoreFocusHandled()
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

/** While the focus comes back to where it was, nothing asks the page to move. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.stillWhile(restoring: Boolean): Modifier {
    val still = remember {
        object : BringIntoViewResponder {
            override fun calculateRectForParent(localRect: Rect): Rect = Rect.Zero
            override suspend fun bringChildIntoView(localRect: () -> Rect?) = Unit
        }
    }
    return if (restoring) bringIntoViewResponder(still) else this
}

/**
 * The upright cover of a title whose [MetaPreview.poster] is a wide picture, at the size it is
 * shown: the large one weighs several times more and looks the same here.
 */
internal fun MetaPreview.uprightPoster(): String? =
    (rawPosterUrl?.takeIf { it.isNotBlank() } ?: poster)?.let(::smallerTmdbPoster)

internal fun smallerTmdbPoster(url: String): String {
    if ("image.tmdb.org/t/p/" !in url) return url
    return url.replace("/t/p/w780/", "/t/p/w342/").replace("/t/p/original/", "/t/p/w342/")
        .replace("/t/p/w500/", "/t/p/w342/")
}
