package com.nuvio.tv.core.server

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PasteLinkServerTest {
    @Test
    fun keepsHttpLinksAndDropsSurroundingText() {
        assertEquals("https://example.com/dl/a.mkv?token=x", PasteLinkServer.cleanLink("  https://example.com/dl/a.mkv?token=x \n"))
        assertEquals("http://192.168.1.5:8080/v.mp4", PasteLinkServer.cleanLink("Mira esto http://192.168.1.5:8080/v.mp4"))
    }

    @Test
    fun refusesOtherSchemesAndJunk() {
        assertNull(PasteLinkServer.cleanLink("javascript:alert(1)"))
        assertNull(PasteLinkServer.cleanLink("file:///sdcard/a.mkv"))
        assertNull(PasteLinkServer.cleanLink("hola"))
        assertNull(PasteLinkServer.cleanLink("https://"))
    }
}
