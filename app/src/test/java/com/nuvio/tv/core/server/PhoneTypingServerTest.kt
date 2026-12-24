package com.nuvio.tv.core.server

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhoneTypingServerTest {
    @Test
    fun keepsTheWordsOnOneLine() {
        assertEquals("Mushoku Tensei temporada 3", PhoneTypingServer.cleanText("  Mushoku   Tensei\n temporada 3 "))
        assertEquals("niño ¿qué?", PhoneTypingServer.cleanText("niño ¿qué?"))
    }

    @Test
    fun nothingWrittenIsNothing() {
        assertNull(PhoneTypingServer.cleanText(""))
        assertNull(PhoneTypingServer.cleanText(" \n\t "))
        assertNull(PhoneTypingServer.cleanText("\u0000\u0007"))
    }

    @Test
    fun aVeryLongTextIsCut() {
        assertEquals(true, PhoneTypingServer.cleanText("a".repeat(5_000))!!.length < 1_000)
    }
}
