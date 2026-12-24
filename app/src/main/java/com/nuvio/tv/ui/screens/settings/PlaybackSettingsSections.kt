package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.core.util.tr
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

/** The pages of "Reproducción": the player, its subtitles, and what the app does by itself. */
@Composable
internal fun PlaybackPagesState.playbackPages(animeSkip: SettingsPage): List<SettingsPage> {
    val pages = pages(PlaybackPart.PLAYBACK, group = tr("Reproductor", "Player")) +
        subtitlePages() +
        pages(PlaybackPart.AUTOMATIC, group = animeSkip.group)
    return pages + animeSkip
}

/** One page for each section of [part], in their order. */
@Composable
internal fun PlaybackPagesState.pages(part: PlaybackPart, group: String? = null): List<SettingsPage> =
    visiblePlaybackSections(playerSettings).filter { it.part == part }.map { section ->
        SettingsPage(
            group = group,
            id = section.name,
            name = section.plainName() ?: stringResource(section.title),
            explanation = section.plainExplanation() ?: stringResource(section.description),
            icon = section.icon,
            tag = PlaybackSettingsTestTags.section(section)
        ) { PlaybackSectionContent(section, this@pages) }
    }

/** What each page is about, in the words of somebody who only wants to watch something. */
private fun PlaybackSection.plainName(): String? = when (this) {
    PlaybackSection.PLAYER -> tr("Motor de reproducción", "Playback engine")
    PlaybackSection.PLAYER_INTERFACE -> tr("Qué se ve en el reproductor", "What the player shows")
    PlaybackSection.AUDIO -> tr("Sonido", "Sound")
    PlaybackSection.VIDEO -> tr("Imagen", "Picture")
    PlaybackSection.STREAM_SELECTION -> tr("Elegir la fuente", "Picking the source")
    PlaybackSection.UP_NEXT -> tr("Siguiente episodio", "Next episode")
    PlaybackSection.SKIP_SEGMENTS -> tr("Saltar intro, resumen y créditos", "Skip intro, recap and credits")
    else -> null
}

private fun PlaybackSection.plainExplanation(): String? = when (this) {
    PlaybackSection.PLAYER -> tr("Con qué se reproduce: ExoPlayer, mpv o un reproductor de fuera, y qué hace la app si uno no puede con el video.", "What plays the video: ExoPlayer, mpv or an outside player, and what the app does if one cannot handle it.")
    PlaybackSection.PLAYER_INTERFACE -> tr("El reloj, los datos del video y los avisos que salen encima mientras ves algo.", "The clock, the facts of the video and the notices over it while you watch.")
    PlaybackSection.AUDIO -> tr("En qué idioma sale el audio, por cuántos parlantes, y el modo noche para que las explosiones no despierten a nadie.", "The language of the audio, how many speakers it uses, and the night mode so explosions wake nobody up.")
    PlaybackSection.VIDEO -> tr("Dolby Vision, HDR, los cuadros por segundo de la TV y quién decodifica la imagen.", "Dolby Vision, HDR, the frame rate of the TV and what decodes the picture.")
    PlaybackSection.STREAM_SELECTION -> tr("Si te muestra la lista de fuentes o elige una sola al presionar Ver, y con qué reglas.", "Whether you get the list of sources or one is picked when you press Watch, and with which rules.")
    PlaybackSection.UP_NEXT -> tr("Si el que sigue empieza solo, cuándo sale el aviso, y qué te sugiere al terminar.", "Whether the next one starts by itself, when the notice shows, and what is suggested at the end.")
    PlaybackSection.SKIP_SEGMENTS -> tr("El botón para saltarlos, o que la app los salte sola.", "The button to skip them, or letting the app skip them by itself.")
    else -> null
}

/** The subtitles have enough options to be five short pages instead of a long one. */
@Composable
internal fun PlaybackPagesState.subtitlePages(): List<SettingsPage> {
    var showFolders by remember { mutableStateOf(false) }
    val style = playerSettings.subtitleStyle
    val group = tr("Subtítulos", "Subtitles")
    if (showFolders) SubtitleFoldersDialog(onDismiss = { showFolders = false })
    return listOf(
        SettingsPage(
            group = group,
            id = "subtitle_language",
            name = tr("Idioma de los subtítulos", "Subtitle language"),
            explanation = tr("En qué idioma se ponen solos, cuál usar si no hay de ese, y si se esconden los demás idiomas de la lista.", "Which language is picked by itself, which one to use if it is missing, and whether other languages are hidden from the list."),
            icon = Icons.Default.Translate,
            value = subtitleLanguageLabel(style),
            tag = PlaybackSettingsTestTags.section(PlaybackSection.SUBTITLES)
        ) { SubtitleLanguageOptions(playerSettings, onUpdate, onOpenDialog) },
        SettingsPage(
            group = group,
            id = "subtitle_folders",
            name = tr("Mis carpetas de subtítulos", "My subtitle folders"),
            explanation = tr("Las carpetas donde guardas los tuyos: TeraBox, Google Drive, WebDAV (también la de tu celular) o un USB. La app busca ahí el del episodio que ves.", "The folders where you keep yours: TeraBox, Google Drive, WebDAV (your phone too) or a USB drive. The app looks there for the episode you are watching."),
            icon = Icons.Default.FolderSpecial,
            onOpen = { showFolders = true }
        ),
        SettingsPage(
            group = group,
            id = "subtitle_look",
            name = tr("Letra, tamaño y color", "Font, size and color"),
            explanation = tr("Cómo se ven los subtítulos: letra, borde, sombra y altura en la pantalla. Aquí también se elige cómo salen en videos HDR para que no encandilen.", "How the subtitles look: font, outline, shadow and height on the screen. You also choose here how they show on HDR videos so they do not dazzle."),
            icon = Icons.Default.FormatSize
        ) { SubtitleLookOptions(playerSettings, onUpdate, onOpenDialog) },
        SettingsPage(
            group = group,
            id = "subtitle_sync",
            name = tr("Sincronizar con el audio", "Sync with the sound"),
            explanation = tr("Compara los subtítulos con el audio del video y los adelanta o atrasa solo, para que no tengas que hacerlo a mano.", "Compares the subtitles with the sound of the video and moves them by itself, so you do not have to do it by hand."),
            icon = Icons.Default.Sync
        ) { SubtitleSyncOptions(playerSettings) },
        SettingsPage(
            group = group,
            id = "subtitle_anime",
            name = tr("Subtítulos de anime (ASS)", "Anime subtitles (ASS)"),
            explanation = tr("Los de los fansubs, con letras propias, colores, carteles traducidos y karaoke. Aquí se activan y se elige qué tan nítidos se dibujan.", "The ones from fansubs, with their own fonts, colors, translated signs and karaoke. Turn them on here and choose how sharp they are drawn."),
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
