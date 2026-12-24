package com.nuvio.tv.ui.screens.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeroStillWaitsTest {
    @Test
    fun `a title waits for its details only for a moment`() {
        assertTrue(heroStillWaits(itemKnown = true, waitedEnough = false, detailsOnTheWay = true, detailsExpected = true))
        assertTrue(heroStillWaits(itemKnown = true, waitedEnough = false, detailsOnTheWay = false, detailsExpected = true))
        assertFalse(heroStillWaits(itemKnown = true, waitedEnough = true, detailsOnTheWay = true, detailsExpected = true))
    }

    @Test
    fun `with its details here there is nothing to wait for`() {
        assertFalse(heroStillWaits(itemKnown = true, waitedEnough = false, detailsOnTheWay = false, detailsExpected = false))
    }

    @Test
    fun `without a title there is nothing to show`() {
        assertTrue(heroStillWaits(itemKnown = false, waitedEnough = true, detailsOnTheWay = false, detailsExpected = false))
    }
}
