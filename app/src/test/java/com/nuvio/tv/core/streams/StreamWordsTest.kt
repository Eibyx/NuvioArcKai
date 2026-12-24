package com.nuvio.tv.core.streams

import com.nuvio.tv.LocaleCache
import com.nuvio.tv.SpokenLanguage
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.domain.model.StreamBehaviorHints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class StreamWordsTest {
    @get:Rule
    val language = SpokenLanguage("es-PE")

    private val tv = TvLimits(height = 2160, hevc = true, hevc10 = true, av1 = false, megabits = 30)

    @Test
    fun `reads what a source says`() {
        val facts = StreamWords.read(
            stream("[TB+] Torrentio\n1080p", "Serie.S01E01.1080p.WEB-DL.x265.10bit.Dual.Latino.Japanese\n💾 1.4 GB 👤 12")
        )

        assertEquals("1080p", StreamWords.quality(facts))
        assertEquals("TorBox", facts.service)
        assertEquals(StreamReady.NOW, facts.ready)
        assertEquals(12, facts.seeds)
        assertTrue(facts.tenBit)
        assertTrue("español latino" in facts.languages)
        assertTrue("japonés" in facts.languages)
        assertEquals(1.4 * 1024 * 1024 * 1024, facts.sizeBytes!!.toDouble(), 1024.0)
    }

    @Test
    fun `two languages are joined as they are said`() {
        fun about(name: String) = StreamWords.about(StreamWords.read(stream("[TB+] Torrentio\n1080p", name)))

        assertTrue(about("Serie.S01E01.1080p.WEB-DL.x264.Japanese.English")!!.contains("japonés e inglés"))
        assertTrue(about("Serie.S01E01.1080p.WEB-DL.x264.Japanese.French")!!.contains("japonés y francés"))
    }

    @Test
    fun `says the same in english`() {
        LocaleCache.localeTag = "en"
        val ready = stream("[TB+] Torrentio\n1080p", "Serie.S01E01.1080p.WEB-DL.x264.Japanese.English.Multi-Subs")
        val facts = StreamWords.read(ready)

        assertEquals("H.264, Japanese and English, with subtitles", StreamWords.about(facts))
        assertEquals("TorBox, starts right away", StreamWords.state(ready, facts, tooHeavy = false))
        assertEquals("Too heavy for your internet", StreamWords.state(ready, facts, tooHeavy = true))
    }

    @Test
    fun `one that has to be downloaded first says so`() {
        val source = stream("[TB download] Torrentio\n4K", "Peli.2160p.BluRay.HEVC 20 GB")
        val facts = StreamWords.read(source)

        assertEquals(StreamReady.AFTER_DOWNLOAD, facts.ready)
        assertEquals("4K", StreamWords.quality(facts))
        assertEquals("TorBox, hay que descargarlo primero", StreamWords.state(source, facts, tooHeavy = false))
    }

    @Test
    fun `too heavy depends on the size, the length and the connection`() {
        val heavy = StreamWords.read(stream("4K", "Peli.2160p.REMUX 60 GB"))
        val light = StreamWords.read(stream("4K", "Peli.2160p.WEB-DL 12 GB"))

        assertTrue(tv.tooHeavy(heavy, 120))
        assertFalse(tv.tooHeavy(light, 120))
        assertFalse(tv.tooHeavy(heavy, null))
    }

    @Test
    fun `the best source starts at once, fits the connection and plays on the TV`() {
        val heavy = stream("[TB+] A 4K", "Peli.2160p.REMUX.HEVC 60 GB")
        val waiting = stream("[TB download] B 4K", "Peli.2160p.WEB-DL.HEVC 12 GB")
        val unplayable = stream("[TB+] C 4K", "Peli.2160p.WEB-DL.AV1 9 GB")
        val good = stream("[TB+] D 1080p", "Peli.1080p.WEB-DL.x264 6 GB")
        val poor = stream("[TB+] E 720p", "Peli.720p.WEBRip.x264 1 GB")

        assertEquals(good, tv.best(listOf(heavy, waiting, unplayable, poor, good), 120))
        assertNull(tv.best(listOf(waiting), 120))
        assertNull(tv.best(emptyList(), 120))
    }

    @Test
    fun `sizes are said in the unit that reads best`() {
        assertNull(StreamWords.size(null))
        assertNull(StreamWords.size(0))
        assertEquals("700 MB", StreamWords.size(700L * 1024 * 1024))
    }

    private fun stream(name: String, description: String) = Stream(
        name = name, title = null, description = description, url = "https://a.example/$name".replace('\n', '_'),
        ytId = null, infoHash = null, fileIdx = null, externalUrl = null,
        behaviorHints = StreamBehaviorHints(null, null, null, null), addonName = "Torrentio", addonLogo = null
    )
}
