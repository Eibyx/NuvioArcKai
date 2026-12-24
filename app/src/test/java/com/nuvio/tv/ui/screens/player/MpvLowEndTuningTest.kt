package com.nuvio.tv.ui.screens.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MpvLowEndTuningTest {
    @Test
    fun `low ram tv uses smaller demuxer cache`() {
        val low = MpvLowEndTuning.demuxerBytes(lowRam = true)
        assertEquals(32L * 1024 * 1024, low.forward)
        assertEquals(8L * 1024 * 1024, low.back)
    }

    @Test
    fun `other devices keep arc cache`() {
        assertEquals(MpvLowEndTuning.ARC_DEMUXER, MpvLowEndTuning.demuxerBytes(lowRam = false))
    }

    @Test
    fun `software decode turns on light options and off restores defaults`() {
        val on = MpvLowEndTuning.softwareDecodeOptions(true)
        val off = MpvLowEndTuning.softwareDecodeOptions(false)
        assertEquals("all", on["vd-lavc-skiploopfilter"])
        assertEquals("decoder+vo", on["framedrop"])
        assertEquals("default", off["vd-lavc-skiploopfilter"])
        assertEquals("vo", off["framedrop"])
        assertTrue(on.keys == off.keys)
    }

    @Test
    fun `styled subtitles keep fewer drawn letters on a low ram tv only`() {
        assertEquals("48", MpvLowEndTuning.subtitleCacheOptions(lowRam = true)["sub-bitmap-max-size"])
        assertTrue(MpvLowEndTuning.subtitleCacheOptions(lowRam = false).isEmpty())
    }

    @Test
    fun `a skip goes to the key frame of its own side`() {
        assertEquals("10.000" to "relative+keyframes", MpvLowEndTuning.jump(70_000, 60_000, direction = 1))
        assertEquals("-10.000" to "relative+keyframes", MpvLowEndTuning.jump(50_000, 60_000, direction = -1))
    }

    @Test
    fun `a chosen moment or a skip that would turn around is an absolute one`() {
        assertEquals("90.500" to "absolute+keyframes", MpvLowEndTuning.jump(90_500, 60_000, direction = 0))
        assertEquals("50.000" to "absolute+keyframes", MpvLowEndTuning.jump(50_000, 60_000, direction = 1))
        assertEquals("0.000" to "absolute+keyframes", MpvLowEndTuning.jump(-5_000, 0, direction = 0))
    }
}
