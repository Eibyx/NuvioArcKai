package com.nuvio.tv.ui.kai

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import coil3.BitmapImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import java.lang.ref.WeakReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SAMPLE_WIDTH = 64
private const val SAMPLE_HEIGHT = 36
private const val MAX_REMEMBERED = 160

/** An artwork's colours, without the picture itself: a few kilobytes that can be kept. */
@Stable
class ArtColors internal constructor(val tint: ArtTint, private val sample: IntArray) {
    private val pages = arrayOfNulls<ImageBitmap>(2)
    private val veils = arrayOfNulls<ImageBitmap>(2)
    private val melts = arrayOfNulls<ImageBitmap>(2)

    private val darkNeed by lazy(LazyThreadSafetyMode.PUBLICATION) { veilNeed(sample, SAMPLE_WIDTH, SAMPLE_HEIGHT, light = false) }
    private val lightNeed by lazy(LazyThreadSafetyMode.PUBLICATION) { veilNeed(sample, SAMPLE_WIDTH, SAMPLE_HEIGHT, light = true) }

    /** How much this artwork works against the text over it, see [veilNeed]. */
    fun need(light: Boolean): Float = if (light) lightNeed else darkNeed

    /** The page painted from this artwork: soft, without shapes. */
    fun page(light: Boolean): ImageBitmap = cached(pages, light) { pagePixels(light).toImage() }

    /** The veil that goes over the full screen artwork. */
    fun veil(light: Boolean): ImageBitmap = cached(veils, light) {
        veilPixels(SAMPLE_WIDTH, SAMPLE_HEIGHT, tint.veil(light), light, need(light)).toImage()
    }

    /** The page over the artwork, open at the top right. */
    fun melt(light: Boolean): ImageBitmap = cached(melts, light) {
        meltPixels(pagePixels(light), SAMPLE_WIDTH, SAMPLE_HEIGHT).toImage()
    }

    private fun pagePixels(light: Boolean) =
        ambientPixels(sample, SAMPLE_WIDTH, SAMPLE_HEIGHT, tint.veil(light), light)

    private inline fun cached(
        slots: Array<ImageBitmap?>,
        light: Boolean,
        make: () -> ImageBitmap
    ): ImageBitmap {
        val slot = if (light) 1 else 0
        return slots[slot] ?: make().also { slots[slot] = it }
    }

    private fun IntArray.toImage(): ImageBitmap =
        Bitmap.createBitmap(this, SAMPLE_WIDTH, SAMPLE_HEIGHT, Bitmap.Config.ARGB_8888).asImageBitmap()

    companion object {
        internal fun of(bitmap: Bitmap): ArtColors {
            val pixels = samplePixels(bitmap)
            return ArtColors(artTintOf(pixels, SAMPLE_WIDTH, SAMPLE_HEIGHT), pixels)
        }

        internal fun plainMelt(background: Color): ImageBitmap {
            val argb = background.toArgb()
            val page = IntArray(SAMPLE_WIDTH * SAMPLE_HEIGHT) { argb }
            return Bitmap.createBitmap(
                meltPixels(page, SAMPLE_WIDTH, SAMPLE_HEIGHT),
                SAMPLE_WIDTH,
                SAMPLE_HEIGHT,
                Bitmap.Config.ARGB_8888
            ).asImageBitmap()
        }

        /** For a title without artwork: the page of the theme itself. */
        internal fun flat(accent: Color): ArtColors {
            val tint = ArtTint.of(accent)
            return ArtColors(tint, IntArray(SAMPLE_WIDTH * SAMPLE_HEIGHT) { i ->
                val x = (i % SAMPLE_WIDTH) / (SAMPLE_WIDTH - 1f)
                val y = (i / SAMPLE_WIDTH) / (SAMPLE_HEIGHT - 1f)
                val strength = (1f - (x + y) * 0.5f) * 0.55f
                val r = (accent.red * strength * 255f).toInt()
                val g = (accent.green * strength * 255f).toInt()
                val b = (accent.blue * strength * 255f).toInt()
                (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            })
        }
    }
}

/** Shrinks by averaging a few pixels per cell; a scaled copy of the bitmap would cost more. */
private fun samplePixels(bitmap: Bitmap): IntArray {
    val out = IntArray(SAMPLE_WIDTH * SAMPLE_HEIGHT)
    val cellW = bitmap.width / SAMPLE_WIDTH.toFloat()
    val cellH = bitmap.height / SAMPLE_HEIGHT.toFloat()
    for (y in 0 until SAMPLE_HEIGHT) {
        for (x in 0 until SAMPLE_WIDTH) {
            var r = 0
            var g = 0
            var b = 0
            for (part in 0..2) {
                val px = ((x + 0.2f + part * 0.3f) * cellW).toInt().coerceIn(0, bitmap.width - 1)
                val py = ((y + 0.8f - part * 0.3f) * cellH).toInt().coerceIn(0, bitmap.height - 1)
                val color = bitmap.getPixel(px, py)
                r += (color shr 16) and 0xFF
                g += (color shr 8) and 0xFF
                b += color and 0xFF
            }
            out[y * SAMPLE_WIDTH + x] = (0xFF shl 24) or ((r / 3) shl 16) or ((g / 3) shl 8) or (b / 3)
        }
    }
    return out
}

/** One artwork loaded and ready to be put on screen together with its colours. */
@Stable
class KaiArt internal constructor(val url: String, val image: ImageBitmap, val colors: ArtColors)

object KaiArtwork {
    private val colors = object : LinkedHashMap<String, ArtColors>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ArtColors>?) =
            size > MAX_REMEMBERED
    }

    /** Colours of the last artwork shown, which the screens without an artwork of their own use. */
    var current by mutableStateOf<ArtColors?>(null)
        private set

    // Weak: the picture belongs to the screen that shows it, this only finds it again.
    private var last: WeakReference<KaiArt>? = null

    fun show(art: ArtColors) {
        if (current !== art) current = art
    }

    internal fun show(art: KaiArt) {
        last = WeakReference(art)
        show(art.colors)
    }

    internal fun lastShown(url: String?): KaiArt? = last?.get()?.takeIf { it.url == url }

    fun remembered(url: String?): ArtColors? =
        if (url.isNullOrBlank()) null else synchronized(colors) { colors[url] }

    /**
     * Loads [url] and takes its colours from the very same bitmap, so nothing is downloaded or
     * decoded twice. Null when it cannot be loaded.
     */
    suspend fun load(context: Context, url: String, widthPx: Int, heightPx: Int): KaiArt? {
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(widthPx, heightPx)
            .allowHardware(false)
            .build()
        val image = try {
            (context.imageLoader.execute(request) as? SuccessResult)?.image
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } ?: return null
        return withContext(Dispatchers.Default) {
            val bitmap = (image as? BitmapImage)?.bitmap ?: image.toBitmap()
            val taken = remembered(url) ?: ArtColors.of(bitmap).also {
                synchronized(colors) { colors[url] = it }
            }
            // Painted here, off the main thread, for the look in use now.
            val light = KaiAppearance.light
            if (KaiAppearance.backdrop == KaiBackdropStyle.IMAGE) taken.veil(light) else taken.melt(light)
            taken.page(light)
            KaiArt(url, bitmap.asImageBitmap(), taken)
        }
    }

    /** Only the colours of [url], from a small decode. */
    suspend fun colorsOf(context: Context, url: String): ArtColors? =
        remembered(url) ?: load(context, url, 320, 180)?.colors
}
