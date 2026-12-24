package com.nuvio.tv.core.addon

import com.nuvio.tv.domain.model.Addon
import com.nuvio.tv.domain.model.AddonResource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AddonSpeedTest {
    @Test
    fun `an add-on with sources is asked for a title it understands`() {
        val address = AddonSpeedMeter.testAddress(
            addon("https://a.example/clave/", AddonResource("stream", listOf("movie", "series"), listOf("tt")))
        )
        assertEquals("https://a.example/clave/stream/movie/tt0133093.json", address)

        val anime = AddonSpeedMeter.testAddress(
            addon("https://b.example", AddonResource("stream", listOf("series"), listOf("kitsu:")))
        )
        assertEquals("https://b.example/stream/series/kitsu%3A1%3A1.json", anime)
    }

    @Test
    fun `an add-on without sources is asked for its manifest and keeps its query`() {
        val address = AddonSpeedMeter.testAddress(
            addon("https://c.example/x?user=1", AddonResource("catalog", listOf("movie"), null))
        )
        assertEquals("https://c.example/x/manifest.json?user=1", address)
    }

    @Test
    fun `the address is never kept as it is`() {
        val addon = addon("https://a.example/clave-secreta", AddonResource("stream", listOf("movie"), null))
        val key = AddonSpeed.keyOf(addon)

        assertFalse("clave-secreta" in key)
        assertEquals(24, key.length)
        assertEquals(key, AddonSpeed.keyOf(addon.copy(baseUrl = addon.baseUrl + "/")))
    }

    @Test
    fun `the time says how fast it is`() {
        assertEquals(AddonSpeed.Level.FAST, AddonSpeed(400, 0).level)
        assertEquals(AddonSpeed.Level.NORMAL, AddonSpeed(2_000, 0).level)
        assertEquals(AddonSpeed.Level.SLOW, AddonSpeed(9_000, 0).level)
        assertEquals(AddonSpeed.Level.SILENT, AddonSpeed(null, 0).level)
    }

    private fun addon(url: String, resource: AddonResource) = Addon(
        id = "a", name = "A", version = "1", description = null, logo = null, baseUrl = url,
        catalogs = emptyList(), types = emptyList(), rawTypes = resource.types, resources = listOf(resource)
    )
}
