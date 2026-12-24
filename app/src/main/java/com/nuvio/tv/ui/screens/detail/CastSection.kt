package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.core.util.tr
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.util.firstGraphemeOrNull
import com.nuvio.tv.domain.model.MetaCastMember
import com.nuvio.tv.ui.kai.KaiCoverCard
import com.nuvio.tv.ui.kai.KaiMargin
import com.nuvio.tv.ui.kai.KaiSection
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.rememberKaiRowSpec

private val PORTRAIT_WIDTH = 88.dp
private val PORTRAIT_HEIGHT = 110.dp

private class CastEntry(val key: String, val member: MetaCastMember)

/** Who made it and who is in it. */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun CastSection(
    cast: List<MetaCastMember>,
    listState: LazyListState,
    modifier: Modifier = Modifier,
    leadingCast: List<MetaCastMember> = emptyList(),
    sectionFocusRequester: FocusRequester? = null,
    restorePersonId: Int? = null,
    restoreFocusToken: Int = 0,
    blockDefaultRestore: Boolean = false,
    lastFocusedPersonKey: String? = null,
    onLastFocusedPersonKeyChange: (String) -> Unit = {},
    onRestoreFocusHandled: () -> Unit = {},
    onCastMemberClick: (MetaCastMember) -> Unit = {},
    windowResetKey: String? = null
) {
    val people = remember(leadingCast, cast) {
        leadingCast.map { CastEntry(castKey("leading", it), it) } + cast.map { CastEntry(castKey("cast", it), it) }
    }
    if (people.isEmpty()) return

    listState.keepDetailRowWindow(
        itemIds = remember(people) { people.map { it.key } },
        lazyKeyAt = { index -> people.getOrNull(index)?.let { "$index|${it.key}" } },
        resetKey = windowResetKey
    )

    val firstRequester = remember { FocusRequester() }
    val requesters = remember { mutableMapOf<String, FocusRequester>() }
    fun requesterOf(key: String): FocusRequester =
        if (key == people.first().key) firstRequester else requesters.getOrPut(key) { FocusRequester() }

    var restoreTarget by remember { mutableStateOf(firstRequester) }
    var restorePending by remember { mutableStateOf(false) }
    // Only a new token counts: the person is chosen at the click, before the page is left.
    LaunchedEffect(restoreFocusToken) {
        val key = people.firstOrNull { it.member.returnId == restorePersonId }?.key
        if (restoreFocusToken <= 0 || restorePersonId == null || key == null) {
            restorePending = false
            return@LaunchedEffect
        }
        restoreTarget = requesterOf(key)
        restorePending = true
        restoreTarget.requestFocusAfterFrames()
        repeat(2) { withFrameNanos { } }
        restorePending = false
        onRestoreFocusHandled()
    }

    KaiSection(title = tr("Elenco", "Cast"), modifier = modifier) {
        CompositionLocalProvider(LocalBringIntoViewSpec provides rememberKaiRowSpec()) {
            LazyRow(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (sectionFocusRequester != null) Modifier.focusRequester(sectionFocusRequester) else Modifier)
                    .focusRestorer {
                        when {
                            restorePending -> restoreTarget
                            blockDefaultRestore -> FocusRequester.Cancel
                            else -> people.firstOrNull { it.key == lastFocusedPersonKey }
                                ?.let { requesterOf(it.key) } ?: firstRequester
                        }
                    }
                    .focusGroup(),
                contentPadding = PaddingValues(start = KaiMargin, end = KaiMargin, top = 11.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                itemsIndexed(
                    items = people,
                    key = { index, person -> "$index|${person.key}" },
                    contentType = { _, _ -> "person" }
                ) { _, person ->
                    val member = person.member
                    Box(Modifier.stillWhile(restorePending || (restoreFocusToken > 0 && restorePersonId != null))) {
                        KaiCoverCard(
                            image = member.photo?.replace("/t/p/w500/", "/t/p/w185/"),
                            fallback = member.photo,
                            name = member.name,
                            note = roleName(member.character),
                            width = PORTRAIT_WIDTH,
                            height = PORTRAIT_HEIGHT,
                            onClick = { onCastMemberClick(member) },
                            focusModifier = Modifier.focusRequester(requesterOf(person.key)),
                            onFocus = { focused -> if (focused) onLastFocusedPersonKeyChange(person.key) },
                            placeholder = {
                                Text(
                                    text = member.name.firstGraphemeOrNull().orEmpty().uppercase(),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = kaiInk().copy(alpha = 0.7f),
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun castKey(kind: String, member: MetaCastMember): String =
    "$kind:${member.tmdbId ?: member.name}:${member.character.orEmpty()}"

/** The credits come with the job in English where the character goes. */
private fun roleName(role: String?): String? = when (role?.trim()?.lowercase()) {
    null, "" -> null
    "creator" -> tr("Creador", "Creator")
    "director" -> "Director"
    "writer", "screenplay" -> tr("Guion", "Writing")
    "self" -> tr("Como sí mismo", "As themselves")
    else -> role
}

/** What tells a person from the others of the row when coming back from their page. */
internal val MetaCastMember.returnId: Int get() = tmdbId ?: name.hashCode()
