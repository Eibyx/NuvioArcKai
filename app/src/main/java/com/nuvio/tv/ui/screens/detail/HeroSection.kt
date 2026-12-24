package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.core.util.tr
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.tracking.TrackingRatingState
import com.nuvio.tv.core.util.formatRuntimeMinutes
import com.nuvio.tv.core.util.parseRuntimeMinutes
import com.nuvio.tv.domain.model.EpisodeShuffleSettings
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.NextToWatch
import com.nuvio.tv.domain.model.isSeriesWithWatchableEpisodes
import com.nuvio.tv.domain.model.isWatchedAsOneItem
import com.nuvio.tv.ui.kai.KaiFacts
import com.nuvio.tv.ui.kai.KaiLogo
import com.nuvio.tv.ui.kai.KaiMargin
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiRound
import com.nuvio.tv.ui.kai.animateFloatValue
import com.nuvio.tv.ui.kai.kaiBreathing
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiRating
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.localizedGenreLabel
import java.util.Locale

/** Room the hero takes: what follows shows its first row under it. */
internal val DetailHeroHeight = 346.dp

/**
 * First thing on the page of a title: logo, facts, synopsis and what can be done with it, over its
 * artwork.
 */
@Composable
fun HeroContentSection(
    meta: Meta,
    nextToWatch: NextToWatch?,
    seasonCount: Int,
    onPlayClick: () -> Unit,
    isPlayEnabled: Boolean = true,
    onPlayLongPress: (() -> Unit)? = null,
    isInLibrary: Boolean,
    onToggleLibrary: () -> Unit,
    onLibraryLongPress: () -> Unit,
    isMovieWatched: Boolean,
    isMovieWatchedPending: Boolean,
    onToggleMovieWatched: () -> Unit,
    ratingState: TrackingRatingState = TrackingRatingState(),
    onRateClick: () -> Unit = {},
    trailerAvailable: Boolean = false,
    onTrailerClick: () -> Unit = {},
    showRandomEpisodeButton: Boolean = false,
    episodeShuffle: EpisodeShuffleSettings = EpisodeShuffleSettings(),
    shuffleActionPending: Boolean = false,
    onRandomEpisodeClick: () -> Unit = {},
    randomEpisodeFocusRequester: FocusRequester? = null,
    onChooseArtwork: () -> Unit = {},
    imdbRating: Double? = null,
    tmdbRating: Float? = null,
    playButtonFocusRequester: FocusRequester? = null,
    restorePlayFocusToken: Int = 0,
    onHeroActionFocused: () -> Unit = {},
    onPlayFocusRestored: () -> Unit = {},
    onShowFullDescription: () -> Unit = {}
) {
    val context = LocalContext.current
    val ink = kaiInk()
    val canToggleWatched = remember(meta) {
        meta.isWatchedAsOneItem() || meta.isSeriesWithWatchableEpisodes()
    }
    val facts = remember(meta, seasonCount, imdbRating, tmdbRating) {
        buildList {
            meta.releaseInfo?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
            meta.genres.take(2)
                .map { localizedGenreLabel(context, it) }
                .mapIndexed { index, genre -> if (index == 0) genre else genre.replaceFirstChar(Char::lowercase) }
                .joinToString(", ")
                .takeIf { it.isNotBlank() }
                ?.let(::add)
            if (seasonCount > 0) {
                add(if (seasonCount == 1) tr("1 temporada", "1 season") else tr("$seasonCount temporadas", "$seasonCount seasons"))
            } else {
                parseRuntimeMinutes(meta.runtime)?.let(::formatRuntimeMinutes)?.let(::add)
            }
            val imdb = kaiRating(imdbRating?.toString())
            when {
                imdb != null -> add(imdb)
                tmdbRating != null && tmdbRating > 0f ->
                    add(String.format(Locale.getDefault(), tr("%.1f en TMDB", "%.1f on TMDB"), tmdbRating))
            }
        }
    }
    val onFocus: (Boolean) -> Unit = { focused -> if (focused) onHeroActionFocused() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(DetailHeroHeight)
            .padding(start = KaiMargin, end = KaiMargin, bottom = 18.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        KaiLogo(
            url = meta.logo,
            title = meta.name,
            ink = ink,
            maxWidth = 380.dp,
            maxHeight = 142.dp,
            titleStyle = MaterialTheme.typography.displaySmall.copy(fontSize = if (meta.name.length > 24) 38.sp else 54.sp),
            modifier = Modifier.width(380.dp).height(142.dp)
        )
        Spacer(Modifier.height(12.dp))
        KaiFacts(facts = facts, ink = ink, modifier = Modifier.widthIn(max = 620.dp))
        meta.description?.takeIf { it.isNotBlank() }?.let { synopsis ->
            Spacer(Modifier.height(5.dp))
            HeroSynopsis(synopsis = synopsis, onOpen = onShowFullDescription, onFocus = onFocus)
        }
        Spacer(Modifier.height(15.dp))
        Row(
            modifier = Modifier
                .then(
                    if (playButtonFocusRequester != null) {
                        Modifier.focusRestorer(playButtonFocusRequester)
                    } else {
                        Modifier
                    }
                )
                .focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayButton(
                text = if (isPlayEnabled) nextToWatch?.displayText ?: tr("Ver ahora", "Watch now") else tr("No disponible", "Not available"),
                enabled = isPlayEnabled,
                onClick = onPlayClick,
                onLongPress = onPlayLongPress,
                focusRequester = playButtonFocusRequester.takeIf { isPlayEnabled },
                restoreFocusToken = restorePlayFocusToken,
                onFocusRestored = {
                    onHeroActionFocused()
                    onPlayFocusRestored()
                }
            )
            KaiRound(
                icon = if (isInLibrary) Icons.Rounded.Bookmark else Icons.Rounded.Add,
                name = if (isInLibrary) tr("Quitar de mi lista", "Remove from my list") else tr("Agregar a mi lista", "Add to my list"),
                selected = isInLibrary,
                onClick = onToggleLibrary,
                onLongClick = onLibraryLongPress,
                onFocus = onFocus,
                // Without anything to play the first button cannot take the focus: this one does.
                modifier = if (playButtonFocusRequester != null && !isPlayEnabled) {
                    Modifier.focusRequester(playButtonFocusRequester)
                } else {
                    Modifier
                }
            )
            if (canToggleWatched) {
                KaiRound(
                    icon = Icons.Rounded.Check,
                    name = if (isMovieWatched) tr("Quitar el visto", "Unmark as watched") else tr("Marcar como visto", "Mark as watched"),
                    selected = isMovieWatched,
                    enabled = !isMovieWatchedPending,
                    onClick = onToggleMovieWatched,
                    onFocus = onFocus
                )
            }
            if (ratingState.isAvailable) {
                val mine = ratingState.rating
                KaiRound(
                    icon = if (mine != null) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    name = if (mine != null) tr("Tu nota: ${formatRating(mine)}", "Your rating: ${formatRating(mine)}") else tr("Ponerle nota", "Rate it"),
                    selected = mine != null,
                    onClick = onRateClick,
                    onFocus = onFocus
                )
            }
            if (trailerAvailable) {
                KaiRound(
                    icon = Icons.Rounded.Theaters,
                    name = tr("Ver el tráiler", "Watch the trailer"),
                    onClick = onTrailerClick,
                    onFocus = onFocus
                )
            }
            if (showRandomEpisodeButton) {
                KaiRound(
                    icon = if (episodeShuffle.enabled) Icons.Rounded.Stop else Icons.Rounded.Shuffle,
                    name = if (episodeShuffle.enabled) tr("Apagar el modo al azar", "Turn off random mode") else tr("Episodio al azar", "Random episode"),
                    selected = episodeShuffle.enabled,
                    onClick = { if (!shuffleActionPending) onRandomEpisodeClick() },
                    onFocus = onFocus,
                    modifier = if (randomEpisodeFocusRequester != null) {
                        Modifier.focusRequester(randomEpisodeFocusRequester)
                    } else {
                        Modifier
                    }
                )
            }
            KaiRound(
                icon = Icons.Rounded.Image,
                name = tr("Elegir logo, fondo y póster", "Choose logo, background and poster"),
                onClick = onChooseArtwork,
                onFocus = onFocus
            )
        }
    }
}

/** Two lines of the synopsis. When there is more, it takes the focus and OK opens all of it. */
@Composable
private fun HeroSynopsis(synopsis: String, onOpen: () -> Unit, onFocus: (Boolean) -> Unit) {
    var cut by rememberSaveable(synopsis) { mutableStateOf(false) }
    KaiPressable(
        onClick = onOpen,
        enabled = cut,
        shape = RoundedCornerShape(12.dp),
        focusedScale = 1f,
        onFocus = onFocus,
        // The line of the focus goes around the text without touching it, and the text stays in line
        // with the logo and the buttons.
        modifier = Modifier
            .layout { measurable, constraints ->
                val placed = measurable.measure(constraints)
                val side = SYNOPSIS_SIDE.roundToPx()
                val edge = SYNOPSIS_EDGE.roundToPx()
                layout(placed.width - 2 * side, placed.height - 2 * edge) { placed.place(-side, -edge) }
            }
            .semantics { if (cut) contentDescription = tr("Leer la descripción completa", "Read the full description") }
    ) {
        Text(
            text = synopsis,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                lineHeight = 19.sp,
                textDirection = synopsis.contentTextDirection()
            ),
            color = kaiInk().copy(alpha = 0.9f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (it.hasVisualOverflow != cut) cut = it.hasVisualOverflow },
            modifier = Modifier.padding(horizontal = SYNOPSIS_SIDE, vertical = SYNOPSIS_EDGE).width(440.dp)
        )
    }
}

private val SYNOPSIS_SIDE = 12.dp
private val SYNOPSIS_EDGE = 7.dp

/** The main button of a title, always solid. */
@Composable
internal fun PlayButton(
    text: String?,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    restoreFocusToken: Int = 0,
    onFocusRestored: () -> Unit = {}
) {
    LaunchedEffect(restoreFocusToken) {
        if (restoreFocusToken > 0) focusRequester?.requestFocusAfterFrames()
    }
    KaiPill(
        text = text.orEmpty(),
        icon = Icons.Rounded.PlayArrow,
        selected = true,
        enabled = enabled,
        height = 42.dp,
        fontSize = 15.sp,
        onClick = onClick,
        onLongClick = onLongPress,
        onFocus = { focused -> if (focused) onFocusRestored() },
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(if (text == null) Modifier.semantics { contentDescription = tr("Ver ahora", "Watch now") } else Modifier)
    )
}

/** Where everything will be, while it loads. */
@Composable
internal fun DetailLoading() {
    val pulse = rememberInfiniteTransition(label = "loading").animateFloatValue()
    val ink = kaiInk()
    @Composable
    fun Block(width: Dp, height: Dp, corner: Dp, index: Int) {
        Box(
            Modifier
                .size(width, height)
                .kaiBreathing(pulse, index)
                .background(ink.copy(alpha = 0.14f), RoundedCornerShape(corner))
        )
    }
    Column(Modifier.fillMaxSize().padding(start = KaiMargin, top = 108.dp)) {
        Block(290.dp, 86.dp, 18.dp, 0)
        Spacer(Modifier.height(18.dp))
        Block(300.dp, 13.dp, 7.dp, 1)
        Spacer(Modifier.height(11.dp))
        Block(430.dp, 13.dp, 7.dp, 2)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) {
            Block(146.dp, 42.dp, 21.dp, 2)
            repeat(4) { Block(40.dp, 40.dp, 20.dp, 3 + it) }
        }
        Spacer(Modifier.height(74.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(17.dp)) {
            repeat(5) { Block(176.dp, 99.dp, 14.dp, 3 + it) }
        }
    }
}
