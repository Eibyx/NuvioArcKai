package com.nuvio.tv.ui.screens.player

import org.junit.Assert.assertEquals
import org.junit.Test

class MpvPictureShapeTest {

    private val tv = 16f / 9f
    private val cinema = 2.35f
    private val old = 4f / 3f

    private fun shape(mode: AspectMode, video: Float?) = mpvPictureShape(mode, tv, video)

    private fun options(keep: String = "yes", panscan: String = "0.0", zoom: String = "0.0000") =
        mapOf("keepaspect" to keep, "panscan" to panscan, "video-zoom" to zoom)

    @Test
    fun `original shows the whole picture`() {
        assertEquals(options(), shape(AspectMode.ORIGINAL, cinema))
        assertEquals(options(), shape(AspectMode.ORIGINAL, null))
    }

    @Test
    fun `without borders fills the screen even before the video is known`() {
        assertEquals(options(panscan = "1.0"), shape(AspectMode.FULL_SCREEN, null))
        assertEquals(options(panscan = "1.0"), shape(AspectMode.FULL_SCREEN, old))
    }

    @Test
    fun `stretched forgets the shape of the video`() {
        assertEquals(options(keep = "no"), shape(AspectMode.STRETCH, cinema))
    }

    @Test
    fun `the zooms enlarge the same as in ExoPlayer`() {
        assertEquals(options(zoom = "0.2016"), shape(AspectMode.SLIGHT_ZOOM, cinema))
        assertEquals(options(zoom = "0.4114"), shape(AspectMode.CINEMA_ZOOM, null))
    }

    @Test
    fun `fit to the height only cuts wider videos and fit to the width only taller ones`() {
        assertEquals(options(panscan = "1.0"), shape(AspectMode.VERTICAL_STRETCH, cinema))
        assertEquals(options(), shape(AspectMode.VERTICAL_STRETCH, old))
        assertEquals(options(panscan = "1.0"), shape(AspectMode.HORIZONTAL_STRETCH, old))
        assertEquals(options(), shape(AspectMode.HORIZONTAL_STRETCH, cinema))
        assertEquals(options(), shape(AspectMode.VERTICAL_STRETCH, null))
    }
}
