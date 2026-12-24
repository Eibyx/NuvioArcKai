package com.nuvio.tv.ui.kai

import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.graphics.Color
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class KaiBackdropFollowTest {
    private val state = KaiBackdropState()
    private val urls = MutableStateFlow<String?>(null)

    private fun art(url: String) =
        KaiArt(url, mockk(relaxed = true), ArtColors(ArtTint.of(Color.Red), IntArray(64 * 36) { 0xFF404040.toInt() }))

    private fun TestScope.start(load: suspend (String) -> KaiArt? = ::art) {
        val clock = object : MonotonicFrameClock {
            override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
                delay(16)
                return onFrame(currentTime * 1_000_000L)
            }
        }
        CoroutineScope(backgroundScope.coroutineContext + clock).launch { state.follow(urls, {}, load) }
    }

    @Test
    fun `the picture of the previous title does not come back over the one in focus`() = runTest {
        start()
        urls.value = "previous"
        advanceTimeBy(2_000)

        // What the home did with one press: the new one, the old one for an instant, and the new one.
        urls.value = "focused"
        advanceTimeBy(100)
        urls.value = "previous"
        advanceTimeBy(100)
        urls.value = "focused"
        advanceTimeBy(5_000)

        assertEquals("focused", state.shown?.url)
        assertEquals(0f, state.melted.value, 0f)
    }

    @Test
    fun `the last title asked for is the one that stays`() = runTest {
        start { url -> delay(if (url == "slow") 900 else 40); art(url) }
        for (url in listOf("a", "slow", "b", "c")) {
            urls.value = url
            advanceTimeBy(60)
        }
        advanceTimeBy(5_000)

        assertEquals("c", state.shown?.url)
    }

    @Test
    fun `a picture that fails is asked for again`() = runTest {
        var asked = 0
        start { url -> if (url == "fails" && ++asked < 3) null else art(url) }
        urls.value = "previous"
        advanceTimeBy(2_000)
        urls.value = "fails"
        advanceTimeBy(20_000)

        assertEquals(3, asked)
        assertEquals("fails", state.shown?.url)
        assertEquals(0f, state.melted.value, 0f)
    }

    @Test
    fun `a title whose picture does not come is not left under another one`() = runTest {
        start { url -> if (url == "previous") art(url) else awaitCancellation() }
        urls.value = "previous"
        advanceTimeBy(2_000)
        urls.value = "never"
        advanceTimeBy(300)
        assertEquals("a quick picture has nothing to hide", 0f, state.melted.value, 0f)

        advanceTimeBy(2_000)
        assertEquals(1f, state.melted.value, 0f)

        urls.value = "previous"
        advanceTimeBy(1_000)
        assertEquals("its own title gets it back", 0f, state.melted.value, 0f)
    }

    @Test
    fun `a title without a picture lets go of the previous one`() = runTest {
        start()
        urls.value = "previous"
        advanceTimeBy(2_000)
        urls.value = ""
        advanceTimeBy(2_000)

        assertTrue(state.melted.value == 1f)
    }
}
