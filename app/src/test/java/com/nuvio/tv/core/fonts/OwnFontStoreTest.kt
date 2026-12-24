package com.nuvio.tv.core.fonts

import com.nuvio.tv.core.subtitlelibrary.SfntTestFonts
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OwnFontStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val real = File(requireNotNull(javaClass.classLoader?.getResource("fonts/subtitle_montserrat_bold.ttf")).toURI())

    private fun store(opens: (File) -> Boolean = { true }) = OwnFontStore(File(folder.root, "own"), opens)

    private fun font(family: String) = SfntTestFonts.windowsNames(family, family, family.replace(" ", ""), family)

    @Test
    fun `a real font says its family and that it is the bold one`() {
        val look = requireNotNull(FontLook.read(real))
        assertEquals("Montserrat", look.family)
        assertEquals(700, look.weight)
        assertFalse(look.italic)
        assertFalse(look.variable)
    }

    @Test
    fun `an imported font is still there in the next start`() {
        val font = requireNotNull(store().import("Montserrat-Bold.ttf", real.readBytes()))
        assertEquals("Montserrat", font.family)
        assertEquals(listOf(font), store().files.value)
        assertTrue(File(folder.root, "own/${font.id}").isFile)
    }

    @Test
    fun `an otf works too`() {
        assertEquals("Komika Axis", store().import("komika.otf", SfntTestFonts.otf(font("Komika Axis")))?.family)
    }

    @Test
    fun `the same weight again takes the place of the first one`() {
        val store = store()
        val first = requireNotNull(store.import("Montserrat-Bold.ttf", real.readBytes()))
        val second = requireNotNull(store.import("Montserrat-Bold.ttf", real.readBytes()))
        assertEquals(listOf(second), store.files.value)
        assertFalse(File(folder.root, "own/${first.id}").exists())
    }

    @Test
    fun `what is not a font is refused and leaves nothing behind`() {
        val store = store()
        assertNull(store.import("letra.ttf", "esto no es una letra".toByteArray()))
        assertNull(store.import("letra.zip", real.readBytes()))
        assertNull(store(opens = { false }).import("Montserrat-Bold.ttf", real.readBytes()))
        assertTrue(store.files.value.isEmpty())
        assertTrue(File(folder.root, "own").list().orEmpty().isEmpty())
    }

    @Test
    fun `removing a family deletes its files and keeps the others`() {
        val store = store()
        val gone = requireNotNull(store.import("Montserrat-Bold.ttf", real.readBytes()))
        val kept = requireNotNull(store.import("komika.ttf", SfntTestFonts.ttf(font("Komika Axis"))))
        store.remove("Montserrat")
        assertEquals(listOf(kept), store.files.value)
        assertFalse(File(folder.root, "own/${gone.id}").exists())
    }

    @Test
    fun `a family whose file is missing is not offered`() {
        val font = requireNotNull(store().import("Montserrat-Bold.ttf", real.readBytes()))
        File(folder.root, "own/${font.id}").delete()
        assertTrue(store().files.value.isEmpty())
    }

    @Test
    fun `the other weights of the family next to the chosen file are found`() {
        val picked = folder.newFile("Gandhi-Regular.ttf").apply { writeBytes(SfntTestFonts.ttf(font("Gandhi Sans"))) }
        val other = folder.newFile("Gandhi-Bold.otf").apply { writeBytes(SfntTestFonts.otf(font("Gandhi Sans"))) }
        folder.newFile("Komika.ttf").writeBytes(SfntTestFonts.ttf(font("Komika Axis")))
        folder.newFile("nota.txt").writeText("Gandhi Sans")
        assertEquals(listOf(other), siblingWeights(picked))
        assertNotNull(FontLook.read(picked))
    }
}
