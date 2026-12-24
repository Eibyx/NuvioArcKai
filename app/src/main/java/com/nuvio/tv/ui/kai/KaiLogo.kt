package com.nuvio.tv.ui.kai

import android.graphics.Bitmap
import android.os.Build
import android.util.LruCache
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.BitmapImage
import coil3.Image
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.request.transformations
import com.nuvio.tv.ui.util.TrimTransparentEdges
import com.nuvio.tv.ui.util.directedFor
import kotlinx.coroutines.delay

internal enum class LogoTone { LIGHT, DARK, COLOURED }

private val tones = LruCache<String, LogoTone>(128)
private const val LATE_LOGO_MS = 900L

/**
 * The logo of a title, or its name in large letters when it has none. A logo made only of white
 * would vanish on the light theme, and a black one on the dark theme, so those take the ink.
 */
@Composable
fun KaiLogo(
    url: String?,
    title: String,
    ink: Color,
    modifier: Modifier = Modifier,
    maxWidth: Dp,
    maxHeight: Dp,
    alignment: Alignment = Alignment.BottomStart,
    titleStyle: TextStyle = MaterialTheme.typography.displaySmall
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var failed by remember(url) { mutableStateOf(false) }
    var arrived by remember(url) { mutableStateOf(false) }
    // A logo that takes long leaves a hole where the name should be, so the name is written until it comes.
    var late by remember(url) { mutableStateOf(false) }
    LaunchedEffect(url) {
        delay(LATE_LOGO_MS)
        late = true
    }
    val centred = alignment != Alignment.BottomStart && alignment != Alignment.CenterStart &&
        alignment != Alignment.TopStart
    Box(modifier = modifier, contentAlignment = alignment) {
        if (!url.isNullOrBlank() && !failed) {
            val widthPx = with(density) { maxWidth.roundToPx() }
            val heightPx = with(density) { maxHeight.roundToPx() }
            val model = remember(context, url, widthPx, heightPx) {
                ImageRequest.Builder(context).data(url).size(widthPx, heightPx)
                    .transformations(TrimTransparentEdges)
                    // Its pixels are read, and those of a picture kept in the graphics memory cannot be.
                    .allowHardware(false).crossfade(180).build()
            }
            // Read while drawing: the ink changes with the picture behind, after the logo has arrived.
            val latestInk = rememberUpdatedState(ink)
            AsyncImage(
                model = model,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                transform = { state ->
                    if (state !is AsyncImagePainter.State.Success) return@AsyncImage state
                    val tone = toneOf(url, state.result.image)
                    if (tone == LogoTone.COLOURED) state
                    else state.copy(painter = InkPainter(state.painter, tone) { latestInk.value })
                },
                onState = {
                    if (it is AsyncImagePainter.State.Error) failed = true
                    if (it is AsyncImagePainter.State.Success) arrived = true
                },
                contentScale = ContentScale.Fit,
                alignment = alignment
            )
        }
        if (title.isNotBlank() && (url.isNullOrBlank() || failed || (late && !arrived))) {
            Text(
                text = title,
                style = titleStyle.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = if (titleStyle.fontSize.isSpecified) titleStyle.fontSize * 1.02f else 1.02.em,
                    letterSpacing = (-0.6).sp,
                    textAlign = if (centred) TextAlign.Center else TextAlign.Start
                ).directedFor(title).onPicture(),
                color = ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun Color.isDarkInk(): Boolean = red * 0.30f + green * 0.59f + blue * 0.11f < 0.5f

internal fun toneOf(url: String, image: Image): LogoTone {
    tones.get(url)?.let { return it }
    val bitmap = (image as? BitmapImage)?.bitmap ?: return LogoTone.COLOURED
    if (!bitmap.pixelsCanBeRead()) return LogoTone.COLOURED
    return measureTone(bitmap).also { tones.put(url, it) }
}

/** Reading a picture that lives in the graphics memory closes the app. */
internal fun Bitmap.pixelsCanBeRead(): Boolean =
    !isRecycled && (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || config != Bitmap.Config.HARDWARE)

private fun measureTone(bitmap: Bitmap): LogoTone {
    val hsv = FloatArray(3)
    var visible = 0
    var light = 0
    var dark = 0
    for (row in 0 until 24) {
        for (column in 0 until 48) {
            val argb = bitmap.getPixel(
                ((column + 0.5f) * bitmap.width / 48f).toInt().coerceAtMost(bitmap.width - 1),
                ((row + 0.5f) * bitmap.height / 24f).toInt().coerceAtMost(bitmap.height - 1)
            )
            if ((argb ushr 24) < 150) continue
            visible++
            rgbToHsv(argb, hsv)
            if (hsv[2] > 0.74f && hsv[1] < 0.22f) light++
            if (hsv[2] < 0.24f) dark++
        }
    }
    return when {
        visible == 0 -> LogoTone.COLOURED
        light > visible * 0.72f -> LogoTone.LIGHT
        dark > visible * 0.80f -> LogoTone.DARK
        else -> LogoTone.COLOURED
    }
}

/** A logo of a single tone, in the ink of the page where its own would vanish. */
private class InkPainter(private val logo: Painter, private val tone: LogoTone, private val ink: () -> Color) : Painter() {
    private var alpha = 1f

    override val intrinsicSize: Size get() = logo.intrinsicSize

    override fun applyAlpha(alpha: Float): Boolean {
        this.alpha = alpha
        return true
    }

    override fun DrawScope.onDraw() {
        val now = ink()
        val vanishes = if (now.isDarkInk()) tone == LogoTone.LIGHT else tone == LogoTone.DARK
        with(logo) { draw(size, alpha, if (vanishes) ColorFilter.tint(now) else null) }
    }
}
