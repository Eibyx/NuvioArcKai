package com.nuvio.tv.core.player

import android.os.Process
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.decoder.ffmpeg.FfmpegLibrary
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import com.nuvio.tv.libass.Ass
import java.util.concurrent.atomic.AtomicBoolean

/**
 * What the first video of each start would wait for, done while the user picks a source: the
 * native libraries of the player and the list of decoders of the TV, which Android gives slowly.
 */
object PlayerWarmUp {
    private val done = AtomicBoolean()

    @OptIn(UnstableApi::class)
    fun prepare() {
        if (!done.compareAndSet(false, true)) return
        Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            step("subtitles") { Ass().release() }
            step("audio") { FfmpegLibrary.isAvailable() }
            listOf(
                MimeTypes.VIDEO_H264, MimeTypes.VIDEO_H265,
                MimeTypes.AUDIO_AAC, MimeTypes.AUDIO_E_AC3, MimeTypes.AUDIO_AC3, MimeTypes.AUDIO_OPUS
            ).forEach { type -> step(type) { MediaCodecUtil.warmDecoderInfoCache(type, false, false) } }
        }, "player-warm-up").start()
    }

    /** Nothing here is needed for playing: whatever fails is met again, and handled, by the player. */
    private fun step(name: String, work: () -> Unit) {
        runCatching(work).onFailure { Log.w("PlayerWarmUp", "$name: ${it::class.java.simpleName}") }
    }
}
