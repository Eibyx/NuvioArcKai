package com.nuvio.tv.core.player

import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemFontCacheTest {
    private fun parse(text: String) = DocumentBuilderFactory.newInstance()
        .apply { setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false) }
        .newDocumentBuilder().parse(text.byteInputStream()).documentElement

    @Test
    fun `the font settings are valid and keep the list in the folder of the app`() {
        val root = parse(SystemFontCache.configuration("/data/user/0/app/cache/a&b/fontconfig"))
        assertEquals("fontconfig", root.tagName)
        assertEquals("/data/user/0/app/cache/a&b/fontconfig", root.getElementsByTagName("cachedir").item(0).textContent)
        val folders = root.getElementsByTagName("dir")
        assertTrue((0 until folders.length).any { folders.item(it).textContent == "/system/fonts" })
    }
}
