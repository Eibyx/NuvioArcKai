package com.nuvio.tv.ui.screens.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.nuvio.tv.core.util.tr
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.ui.kai.KaiMargin
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiSection
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiNameStyle
import com.nuvio.tv.ui.kai.kaiNoteStyle
import com.nuvio.tv.ui.util.localizedGenreLabel

/**
 * The end of the page of a title: what the top has not said, across the whole width, and under it
 * who shows it and who makes it. Without those, the facts themselves take the focus so the page can
 * get here, and OK opens the synopsis.
 */
@Composable
internal fun DetailFactsSection(
    meta: Meta,
    seasonCount: Int,
    showFullReleaseDate: Boolean,
    onOpenSynopsis: () -> Unit,
    focusRequester: FocusRequester,
    companies: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val facts = remember(meta, seasonCount, showFullReleaseDate) {
        moreFacts(meta, seasonCount, showFullReleaseDate) { localizedGenreLabel(context, it) }
    }
    if (facts.isEmpty() && companies == null) return

    val shape = RoundedCornerShape(18.dp)
    KaiSection(title = tr("Detalles", "Details"), modifier = modifier) {
        if (facts.isNotEmpty()) {
            val place = Modifier.fillMaxWidth().padding(start = KaiMargin, end = KaiMargin, top = 10.dp, bottom = 6.dp)
            if (companies == null) {
                KaiPressable(
                    onClick = { if (!meta.description.isNullOrBlank()) onOpenSynopsis() },
                    shape = shape,
                    focusedScale = 1.01f,
                    contentAlignment = Alignment.TopStart,
                    modifier = place.focusRequester(focusRequester)
                ) {
                    FactsCard(facts, Modifier.kaiGlass(shape))
                }
            } else {
                FactsCard(facts, place.kaiGlass(shape))
            }
        }
        companies?.invoke()
    }
}

/** Everything in one line from side to side when it fits; what does not goes in two, in columns. */
@Composable
private fun FactsCard(facts: List<Pair<String, String>>, modifier: Modifier) {
    val padded = modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 16.dp)
    if (facts.size > 3 && facts.sumOf { (name, value) -> maxOf(name.length, value.length) + 3 } <= ONE_LINE) {
        Row(padded, horizontalArrangement = Arrangement.SpaceBetween) {
            facts.forEach { (name, value) -> Fact(name, value, Modifier) }
        }
        return
    }
    val columns = if (facts.size <= 4) facts.size else (facts.size + 1) / 2
    Column(padded, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        facts.chunked(columns).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                line.forEach { (name, value) -> Fact(name, value, Modifier.weight(1f)) }
                repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Fact(name: String, value: String, modifier: Modifier) {
    val ink = kaiInk()
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = "$name: $value" },
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(name, style = kaiNoteStyle(), color = ink.copy(alpha = 0.66f), maxLines = 1)
        Text(
            text = value,
            style = kaiNameStyle().copy(fontSize = 14.sp, lineHeight = 18.sp),
            color = ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Letters that fit across the card at its size, with a margin for a wider font of the user. */
private const val ONE_LINE = 92
