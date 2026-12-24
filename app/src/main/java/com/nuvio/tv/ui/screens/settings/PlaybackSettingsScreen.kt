package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.core.util.tr
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.core.torrent.TorrentCacheClearResult
import com.nuvio.tv.core.torrent.TorrentSettingsData
import com.nuvio.tv.core.torrent.TorrentState
import com.nuvio.tv.data.local.PlayerSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Opened from outside the settings: the same pages of "Reproducción", alone on the screen. */
@Composable
fun PlaybackSettingsScreen(
    viewModel: PlaybackSettingsViewModel = hiltViewModel(),
    onBackPress: () -> Unit = {}
) {
    BackHandler { onBackPress() }

    SettingsStandaloneScaffold(title = tr("Reproducción", "Playback"), subtitle = "") {
        PlaybackSettingsContent(part = PlaybackPart.PLAYBACK, viewModel = viewModel)
    }
}

@Composable
internal fun PlaybackSettingsContent(
    part: PlaybackPart,
    viewModel: PlaybackSettingsViewModel = hiltViewModel(),
    initialFocusRequester: FocusRequester? = null
) {
    PlaybackPagesHost(viewModel = viewModel) { state ->
        when (part) {
            PlaybackPart.SUBTITLES -> SettingsPages(
                title = tr("Subtítulos y letras", "Subtitles and fonts"),
                explanation = tr("En qué idioma salen, cómo se ven, y de qué carpetas toma los tuyos.", "Their language, how they look, and which folders yours come from."),
                pages = state.subtitlePages(),
                initialFocusRequester = initialFocusRequester
            )
            else -> SettingsPages(
                title = tr("Reproducción", "Playback"),
                explanation = tr("Con qué se reproduce, qué fuente se elige sola, qué se salta y cómo salen el audio y el video.", "What plays the video, which source is picked by itself, what is skipped and how audio and video come out."),
                pages = state.pages(part) + SettingsPage(
                    id = "anime_skip",
                    name = tr("Saltar openings de anime", "Skip anime openings"),
                    explanation = tr("Usa la comunidad Anime-Skip para saber en qué segundo empieza y termina el opening, el ending y el resumen de cada episodio.", "Uses the Anime-Skip community to know when the opening, the ending and the recap of each episode start and end."),
                    icon = Icons.Default.Bolt,
                    whole = true
                ) { requester -> AnimeSkipSettingsContent(initialFocusRequester = requester) },
                initialFocusRequester = initialFocusRequester
            )
        }
    }
}

/** Reads what the playback pages show and holds their dialogs, wherever those pages are listed. */
@Composable
internal fun PlaybackPagesHost(
    viewModel: PlaybackSettingsViewModel = hiltViewModel(),
    content: @Composable (PlaybackPagesState) -> Unit
) {
    val playerSettings by viewModel.playerSettings.collectAsStateWithLifecycle(initialValue = PlayerSettings())
    val transparentLetterbox by viewModel.transparentLetterbox.collectAsStateWithLifecycle(initialValue = false)
    val zeroDoviLevel5 by viewModel.zeroDoviLevel5.collectAsStateWithLifecycle(initialValue = false)
    val releaseDecoderOnBackground by viewModel.releaseDecoderOnBackground.collectAsStateWithLifecycle(initialValue = false)
    val torrentSettings by viewModel.torrentSettingsFlow.collectAsStateWithLifecycle(initialValue = TorrentSettingsData())
    val torrentCacheState by viewModel.torrentCacheState.collectAsStateWithLifecycle()
    val torrentState by viewModel.torrentState.collectAsStateWithLifecycle()
    var torrentCacheClearResult by remember { mutableStateOf<TorrentCacheClearResult?>(null) }
    var torrentCacheClearFailed by remember { mutableStateOf(false) }
    val torrentCacheClearAvailable = torrentState !is TorrentState.Connecting &&
        torrentState !is TorrentState.Streaming &&
        !torrentCacheState.isClearing
    val p2p = P2pSettingsUi(
        enabled = torrentSettings.p2pEnabled,
        hideStats = torrentSettings.hideTorrentStats,
        profile = torrentSettings.torrentProfile,
        cacheSize = torrentSettings.cacheSize,
        cacheSummary = torrentCacheSummary(
            cacheState = torrentCacheState,
            clearAvailable = torrentCacheClearAvailable,
            clearResult = torrentCacheClearResult,
            clearFailed = torrentCacheClearFailed
        ),
        cacheClearEnabled = torrentCacheClearAvailable
    )
    val installedAddonNames by viewModel.installedAddonNames.collectAsStateWithLifecycle(initialValue = emptyList())
    val enabledPluginNames by viewModel.enabledPluginNames.collectAsStateWithLifecycle(initialValue = emptyList())
    val coroutineScope = rememberCoroutineScope()
    var openDialog by remember { mutableStateOf<PlaybackDialog?>(null) }
    var memoryUsageTrigger by remember { mutableIntStateOf(0) }
    var showMemoryUsage by remember { mutableStateOf(false) }
    val onUpdate: PlaybackSettingsUpdate = remember(viewModel, coroutineScope) {
        { block -> coroutineScope.launch { viewModel.block() } }
    }

    LaunchedEffect(memoryUsageTrigger) {
        if (memoryUsageTrigger == 0) return@LaunchedEffect
        showMemoryUsage = true
        delay(2200)
        showMemoryUsage = false
    }

    val state = PlaybackPagesState(
        playerSettings = playerSettings,
        p2p = p2p,
        transparentLetterbox = transparentLetterbox,
        zeroDoviLevel5 = zeroDoviLevel5,
        releaseDecoderOnBackground = releaseDecoderOnBackground,
        onUpdate = onUpdate,
        onOpenDialog = { openDialog = it },
        onMemorySettingChanged = { memoryUsageTrigger++ },
        onClearTorrentCache = {
            torrentCacheClearResult = null
            torrentCacheClearFailed = false
            coroutineScope.launch {
                runCatching { viewModel.clearTorrentCache() }
                    .onSuccess { torrentCacheClearResult = it }
                    .onFailure { torrentCacheClearFailed = true }
            }
        }
    )

    Box(modifier = Modifier.fillMaxSize()) {
        content(state)
        AnimatedVisibility(
            visible = showMemoryUsage && (
                playerSettings.bufferEngineEnabled ||
                    playerSettings.parallelNetworkEnabled ||
                    playerSettings.nuvioPerformanceModeEnabled
                ),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp)
        ) {
            PlaybackMemoryUsageCard(settings = playerSettings)
        }
    }

    PlaybackSettingsDialogs(
        dialog = openDialog,
        settings = playerSettings,
        p2p = p2p,
        installedAddonNames = installedAddonNames,
        enabledPluginNames = enabledPluginNames,
        onUpdate = onUpdate,
        onDismiss = { openDialog = null }
    )
}
