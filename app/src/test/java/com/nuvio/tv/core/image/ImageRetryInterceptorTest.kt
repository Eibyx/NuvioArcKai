package com.nuvio.tv.core.image

import coil3.intercept.Interceptor
import coil3.network.HttpException
import coil3.network.NetworkResponse
import coil3.request.ErrorResult
import coil3.request.ImageResult
import coil3.request.SuccessResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@OptIn(ExperimentalCoroutinesApi::class)
class ImageRetryInterceptorTest {
    private val picture = mockk<SuccessResult>()

    private fun failure(cause: Throwable) = mockk<ErrorResult> { every { throwable } returns cause }

    private fun chain(vararg results: ImageResult) = mockk<Interceptor.Chain> {
        coEvery { proceed() } returnsMany results.toList()
    }

    @Test
    fun `a picture that did not arrive in time is asked for again`() = runTest {
        val chain = chain(failure(SocketTimeoutException()), picture)

        assertSame(picture, ImageRetryInterceptor(longArrayOf(2_000L, 8_000L)).intercept(chain))

        assertEquals(2_000L, currentTime)
    }

    @Test
    fun `it gives up after the last wait`() = runTest {
        val last = failure(SocketTimeoutException())
        val chain = chain(failure(SocketTimeoutException()), failure(SocketTimeoutException()), last)

        assertSame(last, ImageRetryInterceptor(longArrayOf(2_000L, 8_000L)).intercept(chain))

        coVerify(exactly = 3) { chain.proceed() }
        assertEquals(10_000L, currentTime)
    }

    @Test
    fun `a picture that arrives is not asked for twice`() = runTest {
        val chain = chain(picture)

        assertSame(picture, ImageRetryInterceptor().intercept(chain))

        coVerify(exactly = 1) { chain.proceed() }
    }

    @Test
    fun `only what can pass is worth another try`() {
        assertTrue(HttpException(NetworkResponse(code = 503)).isWorthAnotherTry())
        assertTrue(HttpException(NetworkResponse(code = 429)).isWorthAnotherTry())
        assertFalse(HttpException(NetworkResponse(code = 404)).isWorthAnotherTry())
        assertFalse(HttpException(NetworkResponse(code = 403)).isWorthAnotherTry())
        assertFalse(UnknownHostException().isWorthAnotherTry())
        assertFalse(IllegalStateException().isWorthAnotherTry())
    }
}
