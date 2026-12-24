package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.core.util.tr
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewResponder
import androidx.compose.foundation.relocation.bringIntoViewResponder
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.R
import com.nuvio.tv.core.artwork.ArtworkChoices
import com.nuvio.tv.core.tracking.TrackingRatingState
import com.nuvio.tv.core.artwork.withChosenArtwork
import com.nuvio.tv.core.player.BackgroundTrailerRequest
import com.nuvio.tv.core.player.LocalBackgroundTrailerController
import com.nuvio.tv.core.tracking.LOCAL_LIBRARY_LIST_KEY
import com.nuvio.tv.core.tracking.supportsMembershipFor
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.DetailImdbRatingsVisibility
import com.nuvio.tv.domain.model.EpisodeOptionsOverlayStyle
import com.nuvio.tv.domain.model.HomeImdbRatingsVisibility
import com.nuvio.tv.domain.model.LibraryListTab
import com.nuvio.tv.domain.model.LibrarySourceMode
import com.nuvio.tv.domain.model.MDBListRatings
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.MetaCastMember
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.MetaTrailer
import com.nuvio.tv.domain.model.NextToWatch
import com.nuvio.tv.domain.model.TraktCommentReview
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.domain.model.WatchProgress
import com.nuvio.tv.domain.model.resolveContentLanguage
import com.nuvio.tv.ui.components.BackgroundTrailerRequestEffect
import com.nuvio.tv.ui.components.ErrorState
import com.nuvio.tv.ui.components.LocalPlaybackAvailability
import com.nuvio.tv.ui.components.PlayManualOverrideDialog
import com.nuvio.tv.ui.components.SynopsisOverlay
import com.nuvio.tv.ui.components.TrailerPlayer
import com.nuvio.tv.ui.components.posteroptions.PosterListPickerDialog
import com.nuvio.tv.ui.components.posteroptions.TrackingRemovalConfirmationDialog
import com.nuvio.tv.ui.kai.ArtworkPicker
import com.nuvio.tv.ui.kai.KaiBackdrop
import com.nuvio.tv.ui.kai.KaiOnPicture
import com.nuvio.tv.ui.kai.KaiEaseBoth
import com.nuvio.tv.ui.kai.KaiLogo
import com.nuvio.tv.ui.kai.KaiMargin
import com.nuvio.tv.ui.kai.PillShape
import com.nuvio.tv.ui.kai.artworkTarget
import com.nuvio.tv.ui.kai.kaiBlock
import com.nuvio.tv.ui.kai.kaiDialog
import com.nuvio.tv.ui.kai.rememberKaiBackdropState
import com.nuvio.tv.ui.kai.rememberKaiPageSpec
import com.nuvio.tv.ui.navigation.LocalDetailChildClosedEpoch
import com.nuvio.tv.ui.navigation.LocalDetailChildOverlayVisible
import com.nuvio.tv.ui.theme.NuvioMotion
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.dpadVerticalFastScroll
import com.nuvio.tv.ui.util.localizedGenreLabel
import com.nuvio.tv.ui.util.recompositionHighlighter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

private enum class RestoreTarget {
    HERO,
    EPISODE,
    CAST_MEMBER,
    MORE_LIKE_THIS,
    TRAILER,
    COLLECTION,
    COMPANY_OR_NETWORK
}

/** Room over the block that has the focus. */
private val PAGE_ROOM = 14.dp

/** Free under the last block. */
private val PAGE_END = 28.dp

/** Added to the veil once the page has moved on from the synopsis. */
private const val VEIL_FURTHER_DOWN = 0.14f

internal data class DetailReturnEpisodeFocusRequest(
    val season: Int?,
    val episode: Int?
)

private fun resolveDetailReturnEpisodeFocusTarget(
    meta: Meta,
    request: DetailReturnEpisodeFocusRequest?
): Video? {
    val requestedSeason = request?.season ?: return null
    val requestedEpisode = request.episode ?: return null

    val orderedEpisodes = meta.videos
        .filter { it.season != null && it.episode != null }
        .sortedWith(compareBy({ it.season }, { it.episode }))
    if (orderedEpisodes.isEmpty()) return null

    val matchedIndex = orderedEpisodes.indexOfFirst {
        it.season == requestedSeason && it.episode == requestedEpisode
    }
    if (matchedIndex < 0) return null

    return orderedEpisodes[matchedIndex]
}

private data class SeasonEpisodes(val season: Int, val episodes: List<Video>)

internal fun resolveVisibleEpisodeRestoreId(
    requestedId: String?,
    episodesForSeason: List<Video>,
    nextVideoId: String?
): String? {
    requestedId?.let { id ->
        if (episodesForSeason.any { it.id == id }) return id
    }
    nextVideoId?.let { id ->
        if (episodesForSeason.any { it.id == id }) return id
    }
    return episodesForSeason.firstOrNull()?.id
}

internal fun resolveReturnFocusSeason(
    playedSeason: Int?,
    selectedSeason: Int,
    nextSeason: Int?,
    availableSeasons: Collection<Int>,
    hasWaitedForSeasonAdvance: Boolean = false
): Int? {
    val next = nextSeason?.takeIf { it in availableSeasons }
    val played = playedSeason?.takeIf { it in availableSeasons }
    val selected = selectedSeason.takeIf { it in availableSeasons }
    return when {
        next != null && played != null && next > played -> next
        hasWaitedForSeasonAdvance &&
            selected != null &&
            played != null &&
            selected > played -> selected
        played != null -> played
        next != null -> next
        else -> selected
    }
}

internal fun isLastEpisodeOfSeason(
    allVideos: List<Video>,
    season: Int?,
    episode: Int?
): Boolean {
    if (season == null || episode == null) return false
    val lastEpisode = allVideos
        .filter { it.season == season }
        .mapNotNull { it.episode }
        .maxOrNull() ?: return false
    return episode >= lastEpisode
}

internal fun hasLaterAvailableSeason(
    playedSeason: Int?,
    availableSeasons: Collection<Int>
): Boolean = playedSeason != null && availableSeasons.any { it > playedSeason }

internal fun shouldWaitForReturnFocusSeasonAdvance(
    playedSeason: Int?,
    playedEpisode: Int?,
    nextSeason: Int?,
    allVideos: List<Video>,
    availableSeasons: Collection<Int>
): Boolean {
    if (!isLastEpisodeOfSeason(allVideos, playedSeason, playedEpisode)) return false
    if (!hasLaterAvailableSeason(playedSeason, availableSeasons)) return false
    return nextSeason == null || (playedSeason != null && nextSeason <= playedSeason)
}

internal sealed class ReturnFocusStep {
    data object WaitForSeasonAdvance : ReturnFocusStep()
    data class SelectSeason(val season: Int) : ReturnFocusStep()
    data class RestoreEpisode(val episodeId: String, val consumeRequest: Boolean) : ReturnFocusStep()
    data object Idle : ReturnFocusStep()
}

internal fun resolveImmediateNextEpisodeId(
    allVideos: List<Video>,
    fromEpisodeId: String?,
    nextVideoId: String?
): String? {
    if (fromEpisodeId == null || nextVideoId == null || fromEpisodeId == nextVideoId) return null
    val ordered = allVideos
        .filter { it.season != null && it.episode != null }
        .sortedWith(compareBy({ it.season }, { it.episode }))
    val index = ordered.indexOfFirst { it.id == fromEpisodeId }
    if (index < 0 || index + 1 >= ordered.size) return null
    return ordered[index + 1].id.takeIf { it == nextVideoId }
}

internal fun resolveReturnFocusStep(
    playedSeason: Int?,
    playedEpisode: Int?,
    selectedSeason: Int,
    nextSeason: Int?,
    availableSeasons: Collection<Int>,
    allVideos: List<Video>,
    requestedEpisodeId: String?,
    episodesForSeason: List<Video>,
    nextVideoId: String?,
    alreadyRestoredId: String?,
    hasWaitedForSeasonAdvance: Boolean
): ReturnFocusStep {
    val advancedNextId = resolveImmediateNextEpisodeId(
        allVideos = allVideos,
        fromEpisodeId = requestedEpisodeId,
        nextVideoId = nextVideoId
    )
    val focusEpisodeId = advancedNextId ?: requestedEpisodeId
    val focusVideo = focusEpisodeId?.let { id -> allVideos.firstOrNull { it.id == id } }
    val focusSeason = focusVideo?.season ?: playedSeason
    val focusEpisode = focusVideo?.episode ?: playedEpisode

    val waitingForAdvance = advancedNextId == null &&
        shouldWaitForReturnFocusSeasonAdvance(
            playedSeason = playedSeason,
            playedEpisode = playedEpisode,
            nextSeason = nextSeason,
            allVideos = allVideos,
            availableSeasons = availableSeasons
        )
    val bingeAheadOfProgress = nextSeason != null &&
        playedSeason != null &&
        nextSeason < playedSeason
    if (waitingForAdvance && !hasWaitedForSeasonAdvance && !bingeAheadOfProgress) {
        return ReturnFocusStep.WaitForSeasonAdvance
    }

    val exitIsFinale = isLastEpisodeOfSeason(allVideos, focusSeason, focusEpisode)
    val seasonToShow = when {
        advancedNextId != null ->
            focusSeason?.takeIf { it in availableSeasons }
        requestedEpisodeId != null && !exitIsFinale ->
            playedSeason?.takeIf { it in availableSeasons }
                ?: resolveReturnFocusSeason(
                    playedSeason = playedSeason,
                    selectedSeason = selectedSeason,
                    nextSeason = nextSeason,
                    availableSeasons = availableSeasons,
                    hasWaitedForSeasonAdvance = hasWaitedForSeasonAdvance
                )
        else -> resolveReturnFocusSeason(
            playedSeason = playedSeason,
            selectedSeason = selectedSeason,
            nextSeason = nextSeason,
            availableSeasons = availableSeasons,
            hasWaitedForSeasonAdvance = hasWaitedForSeasonAdvance
        )
    }
    if (seasonToShow != null && seasonToShow != selectedSeason) {
        return ReturnFocusStep.SelectSeason(seasonToShow)
    }

    val restoreEpisodeId = resolveVisibleEpisodeRestoreId(
        requestedId = focusEpisodeId,
        episodesForSeason = episodesForSeason,
        nextVideoId = nextVideoId
    ) ?: return ReturnFocusStep.Idle

    if (restoreEpisodeId == alreadyRestoredId) {
        return ReturnFocusStep.Idle
    }

    return ReturnFocusStep.RestoreEpisode(
        episodeId = restoreEpisodeId,
        consumeRequest = !waitingForAdvance || bingeAheadOfProgress
    )
}

private const val RETURN_FOCUS_SEASON_ADVANCE_WAIT_MS = 400L

private const val USER_INTERACTION_DISPATCH_DEBOUNCE_MS = 120L


private fun formatDetailYearRange(releaseInfo: String?): String? {
    if (releaseInfo.isNullOrBlank()) return null
    return releaseInfo.trim()
}

private fun applyDither(bmp: android.graphics.Bitmap) {
    val pixels = IntArray(bmp.width * bmp.height)
    bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
    val rng = java.util.Random(0)
    for (i in pixels.indices) {
        val p = pixels[i]
        val a = (p ushr 24) and 0xFF
        val r = (p ushr 16) and 0xFF
        val g = (p ushr 8) and 0xFF
        val b = p and 0xFF
        val noise = rng.nextInt(3) - 1
        pixels[i] = ((a shl 24) or
            ((r + noise).coerceIn(0, 255) shl 16) or
            ((g + noise).coerceIn(0, 255) shl 8) or
            (b + noise).coerceIn(0, 255))
    }
    bmp.setPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun MetaDetailsScreen(
    viewModel: MetaDetailsViewModel = hiltViewModel(),
    returnFocusSeason: Int? = null,
    returnFocusEpisode: Int? = null,
    heroRestoreToken: Int = 0,
    heroBackdropUrl: String? = null,
    playOnLoad: Boolean = false,
    playOnLoadManually: Boolean = false,
    onBackPress: () -> Unit,
    onReturnFocusConsumed: () -> Unit = {},
    onNavigateToCastDetail: (personId: Int, personName: String, preferCrew: Boolean) -> Unit = { _, _, _ -> },
    onNavigateToTmdbEntityBrowse: (entityKind: String, entityId: Int, entityName: String, sourceType: String) -> Unit = { _, _, _, _ -> },
    onNavigateToDetail: (itemId: String, itemType: String, addonBaseUrl: String?) -> Unit = { _, _, _ -> },
    onPlayClick: (
        videoId: String,
        contentType: String,
        contentId: String,
        title: String,
        poster: String?,
        backdrop: String?,
        logo: String?,
        season: Int?,
        episode: Int?,
        episodeName: String?,
        genres: String?,
        year: String?,
        runtime: Int?,
        contentLanguage: String?
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onPlayManuallyClick: (
        videoId: String,
        contentType: String,
        contentId: String,
        title: String,
        poster: String?,
        backdrop: String?,
        logo: String?,
        season: Int?,
        episode: Int?,
        episodeName: String?,
        genres: String?,
        year: String?,
        runtime: Int?,
        contentLanguage: String?
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onPlayStartFromBeginningClick: (
        videoId: String,
        contentType: String,
        contentId: String,
        title: String,
        poster: String?,
        backdrop: String?,
        logo: String?,
        season: Int?,
        episode: Int?,
        episodeName: String?,
        genres: String?,
        year: String?,
        runtime: Int?,
        contentLanguage: String?
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
) {
    val playbackAvailability = LocalPlaybackAvailability.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val posterCardCornerRadiusDp by viewModel.posterCardCornerRadiusDp.collectAsStateWithLifecycle()
    val effectiveAutoplayEnabled by viewModel.effectiveAutoplayEnabled.collectAsStateWithLifecycle(
        initialValue = false
    )
    val selectedComment = uiState.selectedComment
    var commentOverlayDirection by remember { mutableIntStateOf(0) }
    var restorePlayFocusAfterTrailerBackToken by rememberSaveable { mutableIntStateOf(0) }
    var restoreSharedTrailerFocusToken by rememberSaveable { mutableIntStateOf(0) }
    var isTrailerPaused by remember { mutableStateOf(false) }
    val playOnLoadConsumed = rememberSaveable { mutableStateOf(false) }
    val playOnLoadHandoffDispatched = rememberSaveable { mutableStateOf(false) }
    val playOnLoadReturnObserved = rememberSaveable { mutableStateOf(false) }
    val suppressInitialPlayOnLoadContent = playOnLoad && !playOnLoadReturnObserved.value
    val playOnLoadReturnContentReady = !uiState.isLoading && uiState.meta != null
    var playOnLoadReturnRevealRequested by remember(playOnLoad) { mutableStateOf(!playOnLoad) }
    var playOnLoadReturnContentRevealed by remember(playOnLoad) { mutableStateOf(!playOnLoad) }

    LaunchedEffect(playOnLoad, playOnLoadReturnObserved.value, playOnLoadReturnContentReady) {
        if (!playOnLoad || (playOnLoadReturnObserved.value && playOnLoadReturnContentReady)) {
            playOnLoadReturnRevealRequested = true
        }
    }
    val playOnLoadReturnContentAlpha by animateFloatAsState(
        targetValue = if (playOnLoadReturnRevealRequested) 1f else 0f,
        animationSpec = NuvioMotion.mediumTween(),
        label = "playOnLoadReturnContentAlpha",
        finishedListener = { playOnLoadReturnContentRevealed = it == 1f }
    )

    val childOverlayVisible = LocalDetailChildOverlayVisible.current
    BackHandler(enabled = !childOverlayVisible) {
        if (selectedComment != null) {
            commentOverlayDirection = 0
            viewModel.onEvent(MetaDetailsEvent.OnDismissCommentOverlay)
        } else if (uiState.isSharedTrailerOverlayVisible) {
            restoreSharedTrailerFocusToken += 1
            viewModel.onEvent(MetaDetailsEvent.OnDismissSharedTrailer)
        } else if (uiState.isTrailerPlaying) {
            restorePlayFocusAfterTrailerBackToken += 1
            isTrailerPaused = false
            viewModel.onEvent(MetaDetailsEvent.OnTrailerBackPress)
        } else {
            onBackPress()
        }
    }

    val currentIsTrailerPlaying by rememberUpdatedState(uiState.isTrailerPlaying)
    val currentShowTrailerControls by rememberUpdatedState(uiState.showTrailerControls)
    val trailerControllerFocusRequester = remember { FocusRequester() }
    var trailerSeekOverlayVisible by remember { mutableStateOf(false) }
    val trailerSeekOverlayState = remember { TrailerSeekOverlayState() }
    var trailerSeekToken by remember { mutableIntStateOf(0) }
    var trailerSeekDeltaMs by remember { mutableLongStateOf(0L) }
    var lastUserInteractionDispatchMs by remember { mutableLongStateOf(0L) }
    val onTrailerProgressChanged = remember(trailerSeekOverlayState) {
        { position: Long, duration: Long ->
            trailerSeekOverlayState.positionMs = position
            trailerSeekOverlayState.durationMs = duration
        }
    }

    LaunchedEffect(uiState.isTrailerPlaying, uiState.showTrailerControls) {
        if (uiState.isTrailerPlaying && uiState.showTrailerControls) {
            trailerControllerFocusRequester.requestFocusAfterFrames()
        }
    }

    val ratingViewModel: RatingViewModel = hiltViewModel()
    val ratingContext = LocalContext.current
    LaunchedEffect(ratingViewModel) {
        ratingViewModel.results.collect { result ->
            val message = when {
                !result.saved -> ratingContext.getString(
                    R.string.rating_failed,
                    result.provider?.let { ratingContext.getString(trackingProviderNameRes(it)) }.orEmpty()
                )
                result.removed -> ratingContext.getString(R.string.rating_removed)
                else -> ratingContext.getString(R.string.rating_saved)
            }
            viewModel.onEvent(MetaDetailsEvent.OnShowMessage(message, isError = !result.saved))
        }
    }

    LaunchedEffect(uiState.userMessage) {
        if (uiState.userMessage != null) {
            delay(2500)
            viewModel.onEvent(MetaDetailsEvent.OnClearMessage)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        if (
            playOnLoad &&
            playOnLoadHandoffDispatched.value &&
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        ) {
            playOnLoadReturnObserved.value = true
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.onEvent(MetaDetailsEvent.OnLifecyclePause)
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (playOnLoad && playOnLoadHandoffDispatched.value) {
                        playOnLoadReturnObserved.value = true
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val rootBackgroundTrailerController = LocalBackgroundTrailerController.current
    val rootBackgroundColor = NuvioTheme.colors.Background
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val ownTrailerRendering = (uiState.isTrailerPlaying || uiState.isBackgroundTrailerPlaying) &&
                    rootBackgroundTrailerController?.isRendering(uiState.trailerUrl) == true
                if (!ownTrailerRendering) drawRect(rootBackgroundColor)
            }
            .onPreviewKeyEvent { keyEvent ->
                if (currentIsTrailerPlaying) {
                    if (currentShowTrailerControls) {
                        if (keyEvent.nativeKeyEvent.action != KeyEvent.ACTION_DOWN) {
                            return@onPreviewKeyEvent false
                        }
                        when (keyEvent.nativeKeyEvent.keyCode) {
                            KeyEvent.KEYCODE_DPAD_CENTER,
                            KeyEvent.KEYCODE_ENTER,
                            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                isTrailerPaused = !isTrailerPaused
                                trailerSeekOverlayVisible = true
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                isTrailerPaused = !isTrailerPaused
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                isTrailerPaused = true
                                true
                            }
                            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                isTrailerPaused = false
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_UP -> {
                                trailerSeekOverlayVisible = true
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_DOWN -> {
                                trailerSeekOverlayVisible = false
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_LEFT -> {
                                val repeatCount = keyEvent.nativeKeyEvent.repeatCount
                                val delta = when {
                                    repeatCount >= 12 -> -12_000L
                                    repeatCount >= 6 -> -8_000L
                                    repeatCount >= 2 -> -5_000L
                                    else -> -3_000L
                                }
                                trailerSeekDeltaMs = delta
                                trailerSeekToken += 1
                                trailerSeekOverlayVisible = true
                                true
                            }
                            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                val repeatCount = keyEvent.nativeKeyEvent.repeatCount
                                val delta = when {
                                    repeatCount >= 12 -> 12_000L
                                    repeatCount >= 6 -> 8_000L
                                    repeatCount >= 2 -> 5_000L
                                    else -> 3_000L
                                }
                                trailerSeekDeltaMs = delta
                                trailerSeekToken += 1
                                trailerSeekOverlayVisible = true
                                true
                            }
                            else -> false
                        }
                    }
                    // During auto trailer preview, consume all keys except back/ESC so content doesn't scroll.
                    val keyCode = keyEvent.nativeKeyEvent.keyCode
                    return@onPreviewKeyEvent keyCode != KeyEvent.KEYCODE_BACK &&
                            keyCode != KeyEvent.KEYCODE_ESCAPE
                }
                if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    val nativeEvent = keyEvent.nativeKeyEvent
                    val shouldDispatch =
                        nativeEvent.repeatCount == 0 &&
                            (nativeEvent.eventTime - lastUserInteractionDispatchMs) >=
                            USER_INTERACTION_DISPATCH_DEBOUNCE_MS
                    if (shouldDispatch) {
                        lastUserInteractionDispatchMs = nativeEvent.eventTime
                        viewModel.onEvent(MetaDetailsEvent.OnUserInteraction)
                    }
                }
                false
            }
    ) {
        when {
            uiState.isLoading -> {
                val loadingTrailerUrl = uiState.trailerUrl?.takeIf {
                    uiState.isTrailerPlaying || uiState.isBackgroundTrailerPlaying
                }
                if (rootBackgroundTrailerController != null) {
                    val loadingTrailerOwner = remember { "details_loading_${System.identityHashCode(Any())}" }
                    BackgroundTrailerRequestEffect(
                        controller = rootBackgroundTrailerController,
                        owner = loadingTrailerOwner,
                        request = loadingTrailerUrl?.let { url ->
                            BackgroundTrailerRequest(
                                videoUrl = url,
                                audioUrl = uiState.trailerAudioUrl,
                                isPaused = isTrailerPaused,
                                cropToFill = uiState.isBackgroundTrailerPlaying,
                                autoCropLetterbox = uiState.isBackgroundTrailerPlaying,
                                onEnded = { viewModel.onEvent(MetaDetailsEvent.OnTrailerEnded) }
                            )
                        }
                    )
                }
                val loadingTrailerRendering = loadingTrailerUrl != null &&
                    rootBackgroundTrailerController?.isRendering(loadingTrailerUrl) == true
                val loadingBackdropAlpha = animateFloatAsState(
                    targetValue = if (loadingTrailerRendering) 0f else 1f,
                    animationSpec = tween(durationMillis = 800),
                    label = "loadingBackdropFade"
                )
                if (playOnLoad && !playOnLoadReturnContentRevealed) {
                    PlaybackHandoffBackdrop(backdropUrl = heroBackdropUrl)
                } else {
                    DetailBackdrop(
                        url = heroBackdropUrl,
                        seedUrl = heroBackdropUrl,
                        pictureAlpha = { loadingBackdropAlpha.value }
                    )
                    if (!(uiState.isTrailerPlaying && loadingTrailerRendering)) {
                        DetailLoading()
                    }
                }
            }
            uiState.error != null -> {
                ErrorState(
                    message = uiState.error ?: stringResource(R.string.error_generic),
                    onRetry = { viewModel.onEvent(MetaDetailsEvent.OnRetry) }
                )
            }
            uiState.meta != null -> {
                val loadedMeta = uiState.meta!!
                // Read here, so the logo, backdrop and poster the user picks show as soon as they are picked.
                val chosenArtwork = ArtworkChoices.of(loadedMeta.id, loadedMeta.imdbId)
                val meta = remember(loadedMeta, chosenArtwork) { loadedMeta.withChosenArtwork() }
                val context = LocalContext.current
                val genresString = remember(meta.genres) {
                    meta.genres.takeIf { it.isNotEmpty() }
                        ?.joinToString(" • ") { localizedGenreLabel(context, it) }
                }
                val yearString = remember(meta.releaseInfo) {
                    formatDetailYearRange(meta.releaseInfo)
                }
                val playEpisode: (Video) -> Unit = playEpisode@{ video ->
                    if (!playbackAvailability.canStream(meta.apiType, video.id, meta.id, video)) {
                        Toast.makeText(context, R.string.playback_unavailable_message, Toast.LENGTH_SHORT).show()
                        return@playEpisode
                    }
                    onPlayClick(
                        video.id,
                        meta.apiType,
                        meta.id,
                        meta.name,
                        video.thumbnail ?: meta.poster,
                        meta.backdropUrl,
                        meta.logo,
                        video.season,
                        video.episode,
                        video.title,
                        null,
                        null,
                        video.runtime,
                        meta.resolveContentLanguage()
                    )
                }
                val playEpisodeManually: (Video) -> Unit = playEpisodeManually@{ video ->
                    if (!playbackAvailability.canStream(meta.apiType, video.id, meta.id, video)) {
                        Toast.makeText(context, R.string.playback_unavailable_message, Toast.LENGTH_SHORT).show()
                        return@playEpisodeManually
                    }
                    onPlayManuallyClick(
                        video.id,
                        meta.apiType,
                        meta.id,
                        meta.name,
                        video.thumbnail ?: meta.poster,
                        meta.backdropUrl,
                        meta.logo,
                        video.season,
                        video.episode,
                        video.title,
                        null,
                        null,
                        video.runtime,
                        meta.resolveContentLanguage()
                    )
                }
                val playTitle: (String) -> Unit = playTitle@{ videoId ->
                    if (!playbackAvailability.canStream(meta.apiType, videoId, meta.id)) {
                        Toast.makeText(context, R.string.playback_unavailable_message, Toast.LENGTH_SHORT).show()
                        return@playTitle
                    }
                    onPlayClick(
                        videoId,
                        meta.apiType,
                        meta.id,
                        meta.name,
                        meta.poster,
                        meta.backdropUrl,
                        meta.logo,
                        null,
                        null,
                        null,
                        genresString,
                        yearString,
                        null,
                        meta.resolveContentLanguage()
                    )
                }
                val playTitleManually: (String) -> Unit = playTitleManually@{ videoId ->
                    if (!playbackAvailability.canStream(meta.apiType, videoId, meta.id)) {
                        Toast.makeText(context, R.string.playback_unavailable_message, Toast.LENGTH_SHORT).show()
                        return@playTitleManually
                    }
                    onPlayManuallyClick(
                        videoId,
                        meta.apiType,
                        meta.id,
                        meta.name,
                        meta.poster,
                        meta.backdropUrl,
                        meta.logo,
                        null,
                        null,
                        null,
                        genresString,
                        yearString,
                        null,
                        meta.resolveContentLanguage()
                    )
                }
                val isSeries = remember(meta.type, meta.videos) {
                    meta.type == ContentType.SERIES || meta.videos.isNotEmpty()
                }
                val playOnLoadVideo = remember(meta, uiState.nextToWatch, uiState.episodesForSeason) {
                    resolveHeroPlaybackVideo(
                        meta = meta,
                        nextToWatch = uiState.nextToWatch,
                        episodesForSeason = uiState.episodesForSeason
                    )
                }

                LaunchedEffect(
                    playOnLoad,
                    playOnLoadManually,
                    playOnLoadConsumed.value,
                    isSeries,
                    uiState.nextToWatch,
                    playOnLoadVideo?.id,
                    playbackAvailability
                ) {
                    if (!playOnLoad || playOnLoadConsumed.value || (isSeries && uiState.nextToWatch == null)) {
                        return@LaunchedEffect
                    }
                    if (!playbackAvailability.isLoaded) return@LaunchedEffect
                    playOnLoadConsumed.value = true
                    if (uiState.shufflePoolEmpty) {
                        playOnLoadReturnObserved.value = true
                        return@LaunchedEffect
                    }
                    if (!playbackAvailability.canStream(meta.apiType, playOnLoadVideo?.id ?: meta.id, meta.id, playOnLoadVideo)) {
                        playOnLoadReturnObserved.value = true
                        Toast.makeText(context, R.string.playback_unavailable_message, Toast.LENGTH_SHORT).show()
                        return@LaunchedEffect
                    }
                    playOnLoadHandoffDispatched.value = true
                    if (playOnLoadVideo != null) {
                        if (playOnLoadManually) {
                            playEpisodeManually(playOnLoadVideo)
                        } else {
                            playEpisode(playOnLoadVideo)
                        }
                    } else if (playOnLoadManually) {
                        playTitleManually(meta.id)
                    } else {
                        playTitle(meta.id)
                    }
                }

                if (suppressInitialPlayOnLoadContent) {
                    PlaybackHandoffBackdrop(backdropUrl = heroBackdropUrl ?: meta.backdropUrl)
                    return@Box
                }
                if (playOnLoad && !playOnLoadReturnContentRevealed) {
                    PlaybackHandoffBackdrop(backdropUrl = heroBackdropUrl ?: meta.backdropUrl)
                }
                MetaDetailsContent(
                    modifier = Modifier.graphicsLayer {
                        alpha = playOnLoadReturnContentAlpha
                    },
                    drawBackground = playOnLoad && !playOnLoadReturnContentRevealed,
                    heroBackdropUrl = heroBackdropUrl,
                    meta = meta,
                    detailReturnEpisodeFocusRequest = DetailReturnEpisodeFocusRequest(
                        season = returnFocusSeason,
                        episode = returnFocusEpisode
                    ),
                    onDetailReturnEpisodeFocusConsumed = onReturnFocusConsumed,
                    lastFocusedEpisodeIdBySeason = viewModel.lastFocusedEpisodeIdBySeason,
                    heroRestoreToken = heroRestoreToken,
                    seasons = uiState.seasons,
                    selectedSeason = uiState.selectedSeason,
                    episodesForSeason = uiState.episodesForSeason,
                    isInLibrary = uiState.isInLibrary,
                    librarySourceMode = uiState.librarySourceMode,
                    nextToWatch = uiState.nextToWatch,
                    episodeProgressMap = uiState.episodeProgressMap,
                    watchedEpisodes = uiState.watchedEpisodes,
                    rewatchEpisodes = uiState.rewatchEpisodes,
                    episodeWatchedPendingKeys = uiState.episodeWatchedPendingKeys,
                    blurUnwatchedEpisodes = uiState.blurUnwatchedEpisodes,
                    seasonPostersEnabled = uiState.seasonPostersEnabled,
                    randomEpisodeEnabled = uiState.randomEpisodeEnabled,
                    episodeShuffle = uiState.episodeShuffle,
                    shufflePoolEmpty = uiState.shufflePoolEmpty,
                    onEpisodeShuffleChange = viewModel::setEpisodeShuffle,
                    episodeOptionsOverlayStyle = uiState.episodeOptionsOverlayStyle,
                    showFullReleaseDate = uiState.showFullReleaseDate,
                    overallRatingsVisibility = uiState.overallRatingsVisibility,
                    detailImdbRatingsVisibility = uiState.detailImdbRatingsVisibility,
                    isMovieWatched = uiState.isMovieWatched,
                    isMovieWatchedPending = uiState.isMovieWatchedPending,
                    moreLikeThis = uiState.moreLikeThis,
                    moreLikeThisSource = uiState.moreLikeThisSource,
                    posterCardCornerRadiusDp = posterCardCornerRadiusDp,
                    collection = uiState.collection,
                    collectionName = uiState.collectionName,
                    relatedWatchedStatus = uiState.relatedWatchedStatus,
                    episodeImdbRatings = uiState.episodeImdbRatings,
                    isEpisodeRatingsLoading = uiState.isEpisodeRatingsLoading,
                    episodeRatingsError = uiState.episodeRatingsError,
                    mdbListRatings = uiState.mdbListRatings,
                    mdbListRatingOrder = uiState.mdbListRatingOrder,
                    isMdbListRatingsActive = uiState.isMdbListRatingsActive,
                    tmdbRating = uiState.tmdbRating,
                    comments = uiState.comments,
                    commentsCurrentPage = uiState.commentsCurrentPage,
                    commentsPageCount = uiState.commentsPageCount,
                    isCommentsLoading = uiState.isCommentsLoading,
                    isCommentsLoadingMore = uiState.isCommentsLoadingMore,
                    commentsError = uiState.commentsError,
                    shouldShowCommentsSection = uiState.shouldShowCommentsSection,
                    commentsMode = uiState.commentsMode,
                    commentsEpisodeTarget = uiState.commentsEpisodeTarget,
                    selectedComment = uiState.selectedComment,
                    onSeasonSelected = { viewModel.onEvent(MetaDetailsEvent.OnSeasonSelected(it)) },
                    onEpisodeClick = playEpisode,
                    onEpisodeManualPlayClick = playEpisodeManually,
                    onPlayClick = playTitle,
                    onPlayManuallyClick = playTitleManually,
                    onEpisodeStartFromBeginningClick = onEpisodeStartFromBeginningClick@{ video ->
                        if (!playbackAvailability.canStream(meta.apiType, video.id, meta.id, video)) {
                            Toast.makeText(context, R.string.playback_unavailable_message, Toast.LENGTH_SHORT).show()
                            return@onEpisodeStartFromBeginningClick
                        }
                        onPlayStartFromBeginningClick(
                            video.id,
                            meta.apiType,
                            meta.id,
                            meta.name,
                            video.thumbnail ?: meta.poster,
                            meta.backdropUrl,
                            meta.logo,
                            video.season,
                            video.episode,
                            video.title,
                            null,
                            null,
                            video.runtime,
                            meta.resolveContentLanguage()
                        )
                    },
                    onPlayStartFromBeginningClick = onPlayStartFromBeginningClick@{ videoId ->
                        if (!playbackAvailability.canStream(meta.apiType, videoId, meta.id)) {
                            Toast.makeText(context, R.string.playback_unavailable_message, Toast.LENGTH_SHORT).show()
                            return@onPlayStartFromBeginningClick
                        }
                        onPlayStartFromBeginningClick(
                            videoId,
                            meta.apiType,
                            meta.id,
                            meta.name,
                            meta.poster,
                            meta.backdropUrl,
                            meta.logo,
                            null,
                            null,
                            null,
                            genresString,
                            yearString,
                            null,
                            meta.resolveContentLanguage()
                        )
                    },
                    showManualPlayOption = effectiveAutoplayEnabled,
                    onPlayButtonFocused = { viewModel.onEvent(MetaDetailsEvent.OnPlayButtonFocused) },
                    onToggleLibrary = { viewModel.onEvent(MetaDetailsEvent.OnToggleLibrary) },
                    onLibraryLongPress = { viewModel.onEvent(MetaDetailsEvent.OnLibraryLongPress) },
                    onToggleMovieWatched = { viewModel.onEvent(MetaDetailsEvent.OnToggleMovieWatched) },
                    onToggleEpisodeWatched = { video ->
                        viewModel.onEvent(MetaDetailsEvent.OnToggleEpisodeWatched(video))
                    },
                    onMarkEpisodeRewatched = { video ->
                        viewModel.onEvent(MetaDetailsEvent.OnMarkEpisodeRewatched(video))
                    },
                    onUnmarkEpisodeRewatched = { video ->
                        viewModel.onEvent(MetaDetailsEvent.OnUnmarkEpisodeRewatched(video))
                    },
                    onMarkSeasonWatched = { season ->
                        viewModel.onEvent(MetaDetailsEvent.OnMarkSeasonWatched(season))
                    },
                    onMarkSeasonUnwatched = { season ->
                        viewModel.onEvent(MetaDetailsEvent.OnMarkSeasonUnwatched(season))
                    },
                    onMarkPreviousEpisodesWatched = { video ->
                        viewModel.onEvent(MetaDetailsEvent.OnMarkPreviousEpisodesWatched(video))
                    },
                    onMarkPreviousSeasonsWatched = { season ->
                        viewModel.onEvent(MetaDetailsEvent.OnMarkPreviousSeasonsWatched(season))
                    },
                    isSeasonFullyWatched = { season ->
                        viewModel.isSeasonFullyWatched(season)
                    },
                    trailerUrl = uiState.trailerUrl,
                    trailerAudioUrl = uiState.trailerAudioUrl,
                    isTrailerPlaying = uiState.isTrailerPlaying,
                    isBackgroundTrailerPlaying = uiState.isBackgroundTrailerPlaying,
                    pauseBackgroundTrailerOnScroll = uiState.pauseBackgroundTrailerOnScroll,
                    isTrailerPaused = isTrailerPaused,
                    showTrailerControls = uiState.showTrailerControls,
                    hideLogoDuringTrailer = uiState.hideLogoDuringTrailer,
                    trailerButtonEnabled = uiState.trailerButtonEnabled,
                    isSharedTrailerOverlayVisible = uiState.isSharedTrailerOverlayVisible,
                    isSharedTrailerLoading = uiState.isSharedTrailerLoading,
                    sharedTrailerUrl = uiState.sharedTrailerUrl,
                    sharedTrailerAudioUrl = uiState.sharedTrailerAudioUrl,
                    sharedTrailerErrorMessage = uiState.sharedTrailerErrorMessage,
                    selectedSharedTrailer = uiState.selectedSharedTrailer,
                    trailerSeekToken = trailerSeekToken,
                    trailerSeekDeltaMs = trailerSeekDeltaMs,
                    onTrailerControlKey = { keyCode, action, repeatCount ->
                        if (!uiState.showTrailerControls || !uiState.isTrailerPlaying) {
                            false
                        } else if (action != KeyEvent.ACTION_DOWN) {
                            false
                        } else {
                            val seekStepMs = when {
                                repeatCount >= 12 -> 12_000L
                                repeatCount >= 6 -> 8_000L
                                repeatCount >= 2 -> 5_000L
                                else -> 3_000L
                            }
                            when (keyCode) {
                                KeyEvent.KEYCODE_DPAD_CENTER,
                                KeyEvent.KEYCODE_ENTER,
                                KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                    isTrailerPaused = !isTrailerPaused
                                    trailerSeekOverlayVisible = true
                                    true
                                }
                                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                    isTrailerPaused = !isTrailerPaused
                                    true
                                }
                                KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                    isTrailerPaused = true
                                    true
                                }
                                KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                    isTrailerPaused = false
                                    true
                                }
                                KeyEvent.KEYCODE_DPAD_UP -> {
                                    trailerSeekOverlayVisible = true
                                    true
                                }
                                KeyEvent.KEYCODE_DPAD_DOWN -> {
                                    trailerSeekOverlayVisible = false
                                    true
                                }
                                KeyEvent.KEYCODE_DPAD_LEFT -> {
                                    trailerSeekDeltaMs = -seekStepMs
                                    trailerSeekToken += 1
                                    trailerSeekOverlayVisible = true
                                    true
                                }
                                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                    trailerSeekDeltaMs = seekStepMs
                                    trailerSeekToken += 1
                                    trailerSeekOverlayVisible = true
                                    true
                                }
                                else -> false
                            }
                        }
                    },
                    onTrailerProgressChanged = onTrailerProgressChanged,
                    onTrailerEnded = {
                        restorePlayFocusAfterTrailerBackToken += 1
                        isTrailerPaused = false
                        viewModel.onEvent(MetaDetailsEvent.OnTrailerEnded)
                    },
                    onTrailerButtonClick = { viewModel.onEvent(MetaDetailsEvent.OnTrailerButtonClick) },
                    onSharedTrailerSelected = { viewModel.onEvent(MetaDetailsEvent.OnSharedTrailerSelected(it)) },
                    onDismissSharedTrailer = { viewModel.onEvent(MetaDetailsEvent.OnDismissSharedTrailer) },
                    onRetrySharedTrailer = { viewModel.onEvent(MetaDetailsEvent.OnRetrySharedTrailer) },
                    onRetryComments = { viewModel.onEvent(MetaDetailsEvent.OnRetryComments) },
                    onLoadMoreComments = { viewModel.onEvent(MetaDetailsEvent.OnLoadMoreComments) },
                    onCommentsModeSelected = { viewModel.onEvent(MetaDetailsEvent.OnCommentsModeSelected(it)) },
                    onCommentsEpisodeSelected = { viewModel.onEvent(MetaDetailsEvent.OnCommentsEpisodeSelected(it)) },
                    onCommentClick = {
                        commentOverlayDirection = 0
                        viewModel.onEvent(MetaDetailsEvent.OnCommentSelected(it))
                    },
                    onShowPreviousComment = {
                        commentOverlayDirection = -1
                        viewModel.onEvent(MetaDetailsEvent.OnAdvanceCommentOverlay(direction = -1))
                    },
                    onShowNextComment = {
                        commentOverlayDirection = 1
                        viewModel.onEvent(MetaDetailsEvent.OnAdvanceCommentOverlay(direction = 1))
                    },
                    onDismissCommentOverlay = {
                        commentOverlayDirection = 0
                        viewModel.onEvent(MetaDetailsEvent.OnDismissCommentOverlay)
                    },
                    commentOverlayDirection = commentOverlayDirection,
                    restorePlayFocusAfterTrailerBackToken = restorePlayFocusAfterTrailerBackToken,
                    restoreSharedTrailerFocusToken = restoreSharedTrailerFocusToken,
                    onSharedTrailerFocusRestored = { restoreSharedTrailerFocusToken = 0 },
                    onNavigateToCastDetail = onNavigateToCastDetail,
                    onNavigateToTmdbEntityBrowse = onNavigateToTmdbEntityBrowse,
                    onNavigateToDetail = onNavigateToDetail,
                    onPosterLongPress = { item -> viewModel.posterOptions.show(item, null) },
                    onChooseArtwork = { ArtworkPicker.open(loadedMeta.artworkTarget()) }
                )
            }
        }

        if (uiState.showListPicker) {
            val nuvioListTab = LibraryListTab(
                key = LOCAL_LIBRARY_LIST_KEY,
                title = stringResource(R.string.trakt_library_source_nuvio),
                type = LibraryListTab.Type.WATCHLIST
            )
            val contentType = uiState.meta?.apiType?.lowercase().orEmpty()
            val providerTabs = uiState.libraryListTabs.filter { tab ->
                tab.supportsMembershipFor(contentType)
            }
            val combinedTabs = listOf(nuvioListTab) + providerTabs
            PosterListPickerDialog(
                title = uiState.meta?.name ?: stringResource(R.string.detail_lists_fallback),
                tabs = combinedTabs,
                membership = uiState.pickerMembership,
                isPending = uiState.pickerPending,
                error = uiState.pickerError,
                onToggle = { key ->
                    viewModel.onEvent(MetaDetailsEvent.OnPickerMembershipToggled(key))
                },
                onSave = { viewModel.onEvent(MetaDetailsEvent.OnPickerSave) },
                onDismiss = { viewModel.onEvent(MetaDetailsEvent.OnPickerDismiss) }
            )
        }

        if (uiState.removalConfirmations.isNotEmpty()) {
            TrackingRemovalConfirmationDialog(
                itemTitle = uiState.meta?.name.orEmpty(),
                confirmations = uiState.removalConfirmations,
                isPending = uiState.pickerPending || uiState.defaultLibraryTogglePending,
                onConfirm = { viewModel.onEvent(MetaDetailsEvent.OnRemovalConfirmed) },
                onDismiss = { viewModel.onEvent(MetaDetailsEvent.OnRemovalCancelled) }
            )
        }

        val message = uiState.userMessage
        if (!message.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 22.dp)
                    .kaiDialog(shape = PillShape)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Icon(
                    imageVector = if (uiState.userMessageIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = NuvioTheme.colors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NuvioTheme.colors.TextPrimary
                )
            }
        }

        if (uiState.isTrailerPlaying && uiState.showTrailerControls) {
            // This surface exists only to capture remote keys (back/play/pause/seek) while the
            // trailer is playing, so it has no visible label of its own to announce.
            val trailerControlsDescription = stringResource(R.string.cd_trailer_controls)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(trailerControllerFocusRequester)
                    .focusable()
                    .semantics { contentDescription = trailerControlsDescription }
            )
        }

        TrailerSeekOverlayHost(
            visible = uiState.isTrailerPlaying && uiState.showTrailerControls && trailerSeekOverlayVisible,
            overlayState = trailerSeekOverlayState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    LaunchedEffect(trailerSeekOverlayVisible, uiState.isTrailerPlaying, uiState.showTrailerControls, trailerSeekToken) {
        if (trailerSeekOverlayVisible && uiState.isTrailerPlaying && uiState.showTrailerControls) {
            delay(3000)
            trailerSeekOverlayVisible = false
        }
    }

    LaunchedEffect(uiState.isTrailerPlaying, uiState.showTrailerControls) {
        if (!uiState.isTrailerPlaying || !uiState.showTrailerControls) {
            trailerSeekOverlayVisible = false
        }
    }

    val posterOptionsState by viewModel.posterOptions.state.collectAsStateWithLifecycle()
    com.nuvio.tv.ui.components.posteroptions.PosterOptionsHost(
        state = posterOptionsState,
        controller = viewModel.posterOptions,
        onNavigateToDetail = { id, type, addonBaseUrl ->
            onNavigateToDetail(id, type, addonBaseUrl.takeIf { it.isNotBlank() })
        }
    )
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun MetaDetailsContent(
    modifier: Modifier = Modifier,
    drawBackground: Boolean = false,
    heroBackdropUrl: String? = null,
    meta: Meta,
    detailReturnEpisodeFocusRequest: DetailReturnEpisodeFocusRequest? = null,
    onDetailReturnEpisodeFocusConsumed: () -> Unit,
    lastFocusedEpisodeIdBySeason: MutableMap<Int, String>,
    heroRestoreToken: Int = 0,
    seasons: List<Int>,
    selectedSeason: Int,
    episodesForSeason: List<Video>,
    isInLibrary: Boolean,
    librarySourceMode: LibrarySourceMode,
    nextToWatch: NextToWatch?,
    episodeProgressMap: Map<Pair<Int, Int>, WatchProgress>,
    watchedEpisodes: Set<Pair<Int, Int>>,
    rewatchEpisodes: Set<Pair<Int, Int>> = emptySet(),
    episodeWatchedPendingKeys: Set<String>,
    blurUnwatchedEpisodes: Boolean,
    seasonPostersEnabled: Boolean,
    randomEpisodeEnabled: Boolean,
    episodeShuffle: com.nuvio.tv.domain.model.EpisodeShuffleSettings,
    shufflePoolEmpty: Boolean,
    onEpisodeShuffleChange: suspend (com.nuvio.tv.domain.model.EpisodeShuffleSettings) -> Boolean,
    episodeOptionsOverlayStyle: EpisodeOptionsOverlayStyle,
    showFullReleaseDate: Boolean,
    overallRatingsVisibility: HomeImdbRatingsVisibility,
    detailImdbRatingsVisibility: DetailImdbRatingsVisibility,
    isMovieWatched: Boolean,
    isMovieWatchedPending: Boolean,
    moreLikeThis: List<MetaPreview>,
    moreLikeThisSource: MoreLikeThisSource?,
    posterCardCornerRadiusDp: Int = 12,
    collection: List<MetaPreview>,
    collectionName: String?,
    relatedWatchedStatus: Map<String, Boolean> = emptyMap(),
    episodeImdbRatings: Map<Pair<Int, Int>, Double>,
    isEpisodeRatingsLoading: Boolean,
    episodeRatingsError: String?,
    mdbListRatings: MDBListRatings?,
    mdbListRatingOrder: List<String> = com.nuvio.tv.domain.model.MDBListSettings.DEFAULT_RATING_ORDER,
    isMdbListRatingsActive: Boolean,
    tmdbRating: Float?,
    comments: List<TraktCommentReview>,
    commentsCurrentPage: Int,
    commentsPageCount: Int,
    isCommentsLoading: Boolean,
    isCommentsLoadingMore: Boolean,
    commentsError: String?,
    shouldShowCommentsSection: Boolean,
    commentsMode: CommentsMode,
    commentsEpisodeTarget: Video?,
    selectedComment: TraktCommentReview?,
    onSeasonSelected: (Int) -> Unit,
    onEpisodeClick: (Video) -> Unit,
    onEpisodeManualPlayClick: (Video) -> Unit,
    onEpisodeStartFromBeginningClick: (Video) -> Unit = {},
    onPlayClick: (String) -> Unit,
    onPlayManuallyClick: (String) -> Unit,
    onPlayStartFromBeginningClick: (String) -> Unit = {},
    showManualPlayOption: Boolean,
    onPlayButtonFocused: () -> Unit,
    onToggleLibrary: () -> Unit,
    onLibraryLongPress: () -> Unit,
    onToggleMovieWatched: () -> Unit,
    onToggleEpisodeWatched: (Video) -> Unit,
    onMarkEpisodeRewatched: (Video) -> Unit = {},
    onUnmarkEpisodeRewatched: (Video) -> Unit = {},
    onMarkSeasonWatched: (Int) -> Unit,
    onMarkSeasonUnwatched: (Int) -> Unit,
    onMarkPreviousEpisodesWatched: (Video) -> Unit,
    onMarkPreviousSeasonsWatched: (Int) -> Unit,
    isSeasonFullyWatched: (Int) -> Boolean,
    trailerUrl: String?,
    trailerAudioUrl: String?,
    isTrailerPlaying: Boolean,
    isBackgroundTrailerPlaying: Boolean,
    pauseBackgroundTrailerOnScroll: Boolean,
    isTrailerPaused: Boolean = false,
    showTrailerControls: Boolean,
    hideLogoDuringTrailer: Boolean,
    trailerButtonEnabled: Boolean,
    isSharedTrailerOverlayVisible: Boolean,
    isSharedTrailerLoading: Boolean,
    sharedTrailerUrl: String?,
    sharedTrailerAudioUrl: String?,
    sharedTrailerErrorMessage: String?,
    selectedSharedTrailer: MetaTrailer?,
    trailerSeekToken: Int,
    trailerSeekDeltaMs: Long,
    onTrailerControlKey: (keyCode: Int, action: Int, repeatCount: Int) -> Boolean,
    onTrailerProgressChanged: (Long, Long) -> Unit,
    onTrailerEnded: () -> Unit,
    onTrailerButtonClick: () -> Unit,
    onSharedTrailerSelected: (MetaTrailer) -> Unit,
    onDismissSharedTrailer: () -> Unit,
    onRetrySharedTrailer: () -> Unit,
    onRetryComments: () -> Unit,
    onLoadMoreComments: () -> Unit,
    onCommentsModeSelected: (CommentsMode) -> Unit,
    onCommentsEpisodeSelected: (Video) -> Unit,
    onCommentClick: (TraktCommentReview) -> Unit,
    onShowPreviousComment: () -> Unit,
    onShowNextComment: () -> Unit,
    onDismissCommentOverlay: () -> Unit,
    commentOverlayDirection: Int,
    restorePlayFocusAfterTrailerBackToken: Int,
    restoreSharedTrailerFocusToken: Int,
    onSharedTrailerFocusRestored: () -> Unit,
    onNavigateToCastDetail: (personId: Int, personName: String, preferCrew: Boolean) -> Unit = { _, _, _ -> },
    onNavigateToTmdbEntityBrowse: (entityKind: String, entityId: Int, entityName: String, sourceType: String) -> Unit = { _, _, _, _ -> },
    onNavigateToDetail: (itemId: String, itemType: String, addonBaseUrl: String?) -> Unit = { _, _, _ -> },
    onPosterLongPress: (MetaPreview) -> Unit = {},
    onChooseArtwork: () -> Unit = {},
    /** The user's own note, for a preview that has no account behind. */
    ratingStateOverride: TrackingRatingState? = null
) {
    val playbackAvailability = LocalPlaybackAvailability.current
    val canLoadMoreComments = commentsCurrentPage in 1 until commentsPageCount
    val selectedCommentIndex = remember(comments, selectedComment?.id) {
        selectedComment?.let { review -> comments.indexOfFirst { it.id == review.id } } ?: -1
    }
    val isSeries = remember(meta.type, meta.videos) {
        meta.type == ContentType.SERIES || meta.videos.isNotEmpty()
    }
    val defaultSeriesVideo = remember(meta.behaviorHints?.defaultVideoId, meta.videos) {
        val defaultVideoId = meta.behaviorHints?.defaultVideoId
        meta.videos.firstOrNull { it.id == defaultVideoId && it.available != false }
    }
    val nextEpisode = remember(episodesForSeason) { episodesForSeason.firstOrNull() }
    val heroVideo = remember(meta, nextToWatch, episodesForSeason) {
        resolveHeroPlaybackVideo(
            meta = meta,
            nextToWatch = nextToWatch,
            episodesForSeason = episodesForSeason
        )
    }
    val isPlayEnabled = remember(playbackAvailability, meta, heroVideo) {
        playbackAvailability.canStream(meta.apiType, heroVideo?.id ?: meta.id, meta.id, heroVideo)
    }
    val canPlayEpisode = remember(playbackAvailability, meta.apiType, meta.id) {
        { video: Video -> playbackAvailability.canStream(meta.apiType, video.id, meta.id, video) }
    }
    val nestedPrefetchStrategy = remember { LazyListPrefetchStrategy(nestedPrefetchItemCount = 2) }
    val detailCacheWindow = remember { LazyLayoutCacheWindow(aheadFraction = 1f, behindFraction = 1f) }
    val listState = rememberLazyListState(cacheWindow = detailCacheWindow)
    val castRowListState = rememberLazyListState(prefetchStrategy = nestedPrefetchStrategy)
    val moreLikeThisListState = rememberLazyListState(prefetchStrategy = nestedPrefetchStrategy)
    val trailerListState = rememberLazyListState(prefetchStrategy = nestedPrefetchStrategy)
    val collectionListState = rememberLazyListState(prefetchStrategy = nestedPrefetchStrategy)
    val commentsListState = rememberLazyListState(prefetchStrategy = nestedPrefetchStrategy)
    val companyLogosListState = rememberLazyListState(prefetchStrategy = nestedPrefetchStrategy)
    var lastFocusedCastKey by rememberSaveable(meta.id) { mutableStateOf<String?>(null) }
    var lastFocusedMoreLikeItemId by rememberSaveable(meta.id) { mutableStateOf<String?>(null) }
    var lastFocusedTrailerId by rememberSaveable(meta.id) { mutableStateOf<String?>(null) }
    var lastFocusedCollectionItemId by rememberSaveable(meta.id) { mutableStateOf<String?>(null) }
    var lastFocusedCompanyId by rememberSaveable(meta.id) { mutableStateOf<Int?>(null) }
    var savedRestoreScrollIndex by rememberSaveable(meta.id) { mutableIntStateOf(-1) }
    var savedRestoreScrollOffset by rememberSaveable(meta.id) { mutableIntStateOf(0) }
    var detailFastScrolling by remember { mutableStateOf(false) }
    var detailFastScrollToken by remember { mutableIntStateOf(0) }
    val detailFastScrollingState = rememberUpdatedState(detailFastScrolling)
    // Suppress auto-scroll when hero buttons get focus
    val heroNoScrollResponder = remember {
        object : BringIntoViewResponder {
            override fun calculateRectForParent(localRect: Rect): Rect = Rect.Zero
            override suspend fun bringChildIntoView(localRect: () -> Rect?) { }
        }
    }
    val selectedSeasonFocusRequester = remember { FocusRequester() }
    val heroPlayButtonFocusRequester = remember { FocusRequester() }
    val heroPlayFocusRequester = heroPlayButtonFocusRequester
    val randomEpisodeFocusRequester = remember { FocusRequester() }
    val ratingsSectionFocusRequester = remember { FocusRequester() }
    val detailsSectionFocusRequester = remember { FocusRequester() }
    val castSectionFocusRequester = remember { FocusRequester() }
    val moreLikeSectionFocusRequester = remember { FocusRequester() }
    val trailerSectionFocusRequester = remember { FocusRequester() }
    val collectionSectionFocusRequester = remember { FocusRequester() }
    val commentsTitleModeFocusRequester = remember { FocusRequester() }
    val commentsEpisodeModeFocusRequester = remember { FocusRequester() }
    val commentsRowEntryFocusRequester = remember { FocusRequester() }
    var pendingRestoreType by rememberSaveable { mutableStateOf<RestoreTarget?>(null) }
    var pendingRestoreEpisodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRestoreCastPersonId by rememberSaveable { mutableStateOf<Int?>(null) }
    var pendingRestoreMoreLikeItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRestoreCollectionItemId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRestoreCompanyId by rememberSaveable { mutableStateOf<Int?>(null) }
    var restoreFocusToken by rememberSaveable { mutableIntStateOf(0) }
    // Season + direction (1 = focus first episode, -1 = focus last episode) requested by
    // pressing past the edge of the episode row. Resolved once the new season's episodes load.
    var pendingSeasonEdgeFocus by remember(meta.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var seasonEdgePageScroll by remember(meta.id) { mutableStateOf<Pair<Int, Int>?>(null) }
    var commentsEntryFocusToken by rememberSaveable { mutableIntStateOf(0) }
    var companyRestoreToken by rememberSaveable { mutableIntStateOf(0) }
    var restoreOnNextResume by rememberSaveable { mutableStateOf(false) }
    var consumeReturnEpisodeFocusOnClear by rememberSaveable(meta.id) { mutableStateOf(false) }
    var initialHeroFocusRequested by rememberSaveable(meta.id) { mutableStateOf(false) }
    var showHeroPlayOptionsDialog by rememberSaveable(meta.id) { mutableStateOf(false) }
    var showRatingDialog by rememberSaveable(meta.id) { mutableStateOf(false) }
    val titleRatingMedia = remember(meta) { meta.ratingReference() }
    val titleRatingState = ratingStateOverride ?: rememberRatingState(titleRatingMedia).value
    var showSynopsisOverlay by rememberSaveable(meta.id) { mutableStateOf(false) }
    var showRandomEpisodeOverlay by rememberSaveable(meta.id) { mutableStateOf(false) }
    var randomEpisodePlaybackPending by rememberSaveable(meta.id) { mutableStateOf(false) }
    var stoppingShuffle by remember(meta.id) { mutableStateOf(false) }
    val showRandomEpisodeButton = remember(randomEpisodeEnabled, isSeries, meta.videos, episodeShuffle.enabled) {
        randomEpisodeEnabled && isSeries && (episodeShuffle.enabled || meta.videos.any {
            (it.season ?: 0) > 0 && (it.episode ?: 0) > 0
        })
    }
    LaunchedEffect(showRandomEpisodeButton) {
        if (!showRandomEpisodeButton) showRandomEpisodeOverlay = false
    }
    var lastReturnFocusRestoreId by rememberSaveable(
        meta.id,
        detailReturnEpisodeFocusRequest?.season,
        detailReturnEpisodeFocusRequest?.episode
    ) {
        mutableStateOf<String?>(null)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val childClosedEpoch = LocalDetailChildClosedEpoch.current
    val trailerTakesTheScreen = rememberUpdatedState(isTrailerPlaying)
    val pageRoomPx = with(LocalDensity.current) { PAGE_ROOM.roundToPx() }
    val pageSpec = rememberKaiPageSpec(
        top = PAGE_ROOM,
        frozen = { detailFastScrollingState.value || trailerTakesTheScreen.value }
    )
    var seasonTabsHeightPx by remember { mutableIntStateOf(0) }
    var episodesRowHeightPx by remember { mutableIntStateOf(0) }
    var lastDetailDpadKey by rememberSaveable(meta.id) { mutableIntStateOf(0) }
    var offscreenHeroFocusJob by remember { mutableStateOf<Job?>(null) }

    fun focusHeroFromOffscreen(): Boolean {
        if (offscreenHeroFocusJob?.isActive == true) return true
        if (listState.layoutInfo.visibleItemsInfo.any { it.key == "hero" }) return false
        offscreenHeroFocusJob = coroutineScope.launch {
            if (listState.firstVisibleItemIndex == 1) {
                listState.scroll { scrollBy(-(listState.firstVisibleItemScrollOffset + 2f)) }
            } else {
                listState.animateScrollToItem(0)
            }
            // Wait for the hero to be laid out before going up to it.
            withFrameNanos { }
            withFrameNanos { }
            if (lastDetailDpadKey != KeyEvent.KEYCODE_DPAD_UP) return@launch
            val focused = runCatching { heroPlayButtonFocusRequester.requestFocus() }.getOrDefault(false)
            if (!focused && !focusManager.moveFocus(FocusDirection.Up)) listState.animateScrollToItem(0)
        }
        return true
    }
    fun capturePageScroll() {
        savedRestoreScrollIndex = listState.firstVisibleItemIndex
        savedRestoreScrollOffset = listState.firstVisibleItemScrollOffset
    }

    suspend fun animateDetailScrollTo(index: Int, offset: Int) {
        if (index < 0) return
        val currentIndex = listState.firstVisibleItemIndex
        val currentOffset = listState.firstVisibleItemScrollOffset
        if (currentIndex == index) {
            val delta = (offset - currentOffset).toFloat()
            if (kotlin.math.abs(delta) > 1f) {
                listState.animateScrollBy(delta, NuvioMotion.slowTween())
            }
            return
        }
        listState.animateScrollToItem(index, offset)
    }

    fun clearPendingRestore() {
        savedRestoreScrollIndex = -1
        savedRestoreScrollOffset = 0
        val shouldConsumeReturnFocus = consumeReturnEpisodeFocusOnClear
        pendingRestoreType = null
        pendingRestoreEpisodeId = null
        pendingRestoreCastPersonId = null
        pendingRestoreMoreLikeItemId = null
        pendingRestoreCollectionItemId = null
        pendingRestoreCompanyId = null
        restoreFocusToken = 0
        companyRestoreToken = 0
        restoreOnNextResume = false
        consumeReturnEpisodeFocusOnClear = false
        if (shouldConsumeReturnFocus) {
            onDetailReturnEpisodeFocusConsumed()
        }
    }

    fun markHeroRestore() {
        restoreOnNextResume = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        pendingRestoreType = RestoreTarget.HERO
        pendingRestoreEpisodeId = null
        pendingRestoreCastPersonId = null
        pendingRestoreMoreLikeItemId = null
        pendingRestoreCollectionItemId = null
        pendingRestoreCompanyId = null
    }

    fun markEpisodeRestore(episodeId: String, restoreOnResume: Boolean = true) {
        restoreOnNextResume = restoreOnResume &&
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        restoreFocusToken = 0
        pendingRestoreType = RestoreTarget.EPISODE
        pendingRestoreEpisodeId = episodeId
        pendingRestoreCastPersonId = null
        pendingRestoreMoreLikeItemId = null
        pendingRestoreCollectionItemId = null
        pendingRestoreCompanyId = null
    }

    fun markCastMemberRestore(personId: Int) {
        capturePageScroll()
        restoreOnNextResume = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        restoreFocusToken = 0
        pendingRestoreType = RestoreTarget.CAST_MEMBER
        pendingRestoreEpisodeId = null
        pendingRestoreCastPersonId = personId
        pendingRestoreMoreLikeItemId = null
        pendingRestoreCollectionItemId = null
        pendingRestoreCompanyId = null
    }

    fun markMoreLikeThisRestore(itemId: String) {
        capturePageScroll()
        restoreOnNextResume = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        restoreFocusToken = 0
        pendingRestoreType = RestoreTarget.MORE_LIKE_THIS
        pendingRestoreEpisodeId = null
        pendingRestoreCastPersonId = null
        pendingRestoreMoreLikeItemId = itemId
        pendingRestoreCollectionItemId = null
        pendingRestoreCompanyId = null
    }

    fun markCollectionRestore(itemId: String) {
        capturePageScroll()
        restoreOnNextResume = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        restoreFocusToken = 0
        pendingRestoreType = RestoreTarget.COLLECTION
        pendingRestoreEpisodeId = null
        pendingRestoreCastPersonId = null
        pendingRestoreMoreLikeItemId = null
        pendingRestoreCollectionItemId = itemId
        pendingRestoreCompanyId = null
    }

    fun markCompanyRestore(companyId: Int) {
        capturePageScroll()
        restoreOnNextResume = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        pendingRestoreType = RestoreTarget.COMPANY_OR_NETWORK
        pendingRestoreEpisodeId = null
        pendingRestoreCastPersonId = null
        pendingRestoreMoreLikeItemId = null
        pendingRestoreCollectionItemId = null
        pendingRestoreCompanyId = companyId
    }

    LaunchedEffect(heroRestoreToken) {
        if (heroRestoreToken > 0) {
            markHeroRestore()
            restoreFocusToken += 1
        }
    }

    val childOverlayVisible = LocalDetailChildOverlayVisible.current
    fun launchPendingFocusRestore() {
        if (childOverlayVisible) return
        if (!restoreOnNextResume || pendingRestoreType == null) return
        restoreOnNextResume = false
        val index = savedRestoreScrollIndex
        val offset = savedRestoreScrollOffset
        val bumpCompany = pendingRestoreType == RestoreTarget.COMPANY_OR_NETWORK
        coroutineScope.launch {
            if (index >= 0) {
                animateDetailScrollTo(index, offset)
            }
            if (bumpCompany) {
                companyRestoreToken += 1
            }
            restoreFocusToken += 1
        }
    }

    LaunchedEffect(childClosedEpoch, childOverlayVisible) {
        if (childClosedEpoch > 0 && !childOverlayVisible) {
            launchPendingFocusRestore()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                randomEpisodePlaybackPending = false
                launchPendingFocusRestore()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var lastCastRowMetaId by remember { mutableStateOf(meta.id) }
    LaunchedEffect(meta.id) {
        if (lastCastRowMetaId == meta.id) return@LaunchedEffect
        lastCastRowMetaId = meta.id
        if (castRowListState.firstVisibleItemIndex != 0 ||
            castRowListState.firstVisibleItemScrollOffset != 0
        ) {
            castRowListState.scrollToItem(0)
        }
        if (moreLikeThisListState.firstVisibleItemIndex != 0 ||
            moreLikeThisListState.firstVisibleItemScrollOffset != 0
        ) {
            moreLikeThisListState.scrollToItem(0)
        }
        if (collectionListState.firstVisibleItemIndex != 0 ||
            collectionListState.firstVisibleItemScrollOffset != 0
        ) {
            collectionListState.scrollToItem(0)
        }
        if (commentsListState.firstVisibleItemIndex != 0 ||
            commentsListState.firstVisibleItemScrollOffset != 0
        ) {
            commentsListState.scrollToItem(0)
        }
    }

    LaunchedEffect(pendingSeasonEdgeFocus, selectedSeason, episodesForSeason) {
        val (targetSeason, direction) = pendingSeasonEdgeFocus ?: return@LaunchedEffect
        if (selectedSeason != targetSeason) return@LaunchedEffect
        if (episodesForSeason.none { it.season == targetSeason }) return@LaunchedEffect
        val distinctEpisodes = episodesForSeason.distinctBy { it.id }
        val target = if (direction > 0) distinctEpisodes.firstOrNull() else distinctEpisodes.lastOrNull()
        pendingSeasonEdgeFocus = null
        target ?: return@LaunchedEffect
        markEpisodeRestore(target.id, restoreOnResume = false)
        restoreFocusToken += 1
        // Swapping the episode row drops focus for a moment, which lets the page scroll away from
        // the season tabs. Put the page back where it was once the new episode holds focus.
        // Launched outside this effect: clearing pendingSeasonEdgeFocus above restarts the effect.
        val (pageIndex, pageOffset) = seasonEdgePageScroll ?: return@LaunchedEffect
        seasonEdgePageScroll = null
        coroutineScope.launch {
            snapshotFlow { pendingRestoreType == RestoreTarget.EPISODE }.first { !it }
            listState.scrollToItem(pageIndex, pageOffset)
        }
    }

    LaunchedEffect(
        pendingRestoreType,
        pendingRestoreEpisodeId,
        selectedSeason,
        seasons
    ) {
        if (pendingRestoreType != RestoreTarget.EPISODE) return@LaunchedEffect
        val episodeId = pendingRestoreEpisodeId ?: return@LaunchedEffect
        val targetSeason = meta.videos
            .firstOrNull { it.id == episodeId }
            ?.season
            ?.takeIf { it in seasons }
            ?: return@LaunchedEffect
        if (targetSeason != selectedSeason) {
            onSeasonSelected(targetSeason)
        }
    }

    LaunchedEffect(
        meta.id,
        detailReturnEpisodeFocusRequest?.season,
        detailReturnEpisodeFocusRequest?.episode,
        selectedSeason,
        nextToWatch?.nextSeason,
        nextToWatch?.nextVideoId,
        episodesForSeason.size,
        episodesForSeason.firstOrNull()?.id,
        meta.videos.size
    ) {
        if (!isSeries) {
            return@LaunchedEffect
        }
        val request = detailReturnEpisodeFocusRequest
        if (request?.season == null || request.episode == null) {
            return@LaunchedEffect
        }
        val targetEpisode = resolveDetailReturnEpisodeFocusTarget(
            meta = meta,
            request = request
        )
        if (targetEpisode == null) {
            initialHeroFocusRequested = true
            return@LaunchedEffect
        }
        if (episodesForSeason.isEmpty()) {
            initialHeroFocusRequested = true
            return@LaunchedEffect
        }

        suspend fun applyReturnFocusStep(step: ReturnFocusStep) {
            when (step) {
                ReturnFocusStep.WaitForSeasonAdvance -> {
                    delay(RETURN_FOCUS_SEASON_ADVANCE_WAIT_MS)
                    // If nextToWatch advanced, this effect is cancelled and restarted.
                    // Otherwise fall through with the same snapshot as a fallback restore.
                    applyReturnFocusStep(
                        resolveReturnFocusStep(
                            playedSeason = targetEpisode.season,
                            playedEpisode = targetEpisode.episode,
                            selectedSeason = selectedSeason,
                            nextSeason = nextToWatch?.nextSeason,
                            availableSeasons = seasons,
                            allVideos = meta.videos,
                            requestedEpisodeId = targetEpisode.id,
                            episodesForSeason = episodesForSeason,
                            nextVideoId = nextToWatch?.nextVideoId,
                            alreadyRestoredId = lastReturnFocusRestoreId,
                            hasWaitedForSeasonAdvance = true
                        )
                    )
                }
                is ReturnFocusStep.SelectSeason -> {
                    onSeasonSelected(step.season)
                }
                is ReturnFocusStep.RestoreEpisode -> {
                    lastReturnFocusRestoreId = step.episodeId
                    // Prevent the default hero autofocus from stealing focus after the episode restore completes.
                    initialHeroFocusRequested = true
                    consumeReturnEpisodeFocusOnClear = step.consumeRequest
                    markEpisodeRestore(step.episodeId, restoreOnResume = false)
                    restoreFocusToken += 1
                    if (seasons.isNotEmpty()) {
                        // Ensure the episodes row is composed before requesting focus on a card.
                        listState.scrollToItem(1)
                    }
                }
                ReturnFocusStep.Idle -> Unit
            }
        }

        applyReturnFocusStep(
            resolveReturnFocusStep(
                playedSeason = targetEpisode.season,
                playedEpisode = targetEpisode.episode,
                selectedSeason = selectedSeason,
                nextSeason = nextToWatch?.nextSeason,
                availableSeasons = seasons,
                allVideos = meta.videos,
                requestedEpisodeId = targetEpisode.id,
                episodesForSeason = episodesForSeason,
                nextVideoId = nextToWatch?.nextVideoId,
                alreadyRestoredId = lastReturnFocusRestoreId,
                hasWaitedForSeasonAdvance = false
            )
        )
    }

    // Track if scrolled past hero (first item)
    val isScrolledPastHero by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 ||
            (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset > 200)
        }
    }

    // Everything steps aside while the trailer has the whole screen.
    val contentAlpha = animateFloatAsState(
        targetValue = if (isTrailerPlaying) 0f else 1f,
        animationSpec = tween(NuvioMotion.tokens.durations.overlay),
        label = "contentFade"
    )

    // Pre-compute cast members to avoid recomputation in lazy scope
    val castMembersToShow = remember(meta.castMembers, meta.cast) {
        if (meta.castMembers.isNotEmpty()) {
            meta.castMembers
        } else {
            meta.cast.map { name -> MetaCastMember(name = name) }
        }
    }

    fun isLeadCreditRole(role: String?): Boolean {
        val r = role?.trim().orEmpty()
        return r.equals("Creator", ignoreCase = true) ||
            r.equals("Director", ignoreCase = true) ||
            r.equals("Writer", ignoreCase = true)
    }

    val directorWriterMembers = remember(castMembersToShow) {
        val creators = castMembersToShow.filter { it.character.equals("Creator", ignoreCase = true) }
        val directors = castMembersToShow.filter { it.character.equals("Director", ignoreCase = true) }
        val writers = castMembersToShow.filter { it.character.equals("Writer", ignoreCase = true) }
        when {
            creators.isNotEmpty() -> creators
            directors.isNotEmpty() -> directors
            else -> writers
        }
    }

    val normalCastMembers = remember(castMembersToShow, directorWriterMembers) {
        val leadingKeys = directorWriterMembers.map {
            listOf(
                it.tmdbId?.toString().orEmpty(),
                it.name.trim().lowercase(),
                it.character.orEmpty().trim().lowercase()
            ).joinToString("|")
        }.toSet()
        castMembersToShow.filterNot {
            isLeadCreditRole(it.character) && listOf(
                it.tmdbId?.toString().orEmpty(),
                it.name.trim().lowercase(),
                it.character.orEmpty().trim().lowercase()
            ).joinToString("|") in leadingKeys
        }
    }
    val isTvShow = remember(meta.type, meta.apiType) {
        meta.type == ContentType.SERIES ||
            meta.type == ContentType.TV ||
            meta.apiType in listOf("series", "tv")
    }
    val hasCastSection = directorWriterMembers.isNotEmpty() || normalCastMembers.isNotEmpty()
    val hasMoreLikeThisSection = moreLikeThis.isNotEmpty()
    val hasTrailerSection = remember(meta.trailers) { meta.trailers.any { !it.ytId.isNullOrBlank() } }
    val showEpisodeImdbRatings = detailImdbRatingsVisibility.showEpisodeRatings
    val visibleEpisodeImdbRatings = remember(
        episodeImdbRatings,
        detailImdbRatingsVisibility,
        episodeProgressMap,
        watchedEpisodes
    ) {
        episodeImdbRatings.filterKeys { episodeKey ->
            val isWatched = episodeProgressMap[episodeKey]?.isCompleted() == true ||
                watchedEpisodes.contains(episodeKey)
            detailImdbRatingsVisibility.showEpisodeRating(isWatched)
        }
    }
    val showStandardOverallRatings = overallRatingsVisibility
        .showStandardDetailRatings(isMdbListRatingsActive)
    val visibleMdbListRatings = mdbListRatings.takeIf { isMdbListRatingsActive }
    val imdbRating = if (showStandardOverallRatings) {
        meta.imdbRating?.toDouble()
    } else {
        visibleMdbListRatings?.imdb
    }
    val sites = remember(imdbRating, tmdbRating, showStandardOverallRatings, visibleMdbListRatings, mdbListRatingOrder) {
        siteRatings(
            imdb = imdbRating,
            tmdb = tmdbRating?.toDouble()?.takeIf { showStandardOverallRatings },
            all = visibleMdbListRatings,
            order = mdbListRatingOrder
        )
    }
    val ratedVideos = if (isTvShow && showEpisodeImdbRatings) meta.videos else emptyList()
    val hasRatingsSection = hasEpisodeRatingsToShow(
        episodes = ratedVideos,
        ratings = visibleEpisodeImdbRatings,
        isLoading = isEpisodeRatingsLoading
    )
    val moreLikeThisNote = when (moreLikeThisSource) {
        MoreLikeThisSource.TMDB -> tr("Según TMDB", "From TMDB")
        MoreLikeThisSource.TRAKT -> tr("Según Trakt", "From Trakt")
        MoreLikeThisSource.SIMKL -> tr("Según Simkl", "From Simkl")
        null -> null
    }
    val seasonCount = seasons.count { it > 0 }
    val showSeasonTabs = isSeries && seasons.isNotEmpty() &&
        !(seasons.size == 1 && meta.apiType.equals("other", ignoreCase = true))
    val showEpisodesRow = isSeries && seasons.isNotEmpty()
    val commentsItemIndex = 1 + listOf(
        showSeasonTabs,
        showEpisodesRow,
        hasCastSection,
        hasRatingsSection,
        hasTrailerSection,
        hasMoreLikeThisSection,
        collection.isNotEmpty()
    ).count { it }
    var seasonOptionsDialogSeason by remember { mutableStateOf<Int?>(null) }
    val seasonPosterStyle = remember(seasonPostersEnabled, meta, seasons) {
        if (!seasonPostersEnabled) {
            null
        } else {
            resolveSeasonPosters(meta, seasons)?.let { posters ->
                SeasonPosterTabsStyle(
                    posters = seasons.associateWith { season -> posters[season] ?: meta.poster }
                )
            }
        }
    }
    // Tracks whether the initial auto-scroll to the "next to play" episode has fired.
    // Once it fires, no more auto-scrolls happen for the lifetime of this detail screen.
    var initialEpisodeScrollDone by remember(meta.id) { mutableStateOf(false) }
    val episodeFocusRequestersBySeason = remember(meta.id) { mutableMapOf<Int, MutableMap<String, FocusRequester>>() }
    val seasonEpisodeFocusRequesters = remember(selectedSeason, episodesForSeason) {
        val byEpisodeId = episodeFocusRequestersBySeason.getOrPut(selectedSeason) { mutableMapOf() }
        episodesForSeason.forEach { episode ->
            if (!byEpisodeId.containsKey(episode.id)) {
                byEpisodeId[episode.id] = FocusRequester()
            }
        }
        byEpisodeId.keys.retainAll(episodesForSeason.map { it.id }.toSet())
        byEpisodeId
    }
    val seasonDownFocusRequester = remember(selectedSeason, episodesForSeason, seasonEpisodeFocusRequesters, lastFocusedEpisodeIdBySeason[selectedSeason], nextToWatch, defaultSeriesVideo, pendingRestoreType, pendingRestoreEpisodeId) {
        val nextEpisodeId = if (pendingRestoreType == RestoreTarget.EPISODE) {
            null
        } else {
            nextToWatch?.nextVideoId
                ?: nextToWatch?.let { ntw -> episodesForSeason.firstOrNull { it.season == ntw.nextSeason && it.episode == ntw.nextEpisode }?.id }
                ?: defaultSeriesVideo?.id?.takeIf { defaultId -> episodesForSeason.any { it.id == defaultId } }
        }
        val preferredEpisodeId = lastFocusedEpisodeIdBySeason[selectedSeason]
            ?: nextEpisodeId?.takeIf { episodesForSeason.any { ep -> ep.id == it } }
        (preferredEpisodeId?.let { seasonEpisodeFocusRequesters[it] })
            ?: episodesForSeason.firstOrNull()?.id?.let { seasonEpisodeFocusRequesters[it] }
    }

    val canToggleEpisodeComments = isSeries && episodesForSeason.isNotEmpty()
    val commentsSelectedModeFocusRequester =
        if (commentsMode == CommentsMode.EPISODE) commentsEpisodeModeFocusRequester else commentsTitleModeFocusRequester

    // Stable hero play callback
    val heroPlayClick = remember(heroVideo, meta.id, onEpisodeClick, onPlayClick, isPlayEnabled) {
        {
            if (isPlayEnabled) markHeroRestore()
            if (heroVideo != null) {
                onEpisodeClick(heroVideo)
            } else {
                onPlayClick(meta.id)
            }
        }
    }
    val heroPlayManualClick = remember(heroVideo, meta.id, onEpisodeManualPlayClick, onPlayManuallyClick, isPlayEnabled) {
        {
            if (isPlayEnabled) markHeroRestore()
            if (heroVideo != null) {
                onEpisodeManualPlayClick(heroVideo)
            } else {
                onPlayManuallyClick(meta.id)
            }
        }
    }
    val heroPlayStartFromBeginningClick = remember(heroVideo, meta.id, onEpisodeStartFromBeginningClick, onPlayStartFromBeginningClick, isPlayEnabled) {
        {
            if (isPlayEnabled) markHeroRestore()
            if (heroVideo != null) {
                onEpisodeStartFromBeginningClick(heroVideo)
            } else {
                onPlayStartFromBeginningClick(meta.id)
            }
        }
    }
    val episodeClick = remember(onEpisodeClick, canPlayEpisode) {
        { video: Video ->
            if (canPlayEpisode(video)) markEpisodeRestore(video.id)
            onEpisodeClick(video)
        }
    }
    val episodeManualClick = remember(onEpisodeManualPlayClick, canPlayEpisode) {
        { video: Video ->
            if (canPlayEpisode(video)) markEpisodeRestore(video.id)
            onEpisodeManualPlayClick(video)
        }
    }
    val episodeCommentsClick = remember(
        onCommentsEpisodeSelected,
        shouldShowCommentsSection
    ) {
        { video: Video ->
            if (shouldShowCommentsSection) {
                onCommentsEpisodeSelected(video)
                commentsEntryFocusToken += 1
            }
            Unit
        }
    }

    LaunchedEffect(commentsEntryFocusToken, shouldShowCommentsSection, commentsItemIndex) {
        if (commentsEntryFocusToken <= 0 || !shouldShowCommentsSection) return@LaunchedEffect
        listState.animateScrollToItem(commentsItemIndex, -pageRoomPx)
    }

    LaunchedEffect(
        pendingRestoreType,
        pendingRestoreEpisodeId,
        initialHeroFocusRequested,
        isTrailerPlaying,
        detailReturnEpisodeFocusRequest?.season,
        detailReturnEpisodeFocusRequest?.episode
    ) {
        if (
            !initialHeroFocusRequested &&
            pendingRestoreType == null &&
            pendingRestoreEpisodeId == null &&
            detailReturnEpisodeFocusRequest?.season == null &&
            detailReturnEpisodeFocusRequest?.episode == null &&
            !isTrailerPlaying
        ) {
            repeat(3) {
                if (initialHeroFocusRequested) return@repeat
                heroPlayButtonFocusRequester.requestFocusAfterFrames()
                delay(80)
            }
        }
    }

    val backgroundColor = NuvioTheme.colors.Background
    val contentBackgroundTrailerController = LocalBackgroundTrailerController.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                if (!drawBackground) return@drawBehind
                val ownTrailerRendering = (isTrailerPlaying || isBackgroundTrailerPlaying) &&
                    contentBackgroundTrailerController?.isRendering(trailerUrl) == true
                if (!ownTrailerRendering) drawRect(backgroundColor)
            }
            .onPreviewKeyEvent { randomEpisodePlaybackPending }
    ) {
        // Sticky background — backdrop or trailer
        BackdropLayer(
            backdropUrl = meta.backdropUrl ?: meta.poster,
            seedUrl = heroBackdropUrl,
            trailerUrl = trailerUrl,
            trailerAudioUrl = trailerAudioUrl,
            isTrailerPlaying = isTrailerPlaying,
            isBackgroundTrailerPlaying = isBackgroundTrailerPlaying,
            pauseBackgroundTrailerOnScroll = pauseBackgroundTrailerOnScroll,
            isTrailerPaused = isTrailerPaused,
            showTrailerControls = showTrailerControls,
            trailerSeekToken = trailerSeekToken,
            trailerSeekDeltaMs = trailerSeekDeltaMs,
            onTrailerControlKey = onTrailerControlKey,
            onTrailerProgressChanged = onTrailerProgressChanged,
            onTrailerEnded = onTrailerEnded,
            isScrolledPastHero = isScrolledPastHero
        )

        // The logo and the artwork stay, and everything else moves under the logo.
        KaiOnPicture {
        CompositionLocalProvider(LocalBringIntoViewSpec provides pageSpec) {
        Column(Modifier.fillMaxSize().graphicsLayer { alpha = contentAlpha.value }) {
        DetailTitle(logo = meta.logo, name = meta.name)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .recompositionHighlighter()
                .onPreviewKeyEvent { event ->
                    val native = event.nativeKeyEvent
                    if (native.action == KeyEvent.ACTION_DOWN) {
                        when (native.keyCode) {
                            KeyEvent.KEYCODE_DPAD_UP,
                            KeyEvent.KEYCODE_DPAD_DOWN,
                            KeyEvent.KEYCODE_DPAD_LEFT,
                            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                                lastDetailDpadKey = native.keyCode
                                if (native.keyCode != KeyEvent.KEYCODE_DPAD_UP) {
                                    offscreenHeroFocusJob?.cancel()
                                }
                            }
                        }
                    }
                    false
                }
                .dpadVerticalFastScroll(
                    scrollableState = listState,
                    throttleHorizontalRepeats = false,
                    onFastScrollingChanged = { active ->
                        if (active) {
                            detailFastScrollToken += 1
                            detailFastScrolling = true
                        }
                    },
                    shouldHaltForward = {
                        val info = listState.layoutInfo
                        val lastIdx = info.totalItemsCount - 1
                        val lastVisible = info.visibleItemsInfo.lastOrNull { it.index == lastIdx }
                        lastIdx >= 0 && lastVisible != null &&
                            lastVisible.offset + lastVisible.size <= info.viewportEndOffset
                    },
                    resolveVerticalLanding = { sign ->
                        val layoutInfo = listState.layoutInfo
                        val visibleItems = layoutInfo.visibleItemsInfo
                        val lastIdx = layoutInfo.totalItemsCount - 1
                        val viewportEnd = layoutInfo.viewportEndOffset
                        val lastItemAtBottom = lastIdx >= 0 &&
                            visibleItems.lastOrNull { it.index == lastIdx }?.let {
                                it.offset + it.size <= viewportEnd
                            } == true
                        val upwardTopItem = if (sign < 0) {
                            visibleItems.firstOrNull()?.takeIf { it.offset > -it.size / 2 }
                        } else {
                            null
                        }
                        val target = when {
                            lastItemAtBottom -> visibleItems.lastOrNull { it.index == lastIdx }
                            upwardTopItem != null -> upwardTopItem
                            else -> visibleItems.firstOrNull { it.offset >= 0 }
                                ?: visibleItems.firstOrNull()
                        }
                        fun requesterForKey(key: Any?): FocusRequester? {
                            val name = key as? String ?: return null
                            return when {
                                name == "hero" -> heroPlayButtonFocusRequester
                                name == "season_tabs" -> selectedSeasonFocusRequester
                                name.startsWith("episodes_") ->
                                    seasonDownFocusRequester ?: selectedSeasonFocusRequester
                                name == "cast" -> castSectionFocusRequester
                                name == "ratings" -> ratingsSectionFocusRequester
                                name == "trailers" -> trailerSectionFocusRequester
                                name == "more_like_this" -> moreLikeSectionFocusRequester
                                name == "details" -> detailsSectionFocusRequester
                                name == "collection_section" -> collectionSectionFocusRequester
                                name == "trakt_comments" -> when {
                                    comments.isNotEmpty() -> commentsRowEntryFocusRequester
                                    canToggleEpisodeComments -> commentsSelectedModeFocusRequester
                                    else -> commentsRowEntryFocusRequester
                                }
                                else -> null
                            }
                        }
                        val primary = requesterForKey(target?.key)
                        val fallback = visibleItems.firstNotNullOfOrNull { item ->
                            requesterForKey(item.key)?.takeIf { it != primary }
                        }
                        val landingToken = detailFastScrollToken
                        coroutineScope.launch {
                            try {
                                // From here the block that takes the focus goes to its place.
                                if (detailFastScrollToken == landingToken) detailFastScrolling = false
                                val candidates = listOfNotNull(primary, fallback)
                                repeat(6) {
                                    for (requester in candidates) {
                                        val focused = runCatching {
                                            requester.requestFocus(FocusDirection.Enter)
                                        }.getOrDefault(false)
                                        if (focused) return@launch
                                    }
                                    withFrameNanos { }
                                }
                            } finally {
                                if (detailFastScrollToken == landingToken) {
                                    detailFastScrolling = false
                                }
                            }
                        }
                        null
                    }
                ),
            state = listState,
            contentPadding = PaddingValues(bottom = PAGE_END)
        ) {
            // What leaves by the top fades before it reaches the logo.
            fun block(key: String, contentType: String, content: @Composable () -> Unit) =
                item(key = key, contentType = contentType) {
                    Box(Modifier.fadeUnderTheLogo(listState, key)) { content() }
                }

            block("hero", "hero") {
                Box(modifier = Modifier.bringIntoViewResponder(heroNoScrollResponder)) {
                    HeroContentSection(
                        meta = meta,
                        nextToWatch = nextToWatch,
                        seasonCount = seasonCount,
                        onPlayClick = { if (shufflePoolEmpty) showRandomEpisodeOverlay = true else heroPlayClick() },
                        isPlayEnabled = shufflePoolEmpty || isPlayEnabled,
                        onPlayLongPress = if (!shufflePoolEmpty && isPlayEnabled && (showManualPlayOption || nextToWatch?.isResume == true)) {
                            { showHeroPlayOptionsDialog = true }
                        } else {
                            null
                        },
                        isInLibrary = isInLibrary,
                        onToggleLibrary = onToggleLibrary,
                        onLibraryLongPress = onLibraryLongPress,
                        isMovieWatched = isMovieWatched,
                        isMovieWatchedPending = isMovieWatchedPending,
                        onToggleMovieWatched = onToggleMovieWatched,
                        ratingState = titleRatingState,
                        onRateClick = { showRatingDialog = true },
                        sites = sites,
                        sitesPending = isMdbListRatingsActive && mdbListRatings == null,
                        onChooseArtwork = onChooseArtwork,
                        trailerAvailable = trailerButtonEnabled && !trailerUrl.isNullOrBlank(),
                        onTrailerClick = onTrailerButtonClick,
                        showRandomEpisodeButton = showRandomEpisodeButton,
                        onRandomEpisodeClick = {
                            if (!episodeShuffle.enabled) {
                                showRandomEpisodeOverlay = true
                            } else if (!stoppingShuffle) {
                                stoppingShuffle = true
                                coroutineScope.launch {
                                    try {
                                        onEpisodeShuffleChange(episodeShuffle.copy(enabled = false))
                                    } finally {
                                        stoppingShuffle = false
                                    }
                                }
                            }
                        },
                        episodeShuffle = episodeShuffle,
                        shuffleActionPending = stoppingShuffle,
                        randomEpisodeFocusRequester = randomEpisodeFocusRequester,
                        playButtonFocusRequester = heroPlayButtonFocusRequester,
                        downFocusRequester = selectedSeasonFocusRequester.takeIf { showSeasonTabs },
                        onHeroActionFocused = {
                            initialHeroFocusRequested = true
                            if (pendingRestoreType != RestoreTarget.HERO) {
                                clearPendingRestore()
                            }
                        },
                        restorePlayFocusToken = (if (pendingRestoreType == RestoreTarget.HERO) restoreFocusToken else 0) +
                                restorePlayFocusAfterTrailerBackToken,
                        onPlayFocusRestored = {
                            onPlayButtonFocused()
                            initialHeroFocusRequested = true
                            clearPendingRestore()
                        },
                        onShowFullDescription = { showSynopsisOverlay = true }
                    )
                }
            }

            // Season tabs and episodes for series
            if (showSeasonTabs) {
                block("season_tabs", "season_tabs") {
                    Box(
                        modifier = Modifier
                            .onSizeChanged { seasonTabsHeightPx = it.height }
                            .kaiBlock(extraBottom = { episodesRowHeightPx.toFloat() })
                            .onPreviewKeyEvent { event ->
                                val native = event.nativeKeyEvent
                                native.keyCode == KeyEvent.KEYCODE_DPAD_UP &&
                                    native.action == KeyEvent.ACTION_DOWN &&
                                    native.repeatCount == 0 &&
                                    focusHeroFromOffscreen()
                            }
                    ) {
                        SeasonTabs(
                            seasons = seasons,
                            selectedSeason = selectedSeason,
                            onSeasonSelected = onSeasonSelected,
                            onSeasonLongPress = { seasonOptionsDialogSeason = it },
                            selectedTabFocusRequester = selectedSeasonFocusRequester,
                            upFocusRequester = heroPlayFocusRequester,
                            downFocusRequester = seasonDownFocusRequester,
                            isFocusEnabled = pendingRestoreType != RestoreTarget.EPISODE,
                            posterStyle = seasonPosterStyle
                        )
                    }
                }
            }
            if (showEpisodesRow) {
                block("episodes", "episodes") {
                    val seasonOrder = remember(seasons) { seasonTabOrder(seasons) }
                    AnimatedContent(
                        targetState = SeasonEpisodes(selectedSeason, episodesForSeason),
                        contentKey = { it.season },
                        transitionSpec = {
                            val from = seasonOrder.indexOf(initialState.season)
                            val to = seasonOrder.indexOf(targetState.season)
                            val direction = if (to >= from) 1 else -1
                            val enter = slideInHorizontally(NuvioMotion.mediumTween()) { width -> direction * width / 4 } +
                                fadeIn(NuvioMotion.mediumTween())
                            val exit = slideOutHorizontally(NuvioMotion.mediumTween()) { width -> -direction * width / 4 } +
                                fadeOut(NuvioMotion.focusTween())
                            enter togetherWith exit using SizeTransform(clip = false)
                        },
                        label = "seasonEpisodesSwitch"
                    ) { rowState ->
                        // The outgoing season's row stays composed while it animates out; keep it out of
                        // focus, restore and scroll handling so it can't act on the new season's state.
                        val isCurrentRow = rowState.season == selectedSeason
                        val rowSeason = rowState.season
                        val rowEpisodes = rowState.episodes
                        val visibleEpisodeRestoreId = if (isCurrentRow && pendingRestoreType == RestoreTarget.EPISODE) {
                            resolveVisibleEpisodeRestoreId(
                                requestedId = pendingRestoreEpisodeId,
                                episodesForSeason = rowEpisodes,
                                nextVideoId = nextToWatch?.nextVideoId
                            )
                        } else {
                            null
                        }
                        Box(
                            modifier = Modifier
                                .onSizeChanged { episodesRowHeightPx = it.height }
                                .kaiBlock(extraTop = { if (showSeasonTabs) seasonTabsHeightPx.toFloat() else 0f })
                                .onPreviewKeyEvent { event ->
                                    val native = event.nativeKeyEvent
                                    !showSeasonTabs &&
                                        native.keyCode == KeyEvent.KEYCODE_DPAD_UP &&
                                        native.action == KeyEvent.ACTION_DOWN &&
                                        native.repeatCount == 0 &&
                                        focusHeroFromOffscreen()
                                }
                        ) {
                            EpisodesRow(
                                episodes = rowEpisodes,
                                episodeProgressMap = episodeProgressMap,
                                episodeRatings = visibleEpisodeImdbRatings,
                                watchedEpisodes = watchedEpisodes,
                                rewatchedEpisodes = rewatchEpisodes,
                                episodeWatchedPendingKeys = episodeWatchedPendingKeys,
                                blurUnwatchedEpisodes = blurUnwatchedEpisodes,
                                episodeOptionsOverlayStyle = episodeOptionsOverlayStyle,
                                posterCardCornerRadiusDp = posterCardCornerRadiusDp,
                                onEpisodeClick = episodeClick,
                                canPlayEpisode = canPlayEpisode,
                                onEpisodeManualPlayClick = episodeManualClick,
                                onEpisodeStartFromBeginningClick = { video ->
                                    if (canPlayEpisode(video)) markEpisodeRestore(video.id)
                                    onEpisodeStartFromBeginningClick(video)
                                },
                                showManualPlayOption = showManualPlayOption,
                                onToggleEpisodeWatched = onToggleEpisodeWatched,
                                onMarkEpisodeRewatched = onMarkEpisodeRewatched,
                                onUnmarkEpisodeRewatched = onUnmarkEpisodeRewatched,
                                onMarkSeasonWatched = onMarkSeasonWatched,
                                onMarkSeasonUnwatched = onMarkSeasonUnwatched,
                                isSeasonFullyWatched = isSeasonFullyWatched(rowSeason),
                                selectedSeason = rowSeason,
                                onOpenEpisodeComments = episodeCommentsClick,
                                showOpenEpisodeComments = shouldShowCommentsSection,
                                onMarkPreviousEpisodesWatched = onMarkPreviousEpisodesWatched,
                                upFocusRequester = if (showSeasonTabs) selectedSeasonFocusRequester else heroPlayFocusRequester,
                                downFocusRequester = null,
                                episodeFocusRequesters = seasonEpisodeFocusRequesters,
                                onSeasonEdgeReached = onSeasonEdgeReached@{ direction ->
                                    if (pendingRestoreType == RestoreTarget.EPISODE || pendingSeasonEdgeFocus != null) {
                                        return@onSeasonEdgeReached false
                                    }
                                    val currentIndex = seasonOrder.indexOf(selectedSeason)
                                    val targetSeason = seasonOrder.getOrNull(currentIndex + direction)
                                    if (currentIndex < 0 || targetSeason == null) return@onSeasonEdgeReached false
                                    seasonEdgePageScroll = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                                    pendingSeasonEdgeFocus = targetSeason to direction
                                    onSeasonSelected(targetSeason)
                                    true
                                },
                                restoreEpisodeId = visibleEpisodeRestoreId,
                                restoreFocusToken = if (isCurrentRow && pendingRestoreType == RestoreTarget.EPISODE) restoreFocusToken else 0,
                                onRestoreFocusHandled = {
                                    val isStaleEpisodeRestore =
                                        pendingRestoreType == RestoreTarget.EPISODE &&
                                            pendingRestoreEpisodeId != null &&
                                            visibleEpisodeRestoreId != null &&
                                            pendingRestoreEpisodeId != visibleEpisodeRestoreId
                                    if (!isStaleEpisodeRestore) {
                                        clearPendingRestore()
                                    }
                                },
                                onEpisodeFocused = { episodeId ->
                                    lastFocusedEpisodeIdBySeason[rowSeason] = episodeId
                                },
                                scrollToEpisodeId = if (!isCurrentRow || lastFocusedEpisodeIdBySeason[rowSeason] != null) {
                                    null
                                } else if (!initialEpisodeScrollDone && pendingRestoreType != RestoreTarget.EPISODE) {
                                    val ntwId = nextToWatch?.nextVideoId
                                        ?: nextToWatch?.let { ntw -> rowEpisodes.firstOrNull { it.season == ntw.nextSeason && it.episode == ntw.nextEpisode }?.id }
                                    if (ntwId != null) {
                                        ntwId
                                    } else if (nextToWatch != null) {
                                        // nextToWatch resolved but target is in a different season — mark done and fall through.
                                        initialEpisodeScrollDone = true
                                        defaultSeriesVideo?.id?.takeIf { defaultId -> rowEpisodes.any { it.id == defaultId } }
                                    } else {
                                        // nextToWatch not yet calculated — emit null so LaunchedEffect waits.
                                        null
                                    }
                                } else if (lastFocusedEpisodeIdBySeason[rowSeason] == null && !initialEpisodeScrollDone && pendingRestoreType != RestoreTarget.EPISODE) {
                                    // Initial scroll not yet done; fall back to default only if user hasn't focused anything yet.
                                    defaultSeriesVideo?.id?.takeIf { defaultId -> rowEpisodes.any { it.id == defaultId } }
                                } else null,
                                onScrollToEpisodeHandled = {
                                    initialEpisodeScrollDone = true
                                },
                                anchorEpisodeId = lastFocusedEpisodeIdBySeason[rowSeason],
                                windowResetKey = meta.id,
                                ratingMedia = { video -> meta.ratingReference(video) },
                                isInteractive = isCurrentRow
                            )
                        }
                    }
            }
        }

            fun relatedItem() {
                if (!hasMoreLikeThisSection) return
                block("more_like_this", "horizontal_row") {
                    DetailPosterRow(
                        title = tr("Parecidos", "More like this"),
                        note = moreLikeThisNote,
                        items = moreLikeThis,
                        listState = moreLikeThisListState,
                        cornerRadius = posterCardCornerRadiusDp.dp,
                        sectionFocusRequester = moreLikeSectionFocusRequester,
                        restoreItemId = if (!childOverlayVisible && pendingRestoreType == RestoreTarget.MORE_LIKE_THIS) pendingRestoreMoreLikeItemId else null,
                        blockDefaultRestore = pendingRestoreType != null && pendingRestoreType != RestoreTarget.MORE_LIKE_THIS,
                        lastFocusedItemId = lastFocusedMoreLikeItemId,
                        onLastFocusedItemIdChange = { lastFocusedMoreLikeItemId = it },
                        onRestoreFocusHandled = { clearPendingRestore() },
                        isItemWatched = { item -> relatedWatchedStatus["${item.id}|${item.apiType}"] == true },
                        onItemClick = { item ->
                            markMoreLikeThisRestore(item.id)
                            onNavigateToDetail(item.id, item.apiType, null)
                        },
                        onItemLongPress = onPosterLongPress,
                        windowResetKey = meta.id
                    )
                }
            }

            fun collectionItem() {
                if (collection.isEmpty()) return
                block("collection_section", "horizontal_row") {
                    DetailPosterRow(
                        title = collectionName ?: tr("De la misma saga", "From the same saga"),
                        items = collection,
                        listState = collectionListState,
                        cornerRadius = posterCardCornerRadiusDp.dp,
                        sectionFocusRequester = collectionSectionFocusRequester,
                        restoreItemId = if (!childOverlayVisible && pendingRestoreType == RestoreTarget.COLLECTION) pendingRestoreCollectionItemId else null,
                        blockDefaultRestore = pendingRestoreType != null && pendingRestoreType != RestoreTarget.COLLECTION,
                        lastFocusedItemId = lastFocusedCollectionItemId,
                        onLastFocusedItemIdChange = { lastFocusedCollectionItemId = it },
                        onRestoreFocusHandled = { clearPendingRestore() },
                        isItemWatched = { item -> relatedWatchedStatus["${item.id}|${item.apiType}"] == true },
                        onItemClick = { item ->
                            markCollectionRestore(item.id)
                            onNavigateToDetail(item.id, item.apiType, null)
                        },
                        onItemLongPress = onPosterLongPress,
                        windowResetKey = meta.id
                    )
                }
            }

            if (hasCastSection) {
                block("cast", "horizontal_row") {
                    val restoring = pendingRestoreType == RestoreTarget.CAST_MEMBER
                    CastSection(
                        cast = normalCastMembers,
                        leadingCast = directorWriterMembers,
                        listState = castRowListState,
                        sectionFocusRequester = castSectionFocusRequester,
                        restorePersonId = if (!childOverlayVisible && restoring) pendingRestoreCastPersonId else null,
                        restoreFocusToken = if (restoring) restoreFocusToken else 0,
                        blockDefaultRestore = pendingRestoreType != null && !restoring,
                        lastFocusedPersonKey = lastFocusedCastKey,
                        onLastFocusedPersonKeyChange = { lastFocusedCastKey = it },
                        onRestoreFocusHandled = { clearPendingRestore() },
                        windowResetKey = meta.id,
                        onCastMemberClick = { member ->
                            // Without a number, which only TMDB gives, the page looks the person up by name.
                            markCastMemberRestore(member.returnId)
                            onNavigateToCastDetail(member.tmdbId ?: 0, member.name, isLeadCreditRole(member.character))
                        }
                    )
                }
            }

            if (hasRatingsSection) {
                block("ratings", "ratings") {
                    EpisodeRatingsSection(
                        episodes = ratedVideos,
                        ratings = visibleEpisodeImdbRatings,
                        isLoading = isEpisodeRatingsLoading,
                        onEpisodeClick = episodeClick,
                        sectionFocusRequester = ratingsSectionFocusRequester
                    )
                }
            }

            if (hasTrailerSection) {
                block("trailers", "horizontal_row") {
                    TrailerSection(
                        trailers = meta.trailers,
                        listState = trailerListState,
                        cornerRadius = posterCardCornerRadiusDp.dp,
                        sectionFocusRequester = trailerSectionFocusRequester,
                        restoreTrailerId = if (restoreSharedTrailerFocusToken > 0) selectedSharedTrailer?.ytId else null,
                        restoreFocusToken = restoreSharedTrailerFocusToken,
                        lastFocusedTrailerId = lastFocusedTrailerId,
                        onLastFocusedTrailerIdChange = { lastFocusedTrailerId = it },
                        onRestoreFocusHandled = onSharedTrailerFocusRestored,
                        windowResetKey = meta.id,
                        onTrailerClick = onSharedTrailerSelected
                    )
                }
            }

            // The rest of a saga matters more than what looks like it.
            if (isTvShow) {
                relatedItem()
                collectionItem()
            } else {
                collectionItem()
                relatedItem()
            }

            if (shouldShowCommentsSection) {
                block("trakt_comments", "horizontal_row") {
                    CommentsSection(
                        comments = comments,
                        commentsMode = commentsMode,
                        canToggleEpisodeComments = canToggleEpisodeComments,
                        titleModeFocusRequester = commentsTitleModeFocusRequester,
                        episodeModeFocusRequester = commentsEpisodeModeFocusRequester,
                        selectedEpisode = commentsEpisodeTarget,
                        allEpisodes = meta.videos.filter { it.season != null && it.episode != null },
                        selectedSeason = selectedSeason,
                        availableSeasons = seasons,
                        isLoading = isCommentsLoading,
                        isLoadingMore = isCommentsLoadingMore,
                        canLoadMore = canLoadMoreComments,
                        error = commentsError,
                        entryFocusToken = commentsEntryFocusToken,
                        onEntryFocusHandled = {
                            commentsEntryFocusToken = 0
                        },
                        onRetry = onRetryComments,
                        onLoadMore = onLoadMoreComments,
                        onCommentsModeSelected = onCommentsModeSelected,
                        onEpisodeSelected = onCommentsEpisodeSelected,
                        onCommentClick = onCommentClick,
                        listState = commentsListState,
                        windowResetKey = meta.id,
                        rowEntryFocusRequester = commentsRowEntryFocusRequester,
                        modifier = Modifier
                    )
                }
            }

            block("details", "details") {
                val companies = remember(meta, isTvShow) { titleCompanies(meta, isTvShow) }
                // Tall enough to go up to its place under the logo, like every other block: at the end
                // of the page it stopped short, with a slice of the block before it still in sight.
                val room = LocalConfiguration.current.screenHeightDp.dp - DETAIL_TITLE_HEIGHT - PAGE_ROOM - PAGE_END
                DetailFactsSection(
                    modifier = Modifier.heightIn(min = room.coerceAtLeast(0.dp)),
                    meta = meta,
                    seasonCount = seasonCount,
                    showFullReleaseDate = showFullReleaseDate,
                    onOpenSynopsis = { showSynopsisOverlay = true },
                    focusRequester = detailsSectionFocusRequester,
                    companies = if (companies.isEmpty()) null else {
                        {
                            val restoring = pendingRestoreType == RestoreTarget.COMPANY_OR_NETWORK
                            CompanyLogosRow(
                                companies = companies,
                                listState = companyLogosListState,
                                restoreCompanyId = if (!childOverlayVisible && restoring) pendingRestoreCompanyId else null,
                                restoreFocusToken = if (restoring) restoreFocusToken else 0,
                                lastFocusedCompanyId = lastFocusedCompanyId,
                                onLastFocusedCompanyIdChange = { lastFocusedCompanyId = it },
                                onRestoreFocusHandled = { clearPendingRestore() },
                                sectionFocusRequester = detailsSectionFocusRequester,
                                windowResetKey = meta.id,
                                onCompanyClick = { entry ->
                                    entry.company.tmdbId?.let { entityId ->
                                        entry.returnId?.let(::markCompanyRestore)
                                        onNavigateToTmdbEntityBrowse(
                                            if (entry.isNetwork) "network" else "company",
                                            entityId,
                                            entry.company.name,
                                            meta.apiType
                                        )
                                    }
                                }
                            )
                        }
                    }
                )
            }
        }
        }
        }
        }

        TrailerNotice(
            visible = isTrailerPlaying,
            logo = meta.logo.takeIf { !hideLogoDuringTrailer },
            title = meta.name.takeIf { !hideLogoDuringTrailer },
            modifier = Modifier.align(Alignment.BottomStart)
        )

        seasonOptionsDialogSeason?.let { season ->
            val hasPreviousSeasons = remember(season, seasons) {
                seasons.any { it != 0 && it < season }
            }
            SeasonOptionsDialog(
                season = season,
                isFullyWatched = isSeasonFullyWatched(season),
                hasPreviousSeasons = hasPreviousSeasons,
                onDismiss = { seasonOptionsDialogSeason = null },
                onMarkSeasonWatched = {
                    onMarkSeasonWatched(season)
                    seasonOptionsDialogSeason = null
                },
                onMarkSeasonUnwatched = {
                    onMarkSeasonUnwatched(season)
                    seasonOptionsDialogSeason = null
                },
                onMarkPreviousSeasonsWatched = {
                    onMarkPreviousSeasonsWatched(season)
                    seasonOptionsDialogSeason = null
                }
            )
        }

        if (showRatingDialog && titleRatingState.isAvailable) {
            RatingDialog(
                media = titleRatingMedia,
                title = meta.name,
                state = titleRatingState,
                onDismiss = { showRatingDialog = false }
            )
        }

        if (showHeroPlayOptionsDialog && isPlayEnabled) {
            PlayManualOverrideDialog(
                title = meta.name,
                subtitle = nextToWatch?.displayText ?: stringResource(R.string.hero_play),
                onDismiss = { showHeroPlayOptionsDialog = false },
                showPlayManually = showManualPlayOption,
                onPlayManually = {
                    showHeroPlayOptionsDialog = false
                    heroPlayManualClick()
                },
                showStartFromBeginning = nextToWatch?.isResume == true,
                onStartFromBeginning = {
                    showHeroPlayOptionsDialog = false
                    heroPlayStartFromBeginningClick()
                }
            )
        }

        if (showRandomEpisodeOverlay && showRandomEpisodeButton) {
            EpisodeShuffleDialog(
                meta = meta,
                shuffleSettings = episodeShuffle,
                onSaveSettings = onEpisodeShuffleChange,
                watchedEpisodes = watchedEpisodes,
                episodeProgress = episodeProgressMap,
                blurUnwatchedEpisodes = blurUnwatchedEpisodes,
                showManualPlayOption = showManualPlayOption,
                onDismiss = {
                    showRandomEpisodeOverlay = false
                    coroutineScope.launch { randomEpisodeFocusRequester.requestFocusAfterFrames() }
                },
                onPlay = { video ->
                    if (canPlayEpisode(video)) {
                        randomEpisodePlaybackPending = true
                        showRandomEpisodeOverlay = false
                        video.season?.let(onSeasonSelected)
                    }
                    episodeClick(video)
                },
                onPlayManually = { video ->
                    if (canPlayEpisode(video)) {
                        randomEpisodePlaybackPending = true
                        showRandomEpisodeOverlay = false
                        video.season?.let(onSeasonSelected)
                    }
                    episodeManualClick(video)
                },
                onStartFromBeginning = { video ->
                    if (canPlayEpisode(video)) {
                        randomEpisodePlaybackPending = true
                        showRandomEpisodeOverlay = false
                        video.season?.let(onSeasonSelected)
                        markEpisodeRestore(video.id)
                    }
                    onEpisodeStartFromBeginningClick(video)
                }
            )
        }

        selectedComment?.let { review ->
            CommentOverlay(
                review = review,
                episode = if (commentsMode == CommentsMode.EPISODE) commentsEpisodeTarget else null,
                canNavigatePrevious = selectedCommentIndex > 0,
                canNavigateNext = selectedCommentIndex >= 0 && (
                    selectedCommentIndex < comments.lastIndex || canLoadMoreComments || isCommentsLoadingMore
                ),
                isLoadingNext = isCommentsLoadingMore,
                transitionDirection = commentOverlayDirection,
                onPrevious = onShowPreviousComment,
                onNext = onShowNextComment,
                onDismiss = onDismissCommentOverlay
            )
        }

        if (isSharedTrailerOverlayVisible) {
            SharedTrailerOverlay(
                title = selectedSharedTrailer?.name?.takeIf { it.isNotBlank() }
                    ?: selectedSharedTrailer?.type?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.detail_tab_trailer),
                trailerUrl = sharedTrailerUrl,
                trailerAudioUrl = sharedTrailerAudioUrl,
                isLoading = isSharedTrailerLoading,
                errorMessage = sharedTrailerErrorMessage,
                onDismiss = onDismissSharedTrailer,
                onRetry = onRetrySharedTrailer
            )
        }

        meta.description?.takeIf { showSynopsisOverlay && it.isNotBlank() }?.let { synopsis ->
            SynopsisOverlay(
                title = meta.name,
                description = synopsis,
                onDismiss = { showSynopsisOverlay = false }
            )
        }
        if (randomEpisodePlaybackPending) {
            PlaybackHandoffBackdrop(backdropUrl = heroBackdropUrl ?: meta.backdropUrl)
        }
    }
}

@Composable
private fun PlaybackHandoffBackdrop(backdropUrl: String?) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!backdropUrl.isNullOrBlank()) {
            val context = LocalContext.current
            val density = LocalDensity.current
            val configuration = LocalConfiguration.current
            val widthPx = remember(configuration, density) {
                with(density) { configuration.screenWidthDp.dp.roundToPx() }
            }
            val heightPx = remember(configuration, density) {
                with(density) { configuration.screenHeightDp.dp.roundToPx() }
            }
            val request = remember(context, backdropUrl, widthPx, heightPx) {
                ImageRequest.Builder(context)
                    .data(backdropUrl)
                    .crossfade(false)
                    .size(width = widthPx, height = heightPx)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopEnd
            )
        }
    }
}

/** The block [key] of the page fades away while its last part goes up to the logo, which stays. */
private fun Modifier.fadeUnderTheLogo(page: LazyListState, key: String): Modifier = graphicsLayer {
    val block = page.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
    val left = if (block == null || block.offset >= 0) 1f else {
        ((block.offset + block.size) / (0.8f * minOf(block.size.toFloat(), 160.dp.toPx()))).coerceIn(0f, 1f)
    }
    alpha = left * left
    // Without a picture of its own for each block, which the TV would have to keep in memory.
    compositingStrategy = CompositingStrategy.ModulateAlpha
}

/**
 * Artwork of the title over the whole screen. [seedUrl] is the one the previous screen was showing,
 * so entering here does not blink.
 */
@Composable
private fun DetailBackdrop(
    url: String?,
    seedUrl: String?,
    pictureAlpha: () -> Float,
    veilAlpha: () -> Float = { 1f },
    moreVeil: () -> Float = { 0f }
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val widthPx = with(density) { configuration.screenWidthDp.dp.roundToPx() }
    val heightPx = with(density) { configuration.screenHeightDp.dp.roundToPx() }
    val current = rememberUpdatedState(url)
    KaiBackdrop(
        url = { current.value },
        widthPx = widthPx,
        heightPx = heightPx,
        state = rememberKaiBackdropState(seedUrl ?: url),
        pictureAlpha = pictureAlpha,
        veilAlpha = veilAlpha,
        moreVeil = moreVeil,
        modifier = Modifier.fillMaxSize()
    )
}

/** While the trailer has the whole screen: whose it is and how to leave it. */
@Composable
private fun TrailerNotice(visible: Boolean, logo: String?, title: String?, modifier: Modifier) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(420)),
        exit = fadeOut(tween(200)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(start = KaiMargin, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (title != null) {
                KaiLogo(
                    url = logo,
                    title = title,
                    ink = Color.White,
                    maxWidth = 210.dp,
                    maxHeight = 66.dp,
                    alignment = Alignment.BottomStart,
                    titleStyle = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.size(210.dp, 66.dp)
                )
            }
            Text(
                text = tr("Presiona Atrás para salir del tráiler", "Press Back to leave the trailer"),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun BackdropLayer(
    backdropUrl: String?,
    seedUrl: String?,
    trailerUrl: String?,
    trailerAudioUrl: String?,
    isTrailerPlaying: Boolean,
    isBackgroundTrailerPlaying: Boolean,
    pauseBackgroundTrailerOnScroll: Boolean,
    isTrailerPaused: Boolean = false,
    showTrailerControls: Boolean,
    trailerSeekToken: Int,
    trailerSeekDeltaMs: Long,
    onTrailerControlKey: (keyCode: Int, action: Int, repeatCount: Int) -> Boolean,
    onTrailerProgressChanged: (Long, Long) -> Unit,
    onTrailerEnded: () -> Unit,
    isScrolledPastHero: Boolean
) {
    val isBackgroundTrailerPaused =
        isBackgroundTrailerPlaying && pauseBackgroundTrailerOnScroll && isScrolledPastHero
    val isBackgroundTrailerVisible = isBackgroundTrailerPlaying && !isBackgroundTrailerPaused
    val isTrailerPlaybackPaused =
        isTrailerPaused || isBackgroundTrailerPaused || LocalDetailChildOverlayVisible.current
    // Keep the backdrop until the trailer has a frame to show; the request alone can be many
    // seconds ahead of it while the stream is fetched and buffered.
    // Keyed on "any trailer playing" rather than the individual modes: switching between the
    // background and full-screen trailer keeps the same player running, so no new first frame
    // arrives and resetting here would leave the gradient and backdrop stuck on screen.
    val isAnyTrailerPlaying = isTrailerPlaying || isBackgroundTrailerPlaying
    val backgroundTrailerController = LocalBackgroundTrailerController.current
    var isTrailerRendered by remember(isAnyTrailerPlaying, trailerUrl) {
        mutableStateOf(isAnyTrailerPlaying && backgroundTrailerController?.isRendering(trailerUrl) == true)
    }
    val isTrailerShown = isTrailerRendered ||
        (isAnyTrailerPlaying && backgroundTrailerController?.isRendering(trailerUrl) == true)
    val backdropAlphaState = animateFloatAsState(
        targetValue = when {
            isTrailerPlaying && isTrailerShown -> 0f
            isBackgroundTrailerVisible && isTrailerShown -> 0f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 800),
        label = "backdropFade"
    )
    val trailerAlphaState = animateFloatAsState(
        targetValue = when {
            isTrailerPlaying -> 1f
            !isBackgroundTrailerVisible -> 0f
            else -> 1f
        },
        animationSpec = tween(durationMillis = if (isScrolledPastHero) 300 else 800),
        label = "trailerFade"
    )
    val gradientAlphaState = animateFloatAsState(
        targetValue = if (isTrailerPlaying && isTrailerShown) 0f else 1f,
        animationSpec = tween(durationMillis = 800),
        label = "gradientFade"
    )
    // Further down there is more to read, all over the artwork.
    val moreVeil = animateFloatAsState(
        targetValue = if (isScrolledPastHero && !isTrailerPlaying) VEIL_FURTHER_DOWN else 0f,
        animationSpec = tween(durationMillis = 420, easing = KaiEaseBoth),
        label = "moreVeil"
    )
    Box(modifier = Modifier.fillMaxSize()) {
        DetailBackdrop(
            url = backdropUrl,
            seedUrl = seedUrl,
            pictureAlpha = { backdropAlphaState.value },
            veilAlpha = { gradientAlphaState.value },
            moreVeil = { moreVeil.value }
        )
        if (backgroundTrailerController != null) {
            val trailerOwner = remember { "details_backdrop_${System.identityHashCode(Any())}" }
            val latestOnTrailerEnded by rememberUpdatedState(onTrailerEnded)
            val latestOnTrailerProgressChanged by rememberUpdatedState(onTrailerProgressChanged)
            val latestOnTrailerControlKey by rememberUpdatedState(onTrailerControlKey)
            val request = if (isAnyTrailerPlaying && trailerUrl != null) {
                BackgroundTrailerRequest(
                    videoUrl = trailerUrl,
                    audioUrl = trailerAudioUrl,
                    isPaused = isTrailerPlaybackPaused,
                    cropToFill = isBackgroundTrailerPlaying,
                    autoCropLetterbox = isBackgroundTrailerPlaying,
                    seekRequestToken = if (showTrailerControls) trailerSeekToken else 0,
                    seekDeltaMs = if (showTrailerControls) trailerSeekDeltaMs else 0L,
                    alpha = { trailerAlphaState.value },
                    onEnded = { latestOnTrailerEnded() },
                    onFirstFrameRendered = { isTrailerRendered = true },
                    onProgressChanged = { position, duration -> latestOnTrailerProgressChanged(position, duration) },
                    onRemoteKey = { keyCode, action, repeatCount -> latestOnTrailerControlKey(keyCode, action, repeatCount) }
                )
            } else {
                null
            }
            BackgroundTrailerRequestEffect(
                controller = backgroundTrailerController,
                owner = trailerOwner,
                request = request
            )
        } else {
            TrailerPlayer(
                trailerUrl = trailerUrl,
                trailerAudioUrl = trailerAudioUrl,
                isPlaying = isTrailerPlaying || isBackgroundTrailerPlaying,
                isPaused = isTrailerPlaybackPaused,
                seekRequestToken = if (showTrailerControls) trailerSeekToken else 0,
                seekDeltaMs = if (showTrailerControls) trailerSeekDeltaMs else 0L,
                onRemoteKey = onTrailerControlKey,
                onProgressChanged = onTrailerProgressChanged,
                onEnded = onTrailerEnded,
                onError = onTrailerEnded,
                onFirstFrameRendered = { isTrailerRendered = true },
                cropToFill = isBackgroundTrailerPlaying,
                autoCropLetterbox = isBackgroundTrailerPlaying,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = if (isAnyTrailerPlaying) trailerAlphaState.value else 1f
                    }
            )
        }
    }
}
