package com.nuvio.tv.ui.kai

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Colours taken from one artwork: what veils it, and what is written over that veil. */
@Immutable
data class ArtTint(
    val darkVeil: Color,
    val lightVeil: Color,
    val darkInk: Color,
    val lightInk: Color,
    /** The most vivid colour of the artwork, for glows. */
    val glow: Color
) {
    fun veil(light: Boolean): Color = if (light) lightVeil else darkVeil
    fun ink(light: Boolean): Color = if (light) lightInk else darkInk

    companion object {
        fun of(accent: Color): ArtTint {
            val hsv = FloatArray(3)
            rgbToHsv(accent.toArgb(), hsv)
            return fromHue(hsv[0], hsv[1])
        }

        internal fun fromHue(hue: Float, saturation: Float): ArtTint {
            // A grey picture must not be painted with a colour it does not have.
            val strength = (saturation / 0.45f).coerceIn(0f, 1f)
            return ArtTint(
                darkVeil = Color.hsv(hue, 0.76f * strength, 0.13f),
                lightVeil = Color.hsv(hue, 0.10f * strength, 0.985f),
                darkInk = Color.hsv(hue, 0.045f * strength, 1f),
                lightInk = Color.hsv(hue, 0.76f * strength, 0.23f),
                glow = Color.hsv(hue, max(0.55f * strength, min(saturation, 0.8f)), 0.92f)
            )
        }
    }
}

private const val HUE_BUCKETS = 24

/**
 * The hue that dominates an artwork. The left side and the bottom count double because that is
 * where the veil and the text go, so the veil continues the picture instead of changing its colour.
 */
internal fun artTintOf(pixels: IntArray, width: Int, height: Int): ArtTint {
    val weights = FloatArray(HUE_BUCKETS)
    val sines = FloatArray(HUE_BUCKETS)
    val cosines = FloatArray(HUE_BUCKETS)
    val saturations = FloatArray(HUE_BUCKETS)
    val hsv = FloatArray(3)
    var total = 0f
    var totalSaturation = 0f
    for (y in 0 until height) {
        for (x in 0 until width) {
            rgbToHsv(pixels[y * width + x], hsv)
            val place = (if (x < width / 2) 2f else 1f) * (if (y > height / 2) 1.5f else 1f)
            total += place
            totalSaturation += place * hsv[1] * min(1f, hsv[2] * 2f)
            // Near black and near grey pixels carry a hue that is only noise.
            val weight = place * hsv[1] * hsv[1] * hsv[2]
            if (weight <= 0.002f) continue
            val bucket = ((hsv[0] / 360f) * HUE_BUCKETS).toInt().coerceIn(0, HUE_BUCKETS - 1)
            val radians = Math.toRadians(hsv[0].toDouble())
            weights[bucket] += weight
            sines[bucket] += weight * kotlin.math.sin(radians).toFloat()
            cosines[bucket] += weight * kotlin.math.cos(radians).toFloat()
            saturations[bucket] += weight * hsv[1]
        }
    }
    if (total <= 0f) return ArtTint.fromHue(230f, 0f)
    // Neighbouring buckets are summed so that a hue sitting on a border is not split in two.
    var best = 0
    var bestWeight = -1f
    for (i in 0 until HUE_BUCKETS) {
        val sum = weights[i] + weights[(i + 1) % HUE_BUCKETS] + weights[(i + HUE_BUCKETS - 1) % HUE_BUCKETS]
        if (sum > bestWeight) {
            bestWeight = sum
            best = i
        }
    }
    if (bestWeight <= 0f) return ArtTint.fromHue(230f, 0f)
    var sine = 0f
    var cosine = 0f
    var saturation = 0f
    var weight = 0f
    for (offset in -1..1) {
        val i = (best + offset + HUE_BUCKETS) % HUE_BUCKETS
        sine += sines[i]
        cosine += cosines[i]
        saturation += saturations[i]
        weight += weights[i]
    }
    val hue = ((Math.toDegrees(kotlin.math.atan2(sine, cosine).toDouble()) + 360.0) % 360.0).toFloat()
    val average = totalSaturation / total
    return ArtTint.fromHue(hue, min(saturation / weight, average * 1.9f))
}

internal fun rgbToHsv(argb: Int, out: FloatArray) {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val high = max(r, max(g, b))
    val low = min(r, min(g, b))
    val range = high - low
    out[2] = high
    out[1] = if (high <= 0f) 0f else range / high
    out[0] = when {
        range <= 0f -> 0f
        high == r -> 60f * (((g - b) / range) % 6f)
        high == g -> 60f * ((b - r) / range + 2f)
        else -> 60f * ((r - g) / range + 4f)
    }.let { if (it < 0f) it + 360f else it }
}

private const val AMBIENT_BLUR_PASSES = 3

/**
 * The page background made from an artwork: the picture blurred until only its colours are left,
 * under a veil of the same hue. It is worked out once on a few thousand pixels, so on screen it
 * is a single stretched image and costs nothing while scrolling.
 */
internal fun ambientPixels(
    source: IntArray,
    width: Int,
    height: Int,
    veil: Color,
    light: Boolean
): IntArray {
    val channels = Array(3) { FloatArray(width * height) }
    for (i in source.indices) {
        channels[0][i] = ((source[i] shr 16) and 0xFF).toFloat()
        channels[1][i] = ((source[i] shr 8) and 0xFF).toFloat()
        channels[2][i] = (source[i] and 0xFF).toFloat()
    }
    val radiusX = max(1, width / 7)
    val radiusY = max(1, height / 7)
    repeat(AMBIENT_BLUR_PASSES) {
        channels.forEach { channel ->
            boxBlur(channel, width, height, radiusX, horizontal = true)
            boxBlur(channel, width, height, radiusY, horizontal = false)
        }
    }
    val veilRgb = floatArrayOf(veil.red * 255f, veil.green * 255f, veil.blue * 255f)
    val near = if (light) 0.52f else 0.42f
    val far = if (light) 0.80f else 0.88f
    val saturation = if (light) 1.7f else 1.55f
    return IntArray(width * height) { i ->
        val x = (i % width) / (width - 1f)
        val y = (i / width) / (height - 1f)
        val amount = near + (far - near) * ((x * 0.42f + y * 0.9f) / 1.32f).coerceIn(0f, 1f)
        val grey = channels[0][i] * 0.30f + channels[1][i] * 0.59f + channels[2][i] * 0.11f
        var argb = 0xFF
        for (c in 0..2) {
            val vivid = (grey + (channels[c][i] - grey) * saturation).coerceIn(0f, 255f)
            val mixed = vivid * (1f - amount) + veilRgb[c] * amount
            argb = (argb shl 8) or (mixed + 0.5f).toInt().coerceIn(0, 255)
        }
        argb
    }
}

private fun boxBlur(data: FloatArray, width: Int, height: Int, radius: Int, horizontal: Boolean) {
    val length = if (horizontal) width else height
    val lines = if (horizontal) height else width
    val step = if (horizontal) 1 else width
    val lineStep = if (horizontal) width else 1
    val line = FloatArray(length)
    val span = radius * 2 + 1
    for (l in 0 until lines) {
        val start = l * lineStep
        for (i in 0 until length) line[i] = data[start + i * step]
        var sum = 0f
        for (i in -radius..radius) sum += line[abs(i).let { if (i < 0) 0 else min(it, length - 1) }]
        for (i in 0 until length) {
            data[start + i * step] = sum / span
            sum += line[min(i + radius + 1, length - 1)] - line[max(i - radius, 0)]
        }
    }
}

/**
 * How much an artwork works against what is written on the page that covers it, from 0 to 1: for
 * white letters, a bright picture or one full of bright details; for dark letters, the opposite.
 */
internal fun veilNeed(sample: IntArray, width: Int, height: Int, light: Boolean): Float {
    var sum = 0f
    var squares = 0f
    var count = 0
    for (y in (height * 0.30f).toInt() until height) {
        for (x in 0 until width / 2) {
            val color = sample[y * width + x]
            val shine = shineOf(color)
            val against = if (light) 1f - shine else shine
            sum += against
            squares += against * against
            count++
        }
    }
    if (count == 0) return 0f
    val mean = sum / count
    val spread = kotlin.math.sqrt((squares / count - mean * mean).coerceAtLeast(0f))
    return ((mean + spread * 0.5f - 0.34f) / 0.30f).coerceIn(0f, 1f)
}

/**
 * How text goes straight on an artwork: with [lightLetters] or dark ones, and how much [veil] covers
 * the picture for them. It is one figure for the whole picture: a veil only under the text left one
 * side of the page washed out.
 */
@Immutable
data class OverPicture(val lightLetters: Boolean, val veil: Float)

/**
 * The dark theme always writes in light letters. The light one keeps its dark letters while the
 * picture can still be seen under the veil they need, and turns to light ones on a dark picture.
 */
internal fun overPicture(sample: IntArray, width: Int, height: Int, light: Boolean): OverPicture {
    var sum = 0f
    var squares = 0f
    var steps = 0f
    var count = 0
    for (y in (height * 0.12f).toInt() until height) {
        for (x in 0 until (width * 0.56f).toInt()) {
            val shine = shineOf(sample[y * width + x])
            sum += shine
            squares += shine * shine
            steps += (abs(shine - shineOf(sample[y * width + x + 1])) + abs(shine - shineOf(sample[(y - 1) * width + x]))) / 2f
            count++
        }
    }
    val mean = sum / count
    val spread = kotlin.math.sqrt((squares / count - mean * mean).coerceAtLeast(0f)) * 0.8f
    // The names under the last row go at the very bottom, which may have nothing to do with the rest.
    val bottom = shineOfRows(sample, width, (height * 0.80f).toInt(), height)
    val underLight = veilUnderLight(max(mean + spread, bottom))
    val usual = veilUnderDark(mean - spread)
    val underDark = max(usual, veilUnderDark(bottom))
    val darkLetters = light && (usual <= USUAL_VEIL_FOR_DARK_LETTERS || usual <= underLight) &&
        underDark <= MOST_VEIL_FOR_DARK_LETTERS
    // Small shapes behind the letters, like a crowd or lit windows, bother more than plain light.
    val forDetail = ((steps / count - CALM_DETAIL) * 4f).coerceIn(0f, 0.18f)
    val veil = 1f - (1f - if (darkLetters) underDark else underLight) * (1f - forDetail)
    return OverPicture(!darkLetters, veil.coerceIn(LEAST_VEIL, MOST_VEIL))
}

private fun veilUnderLight(shine: Float): Float =
    if (shine <= MOST_UNDER_LIGHT) 0f else (shine - MOST_UNDER_LIGHT) / (shine - DARK_VEIL_SHINE)

private fun veilUnderDark(shine: Float): Float =
    if (shine >= LEAST_UNDER_DARK) 0f else (LEAST_UNDER_DARK - shine) / (LIGHT_VEIL_SHINE - shine)

private fun shineOfRows(sample: IntArray, width: Int, from: Int, to: Int): Float {
    var sum = 0f
    for (i in from * width until to * width) sum += shineOf(sample[i])
    return sum / ((to - from) * width)
}

private fun shineOf(color: Int): Float =
    (((color shr 16) and 0xFF) * 0.30f + ((color shr 8) and 0xFF) * 0.59f + (color and 0xFF) * 0.11f) / 255f

// How bright the picture may be left under light letters, and how dark under dark ones.
private const val MOST_UNDER_LIGHT = 0.51f
private const val LEAST_UNDER_DARK = 0.56f
private const val DARK_VEIL_SHINE = 0.06f
private const val LIGHT_VEIL_SHINE = 0.95f
private const val USUAL_VEIL_FOR_DARK_LETTERS = 0.40f
private const val MOST_VEIL_FOR_DARK_LETTERS = 0.46f
private const val CALM_DETAIL = 0.055f
private const val LEAST_VEIL = 0.12f
private const val MOST_VEIL = 0.60f
