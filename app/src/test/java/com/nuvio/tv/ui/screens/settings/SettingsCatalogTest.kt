package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.LocaleCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCatalogTest {

    @Test
    fun `advanced debug build sees every section in order`() {
        assertEquals(
            listOf(
                SettingsCategory.PROFILE,
                SettingsCategory.APPEARANCE,
                SettingsCategory.HOME,
                SettingsCategory.DETAILS,
                SettingsCategory.PLAYBACK,
                SettingsCategory.ADDONS,
                SettingsCategory.TRACKING,
                SettingsCategory.PHONE,
                SettingsCategory.NETWORK,
                SettingsCategory.ABOUT,
                SettingsCategory.DEBUG
            ),
            visibleSettingsCategories(isEssentialMode = false, isDebugBuild = true)
        )
    }

    @Test
    fun `debug is hidden in release builds and in essential mode`() {
        assertFalse(SettingsCategory.DEBUG in visibleSettingsCategories(isEssentialMode = false, isDebugBuild = false))
        assertFalse(SettingsCategory.DEBUG in visibleSettingsCategories(isEssentialMode = true, isDebugBuild = true))
    }

    @Test
    fun `essential mode leaves out only the fine tuning`() {
        val all = visibleSettingsCategories(isEssentialMode = false, isDebugBuild = false)
        val essential = visibleSettingsCategories(isEssentialMode = true, isDebugBuild = false)

        assertEquals(setOf(SettingsCategory.DETAILS), all.toSet() - essential.toSet())
        assertTrue(all.containsAll(essential))
    }

    @Test
    fun `profile is first and about is the last regular section`() {
        allCombinations().forEach { categories ->
            assertEquals(SettingsCategory.PROFILE, categories.first())
            assertEquals(SettingsCategory.ABOUT, (categories - SettingsCategory.DEBUG).last())
        }
    }

    @Test
    fun `account, tracking and addons are reachable in every configuration`() {
        allCombinations().forEach { categories ->
            assertTrue(SettingsCategory.PROFILE in categories)
            assertTrue(SettingsCategory.TRACKING in categories)
            assertTrue(SettingsCategory.ADDONS in categories)
            assertTrue(SettingsCategory.PLAYBACK in categories)
        }
    }

    @Test
    fun `no section is listed twice and the order never changes`() {
        allCombinations().forEach { categories ->
            assertEquals(categories.distinct(), categories)
            assertEquals(categories.sortedBy { it.ordinal }, categories)
        }
    }

    @Test
    fun `every section has its own name`() {
        val titles = SettingsCategory.entries.map { settingsSection(it).title }

        assertTrue(titles.all(String::isNotBlank))
        assertEquals(titles.distinct(), titles)
        SettingsCategory.entries.forEach { assertEquals(it, settingsSection(it).category) }
    }

    @Test
    fun `no section has the name of a brand, in either language`() {
        val before = LocaleCache.localeTag
        try {
            listOf("es-419", "en").forEach { language ->
                LocaleCache.localeTag = language
                val titles = SettingsCategory.entries.map { settingsSection(it).title }
                assertEquals(titles.distinct(), titles)
                titles.forEach { title ->
                    assertFalse(title, listOf("TorBox", "Trakt", "AniList", "TMDB").any { title.contains(it, ignoreCase = true) })
                }
            }
        } finally {
            LocaleCache.localeTag = before
        }
    }

    private fun allCombinations(): List<List<SettingsCategory>> =
        listOf(true, false).flatMap { essential ->
            listOf(true, false).map { debug -> visibleSettingsCategories(essential, debug) }
        }
}
