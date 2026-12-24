package com.nuvio.tv.core.network

import java.security.cert.CertificateException
import javax.net.ssl.SSLHandshakeException
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.internal.connection.RealCall
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class OldAndroidCertificatesTest {
    /** The servers, as Android 7.0 sees them: "rsa" only works asking for RSA, "curve" only without asking. */
    private val asked = mutableListOf<String>()
    private val authorizations = mutableListOf<String?>()
    private val redirects = mutableMapOf<String, String>()

    private val servers = Interceptor { chain ->
        val request = chain.request()
        val host = request.url.host
        val rsaOnly = (chain.call() as RealCall).client.connectionSpecs.first().cipherSuites!!
            .none { "ECDSA" in it.toString() || it.toString().startsWith("TLS_AES") }
        asked += (if (rsaOnly) "rsa:" else "normal:") + host.substringBefore('.')
        authorizations += request.header("Authorization")
        when {
            host.startsWith("expired") -> throw SSLHandshakeException("bad").apply { initCause(CertificateException("expired")) }
            host.startsWith("none") -> throw SSLHandshakeException(if (rsaOnly) "second" else "first")
            host.startsWith("rsa") && !rsaOnly -> throw SSLHandshakeException("Handshake failed")
            host.startsWith("curve") && rsaOnly -> throw SSLHandshakeException("Handshake failed")
        }
        val to = redirects[host]
        Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
            .code(if (to == null) 200 else 302).message("OK")
            .apply { to?.let { header("Location", it) } }
            .body(host.toResponseBody()).build()
    }

    private val client = OkHttpClient.Builder().addInterceptor(RsaCertificateRetry()).addInterceptor(servers).build()

    private fun OkHttpClient.get(host: String): String {
        asked.clear()
        authorizations.clear()
        val request = Request.Builder().url("https://$host/manifest.json").header("Authorization", "key").build()
        return newCall(request).execute().use { it.body!!.string() }
    }

    @Test
    fun `a failed handshake is tried with the RSA certificate, and the server is remembered`() {
        assertEquals("rsa.one", client.get("rsa.one"))
        assertEquals("rsa:rsa", asked.last())
        assertEquals("rsa.one", client.get("rsa.one"))
        assertEquals(listOf("rsa:rsa"), asked)
    }

    @Test
    fun `a server that works is asked once, as always`() {
        assertEquals("curve.one", client.get("curve.one"))
        assertEquals(listOf("normal:curve"), asked)
    }

    @Test
    fun `a link that goes through servers of both kinds arrives`() {
        redirects["rsa.one"] = "https://curve.two/video"
        redirects["curve.two"] = "https://rsa.three/video"
        assertEquals("rsa.three", client.get("rsa.one"))
        assertEquals("rsa.three", client.get("rsa.one"))
        assertEquals(listOf("rsa:rsa", "normal:curve", "rsa:rsa"), asked)
        assertEquals("the key is only for the first server", listOf("key", null, null), authorizations)
    }

    @Test
    fun `who does not want to be taken elsewhere is not`() {
        redirects["rsa.one"] = "https://curve.two/video"
        val stays = client.newBuilder().followRedirects(false).build()
        assertEquals("rsa.one", stays.get("rsa.one"))
        assertEquals("rsa:rsa", asked.last())
    }

    @Test
    fun `a refused certificate stays refused`() {
        assertThrows(SSLHandshakeException::class.java) { client.get("expired.one") }
        assertEquals(listOf("normal:expired"), asked)
    }

    @Test
    fun `when that fails too the first failure is told and the server is not remembered`() {
        repeat(2) {
            assertEquals("first", assertThrows(SSLHandshakeException::class.java) { client.get("none.one") }.message)
            assertEquals("normal:none", asked.first())
        }
    }

    @Test
    fun `only Android 7_0 gets it`() {
        assertEquals(0, OkHttpClient.Builder().worksOnAndroid70(sdk = 23).build().interceptors.size)
        assertEquals(0, OkHttpClient.Builder().worksOnAndroid70(sdk = 25).build().interceptors.size)
        assertEquals(1, OkHttpClient.Builder().worksOnAndroid70(sdk = 24).build().interceptors.size)
    }
}
