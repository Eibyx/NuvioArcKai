package com.nuvio.tv.core.tmdb

import com.nuvio.tv.BuildConfig
import com.nuvio.tv.data.local.TmdbKeyStore
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/** A key that is only being tried, instead of the one in use. It does not leave the app under this name. */
internal const val TRIED_KEY = "Nuvio-Tried-Key"
private const val KEY = "api_key"

/** The rest of the app writes the key it was built with, often none; the one of the user goes first. */
private fun Request.tmdbKey(inUse: () -> String): String =
    header(TRIED_KEY) ?: inUse().ifBlank { BuildConfig.TMDB_API_KEY }

/** Without a key TMDB only answers that there is none, so it is not even asked: the page opens sooner. */
internal class TmdbGate(private val inUse: () -> String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.tmdbKey(inUse).isNotBlank()) return chain.proceed(request)
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(401)
            .message("No TMDB key")
            .body("".toResponseBody(null))
            .build()
    }
}

/**
 * Puts the key on what goes out to TMDB. It works under the cache and gives the answer back as if
 * the request never had it, so the key is not written in the cache nor seen by what is above.
 */
internal class TmdbSigner(private val inUse: () -> String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val key = request.tmdbKey(inUse)
        val url = request.url.newBuilder().removeAllQueryParameters(KEY)
        val signed = request.newBuilder().removeHeader(TRIED_KEY)
        if (TmdbKeyStore.isLong(key)) {
            signed.url(url.build()).header("Authorization", "Bearer $key")
        } else {
            signed.url(url.addQueryParameter(KEY, key).build())
        }
        return chain.proceed(signed.build()).newBuilder().request(request).build()
    }
}
