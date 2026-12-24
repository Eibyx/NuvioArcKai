package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.core.util.tr
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import com.nuvio.tv.domain.model.MetaTrailer
import com.nuvio.tv.ui.kai.KaiCoverCard
import com.nuvio.tv.ui.kai.KaiMargin
import com.nuvio.tv.ui.kai.KaiSection
import com.nuvio.tv.ui.kai.rememberKaiRowSpec
import java.util.Locale

private val TRAILER_WIDTH = 240.dp
private val TRAILER_HEIGHT = 135.dp

private class TrailerEntry(val id: String, val name: String, val note: String?, val trailer: MetaTrailer)

/** Trailers, teasers and behind the scenes. */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun TrailerSection(
    trailers: List<MetaTrailer>,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    sectionFocusRequester: FocusRequester? = null,
    restoreTrailerId: String? = null,
    restoreFocusToken: Int = 0,
    lastFocusedTrailerId: String? = null,
    onLastFocusedTrailerIdChange: (String) -> Unit = {},
    onRestoreFocusHandled: () -> Unit = {},
    onTrailerClick: (MetaTrailer) -> Unit,
    windowResetKey: String? = null
) {
    val entries = remember(trailers) {
        trailers.mapNotNull { trailer ->
            val id = trailer.ytId?.trim().orEmpty()
            if (id.isEmpty()) return@mapNotNull null
            val kind = trailerKind(trailer.type)
            val name = trailer.name?.takeIf { it.isNotBlank() } ?: kind
            TrailerEntry(
                id = id,
                name = name,
                // Without a name of its own the kind is already the title.
                note = listOfNotNull(kind.takeIf { it != name }, languageName(trailer.lang)).joinToString(", ").ifBlank { null },
                trailer = trailer
            )
        }
    }
    if (entries.isEmpty()) return

    listState.keepDetailRowWindow(
        itemIds = remember(entries) { entries.map { it.id } },
        lazyKeyAt = { index -> entries.getOrNull(index)?.let { previewRowLazyKey(index, it.id, it.name) } },
        resetKey = windowResetKey
    )

    val firstRequester = remember { FocusRequester() }
    val requesters = remember { mutableMapOf<String, FocusRequester>() }
    fun requesterOf(id: String): FocusRequester =
        if (id == entries.first().id) firstRequester else requesters.getOrPut(id) { FocusRequester() }

    val restoring = !restoreTrailerId.isNullOrBlank() && restoreFocusToken > 0 &&
        entries.any { it.id == restoreTrailerId }
    var restorePending by remember(restoreTrailerId, restoreFocusToken) { mutableStateOf(restoring) }
    var placedFocused by remember(restoreTrailerId, restoreFocusToken) { mutableStateOf(false) }
    LaunchedEffect(restoreFocusToken, restoreTrailerId, entries) {
        if (restoring) requesterOf(restoreTrailerId.orEmpty()).requestFocusAfterFrames(frames = 0)
    }

    KaiSection(title = tr("Tráilers", "Trailers"), modifier = modifier) {
        CompositionLocalProvider(LocalBringIntoViewSpec provides rememberKaiRowSpec()) {
            LazyRow(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (sectionFocusRequester != null) Modifier.focusRequester(sectionFocusRequester) else Modifier)
                    .focusRestorer {
                        val id = if (restorePending) restoreTrailerId else lastFocusedTrailerId
                        entries.firstOrNull { it.id == id }?.let { requesterOf(it.id) } ?: firstRequester
                    }
                    .focusGroup(),
                contentPadding = PaddingValues(start = KaiMargin, end = KaiMargin, top = 14.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(17.dp)
            ) {
                itemsIndexed(
                    items = entries,
                    key = { index, entry -> previewRowLazyKey(index, entry.id, entry.name) },
                    contentType = { _, _ -> "trailer" }
                ) { _, entry ->
                    val isRestoreTarget = restoring && entry.id == restoreTrailerId
                    val requester = requesterOf(entry.id)
                    Box(
                        Modifier.stillWhile(restoring).then(
                            if (isRestoreTarget) {
                                Modifier.onPlaced {
                                    if (placedFocused) return@onPlaced
                                    placedFocused = true
                                    runCatching { requester.requestFocus() }
                                }
                            } else {
                                Modifier
                            }
                        )
                    ) {
                        KaiCoverCard(
                            image = "https://img.youtube.com/vi/${entry.id}/hqdefault.jpg",
                            name = entry.name,
                            note = entry.note,
                            width = TRAILER_WIDTH,
                            height = TRAILER_HEIGHT,
                            cornerRadius = cornerRadius,
                            growth = 1.08f,
                            onClick = { onTrailerClick(entry.trailer) },
                            focusModifier = Modifier.focusRequester(requester),
                            onFocus = { focused ->
                                if (focused) {
                                    onLastFocusedTrailerIdChange(entry.id)
                                    if (isRestoreTarget && restorePending) {
                                        restorePending = false
                                        onRestoreFocusHandled()
                                    }
                                }
                            },
                            over = { PlayDisc(Modifier.align(Alignment.Center)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayDisc(modifier: Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .background(Color.Black.copy(alpha = 0.42f), CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

private fun trailerKind(type: String?): String = when (type?.trim()?.lowercase()) {
    null, "", "trailer" -> tr("Tráiler", "Trailer")
    "teaser" -> tr("Avance", "Teaser")
    "clip" -> tr("Escena", "Clip")
    "featurette", "behind the scenes" -> tr("Detrás de cámaras", "Behind the scenes")
    "bloopers" -> tr("Tomas falsas", "Bloopers")
    "opening credits" -> tr("Apertura", "Opening")
    "recap" -> tr("Resumen", "Summary")
    else -> type
}

private fun languageName(lang: String?): String? {
    val code = lang?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return Locale.forLanguageTag(code).getDisplayLanguage(Locale.forLanguageTag(tr("es", "en")))
        .takeIf { it.isNotBlank() && !it.equals(code, ignoreCase = true) }
}
