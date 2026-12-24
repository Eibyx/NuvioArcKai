package com.nuvio.tv.ui.screens.player

import androidx.compose.ui.Alignment
import com.nuvio.tv.data.repository.SkipInterval
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeekJumpTest {
    @Test
    fun `taps the same way add up, and one the other way starts again`() {
        val twice = SeekJumps.join(SeekJumps.join(null, 10_000L), 10_000L)
        assertEquals(20_000L, twice.ms)
        assertEquals(-10_000L, SeekJumps.join(twice, -10_000L).ms)
    }

    @Test
    fun `the arrows do not add to the intro that was just skipped`() {
        assertEquals(SeekJump(10_000L), SeekJumps.join(SeekJump(90_000L, "intro"), 10_000L))
    }

    /** Where ExoPlayer lands with key frames at [before] and [after] the target (its own rule). */
    private fun land(from: Long, delta: Long, before: Long, after: Long): Long =
        SeekJumps.window(delta).resolveSeekPositionUs((from + delta) * 1_000L, before * 1_000L, after * 1_000L) / 1_000L

    @Test
    fun `a jump never ends next to where it started`() {
        // A key frame every 10 s, from any place.
        for (from in 0L..60_000L step 700L) for (delta in listOf(10_000L, 20_000L, 60_000L)) {
            val target = from + delta
            val landed = land(from, delta, target / 10_000L * 10_000L, (target / 10_000L + 1) * 10_000L)
            assertTrue("$from + $delta = $landed", landed - from >= delta / 2)
        }
    }

    @Test
    fun `backwards it goes back at least half of the way`() {
        for (from in 30_000L..60_000L step 700L) {
            val target = from - 10_000L
            val landed = land(from, -10_000L, target / 10_000L * 10_000L, (target / 10_000L + 1) * 10_000L)
            assertTrue("$from: $landed", from - landed >= 5_000L)
        }
    }

    @Test
    fun `after the intro it loses at most two seconds of the episode`() {
        fun after(before: Double, next: Double) =
            SeekJumps.afterSegment.resolveSeekPositionUs(90_000_000L, (before * 1e6).toLong(), (next * 1e6).toLong())
        assertEquals(90_400_000L, after(82.0, 90.4))
        assertEquals("the exact place, not 8 s later nor back in the intro", 90_000_000L, after(89.0, 98.0))
    }

    @Test
    fun `the bar paints what can be skipped and not the scene after the credits`() {
        val marks = SeekJumps.marks(
            listOf(
                SkipInterval(0.0, 90.0, "op", "aniskip"),
                SkipInterval(1_300.0, 1_390.0, "ed", "aniskip"),
                SkipInterval(1_400.0, 1_420.0, "post-credits", "introdb"),
                SkipInterval(2_000.0, 2_100.0, "outro", "introdb")
            ),
            durationMs = 1_440_000L
        )
        assertEquals(2, marks.size)
        assertEquals(0.0625f, marks[0].endInclusive, 0.0001f)
        assertTrue(SeekJumps.marks(listOf(SkipInterval(0.0, 90.0, "op", "aniskip")), 0L).isEmpty())
    }

    @Test
    fun `the amount is written short`() {
        assertEquals("+30 s", jumpAmount(30_000L))
        assertEquals("\u221210 s", jumpAmount(-10_000L))
        assertEquals("+1:30", jumpAmount(90_000L))
    }

    @Test
    fun `the skip button of the credits leaves the corner to the next episode`() {
        assertEquals(Alignment.BottomEnd, skipButtonSide("op"))
        assertEquals(Alignment.BottomEnd, skipButtonSide("recap"))
        assertEquals(Alignment.BottomStart, skipButtonSide("ed"))
        assertEquals(Alignment.BottomStart, skipButtonSide("movie-credits"))
    }
}
