package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.core.util.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.util.formatRuntimeMinutes
import com.nuvio.tv.core.util.parseRuntimeMinutes
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.ui.kai.KaiMargin
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiSection
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiNameStyle
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.localizedGenreLabel
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** The small print of a title, at the end of its page. OK opens the whole synopsis. */
@Composable
internal fun DetailFactsSection(
    meta: Meta,
    showFullReleaseDate: Boolean,
    onOpenSynopsis: () -> Unit,
    focusRequester: FocusRequester
) {
    val context = LocalContext.current
    val facts = remember(meta, showFullReleaseDate) {
        buildList {
            fun fact(name: String, value: String?) {
                if (!value.isNullOrBlank()) add(name to value)
            }
            fact(tr("Géneros", "Genres"), meta.genres.joinToString(", ") { localizedGenreLabel(context, it) })
            fact(tr("Estreno", "Release"), if (showFullReleaseDate) fullDate(meta.released) ?: meta.releaseInfo else meta.releaseInfo)
            fact(tr("Estado", "Status"), statusName(meta.status))
            fact(tr("Duración", "Length"), parseRuntimeMinutes(meta.runtime)?.let(::formatRuntimeMinutes))
            fact(tr("Edad", "Age rating"), meta.ageRating?.trim())
            fact(tr("País", "Country"), countryNames(meta.country))
            fact(tr("Idioma", "Language"), languageName(meta.language))
        }
    }
    val synopsis = meta.description?.takeIf { it.isNotBlank() }
    if (facts.isEmpty() && synopsis == null) return

    val ink = kaiInk()
    val shape = RoundedCornerShape(18.dp)
    KaiSection(title = tr("Detalles", "Details")) {
        KaiPressable(
            onClick = { if (synopsis != null) onOpenSynopsis() },
            shape = shape,
            focusedScale = 1.01f,
            contentAlignment = Alignment.TopStart,
            modifier = Modifier
                .padding(start = KaiMargin, end = KaiMargin, top = 10.dp, bottom = 6.dp)
                .focusRequester(focusRequester)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().kaiGlass(shape).padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(34.dp)
            ) {
                if (synopsis != null) {
                    Text(
                        text = synopsis,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            textDirection = synopsis.contentTextDirection()
                        ),
                        color = ink.copy(alpha = 0.92f),
                        maxLines = 8,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1.25f)
                    )
                }
                if (facts.isNotEmpty()) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        facts.forEach { (name, value) ->
                            Row {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = ink.copy(alpha = 0.66f),
                                    modifier = Modifier.width(82.dp)
                                )
                                Text(
                                    text = value,
                                    style = kaiNameStyle(),
                                    color = ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun fullDate(released: String?): String? {
    val raw = released?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val date = runCatching { OffsetDateTime.parse(raw).toLocalDate() }
        .recoverCatching { LocalDate.parse(raw.take(10)) }
        .getOrNull() ?: return null
    return date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(Locale.getDefault()))
}

private fun statusName(status: String?): String? = when (val raw = status?.trim()?.lowercase()) {
    null, "" -> null
    "ended" -> tr("Terminada", "Ended")
    "continuing", "returning series", "current" -> tr("En emisión", "On air")
    "cancelled", "canceled" -> tr("Cancelada", "Canceled")
    "released" -> tr("Estrenada", "Released")
    "planned" -> tr("Anunciada", "Announced")
    "rumored" -> tr("Solo un rumor", "Only a rumor")
    "in production" -> tr("En producción", "In production")
    "post production" -> tr("En edición", "In post-production")
    else -> raw.replaceFirstChar(Char::uppercase)
}

private fun countryNames(raw: String?): String? = raw?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
    ?.joinToString(", ") { code ->
        if (code.length == 2) Locale("", code).getDisplayCountry(Locale.getDefault()).ifBlank { code } else code
    }

private fun languageName(raw: String?): String? {
    val code = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (code.length > 3) return code
    return Locale.forLanguageTag(code).getDisplayLanguage(Locale.getDefault()).ifBlank { code }
        .replaceFirstChar(Char::uppercase)
}
