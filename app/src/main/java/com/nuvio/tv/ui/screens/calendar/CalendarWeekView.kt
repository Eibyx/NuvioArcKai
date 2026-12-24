package com.nuvio.tv.ui.screens.calendar

import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiRound
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiUnderPicture
import com.nuvio.tv.ui.screens.home.ContinueWatchingItem
import com.nuvio.tv.ui.screens.home.NextUpInfo
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val DAY_SHAPE = RoundedCornerShape(20.dp)
private val PICTURE_SHAPE = RoundedCornerShape(12.dp)
private val SPANISH = Locale("es", "PE")
private val HOUR: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", SPANISH)

/** The week at a glance: a column of glass for each day, with what comes out in it. */
@Composable
internal fun CalendarWeekView(
    state: CalendarUiState,
    autoFocus: Boolean,
    onAutoFocused: () -> Unit,
    onEpisodeClick: (NextUpInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    var weeksAway by rememberSaveable { mutableStateOf(0) }
    val monday = remember(state.today, weeksAway) {
        state.today.minusDays(state.today.dayOfWeek.value - 1L).plusWeeks(weeksAway.toLong())
    }
    val days = remember(monday) { List(7) { monday.plusDays(it.toLong()) } }
    val firstRequester = remember { FocusRequester() }
    val arrowRequester = remember { FocusRequester() }
    // Today first, then the next day with something, then any.
    val entryDay = remember(days, state.daysByDate, state.today) {
        val filled = days.filter { state.daysByDate[it]?.items.orEmpty().isNotEmpty() }
        filled.firstOrNull { !it.isBefore(state.today) } ?: filled.lastOrNull()
    }
    val earliest = state.firstMonth.atDay(1)
    val latest = state.lastMonth.atEndOfMonth()

    LaunchedEffect(autoFocus, entryDay, state.isLoaded) {
        if (!autoFocus || !state.isLoaded) return@LaunchedEffect
        repeat(2) { withFrameNanos { } }
        val landed = entryDay != null && runCatching { firstRequester.requestFocus() }.getOrDefault(false)
        if (!landed) runCatching { arrowRequester.requestFocus() }
        onAutoFocused()
    }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 36.dp).padding(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KaiRound(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                name = "Semana anterior",
                onClick = { weeksAway-- },
                enabled = monday.isAfter(earliest),
                size = 32.dp,
                showName = false,
                modifier = Modifier.focusRequester(arrowRequester)
            )
            KaiRound(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                name = "Semana siguiente",
                onClick = { weeksAway++ },
                enabled = days.last().isBefore(latest),
                size = 32.dp,
                showName = false
            )
            Text(
                text = weekInWords(days, weeksAway),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                color = kaiInk().copy(alpha = 0.86f),
                modifier = Modifier.weight(1f)
            )
            if (weeksAway != 0) KaiPill(text = "Volver a esta semana", onClick = { weeksAway = 0 })
        }
        if (!state.isLoaded) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
            return@Column
        }
        if (state.daysByDate.isEmpty()) {
            WeekNote()
            return@Column
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEach { date ->
                Day(
                    date = date,
                    isToday = date == state.today,
                    past = date.isBefore(state.today),
                    items = state.daysByDate[date]?.items.orEmpty(),
                    state = state,
                    firstRequester = if (date == entryDay) firstRequester else null,
                    onEpisodeClick = onEpisodeClick
                )
            }
        }
    }
}

@Composable
private fun RowScope.Day(
    date: LocalDate,
    isToday: Boolean,
    past: Boolean,
    items: List<ContinueWatchingItem.NextUp>,
    state: CalendarUiState,
    firstRequester: FocusRequester?,
    onEpisodeClick: (NextUpInfo) -> Unit
) {
    val ink = kaiInk()
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .kaiGlass(DAY_SHAPE)
            .then(if (isToday) Modifier.border(1.6.dp, ink, DAY_SHAPE) else Modifier)
            .padding(top = 11.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (isToday) "Hoy" else date.dayOfWeek.getDisplayName(TextStyle.SHORT, SPANISH).trimEnd('.').replaceFirstChar(Char::uppercase),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Medium),
                color = ink,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                color = ink
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp).clip(DAY_SHAPE).focusGroup(),
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(items, key = { _, item -> item.calendarKey }) { index, item ->
                val watched = item.calendarKey in state.watchedKeys
                Episode(
                    info = item.info,
                    note = item.info.inWords(watched),
                    faded = past && watched,
                    useThumbnail = state.useEpisodeThumbnails && !(state.blurUnwatchedEpisodes && !watched),
                    onClick = { onEpisodeClick(item.info) },
                    modifier = if (index == 0 && firstRequester != null) Modifier.focusRequester(firstRequester) else Modifier
                )
            }
        }
    }
}

@Composable
private fun Episode(
    info: NextUpInfo,
    note: String,
    faded: Boolean,
    useThumbnail: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ink = kaiInk()
    val context = LocalContext.current
    val density = LocalDensity.current
    val picture = (if (useThumbnail) info.thumbnail else null) ?: info.backdrop ?: info.poster
    val request = remember(picture) {
        val width = with(density) { 112.dp.roundToPx() }
        ImageRequest.Builder(context).data(picture).size(width, width * 9 / 16).build()
    }
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().alpha(if (faded) 0.6f else 1f)) {
        KaiPressable(
            onClick = onClick,
            shape = PICTURE_SHAPE,
            focusedScale = 1.04f,
            onFocus = { focused = it },
            modifier = modifier.fillMaxWidth()
        ) {
            AsyncImage(
                model = request,
                contentDescription = info.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(PICTURE_SHAPE)
            )
        }
        Column(Modifier.kaiUnderPicture(focused, 63.dp, 1.04f, space = 7.dp)) {
            Text(
                text = info.name,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 2.dp, top = 7.dp)
            )
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                color = ink.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}

@Composable
private fun WeekNote() {
    Column(Modifier.padding(top = 60.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Aquí saldrán los próximos episodios",
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp, fontWeight = FontWeight.SemiBold),
            color = kaiInk()
        )
        Text(
            text = "Guarda una serie en tu biblioteca o empieza a verla y su calendario aparecerá solo, con el día y la hora de cada estreno.",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
            color = kaiInk().copy(alpha = 0.78f)
        )
    }
}

private fun weekInWords(days: List<LocalDate>, away: Int): String {
    val month = DateTimeFormatter.ofPattern("MMMM", SPANISH)
    val first = days.first()
    val last = days.last()
    val range = if (first.month == last.month) {
        "del ${first.dayOfMonth} al ${last.dayOfMonth} de ${month.format(last)}"
    } else {
        "del ${first.dayOfMonth} de ${month.format(first)} al ${last.dayOfMonth} de ${month.format(last)}"
    }
    return when (away) {
        0 -> "Esta semana, $range"
        1 -> "La próxima semana, $range"
        -1 -> "La semana pasada, $range"
        else -> range.replaceFirstChar(Char::uppercase)
    }
}

/** "T1 E7, 8:00 p. m.", "E12, visto" or "E8, ya salió". */
private fun NextUpInfo.inWords(watched: Boolean): String {
    val number = if (season > 1) "T$season E$episode" else "E$episode"
    val moment = when {
        watched -> "visto"
        hasAired -> "ya salió"
        // A date without an hour says nothing more than its column does.
        released == null || released.length <= 10 || released.contains("T00:00:00") -> null
        else -> releaseTimestamp?.let {
            HOUR.format(Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())).lowercase(SPANISH)
        }
    }
    return listOfNotNull(number, moment).joinToString(", ")
}
