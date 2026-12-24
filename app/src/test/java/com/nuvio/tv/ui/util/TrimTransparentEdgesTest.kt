package com.nuvio.tv.ui.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrimTransparentEdgesTest {
    private val white = 0xFFFFFFFF.toInt()

    private fun picture(width: Int, height: Int, ink: (x: Int, y: Int) -> Int) =
        inkBounds(width, height) { y -> IntArray(width) { x -> ink(x, y) } }

    @Test
    fun `the empty margin around a logo is left out`() {
        val ink = picture(800, 310) { x, y -> if (x in 100..699 && y in 1..308) white else 0 }
        assertEquals(InkBounds(100, 1, 600, 308), ink)
    }

    @Test
    fun `a logo that fills its picture stays whole`() {
        assertEquals(InkBounds(0, 0, 20, 8), picture(20, 8) { _, _ -> white })
    }

    @Test
    fun `the end of a shadow does not count and the letters of every line do`() {
        val ink = picture(30, 10) { x, y ->
            when {
                y == 3 && x in 8..12 -> white
                y == 6 && x in 5..20 -> white
                else -> 0x20FFFFFF
            }
        }
        assertEquals(InkBounds(5, 3, 16, 4), ink)
    }

    @Test
    fun `an empty picture has nothing to keep`() {
        assertNull(picture(12, 6) { _, _ -> 0 })
    }
}
