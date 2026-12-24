package com.nuvio.tv.ui.screens.detail

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.core.util.tr
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.MetaCompany
import com.nuvio.tv.ui.kai.KaiMargin
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiNameStyle
import com.nuvio.tv.ui.kai.kaiNoteStyle
import com.nuvio.tv.ui.kai.rememberKaiRowSpec

private val LOGO_WIDTH = 132.dp
private val LOGO_HEIGHT = 56.dp

/** Who shows a title or who makes it. */
@Immutable
internal data class TitleCompany(val company: MetaCompany, val isNetwork: Boolean) {
    /** TMDB counts channels and studios apart, so the same number can be one of each. */
    val returnId: Int? get() = company.tmdbId?.let { if (isNetwork) -it else it }
}

/** Channels lead in a series and studios in a film. */
internal fun titleCompanies(meta: Meta, isTvShow: Boolean): List<TitleCompany> {
    val networks = meta.networks.map { TitleCompany(it, isNetwork = true) }
    val studios = meta.productionCompanies.map { TitleCompany(it, isNetwork = false) }
    return if (isTvShow) networks + studios else studios + networks
}

/**
 * Channels and studios of a title in one line, each group with its name over its first logo; OK
 * opens what else they made.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun CompanyLogosRow(
    companies: List<TitleCompany>,
    listState: LazyListState,
    onCompanyClick: (TitleCompany) -> Unit,
    restoreCompanyId: Int? = null,
    restoreFocusToken: Int = 0,
    lastFocusedCompanyId: Int? = null,
    onLastFocusedCompanyIdChange: (Int) -> Unit = {},
    onRestoreFocusHandled: () -> Unit = {},
    sectionFocusRequester: FocusRequester? = null,
    windowResetKey: String? = null
) {
    if (companies.isEmpty()) return

    listState.keepDetailRowWindow(
        itemIds = remember(companies) { companies.map { companyWindowId(it) } },
        lazyKeyAt = { index -> companies.getOrNull(index)?.let { companyLazyKey(index, it) } },
        resetKey = windowResetKey
    )
    val firstRequester = remember { FocusRequester() }
    val requesters = remember { mutableMapOf<Int, FocusRequester>() }
    fun requesterOf(company: TitleCompany): FocusRequester? = when {
        company == companies.first() -> firstRequester
        else -> company.returnId?.let { requesters.getOrPut(it) { FocusRequester() } }
    }

    val restoreTarget = companies.firstOrNull { it.returnId != null && it.returnId == restoreCompanyId }
        ?.takeIf { restoreFocusToken > 0 }
    var restorePending by remember(restoreCompanyId, restoreFocusToken) { mutableStateOf(restoreTarget != null) }
    var placedFocused by remember(restoreCompanyId, restoreFocusToken) { mutableStateOf(false) }
    LaunchedEffect(restoreCompanyId, restoreFocusToken) {
        restoreTarget?.let { requesterOf(it) }?.requestFocusAfterFrames(frames = 0)
    }

    CompositionLocalProvider(LocalBringIntoViewSpec provides rememberKaiRowSpec()) {
        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (sectionFocusRequester != null) Modifier.focusRequester(sectionFocusRequester) else Modifier)
                .focusRestorer {
                    val target = if (restorePending) restoreTarget else {
                        companies.firstOrNull { it.returnId != null && it.returnId == lastFocusedCompanyId }
                    }
                    target?.let { requesterOf(it) } ?: firstRequester
                }
                .focusGroup(),
            contentPadding = PaddingValues(start = KaiMargin, end = KaiMargin, top = 10.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            itemsIndexed(
                items = companies,
                key = { index, company -> companyLazyKey(index, company) },
                contentType = { _, _ -> "company" }
            ) { index, company ->
                val isRestoreTarget = restoreTarget != null && company == restoreTarget
                val requester = requesterOf(company)
                val startsGroup = index == 0 || companies[index - 1].isNetwork != company.isNetwork
                Column(
                    modifier = Modifier
                        .padding(start = if (startsGroup && index > 0) 15.dp else 0.dp)
                        .stillWhile(restoreTarget != null)
                        .then(
                            if (isRestoreTarget) {
                                Modifier.onPlaced {
                                    if (placedFocused) return@onPlaced
                                    placedFocused = true
                                    runCatching { requester?.requestFocus() }
                                }
                            } else {
                                Modifier
                            }
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = when {
                            !startsGroup -> ""
                            company.isNetwork -> tr("Dónde se emite", "Where it airs")
                            else -> tr("Quién la produce", "Produced by")
                        },
                        style = kaiNoteStyle(),
                        color = kaiInk().copy(alpha = 0.66f),
                        maxLines = 1
                    )
                    CompanyLogoCard(
                        company = company.company,
                        onClick = { if (company.company.tmdbId != null) onCompanyClick(company) },
                        onFocus = { focused ->
                            if (focused) {
                                company.returnId?.let(onLastFocusedCompanyIdChange)
                                if (isRestoreTarget && restorePending) {
                                    restorePending = false
                                    onRestoreFocusHandled()
                                }
                            }
                        },
                        modifier = if (requester != null) Modifier.focusRequester(requester) else Modifier
                    )
                }
            }
        }
    }
}

private fun companyWindowId(company: TitleCompany): String =
    "${company.returnId ?: company.company.name}:${company.company.name}"

private fun companyLazyKey(index: Int, company: TitleCompany): String =
    "${company.isNetwork}-$index-${company.company.name}-${company.company.logo.orEmpty()}"

/** Always white: those logos are made for paper and most of them are black. */
@Composable
private fun CompanyLogoCard(
    company: MetaCompany,
    onClick: () -> Unit,
    onFocus: (Boolean) -> Unit,
    modifier: Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val shape = RoundedCornerShape(14.dp)
    var failed by remember(company.logo) { mutableStateOf(false) }
    val model = remember(context, company.logo, density) {
        company.logo?.let { logo ->
            with(density) {
                ImageRequest.Builder(context).data(logo).crossfade(160)
                    .size(LOGO_WIDTH.roundToPx(), LOGO_HEIGHT.roundToPx())
                    .build()
            }
        }
    }
    KaiPressable(
        onClick = onClick,
        shape = shape,
        focusedScale = 1.05f,
        onFocus = onFocus,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(LOGO_WIDTH, LOGO_HEIGHT)
                .background(Color.White.copy(alpha = 0.92f), shape),
            contentAlignment = Alignment.Center
        ) {
            if (model != null && !failed) {
                AsyncImage(
                    model = model,
                    contentDescription = company.name,
                    onError = { failed = true },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 11.dp)
                )
            } else {
                Text(
                    text = company.name,
                    style = kaiNameStyle(),
                    color = Color(0xFF15131C),
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }
    }
}
