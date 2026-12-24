package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nuvio.tv.R
import com.nuvio.tv.data.local.InternalPlayerEngine
import com.nuvio.tv.data.local.PlayerPreference
import com.nuvio.tv.data.local.PlayerSettings
import com.nuvio.tv.ui.theme.NuvioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaybackSettingsOrganizationTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun sectionsAreListedInOrder() {
        setSections()

        PlaybackPart.entries.forEach { part ->
            val tops = PlaybackSection.entries.filter { it.part == part }.map { section ->
                composeRule.onNodeWithTag(PlaybackSettingsTestTags.section(section))
                    .fetchSemanticsNode()
                    .boundsInRoot
                    .top
            }
            assertEquals(tops.sorted(), tops)
        }
    }

    @Test
    fun frameRateAndDolbyVisionLiveUnderVideo() {
        setSections()

        assertRowCount(R.string.playback_afr_mode, PlaybackSection.VIDEO, 1)
        assertRowCount(R.string.dv7_handling_title, PlaybackSection.VIDEO, 1)
        assertRowCount(R.string.playback_afr_mode, PlaybackSection.AUDIO, 0)
        assertRowCount(R.string.dv7_handling_title, PlaybackSection.AUDIO, 0)
        assertRowCount(R.string.audio_decoder_priority, PlaybackSection.AUDIO, 1)
    }

    @Test
    fun nextEpisodeRowsLiveUnderUpNextNotStreamSelection() {
        setSections(PlayerSettings(streamAutoPlayNextEpisodeEnabled = true))

        assertRowCount(R.string.autoplay_next_episode, PlaybackSection.UP_NEXT, 1)
        assertRowCount(R.string.still_watching_setting_title, PlaybackSection.UP_NEXT, 1)
        assertRowCount(R.string.autoplay_next_episode, PlaybackSection.STREAM_SELECTION, 0)
        assertRowCount(R.string.autoplay_stream_selection, PlaybackSection.STREAM_SELECTION, 1)
    }

    @Test
    fun externalPlayerOptionsOnlyAppearForExternalPlayers() {
        setSections(PlayerSettings(playerPreference = PlayerPreference.INTERNAL))
        assertRowCount(R.string.playback_external_forward_subtitles, PlaybackSection.PLAYER, 0)
    }

    @Test
    fun skipSegmentsGroupsAutomaticSkipping() {
        setSections()

        assertRowCount(R.string.playback_skip_intro, PlaybackSection.SKIP_SEGMENTS, 1)
        assertRowCount(R.string.auto_skip_recap, PlaybackSection.SKIP_SEGMENTS, 1)
        assertRowCount(R.string.auto_skip_movie_credits, PlaybackSection.SKIP_SEGMENTS, 1)
        assertRowCount(R.string.playback_skip_intro, PlaybackSection.PLAYER_INTERFACE, 0)
    }

    @Test
    fun optionsInsideASectionShowNoIcons() {
        val settings = PlayerSettings(
            playerPreference = PlayerPreference.ASK_EVERY_TIME,
            streamAutoPlayNextEpisodeEnabled = true
        )
        setSections(settings)

        visiblePlaybackSections(settings).forEach { section ->
            composeRule.onAllNodes(
                hasTestTag(SettingsTestTags.ROW_ICON) and
                    hasAnyAncestor(hasTestTag(PlaybackSettingsTestTags.section(section))),
                useUnmergedTree = true
            ).assertCountEquals(0)
        }
    }

    @Test
    fun bufferSectionIsHiddenForLibmpvOnly() {
        setSections(PlayerSettings(internalPlayerEngine = InternalPlayerEngine.MVP_PLAYER))

        composeRule.onAllNodes(hasTestTag(PlaybackSettingsTestTags.section(PlaybackSection.BUFFER_NETWORK)))
            .assertCountEquals(0)
        assertTrue(
            composeRule.onAllNodes(hasTestTag(PlaybackSettingsTestTags.section(PlaybackSection.VIDEO)))
                .fetchSemanticsNodes().size == 1
        )
    }

    /** The content of every page, one under the other, each one with the tag of its section. */
    private fun setSections(settings: PlayerSettings = PlayerSettings()) {
        composeRule.setContent {
            NuvioTheme {
                val state = PlaybackPagesState(
                    playerSettings = settings,
                    p2p = P2pSettingsUi(),
                    transparentLetterbox = false,
                    zeroDoviLevel5 = false,
                    releaseDecoderOnBackground = false,
                    onUpdate = {},
                    onOpenDialog = {},
                    onMemorySettingChanged = {},
                    onClearTorrentCache = {}
                )
                val start = remember { FocusRequester() }
                Column(modifier = Modifier.requiredHeight(9000.dp)) {
                    PlaybackPart.entries.flatMap { state.pages(it) }.forEach { page ->
                        Column(Modifier.testTag(requireNotNull(page.tag))) { page.content(this, start) }
                    }
                }
            }
        }
    }

    private fun assertRowCount(titleRes: Int, section: PlaybackSection, expected: Int) {
        composeRule.onAllNodes(
            hasText(context.getString(titleRes)) and
                hasAnyAncestor(hasTestTag(PlaybackSettingsTestTags.section(section)))
        ).assertCountEquals(expected)
    }
}
