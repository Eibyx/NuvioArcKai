package com.nuvio.tv.ui.screens.account

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrLoginWaitingTest {
    @Test
    fun `a code that ran out is renewed, but not for ever`() {
        assertTrue(QrLoginWaiting.renews("expired", 0))
        assertTrue(QrLoginWaiting.renews("expired", QrLoginWaiting.MAX_RENEWALS - 1))
        assertFalse(QrLoginWaiting.renews("expired", QrLoginWaiting.MAX_RENEWALS))
    }

    @Test
    fun `a used or cancelled code is not renewed on its own`() {
        assertFalse(QrLoginWaiting.renews("used", 0))
        assertFalse(QrLoginWaiting.renews("cancelled", 0))
    }

    @Test
    fun `one lost answer does not end the wait`() {
        assertFalse(QrLoginWaiting.givesUp(1))
        assertTrue(QrLoginWaiting.givesUp(QrLoginWaiting.MAX_FAILURES))
    }
}
