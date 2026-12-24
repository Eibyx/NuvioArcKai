package com.nuvio.tv.core.image

import coil3.intercept.Interceptor
import coil3.network.HttpException
import coil3.request.ErrorResult
import coil3.request.ImageResult
import kotlinx.coroutines.delay
import java.io.IOException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException

/**
 * Asks again for a picture that did not arrive in time. A busy TV, a weak Wi-Fi or a server that is still
 * drawing the poster are over in a few seconds, but the card used to stay empty until the page was opened again.
 * A card that leaves the screen cancels its request, and with it the wait.
 */
class ImageRetryInterceptor(
    private val waitsMs: LongArray = longArrayOf(2_000L, 8_000L)
) : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        var result = chain.proceed()
        for (wait in waitsMs) {
            if ((result as? ErrorResult)?.throwable?.isWorthAnotherTry() != true) break
            delay(wait)
            result = chain.proceed()
        }
        return result
    }
}

/** Something that passes: not a picture that does not exist, an address that is wrong or a file that is broken. */
internal fun Throwable.isWorthAnotherTry(): Boolean = when (this) {
    is HttpException -> response.code == 408 || response.code == 429 || response.code in 500..599
    is UnknownHostException, is SSLHandshakeException, is SSLPeerUnverifiedException -> false
    is IOException -> true
    else -> false
}
