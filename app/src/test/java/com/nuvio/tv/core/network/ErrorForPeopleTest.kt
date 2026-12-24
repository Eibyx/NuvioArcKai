package com.nuvio.tv.core.network

import com.nuvio.tv.LocaleCache
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ErrorForPeopleTest {
    private val before = LocaleCache.localeTag

    @Before
    fun spanish() {
        LocaleCache.localeTag = "es"
    }

    @After
    fun back() {
        LocaleCache.localeTag = before
    }

    @Test
    fun `the words of the server are not shown as they come`() {
        assertEquals("El servidor rechazó el pedido (405).", NetworkResult.Error("Method Not Allowed", 405).forPeople())
        assertTrue(errorForPeople("", 503).startsWith("El servidor está fallando (503)"))
        assertTrue(errorForPeople("Unable to resolve host \"x.y\": No address associated with hostname", null).startsWith("No se encuentra"))
        assertEquals("El servidor tardó demasiado en responder.", errorForPeople("timeout", null))
    }

    @Test
    fun `an empty answer says something`() {
        assertEquals("El servidor no respondió bien.", errorForPeople("", null))
    }

    @Test
    fun `what the app already explains stays as it is`() {
        val own = "Ningún complemento tiene este título."
        assertEquals(own, errorForPeople(own, NetworkResult.META_NOT_FOUND_CODE))
    }

    @Test
    fun `the player says it without the names of the exceptions`() {
        val raw = "java.io.IOException: java.util.concurrent.ExecutionException: javax.net.ssl.SSLHandshakeException: Handshake failed"
        assertTrue(errorForPeople(raw, null).startsWith("La conexión segura falló."))
    }
}
