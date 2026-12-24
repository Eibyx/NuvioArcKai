package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Translate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.data.local.PlayerSettings
import com.nuvio.tv.ui.components.P2pConsentDialog

internal object PlaybackSettingsTestTags {
    fun section(section: PlaybackSection): String = "playback_section_${section.name.lowercase()}"
}

/** What the playback pages show and what they do. */
internal class PlaybackPagesState(
    val playerSettings: PlayerSettings,
    val p2p: P2pSettingsUi,
    val transparentLetterbox: Boolean,
    val zeroDoviLevel5: Boolean,
    val releaseDecoderOnBackground: Boolean,
    val onUpdate: PlaybackSettingsUpdate,
    val onOpenDialog: (PlaybackDialog) -> Unit,
    val onMemorySettingChanged: () -> Unit,
    val onClearTorrentCache: () -> Unit
)

/** One page for each section of [part], in their order. */
@Composable
internal fun PlaybackPagesState.pages(part: PlaybackPart): List<SettingsPage> =
    visiblePlaybackSections(playerSettings).filter { it.part == part }.map { section ->
        SettingsPage(
            id = section.name,
            name = stringResource(section.title),
            explanation = stringResource(section.description),
            icon = section.icon,
            tag = PlaybackSettingsTestTags.section(section)
        ) { PlaybackSectionContent(section, this@pages) }
    }

/** The subtitles have enough options to be five short pages instead of a long one. */
@Composable
internal fun PlaybackPagesState.subtitlePages(): List<SettingsPage> {
    var showFolders by remember { mutableStateOf(false) }
    val style = playerSettings.subtitleStyle
    if (showFolders) SubtitleFoldersDialog(onDismiss = { showFolders = false })
    return listOf(
        SettingsPage(
            id = "subtitle_language",
            name = "Idioma",
            explanation = "En qué idioma se ponen solos, cuál usar si no hay de ese, y si se esconden los demás idiomas de la lista.",
            icon = Icons.Default.Translate,
            value = subtitleLanguageLabel(style),
            tag = PlaybackSettingsTestTags.section(PlaybackSection.SUBTITLES)
        ) { SubtitleLanguageOptions(playerSettings, onUpdate, onOpenDialog) },
        SettingsPage(
            id = "subtitle_folders",
            name = "Mis carpetas de subtítulos",
            explanation = "Las carpetas donde guardas los tuyos: TeraBox, Google Drive, WebDAV (también la de tu celular) o un USB. La app busca ahí el del episodio que ves.",
            icon = Icons.Default.FolderSpecial,
            onOpen = { showFolders = true }
        ),
        SettingsPage(
            id = "subtitle_look",
            name = "Cómo se ven",
            explanation = "Letra, tamaño, color, borde, sombra y altura en la pantalla. Aquí también se elige cómo salen en videos HDR para que no encandilen.",
            icon = Icons.Default.FormatSize
        ) { SubtitleLookOptions(playerSettings, onUpdate, onOpenDialog) },
        SettingsPage(
            id = "subtitle_sync",
            name = "Sincronizar solos",
            explanation = "Compara los subtítulos con el audio del video y los adelanta o atrasa solo, para que no tengas que hacerlo a mano.",
            icon = Icons.Default.Sync
        ) { SubtitleSyncOptions(playerSettings) },
        SettingsPage(
            id = "subtitle_anime",
            name = "Subtítulos de anime (ASS)",
            explanation = "Los de los fansubs, con letras propias, colores, carteles traducidos y karaoke. Aquí se activan y se elige qué tan nítidos se dibujan.",
            icon = Icons.Default.AutoAwesome
        ) { SubtitleAnimeOptions(playerSettings, onUpdate, onOpenDialog) }
    )
}

@Composable
private fun ColumnScope.PlaybackSectionContent(section: PlaybackSection, state: PlaybackPagesState) {
    val playerSettings = state.playerSettings
    val onUpdate = state.onUpdate
    val onOpenDialog = state.onOpenDialog
    when (section) {
        PlaybackSection.PLAYER -> PlaybackPlayerSection(playerSettings, state.releaseDecoderOnBackground, onUpdate, onOpenDialog)
        PlaybackSection.STREAM_SELECTION -> PlaybackStreamSelectionSection(playerSettings, onUpdate, onOpenDialog)
        PlaybackSection.UP_NEXT -> PlaybackUpNextSection(playerSettings, onUpdate, onOpenDialog)
        PlaybackSection.SKIP_SEGMENTS -> PlaybackSkipSegmentsSection(playerSettings, onUpdate)
        PlaybackSection.PLAYER_INTERFACE -> PlaybackPlayerInterfaceSection(playerSettings, onUpdate)
        PlaybackSection.AUDIO -> PlaybackAudioSection(playerSettings, onUpdate, onOpenDialog)
        PlaybackSection.SUBTITLES -> {
            SubtitleLanguageOptions(playerSettings, onUpdate, onOpenDialog)
            SubtitleSyncOptions(playerSettings)
            SubtitleLookOptions(playerSettings, onUpdate, onOpenDialog)
            SubtitleAnimeOptions(playerSettings, onUpdate, onOpenDialog)
        }
        PlaybackSection.VIDEO -> PlaybackVideoSection(playerSettings, state.transparentLetterbox, state.zeroDoviLevel5, onUpdate, onOpenDialog)
        PlaybackSection.BUFFER_NETWORK -> PlaybackBufferNetworkSection(playerSettings, onUpdate, state.onMemorySettingChanged)
        PlaybackSection.P2P -> PlaybackP2pSection(state.p2p, onUpdate, onOpenDialog, state.onClearTorrentCache)
    }
}

@Composable
internal fun PlaybackSettingsDialogs(
    dialog: PlaybackDialog?,
    settings: PlayerSettings,
    p2p: P2pSettingsUi,
    installedAddonNames: List<String>,
    enabledPluginNames: List<String>,
    onUpdate: PlaybackSettingsUpdate,
    onDismiss: () -> Unit
) {
    when (dialog) {
        null -> Unit
        PlaybackDialog.PLAYER_PREFERENCE -> PlayerPreferenceDialog(
            currentPreference = settings.playerPreference,
            onPreferenceSelected = { preference ->
                onUpdate { setPlayerPreference(preference) }
                onDismiss()
            },
            onDismiss = onDismiss
        )
        PlaybackDialog.INTERNAL_ENGINE -> InternalPlayerEngineDialog(
            currentEngine = settings.internalPlayerEngine,
            onEngineSelected = { engine ->
                onUpdate { setInternalPlayerEngine(engine) }
                onDismiss()
            },
            onDismiss = onDismiss
        )
        PlaybackDialog.P2P_CONSENT -> P2pConsentDialog(
            onEnableP2p = {
                onUpdate { setP2pEnabled(true) }
                onDismiss()
            },
            onDismiss = onDismiss
        )
        else -> {
            AutoPlaySettingsDialogs(dialog, settings, installedAddonNames, enabledPluginNames, onUpdate, onDismiss)
            AudioSettingsDialogs(dialog, settings, onUpdate, onDismiss)
            SubtitleSettingsDialogs(dialog, settings, onUpdate, onDismiss)
            VideoSettingsDialogs(dialog, settings, onUpdate, onDismiss)
            P2pSettingsDialogs(dialog, p2p, onUpdate, onDismiss)
        }
    }
}
