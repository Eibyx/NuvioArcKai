package com.nuvio.tv.core.network

import java.security.cert.CertificateException
import javax.net.ssl.SSLHandshakeException
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class OldAndroidCertificatesTest {
    private var normal = 0
    private var rsa = 0

    private fun answer(chain: Interceptor.Chain) = Response.Builder().request(chain.request())
        .protocol(Protocol.HTTP_1_1).code(200).message("OK").body("rsa".toResponseBody()).build()

    private fun client(failure: () -> Exception, rsaAnswers: Boolean = true) = OkHttpClient.Builder()
        .addInterceptor(RsaCertificateRetry {
            OkHttpClient.Builder().addInterceptor {
                rsa++
                if (rsaAnswers) answer(it) else throw SSLHandshakeException("no rsa either")
            }.build()
        })
        .addInterceptor { normal++; throw failure() }
        .build()

    private fun OkHttpClient.get(host: String) =
        newCall(Request.Builder().url("https://$host/manifest.json").build()).execute().use { it.body!!.string() }

    @Test
    fun `a failed handshake is tried with the RSA certificate, and the server is remembered`() {
        val client = client({ SSLHandshakeException("Handshake failed") })
        assertEquals("rsa", client.get("one.example"))
        assertEquals("rsa", client.get("one.example"))
        assertEquals(1, normal)
        assertEquals(2, rsa)
        assertEquals("rsa", client.get("two.example"))
        assertEquals(2, normal)
    }

    @Test
    fun `a refused certificate stays refused`() {
        val client = client({ SSLHandshakeException("bad").apply { initCause(CertificateException("expired")) } })
        assertThrows(SSLHandshakeException::class.java) { client.get("one.example") }
        assertEquals(0, rsa)
    }

    @Test
    fun `when that fails too the first failure is told and the server is not remembered`() {
        val client = client({ SSLHandshakeException("first") }, rsaAnswers = false)
        repeat(2) {
            assertEquals("first", assertThrows(SSLHandshakeException::class.java) { client.get("one.example") }.message)
        }
        assertEquals(2, normal)
    }

    @Test
    fun `only Android 7_0 gets it`() {
        assertEquals(0, OkHttpClient.Builder().worksOnAndroid70(sdk = 23).build().interceptors.size)
        assertEquals(0, OkHttpClient.Builder().worksOnAndroid70(sdk = 25).build().interceptors.size)
        assertEquals(1, OkHttpClient.Builder().worksOnAndroid70(sdk = 24).build().interceptors.size)
    }
}
