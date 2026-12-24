package com.nuvio.tv.ui.util

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class RowTitlesTest {
    private val spanish = Locale.forLanguageTag("es-PE")

    @Test
    fun `the usual names of the add-ons are said in Spanish`() {
        assertEquals("Películas populares", rowTitle("Popular", "movie", "Películas", spanish))
        assertEquals("Series nuevas", rowTitle("new", "series", "Series", spanish))
        assertEquals("Destacadas", rowTitle("Featured", "movie", null, spanish))
    }

    @Test
    fun `a name of its own is kept and says what it holds once`() {
        assertEquals("Ghibli · Películas", rowTitle("Ghibli", "movie", "Película", spanish))
        assertEquals("Películas de terror", rowTitle("Películas de terror", "movie", "Películas", spanish))
        assertEquals("Ghibli", rowTitle("ghibli", "movie", null, spanish))
        assertEquals("", rowTitle("", "movie", "Películas", spanish))
    }

    @Test
    fun `in other languages the names do not change`() {
        assertEquals("Popular - Movie", rowTitle("popular", "movie", "Movie", Locale.ENGLISH))
        assertEquals("Popular", rowTitle("popular", "movie", "", Locale.ENGLISH))
    }
}
