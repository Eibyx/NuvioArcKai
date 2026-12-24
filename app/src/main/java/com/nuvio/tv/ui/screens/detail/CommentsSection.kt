package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.ui.kai.onPicture
import com.nuvio.tv.core.util.tr
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.util.firstGraphemeOrNull
import com.nuvio.tv.domain.model.TraktCommentReview
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.kai.KaiFullPage
import com.nuvio.tv.ui.kai.KaiMargin
import com.nuvio.tv.ui.kai.KaiOption
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiSectionTitle
import com.nuvio.tv.ui.kai.kaiBlock
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiNameStyle
import com.nuvio.tv.ui.kai.kaiNoteStyle
import com.nuvio.tv.ui.kai.rememberKaiRowSpec
import com.nuvio.tv.ui.screens.ambient.AmbientDialogEffect
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.isRtlLayout
import com.nuvio.tv.ui.util.localizeEpisodeTitle
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private val COMMENT_WIDTH = 285.dp
private val COMMENT_HEIGHT = 145.dp

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class, ExperimentalTvMaterial3Api::class)
@Composable
fun CommentsSection(
    comments: List<TraktCommentReview>,
    commentsMode: CommentsMode,
    canToggleEpisodeComments: Boolean,
    titleModeFocusRequester: FocusRequester? = null,
    episodeModeFocusRequester: FocusRequester? = null,
    selectedEpisode: Video?,
    allEpisodes: List<Video>,
    selectedSeason: Int?,
    availableSeasons: List<Int>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    canLoadMore: Boolean,
    error: String?,
    upFocusRequester: FocusRequester? = null,
    entryFocusToken: Int = 0,
    onEntryFocusHandled: () -> Unit = {},
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onCommentsModeSelected: (CommentsMode) -> Unit,
    onEpisodeSelected: (Video) -> Unit,
    onCommentClick: (TraktCommentReview) -> Unit,
    listState: LazyListState,
    rowEntryFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
    windowResetKey: String? = null
) {
    val cardShape = RoundedCornerShape(18.dp)
    val isRtl = isRtlLayout()
    val firstItemFocusRequester = remember { FocusRequester() }
    val internalTitleModeFocusRequester = remember { FocusRequester() }
    val internalEpisodeModeFocusRequester = remember { FocusRequester() }
    val resolvedTitleModeFocusRequester = titleModeFocusRequester ?: internalTitleModeFocusRequester
    val resolvedEpisodeModeFocusRequester = episodeModeFocusRequester ?: internalEpisodeModeFocusRequester
    val commentFocusRequesters = remember(comments) { mutableMapOf<Long, FocusRequester>() }
    var showEpisodePicker by remember { mutableStateOf(false) }
    var pickerSeason by rememberSaveable { mutableStateOf<Int?>(null) }
    var lastFocusedCommentId by rememberSaveable { mutableStateOf<Long?>(null) }
    var lockCommentFocusId by remember { mutableStateOf(false) }
    val controlsFocusRequester = if (commentsMode == CommentsMode.EPISODE) {
        resolvedEpisodeModeFocusRequester
    } else {
        resolvedTitleModeFocusRequester
    }
    val commentsScrollResetKey = "${commentsMode.name}:${selectedEpisode?.id.orEmpty()}"
    val commentWindowIds = remember(comments) { comments.map { it.id.toString() } }
    val anchoredCommentId = listState.keepDetailRowWindow(
        itemIds = commentWindowIds,
        lazyKeyAt = { index -> comments.getOrNull(index)?.id },
        resetKey = "${windowResetKey.orEmpty()}:$commentsScrollResetKey"
    )
    // derivedStateOf: recompose only when the first visible comment changes, not every scroll frame.
    val visibleFirstCommentId by remember(comments, anchoredCommentId) {
        derivedStateOf {
            anchoredCommentId()?.toLongOrNull()
                ?: comments.getOrNull(max(listState.firstVisibleItemIndex, 0))?.id
        }
    }
    val hasFocusableCommentContent = isLoading || !error.isNullOrBlank() || comments.isNotEmpty()
    val commentsFocusTargetId = if (!hasFocusableCommentContent) {
        null
    } else {
        lastFocusedCommentId?.takeIf { id -> comments.any { it.id == id } }
            ?: visibleFirstCommentId
            ?: comments.firstOrNull()?.id
    }
    val commentsTargetFocusRequester = remember(
        comments,
        commentsFocusTargetId,
        hasFocusableCommentContent
    ) {
        if (!hasFocusableCommentContent) return@remember null
        commentsFocusTargetId?.let { commentFocusRequesters.getOrPut(it) { FocusRequester() } }
            ?: firstItemFocusRequester
    }
    val pickerDefaultSeason = selectedEpisode?.season
        ?: selectedSeason
        ?: availableSeasons.firstOrNull()
    val pickerEpisodes = remember(allEpisodes, pickerSeason) {
        val season = pickerSeason
        if (season == null) {
            emptyList()
        } else {
            allEpisodes
                .filter { it.season == season }
                .sortedBy { it.episode }
        }
    }
    val upFocusModifier = if (upFocusRequester != null) {
        Modifier.focusProperties { up = upFocusRequester }
    } else {
        Modifier
    }
    LaunchedEffect(listState, comments.size, canLoadMore, isLoadingMore, isLoading, error) {
        if (isLoading || !error.isNullOrBlank()) return@LaunchedEffect
        snapshotFlow {
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val totalItems = listState.layoutInfo.totalItemsCount
            canLoadMore && !isLoadingMore && totalItems > 0 && lastVisibleIndex >= totalItems - 3
        }
            .distinctUntilChanged()
            .collect { shouldLoadMore ->
                if (shouldLoadMore) onLoadMore()
            }
    }

    LaunchedEffect(showEpisodePicker, pickerDefaultSeason) {
        if (showEpisodePicker) {
            pickerSeason = pickerDefaultSeason
        }
    }

    var appliedCommentsScrollResetKey by rememberSaveable { mutableStateOf(commentsScrollResetKey) }
    LaunchedEffect(commentsScrollResetKey) {
        if (appliedCommentsScrollResetKey == commentsScrollResetKey) return@LaunchedEffect
        appliedCommentsScrollResetKey = commentsScrollResetKey
        lastFocusedCommentId = null
        if (listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0) {
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(entryFocusToken) {
        if (entryFocusToken > 0) {
            controlsFocusRequester.requestFocusAfterFrames()
            onEntryFocusHandled()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .kaiBlock()
            .padding(top = 8.dp, bottom = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = KaiMargin)
                .then(if (canToggleEpisodeComments) Modifier.focusRestorer(controlsFocusRequester) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            KaiSectionTitle(tr("Comentarios", "Comments"), Modifier.padding(end = 6.dp))
            if (canToggleEpisodeComments) {
                CommentModeButton(
                    text = tr("De toda la serie", "About the series"),
                    selected = commentsMode == CommentsMode.TITLE,
                    focusRequester = resolvedTitleModeFocusRequester,
                    upFocusRequester = upFocusRequester,
                    downFocusRequester = commentsTargetFocusRequester,
                    leftFocusRequester = if (isRtl) resolvedEpisodeModeFocusRequester else FocusRequester.Cancel,
                    rightFocusRequester = if (isRtl) FocusRequester.Cancel else resolvedEpisodeModeFocusRequester,
                    onClick = { onCommentsModeSelected(CommentsMode.TITLE) }
                )
                CommentModeButton(
                    text = if (commentsMode == CommentsMode.EPISODE && selectedEpisode != null) {
                        tr("Del ${selectedEpisodeLabel(selectedEpisode)}, elegir otro", "About ${selectedEpisodeLabel(selectedEpisode)}, choose another")
                    } else {
                        tr("De un episodio", "About an episode")
                    },
                    selected = commentsMode == CommentsMode.EPISODE,
                    focusRequester = resolvedEpisodeModeFocusRequester,
                    upFocusRequester = upFocusRequester,
                    downFocusRequester = commentsTargetFocusRequester,
                    leftFocusRequester = if (isRtl) FocusRequester.Cancel else resolvedTitleModeFocusRequester,
                    rightFocusRequester = if (isRtl) resolvedTitleModeFocusRequester else FocusRequester.Cancel,
                    onClick = {
                        if (commentsMode == CommentsMode.EPISODE && allEpisodes.isNotEmpty()) {
                            showEpisodePicker = true
                        } else {
                            onCommentsModeSelected(CommentsMode.EPISODE)
                        }
                    }
                )
            }
            Spacer(Modifier.weight(1f))
            Text(tr("De Trakt", "From Trakt"), style = kaiNoteStyle().onPicture(), color = kaiInk().copy(alpha = 0.62f))
        }
        Spacer(modifier = Modifier.height(4.dp))

        CompositionLocalProvider(LocalBringIntoViewSpec provides rememberKaiRowSpec()) {
        when {
            isLoading -> {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            commentsTargetFocusRequester?.let { Modifier.focusRestorer(it) } ?: Modifier
                        ),
                    contentPadding = PaddingValues(start = KaiMargin, end = KaiMargin, top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(3) { index ->
                        LoadingCommentCard(
                            shape = cardShape,
                            modifier = Modifier.then(
                                if (index == 0) {
                                    Modifier
                                        .focusRequester(firstItemFocusRequester)
                                        .then(
                                            if (canToggleEpisodeComments) {
                                                Modifier.focusProperties {
                                                    up = controlsFocusRequester
                                                }
                                            } else {
                                                upFocusModifier
                                            }
                                        )
                                } else {
                                    Modifier.then(upFocusModifier)
                                }
                            )
                        )
                    }
                }
            }

            !error.isNullOrBlank() -> {
                Column(
                    modifier = Modifier.padding(horizontal = KaiMargin),
                    verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDirection = error.contentTextDirection()
                        ),
                        color = NuvioTheme.colors.TextSecondary
                    )
                    KaiPill(
                        text = tr("Volver a intentar", "Try again"),
                        onClick = onRetry,
                        modifier = Modifier
                            .focusRequester(firstItemFocusRequester)
                            .then(
                                if (canToggleEpisodeComments) {
                                    Modifier.focusProperties {
                                        up = controlsFocusRequester
                                    }
                                } else {
                                    upFocusModifier
                                }
                            )
                    )
                }
            }

            comments.isEmpty() -> {
                Text(
                    text = tr("Todavía nadie comentó esto en Trakt.", "Nobody has commented on this on Trakt yet."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NuvioTheme.colors.TextSecondary,
                    modifier = Modifier.padding(horizontal = KaiMargin)
                )
            }

            else -> {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { event ->
                            if (
                                event.type == KeyEventType.KeyDown &&
                                (event.key == Key.DirectionUp || event.key == Key.DirectionDown)
                            ) {
                                lockCommentFocusId = true
                            }
                            false
                        }
                        .onFocusChanged { state ->
                            if (!state.hasFocus) lockCommentFocusId = false
                        }
                        .focusProperties {
                            onEnter = {
                                commentsTargetFocusRequester?.requestFocus()
                            }
                        }
                        .focusGroup(),
                    state = listState,
                    contentPadding = PaddingValues(start = KaiMargin, end = KaiMargin, top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(comments, key = { it.id }) { review ->
                        val commentFocusRequester = commentFocusRequesters.getOrPut(review.id) { FocusRequester() }
                        CommentCard(
                            review = review,
                            shape = cardShape,
                            modifier = Modifier
                                .then(
                                    if (rowEntryFocusRequester != null && review.id == commentsFocusTargetId) {
                                        Modifier.focusRequester(rowEntryFocusRequester)
                                    } else {
                                        Modifier
                                    }
                                )
                                .focusRequester(commentFocusRequester)
                                .then(
                                    if (canToggleEpisodeComments) {
                                        Modifier.focusProperties { up = controlsFocusRequester }
                                    } else {
                                        upFocusModifier
                                    }
                                )
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused && !lockCommentFocusId) {
                                        lastFocusedCommentId = review.id
                                    }
                                },
                            onClick = { onCommentClick(review) }
                        )
                    }
                    if (isLoadingMore) {
                        item(key = "loading_more_comments") {
                            LoadingCommentCard(shape = cardShape)
                        }
                    }
                }
            }
        }
        }
    }

    if (showEpisodePicker && pickerEpisodes.isNotEmpty()) {
        EpisodeCommentPickerDialog(
            seasons = availableSeasons,
            episodes = pickerEpisodes,
            season = pickerSeason ?: pickerDefaultSeason,
            selectedEpisodeId = selectedEpisode?.id,
            onDismiss = { showEpisodePicker = false },
            onSeasonSelected = { pickerSeason = it },
            onEpisodeSelected = {
                showEpisodePicker = false
                onEpisodeSelected(it)
            }
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CommentModeButton(
    text: String,
    selected: Boolean,
    focusRequester: FocusRequester,
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    leftFocusRequester: FocusRequester? = null,
    rightFocusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    KaiPill(
        text = text,
        selected = selected,
        onClick = onClick,
        modifier = Modifier
            .focusRequester(focusRequester)
            .focusProperties {
                if (upFocusRequester != null) {
                    up = upFocusRequester
                }
                if (downFocusRequester != null) {
                    down = downFocusRequester
                }
                if (leftFocusRequester != null) {
                    left = leftFocusRequester
                }
                if (rightFocusRequester != null) {
                    right = rightFocusRequester
                }
            }
            .semantics {
                role = Role.Tab
                this.selected = selected
            }
    )
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun CommentCard(
    review: TraktCommentReview,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bodyText = if (review.hasSpoilerContent) {
        tr("Cuenta algo de la historia. Presiona OK si quieres leerlo.", "It gives away part of the story. Press OK if you want to read it.")
    } else {
        review.comment
    }

    val ink = kaiInk()
    KaiPressable(
        onClick = onClick,
        shape = shape,
        focusedScale = 1.04f,
        contentAlignment = Alignment.TopStart,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .size(COMMENT_WIDTH, COMMENT_HEIGHT)
                .kaiGlass(shape)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(NuvioTheme.focusRing.brush(), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = review.authorDisplayName.firstGraphemeOrNull().orEmpty().uppercase(),
                        style = kaiNameStyle(),
                        color = NuvioTheme.colors.OnSecondary
                    )
                }
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(
                        text = review.authorDisplayName,
                        style = kaiNameStyle(),
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = (if (review.likes == 1) tr("1 voto", "1 vote") else tr("${review.likes} votos", "${review.likes} votes")) +
                            if (review.review) tr(", reseña", ", review") else "",
                        style = kaiNoteStyle(),
                        color = ink.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }
                review.rating?.let { rating ->
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = ink, modifier = Modifier.size(14.dp))
                    Text(" $rating", style = kaiNameStyle(), color = ink)
                }
            }
            Text(
                text = bodyText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textDirection = bodyText.contentTextDirection()
                ),
                color = ink.copy(alpha = if (review.hasSpoilerContent) 0.62f else 0.92f),
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 9.dp)
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun EpisodeCommentPickerDialog(
    seasons: List<Int>,
    episodes: List<Video>,
    season: Int?,
    selectedEpisodeId: String?,
    onDismiss: () -> Unit,
    onSeasonSelected: (Int) -> Unit,
    onEpisodeSelected: (Video) -> Unit
) {
    val primaryFocusRequester = remember { FocusRequester() }
    val selectedSeasonFocusRequester = remember { FocusRequester() }
    val selectedEpisodeFocusRequester = remember { FocusRequester() }
    val seasonListState = rememberLazyListState()
    val episodeListState = rememberLazyListState()
    val sortedSeasons = remember(seasons) {
        seasons.filter { it > 0 }.sorted() + seasons.filter { it == 0 }
    }

    LaunchedEffect(season, selectedEpisodeId, episodes, sortedSeasons) {
        season?.let { activeSeason ->
            val selectedSeasonIndex = sortedSeasons.indexOf(activeSeason)
            if (selectedSeasonIndex >= 0) {
                seasonListState.scrollToItem(selectedSeasonIndex)
            }
        }
        selectedEpisodeId?.let { activeEpisodeId ->
            val selectedEpisodeIndex = episodes.indexOfFirst { it.id == activeEpisodeId }
            if (selectedEpisodeIndex >= 0) {
                episodeListState.scrollToItem(selectedEpisodeIndex)
            }
        }
        withFrameNanos { }
        if (selectedEpisodeId != null && episodes.any { it.id == selectedEpisodeId }) {
            selectedEpisodeFocusRequester.requestFocus()
        } else {
            primaryFocusRequester.requestFocus()
        }
    }

    NuvioDialog(
        onDismiss = onDismiss,
        title = tr("Comentarios de un episodio", "Comments on an episode"),
        subtitle = tr("Elige de cuál quieres leerlos", "Choose which one to read"),
        width = 560.dp,
        suppressFirstKeyUp = false
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (seasons.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    state = seasonListState,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(sortedSeasons, key = { it }) { seasonNumber ->
                        KaiPill(
                            text = if (seasonNumber == 0) tr("Especiales", "Specials") else tr("Temporada $seasonNumber", "Season $seasonNumber"),
                            selected = seasonNumber == season,
                            onClick = { onSeasonSelected(seasonNumber) },
                            modifier = if (seasonNumber == season) {
                                Modifier.focusRequester(selectedSeasonFocusRequester)
                            } else {
                                Modifier
                            }
                        )
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(320.dp),
                state = episodeListState,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(episodes, key = { it.id }) { episode ->
                    KaiOption(
                        name = "${episode.episode ?: 0}. ${episode.title.localizeEpisodeTitle(LocalContext.current)}",
                        explanation = null,
                        checked = null,
                        value = if (episode.id == selectedEpisodeId) tr("Elegido", "Chosen") else null,
                        onClick = { onEpisodeSelected(episode) },
                        modifier = Modifier.fillMaxWidth().then(
                            when (episode.id) {
                                selectedEpisodeId -> Modifier.focusRequester(selectedEpisodeFocusRequester)
                                episodes.firstOrNull()?.id -> Modifier.focusRequester(primaryFocusRequester)
                                else -> Modifier
                            }
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalTvMaterial3Api::class)
@Composable
fun CommentOverlay(
    review: TraktCommentReview,
    episode: Video?,
    canNavigatePrevious: Boolean,
    canNavigateNext: Boolean,
    isLoadingNext: Boolean,
    transitionDirection: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit
) {
    val primaryFocusRequester = remember { FocusRequester() }
    val mainContentFocusRequester = remember { FocusRequester() }
    // In RTL the sequence runs right-to-left like the comment row it was opened from:
    // Left means next, Right means previous, and the slide animation follows the same side.
    val isRtl = isRtlLayout()
    val previousKey = if (isRtl) Key.DirectionRight else Key.DirectionLeft
    val nextKey = if (isRtl) Key.DirectionLeft else Key.DirectionRight
    val slideSign = if (isRtl) -1 else 1
    val ink = kaiInk()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AmbientDialogEffect(onDismiss)
        KaiFullPage(
            modifier = Modifier
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) {
                        false
                    } else {
                        when (event.key) {
                            previousKey -> {
                                if (canNavigatePrevious) {
                                    onPrevious()
                                    true
                                } else {
                                    false
                                }
                            }
                            nextKey -> {
                                if (canNavigateNext) {
                                    if (!isLoadingNext) onNext()
                                    true
                                } else {
                                    false
                                }
                            }
                            else -> false
                        }
                    }
                }
        ) {
            Box(Modifier.fillMaxSize().padding(horizontal = NuvioTheme.spacing.xl, vertical = 10.dp)) {
            AnimatedContent(
                targetState = review,
                transitionSpec = {
                    when {
                        transitionDirection > 0 -> {
                            slideInHorizontally(initialOffsetX = { slideSign * it / 5 }) + fadeIn() togetherWith
                                slideOutHorizontally(targetOffsetX = { -slideSign * it / 5 }) + fadeOut()
                        }
                        transitionDirection < 0 -> {
                            slideInHorizontally(initialOffsetX = { -slideSign * it / 5 }) + fadeIn() togetherWith
                                slideOutHorizontally(targetOffsetX = { slideSign * it / 5 }) + fadeOut()
                        }
                        else -> fadeIn() togetherWith fadeOut()
                    }
                },
                label = "comment_overlay_transition",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 10.dp)
            ) {
                currentReview ->
                CommentOverlayContent(
                    review = currentReview,
                    episode = episode,
                    primaryFocusRequester = primaryFocusRequester,
                    mainContentFocusRequester = mainContentFocusRequester,
                    isLoadingNext = isLoadingNext
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .width(168.dp)
                    .padding(top = 6.dp, end = NuvioTheme.spacing.xs)
                    .focusRequester(primaryFocusRequester)
                    .focusable()
                    // The node itself has no text: it is the Trakt wordmark plus the
                    // "click back to close" hint, so merge those two children into its name.
                    .semantics(mergeDescendants = true) { }
                    .focusProperties {
                        down = mainContentFocusRequester
                    },
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.trakt_logo_wordmark),
                    contentDescription = stringResource(R.string.cd_trakt_logo),
                    modifier = Modifier.width(168.dp),
                    colorFilter = ColorFilter.tint(ink.copy(alpha = 0.92f))
                )
                Text(
                    text = stringResource(R.string.detail_comments_back_hint),
                    modifier = Modifier.padding(start = 18.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = ink.copy(alpha = 0.6f)
                )
            }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun CommentOverlayContent(
    review: TraktCommentReview,
    episode: Video?,
    primaryFocusRequester: FocusRequester,
    mainContentFocusRequester: FocusRequester,
    isLoadingNext: Boolean
) {
    val commentScrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    var isSpoilerRevealed by rememberSaveable(review.id) { mutableStateOf(!review.hasSpoilerContent) }
    val commentText = if (review.hasSpoilerContent && !isSpoilerRevealed) {
        stringResource(R.string.detail_comments_spoiler_hidden)
    } else {
        review.comment
    }
    val commentStyle = readerCommentStyle(commentText.length)
    val formattedCommentDate = remember(review.createdAt, review.updatedAt) {
        formatCommentTimestamp(review.createdAt, review.updatedAt)
    }
    val overlayLabels = buildList {
        episode?.let { add(selectedEpisodeLabel(it)) }
        if (review.review) add(stringResource(R.string.detail_comments_badge_review))
        if (review.hasSpoilerContent) add(stringResource(R.string.detail_comments_badge_spoiler))
        review.rating?.let { add(stringResource(R.string.detail_comments_badge_rating, it)) }
        formattedCommentDate?.let { add(it) }
    }

    LaunchedEffect(review.id) {
        mainContentFocusRequester.requestFocus()
        withFrameNanos { }
        commentScrollState.scrollTo(0)
        withFrameNanos { }
        commentScrollState.scrollTo(0)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.detail_comments_title),
            style = MaterialTheme.typography.titleMedium,
            color = kaiInk().copy(alpha = 0.82f)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = review.authorDisplayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = kaiInk(),
                    fontWeight = FontWeight.SemiBold
                )
                review.authorUsername
                    ?.takeIf { it.isNotBlank() }
                    ?.let { username ->
                        Text(
                            text = "@$username",
                            style = MaterialTheme.typography.bodyLarge,
                            color = kaiInk().copy(alpha = 0.62f)
                        )
                    }
                if (overlayLabels.isNotEmpty()) {
                    OverlayMetaRow(labels = overlayLabels)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(commentScrollState)
                    .focusRequester(mainContentFocusRequester)
                    .focusable()
                    // The scrollable body captures D-pad scrolling, so it needs the comment text
                    // as its name rather than being an unnamed focus stop.
                    .semantics { contentDescription = commentText }
                    .focusProperties {
                        up = primaryFocusRequester
                    }
                    .onPreviewKeyEvent { event ->
                        when {
                            event.type != KeyEventType.KeyDown -> false
                            event.key == Key.DirectionDown && commentScrollState.value < commentScrollState.maxValue -> {
                                coroutineScope.launch {
                                    commentScrollState.animateScrollTo(
                                        (commentScrollState.value + 260).coerceAtMost(commentScrollState.maxValue)
                                    )
                                }
                                true
                            }
                            event.key == Key.DirectionUp && commentScrollState.value > 0 -> {
                                coroutineScope.launch {
                                    commentScrollState.animateScrollTo(
                                        (commentScrollState.value - 260).coerceAtLeast(0)
                                    )
                                }
                                true
                            }
                            !isSpoilerRevealed && (
                                event.key == Key.DirectionCenter ||
                                    event.key == Key.Enter ||
                                    event.key == Key.NumPadEnter
                                ) -> {
                                isSpoilerRevealed = true
                                true
                            }
                            else -> false
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = commentText,
                    style = commentStyle.copy(textDirection = commentText.contentTextDirection()),
                    color = kaiInk(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.detail_comments_likes, review.likes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = kaiInk().copy(alpha = 0.56f)
                )
                if (review.hasSpoilerContent && !isSpoilerRevealed) {
                    Text(
                        text = stringResource(R.string.detail_comments_reveal_spoiler_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = kaiInk().copy(alpha = 0.62f)
                    )
                }
                if (isLoadingNext) {
                    Text(
                        text = "...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = kaiInk().copy(alpha = 0.42f)
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayMetaRow(labels: List<String>) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        labels.forEachIndexed { index, label ->
            if (index > 0) {
                Box(
                    modifier = Modifier
                        .size(NuvioTheme.spacing.xs)
                        .background(kaiInk().copy(alpha = 0.42f), CircleShape)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = kaiInk().copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun readerCommentStyle(length: Int): TextStyle {
    val typography = MaterialTheme.typography
    return when {
        length <= 160 -> typography.displaySmall.copy(fontSize = 40.sp, lineHeight = 48.sp)
        length <= 280 -> typography.headlineLarge.copy(fontSize = 30.sp, lineHeight = 38.sp)
        length <= 420 -> typography.headlineMedium.copy(fontSize = 24.sp, lineHeight = 31.sp)
        length <= 650 -> typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp)
        length <= 900 -> typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 23.sp)
        else -> typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 21.sp)
    }
}

private fun formatCommentTimestamp(createdAt: String?, updatedAt: String?): String? {
    val rawTimestamp = createdAt?.trim()?.takeIf { it.isNotBlank() }
        ?: updatedAt?.trim()?.takeIf { it.isNotBlank() }
        ?: return null

    val instant = runCatching {
        if (rawTimestamp.all { it.isDigit() }) {
            val epoch = rawTimestamp.toLong()
            val epochMillis = if (epoch < 100_000_000_000L) epoch * 1000L else epoch
            Instant.ofEpochMilli(epochMillis)
        } else {
            runCatching { Instant.parse(rawTimestamp) }.getOrElse {
                runCatching { OffsetDateTime.parse(rawTimestamp).toInstant() }.getOrElse {
                    LocalDateTime.parse(rawTimestamp).atZone(ZoneId.systemDefault()).toInstant()
                }
            }
        }
    }.getOrNull() ?: return null

    val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    return formatter.format(instant.atZone(ZoneId.systemDefault()))
}

private fun commentMaxLines(length: Int): Int = when {
    length <= 160 -> 7
    length <= 280 -> 10
    length <= 420 -> 13
    length <= 650 -> 17
    length <= 900 -> 22
    else -> 28
}

private fun selectedEpisodeLabel(video: Video): String {
    val season = video.season ?: 0
    val episode = video.episode ?: 0
    return tr("T$season E$episode", "S$season E$episode")
}

@Composable
private fun LoadingCommentCard(
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    val line = kaiInk().copy(alpha = 0.12f)
    Column(
        modifier = modifier
            .size(COMMENT_WIDTH, COMMENT_HEIGHT)
            .kaiGlass(shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).background(line, CircleShape))
            Box(Modifier.padding(start = 10.dp).size(110.dp, 12.dp).background(line, CircleShape))
        }
        repeat(3) { index ->
            Box(Modifier.size(if (index == 2) 140.dp else 250.dp, 11.dp).background(line, CircleShape))
        }
    }
}
