package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.core.util.tr
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarHalf
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.tracking.TrackingRatingState
import com.nuvio.tv.domain.model.MDBListRatings
import com.nuvio.tv.domain.model.Video
import com.nuvio.tv.ui.kai.KaiEaseOut
import com.nuvio.tv.ui.kai.KaiMargin
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiSection
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiNameStyle
import com.nuvio.tv.ui.kai.kaiNoteStyle
import com.nuvio.tv.ui.kai.kaiRing
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.localizeEpisodeTitle
import java.util.Locale

private val BLOCK_HEIGHT = 185.dp
private val CELL_WIDTH = 49.dp
private val CELL_HEIGHT = 41.dp
private val CELL_GAP = 6.dp
private val GRID_PADDING = 17.dp
private val SEASON_LABEL = 36.dp
private val GRID_MOVE = tween<Float>(260, easing = KaiEaseOut)

/** What a site says about the title, already written the way that site counts. */
@Immutable
internal data class SiteRating(val site: String, val value: String)

@Immutable
private class RatingSeason(val number: Int, val episodes: List<Video>)

/** The ratings of every site that has the title, the one most people know first. */
internal fun siteRatings(
    imdb: Double?,
    tmdb: Double?,
    all: MDBListRatings?,
    order: List<String>
): List<SiteRating> {
    val found = LinkedHashMap<String, SiteRating>()
    fun outOfTen(key: String, site: String, value: Double?) {
        if (value != null && value > 0.0) found[key] = SiteRating(site, value.oneDecimal())
    }
    fun outOfHundred(key: String, site: String, value: Double?, percent: Boolean = true) {
        if (value != null && value > 0.0) {
            found[key] = SiteRating(site, value.toInt().toString() + if (percent) " %" else "")
        }
    }
    outOfTen("imdb", "IMDb", all?.imdb ?: imdb)
    outOfHundred("trakt", "Trakt", all?.trakt)
    val fromTmdb = all?.tmdb ?: tmdb
    if (fromTmdb != null && fromTmdb > 10.0) outOfHundred("tmdb", "TMDB", fromTmdb) else outOfTen("tmdb", "TMDB", fromTmdb)
    outOfHundred("metacritic", "Metacritic", all?.metacritic, percent = false)
    outOfHundred("tomatoes", "Rotten T.", all?.tomatoes)
    outOfHundred("audience", tr("Público RT", "RT audience"), all?.audience)
    outOfTen("letterboxd", "Letterboxd", all?.letterboxd)
    outOfTen("mal", "MAL", all?.mal)
    // IMDb leads; the others keep the order chosen in the settings.
    val keys = listOf("imdb") + order.filter { it != "imdb" } + found.keys
    return keys.distinct().mapNotNull(found::get)
}

/** Whether [RatingsSection] would have something to say. */
internal fun hasRatingsToShow(
    sites: List<SiteRating>,
    mine: TrackingRatingState,
    episodes: List<Video>,
    ratings: Map<Pair<Int, Int>, Double>,
    isLoading: Boolean
): Boolean = sites.size > 1 || mine.isAvailable ||
    ((isLoading || ratings.isNotEmpty()) && episodes.any { (it.season ?: 0) > 0 && it.episode != null })

private fun Double.oneDecimal(): String = String.format(Locale.getDefault(), "%.1f", this)

/**
 * What people think of a title: the note of each site, the user's own, and every episode of a
 * series in one picture.
 */
@Composable
internal fun RatingsSection(
    sites: List<SiteRating>,
    mine: TrackingRatingState,
    onRateClick: () -> Unit,
    episodes: List<Video>,
    ratings: Map<Pair<Int, Int>, Double>,
    isLoading: Boolean,
    onEpisodeClick: (Video) -> Unit,
    modifier: Modifier = Modifier,
    sectionFocusRequester: FocusRequester? = null
) {
    val seasons = remember(episodes) {
        episodes.filter { (it.season ?: 0) > 0 && it.episode != null }
            .groupBy { it.season ?: 0 }
            .toSortedMap()
            .map { (number, list) -> RatingSeason(number, list.distinctBy { it.episode }.sortedBy { it.episode }) }
    }
    val showGrid = seasons.isNotEmpty() && (isLoading || ratings.isNotEmpty())

    var row by rememberSaveable { mutableIntStateOf(0) }
    var column by rememberSaveable { mutableIntStateOf(0) }
    var gridFocused by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val note = seasons.getOrNull(row)?.episodes?.getOrNull(column)?.takeIf { gridFocused }?.let { episode ->
        val rating = ratings[(episode.season ?: 0) to (episode.episode ?: 0)]
        tr("T", "S") + "${episode.season} E${episode.episode}  ${episode.title.localizeEpisodeTitle(context)}" +
            (rating?.let { "  ${it.oneDecimal()}" } ?: "")
    }

    KaiSection(title = tr("Calificaciones", "Ratings"), note = note, modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = KaiMargin, end = KaiMargin, top = 12.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            NotesCard(
                sites = sites,
                mine = mine,
                onRateClick = onRateClick,
                modifier = Modifier
                    .then(if (sectionFocusRequester != null) Modifier.focusRequester(sectionFocusRequester) else Modifier)
                    .width(250.dp)
                    .height(BLOCK_HEIGHT)
            )
            if (showGrid) {
                RatingsGrid(
                    seasons = seasons,
                    ratings = ratings,
                    row = row,
                    column = column,
                    onMove = { newRow, newColumn ->
                        row = newRow
                        column = newColumn
                    },
                    onFocus = { gridFocused = it },
                    onEpisodeClick = onEpisodeClick,
                    modifier = Modifier.weight(1f).height(BLOCK_HEIGHT)
                )
            }
        }
    }
}

@Composable
private fun NotesCard(
    sites: List<SiteRating>,
    mine: TrackingRatingState,
    onRateClick: () -> Unit,
    modifier: Modifier
) {
    val context = LocalContext.current
    val ink = kaiInk()
    val shape = RoundedCornerShape(18.dp)
    KaiPressable(
        onClick = {
            if (mine.isAvailable) {
                onRateClick()
            } else {
                Toast.makeText(
                    context,
                    tr("Para ponerle nota, conecta Trakt, Simkl o AniList en Ajustes", "To rate it, connect Trakt, Simkl or AniList in Settings"),
                    Toast.LENGTH_LONG
                ).show()
            }
        },
        shape = shape,
        focusedScale = 1.03f,
        contentAlignment = Alignment.TopStart,
        modifier = modifier
    ) {
        Column(Modifier.fillMaxSize().kaiGlass(shape).padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = sites.firstOrNull()?.value ?: "–",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 50.sp,
                        lineHeight = 54.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = ink,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = mine.rating?.let { tr("Tu nota: ${formatRating(it)}", "Your rating: ${formatRating(it)}") } ?: tr("Tu nota", "Your rating"),
                        style = kaiNoteStyle(),
                        color = ink.copy(alpha = 0.75f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Row {
                        val stars = (mine.rating ?: 0.0) / 2.0
                        repeat(5) { index ->
                            Icon(
                                imageVector = when {
                                    stars >= index + 0.75 -> Icons.Rounded.Star
                                    stars >= index + 0.25 -> Icons.Rounded.StarHalf
                                    else -> Icons.Rounded.StarOutline
                                },
                                contentDescription = null,
                                tint = ink,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            sites.take(8).chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    pair.forEach { rating ->
                        Row(Modifier.weight(1f)) {
                            Text(
                                text = rating.site,
                                style = kaiNoteStyle().copy(fontSize = 12.sp),
                                color = ink.copy(alpha = 0.85f),
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                            Text(rating.value, style = kaiNameStyle().copy(fontSize = 12.sp), color = ink, maxLines = 1)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Every episode of the series as one picture: a single stop for the focus, and the arrows move
 * inside of it. Drawn on one canvas, so a series with hundreds of episodes costs the same.
 */
@Composable
private fun RatingsGrid(
    seasons: List<RatingSeason>,
    ratings: Map<Pair<Int, Int>, Double>,
    row: Int,
    column: Int,
    onMove: (row: Int, column: Int) -> Unit,
    onFocus: (Boolean) -> Unit,
    onEpisodeClick: (Video) -> Unit,
    modifier: Modifier
) {
    val ink = kaiInk()
    val shape = RoundedCornerShape(18.dp)
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val numberStyle = kaiNameStyle().copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    val written = remember(numberStyle) { HashMap<String, TextLayoutResult>() }
    fun layout(text: String) = written.getOrPut(text) { measurer.measure(text, numberStyle) }
    var focused by remember { mutableStateOf(false) }
    var space by remember { mutableStateOf(Size.Zero) }
    val scrollX = remember { Animatable(0f) }
    val scrollY = remember { Animatable(0f) }
    val stepX = with(density) { (CELL_WIDTH + CELL_GAP).toPx() }
    val stepY = with(density) { (CELL_HEIGHT + CELL_GAP).toPx() }
    val current = seasons[row.coerceIn(seasons.indices)]
    val longest = remember(seasons) { seasons.maxOf { it.episodes.size } }
    val ringBrush = NuvioTheme.focusRing.brush()

    // The cell in use stays in sight, with the next one showing.
    LaunchedEffect(column, space, stepX, longest) {
        if (space == Size.Zero) return@LaunchedEffect
        scrollX.animateTo(follow(scrollX.value, column, stepX, space.width, longest), GRID_MOVE)
    }
    LaunchedEffect(row, space, stepY) {
        if (space == Size.Zero) return@LaunchedEffect
        scrollY.animateTo(follow(scrollY.value, row, stepY, space.height, seasons.size), GRID_MOVE)
    }

    Row(
        modifier = modifier
            .kaiGlass(shape)
            .kaiRing(ringBrush, shape, visible = { if (focused) 1f else 0f })
            .onFocusChanged {
                focused = it.isFocused
                onFocus(it.isFocused)
            }
            .onKeyEvent { event ->
                val moved = when (event.key) {
                    Key.DirectionRight -> if (column < current.episodes.lastIndex) row to column + 1 else null
                    Key.DirectionLeft -> if (column > 0) row to column - 1 else null
                    Key.DirectionDown -> seasons.getOrNull(row + 1)
                        ?.let { row + 1 to column.coerceAtMost(it.episodes.lastIndex) }
                    Key.DirectionUp -> seasons.getOrNull(row - 1)
                        ?.let { row - 1 to column.coerceAtMost(it.episodes.lastIndex) }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (event.type == KeyEventType.KeyUp) {
                            current.episodes.getOrNull(column)?.let(onEpisodeClick)
                        }
                        return@onKeyEvent true
                    }
                    else -> null
                }
                if (moved == null) return@onKeyEvent false
                if (event.type == KeyEventType.KeyDown) onMove(moved.first, moved.second)
                true
            }
            .focusable()
            .semantics { contentDescription = tr("Nota de cada episodio", "Rating of each episode") }
            .padding(GRID_PADDING)
    ) {
        Canvas(Modifier.width(SEASON_LABEL).fillMaxHeight().clipToBounds()) {
            seasons.forEachIndexed { index, season ->
                val top = index * stepY - scrollY.value
                if (top > size.height || top + stepY < 0f) return@forEachIndexed
                val text = layout(tr("T${season.number}", "S${season.number}"))
                drawText(text, ink, Offset(0f, top + (CELL_HEIGHT.toPx() - text.size.height) / 2f))
            }
        }
        Canvas(
            Modifier.weight(1f).fillMaxHeight().clipToBounds()
        ) {
            if (space != size) space = size
            val cell = Size(CELL_WIDTH.toPx(), CELL_HEIGHT.toPx())
            val corner = CornerRadius(9.dp.toPx())
            val firstColumn = (scrollX.value / stepX).toInt().coerceAtLeast(0)
            val lastColumn = ((scrollX.value + size.width) / stepX).toInt()
            seasons.forEachIndexed { index, season ->
                val top = index * stepY - scrollY.value
                if (top > size.height || top + stepY < 0f) return@forEachIndexed
                for (n in firstColumn..minOf(lastColumn, longest - 1)) {
                    val at = Offset(n * stepX - scrollX.value, top)
                    val episode = season.episodes.getOrNull(n)
                    val rating = episode?.let { ratings[season.number to (it.episode ?: 0)] }
                    val fill = rating?.let(::ratingColor)
                    if (fill != null) {
                        drawRoundRect(fill, at, cell, corner)
                    } else {
                        drawRoundRect(
                            color = ink.copy(alpha = if (episode != null) 0.30f else 0.12f),
                            topLeft = at,
                            size = cell,
                            cornerRadius = corner,
                            style = Stroke(1.dp.toPx())
                        )
                    }
                    if (episode != null) {
                        val text = layout(rating?.oneDecimal() ?: "–")
                        drawText(
                            text,
                            if (fill == null) ink else if (fill.luminance() > 0.26f) Color(0xFF0B1020) else Color.White,
                            Offset(at.x + (cell.width - text.size.width) / 2f, at.y + (cell.height - text.size.height) / 2f)
                        )
                    }
                    if (focused && index == row && n == column) {
                        val out = 2.dp.toPx()
                        drawRoundRect(
                            color = ink,
                            topLeft = at + Offset(out / 2f, out / 2f),
                            size = Size(cell.width - out, cell.height - out),
                            cornerRadius = corner,
                            style = Stroke(out)
                        )
                    }
                }
            }
        }
    }
}

private fun follow(now: Float, index: Int, step: Float, space: Float, count: Int): Float {
    val start = index * step
    val limit = (count * step - space).coerceAtLeast(0f)
    return when {
        start - step < now -> start - step
        start + step * 2 > now + space -> start + step * 2 - space
        else -> now
    }.coerceIn(0f, limit)
}

/** From violet, the lowest, to yellow, the best. */
private fun ratingColor(value: Double): Color {
    val stops = RATING_COLORS
    val above = stops.indexOfFirst { value < it.first }
    if (above == 0) return stops.first().second
    if (above < 0) return stops.last().second
    val (from, low) = stops[above - 1]
    val (to, high) = stops[above]
    return lerp(low, high, ((value - from) / (to - from)).toFloat())
}

private val RATING_COLORS = listOf(
    5.0 to Color(0xFF4B2A83),
    6.5 to Color(0xFF5A3BA6),
    7.4 to Color(0xFF5B4BBE),
    7.9 to Color(0xFF3B74C8),
    8.3 to Color(0xFF1F9FAB),
    8.8 to Color(0xFF45C28A),
    9.2 to Color(0xFF93DD78),
    9.6 to Color(0xFFECEE6C)
)
