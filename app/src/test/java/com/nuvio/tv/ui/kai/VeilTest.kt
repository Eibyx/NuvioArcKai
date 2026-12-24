package com.nuvio.tv.ui.kai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VeilTest {
    private val width = 64
    private val height = 36
    private fun plain(argb: Long) = IntArray(width * height) { argb.toInt() }
    private fun grey(shine: Float) = (shine * 255f).toInt().let { plain(0xFF000000 or (it * 0x010101).toLong()) }
    private fun over(picture: IntArray, light: Boolean) = overPicture(picture, width, height, light)

    @Test
    fun aDarkPictureKeepsAlmostNoVeil() {
        val over = over(plain(0xFF202020), light = false)

        assertTrue(over.lightLetters)
        assertEquals(0.12f, over.veil, 0.001f)
    }

    @Test
    fun aBrightPictureIsCoveredMore() {
        val dark = over(plain(0xFF606060), light = false)
        val bright = over(plain(0xFFD0D0D0), light = false)

        assertTrue(bright.veil > dark.veil + 0.15f)
    }

    @Test
    fun onTheDarkThemeTheLettersAreAlwaysLight() {
        for (step in 0..20) assertTrue(over(grey(step / 20f), light = false).lightLetters)
    }

    @Test
    fun onTheLightThemeTheLettersFollowThePicture() {
        assertFalse(over(plain(0xFFF0F0F0), light = true).lightLetters)
        assertFalse(over(plain(0xFF808080), light = true).lightLetters)
        assertTrue(over(plain(0xFF101010), light = true).lightLetters)
    }

    @Test
    fun theLettersCanBeReadOnAnyPictureAndThePictureIsNeverHidden() {
        for (light in listOf(false, true)) for (step in 0..20) {
            val shine = step / 20f
            val over = over(grey(shine), light)
            val veil = if (over.lightLetters) 0.08f else 0.95f
            val behind = luminance(shine * (1f - over.veil) + veil * over.veil)
            val letters = luminance(if (over.lightLetters) 0.98f else 0.15f)
            // The shadow of the letters adds to this.
            val contrast = (maxOf(behind, letters) + 0.05f) / (minOf(behind, letters) + 0.05f)

            assertTrue("grey $shine, light theme $light: $contrast", contrast >= 3.5f)
            assertTrue("grey $shine, light theme $light: ${over.veil}", over.veil <= 0.60f)
        }
    }

    @Test
    fun aBrightPictureWithADarkBottomKeepsTheNamesThereReadable() {
        fun picture(bottom: Int) = IntArray(width * height) { i -> if (i / width >= height * 0.8f) bottom else 0xFFC8C8C8.toInt() }
        val dim = over(picture(0xFF585858.toInt()), light = true)
        val black = over(picture(0xFF101010.toInt()), light = true)

        assertFalse(dim.lightLetters)
        assertTrue("the veil counts the bottom", dim.veil > over(plain(0xFFC8C8C8), light = true).veil + 0.15f)
        assertTrue("too dark for dark letters", black.lightLetters)
    }

    @Test
    fun aPictureFullOfSmallShapesIsCoveredMoreThanACalmOne() {
        val crowd = IntArray(width * height) { i -> if ((i % width + i / width) % 2 == 0) 0xFF484848.toInt() else 0xFF686868.toInt() }

        assertTrue(over(crowd, light = false).veil > over(plain(0xFF585858), light = false).veil + 0.05f)
    }

    @Test
    fun withTheLightThemeTheDarkPictureIsTheOneThatNeedsAStrongerPage() {
        assertEquals(1f, veilNeed(plain(0xFF101010), width, height, light = true), 0f)
        assertEquals(0f, veilNeed(plain(0xFFF0F0F0), width, height, light = true), 0f)
    }

    private fun luminance(shine: Float): Float =
        if (shine <= 0.04045f) shine / 12.92f else Math.pow(((shine + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
}
