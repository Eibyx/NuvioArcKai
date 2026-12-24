package com.nuvio.tv.ui.screens.library

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.cloud.CloudLibraryFile
import com.nuvio.tv.core.cloud.CloudLibraryItem
import com.nuvio.tv.core.cloud.CloudLibraryItemType
import com.nuvio.tv.domain.model.LibraryListTab
import com.nuvio.tv.domain.model.LibrarySourceMode
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.kai.KaiBar
import com.nuvio.tv.ui.kai.KaiGlass
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.PillShape
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.lit
import com.nuvio.tv.ui.screens.settings.SettingsPickerOption
import com.nuvio.tv.ui.screens.settings.SettingsSingleChoiceDialog
import com.nuvio.tv.ui.theme.NuvioTheme
import java.util.Locale

/** Where the library shown comes from: a service with your lists, the cloud or your own server. */
internal sealed interface LibraryPlace {
    data class Lists(val source: LibrarySourceMode) : LibraryPlace
    data object Cloud : LibraryPlace
    data object Servers : LibraryPlace
}

private fun LibraryPlace.inWords(cloudName: String?): String = when (this) {
    is LibraryPlace.Lists -> when (source) {
        LibrarySourceMode.LOCAL -> "Mi lista"
        LibrarySourceMode.TRAKT -> "Trakt"
        LibrarySourceMode.SIMKL -> "Simkl"
        LibrarySourceMode.MDBLIST -> "MDBList"
        LibrarySourceMode.ANILIST -> "AniList"
    }
    LibraryPlace.Cloud -> cloudName ?: "Mi nube"
    LibraryPlace.Servers -> "Mi servidor"
}

/** Title at the left and, in a single piece of glass at the right, the places to look at. */
@Composable
internal fun LibraryHeader(
    places: List<LibraryPlace>,
    selected: LibraryPlace,
    cloudName: String?,
    primaryFocusRequester: FocusRequester,
    onSelected: (LibraryPlace) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Biblioteca",
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 27.sp, fontWeight = FontWeight.SemiBold),
            color = kaiInk(),
            modifier = Modifier.weight(1f)
        )
        Row(
            modifier = Modifier.kaiGlass(PillShape).padding(4.dp).focusRestorer(primaryFocusRequester).focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            places.forEach { place ->
                val isSelected = place == selected
                PlacePill(
                    text = place.inWords(cloudName),
                    selected = isSelected,
                    onClick = { if (!isSelected) onSelected(place) },
                    modifier = Modifier
                        .then(if (isSelected) Modifier.focusRequester(primaryFocusRequester) else Modifier)
                        .semantics {
                            role = Role.Tab
                            this.selected = isSelected
                        }
                )
            }
        }
    }
}

@Composable
private fun PlacePill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    if (selected) {
        KaiPill(text = text, onClick = onClick, selected = true, height = 32.dp, fontSize = 13.sp, modifier = modifier)
    } else {
        // No glass of its own: it already sits on the shared one.
        KaiPressable(onClick = onClick, shape = PillShape, focusedScale = 1.04f, modifier = modifier, contentAlignment = Alignment.Center) { focused ->
            Box(Modifier.then(if (focused) Modifier.kaiGlass(KaiGlass.of(NuvioTheme.colors.isLight).lit(), PillShape) else Modifier)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                    color = kaiInk(),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.dp)
                )
            }
        }
    }
}

internal data class LibraryChoice(val value: String, val name: String, val count: Int? = null)

/** One line that scrolls: the lists of the service with how much each has, and after them the filters. */
@Composable
internal fun LibraryPills(
    lists: List<LibraryChoice>,
    selectedList: String?,
    onSelectList: (String) -> Unit,
    modifier: Modifier = Modifier,
    firstRequester: FocusRequester? = null,
    filters: List<@Composable () -> Unit>
) {
    LazyRow(
        modifier = modifier.fillMaxWidth().focusRestorer().focusGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(lists, key = { it.value }) { list ->
            val isSelected = list.value == selectedList
            KaiPill(
                text = if (list.count != null) "${list.name} ${list.count}" else list.name,
                selected = isSelected,
                onClick = { if (!isSelected) onSelectList(list.value) },
                modifier = if (list.value == lists.first().value && firstRequester != null) Modifier.focusRequester(firstRequester) else Modifier
            )
        }
        items(filters.size) { index -> filters[index]() }
    }
}

/** A filter as a pill: it opens the choices, and is solid while it filters something. */
@Composable
internal fun LibraryFilter(
    name: String,
    choices: List<LibraryChoice>,
    selected: String,
    /** The value that filters nothing. */
    neutral: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    val chosen = choices.firstOrNull { it.value == selected }
    KaiPill(
        text = if (chosen == null || chosen.value == neutral) name else "$name: ${chosen.name.lowercaseFirst()}",
        icon = Icons.Rounded.KeyboardArrowDown,
        selected = neutral != null && chosen != null && chosen.value != neutral,
        onClick = { open = true },
        modifier = modifier
    )
    if (open) {
        SettingsSingleChoiceDialog(
            title = name,
            options = choices.map { SettingsPickerOption(it.value, it.name, trailing = it.count?.toString()) },
            selectedValue = selected,
            onOptionSelected = {
                open = false
                onSelect(it)
            },
            onDismiss = { open = false }
        )
    }
}

private fun String.lowercaseFirst(): String = replaceFirstChar { it.lowercase(Locale.ROOT) }

/** The names that the services give to their lists, in Spanish. */
internal fun LibraryListTab.inSpanish(): String = when (title.trim().lowercase(Locale.ROOT)) {
    "watching", "current", "currently watching" -> "Viendo"
    "plan to watch", "planning", "plantowatch" -> "Pendiente"
    "completed", "finished" -> "Terminado"
    "on hold", "on-hold", "paused", "hold" -> "En pausa"
    "dropped" -> "Abandonado"
    "watchlist" -> "Para ver"
    "repeating", "rewatching" -> "Viendo otra vez"
    else -> title
}

/** Under a poster of the library: how far you are in it. */
@Composable
internal fun LibraryAdvance(watched: Int, total: Int?, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (total != null && total > 0) {
            KaiBar(part = (watched / total.toFloat()).coerceIn(0f, 1f), modifier = Modifier.weight(1f))
        }
        Text(
            text = if (total != null) "$watched/$total" else "$watched vistos",
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
            color = kaiInk(),
            maxLines = 1,
            modifier = Modifier.padding(start = if (total != null) 7.dp else 0.dp)
        )
    }
}

/** One download of the cloud. */
@Composable
internal fun CloudRow(item: CloudLibraryItem, opening: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    val ink = kaiInk()
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    val videos = item.playableFiles.size
    KaiPressable(onClick = { if (!opening) onClick() }, shape = shape, focusedScale = 1.012f, modifier = modifier.fillMaxWidth()) { focused ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .kaiGlass(if (focused) glass.lit() else glass, shape)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(Icons.Rounded.Cloud, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(
                        item.type.inWords(),
                        cloudSize(item.sizeBytes),
                        when (videos) {
                            0 -> "sin videos"
                            1 -> "1 video"
                            else -> "$videos videos"
                        },
                        item.progressFraction?.takeIf { it < 0.999f }?.let { "descargando, ${(it * 100).toInt()} %" }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = ink.copy(alpha = 0.76f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = when {
                    opening -> "Abriendo"
                    videos == 0 -> ""
                    videos == 1 -> "Ver"
                    else -> "Elegir video"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                color = ink.copy(alpha = if (focused) 1f else 0.7f)
            )
        }
    }
}

@Composable
internal fun CloudFilesDialog(
    item: CloudLibraryItem,
    openingKey: String?,
    onPlay: (CloudLibraryFile) -> Unit,
    onDismiss: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val ink = kaiInk()
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    NuvioDialog(onDismiss = onDismiss, title = "¿Qué video quieres ver?", subtitle = item.name, width = 720.dp, suppressFirstKeyUp = false) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(5.dp)) {
            items(item.playableFiles, key = { it.stableKey }) { file ->
                val opening = openingKey == "${item.stableKey}:${file.stableKey}"
                KaiPressable(onClick = { if (!opening) onPlay(file) }, shape = shape, focusedScale = 1.01f, modifier = Modifier.fillMaxWidth()) { focused ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .kaiGlass(if (focused) glass.lit() else glass, shape)
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
                        Text(
                            text = file.name.substringAfterLast('/'),
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                            color = ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (opening) "Abriendo" else cloudSize(file.sizeBytes).orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = ink.copy(alpha = 0.74f)
                        )
                    }
                }
            }
        }
    }
}

internal fun CloudLibraryItemType.inWords(): String = when (this) {
    CloudLibraryItemType.Torrent -> "Torrent"
    CloudLibraryItemType.Usenet -> "Usenet"
    CloudLibraryItemType.WebDownload -> "Descarga web"
    CloudLibraryItemType.File -> "Archivo"
}

internal fun cloudSize(bytes: Long?): String? {
    if (bytes == null || bytes <= 0L) return null
    val gigas = bytes / 1_073_741_824.0
    return if (gigas >= 1) String.format(Locale("es"), "%.1f GB", gigas) else "${(bytes / 1_048_576.0).toInt().coerceAtLeast(1)} MB"
}

/** Title, explanation and what can be done, where there is nothing to show. */
@Composable
internal fun LibraryNote(title: String, explanation: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Column(modifier.padding(top = 46.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp, fontWeight = FontWeight.SemiBold),
            color = kaiInk()
        )
        Text(
            text = explanation,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
            color = kaiInk().copy(alpha = 0.78f)
        )
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
    }
}
