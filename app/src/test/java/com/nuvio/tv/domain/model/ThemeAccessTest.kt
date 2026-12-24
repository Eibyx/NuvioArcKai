package com.nuvio.tv.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** NuvioLiteKai has every theme open to everyone, so nothing here depends on a membership. */
class ThemeAccessTest {
    @Test
    fun everyThemeIsAvailableOnce() {
        val themes = availableAppThemes()

        assertEquals(AppTheme.entries.toSet(), themes.toSet())
        assertEquals(themes.size, themes.distinct().size)
    }

    @Test
    fun themesThatNeededAMembershipAreAvailable() {
        val themes = availableAppThemes()

        assertTrue(AppTheme.GOLD in themes)
        assertTrue(AppTheme.JADE in themes)
        assertTrue(AppTheme.ROSE_GOLD in themes)
        assertTrue(AppTheme.ARCTIC_BLUE in themes)
        assertTrue(AppTheme.GRAPHITE in themes)
    }

    @Test
    fun theOwnColoursCloseTheList() {
        assertEquals(AppTheme.CUSTOM, availableAppThemes().last())
        assertEquals(AppTheme.CUSTOM, resolveAppTheme(AppTheme.CUSTOM))
    }

    @Test
    fun withoutAChoiceTheThemeIsNuvio() {
        assertEquals(AppTheme.NUVIO, resolveAppTheme(null))
    }

    @Test
    fun anExplicitChoiceIsAlwaysKept() {
        AppTheme.entries.forEach { theme -> assertEquals(theme, resolveAppTheme(theme)) }
    }
}
