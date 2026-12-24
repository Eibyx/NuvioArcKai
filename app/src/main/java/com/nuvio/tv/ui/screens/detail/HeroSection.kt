package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.ui.kai.onPicture
import android.widget.Toast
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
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
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.localizedGenreLabel

private val LOGO_WIDTH = 380.dp
private val LOGO_HEIGHT = 138.dp
private val ROOM_OVER_LOGO = 20.dp

/** What [DetailTitle] takes from the page. */
internal val DETAIL_TITLE_HEIGHT = ROOM_OVER_LOGO + LOGO_HEIGHT

/** Whose page it is. It stays in its place while the rest of the page moves under it. */
@Composable
internal fun DetailTitle(logo: String?, name: String) {
    KaiLogo(
        url = logo,
        title = name,
        ink = kaiInk(),
        maxWidth = LOGO_WIDTH,
        maxHeight = LOGO_HEIGHT,
        titleStyle = MaterialTheme.typography.displaySmall.copy(fontSize = if (name.length > 24) 38.sp else 54.sp),
        modifier = Modifier.padding(start = KaiMargin, top = ROOM_OVER_LOGO).size(LOGO_WIDTH, LOGO_HEIGHT)
    )
}

/** First thing under the logo of a title: ratings, facts, synopsis and what can be done with it. */
@Composable
internal fun HeroContentSection(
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
    sites: List<SiteRating> = emptyList(),
    sitesPending: Boolean = false,
    playButtonFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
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
    val facts = remember(meta, seasonCount) {
        heroFacts(meta, seasonCount) { localizedGenreLabel(context, it) }
    }
    val onFocus: (Boolean) -> Unit = { focused -> if (focused) onHeroActionFocused() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = KaiMargin, end = KaiMargin, bottom = 18.dp)
    ) {
        // While the sites answer their line is already there, so nothing jumps.
        if (sites.isNotEmpty() || sitesPending || ratingState.rating != null) {
            Spacer(Modifier.height(15.dp))
            TitleRatingsRow(sites = sites, mine = ratingState.rating, ink = ink)
            Spacer(Modifier.height(9.dp))
        } else {
            Spacer(Modifier.height(12.dp))
        }
        KaiFacts(facts = facts, ink = ink, modifier = Modifier.widthIn(max = 620.dp))
        meta.description?.takeIf { it.isNotBlank() }?.let { synopsis ->
            // The line of the focus is drawn outside of the text: it keeps clear of the facts.
            Spacer(Modifier.height(5.dp + SYNOPSIS_EDGE))
            HeroSynopsis(synopsis = synopsis, onOpen = onShowFullDescription, onFocus = onFocus)
        }
        Spacer(Modifier.height(17.dp))
        Row(
            modifier = Modifier
                // By distance alone the arrow went past the seasons to whichever episode was nearest. In a
                // group of its own: the one that remembers the last button has something to do on exit too.
                .focusProperties {
                    onExit = {
                        if (requestedFocusDirection == FocusDirection.Down) {
                            downFocusRequester?.let { runCatching { it.requestFocus() } }
                        }
                    }
                }
                .focusGroup()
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
                focusRequester = playButtonFocusRequester,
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
                onFocus = onFocus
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
            val mine = ratingState.rating
            KaiRound(
                icon = if (mine != null) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                name = if (mine != null) tr("Tu nota: ${formatRating(mine)}", "Your rating: ${formatRating(mine)}") else tr("Ponerle nota", "Rate it"),
                selected = mine != null,
                onClick = {
                    if (ratingState.isAvailable) {
                        onRateClick()
                    } else {
                        Toast.makeText(
                            context,
                            tr("Para ponerle nota, conecta Trakt, Simkl o AniList en Ajustes", "To rate it, connect Trakt, Simkl or AniList in Settings"),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                },
                onFocus = onFocus
            )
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
            ).onPicture(),
            color = kaiInk().copy(alpha = 0.95f),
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
    val context = LocalContext.current
    KaiPill(
        text = text.orEmpty(),
        icon = Icons.Rounded.PlayArrow,
        selected = true,
        // Without anything to play it keeps the focus and says why. If it let it go, the page would open on
        // the button that takes the title off the list, one press away from losing it.
        dimmed = !enabled,
        height = 42.dp,
        fontSize = 15.sp,
        onClick = {
            if (enabled) onClick() else Toast.makeText(
                context,
                tr(
                    "Ningún complemento activo tiene enlaces para este título, o aún no responden. Revísalos en Ajustes, Complementos.",
                    "No active add-on has links for this title, or they have not answered yet. Check them in Settings, Add-ons."
                ),
                Toast.LENGTH_LONG
            ).show()
        },
        onLongClick = onLongPress.takeIf { enabled },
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
    Column(Modifier.fillMaxSize().padding(start = KaiMargin, top = 76.dp)) {
        Block(290.dp, 86.dp, 18.dp, 0)
        Spacer(Modifier.height(11.dp))
        Block(230.dp, RATINGS_ROW_HEIGHT, 8.dp, 1)
        Spacer(Modifier.height(11.dp))
        Block(300.dp, 13.dp, 7.dp, 1)
        Spacer(Modifier.height(16.dp))
        Block(430.dp, 13.dp, 7.dp, 2)
        Spacer(Modifier.height(7.dp))
        Block(390.dp, 13.dp, 7.dp, 2)
        Spacer(Modifier.height(20.dp))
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
