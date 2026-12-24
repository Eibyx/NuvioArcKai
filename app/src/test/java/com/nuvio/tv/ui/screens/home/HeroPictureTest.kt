package com.nuvio.tv.ui.screens.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeroPictureTest {
    private fun state(
        picture: String?,
        known: Boolean = true,
        enriching: Boolean = false,
        frozen: Boolean = false
    ) = ModernHeroSceneState(
        heroBackdrop = picture,
        preview = if (known) preview else null,
        enrichmentActive = enriching,
        shouldPlayTrailer = false,
        trailerFirstFrameRendered = false,
        trailerUrl = null,
        trailerAudioUrl = null,
        trailerPlaybackKey = null,
        trailerMuted = true,
        fullScreenBackdrop = true,
        frozen = frozen
    )

    private val preview = io.mockk.mockk<HeroPreview>()

    @Test
    fun `while the focus runs the old address is not handed back`() {
        assertEquals("focused", state("previous", frozen = true).pictureToShow(held = "focused"))
    }

    @Test
    fun `a title on its way keeps what is on screen`() {
        assertEquals("shown", state("addon", enriching = true).pictureToShow(held = "shown"))
        assertEquals("shown", state(null, known = false).pictureToShow(held = "shown"))
        assertNull(state(null, known = false).pictureToShow(held = null))
    }

    @Test
    fun `a settled title shows its own picture, or none`() {
        assertEquals("own", state("own").pictureToShow(held = "previous"))
        assertEquals("", state(null).pictureToShow(held = "previous"))
    }
}
