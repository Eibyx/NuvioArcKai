package com.nuvio.tv.ui.screens.search

import com.nuvio.tv.core.util.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.nuvio.tv.BuildConfig
import com.nuvio.tv.core.cloud.CloudLibraryFile
import com.nuvio.tv.core.cloud.CloudLibraryItem
import com.nuvio.tv.core.cloud.CloudLibraryPlaybackContext
import com.nuvio.tv.core.cloud.CloudLibraryPlaybackInfo
import com.nuvio.tv.core.cloud.CloudLibraryPlaybackResult
import com.nuvio.tv.core.cloud.CloudLibraryPlaybackSessionStore
import com.nuvio.tv.core.cloud.CloudLibraryRepository
import com.nuvio.tv.data.remote.api.TmdbApi
import com.nuvio.tv.ui.kai.KaiGlass
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiUnderPicture
import com.nuvio.tv.ui.kai.lit
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.Normalizer
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
internal data class FoundPerson(val id: Int, val name: String, val photo: String?, val directs: Boolean)

@Immutable
internal data class FoundFile(val item: CloudLibraryItem, val file: CloudLibraryFile)

@Immutable
internal data class SearchExtras(
    val people: List<FoundPerson> = emptyList(),
    val files: List<FoundFile> = emptyList(),
    val message: String? = null
)

/** What the search page finds besides the catalogs: people, and the files kept in TorBox. */
@HiltViewModel
class SearchExtrasViewModel @Inject constructor(
    private val tmdbApi: TmdbApi,
    private val cloudLibrary: CloudLibraryRepository,
    private val cloudSessions: CloudLibraryPlaybackSessionStore
) : ViewModel() {
    private val _found = MutableStateFlow(SearchExtras())
    internal val found: StateFlow<SearchExtras> = _found.asStateFlow()

    private var job: Job? = null
    private var opening = false
    private var cloudItems: List<CloudLibraryItem> = emptyList()
    private var cloudReadAt = 0L

    fun search(query: String) {
        job?.cancel()
        val clean = query.trim()
        if (clean.length < 2) {
            _found.value = SearchExtras()
            return
        }
        job = viewModelScope.launch {
            // The catalogs answer first; this waits until the writing stops.
            delay(WRITING_PAUSE_MS)
            coroutineScope {
                val people = async { people(clean) }
                val files = async { files(clean) }
                val foundPeople = people.await()
                _found.update { it.copy(people = foundPeople, message = null) }
                val foundFiles = files.await()
                _found.update { it.copy(files = foundFiles) }
            }
        }
    }

    internal fun open(found: FoundFile, onReady: (CloudLibraryPlaybackInfo) -> Unit) {
        if (opening) return
        opening = true
        viewModelScope.launch {
            _found.update { it.copy(message = tr("Abriendo ${found.file.name}", "Opening ${found.file.name}")) }
            val result = runCatching { cloudLibrary.resolvePlayback(found.item, found.file) }.getOrNull()
            opening = false
            val context = CloudLibraryPlaybackContext.create(found.item, found.file)
            if (result is CloudLibraryPlaybackResult.Success && context != null) {
                _found.update { it.copy(message = null) }
                onReady(
                    CloudLibraryPlaybackInfo(
                        item = found.item,
                        file = found.file,
                        url = result.url,
                        filename = result.filename ?: found.file.name.takeIf { it.isNotBlank() },
                        videoSizeBytes = result.videoSizeBytes ?: found.file.sizeBytes,
                        sessionToken = cloudSessions.create(context),
                        sequenceIndex = context.currentIndex
                    )
                )
            } else {
                _found.update { it.copy(message = tr("TorBox no pudo abrir ese archivo. Prueba otra vez en un momento.", "TorBox could not open that file. Try again in a moment.")) }
            }
        }
    }

    private suspend fun people(query: String): List<FoundPerson> {
        return try {
            tmdbApi.searchPeople(BuildConfig.TMDB_API_KEY, query, Locale.getDefault().toLanguageTag()).body()?.results.orEmpty()
                .filter { !it.name.isNullOrBlank() && !it.profilePath.isNullOrBlank() }
                .take(MAX_PEOPLE)
                .map {
                    FoundPerson(
                        id = it.id,
                        name = it.name.orEmpty(),
                        photo = "https://image.tmdb.org/t/p/w185${it.profilePath}",
                        directs = it.department != null && !it.department.equals("Acting", ignoreCase = true)
                    )
                }
        } catch (stop: CancellationException) {
            throw stop
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun files(query: String): List<FoundFile> {
        val now = System.currentTimeMillis()
        if (now - cloudReadAt > CLOUD_FRESH_MS) {
            val read = try {
                cloudLibrary.refresh()
            } catch (stop: CancellationException) {
                throw stop
            } catch (_: Exception) {
                null
            } ?: return emptyList()
            cloudItems = read.items
            cloudReadAt = now
        }
        val words = query.plain().split(' ').filter { it.isNotBlank() }
        return cloudItems.asSequence()
            .flatMap { item -> item.playableFiles.asSequence().map { FoundFile(item, it) } }
            .filter { found ->
                val text = "${found.item.name} ${found.file.name}".plain()
                words.all { it in text }
            }
            .take(MAX_FILES)
            .toList()
    }

    private companion object {
        const val WRITING_PAUSE_MS = 450L
        const val CLOUD_FRESH_MS = 120_000L
        const val MAX_PEOPLE = 12
        const val MAX_FILES = 12
    }
}

private val MARKS = Regex("\\p{Mn}+")
private val NOT_TEXT = Regex("[^\\p{L}\\p{N}]+")

/** Lower case, without accents and with one space where a file name has dots or dashes. */
private fun String.plain(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(MARKS, "").lowercase(Locale.ROOT).replace(NOT_TEXT, " ").trim()

@Composable
internal fun SearchSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
        color = kaiInk(),
        modifier = modifier
    )
}

@Composable
internal fun PeopleRow(people: List<FoundPerson>, onOpen: (FoundPerson) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SearchSectionTitle(tr("Personas", "People"), Modifier.padding(start = SEARCH_EDGE))
        LazyRow(
            modifier = Modifier.fillMaxWidth().focusRestorer().focusGroup(),
            contentPadding = PaddingValues(start = SEARCH_EDGE, end = 48.dp, top = 5.dp, bottom = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            items(people, key = { it.id }) { person ->
                var focused by remember { mutableStateOf(false) }
                Column(Modifier.width(92.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    KaiPressable(onClick = { onOpen(person) }, shape = CircleShape, focusedScale = 1.08f, onFocus = { focused = it }) {
                        val context = LocalContext.current
                        val density = LocalDensity.current
                        val pixels = with(density) { 74.dp.roundToPx() }
                        AsyncImage(
                            model = remember(person.photo, pixels) {
                                ImageRequest.Builder(context).data(person.photo).size(pixels).build()
                            },
                            contentDescription = person.name,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.size(74.dp).clip(CircleShape).background(NuvioTheme.colors.SurfaceVariant)
                        )
                    }
                    Text(
                        text = person.name,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        color = kaiInk(),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.kaiUnderPicture(focused, 74.dp, 1.08f, space = 8.dp).padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun CloudFilesRow(files: List<FoundFile>, message: String?, onOpen: (FoundFile) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    val ink = kaiInk()
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SearchSectionTitle(message ?: tr("En tu TorBox", "In your TorBox"), Modifier.padding(start = SEARCH_EDGE))
        LazyRow(
            modifier = Modifier.fillMaxWidth().focusRestorer().focusGroup(),
            contentPadding = PaddingValues(start = SEARCH_EDGE, end = 48.dp, top = 5.dp, bottom = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(files, key = { "${it.item.stableKey}:${it.file.stableKey}" }) { found ->
                KaiPressable(onClick = { onOpen(found) }, shape = shape, focusedScale = 1.03f) { focused ->
                    Row(
                        modifier = Modifier
                            .width(272.dp)
                            .height(58.dp)
                            .kaiGlass(if (focused) glass.lit() else glass, shape)
                            .padding(horizontal = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Cloud, contentDescription = null, tint = ink, modifier = Modifier.fillMaxSize())
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = found.file.name.substringAfterLast('/'),
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                color = ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOfNotNull(found.file.sizeBytes?.inWords(), found.item.providerName).joinToString(", "),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = ink.copy(alpha = 0.74f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Long.inWords(): String {
    val gigas = this / 1_073_741_824.0
    return if (gigas >= 1) String.format(Locale(tr("es", "en")), "%.1f GB", gigas) else "${(this / 1_048_576.0).toInt().coerceAtLeast(1)} MB"
}

/** Air at the left of every row of results: the ring of the first card needs it. */
internal val SEARCH_EDGE = 24.dp
