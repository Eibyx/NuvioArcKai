@file:OptIn(
    androidx.tv.material3.ExperimentalTvMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class
)

package com.nuvio.tv.ui.screens.player

import com.nuvio.tv.core.util.tr
import com.nuvio.tv.ui.kai.KaiStreamRow
import com.nuvio.tv.ui.kai.KaiStreamAdvice
import com.nuvio.tv.ui.util.isRtlLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.Key
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import com.nuvio.tv.core.streams.StreamBadgePlacement
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.ui.components.SourceChipItem
import com.nuvio.tv.ui.components.SourceChipStatus
import com.nuvio.tv.ui.components.SourceStatusFilterChip
import com.nuvio.tv.ui.components.StreamBadgeChips
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.directedFor
import com.nuvio.tv.ui.util.rememberContentTextDirection
import com.nuvio.tv.ui.util.toAbsoluteAlignment
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.launch as coroutineLaunch
import com.nuvio.tv.ui.components.RefreshFilterChip
import com.nuvio.tv.R

/** A source inside the panels of the player. */
@Composable
internal fun StreamItem(
    stream: Stream,
    focusRequester: FocusRequester? = null,
    requestInitialFocus: Boolean = true,
    isCurrentStream: Boolean = false,
    showFileSizeBadges: Boolean = true,
    showAddonLogo: Boolean = true,
    advice: KaiStreamAdvice = KaiStreamAdvice.None,
    runtimeMinutes: Int? = null,
    onClick: () -> Unit,
    onFocusChanged: ((Boolean) -> Unit)? = null,
    onUpKey: (() -> Unit)? = null
) {
    val colors = rememberKaiPlayerColors()
    KaiStreamRow(
        stream = stream,
        onClick = onClick,
        runtimeMinutes = runtimeMinutes,
        limits = advice.limits,
        mark = when {
            isCurrentStream -> tr("Viendo ahora", "Watching now")
            advice.best === stream -> tr("La mejor para tu TV", "Best for your TV")
            else -> null
        },
        markFill = colors.fill,
        markInk = colors.onGradient,
        showSize = showFileSizeBadges,
        showAddon = showAddonLogo,
        focusRequester = focusRequester.takeIf { requestInitialFocus },
        onFocus = { onFocusChanged?.invoke(it) },
        onUpKey = onUpKey
    )
}


/**
 * Chips sit in a LazyRow, so a chip scrolled out of view has no focus node and
 * requestFocus() on it fails without moving focus. Scroll it into the row first.
 */
internal suspend fun LazyListState.focusChip(index: Int, chipFocusRequesters: List<FocusRequester>): Boolean {
    val requester = chipFocusRequesters.getOrNull(index) ?: return false
    if (layoutInfo.visibleItemsInfo.none { it.index == index }) {
        scrollToItem(index)
        withFrameNanos {}
    }
    return runCatching { requester.requestFocus() }.getOrDefault(false)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun AddonFilterChips(
    addons: List<String>,
    sourceChips: List<SourceChipItem> = emptyList(),
    selectedAddon: String?,
    isStillFetching: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    onAddonSelected: (String?) -> Unit,
    externalFocusRequesters: List<FocusRequester>? = null,
    externalOrderedNames: List<String>? = null,
    onUpKey: (() -> Unit)? = null,
    onFocusIndexChanged: (Int) -> Unit = {},
    chipListState: LazyListState = rememberLazyListState(),
    alignment: Alignment.Horizontal = Alignment.Start,
    modifier: Modifier = Modifier,
    debugTag: String = "AddonFilterChips"
) {
    val isRtl = isRtlLayout()
    val chipMap = sourceChips.associateBy { it.name }
    val orderedNames = externalOrderedNames ?: remember(addons, sourceChips) {
        buildList {
            addAll(addons)
            sourceChips.forEach { chip -> if (chip.name !in this) add(chip.name) }
        }
    }
    val hasRefresh = onRefresh != null
    val refreshFocusRequester = remember { FocusRequester() }
    val allFocusRequester = remember { FocusRequester() }
    val addonFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val focusRequesters = externalFocusRequesters ?: remember(orderedNames) {
        buildList {
            if (hasRefresh) add(refreshFocusRequester)
            add(allFocusRequester)
            orderedNames.forEach { addon ->
                add(addonFocusRequesters.getOrPut(addon) { FocusRequester() })
            }
        }
    }

    var chipRowHasFocus by remember { mutableStateOf(false) }
    var refreshHasFocus by remember { mutableStateOf(false) }
    var focusedChipIndex by remember { mutableStateOf(
        if (hasRefresh) {
            if (selectedAddon == null) 1 else (orderedNames.indexOf(selectedAddon) + 2).coerceAtLeast(1)
        } else {
            if (selectedAddon == null) 0 else (orderedNames.indexOf(selectedAddon) + 1).coerceAtLeast(0)
        }
    ) }
    LaunchedEffect(selectedAddon, orderedNames) {
        if (refreshHasFocus || focusedChipIndex == 0) return@LaunchedEffect
        val maxIndex = if (hasRefresh) orderedNames.size + 1 else orderedNames.size
        if (focusedChipIndex > maxIndex) {
            focusedChipIndex = maxIndex.coerceAtLeast(if (hasRefresh) 1 else 0)
        }
        val currentAddonAtFocus = if (hasRefresh) {
            if (focusedChipIndex == 1) null else orderedNames.getOrNull(focusedChipIndex - 2)
        } else {
            if (focusedChipIndex == 0) null else orderedNames.getOrNull(focusedChipIndex - 1)
        }
        if (currentAddonAtFocus == selectedAddon) return@LaunchedEffect
        val idx = if (hasRefresh) {
            if (selectedAddon == null) 1 else (orderedNames.indexOf(selectedAddon) + 2).coerceAtLeast(1)
        } else {
            if (selectedAddon == null) 0 else (orderedNames.indexOf(selectedAddon) + 1).coerceAtLeast(0)
        }
        focusedChipIndex = idx.coerceIn(0, maxIndex)
        // When orderedNames changed (new addon arrived) and chip row has focus,
        // move actual focus to the correct chip so highlight doesn't stick on the wrong one.
        if (chipRowHasFocus) {
            withFrameNanos {}
            chipListState.focusChip(idx, focusRequesters)
        }
    }
    val scope = rememberCoroutineScope()
    val lastKeyRepeatDispatchRef = remember { java.util.concurrent.atomic.AtomicLong(0L) }
    fun moveFocusTo(targetIndex: Int) {
        focusedChipIndex = targetIndex
        if (hasRefresh && targetIndex == 0) {
            refreshHasFocus = true
            scope.coroutineLaunch {
                withFrameNanos {}
                chipListState.focusChip(0, focusRequesters)
            }
            return
        }

        refreshHasFocus = false
        val selectedFilter = if (hasRefresh) {
            if (targetIndex == 1) null else orderedNames.getOrNull(targetIndex - 2)
        } else {
            if (targetIndex == 0) null else orderedNames.getOrNull(targetIndex - 1)
        }
        onAddonSelected(selectedFilter)
        scope.coroutineLaunch {
            withFrameNanos {}
            chipListState.focusChip(targetIndex, focusRequesters)
        }
    }

    // While focus is in the results, keep the selected chip in view so the row
    // shows it and it can take focus again.
    LaunchedEffect(focusedChipIndex) {
        val visibleItems = chipListState.layoutInfo.visibleItemsInfo
        if (focusedChipIndex >= 0 && !chipRowHasFocus &&
            visibleItems.isNotEmpty() && visibleItems.none { it.index == focusedChipIndex }
        ) {
            chipListState.scrollToItem(focusedChipIndex)
        }
    }

    // When the selected addon is removed, switch filter to the last available addon
    LaunchedEffect(selectedAddon, orderedNames) {
        if (selectedAddon != null && selectedAddon !in orderedNames) {
            val lastIndex = if (hasRefresh) orderedNames.size + 1 else orderedNames.size
            moveFocusTo(lastIndex.coerceAtLeast(if (hasRefresh) 1 else 0))
        }
    }

    LazyRow(
        state = chipListState,
        horizontalArrangement = Arrangement.spacedBy(9.dp, alignment),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 7.dp),
        modifier = modifier
            .onFocusChanged { focusState ->
                val hasFocus = focusState.hasFocus
                if (hasFocus && !chipRowHasFocus && isRtl) {
                    scope.coroutineLaunch {
                        withFrameNanos {}
                        chipListState.focusChip(focusedChipIndex, focusRequesters)
                    }
                }
                chipRowHasFocus = hasFocus
            }
            .onKeyEvent { event ->
                if (event.nativeKeyEvent.action != android.view.KeyEvent.ACTION_DOWN) return@onKeyEvent false

                // Throttle rapid key repeats (long-press)
                if (event.nativeKeyEvent.repeatCount > 0) {
                    val now = android.os.SystemClock.uptimeMillis()
                    if (now - lastKeyRepeatDispatchRef.get() < 112L) return@onKeyEvent true
                    lastKeyRepeatDispatchRef.set(now)
                }

                if (event.key == androidx.compose.ui.input.key.Key.DirectionUp && onUpKey != null) {
                    onUpKey()
                    return@onKeyEvent true
                }

                val lastIndex = if (hasRefresh) orderedNames.size + 1 else orderedNames.size
                val currentIdx = focusedChipIndex.coerceIn(0, lastIndex)
                when (event.key) {
                    androidx.compose.ui.input.key.Key.DirectionLeft -> {
                        if (isRtl) {
                            if (currentIdx < lastIndex) { moveFocusTo(currentIdx + 1); true } else true
                        } else {
                            if (currentIdx > 0) { moveFocusTo(currentIdx - 1); true } else true
                        }
                    }
                    androidx.compose.ui.input.key.Key.DirectionRight -> {
                        if (isRtl) {
                            if (currentIdx > 0) { moveFocusTo(currentIdx - 1); true } else true
                        } else {
                            if (currentIdx < lastIndex) { moveFocusTo(currentIdx + 1); true } else true
                        }
                    }
                    else -> false
                }
            }
    ) {
        if (onRefresh != null) {
            item {
                RefreshFilterChip(
                    onClick = onRefresh,
                    isLoading = isStillFetching,
                    onFocusChanged = { isFocused ->
                        refreshHasFocus = isFocused
                        if (isFocused) {
                            focusedChipIndex = 0
                            onFocusIndexChanged(0)
                        }
                    },
                    modifier = Modifier
                        .focusRequester(focusRequesters[0])
                        .focusProperties { canFocus = focusedChipIndex == 0 }
                )
            }
        }

        item {
            val isAllSelected = selectedAddon == null && !refreshHasFocus
            val allChipIndex = if (hasRefresh) 1 else 0
            SourceStatusFilterChip(
                name = tr("Todas", "All"),
                isSelected = isAllSelected,
                status = SourceChipStatus.SUCCESS,
                isSelectable = true,
                onClick = { onAddonSelected(null) },
                modifier = Modifier
                    .focusRequester(focusRequesters[allChipIndex])
                    .onFocusChanged {
                        if (it.isFocused) {
                            focusedChipIndex = allChipIndex
                            refreshHasFocus = false
                            onFocusIndexChanged(allChipIndex)
                        }
                    }
            )
        }

        items(orderedNames.size) { i ->
            val addon = orderedNames[i]
            val chipStatus = chipMap[addon]?.status ?: SourceChipStatus.SUCCESS
            val isSelectable = addon in addons && chipStatus == SourceChipStatus.SUCCESS
            val requesterIdx = if (hasRefresh) i + 2 else i + 1
            SourceStatusFilterChip(
                name = addon,
                isSelected = selectedAddon == addon,
                status = chipStatus,
                isSelectable = isSelectable,
                onClick = { if (isSelectable) onAddonSelected(addon) },
                modifier = Modifier
                    .focusRequester(focusRequesters[requesterIdx])
                    .onFocusChanged {
                        if (it.isFocused) {
                            focusedChipIndex = requesterIdx
                            refreshHasFocus = false
                            onFocusIndexChanged(requesterIdx)
                        }
                    }
            )
        }
    }
}
