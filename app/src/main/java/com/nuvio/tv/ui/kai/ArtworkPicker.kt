package com.nuvio.tv.ui.kai

import com.nuvio.tv.core.util.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.core.artwork.ArtworkCandidate
import com.nuvio.tv.core.artwork.ArtworkCandidates
import com.nuvio.tv.core.artwork.ArtworkChoices
import com.nuvio.tv.core.artwork.ArtworkFinder
import com.nuvio.tv.core.artwork.ArtworkKind
import com.nuvio.tv.core.artwork.FanartIssue
import com.nuvio.tv.core.tmdb.TmdbKeyResult
import com.nuvio.tv.core.tmdb.TmdbKeySetup
import com.nuvio.tv.ui.screens.home.HeroBackdropState
import com.nuvio.tv.ui.screens.settings.TmdbKeyDialog
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The title whose artwork is being changed, with the artwork its add-on gives. */
@Immutable
data class ArtworkTarget(
    val id: String,
    val imdbId: String?,
    val type: String,
    val title: String,
    val logo: String?,
    val backdrop: String?,
    val poster: String?
) {
    val ids: List<String?> get() = listOf(id, imdbId)
}

fun com.nuvio.tv.domain.model.MetaPreview.artworkTarget() = ArtworkTarget(
    id = id,
    imdbId = imdbId,
    type = apiType,
    title = name,
    logo = logo,
    backdrop = background ?: landscapePoster,
    poster = poster
)

fun com.nuvio.tv.domain.model.Meta.artworkTarget() = ArtworkTarget(
    id = id,
    imdbId = imdbId,
    type = apiType,
    title = name,
    logo = logo,
    backdrop = background,
    poster = poster
)

/** Opens the picker from anywhere: it is hosted once, above every screen. */
object ArtworkPicker {
    var target by mutableStateOf<ArtworkTarget?>(null)
        private set

    fun open(target: ArtworkTarget) {
        this.target = target
    }

    fun close() {
        target = null
    }
}

@HiltViewModel
class ArtworkPickerViewModel @Inject constructor(
    private val finder: ArtworkFinder,
    private val keySetup: TmdbKeySetup
) : ViewModel() {
    private val _found = MutableStateFlow<ArtworkCandidates?>(null)
    val found = _found.asStateFlow()
    /** Nearly all the artwork comes from TMDB, and without its key none does. */
    private val _needsKey = MutableStateFlow(false)
    val needsKey = _needsKey.asStateFlow()
    private var loadedFor: String? = null
    private var job: Job? = null

    fun load(target: ArtworkTarget) {
        val key = "${target.type}:${target.id}"
        if (loadedFor == key && _found.value != null) return
        loadedFor = key
        _found.value = null
        job?.cancel()
        job = viewModelScope.launch {
            _needsKey.value = !keySetup.hasKey()
            _found.value = finder.find(target.id, target.type, target.imdbId)
        }
    }

    suspend fun saveKey(text: String): TmdbKeyResult = keySetup.save(text)

    fun reload(target: ArtworkTarget) {
        loadedFor = null
        load(target)
    }
}

@Composable
fun ArtworkPickerHost() {
    val target = ArtworkPicker.target ?: return
    Dialog(
        onDismissRequest = ArtworkPicker::close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val viewModel: ArtworkPickerViewModel = hiltViewModel()
        LaunchedEffect(target) { viewModel.load(target) }
        val found by viewModel.found.collectAsStateWithLifecycle()
        val needsKey by viewModel.needsKey.collectAsStateWithLifecycle()
        var askKey by remember { mutableStateOf(false) }
        ArtworkPickerScreen(target = target, found = found, onAskKey = if (needsKey) ({ askKey = true }) else null)
        if (askKey) {
            TmdbKeyDialog(
                onSave = viewModel::saveKey,
                onSaved = {
                    askKey = false
                    viewModel.reload(target)
                },
                onDismiss = { askKey = false }
            )
        }
    }
}

@Composable
internal fun ArtworkPickerScreen(
    target: ArtworkTarget,
    found: ArtworkCandidates?,
    startKind: ArtworkKind = ArtworkKind.LOGO,
    /** Set when the TMDB key is missing: opens the window that asks for it. */
    onAskKey: (() -> Unit)? = null
) {
    var kind by remember { mutableStateOf(startKind) }
    val choice = ArtworkChoices.of(target.id, target.imdbId)
    val backdrop = choice?.backdrop ?: target.backdrop ?: target.poster
    val tabRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        repeat(3) { withFrameNanos { } }
        runCatching { tabRequester.requestFocus() }
    }
    fun pick(url: String?) {
        ArtworkChoices.choose(target.ids, kind, url)
        if (kind == ArtworkKind.BACKDROP) HeroBackdropState.update(url ?: target.backdrop)
    }

    Box(Modifier.fillMaxSize().background(NuvioTheme.colors.Background)) {
        KaiBackdrop(url = { backdrop }, widthPx = 1280, heightPx = 720, modifier = Modifier.fillMaxSize())
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 36.dp, end = 36.dp, top = 26.dp).height(172.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val logo = choice?.logo ?: target.logo
            KaiOnPicture { key(logo) {
                KaiLogo(
                    url = logo,
                    title = target.title,
                    ink = kaiInk(),
                    maxWidth = 430.dp,
                    maxHeight = 158.dp,
                    alignment = Alignment.CenterStart,
                    modifier = Modifier.width(430.dp).height(158.dp)
                )
            } }
            Spacer(Modifier.weight(1f))
            Artwork(
                url = choice?.poster ?: target.poster,
                widthPx = 220,
                heightPx = 330,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(108.dp)
                    .height(162.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, kaiInk().copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
                .fillMaxWidth()
                .height(300.dp)
                .kaiGlassPanel(RoundedCornerShape(22.dp))
                .padding(top = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = tr("Elegir arte", "Choose artwork"),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
                    color = NuvioTheme.colors.TextPrimary
                )
                Spacer(Modifier.width(6.dp))
                ArtworkKind.entries.forEach { entry ->
                    KaiPill(
                        text = entry.label,
                        onClick = { kind = entry },
                        selected = kind == entry,
                        modifier = if (entry == startKind) Modifier.focusRequester(tabRequester) else Modifier,
                        onFocus = { if (it) kind = entry }
                    )
                }
                Spacer(Modifier.weight(1f))
                if (choice != null) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = NuvioTheme.colors.TextPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = tr("Se usa tu elección", "Using your choice"),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                        color = NuvioTheme.colors.TextPrimary
                    )
                    Spacer(Modifier.width(4.dp))
                    KaiPill(
                        text = tr("Volver al original", "Back to the original"),
                        icon = Icons.Rounded.Refresh,
                        onClick = {
                            ArtworkChoices.reset(target.ids)
                            HeroBackdropState.update(target.backdrop)
                            runCatching { tabRequester.requestFocus() }
                        }
                    )
                } else {
                    Text(
                        text = if (onAskKey != null) tr("Las imágenes vienen de TMDB", "The images come from TMDB") else hint(found),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                        color = NuvioTheme.colors.TextSecondary
                    )
                }
            }
            val original = when (kind) {
                ArtworkKind.LOGO -> target.logo
                ArtworkKind.BACKDROP -> target.backdrop
                ArtworkKind.POSTER -> target.poster
            }
            val options = found?.of(kind)
            when {
                options == null -> ArtworkMessage(tr("Buscando imágenes…", "Looking for images…"))
                options.isEmpty() && onAskKey != null -> ArtworkNeedsKey(onAskKey)
                options.isEmpty() -> ArtworkMessage(
                    when (kind) {
                        ArtworkKind.LOGO -> tr("No hay otros logos de este título", "There are no other logos for this title")
                        ArtworkKind.BACKDROP -> tr("No hay otros fondos de este título", "There are no other backgrounds for this title")
                        ArtworkKind.POSTER -> tr("No hay otros pósters de este título", "There are no other posters for this title")
                    }
                )
                else -> key(kind) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (kind == ArtworkKind.POSTER) 9 else 5),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "original") {
                            ArtworkOption(
                                candidate = original?.let { ArtworkCandidate(it, it, "Original", null) },
                                kind = kind,
                                selected = choice?.of(kind) == null,
                                onClick = { pick(null) }
                            )
                        }
                        itemsIndexed(options, key = { index, option -> "$index:${option.url}" }) { _, option ->
                            ArtworkOption(
                                candidate = option,
                                kind = kind,
                                selected = choice?.of(kind) == option.url,
                                onClick = { pick(option.url) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private val ArtworkKind.label: String
    get() = when (this) {
        ArtworkKind.LOGO -> "Logo"
        ArtworkKind.BACKDROP -> tr("Fondo", "Background")
        ArtworkKind.POSTER -> tr("Póster", "Poster")
    }

private fun hint(found: ArtworkCandidates?): String = when (found?.fanartIssue) {
    FanartIssue.NO_KEY -> tr("Con tu clave de Fanart.tv salen más (Ajustes, Apariencia)", "Your Fanart.tv key brings more (Settings, Appearance)")
    FanartIssue.BAD_KEY -> tr("Fanart.tv no aceptó tu clave. Revísala en Ajustes, Apariencia", "Fanart.tv did not accept your key. Check it in Settings, Appearance")
    FanartIssue.NETWORK -> tr("Fanart.tv no respondió, solo se ve TMDB", "Fanart.tv did not answer, only TMDB is shown")
    else -> tr("Elige una y se cambia en toda la app", "Pick one and it changes in the whole app")
}

@Composable
private fun ArtworkNeedsKey(onAskKey: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = tr("Los logos, fondos y pósters vienen de TMDB, y falta tu clave gratis.\nSi la pusiste en tu Nuvio del celular, entra con tu cuenta y llega sola.", "Logos, backgrounds and posters come from TMDB, and your free key is missing.\nIf you entered it in Nuvio on your phone, sign in and it arrives by itself."),
            style = MaterialTheme.typography.bodyLarge,
            color = NuvioTheme.colors.TextSecondary,
            textAlign = TextAlign.Center
        )
        KaiPill(text = tr("Poner mi clave", "Enter my key"), onClick = onAskKey, height = 40.dp, fontSize = 14.sp)
    }
}

@Composable
private fun ArtworkMessage(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = NuvioTheme.colors.TextSecondary)
    }
}

@Composable
private fun ArtworkOption(
    candidate: ArtworkCandidate?,
    kind: ArtworkKind,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        KaiPressable(onClick = onClick, shape = shape, focusedScale = 1.04f, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(
                        when (kind) {
                            ArtworkKind.LOGO -> 2.35f
                            ArtworkKind.BACKDROP -> 16f / 9f
                            ArtworkKind.POSTER -> 2f / 3f
                        }
                    )
                    .clip(shape)
                    // White logos and black logos have to be seen here on both themes.
                    .background(if (kind == ArtworkKind.LOGO) Color(0xFF2A2735).copy(alpha = 0.72f) else Color(0x33808080)),
                contentAlignment = Alignment.Center
            ) {
                if (candidate == null) {
                    Text(tr("Sin imagen", "No image"), style = MaterialTheme.typography.labelMedium, color = Color.White)
                } else {
                    Artwork(
                        url = candidate.previewUrl,
                        widthPx = if (kind == ArtworkKind.POSTER) 180 else 340,
                        heightPx = if (kind == ArtworkKind.POSTER) 270 else 192,
                        contentScale = if (kind == ArtworkKind.LOGO) ContentScale.Fit else ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (kind == ArtworkKind.LOGO) 10.dp else 0.dp)
                    )
                }
                if (selected) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(18.dp)
                            .background(Color.White, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
        Text(
            text = listOfNotNull(candidate?.source ?: "Original", candidate?.language?.uppercase()).joinToString(" · "),
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) NuvioTheme.colors.TextPrimary else NuvioTheme.colors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 5.dp)
        )
    }
}

@Composable
private fun Artwork(
    url: String?,
    widthPx: Int,
    heightPx: Int,
    contentScale: ContentScale,
    modifier: Modifier
) {
    if (url.isNullOrBlank()) return
    val context = LocalContext.current
    AsyncImage(
        model = remember(context, url, widthPx, heightPx) {
            ImageRequest.Builder(context).data(url).size(widthPx, heightPx).crossfade(160).build()
        },
        contentDescription = null,
        contentScale = contentScale,
        modifier = modifier
    )
}
