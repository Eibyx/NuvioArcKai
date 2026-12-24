package com.nuvio.tv.core.subtitlelibrary

import kotlin.test.Test
import kotlin.test.assertEquals

/** Two real Hakoniwa packs (ViVid Strike!): half-episode OVAs and fonts extracted per episode. */
class HakoniwaLayoutTest {
    private val names = listOf(
        "[Hakoniwa] Vivid Strike! - 01 (720p BD x264 AAC) [B64260DA]_Track02.ass",
        "[Hakoniwa] Vivid Strike! - 05 (720p BD x264 AAC) [A1BDB946]_Track02.ass",
        "[Hakoniwa] Vivid Strike! - 05.5 OVA (720p BD x264 AAC) [89473E95]_Track02.ass",
        "[Hakoniwa] Vivid Strike! - 05.75 OVA (720p BD x264 AAC) [B34BC2F5]_Track02.ass",
        "[Hakoniwa] ViVid Strike! - 05 [01982396].ass",
        "[Hakoniwa] Vivid Strike! - 05.5 [14FBF227].ass",
        "[Hakoniwa] Vivid Strike! - 05.75 [7AD22653].ass",
        "[Hakoniwa] ViVid Strike! - 13 [881CD25B].ass",
    )
    private val folder = LibraryEntry("f", "Vivid Strike", true)
    private val files = names.map { EpisodeSubtitle(LibraryEntry(it, it, false), emptyList(), folder) }

    @Test
    fun halfEpisodesAreNotTheWholeEpisode() {
        assertEquals(
            listOf(
                "[Hakoniwa] ViVid Strike! - 05 [01982396].ass",
                "[Hakoniwa] Vivid Strike! - 05 (720p BD x264 AAC) [A1BDB946]_Track02.ass"
            ).sortedBy { it.lowercase() },
            LibraryMatcher.episodeSubtitles(files, 1, 5, 5).map { it.file.name }
        )
        assertEquals(1, LibraryMatcher.episodeSubtitles(files, 1, 1, 1).size)
        assertEquals(1, LibraryMatcher.episodeSubtitles(files, 1, 13, 13).size)
    }

    @Test
    fun picksTheEpisodesOwnAttachmentsFolder() {
        val attachments = listOf("01 [3F796AEC]", "02 [B17CFA79]", "05.5 [14FBF227]").map {
            LibraryEntry(it, "[Hakoniwa] ViVid Strike! - ${it}_Attachments", true)
        }
        assertEquals(listOf("02 [B17CFA79]"), LibraryMatcher.episodeFontFolders(attachments, "[Hakoniwa] ViVid Strike! - 02 [B17CFA79].ass").map { it.id })
        // No folder of its own: all of them, fonts are deduplicated later.
        assertEquals(3, LibraryMatcher.episodeFontFolders(attachments, "Other - 07.ass").size)
    }
}
