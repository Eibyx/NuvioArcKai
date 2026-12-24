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
import okhttp3.Response
import okhttp3.TlsVersion

/**
 * Android 7.0, and only that one, knows a single elliptic curve (P-256). Many servers answer with a
 * certificate on another one (P-384), and there the connection fails: their add-ons "do not answer" and
 * no title can be played. Those servers usually keep an RSA certificate too, which it does understand, so
 * the request is made once more asking for that one. The certificate is checked as always.
 *
 * Add it last: the request reaches it with everything the other interceptors put on it.
 */
internal fun OkHttpClient.Builder.worksOnAndroid70(sdk: Int = Build.VERSION.SDK_INT): OkHttpClient.Builder {
    if (sdk != Build.VERSION_CODES.N) return this
    val original = build()
    return addInterceptor(RsaCertificateRetry {
        original.newBuilder()
            .apply { interceptors().clear() }
            .connectionSpecs(listOf(ONLY_RSA, ConnectionSpec.CLEARTEXT))
            .build()
    })
}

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

internal class RsaCertificateRetry(client: () -> OkHttpClient) : Interceptor {
    private val withRsa by lazy(client)

    /** The servers that needed it: they are asked for the RSA one from the start. */
    private val hosts = ConcurrentHashMap.newKeySet<String>()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val host = request.url.host
        if (host in hosts) return withRsa.newCall(request).execute()
        return try {
            chain.proceed(request)
        } catch (failure: SSLHandshakeException) {
            // A certificate that was refused stays refused.
            if (failure.cause is CertificateException || chain.call().isCanceled()) throw failure
            val answer = try {
                withRsa.newCall(request).execute()
            } catch (again: IOException) {
                failure.addSuppressed(again)
                throw failure
            }
            hosts += host
            answer
        }
    }
}
