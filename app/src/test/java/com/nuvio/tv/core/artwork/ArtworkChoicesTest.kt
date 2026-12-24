package com.nuvio.tv.core.artwork

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkChoicesTest {
    @After
    fun forget() {
        ArtworkChoices.reset(listOf("tt0903747", "tmdb:1396", "kitsu:1"))
    }

    @Test
    fun `a choice is found by either id of the title`() {
        ArtworkChoices.choose(listOf("tmdb:1396", "tt0903747", null, ""), ArtworkKind.LOGO, "https://x/logo.png")

        assertEquals("https://x/logo.png", ArtworkChoices.of("tmdb:1396")?.logo)
        assertEquals("https://x/logo.png", ArtworkChoices.of("otro", imdbId = "tt0903747")?.logo)
        assertNull(ArtworkChoices.of("kitsu:1"))
    }

    @Test
    fun `an episode uses the choice of its series`() {
        ArtworkChoices.choose(listOf("tt0903747"), ArtworkKind.BACKDROP, "https://x/fondo.jpg")

        assertEquals("https://x/fondo.jpg", ArtworkChoices.of("tt0903747:1:2")?.backdrop)
    }

    @Test
    fun `each kind is chosen and undone by itself`() {
        val ids = listOf("tt0903747")
        ArtworkChoices.choose(ids, ArtworkKind.LOGO, "https://x/logo.png")
        ArtworkChoices.choose(ids, ArtworkKind.POSTER, "https://x/poster.jpg")
        ArtworkChoices.choose(ids, ArtworkKind.LOGO, null)

        assertEquals(ArtworkChoice(poster = "https://x/poster.jpg"), ArtworkChoices.of("tt0903747"))

        ArtworkChoices.choose(ids, ArtworkKind.POSTER, null)
        assertNull(ArtworkChoices.of("tt0903747"))
    }

    @Test
    fun `what cannot be read is the same as no choices`() {
        assertTrue(ArtworkChoices.decode(null).isEmpty())
        assertTrue(ArtworkChoices.decode("esto no es json").isEmpty())
        assertEquals(
            "https://x/logo.png",
            ArtworkChoices.decode("""{"tt1":{"logo":"https://x/logo.png","otro":1}}""")["tt1"]?.logo
        )
    }
}
