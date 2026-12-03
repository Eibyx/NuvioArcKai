package com.nuvio.tv.core.image

import com.nuvio.tv.ui.screens.detail.episodeOverlayBackdropDecodeSize
import com.nuvio.tv.ui.screens.detail.episodeOverlayBackdropDiskCacheKey
import com.nuvio.tv.ui.v2.appearance.pageArtworkDecodeSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class KaiBackdropQualityTest {
    private val original = "https://image.tmdb.org/t/p/original/abc.jpg"

    @Test fun `page artwork decodes at full window pixels`() {
        assertEquals(1920 to 1080, pageArtworkDecodeSize(1920, 1080))
        assertEquals(1280 to 720, pageArtworkDecodeSize(1280, 720))
        assertEquals(1920 to 1080, pageArtworkDecodeSize(0, 0))
    }

    @Test fun `blurred overlay copy never takes the original disk key`() {
        val (width, _) = episodeOverlayBackdropDecodeSize(1920, 1080, blur = true)
        val key = episodeOverlayBackdropDiskCacheKey(original, width)
        assertNotEquals(original, key)
        assertEquals(sizedHomeArtworkUrl(original, width), key)
    }

    @Test fun `full screen overlay keeps the original disk key`() {
        val (width, _) = episodeOverlayBackdropDecodeSize(1920, 1080, blur = false)
        assertEquals(original, episodeOverlayBackdropDiskCacheKey(original, width))
    }
}
