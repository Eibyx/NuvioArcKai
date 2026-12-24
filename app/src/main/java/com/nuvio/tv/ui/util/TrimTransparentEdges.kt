package com.nuvio.tv.ui.util

import android.graphics.Bitmap
import coil3.size.Size
import coil3.transform.Transformation

/**
 * Takes the empty margin off a logo. Many come centred in a wide transparent picture, so drawn as
 * they are they start to the right of the text under them and look smaller than they should.
 */
object TrimTransparentEdges : Transformation() {
    override val cacheKey: String = "trim_transparent_edges"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        if (!input.hasAlpha() || input.width < 2 || input.height < 2) return input
        val row = IntArray(input.width)
        val ink = inkBounds(input.width, input.height) { y -> row.also { input.getPixels(it, 0, input.width, 0, y, input.width, 1) } }
        if (ink == null || (ink.width == input.width && ink.height == input.height)) return input
        return Bitmap.createBitmap(input, ink.left, ink.top, ink.width, ink.height)
    }
}

internal data class InkBounds(val left: Int, val top: Int, val width: Int, val height: Int)

/** A softer pixel than this is the end of a shadow, which nobody sees as part of the logo. */
private const val SEEN_ALPHA = 48

/** Where the visible part is, or null when there is none. [row] gives the ARGB pixels of a line. */
internal fun inkBounds(width: Int, height: Int, row: (Int) -> IntArray): InkBounds? {
    var left = width
    var right = -1
    var top = -1
    var bottom = -1
    for (y in 0 until height) {
        val pixels = row(y)
        var first = 0
        while (first < width && (pixels[first] ushr 24) < SEEN_ALPHA) first++
        if (first == width) continue
        var last = width - 1
        while ((pixels[last] ushr 24) < SEEN_ALPHA) last--
        if (top < 0) top = y
        bottom = y
        if (first < left) left = first
        if (last > right) right = last
    }
    return if (top < 0) null else InkBounds(left, top, right - left + 1, bottom - top + 1)
}
