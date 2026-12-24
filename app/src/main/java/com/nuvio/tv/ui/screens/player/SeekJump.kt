package com.nuvio.tv.ui.screens.player

import androidx.compose.runtime.Immutable
import androidx.media3.exoplayer.SeekParameters
import com.nuvio.tv.data.repository.SkipInterval
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The jump shown on screen: "+30 s" for the arrows, or the part of the episode that was skipped. */
@Immutable
data class SeekJump(val ms: Long, val segment: String? = null)

/** How the jumps of the arrows and of the skip button reach the player. */
internal object SeekJumps {
    /**
     * Taps closer than this are one jump. Without it, three taps opened the video three times in
     * three places, and only the last one was wanted.
     */
    const val JOIN_TAPS_MS = 320L
    const val SHOWN_MS = 1_500L

    /** Past the end of the intro, how much of the episode may be lost to land on a key frame. */
    private const val SKIP_LOSS_US = 2_000_000L

    /** What the screen says after one more tap. A tap the other way starts to count again. */
    fun join(shown: SeekJump?, deltaMs: Long): SeekJump {
        val before = shown?.takeIf { it.segment == null }?.ms ?: 0L
        val sameWay = before == 0L || (before > 0) == (deltaMs > 0)
        return SeekJump(if (sameWay) before + deltaMs else deltaMs)
    }

    /**
     * A key frame is quick to show, but the nearest one can be next to where the video already was.
     * So it only counts from half of the way on; when there is none, the player goes to the exact place.
     */
    fun window(deltaMs: Long): SeekParameters {
        val whole = abs(deltaMs) * 1_000L
        val half = whole / 2
        return if (deltaMs >= 0) SeekParameters(half, whole) else SeekParameters(whole, half)
    }

    /** Never back into the intro, and never far into the episode. */
    val afterSegment = SeekParameters(0L, SKIP_LOSS_US)

    /** The parts to paint on the bar, from 0 to 1. The scene after the credits is not to be skipped. */
    fun marks(intervals: List<SkipInterval>, durationMs: Long): List<ClosedFloatingPointRange<Float>> {
        if (durationMs <= 0L) return emptyList()
        return intervals.filter { it.type != "post-credits" }.mapNotNull {
            val from = (it.startTime * 1000.0 / durationMs).coerceIn(0.0, 1.0).toFloat()
            val to = (it.endTime * 1000.0 / durationMs).coerceIn(0.0, 1.0).toFloat()
            if (to > from) from..to else null
        }
    }
}

/** Keeps the text of the jump on screen for a moment after the last tap. */
internal fun PlayerRuntimeController.showSeekJump(jump: SeekJump) {
    seekJumpJob?.cancel()
    _uiState.update { it.copy(seekJump = jump) }
    seekJumpJob = scope.launch {
        delay(SeekJumps.SHOWN_MS)
        _uiState.update { it.copy(seekJump = null) }
    }
}
