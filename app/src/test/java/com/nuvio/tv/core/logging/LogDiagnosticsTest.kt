package com.nuvio.tv.core.logging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LogDiagnosticsTest {
    @Test
    fun `the codes of a sign-in are never written`() {
        assertEquals("(6 chars)", "ABC123".rawForLog())
        assertEquals("(null)", (null as String?).rawForLog())
        assertEquals("(empty)", "".rawForLog())
    }

    @Test
    fun `an address is written without its keys`() {
        val written = "https://addon.example/eyJkZWJyaWQiOiJhYmMifQ/stream/movie/tt1.json?token=abc".urlForLog()
        assertEquals("https://addon.example/REDACTED/stream/movie/tt1.json?token=REDACTED", written)
        assertFalse(written.contains("abc"))
    }
}
