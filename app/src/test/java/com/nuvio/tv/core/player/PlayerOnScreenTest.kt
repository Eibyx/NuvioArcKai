package com.nuvio.tv.core.player

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerOnScreenTest {
    @Test
    fun `what can wait goes on when the last player closes`() = runTest {
        PlayerOnScreen.awaitClosed()
        PlayerOnScreen.opened()
        PlayerOnScreen.opened()
        val work = launch { PlayerOnScreen.awaitClosed() }
        runCurrent()
        PlayerOnScreen.closed()
        runCurrent()
        assertFalse(work.isCompleted)
        PlayerOnScreen.closed()
        runCurrent()
        assertTrue(work.isCompleted)
        PlayerOnScreen.closed()
        PlayerOnScreen.awaitClosed()
    }
}
