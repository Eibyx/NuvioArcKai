package com.nuvio.tv.ui.screens.cast

import com.nuvio.tv.core.util.tr
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusGroup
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Place
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.artwork.withChosenArtwork
import com.nuvio.tv.core.tmdb.TmdbKeyResult
import com.nuvio.tv.core.util.firstGraphemeOrNull
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PersonCredit
import com.nuvio.tv.domain.model.PersonDetail
import com.nuvio.tv.domain.model.PersonPhoto
import com.nuvio.tv.ui.components.posteroptions.PosterOptionsHost
import com.nuvio.tv.ui.kai.KaiArtwork
import com.nuvio.tv.ui.kai.KaiCoverCard
import com.nuvio.tv.ui.kai.KaiFacts
import com.nuvio.tv.ui.kai.KaiGlassPaint
import com.nuvio.tv.ui.kai.KaiMargin
import com.nuvio.tv.ui.kai.KaiPicture
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiSectionTitle
import com.nuvio.tv.ui.kai.PillShape
import com.nuvio.tv.ui.kai.animateFloatValue
import com.nuvio.tv.ui.kai.kaiBreathing
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.rememberKaiGridSpec
import com.nuvio.tv.ui.kai.rememberKaiRowSpec
import com.nuvio.tv.ui.screens.settings.TmdbKeyDialog
import java.time.LocalDate
import java.util.Locale

/**
 * Page of an actor or of anyone else who made a title: the photo and who the person is at the left,
 * and at the right a summary, every title by job and the photos. The page takes the colours of the
 * photo.
 */
@Composable
fun CastDetailScreen(
    viewModel: CastDetailViewModel = hiltViewModel(),
    onBackPress: () -> Unit,
    onNavigateToDetail: (itemId: String, itemType: String, addonBaseUrl: String?) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val watchedFilms by viewModel.watchedMovieIds.collectAsStateWithLifecycle()
    val watchedSeries by viewModel.watchedSeriesIds.collectAsStateWithLifecycle()
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val radius by viewModel.posterCardCornerRadiusDp.collectAsStateWithLifecycle()
    val options by viewModel.posterOptions.state.collectAsStateWithLifecycle()

    BackHandler { onBackPress() }

    Box(Modifier.fillMaxSize()) {
        when (val state = uiState) {
            is CastDetailUiState.Loading -> PersonLoading(viewModel.personName)
            is CastDetailUiState.Error -> PersonError(viewModel.personName, state, viewModel::saveKey, viewModel::retry)
            is CastDetailUiState.Success -> PersonPage(
                person = state.personDetail,
                photos = photos,
                cornerRadius = radius.dp,
                isWatched = { item -> item.id in if (item.apiType == "movie") watchedFilms else watchedSeries },
                onPhotosWanted = viewModel::loadPhotos,
                onOpen = { item -> onNavigateToDetail(item.id, item.apiType, null) },
                onOptions = { item -> viewModel.posterOptions.show(item, null) }
            )
        }
        PosterOptionsHost(
            state = options,
            controller = viewModel.posterOptions,
            onNavigateToDetail = { id, type, addonBaseUrl ->
                onNavigateToDetail(id, type, addonBaseUrl.takeIf { it.isNotBlank() })
            }
        )
    }
}

private val PHOTO = DpSize(236.dp, 354.dp)
private val PHOTO_SHAPE = RoundedCornerShape(26.dp)
private val RIGHT_START = 30.dp
private const val COLUMNS = 5
private val GAP = 15.dp

/** The page without what loads it, so it can be shown with any data. */
@Composable
internal fun PersonPage(
    person: PersonDetail,
    photos: List<PersonPhoto>?,
    cornerRadius: Dp,
    isWatched: (MetaPreview) -> Boolean,
    onPhotosWanted: () -> Unit,
    onOpen: (MetaPreview) -> Unit,
    onOptions: (MetaPreview) -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(person.profilePhoto) {
        // The colours of the page come from the photo, as in the pages of the titles.
        person.profilePhoto?.let { url -> KaiArtwork.colorsOf(context, url)?.let(KaiArtwork::show) }
    }

    var tab by rememberSaveable(person.tmdbId) { mutableStateOf(PersonTab.FILMOGRAPHY) }
    var job by rememberSaveable(person.tmdbId) { mutableStateOf(firstPersonJob(person.filmography, person.knownFor)) }
    var media by rememberSaveable(person.tmdbId) { mutableStateOf(PersonMedia.ALL) }
    var order by rememberSaveable(person.tmdbId) { mutableStateOf(PersonOrder.NEWEST) }
    // What was opened, to come back to it.
    var opened by rememberSaveable(person.tmdbId) { mutableStateOf<String?>(null) }
    val tabRequester = remember { FocusRequester() }
    val openTitle: (MetaPreview) -> Unit = { item ->
        opened = item.key()
        onOpen(item)
    }

    Row(Modifier.fillMaxSize()) {
        PersonCard(person, Modifier.padding(start = KaiMargin, top = 34.dp))
        Column(Modifier.weight(1f).padding(top = 32.dp)) {
            PersonHeading(person, Modifier.padding(start = RIGHT_START, end = KaiMargin))
            PersonTabs(
                selected = tab,
                requester = tabRequester,
                onSelect = { tab = it },
                modifier = Modifier.padding(start = RIGHT_START, top = 14.dp, bottom = 4.dp)
            )
            when (tab) {
                PersonTab.SUMMARY -> PersonSummary(person, cornerRadius, isWatched, openTitle, onOptions)
                PersonTab.FILMOGRAPHY -> PersonTitles(
                    person = person,
                    job = job,
                    media = media,
                    order = order,
                    cornerRadius = cornerRadius,
                    opened = opened,
                    onJob = { job = it },
                    onMedia = { media = it },
                    onOrder = { order = it },
                    onNothingToFocus = { runCatching { tabRequester.requestFocus() } },
                    isWatched = isWatched,
                    onOpen = openTitle,
                    onOptions = onOptions
                )
                PersonTab.PHOTOS -> {
                    LaunchedEffect(Unit) { onPhotosWanted() }
                    PersonPhotos(person.name, photos)
                }
            }
        }
    }
}

private fun MetaPreview.key(): String = "$apiType:$id"

/** The large photo and, under it in a piece of glass, when and where the person was born. */
@Composable
private fun PersonCard(person: PersonDetail, modifier: Modifier = Modifier) {
    Column(modifier.width(PHOTO.width)) {
        KaiPicture(
            url = person.profilePhoto,
            size = PHOTO,
            shape = PHOTO_SHAPE,
            description = person.name,
            alignment = Alignment.TopCenter,
            placeholder = { PersonInitial(person.name, 96) }
        )
        val facts = remember(person) {
            listOfNotNull(
                personBirth(person.birthday, person.deathday, LocalDate.now())?.let { Icons.Rounded.Cake to it },
                person.placeOfBirth?.takeIf { it.isNotBlank() }?.let { Icons.Rounded.Place to it },
                personCount(person.filmography)?.let { Icons.Rounded.Movie to it }
            )
        }
        if (facts.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .padding(top = 13.dp)
                    .fillMaxWidth()
                    .kaiGlass(RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                facts.forEach { (icon, text) -> PersonFact(icon, text) }
            }
        }
    }
}

@Composable
private fun PersonFact(icon: ImageVector, text: String) {
    val ink = kaiInk()
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = ink.copy(alpha = 0.75f), modifier = Modifier.size(15.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 14.sp),
            color = ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PersonInitial(name: String, size: Int) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = name.firstGraphemeOrNull()?.uppercase().orEmpty(),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = size.sp),
            color = kaiInk().copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun PersonHeading(person: PersonDetail, modifier: Modifier = Modifier) {
    val ink = kaiInk()
    Column(modifier) {
        Text(
            text = person.name,
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = if (person.name.length > 24) 30.sp else 38.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.Bold
            ),
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val known = remember(person) {
            val best = personTitles(person.filmography, firstPersonJob(person.filmography, person.knownFor), PersonMedia.ALL, PersonOrder.POPULAR)
            listOfNotNull(person.knownFor?.let(::personJobName)) + best.take(2).map { it.item.name }
        }
        KaiFacts(known, ink = ink.copy(alpha = 0.86f), modifier = Modifier.padding(top = 3.dp))
    }
}

/** The three parts of the page, each one in its own piece of glass. */
@Composable
private fun PersonTabs(
    selected: PersonTab,
    requester: FocusRequester,
    onSelect: (PersonTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.focusRestorer(requester).focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PersonTab.entries.forEach { tab ->
            val isSelected = tab == selected
            KaiPill(
                text = tab.title,
                onClick = { onSelect(tab) },
                selected = isSelected,
                height = 32.dp,
                fontSize = 13.sp,
                modifier = Modifier
                    .then(if (isSelected) Modifier.focusRequester(requester) else Modifier)
                    .semantics {
                        role = Role.Tab
                        this.selected = isSelected
                    }
            )
        }
    }
}

// Every title -------------------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PersonTitles(
    person: PersonDetail,
    job: String?,
    media: PersonMedia,
    order: PersonOrder,
    cornerRadius: Dp,
    opened: String?,
    onJob: (String?) -> Unit,
    onMedia: (PersonMedia) -> Unit,
    onOrder: (PersonOrder) -> Unit,
    onNothingToFocus: () -> Unit,
    isWatched: (MetaPreview) -> Boolean,
    onOpen: (MetaPreview) -> Unit,
    onOptions: (MetaPreview) -> Unit
) {
    val titles = remember(person, job, media, order) { personTitles(person.filmography, job, media, order) }
    val jobs = remember(person) { personJobs(person.filmography) }
    val grid = rememberLazyGridState()
    val start = remember { FocusRequester() }
    // Taken once: the filters change the titles while the focus is on them.
    val startKey = remember { opened?.takeIf { key -> titles.any { it.item.key() == key } } ?: titles.firstOrNull()?.item?.key() }
    var placed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (placed && opened == null) return@LaunchedEffect
        placed = true
        if (startKey == null) {
            onNothingToFocus()
            return@LaunchedEffect
        }
        val index = titles.indexOfFirst { it.item.key() == startKey }
        // The first row is already on screen, under the filters.
        if (index >= COLUMNS && grid.layoutInfo.visibleItemsInfo.none { it.key == startKey }) grid.scrollToItem(index + 1)
        repeat(20) {
            withFrameNanos { }
            if (runCatching { start.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
        }
    }

    CompositionLocalProvider(LocalBringIntoViewSpec provides rememberKaiGridSpec(above = 66.dp, below = 62.dp)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(COLUMNS),
            state = grid,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = RIGHT_START, end = KaiMargin, top = 6.dp, bottom = 34.dp),
            horizontalArrangement = Arrangement.spacedBy(GAP),
            verticalArrangement = Arrangement.spacedBy(17.dp)
        ) {
            item(key = "filters", span = { GridItemSpan(maxLineSpan) }) {
                PersonFilters(jobs, job, media, order, titles.size, onJob, onMedia, onOrder)
            }
            if (titles.isEmpty()) {
                item(key = "none", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = tr("No hay títulos con estos filtros.", "No titles with these filters."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = kaiInk().copy(alpha = 0.8f),
                        modifier = Modifier.padding(vertical = 26.dp)
                    )
                }
            }
            itemsIndexed(titles, key = { _, credit -> credit.item.key() }, contentType = { _, _ -> "title" }) { _, credit ->
                PersonTitle(
                    credit = credit,
                    width = TITLE_WIDTH,
                    cornerRadius = cornerRadius,
                    watched = isWatched(credit.item),
                    onOpen = onOpen,
                    onOptions = onOptions,
                    focusModifier = if (credit.item.key() == startKey) Modifier.focusRequester(start) else Modifier
                )
            }
        }
    }
}

private val TITLE_WIDTH = 104.dp

/** The cover with its name and, under it, the year and who the person was in it. */
@Composable
private fun PersonTitle(
    credit: PersonCredit,
    width: Dp,
    cornerRadius: Dp,
    watched: Boolean,
    onOpen: (MetaPreview) -> Unit,
    onOptions: (MetaPreview) -> Unit,
    focusModifier: Modifier = Modifier
) {
    val item = credit.item.withChosenArtwork()
    // The cell of the grid is a little wider than the cover.
    Box { KaiCoverCard(
        image = item.poster,
        fallback = item.rawPosterUrl,
        name = item.name,
        note = remember(credit) { listOfNotNull(item.releaseInfo, credit.roles.firstOrNull()).joinToString(" · ") },
        width = width,
        height = width * 1.5f,
        cornerRadius = cornerRadius,
        watched = watched,
        focusModifier = focusModifier,
        onClick = { onOpen(item) },
        onLongClick = { onOptions(item) },
        over = {
            val rating = remember(credit) { credit.rating?.takeIf { credit.votes > 0 } }
            if (rating != null) {
                Text(
                    text = "★ " + String.format(Locale.getDefault(), "%.1f", rating),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .kaiGlass(RATING_GLASS, PillShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    ) }
}

private val RATING_GLASS = KaiGlassPaint(
    top = Color.Black.copy(alpha = 0.6f),
    bottom = Color.Black.copy(alpha = 0.68f),
    rimTop = Color.White.copy(alpha = 0.22f),
    rimBottom = Color.White.copy(alpha = 0.06f)
)

/** One line that scrolls: films or series, the order, and the jobs when there is more than one. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PersonFilters(
    jobs: List<Pair<String, Int>>,
    job: String?,
    media: PersonMedia,
    order: PersonOrder,
    count: Int,
    onJob: (String?) -> Unit,
    onMedia: (PersonMedia) -> Unit,
    onOrder: (PersonOrder) -> Unit
) {
    CompositionLocalProvider(LocalBringIntoViewSpec provides rememberKaiRowSpec(60.dp)) {
        LazyRow(
            modifier = Modifier.fillMaxWidth().focusRestorer().focusGroup(),
            contentPadding = PaddingValues(vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(PersonMedia.entries, key = { it.name }) { one ->
                KaiPill(text = one.title, onClick = { onMedia(one) }, selected = one == media)
            }
            item(key = "order") {
                KaiPill(text = order.title, icon = Icons.AutoMirrored.Rounded.Sort, onClick = { onOrder(order.next()) })
            }
            if (jobs.size > 1) {
                item(key = "every-job") {
                    KaiPill(text = tr("Todos sus trabajos", "All jobs"), onClick = { onJob(null) }, selected = job == null, modifier = Modifier.padding(start = 10.dp))
                }
                items(jobs, key = { "job-${it.first}" }) { (name, total) ->
                    KaiPill(text = "${personJobName(name)} $total", onClick = { onJob(name) }, selected = job == name)
                }
            } else {
                item(key = "count") {
                    Text(
                        text = if (count == 1) tr("1 título", "1 title") else tr("$count títulos", "$count titles"),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = kaiInk().copy(alpha = 0.75f),
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }
    }
}

// Summary -----------------------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PersonSummary(
    person: PersonDetail,
    cornerRadius: Dp,
    isWatched: (MetaPreview) -> Boolean,
    onOpen: (MetaPreview) -> Unit,
    onOptions: (MetaPreview) -> Unit
) {
    val best = remember(person) {
        personTitles(person.filmography, firstPersonJob(person.filmography, person.knownFor), PersonMedia.ALL, PersonOrder.POPULAR).take(16)
    }
    val next = remember(person) { personUpcoming(person.filmography, LocalDate.now()).take(12) }
    var reading by remember { mutableStateOf(false) }
    val biography = person.biography?.takeIf { it.isNotBlank() }

    CompositionLocalProvider(LocalBringIntoViewSpec provides rememberKaiGridSpec(above = 50.dp, below = 62.dp)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 10.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (biography != null) {
                item(key = "life") {
                    KaiPressable(
                        onClick = { reading = true },
                        shape = RoundedCornerShape(20.dp),
                        focusedScale = 1.012f,
                        modifier = Modifier.padding(start = RIGHT_START, end = KaiMargin)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().kaiGlass(RoundedCornerShape(20.dp)).padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            KaiSectionTitle(tr("Biografía", "Biography"))
                            Text(
                                text = biography,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp),
                                color = kaiInk().copy(alpha = 0.9f),
                                maxLines = 5,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr("Presiona OK para leerla completa", "Press OK to read it all"),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = kaiInk().copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
            if (best.isNotEmpty()) {
                item(key = "best") { PersonRow(tr("Lo más conocido", "Best known for"), best, cornerRadius, isWatched, onOpen, onOptions) }
            }
            if (next.isNotEmpty()) {
                item(key = "next") { PersonRow(tr("Próximamente", "Coming soon"), next, cornerRadius, isWatched, onOpen, onOptions) }
            }
            if (biography == null && best.isEmpty() && next.isEmpty()) {
                item(key = "nothing") {
                    Text(
                        text = tr("Todavía no hay información de esta persona.", "There is no information about this person yet."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = kaiInk().copy(alpha = 0.8f),
                        modifier = Modifier.padding(start = RIGHT_START, top = 20.dp)
                    )
                }
            }
        }
    }
    if (reading && biography != null) PersonBiography(person.name, biography) { reading = false }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PersonRow(
    title: String,
    credits: List<PersonCredit>,
    cornerRadius: Dp,
    isWatched: (MetaPreview) -> Boolean,
    onOpen: (MetaPreview) -> Unit,
    onOptions: (MetaPreview) -> Unit
) {
    Column {
        KaiSectionTitle(title, Modifier.padding(start = RIGHT_START))
        CompositionLocalProvider(LocalBringIntoViewSpec provides rememberKaiRowSpec()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().focusRestorer().focusGroup(),
                contentPadding = PaddingValues(start = RIGHT_START, end = KaiMargin, top = 12.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                items(credits, key = { it.item.key() }, contentType = { "title" }) { credit ->
                    PersonTitle(credit, 97.dp, cornerRadius, isWatched(credit.item), onOpen, onOptions)
                }
            }
        }
    }
}

// Photos ------------------------------------------------------------------------------------------

@Composable
private fun PersonPhotos(name: String, photos: List<PersonPhoto>?) {
    var shown by remember { mutableIntStateOf(-1) }
    if (photos.isNullOrEmpty()) {
        Text(
            text = if (photos == null) tr("Buscando fotos…", "Looking for photos…") else tr("No hay fotos de esta persona.", "There are no photos of this person."),
            style = MaterialTheme.typography.bodyMedium,
            color = kaiInk().copy(alpha = 0.8f),
            modifier = Modifier.padding(start = RIGHT_START, top = 24.dp)
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(COLUMNS),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = RIGHT_START, end = KaiMargin, top = 14.dp, bottom = 34.dp),
        horizontalArrangement = Arrangement.spacedBy(GAP),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        itemsIndexed(photos, key = { _, photo -> photo.large }) { index, photo ->
            KaiCoverCard(
                image = photo.small,
                name = name,
                width = TITLE_WIDTH,
                height = TITLE_WIDTH * 1.5f,
                showName = false,
                onClick = { shown = index }
            )
        }
    }
    if (shown in photos.indices) PersonPhotoViewer(name, photos, shown) { shown = -1 }
}

// While it loads ----------------------------------------------------------------------------------

@Composable
private fun PersonLoading(name: String) {
    val wave = rememberInfiniteTransition(label = "person").animateFloatValue()
    Row(Modifier.fillMaxSize().padding(start = KaiMargin, top = 34.dp, end = KaiMargin)) {
        Box(Modifier.size(PHOTO).kaiBreathing(wave, 0).kaiGlass(PHOTO_SHAPE))
        Column(Modifier.padding(start = RIGHT_START)) {
            Text(
                text = name,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 38.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold),
                color = kaiInk(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(94.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
                repeat(COLUMNS) { index ->
                    Box(Modifier.size(TITLE_WIDTH, TITLE_WIDTH * 1.5f).kaiBreathing(wave, index).kaiGlass(RoundedCornerShape(14.dp)))
                }
            }
        }
    }
}

@Composable
private fun PersonError(
    name: String,
    error: CastDetailUiState.Error,
    onKey: suspend (String) -> TmdbKeyResult,
    onRetry: () -> Unit
) {
    val retry = remember { FocusRequester() }
    var askKey by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { retry.requestFocus() }
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 160.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (error.needsKey) name else tr("No se pudo abrir la página de $name", "The page of $name could not be opened"),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            color = kaiInk(),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = error.message,
            style = MaterialTheme.typography.bodyMedium,
            color = kaiInk().copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
            maxLines = 3
        )
        KaiPill(
            text = if (error.needsKey) tr("Poner mi clave", "Enter my key") else tr("Volver a intentar", "Try again"),
            onClick = { if (error.needsKey) askKey = true else onRetry() },
            modifier = Modifier.focusRequester(retry),
            height = 40.dp,
            fontSize = 14.sp
        )
    }
    if (askKey) {
        TmdbKeyDialog(
            onSave = onKey,
            onSaved = {
                askKey = false
                onRetry()
            },
            onDismiss = { askKey = false }
        )
    }
}
