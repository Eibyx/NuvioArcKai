package com.nuvio.tv.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nuvio.tv.core.player.BackgroundTrailerRequest
import com.nuvio.tv.core.player.LocalBackgroundTrailerController
import com.nuvio.tv.ui.components.BackgroundTrailerRequestEffect
import com.nuvio.tv.ui.components.TrailerPlayer
import com.nuvio.tv.ui.components.heroAgeRatingBadgeText
import com.nuvio.tv.ui.components.rememberHeroStatusBadgeText
import com.nuvio.tv.ui.kai.KaiBackdrop
import com.nuvio.tv.ui.kai.KaiEaseOut
import com.nuvio.tv.ui.kai.KaiHeroText
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiRating

@Composable
internal fun ModernHeroScene(
    state: () -> ModernHeroSceneState,
    modifier: Modifier,
    requestWidthPx: Int,
    requestHeightPx: Int,
    onTrailerEnded: () -> Unit,
    onFirstFrameRendered: () -> Unit
) {
    val latestState = rememberUpdatedState(state)
    val shouldPlay by remember { derivedStateOf { latestState.value().shouldPlayTrailer } }
    val trailerRendered by remember { derivedStateOf { latestState.value().trailerFirstFrameRendered } }
    val trailerProgress = animateFloatAsState(
        targetValue = if (shouldPlay && trailerRendered) 1f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "heroBackdropTrailerCrossfadeProgress"
    )
    // Coming back from a title starts from the artwork that was on screen, and a title whose data
    // is still on its way keeps the previous one instead of showing the add-on's for an instant.
    val held = remember { mutableStateOf(HeroBackdropState.lastDisplayedUrl) }
    val backdrop = remember {
        derivedStateOf {
            val current = latestState.value()
            current.heroBackdrop?.takeUnless { current.enrichmentActive } ?: held.value ?: current.heroBackdrop
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { backdrop.value }.collect { if (it != null) held.value = it }
    }
    KaiBackdrop(
        url = { backdrop.value },
        widthPx = requestWidthPx,
        heightPx = requestHeightPx,
        modifier = modifier,
        pictureAlpha = { 1f - trailerProgress.value },
        onShown = HeroBackdropState::update
    )

    val latestOnTrailerEnded by rememberUpdatedState(onTrailerEnded)
    val latestOnFirstFrameRendered by rememberUpdatedState(onFirstFrameRendered)
    val trailer by remember {
        derivedStateOf {
            latestState.value().let { Triple(it.trailerUrl, it.trailerAudioUrl, it.trailerMuted) }
        }
    }
    val trailerUrl = if (shouldPlay) trailer.first else null
    val backgroundTrailerController = LocalBackgroundTrailerController.current
    if (backgroundTrailerController != null) {
        val request = remember(trailerUrl, trailer.second, trailer.third) {
            trailerUrl?.let { url ->
                BackgroundTrailerRequest(
                    videoUrl = url,
                    audioUrl = trailer.second,
                    muted = trailer.third,
                    autoCropLetterbox = true,
                    bounds = null,
                    overscanZoom = 1f,
                    alpha = { trailerProgress.value },
                    onEnded = { latestOnTrailerEnded() },
                    onFirstFrameRendered = { latestOnFirstFrameRendered() }
                )
            }
        }
        BackgroundTrailerRequestEffect(
            controller = backgroundTrailerController,
            owner = HOME_HERO_TRAILER_OWNER,
            request = request
        )
    } else if (trailerUrl != null) {
        key(latestState.value().trailerPlaybackKey ?: trailerUrl) {
            TrailerPlayer(
                trailerUrl = trailerUrl,
                trailerAudioUrl = trailer.second,
                isPlaying = true,
                onEnded = onTrailerEnded,
                onFirstFrameRendered = onFirstFrameRendered,
                muted = trailer.third,
                cropToFill = true,
                overscanZoom = MODERN_TRAILER_OVERSCAN_ZOOM,
                modifier = modifier.graphicsLayer { alpha = trailerProgress.value }
            )
        }
    }
}

/**
 * Logo, facts and synopsis of the title in focus. The next title slides in while the previous one
 * fades, and a change that only fills in details of the same title does not move anything.
 */
@Composable
internal fun HeroTitleBlock(
    previewProvider: () -> HeroPreview?,
    enrichmentActive: () -> Boolean = { false },
    showImdbRatings: Boolean,
    mdbListShowOnHero: Boolean = false,
    mdbListRatingOrder: List<String> = com.nuvio.tv.domain.model.MDBListSettings.DEFAULT_RATING_ORDER,
    descriptionAutoScrollEnabled: Boolean = false,
    modifier: Modifier = Modifier
) {
    // The providers read hero state that is rewritten on every focus move, often with an equal
    // value. Deriving the pair recomposes this block only when what it shows actually changes.
    val latestPreviewProvider = rememberUpdatedState(previewProvider)
    val latestEnrichmentActive = rememberUpdatedState(enrichmentActive)
    val displayInputs by remember {
        derivedStateOf { latestPreviewProvider.value() to latestEnrichmentActive.value() }
    }
    val currentPreview = displayInputs.first
    val isEnriching = displayInputs.second

    var stablePreview by remember { mutableStateOf<HeroPreview?>(null) }
    LaunchedEffect(Unit) {
        snapshotFlow { displayInputs }.collect { (preview, enriching) ->
            if (!enriching && preview != null) {
                if (stablePreview != preview) stablePreview = preview
            } else if (enriching) {
                if (stablePreview != null) stablePreview = null
            }
        }
    }

    val displayPreview = if (!isEnriching && currentPreview != null) currentPreview else stablePreview
    val ink = kaiInk()
    AnimatedContent(
        targetState = displayPreview,
        contentKey = { preview -> preview?.let { it.title to it.logo } },
        transitionSpec = {
            (fadeIn(tween(420, delayMillis = 60, easing = KaiEaseOut)) +
                slideInHorizontally(tween(520, easing = KaiEaseOut)) { it / 16 })
                .togetherWith(fadeOut(tween(180)))
                .using(SizeTransform(clip = false) { _, _ -> snap() })
        },
        contentAlignment = Alignment.BottomStart,
        label = "heroText",
        modifier = modifier
    ) { preview ->
        if (preview == null) {
            Spacer(Modifier.size(1.dp))
        } else {
            val ratings = preview.mdbListRatings
                ?.takeIf { mdbListShowOnHero && showImdbRatings && !it.isEmpty() }
            KaiHeroText(
                logo = preview.logo,
                title = preview.title,
                facts = heroFacts(preview, showImdbRatings && ratings == null),
                synopsis = preview.description,
                ink = ink,
                autoScroll = descriptionAutoScrollEnabled,
                factsEnd = ratings?.let {
                    {
                        com.nuvio.tv.ui.components.MDBListRatingsRow(
                            ratings = it,
                            maxItems = 3,
                            order = mdbListRatingOrder
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun heroFacts(preview: HeroPreview, showRating: Boolean): List<String> {
    val context = LocalContext.current
    val status = rememberHeroStatusBadgeText(preview.statusText, preview.isSeries)
    return remember(preview, showRating, status, context) {
        // Only a title in progress carries a highlight ("quedan 11 min") and an episode.
        val inProgress = !preview.secondaryHighlightText.isNullOrBlank()
        val genres = preview.genres.list.filter { it.isNotBlank() }
            .take(if (inProgress) 1 else 2)
            .map { com.nuvio.tv.ui.util.localizedGenreLabel(context, it) }
        listOfNotNull(
            preview.secondaryHighlightText?.trim()?.lowercase()?.replaceFirstChar(Char::uppercase),
            preview.contentTypeText.takeIf { inProgress || genres.isEmpty() },
            preview.yearText.takeUnless { inProgress },
            genres.mapIndexed { index, genre -> if (index == 0) genre else genre.lowercase() }
                .joinToString(", "),
            preview.runtimeText,
            if (showRating) kaiRating(preview.imdbText) else null,
            heroAgeRatingBadgeText(preview.ageRatingText),
            status?.lowercase()?.replaceFirstChar(Char::uppercase)
        ).filter { it.isNotBlank() }
    }
}

internal const val HOME_HERO_TRAILER_OWNER = "home_hero"
