package com.nuvio.tv.core.util

import org.junit.Assert.assertEquals
import org.junit.Test

class OpenLinkTest {
    @Test
    fun `what has to be typed on the phone is short`() {
        assertEquals("nuvio.tv/terms", readableLink("https://nuvio.tv/terms"))
        assertEquals("simkl.com", readableLink("https://www.simkl.com/?from=tv#top"))
    }
}
