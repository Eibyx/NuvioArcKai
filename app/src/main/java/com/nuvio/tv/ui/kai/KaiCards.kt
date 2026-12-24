package com.nuvio.tv.ui.kai

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewResponder
import androidx.compose.foundation.relocation.bringIntoViewResponder
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nuvio.tv.ui.components.FocusMarqueeText
import com.nuvio.tv.ui.components.MonochromePosterPlaceholder
import com.nuvio.tv.ui.components.WatchedMarker

/** Room at both sides of every screen. */
val KaiMargin = 36.dp

/** Name of a block of a page. */
@Composable
fun KaiSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold).onPicture(),
        color = kaiInk(),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** A block of a page: its name, at the left margin, over its content. */
@Composable
fun KaiSection(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    content: @Composable () -> Unit
) {
    Column(modifier.fillMaxWidth().kaiBlock().padding(top = 8.dp, bottom = 16.dp)) {
        Row(
            modifier = Modifier.padding(start = KaiMargin, end = KaiMargin, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KaiSectionTitle(title)
            if (!note.isNullOrBlank()) {
                Text(
                    text = note,
                    style = kaiNoteStyle().onPicture(),
                    color = kaiInk().copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        content()
    }
}

/** Name of a cover or of a person, under its picture. */
@Composable
fun kaiNameStyle(): TextStyle =
    MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold)

/** The smaller line that goes with a name. */
@Composable
fun kaiNoteStyle(): TextStyle =
    MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp)

/**
 * A picture asked for at the size it is shown, so a TV with 1 GB never decodes more than it needs.
 * When it fails, [fallback] takes its place.
 */
@Composable
fun KaiPicture(
    url: String?,
    size: DpSize,
    shape: Shape,
    modifier: Modifier = Modifier,
    fallback: String? = null,
    description: String? = null,
    alignment: Alignment = Alignment.Center,
    placeholder: @Composable BoxScope.() -> Unit = {
        MonochromePosterPlaceholder(contentDescription = description, modifier = Modifier.fillMaxSize())
    }
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var failed by remember(url) { mutableStateOf(false) }
    val shown = if (failed) fallback?.takeIf { it != url } else url
    Box(modifier.size(size).clip(shape).background(kaiInk().copy(alpha = 0.10f))) {
        if (shown.isNullOrBlank()) {
            placeholder()
        } else {
            val model = remember(context, shown, size, density) {
                val px = with(density) { IntSize(size.width.roundToPx(), size.height.roundToPx()) }
                ImageRequest.Builder(context)
                    .data(shown)
                    .size(px.width.coerceAtLeast(1), px.height.coerceAtLeast(1))
                    .crossfade(160)
                    .build()
            }
            AsyncImage(
                model = model,
                contentDescription = description,
                onError = { failed = true },
                contentScale = ContentScale.Crop,
                alignment = alignment,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Cover of a title with its name under it. Only the picture grows and takes the ring, so the names
 * of the row stay in line.
 *
 * @param focusModifier goes on what takes the focus; [modifier] on the whole card.
 */
@Composable
fun KaiCoverCard(
    image: String?,
    name: String,
    width: Dp,
    height: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusModifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    growth: Float = 1.06f,
    fallback: String? = null,
    watched: Boolean = false,
    note: String? = null,
    showName: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onFocus: (Boolean) -> Unit = {},
    placeholder: @Composable BoxScope.() -> Unit = {
        MonochromePosterPlaceholder(contentDescription = name, modifier = Modifier.fillMaxSize())
    },
    over: @Composable BoxScope.(focused: Boolean) -> Unit = {}
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    var focused by remember { mutableStateOf(false) }
    Column(modifier.zIndex(if (focused) 1f else 0f).width(width)) {
        KaiPressable(
            onClick = onClick,
            onLongClick = onLongClick,
            shape = shape,
            focusedScale = growth,
            onFocus = {
                focused = it
                onFocus(it)
            },
            modifier = focusModifier
        ) { hasFocus ->
            KaiPicture(
                url = image,
                fallback = fallback,
                description = name,
                size = DpSize(width, height),
                shape = shape,
                placeholder = placeholder
            )
            if (watched) {
                WatchedMarker(modifier = Modifier.align(Alignment.TopEnd).padding(7.dp))
            }
            over(hasFocus)
        }
        if (showName) Column(Modifier.kaiUnderPicture(focused, height, growth)) {
            FocusMarqueeText(
                text = name,
                focused = focused,
                style = kaiNameStyle().onPicture(),
                color = kaiInk(),
                modifier = Modifier.fillMaxWidth().padding(top = 9.dp)
            )
            if (!note.isNullOrBlank()) {
                Text(
                    text = note,
                    style = kaiNoteStyle().onPicture(),
                    color = kaiInk().copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }
    }
}

/**
 * For the texts under a picture that grows with the focus: they go down with its edge, so the ring
 * never touches the letters. [height] is that of the picture, zero when it only grows upwards, and
 * [space] what is free between both.
 */
@Composable
fun Modifier.kaiUnderPicture(focused: Boolean, height: Dp, growth: Float, space: Dp = 9.dp): Modifier {
    val move = animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = CARD_GROW_SPEC,
        label = "name"
    )
    val room = (height * ((growth - 1f) / 2f) + RING_REACH * growth + 4.5.dp - space).coerceAtLeast(0.dp)
    return graphicsLayer { translationY = move.value * room.toPx() }
}

/** How far the ring goes outside of what has the focus. */
private val RING_REACH = 5.4.dp

/** How the app scrolls: softly, or as the system does when smooth scrolling is off in the settings. */
@OptIn(ExperimentalFoundationApi::class)
@Suppress("DEPRECATION")
@Composable
private fun inheritedScroll(): AnimationSpec<Float> = LocalBringIntoViewSpec.current.scrollAnimationSpec

/**
 * How a row of cards follows the focus: it moves only when the card in focus, or the one that
 * comes after it, would be cut.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun rememberKaiRowSpec(peek: Dp = 110.dp): BringIntoViewSpec {
    val room = with(LocalDensity.current) { peek.toPx() }
    val scroll = inheritedScroll()
    return remember(room, scroll) {
        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        object : BringIntoViewSpec {
            override val scrollAnimationSpec: AnimationSpec<Float> = scroll

            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val before = offset - room
                val after = offset + size + room - containerSize
                return when {
                    size + room * 2 >= containerSize -> offset - (containerSize - size) / 2f
                    before < 0f -> before
                    after > 0f -> after
                    else -> 0f
                }
            }
        }
    }
}

/**
 * How a grid of covers follows the focus: always with the names of the row in sight, since they are
 * [below] the cover that has it, and what comes [above].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun rememberKaiGridSpec(above: Dp, below: Dp): BringIntoViewSpec {
    val density = LocalDensity.current
    val scroll = inheritedScroll()
    return remember(density, above, below, scroll) {
        val before = with(density) { above.toPx() }
        val after = with(density) { below.toPx() }
        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        object : BringIntoViewSpec {
            override val scrollAnimationSpec: AnimationSpec<Float> = scroll

            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val start = offset - before
                val end = offset + size + after - containerSize
                return when {
                    start < 0f || size + before + after > containerSize -> start
                    end > 0f -> end
                    else -> 0f
                }
            }
        }
    }
}

/** How a page follows the focus: the block that has it goes to the top of the screen. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun rememberKaiPageSpec(top: Dp = 20.dp, frozen: () -> Boolean = { false }): BringIntoViewSpec {
    val room = with(LocalDensity.current) { top.toPx() }
    val scroll = inheritedScroll()
    return remember(room, scroll) {
        @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
        object : BringIntoViewSpec {
            override val scrollAnimationSpec: AnimationSpec<Float> = scroll

            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
                if (frozen()) 0f else offset - room
        }
    }
}

/**
 * Marks a block of a page: whatever takes the focus inside of it asks the page to show the whole
 * block. [extraTop] and [extraBottom] add what belongs to it but lies in another item of the page.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.kaiBlock(extraTop: () -> Float = { 0f }, extraBottom: () -> Float = { 0f }): Modifier {
    val size = remember { mutableStateOf(IntSize.Zero) }
    val responder = remember {
        object : BringIntoViewResponder {
            override fun calculateRectForParent(localRect: Rect): Rect = Rect(
                left = 0f,
                top = -extraTop(),
                right = size.value.width.toFloat(),
                bottom = size.value.height + extraBottom()
            )

            override suspend fun bringChildIntoView(localRect: () -> Rect?) = Unit
        }
    }
    return this.onSizeChanged { size.value = it }.bringIntoViewResponder(responder)
}
