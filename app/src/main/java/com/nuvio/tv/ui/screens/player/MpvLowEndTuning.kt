package com.nuvio.tv.ui.screens.player

/**
 * Kai: MPV settings for weak TVs (the user's TCL: 1 GB of RAM, armeabi-v7a), taken from a log
 * where MPV stuttered (audio underruns, 1–1.7 s frozen frames, 96 MB of free RAM):
 *
 * - [demuxerBytes]: a 64 MB forward + 64 MB back cache does not fit next to software decoding on
 *   a 1 GB box; low-RAM devices keep 32 MB forward and 8 MB back (seeking back still works, just
 *   re-downloads sooner). Other devices keep Arc's values.
 * - [subtitleCacheOptions]: libass may keep up to 128 MB of drawn letters; a 1 GB TV gets [SUBTITLE_CACHE_MB].
 * - [jump]: skipping lands on a key frame, as ExoPlayer does here, instead of decoding up to ten
 *   seconds of video to reach the exact frame.
 * - [softwareDecodeOptions]: when MPV decodes in software (10-bit H.264 the TV cannot decode),
 *   skip the H.264 loop filter and allow the fast decoder paths, and drop late frames in the
 *   decoder as well as at output, so sound stays in sync instead of underrunning. These are the
 *   usual mpv settings for slow CPUs; quality loss is small next to stutter.
 */
internal object MpvLowEndTuning {
    data class DemuxerBytes(val forward: Long, val back: Long)

    private const val MB = 1024L * 1024L
    val ARC_DEMUXER = DemuxerBytes(forward = 64 * MB, back = 64 * MB)
    val LOW_RAM_DEMUXER = DemuxerBytes(forward = 32 * MB, back = 8 * MB)

    fun demuxerBytes(lowRam: Boolean): DemuxerBytes = if (lowRam) LOW_RAM_DEMUXER else ARC_DEMUXER

    /** Drawn letters kept for styled subtitles on a TV with little memory, in both players. */
    const val SUBTITLE_CACHE_MB = 48
    const val SUBTITLE_GLYPHS = 4_000

    fun subtitleCacheOptions(lowRam: Boolean): Map<String, String> = if (lowRam) {
        mapOf("sub-glyph-limit" to SUBTITLE_GLYPHS.toString(), "sub-bitmap-max-size" to SUBTITLE_CACHE_MB.toString())
    } else {
        emptyMap()
    }

    /**
     * The `seek` command (amount, flags) of a skip. A relative one goes to the next key frame in its
     * own direction, so a skip forward never lands behind where it started.
     */
    fun jump(targetMs: Long, currentMs: Long, direction: Int): Pair<String, String> {
        val delta = targetMs - currentMs
        val relative = (direction > 0 && delta > 0) || (direction < 0 && delta < 0)
        val amount = (if (relative) delta else targetMs.coerceAtLeast(0L)) / 1000.0
        return String.format(java.util.Locale.US, "%.3f", amount) to if (relative) "relative+keyframes" else "absolute+keyframes"
    }

    /**
     * The options of a stream. The cheap decoder paths only touch decoding in the processor (the TV chip ignores
     * them), so with [smooth] they are ready before mpv knows who decodes; late frames are only dropped inside the
     * decoder while [software] decoding is really going on.
     */
    fun decodeOptions(smooth: Boolean, software: Boolean): Map<String, String> =
        softwareDecodeOptions(smooth || software) + ("framedrop" to softwareDecodeOptions(software).getValue("framedrop"))

    private const val SMOOTH_HEIGHT = 720

    /** Up to DVD size the processor has plenty of time, and drawing smaller would gain nothing. */
    private const val EASY_PIXELS = 1024 * 576

    /** Whether the processor, and not the TV chip, decodes a picture big enough to need help. Null: not known yet. */
    fun isHeavySoftwareVideo(hwdecCurrent: String?, videoWidth: Int, videoHeight: Int): Boolean? = when {
        hwdecCurrent.isNullOrBlank() || videoWidth <= 0 || videoHeight <= 0 -> null
        hwdecCurrent != "no" -> false
        else -> videoWidth * videoHeight > EASY_PIXELS
    }

    /**
     * Size of the picture mpv draws while the processor decodes: 720 lines, that the TV enlarges by itself. Video and
     * styled subtitles are then under half the points of 1080p, in work and in memory. Null: the size of the screen.
     */
    fun drawingSize(smooth: Boolean, heavySoftware: Boolean, viewWidth: Int, viewHeight: Int): Pair<Int, Int>? {
        if (!smooth || !heavySoftware || viewWidth <= 0 || viewHeight <= SMOOTH_HEIGHT) return null
        val width = (viewWidth.toLong() * SMOOTH_HEIGHT / viewHeight).toInt()
        return (width - width % 2) to SMOOTH_HEIGHT
    }

    /** Option → value while software decoding; the second map puts mpv's defaults back. */
    fun softwareDecodeOptions(active: Boolean): Map<String, String> = if (active) {
        mapOf("vd-lavc-skiploopfilter" to "all", "vd-lavc-fast" to "yes", "framedrop" to "decoder+vo")
    } else {
        mapOf("vd-lavc-skiploopfilter" to "default", "vd-lavc-fast" to "no", "framedrop" to "vo")
    }
}
