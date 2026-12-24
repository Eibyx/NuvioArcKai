package com.nuvio.tv.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.annotation.RawRes
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvio.tv.ui.kai.KaiEaseOut
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames

/** A page of options that opens inside a section of the settings. */
@Stable
internal class SettingsPage(
    val id: String,
    val name: String,
    val explanation: String,
    val icon: ImageVector? = null,
    /** The heading it goes under, with the pages next to it that say the same. */
    val group: String? = null,
    @param:RawRes val logo: Int? = null,
    val value: String? = null,
    val tag: String? = null,
    /** Opens another screen of the app instead of a page here. */
    val onOpen: (() -> Unit)? = null,
    /** The content brings its own title and its own scroll. */
    val whole: Boolean = false,
    val content: @Composable ColumnScope.(FocusRequester) -> Unit = {}
)

/**
 * A section of the settings: what can be changed right there, and under it the pages with the rest.
 * Only the page that is open exists, so a section with a hundred options costs what one list costs.
 */
@Composable
internal fun SettingsPages(
    title: String,
    explanation: String,
    pages: List<SettingsPage>,
    initialFocusRequester: FocusRequester?,
    before: (@Composable ColumnScope.(first: Modifier) -> Unit)? = null
) {
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastId by rememberSaveable { mutableStateOf<String?>(null) }
    var returning by remember { mutableStateOf(false) }
    val open = pages.firstOrNull { it.id == openId }
    val entry = if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier

    BackHandler(enabled = open != null) {
        lastId = openId
        openId = null
        returning = true
    }

    if (open != null) {
        val pageRequester = remember(open.id) { FocusRequester() }
        LaunchedEffect(open.id) { pageRequester.requestFocusAfterFrames() }
        // Coming back from the list of sections enters the page that was left open.
        Box(Modifier.fillMaxSize().then(entry).focusGroup()) {
            if (open.whole) {
                Column(Modifier.fillMaxSize()) { open.content(this, pageRequester) }
            } else {
                SettingsScroll(title = open.name, explanation = open.explanation) {
                    Column(
                        modifier = Modifier.fillMaxWidth().focusRequester(pageRequester).focusGroup(),
                        verticalArrangement = Arrangement.spacedBy(SettingsRowGap)
                    ) {
                        open.content(this, pageRequester)
                    }
                }
            }
        }
        return
    }

    val backRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (returning) {
            returning = false
            backRequester.requestFocusAfterFrames()
        }
    }
    val restored = pages.firstOrNull { it.id == lastId }
    SettingsScroll(title = title, explanation = explanation) {
        before?.invoke(this, if (restored == null) entry else Modifier)
        pages.forEachIndexed { index, page ->
            if (page.group != null && page.group != pages.getOrNull(index - 1)?.group) SettingsBlockTitle(page.group)
            SettingsActionRow(
                title = page.name,
                subtitle = page.explanation,
                value = page.value,
                leadingIcon = page.icon,
                leadingRawIconRes = page.logo,
                onClick = {
                    lastId = page.id
                    if (page.onOpen != null) page.onOpen.invoke() else openId = page.id
                },
                modifier = Modifier
                    .then(if (page.tag != null) Modifier.testTag(page.tag) else Modifier)
                    .then(if (page == restored) entry.focusRequester(backRequester) else Modifier)
                    .then(if (restored == null && before == null && index == 0) entry else Modifier)
            )
        }
    }
}

/** Where a page with a list of its own begins, so its title sits at the height of all the others. */
internal val SettingsPageFrame = Modifier.fillMaxSize().padding(start = 9.dp, end = 9.dp, top = 23.dp)

/** Title and options of a page, one after the other, scrolling under the focus. */
@Composable
internal fun SettingsScroll(
    title: String,
    explanation: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 9.dp),
        verticalArrangement = Arrangement.spacedBy(SettingsRowGap)
    ) {
        Spacer(Modifier.height(12.dp))
        SettingsDetailHeader(title = title, subtitle = explanation)
        content()
        Spacer(Modifier.height(30.dp))
    }
}

/** Keeps what has the focus away from the edges, so the next option can always be seen. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun rememberSettingsScrollSpec(margin: Dp = 78.dp): BringIntoViewSpec {
    val room = with(LocalDensity.current) { margin.toPx() }
    val base = LocalBringIntoViewSpec.current
    return remember(room, base) {
        object : BringIntoViewSpec {
            @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
            override val scrollAnimationSpec: AnimationSpec<Float> = tween(260, easing = KaiEaseOut)

            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val space = room.coerceAtMost(((containerSize - size) / 2f).coerceAtLeast(0f))
                val start = offset - space
                val end = offset + size + space
                return when {
                    start < 0f -> start
                    end > containerSize -> end - containerSize
                    else -> 0f
                }
            }
        }
    }
}
