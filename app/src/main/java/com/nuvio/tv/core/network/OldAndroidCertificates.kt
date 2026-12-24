package com.nuvio.tv.core.network

import android.os.Build
import java.io.IOException
import java.security.cert.CertificateException
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.SSLHandshakeException
import okhttp3.CipherSuite
import okhttp3.ConnectionSpec
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.TlsVersion
import okhttp3.internal.connection.RealCall

/**
 * Android 7.0, and only that one, knows a single elliptic curve (P-256). Many servers answer with a
 * certificate on another one (P-384), and there the connection fails: their add-ons "do not answer" and
 * no title can be played. Those servers usually keep an RSA certificate too, which it does understand, so
 * the request is made once more asking for that one. The certificate is checked as always.
 *
 * Add it last: the request reaches it with everything the other interceptors put on it.
 */
internal fun OkHttpClient.Builder.worksOnAndroid70(sdk: Int = Build.VERSION.SDK_INT): OkHttpClient.Builder =
    if (sdk == Build.VERSION_CODES.N) addInterceptor(RsaCertificateRetry()) else this

private val ONLY_RSA = ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
    .tlsVersions(TlsVersion.TLS_1_2)
    .cipherSuites(
        CipherSuite.TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256,
        CipherSuite.TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384,
        CipherSuite.TLS_ECDHE_RSA_WITH_CHACHA20_POLY1305_SHA256,
        CipherSuite.TLS_ECDHE_RSA_WITH_AES_128_CBC_SHA,
        CipherSuite.TLS_RSA_WITH_AES_128_GCM_SHA256
    )
    .build()

/**
 * A link to a video often goes through two or three servers, and each has its own certificates: one may
 * only work with RSA and the next only without it. So once a request fails it is taken step by step,
 * deciding for each server.
 */
internal class RsaCertificateRetry : Interceptor {
    private val rsaHosts = ConcurrentHashMap.newKeySet<String>()

    /** Where the requests that had to be taken step by step begin: the next ones go that way from the start. */
    private val stepByStepHosts = ConcurrentHashMap.newKeySet<String>()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val host = request.url.host
        val client = (chain.call() as? RealCall)?.client ?: return chain.proceed(request)
        if (host in stepByStepHosts) return stepByStep(chain, client)
        return try {
            chain.proceed(request)
        } catch (failure: SSLHandshakeException) {
            if (failure.isRefusedCertificate() || chain.call().isCanceled()) throw failure
            val answer = try {
                stepByStep(chain, client)
            } catch (again: IOException) {
                failure.addSuppressed(again)
                throw failure
            }
            stepByStepHosts += host
            answer
        }
    }

    private fun stepByStep(chain: Interceptor.Chain, client: OkHttpClient): Response {
        val later = client.interceptors.dropWhile { it !== this }.drop(1)
        val normal = client.newBuilder()
            .apply { interceptors().apply { clear(); addAll(later) } }
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
        val withRsa = normal.newBuilder().connectionSpecs(listOf(ONLY_RSA, ConnectionSpec.CLEARTEXT)).build()

        var request = chain.request()
        repeat(MAX_REDIRECTS) {
            val response = ask(request, normal, withRsa)
            val next = response.nextStep(request, client) ?: return response
            response.close()
            if (chain.call().isCanceled()) throw IOException("Canceled")
            request = next
        }
        return ask(request, normal, withRsa)
    }

    private fun ask(request: Request, normal: OkHttpClient, withRsa: OkHttpClient): Response {
        val host = request.url.host
        if (host in rsaHosts) return withRsa.newCall(request).execute()
        return try {
            normal.newCall(request).execute()
        } catch (failure: SSLHandshakeException) {
            if (failure.isRefusedCertificate()) throw failure
            withRsa.newCall(request).execute().also { rsaHosts += host }
        }
    }

    /** Only what is read is followed: nothing that sends a body goes to another address by itself. */
    private fun Response.nextStep(from: Request, client: OkHttpClient): Request? {
        if (!client.followRedirects || !isRedirect || (from.method != "GET" && from.method != "HEAD")) return null
        val address = header("Location")?.let(from.url::resolve) ?: return null
        if (address.scheme != from.url.scheme && !client.followSslRedirects) return null
        val sameServer = address.host == from.url.host && address.port == from.url.port && address.scheme == from.url.scheme
        return from.newBuilder().url(address).apply { if (!sameServer) removeHeader("Authorization") }.build()
    }

    /** A certificate that was read and refused stays refused. */
    private fun SSLHandshakeException.isRefusedCertificate() = cause is CertificateException

    private companion object {
        const val MAX_REDIRECTS = 10
    }
}
