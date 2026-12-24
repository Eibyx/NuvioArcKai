package com.nuvio.tv.core.tmdb

import com.nuvio.tv.data.local.TmdbKeyStore
import java.nio.file.Files
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TmdbKeyTest {
    private val short = "0123456789abcdef0123456789abcdef"
    private val long = "eyJhbGciOiJ.eyJhdWQiOiIw_x-1.Zm9v-bar_9"
    private val server = MockWebServer()
    private val folder = Files.createTempDirectory("tmdb").toFile()
    private var key = ""
    private val client = OkHttpClient.Builder()
        .cache(Cache(folder, 1_000_000))
        .addInterceptor(TmdbGate { key })
        .addNetworkInterceptor(TmdbSigner { key })
        .build()

    @Before
    fun start() {
        server.start()
    }

    @After
    fun stop() {
        server.shutdown()
        client.cache?.close()
        folder.deleteRecursively()
    }

    private fun ask(tried: String? = null) = client.newCall(
        Request.Builder().url(server.url("/3/person/7?api_key=&language=es-MX")).apply { tried?.let { header(TRIED_KEY, it) } }.build()
    ).execute()

    private fun answer(body: String = "ok") =
        server.enqueue(MockResponse().setBody(body).setHeader("Cache-Control", "max-age=600"))

    @Test
    fun findsBothKindsOfKeyInWhatWasPasted() {
        assertEquals(short, TmdbKeyStore.find("  Clave de la API: ${short.uppercase()}\n"))
        assertEquals(long, TmdbKeyStore.find("Token $long"))
        assertNull(TmdbKeyStore.find("hola"))
        assertNull(TmdbKeyStore.find(short + "00"))
        assertNull(TmdbKeyStore.find("https://www.themoviedb.org/settings/api"))
        assertTrue(TmdbKeyStore.isLong(long))
        assertFalse(TmdbKeyStore.isLong(short))
    }

    @Test
    fun theShortKeyGoesInTheAddress() {
        key = short
        answer()
        ask().use { response ->
            assertEquals(200, response.code)
            assertFalse(response.request.url.toString().contains(short))
        }
        assertEquals(listOf(short), server.takeRequest().requestUrl!!.queryParameterValues("api_key"))
    }

    @Test
    fun theLongKeyGoesInTheHeaderOnly() {
        key = long
        answer()
        ask().close()
        val sent = server.takeRequest()
        assertNull(sent.requestUrl!!.queryParameter("api_key"))
        assertEquals("es-MX", sent.requestUrl!!.queryParameter("language"))
        assertEquals("Bearer $long", sent.getHeader("Authorization"))
    }

    @Test
    fun aKeyBeingTriedGoesFirstAndItsNameStaysHere() {
        key = short
        answer()
        ask(tried = "f".repeat(32)).close()
        val sent = server.takeRequest()
        assertEquals("f".repeat(32), sent.requestUrl!!.queryParameter("api_key"))
        assertNull(sent.getHeader(TRIED_KEY))
    }

    @Test
    fun theCacheServesTheSamePageAndNeverHoldsTheKey() {
        key = short
        answer("pagina")
        assertEquals("pagina", ask().use { it.body!!.string() })
        assertEquals("pagina", ask().use { it.body!!.string() })
        assertEquals(1, server.requestCount)
        client.cache?.flush()
        val written = folder.walk().filter { it.isFile }.joinToString { it.readBytes().toString(Charsets.ISO_8859_1) }
        assertTrue(written.contains("person/7"))
        assertFalse(written.contains(short))
    }
}
