package com.nuvio.tv.ui.kai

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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

/** Starts fast and lands softly: every movement of the new look uses it. */
val KaiEaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

const val KAI_BACKDROP_MS = 520
private const val ARRIVAL_ZOOM = 0.045f

/** Colour of what is written over the artwork: near white, or near black on the light theme. */
@Composable
@ReadOnlyComposable
fun kaiInk(): Color {
    val colors = NuvioTheme.colors
    if (KaiAppearance.backdrop == KaiBackdropStyle.PLAIN) return colors.TextPrimary
    return KaiArtwork.current?.tint?.ink(colors.isLight) ?: colors.TextPrimary
}

@Stable
class KaiBackdropState {
    internal var leaving by mutableStateOf<KaiArt?>(null)
    internal var shown by mutableStateOf<KaiArt?>(null)
    internal var waiting by mutableStateOf<KaiArt?>(null)
    internal val arrival = Animatable(1f)

    internal suspend fun swapTo(art: KaiArt) {
        leaving = shown
        arrival.snapTo(0f)
        shown = art
        KaiArtwork.show(art)
        arrival.animateTo(1f, tween(KAI_BACKDROP_MS, easing = KaiEaseOut))
        leaving = null
    }
}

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
 * @param pictureAlpha fades only the picture, to uncover the trailer playing behind the window.
 * @param veilAlpha fades the veil, for a trailer that takes the whole screen.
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
    cover: () -> Float = { 0f },
    onShown: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val latestUrl = rememberUpdatedState(url)
    val latestOnShown = rememberUpdatedState(onShown)

    LaunchedEffect(state, widthPx, heightPx) {
        snapshotFlow { latestUrl.value()?.takeIf { it.isNotBlank() } }
            .distinctUntilChanged()
            .collectLatest { target ->
                if (target == null || target == state.shown?.url) return@collectLatest
                KaiArtwork.load(context, target, widthPx, heightPx)?.let { state.waiting = it }
            }
    }
    LaunchedEffect(state) {
        // Not collectLatest: a change that arrives mid-way waits its turn instead of cutting it.
        snapshotFlow { state.waiting }.filterNotNull().collect { art ->
            if (art.url != state.shown?.url) {
                latestOnShown.value(art.url)
                state.swapTo(art)
            }
        }
    }

    val colors = NuvioTheme.colors
    val light = colors.isLight
    val background = colors.Background
    val plainMelt = if (style == KaiBackdropStyle.PLAIN) {
        remember(background) { plainMelt(background) }
    } else {
        null
    }
    Spacer(
        modifier = modifier.drawBehind {
            val leaving = state.leaving
            val shown = state.shown ?: return@drawBehind
            val arrival = state.arrival.value
            val visible = pictureAlpha()
            if (leaving != null && arrival < 1f) drawPicture(leaving.image, visible, 0f)
            drawPicture(shown.image, visible * arrival, (1f - arrival) * ARRIVAL_ZOOM)
            val veil = veilAlpha()
            if (leaving != null && arrival < 1f) {
                drawStretched(plainMelt ?: leaving.colors.over(style, light), veil * (1f - arrival))
            }
            drawStretched(plainMelt ?: shown.colors.over(style, light), veil * arrival)
            val covered = cover()
            if (covered > 0f) {
                if (plainMelt != null) drawRect(background, alpha = covered)
                else drawStretched(shown.colors.page(light), covered + (1f - covered) * covered * 0.5f * shown.colors.need(light))
            }
        }
    )
}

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
        content()
    }
}

/** The same page for a window of its own, like a dialog that takes the whole screen. */
@Composable
fun KaiFullPage(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val solid = if (NuvioTheme.colors.isLight) Color(0xFFF4F2F7) else Color(0xFF0B0A10)
    Box(modifier.fillMaxSize().background(solid)) {
        KaiPage()
        content()
    }
}

private fun ArtColors.over(style: KaiBackdropStyle, light: Boolean): ImageBitmap =
    if (style == KaiBackdropStyle.IMAGE) veil(light) else melt(light)

private fun plainMelt(background: Color): ImageBitmap = ArtColors.plainMelt(background)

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
