package com.nuvio.tv.ui.kai

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VeilTest {
    private val width = 64
    private val height = 36
    private fun plain(argb: Long) = IntArray(width * height) { argb.toInt() }
    private fun IntArray.alphaAt(x: Float, y: Float) =
        (this[(y * height).toInt() * width + (x * width).toInt()] ushr 24) / 255f

    @Test
    fun aDarkPictureKeepsTheUsualVeil() {
        val need = veilNeed(plain(0xFF202020), width, height, light = false)

        assertEquals(0f, need, 0f)
        assertArrayEquals(
            veilPixels(width, height, Color.Black, light = false),
            veilPixels(width, height, Color.Black, light = false, need = need)
        )
    }

    @Test
    fun aBrightPictureIsCoveredMoreUnderTheText() {
        val need = veilNeed(plain(0xFFD0D0D0), width, height, light = false)
        val usual = veilPixels(width, height, Color.Black, light = false)
        val stronger = veilPixels(width, height, Color.Black, light = false, need = need)

        assertEquals(1f, need, 0f)
        assertTrue(stronger.alphaAt(0.35f, 0.45f) > usual.alphaAt(0.35f, 0.45f) + 0.15f)
    }

    @Test
    fun theSubjectOfThePictureStaysClean() {
        val stronger = veilPixels(width, height, Color.Black, light = false, need = 1f)

        assertEquals(0f, stronger.alphaAt(0.75f, 0.2f), 0f)
    }

    @Test
    fun withTheLightThemeTheDarkPictureIsTheOneThatNeedsIt() {
        assertEquals(1f, veilNeed(plain(0xFF101010), width, height, light = true), 0f)
        assertEquals(0f, veilNeed(plain(0xFFF0F0F0), width, height, light = true), 0f)
    }
}
