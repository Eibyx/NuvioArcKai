package com.nuvio.tv.ui.kai

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Starts fast and lands softly, for what comes on screen. */
val KaiEaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/** Starts and ends softly, for what fades: with the other one half of the change came in a blink. */
val KaiEaseBoth = CubicBezierEasing(0.35f, 0f, 0.25f, 1f)

const val KAI_BACKDROP_MS = 640
private const val ARRIVAL_ZOOM = 0.045f

/** Whether the page lies straight on its artwork now, and not on the colours that cover it. */
val LocalOnPicture = staticCompositionLocalOf<() -> Boolean> { { false } }

/** [content] straight on the artwork, or not any more: a window over it has a page of its own. */
@Composable
fun KaiOnPicture(onPicture: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalOnPicture provides if (onPicture) OnPicture else OffPicture, content = content)
}

private val OnPicture = { true }
private val OffPicture = { false }

@Composable
@ReadOnlyComposable
private fun overTheArtwork(): OverPicture? {
    if (KaiAppearance.backdrop != KaiBackdropStyle.IMAGE || !LocalOnPicture.current()) return null
    return KaiArtwork.current?.over(NuvioTheme.colors.isLight)
}

/**
 * Whether things are dark on light here. It is the theme, except straight on a dark artwork: there the
 * letters and the buttons of the light theme go light on dark too, see [overPicture].
 */
@Composable
@ReadOnlyComposable
fun kaiLightHere(): Boolean = NuvioTheme.colors.isLight && overTheArtwork()?.lightLetters != true

/** Colour of what is written: near white, or near black where it goes on something light. */
@Composable
@ReadOnlyComposable
fun kaiInk(): Color = inkOn(kaiLightHere())

/** The same on a card, which hides the artwork enough to keep the colours of the theme. */
@Composable
@ReadOnlyComposable
fun kaiCardInk(): Color = inkOn(NuvioTheme.colors.isLight)

@Composable
@ReadOnlyComposable
private fun inkOn(light: Boolean): Color {
    val colors = NuvioTheme.colors
    if (KaiAppearance.backdrop == KaiBackdropStyle.PLAIN) return colors.TextPrimary
    return KaiArtwork.current?.tint?.ink(light) ?: colors.TextPrimary
}

/** What keeps the letters apart from the shapes of the artwork, now that no side of it is covered. */
@Composable
@ReadOnlyComposable
fun TextStyle.onPicture(): TextStyle {
    val over = overTheArtwork() ?: return this
    return copy(shadow = if (over.lightLetters) UnderLightLetters else UnderDarkLetters)
}

private val UnderLightLetters = Shadow(Color.Black.copy(alpha = 0.90f), blurRadius = 9f)
private val UnderDarkLetters = Shadow(Color.White.copy(alpha = 0.90f), blurRadius = 9f)

@Stable
class KaiBackdropState {
    internal var leaving by mutableStateOf<KaiArt?>(null)
    internal var shown by mutableStateOf<KaiArt?>(null)
    private val waiting = MutableStateFlow<KaiArt?>(null)
    internal val arrival = Animatable(1f)

    /** How far the picture on screen has melted into its colours, once it is not the one of the title. */
    internal val melted = Animatable(0f)
    internal var leavingMelted by mutableFloatStateOf(0f)

    /** Puts on screen, one after another, the pictures the page asks for in [urls]. */
    internal suspend fun follow(urls: Flow<String?>, onShown: (String) -> Unit, load: suspend (String) -> KaiArt?) = coroutineScope {
        launch { urls.distinctUntilChanged().collectLatest { seek(it, load) } }
        // Not collectLatest: a change that arrives mid-way waits its turn instead of cutting it.
        waiting.filterNotNull().collect { art ->
            if (art.url != shown?.url) {
                onShown(art.url)
                swapTo(art)
            }
        }
    }

    /**
     * What was waiting is dropped with every change: left there, it was put on screen after the title
     * in focus had already got its own back.
     */
    private suspend fun seek(url: String?, load: suspend (String) -> KaiArt?) {
        waiting.value = null
        if (url == null || url == shown?.url) {
            if (melted.value > 0f) melted.animateTo(0f, tween(MELT_MS, easing = KaiEaseBoth))
            return
        }
        coroutineScope {
            // Late or never, the title in focus is not left under the picture of another one.
            val melting = launch {
                delay(LATE_PICTURE_MS)
                melted.animateTo(1f, tween(MELT_MS, easing = KaiEaseBoth))
            }
            val art = if (url.isEmpty()) null else insist { load(url) }
            if (art != null) {
                melting.cancelAndJoin()
                waiting.value = art
            }
        }
    }

    /** A picture that fails is asked for again: one bad moment of the network left the title without it. */
    private suspend fun insist(load: suspend () -> KaiArt?): KaiArt? {
        load()?.let { return it }
        for (pause in RETRIES_MS) {
            delay(pause)
            load()?.let { return it }
        }
        return null
    }

    private suspend fun swapTo(art: KaiArt) {
        leaving = shown
        leavingMelted = melted.value
        arrival.snapTo(0f)
        melted.snapTo(0f)
        shown = art
        KaiArtwork.show(art)
        arrival.animateTo(1f, tween(KAI_BACKDROP_MS, easing = KaiEaseBoth))
        leaving = null
    }
}

private const val LATE_PICTURE_MS = 700L
private const val MELT_MS = 520
private val RETRIES_MS = longArrayOf(1_500L, 5_000L, 15_000L)

/**
 * Starts with the picture already on screen when [url] is the one the previous screen showed, so
 * going from one to the other does not blink.
 */
@Composable
fun rememberKaiBackdropState(url: String?): KaiBackdropState = remember {
    KaiBackdropState().also { state -> KaiArtwork.lastShown(url)?.let { state.shown = it } }
}

/**
 * The artwork of a title over the whole screen with its veil, both in a single node: changing the
 * title crossfades picture and colours together, and only this node is drawn again meanwhile.
 *
 * @param url null while it is not known, which keeps the one on screen, and empty when the title has none.
 * @param pictureAlpha fades only the picture, to uncover the trailer playing behind the window.
 * @param veilAlpha fades the veil, for a trailer that takes the whole screen.
 * @param moreVeil adds to the veil, for a page with a lot written over the artwork.
 * @param cover how much of the page covers the artwork, for a screen that scrolls over it.
 */
@Composable
fun KaiBackdrop(
    url: () -> String?,
    widthPx: Int,
    heightPx: Int,
    modifier: Modifier = Modifier,
    state: KaiBackdropState = remember { KaiBackdropState() },
    style: KaiBackdropStyle = KaiAppearance.backdrop,
    pictureAlpha: () -> Float = { 1f },
    veilAlpha: () -> Float = { 1f },
    moreVeil: () -> Float = { 0f },
    cover: () -> Float = { 0f },
    onShown: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val latestUrl = rememberUpdatedState(url)
    val latestOnShown = rememberUpdatedState(onShown)

    LaunchedEffect(state, widthPx, heightPx) {
        state.follow(
            urls = snapshotFlow { latestUrl.value()?.trim() },
            onShown = { latestOnShown.value(it) },
            load = { KaiArtwork.load(context, it, widthPx, heightPx) }
        )
    }

    val colors = NuvioTheme.colors
    val light = colors.isLight
    val background = colors.Background
    Spacer(
        modifier = modifier.drawBehind {
            val leaving = state.leaving.takeIf { state.arrival.value < 1f }
            val shown = state.shown ?: return@drawBehind
            val arrival = state.arrival.value
            val visible = pictureAlpha()
            val veil = veilAlpha()
            if (style != KaiBackdropStyle.IMAGE) {
                // Only colours. A trailer still has to be seen through them.
                val page = veil * (PAGE_OVER_TRAILER + (1f - PAGE_OVER_TRAILER) * visible)
                if (style == KaiBackdropStyle.PLAIN) {
                    drawRect(background, alpha = page)
                } else {
                    if (leaving != null) drawStretched(leaving.colors.page(light), page * (1f - arrival * arrival))
                    drawStretched(shown.colors.page(light), page * arrival)
                }
                return@drawBehind
            }
            if (leaving != null) {
                drawPicture(leaving.image, visible, 0f)
                drawStretched(leaving.colors.page(light), visible * state.leavingMelted)
            }
            drawPicture(shown.image, visible * arrival, (1f - arrival) * ARRIVAL_ZOOM)
            drawStretched(shown.colors.page(light), visible * state.melted.value)
            val more = moreVeil()
            if (leaving != null) drawVeil(leaving.colors, light, more, veil * (1f - arrival))
            drawVeil(shown.colors, light, more, veil * arrival)
            val covered = cover()
            if (covered > 0f) {
                drawStretched(shown.colors.page(light), covered + (1f - covered) * covered * 0.5f * shown.colors.need(light))
            }
        }
    )
}

private const val PAGE_OVER_TRAILER = 0.6f

/** The page behind a screen that has no artwork of its own, in the colours of the last one seen. */
@Composable
fun KaiPage(modifier: Modifier = Modifier, colors: ArtColors? = KaiArtwork.current) {
    val theme = NuvioTheme.colors
    if (KaiAppearance.backdrop == KaiBackdropStyle.PLAIN) return
    val accent = theme.Secondary
    val page = colors ?: remember(accent) { ArtColors.flat(accent) }
    val light = theme.isLight
    Spacer(modifier.fillMaxSize().drawBehind { drawStretched(page.page(light), 1f) })
}

/** [content] over the page. */
@Composable
fun KaiPageBox(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize()) {
        KaiPage()
        KaiOnPicture(false) { content() }
    }
}

/** The same page for a window of its own, like a dialog that takes the whole screen. */
@Composable
fun KaiFullPage(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val solid = if (NuvioTheme.colors.isLight) Color(0xFFF4F2F7) else Color(0xFF0B0A10)
    Box(modifier.fillMaxSize().background(solid)) {
        KaiPage()
        KaiOnPicture(false) { content() }
    }
}

/** The same all over the picture, so that no side of it looks washed out. */
private fun DrawScope.drawVeil(colors: ArtColors, light: Boolean, more: Float, alpha: Float) {
    if (alpha <= 0f) return
    val over = colors.over(light)
    val veil = 1f - (1f - over.veil) * (1f - more)
    drawRect(colors.tint.veil(light = !over.lightLetters), alpha = (veil * alpha).coerceIn(0f, 1f))
}

private fun DrawScope.drawStretched(image: ImageBitmap, alpha: Float) {
    if (alpha <= 0f) return
    drawImage(
        image = image,
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        alpha = alpha.coerceAtMost(1f),
        filterQuality = FilterQuality.Low
    )
}

private fun DrawScope.drawPicture(image: ImageBitmap, alpha: Float, zoom: Float) {
    if (alpha <= 0f || size.width <= 0f || size.height <= 0f) return
    val target = size.width / size.height
    val source = image.width / image.height.toFloat()
    val srcSize = if (source > target) {
        IntSize((image.height * target).roundToInt().coerceIn(1, image.width), image.height)
    } else {
        IntSize(image.width, (image.width / target).roundToInt().coerceIn(1, image.height))
    }
    // Backdrops keep their subject on the right and near the top.
    val srcOffset = IntOffset(image.width - srcSize.width, (image.height - srcSize.height) / 4)
    withTransform({
        if (zoom > 0f) scale(1f + zoom, 1f + zoom, Offset(size.width * 0.7f, size.height * 0.5f))
    }) {
        drawImage(
            image = image,
            srcOffset = srcOffset,
            srcSize = srcSize,
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            alpha = alpha.coerceAtMost(1f),
            filterQuality = FilterQuality.Low
        )
    }
}
