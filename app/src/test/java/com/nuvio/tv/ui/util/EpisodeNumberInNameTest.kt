package com.nuvio.tv.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class EpisodeNumberInNameTest {
    @Test
    fun theNumberAtTheStartIsDropped() {
        assertEquals("¡Yo soy Luffy!", "1. ¡Yo soy Luffy!".withoutEpisodeNumber())
        assertEquals("El monstruo marino", "19. El monstruo marino".withoutEpisodeNumber())
        assertEquals("El mayor criminal", "1031 - El mayor criminal".withoutEpisodeNumber())
    }

    @Test
    fun aNameThatIsOrHasANumberStaysAsItIs() {
        listOf("19", "19.", "3.5 horas", "24 horas", "2001: Una odisea", "Episode 12", "1. 2. 3.", "100% real")
            .forEach { assertEquals(it, it.withoutEpisodeNumber()) }
    }
}
