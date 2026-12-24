@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.stream

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.ui.platform.LocalWindowInfo
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.kai.rememberStreamAdvice
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.KaiStreamRowsLoading
import com.nuvio.tv.ui.kai.KaiStreamRow
import com.nuvio.tv.ui.kai.KaiStreamOriginal
import com.nuvio.tv.ui.kai.KaiStreamAdvice
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.KaiOption
import com.nuvio.tv.ui.kai.KaiLogo
import com.nuvio.tv.ui.kai.KaiBackdrop
import com.nuvio.tv.ui.util.towardEnd
import com.nuvio.tv.ui.util.isRtlLayout
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import android.view.KeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import com.nuvio.tv.core.party.PartySource
import com.nuvio.tv.core.party.matches
import com.nuvio.tv.ui.util.directedFor
import com.nuvio.tv.ui.util.localizeEpisodeTitle
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.build.AppFeaturePolicy
import com.nuvio.tv.core.streams.StreamBadgePlacement
import com.nuvio.tv.core.streams.StreamBadgeSettings
import com.nuvio.tv.data.local.PlayerPreference
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.ui.components.SourceChipItem
import com.nuvio.tv.ui.components.SourceChipStatus
import com.nuvio.tv.ui.components.P2pConsentDialog
import com.nuvio.tv.ui.components.RewatchPromptOverlay
import com.nuvio.tv.ui.screens.player.LoadingOverlay
import com.nuvio.tv.ui.screens.player.AddonFilterChips
import com.nuvio.tv.ui.screens.player.focusChip
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.navigation.sourceSelectionRestoreTarget
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay as coroutineDelay
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch as coroutineLaunch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import android.util.Log


@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun StreamScreen(
    viewModel: StreamScreenViewModel = hiltViewModel(),
    startFromBeginning: Boolean = false,
    restoreSourceSelection: Boolean = false,
    onSourceSelectionRestoreHandled: () -> Unit = {},
    onBackPress: () -> Unit,
    onStreamSelected: (StreamPlaybackInfo) -> Unit,
    onAutoPlayResolved: (StreamPlaybackInfo) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val watchProgress by viewModel.watchProgress.collectAsStateWithLifecycle()
    val resumeProgress = streamResumeProgress(watchProgress, startFromBeginning)
    val resumePositionMs = resumeProgress?.position?.takeIf { it > 0L }
    val resumePercent = resumeProgress?.progressPercentage?.takeIf { it > 0f }
    val resumeTime = when {
        resumePositionMs != null -> com.nuvio.tv.ui.screens.detail.formatPlaybackTime(resumePositionMs)
        resumePercent != null -> "${(resumePercent * 100).toInt()} %"
        else -> null
    }
    val sharedStream by viewModel.sharedStream.collectAsStateWithLifecycle()
    val partySource by viewModel.partySource.collectAsStateWithLifecycle()
    val playerPreference by viewModel.playerPreference.collectAsStateWithLifecycle(
        initialValue = null
    )
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    var focusedStreamIndex by rememberSaveable { mutableStateOf(0) }
    var restoreFocusedStream by rememberSaveable { mutableStateOf(false) }
    var pendingRestoreOnResume by rememberSaveable { mutableStateOf(false) }
    var showPasteLink by remember { mutableStateOf(false) }
    var showPlayerChoiceDialog by remember { mutableStateOf(false) }
    var pendingPlaybackInfo by remember { mutableStateOf<StreamPlaybackInfo?>(null) }
    var showP2pConsentDialog by remember { mutableStateOf(false) }
    var pendingTorrentPlaybackInfo by remember { mutableStateOf<StreamPlaybackInfo?>(null) }
    val p2pEnabled by viewModel.p2pEnabled.collectAsStateWithLifecycle(initialValue = false)
    val streamBadgeSettings by viewModel.streamBadgeSettings.collectAsStateWithLifecycle(
        initialValue = StreamBadgeSettings()
    )
    val scope = rememberCoroutineScope()

    /*
     * Host the question in this screen, beside the P2P consent dialog, instead of the activity
     * level overlay. The local host is what makes the dialog appear over the source list before the
     * player is navigated to; the activity host remains only as a fallback for questions raised
     * after this screen is gone.
     */
    DisposableEffect(viewModel.rewatchConsentRepository) {
        viewModel.rewatchConsentRepository.setLocalHostActive(true)
        onDispose {
            viewModel.rewatchConsentRepository.setLocalHostActive(false)
            if (viewModel.rewatchConsentRepository.question.value != null) {
                viewModel.rewatchConsentRepository.dismiss()
            }
        }
    }


    LaunchedEffect(restoreSourceSelection) {
        if (restoreSourceSelection) {
            pendingRestoreOnResume = false
            restoreFocusedStream = true
        }
    }

    fun launchExternalPlayer(playbackInfo: StreamPlaybackInfo) {
        val url = playbackInfo.url ?: if (playbackInfo.isTorrent) "torrent://${playbackInfo.infoHash}" else return
        scope.coroutineLaunch {
            viewModel.launchExternalPlayer(
                playbackInfo = playbackInfo,
                url = url,
                startFromBeginning = startFromBeginning,
                context = context
            )
        }
    }

    fun openExternalInBrowser(playbackInfo: StreamPlaybackInfo): Boolean {
        if (!playbackInfo.isExternal) return false
        val url = playbackInfo.url?.takeIf { it.isNotBlank() } ?: return false
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val openedInBrowser = runCatching {
            context.startActivity(browserIntent)
        }.isSuccess
        if (!openedInBrowser) {
            // The external player records the provider after its own launch succeeds.
            launchExternalPlayer(playbackInfo)
            return true
        }
        viewModel.rememberPlayedPlugin(playbackInfo.bingeGroup)
        return true
    }

    fun launchInternalPlayer(playbackInfo: StreamPlaybackInfo) {
        scope.coroutineLaunch {
            viewModel.onInternalPlayerLaunching(playbackInfo)
            onStreamSelected(playbackInfo)
        }
    }

    fun routePlayback(playbackInfo: StreamPlaybackInfo) {
        if (openExternalInBrowser(playbackInfo)) {
            return
        }
        val preference = if (playbackInfo.forcesInternalPlayer) PlayerPreference.INTERNAL else playerPreference ?: return
        if (playbackInfo.isTorrent && !p2pEnabled) {
            pendingTorrentPlaybackInfo = playbackInfo
            showP2pConsentDialog = true
            return
        }
        when (preference) {
            PlayerPreference.INTERNAL -> {
                launchInternalPlayer(playbackInfo = playbackInfo)
            }
            PlayerPreference.EXTERNAL -> {
                if (playbackInfo.url != null || playbackInfo.isTorrent) {
                    launchExternalPlayer(playbackInfo)
                }
            }
            PlayerPreference.ASK_EVERY_TIME -> {
                pendingPlaybackInfo = playbackInfo
                showPlayerChoiceDialog = true
            }
        }
    }

    fun routeAutoPlay(playbackInfo: StreamPlaybackInfo) {
        if (openExternalInBrowser(playbackInfo)) {
            viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
            return
        }
        // Always check P2P consent for torrents, even in direct auto-play flow
        if (playbackInfo.isTorrent && !p2pEnabled) {
            pendingTorrentPlaybackInfo = playbackInfo
            showP2pConsentDialog = true
            return
        }
        val preference = if (playbackInfo.forcesInternalPlayer) PlayerPreference.INTERNAL else playerPreference ?: return
        if (uiState.isDirectAutoPlayFlow) {
            // Respect player preference even in direct autoplay flow
            when (preference) {
                PlayerPreference.EXTERNAL -> {
                    val url = playbackInfo.url ?: if (playbackInfo.isTorrent) "torrent://${playbackInfo.infoHash}" else null
                    url?.let { urlString ->
                        scope.coroutineLaunch {
                            viewModel.launchExternalPlayer(
                                playbackInfo = playbackInfo,
                                url = urlString,
                                startFromBeginning = startFromBeginning,
                                autoLaunch = true,
                                context = context
                            )
                            // Delay pop so external player appears on top
                            coroutineDelay(1000)
                            viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
                            onBackPress()
                        }
                    }
                }
                PlayerPreference.ASK_EVERY_TIME -> {
                    pendingPlaybackInfo = playbackInfo
                    showPlayerChoiceDialog = true
                    viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
                }
                else -> {
                    scope.coroutineLaunch {
                        viewModel.onInternalPlayerLaunching(playbackInfo)
                        onAutoPlayResolved(playbackInfo)
                    }
                }
            }
            return
        } else {
            pendingRestoreOnResume = true
            routePlayback(playbackInfo)
            viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
        }
    }

    BackHandler {
        onBackPress()
    }

    LaunchedEffect(uiState.autoPlayStream) {
        val stream = uiState.autoPlayStream ?: return@LaunchedEffect
        // User aborted the auto-next chain that navigated here — don't auto-launch; show the list.
        if (viewModel.isAutoNextContinuationAborted()) {
            viewModel.consumeAbortedAutoNextContinuation()
            viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
            return@LaunchedEffect
        }
        val playbackInfo = viewModel.resolveAutoPlayStreamForPlayback(
            stream = stream,
            progressPercent = (resumePercent?.toDouble() ?: 0.0) * 100.0
        )
        if (playbackInfo == null) {
            viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
            return@LaunchedEffect
        }
        // Torrent streams have url == null but carry an infoHash; navigation
        // builds a torrent:// sentinel URL downstream.
        if (playbackInfo.url != null || (playbackInfo.isTorrent && playbackInfo.infoHash != null)) {
            viewModel.awaitStreamLinkCacheSave()
            routeAutoPlay(playbackInfo)
        }
    }

    LaunchedEffect(uiState.playbackErrorMessage) {
        val message = uiState.playbackErrorMessage ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        viewModel.onPlaybackErrorShown()
    }

    // Once streams are resolved, release the MainActivity auto-next loader so it doesn't
    // mask this screen (whether it auto-launches a player or shows the manual list).
    LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading) {
            viewModel.dismissExternalAutoNextOverlay(
                forceRelease = !uiState.isDirectAutoPlayFlow ||
                    playerPreference != PlayerPreference.EXTERNAL
            )
        }
    }

    LaunchedEffect(uiState.autoPlayPlaybackInfo) {
        val playbackInfo = uiState.autoPlayPlaybackInfo ?: return@LaunchedEffect
        // User aborted the auto-next chain that navigated here — don't auto-launch; show the list.
        if (viewModel.isAutoNextContinuationAborted()) {
            viewModel.consumeAbortedAutoNextContinuation()
            viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
            return@LaunchedEffect
        }
        if (playbackInfo.url != null || (playbackInfo.isTorrent && playbackInfo.infoHash != null)) {
            // Torrent cached links still need P2P consent
            if (playbackInfo.isTorrent && !p2pEnabled) {
                pendingTorrentPlaybackInfo = playbackInfo
                showP2pConsentDialog = true
                return@LaunchedEffect
            }
            // Cached last links do not pass through resolveStreamForPlayback, so ask here too.
            viewModel.preparePlayback(
                playbackInfo,
                (resumePercent?.toDouble() ?: 0.0) * 100.0
            )
            // Respect player preference for cached links too
            when (if (playbackInfo.forcesInternalPlayer) PlayerPreference.INTERNAL else playerPreference ?: return@LaunchedEffect) {
                PlayerPreference.EXTERNAL -> {
                    val url = playbackInfo.url ?: if (playbackInfo.isTorrent) "torrent://${playbackInfo.infoHash}" else null
                    url?.let { urlString ->
                        Log.d("StreamScreen", "autoPlayPlaybackInfo EXTERNAL: launching player, will pop after 800ms")
                        viewModel.launchExternalPlayer(
                            playbackInfo = playbackInfo,
                            url = urlString,
                            startFromBeginning = startFromBeginning,
                            autoLaunch = true,
                            context = context
                        )
                    }
                    // Delay pop so external player appears on top, keep overlay visible
                    coroutineDelay(1000)
                    Log.d("StreamScreen", "autoPlayPlaybackInfo EXTERNAL: popping now")
                    viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
                    onBackPress()
                }
                PlayerPreference.ASK_EVERY_TIME -> {
                    pendingPlaybackInfo = playbackInfo
                    showPlayerChoiceDialog = true
                    viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
                }
                else -> {
                    viewModel.onInternalPlayerLaunching(playbackInfo)
                    onAutoPlayResolved(playbackInfo)
                    viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                // Always dismiss overlay and stop tracking on resume
                // covers both ActivityResult path and fire-and-forget path.
                viewModel.stopExternalPlayerTracking()
                viewModel.onEvent(StreamScreenEvent.OnResume)
                if (pendingRestoreOnResume) {
                    restoreFocusedStream = true
                    pendingRestoreOnResume = false
                }
            } else if (event == Lifecycle.Event.ON_STOP) {
                // Backgrounded by the external player: playback behind it is healthy,
                // so the stuck-loader timeout must not treat it as stuck.
                viewModel.onHostStopped()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.abandonPendingUsenetPlayback()
        }
    }

    val showOverlay = uiState.showDirectAutoPlayOverlay || uiState.externalPlayerOverlayVisible

    fun playStream(stream: Stream) {
        val currentIndex = uiState.filteredStreams.indexOfFirst {
            it.url == stream.url &&
                it.infoHash == stream.infoHash &&
                it.ytId == stream.ytId &&
                it.serverTarget == stream.serverTarget &&
                it.addonName == stream.addonName
        }
        if (currentIndex >= 0) {
            focusedStreamIndex = currentIndex
        }
        scope.coroutineLaunch {
            val playbackInfo = viewModel.resolveStreamForPlayback(
                stream = stream,
                progressPercent = (resumePercent?.toDouble() ?: 0.0) * 100.0
            )
            if (playbackInfo != null) {
                viewModel.persistBingeGroupForStream(stream)
                pendingRestoreOnResume = true
                routePlayback(playbackInfo)
                viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        // Full screen backdrop
        StreamBackdrop(
            backdrop = uiState.backdrop ?: uiState.poster,
            isLoading = uiState.isLoading
        )

        if (!uiState.autoPlayDecided) {
            LoadingOverlay(
                visible = true,
                backdropUrl = uiState.backdrop ?: uiState.poster,
                logoUrl = uiState.logo,
                title = uiState.title,
                message = stringResource(R.string.stream_finding_source),
                modifier = Modifier.fillMaxSize()
            )
        } else if (showOverlay) {
            LoadingOverlay(
                visible = true,
                backdropUrl = uiState.backdrop ?: uiState.poster,
                logoUrl = uiState.logo,
                title = uiState.title,
                message = if (uiState.directAutoPlayMessage != null) {
                    uiState.directAutoPlayMessage
                } else {
                    null
                },
                progress = uiState.directAutoPlayProgress,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Content overlay
            Row(
                modifier = Modifier.fillMaxSize()
            ) {
                val advice = rememberStreamAdvice(uiState.filteredStreams, uiState.runtime)
                var streamInFocus by remember { mutableStateOf<Stream?>(null) }
                val startFocusRequester = remember { FocusRequester() }
                LeftContentSection(
                    title = uiState.title,
                    logo = uiState.logo,
                    isEpisode = uiState.isEpisode,
                    season = uiState.season,
                    episode = uiState.episode,
                    episodeName = uiState.episodeName,
                    runtime = uiState.runtime,
                    genres = uiState.genres,
                    year = uiState.year,
                    resumeTime = resumeTime,
                    focusedStream = streamInFocus,
                    canResume = uiState.filteredStreams.isNotEmpty(),
                    onResume = {
                        val stream = advice.best?.takeIf { best -> uiState.filteredStreams.any { it === best } }
                            ?: uiState.filteredStreams.firstOrNull()
                        if (stream != null) playStream(stream)
                    },
                    onPasteLink = { showPasteLink = true },
                    startFocusRequester = startFocusRequester,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                if (showPasteLink) {
                    val pastedName = stringResource(R.string.stream_paste_link_source)
                    PasteLinkDialog(
                        onLink = { link ->
                            showPasteLink = false
                            // A synthetic stream: it plays through the same path as a picked
                            // stream, so progress, subtitles and player choice stay the same.
                            val pasted = Stream(
                                name = pastedName,
                                title = null,
                                description = null,
                                url = link,
                                ytId = null,
                                infoHash = null,
                                fileIdx = null,
                                externalUrl = null,
                                behaviorHints = null,
                                addonName = pastedName,
                                addonLogo = null
                            )
                            scope.coroutineLaunch {
                                val playbackInfo = viewModel.resolveStreamForPlayback(
                                    stream = pasted,
                                    saveLastLink = false,
                                    progressPercent = (resumePercent?.toDouble() ?: 0.0) * 100.0
                                )
                                if (playbackInfo != null) {
                                    pendingRestoreOnResume = true
                                    routePlayback(playbackInfo)
                                    viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
                                }
                            }
                        },
                        onDismiss = { showPasteLink = false }
                    )
                }

                // Right side - Streams container
                RightStreamSection(
                    isLoading = uiState.isLoading,
                    advice = advice,
                    runtimeMinutes = uiState.runtime,
                    onStreamInFocus = { streamInFocus = it },
                    onLeaveToStart = { runCatching { startFocusRequester.requestFocus() } },
                    error = uiState.error,
                    streams = uiState.filteredStreams,
                    availableAddons = uiState.availableAddons,
                    sourceChips = uiState.sourceChips,
                    selectedAddonFilter = uiState.selectedAddonFilter,
                    showFileSizeBadges = streamBadgeSettings.showFileSizeBadges,
                    showAddonLogo = streamBadgeSettings.showAddonLogo,
                    badgePlacement = streamBadgeSettings.badgePlacement,
                    hasBadgeRules = streamBadgeSettings.rules.hasImport,
                    onAddonFilterSelected = { viewModel.onEvent(StreamScreenEvent.OnAddonFilterSelected(it)) },
                    onRefresh = { viewModel.onEvent(StreamScreenEvent.OnRefresh) },
                    sharedStream = sharedStream,
                    partySource = partySource,
                    onSharedStreamSelected = { stream ->
                        scope.coroutineLaunch {
                            val playbackInfo = viewModel.resolveStreamForPlayback(
                                stream = stream,
                                saveLastLink = false,
                                progressPercent = (resumePercent?.toDouble() ?: 0.0) * 100.0
                            )
                            if (playbackInfo != null) {
                                pendingRestoreOnResume = true
                                routePlayback(playbackInfo)
                                viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
                            }
                        }
                    },
                    onStreamSelected = { stream -> playStream(stream) },
                    focusedStreamIndex = focusedStreamIndex,
                    shouldRestoreFocusedStream = restoreFocusedStream,
                    onRestoreFocusedStreamHandled = {
                        restoreFocusedStream = false
                        if (restoreSourceSelection) {
                            onSourceSelectionRestoreHandled()
                        }
                    },
                    onRetry = { viewModel.onEvent(StreamScreenEvent.OnRetry) },
                    onExpandStreams = { viewModel.expandFilteredStreamsIfNeeded() },
                    modifier = Modifier
                        .width(528.dp)
                        .fillMaxHeight()
                )
            }
        }

        RewatchPromptOverlay(
            repository = viewModel.rewatchConsentRepository,
            isLocalHost = true
        )

        // Player choice dialog for "Ask every time" preference
        if (showPlayerChoiceDialog && pendingPlaybackInfo != null) {
            PlayerChoiceDialog(
                onInternalSelected = {
                    showPlayerChoiceDialog = false
                    pendingPlaybackInfo?.let { launchInternalPlayer(it) }
                    pendingPlaybackInfo = null
                },
                onExternalSelected = {
                    showPlayerChoiceDialog = false
                    pendingPlaybackInfo?.let { info ->
                        if (info.url != null || info.isTorrent) {
                            launchExternalPlayer(info)
                        }
                    }
                    pendingPlaybackInfo = null
                },
                onDismiss = {
                    viewModel.abandonPendingUsenetPlayback()
                    showPlayerChoiceDialog = false
                    pendingPlaybackInfo = null
                }
            )
        }

        if (showP2pConsentDialog && pendingTorrentPlaybackInfo != null) {
            if (!AppFeaturePolicy.torrentEnabled) {
                LaunchedEffect(Unit) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.p2p_unavailable_edition),
                        Toast.LENGTH_LONG
                    ).show()
                    showP2pConsentDialog = false
                    pendingTorrentPlaybackInfo = null
                    viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
                }
            } else {
                P2pConsentDialog(
                    onEnableP2p = {
                        viewModel.enableP2p()
                        showP2pConsentDialog = false
                        val info = pendingTorrentPlaybackInfo!!
                        pendingTorrentPlaybackInfo = null
                        routePlayback(info)
                    },
                    onDismiss = {
                        showP2pConsentDialog = false
                        pendingTorrentPlaybackInfo = null
                        // Cancelled P2P consent — fall back to manual stream selection
                        viewModel.onEvent(StreamScreenEvent.OnAutoPlayConsumed)
                    }
                )
            }
        }

    }
}

/** The artwork over the whole screen, a little more veiled than in Home: the sources go on it. */
@Composable
internal fun StreamBackdrop(
    backdrop: String?,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    val size = LocalWindowInfo.current.containerSize
    val cover = animateFloatAsState(
        targetValue = if (isLoading) 0.16f else 0.34f,
        animationSpec = tween(500),
        label = "streamCover"
    )
    KaiBackdrop(
        url = { backdrop },
        widthPx = size.width.coerceAtLeast(1),
        heightPx = size.height.coerceAtLeast(1),
        cover = { cover.value },
        modifier = modifier.fillMaxSize()
    )
}

/** What is about to be watched, at the bottom, and above it the text of the source in focus. */
@Composable
internal fun LeftContentSection(
    title: String,
    logo: String?,
    isEpisode: Boolean,
    season: Int?,
    episode: Int?,
    episodeName: String?,
    runtime: Int?,
    genres: String?,
    year: String?,
    resumeTime: String?,
    focusedStream: Stream?,
    canResume: Boolean,
    onResume: () -> Unit,
    onPasteLink: () -> Unit,
    startFocusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ink = kaiInk()
    val length = runtime?.takeIf { it > 0 }?.let {
        if (it >= 60) "${it / 60} h" + (if (it % 60 > 0) " ${it % 60} min" else "") else "$it min"
    }
    val heading = if (isEpisode && episode != null) {
        listOfNotNull("Episodio $episode", episodeName?.localizeEpisodeTitle(context)?.takeIf { it.isNotBlank() })
            .joinToString(". ")
    } else {
        null
    }
    val facts = listOfNotNull(
        season?.takeIf { isEpisode && it > 0 }?.let { "Temporada $it" },
        year?.takeIf { !isEpisode && it.isNotBlank() },
        genres?.takeIf { !isEpisode && it.isNotBlank() }?.split(", ", " • ")?.take(2)?.joinToString(", "),
        length,
        resumeTime?.let { "te quedaste en $it" }
    )
    Box(modifier = modifier.padding(start = 36.dp, top = 30.dp, bottom = 34.dp, end = 12.dp)) {
        KaiStreamOriginal(
            stream = focusedStream,
            maxLines = 7,
            modifier = Modifier.align(Alignment.TopStart).widthIn(max = 340.dp)
        )
        Column(modifier = Modifier.align(Alignment.BottomStart)) {
            KaiLogo(
                url = logo,
                title = title,
                ink = ink,
                maxWidth = 330.dp,
                maxHeight = 116.dp,
                titleStyle = MaterialTheme.typography.displaySmall.copy(
                    fontSize = if (title.length > 26) 30.sp else 40.sp
                ),
                modifier = Modifier.width(330.dp).height(116.dp)
            )
            if (heading != null) {
                Text(
                    text = heading,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 13.dp).widthIn(max = 380.dp)
                )
            }
            if (facts.isNotEmpty()) {
                Text(
                    text = facts.joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = ink.copy(alpha = 0.84f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = if (heading != null) 4.dp else 13.dp).widthIn(max = 380.dp)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 15.dp)
            ) {
                if (resumeTime != null) {
                    KaiPill(
                        text = "Reanudar $resumeTime",
                        icon = Icons.Rounded.Schedule,
                        onClick = onResume,
                        enabled = canResume,
                        height = 38.dp,
                        fontSize = 13.5.sp,
                        modifier = Modifier.focusRequester(startFocusRequester)
                    )
                }
                KaiPill(
                    text = "Pegar enlace",
                    icon = Icons.Rounded.Link,
                    onClick = onPasteLink,
                    height = 38.dp,
                    fontSize = 13.5.sp,
                    modifier = if (resumeTime == null) Modifier.focusRequester(startFocusRequester) else Modifier
                )
            }
        }
    }
}


@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun RightStreamSection(
    isLoading: Boolean,
    advice: KaiStreamAdvice,
    runtimeMinutes: Int?,
    onStreamInFocus: (Stream) -> Unit,
    onLeaveToStart: () -> Unit,
    error: String?,
    streams: List<Stream>,
    availableAddons: List<String>,
    sourceChips: List<SourceChipItem>,
    selectedAddonFilter: String?,
    showFileSizeBadges: Boolean,
    showAddonLogo: Boolean,
    badgePlacement: StreamBadgePlacement,
    hasBadgeRules: Boolean = false,
    onAddonFilterSelected: (String?) -> Unit,
    onRefresh: () -> Unit,
    sharedStream: SharedStream?,
    partySource: PartySource?,
    onSharedStreamSelected: (Stream) -> Unit,
    onStreamSelected: (Stream) -> Unit,
    focusedStreamIndex: Int,
    shouldRestoreFocusedStream: Boolean,
    onRestoreFocusedStreamHandled: () -> Unit,
    onRetry: () -> Unit,
    onExpandStreams: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isRtl = isRtlLayout()
    var enter by remember { mutableStateOf(false) }
    var firstStreamFocusRequestId by remember { mutableStateOf(0) }
    var listHasFocus by remember { mutableStateOf(false) }
    var focusedStreamKeyInList by remember { mutableStateOf<String?>(null) }
    var userMovedFromFirstResult by remember { mutableStateOf(shouldRestoreFocusedStream) }
    var firstResultFocusAssigned by remember { mutableStateOf(shouldRestoreFocusedStream) }
    val scope = rememberCoroutineScope()
    var focusJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val orderedAddonNames = remember(availableAddons, sourceChips) {
        buildList {
            addAll(availableAddons)
            sourceChips.forEach { if (it.name !in this) add(it.name) }
        }
    }
    val firstStreamKey = streams.firstOrNull()?.stableKey(0)
    val refreshFocusRequester = remember { FocusRequester() }
    val allFocusRequester = remember { FocusRequester() }
    val addonFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val chipFocusRequesters = remember(orderedAddonNames) {
        // Remove stale entries for addons that no longer exist
        addonFocusRequesters.keys.retainAll(orderedAddonNames.toSet())
        buildList {
            add(refreshFocusRequester)
            add(allFocusRequester)
            orderedAddonNames.forEach { addon ->
                add(addonFocusRequesters.getOrPut(addon) { FocusRequester() })
            }
        }
    }
    val chipListState = rememberLazyListState()
    fun onAddonFilterSelectedGuarded(addon: String?) {
        userMovedFromFirstResult = true
        val targetRequester = if (addon == null) {
            chipFocusRequesters.getOrNull(1)
        } else {
            addonFocusRequesters[addon]
        }
        focusJob?.cancel()
        // Focus the chip before the results change: once the focused card is gone,
        // Compose would otherwise park focus on another chip first.
        focusJob = scope.coroutineLaunch(start = CoroutineStart.UNDISPATCHED) {
            chipListState.focusChip(chipFocusRequesters.indexOf(targetRequester), chipFocusRequesters)
        }
        onAddonFilterSelected(addon)
    }

    LaunchedEffect(Unit) {
        enter = true
    }
    LaunchedEffect(shouldRestoreFocusedStream) {
        if (shouldRestoreFocusedStream) {
            userMovedFromFirstResult = true
        }
    }
    LaunchedEffect(isLoading, firstStreamKey, userMovedFromFirstResult, firstResultFocusAssigned) {
        if (!isLoading && firstStreamKey != null && !userMovedFromFirstResult && !firstResultFocusAssigned) {
            firstResultFocusAssigned = true
            firstStreamFocusRequestId += 1
        }
    }
    var trackedFirstStreamKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(firstStreamKey, selectedAddonFilter, listHasFocus) {
        if (selectedAddonFilter != null) {
            trackedFirstStreamKey = firstStreamKey
            return@LaunchedEffect
        }
        val focusWasOnFirst = trackedFirstStreamKey != null &&
            focusedStreamKeyInList == trackedFirstStreamKey
        if (firstStreamKey != null && trackedFirstStreamKey != null &&
            firstStreamKey != trackedFirstStreamKey &&
            listHasFocus && focusWasOnFirst
        ) {
            firstStreamFocusRequestId += 1
        }
        trackedFirstStreamKey = firstStreamKey
    }
    fun requestChipFocus(index: Int) {
        if (index !in chipFocusRequesters.indices) return
        userMovedFromFirstResult = true
        focusJob?.cancel()
        focusJob = scope.coroutineLaunch {
            withFrameNanos { }
            chipListState.focusChip(index, chipFocusRequesters)
        }
    }

    // With nothing to choose, the focus rests on the button that pastes a link.
    val nothingFound = !isLoading && sharedStream == null && streams.isEmpty() &&
        sourceChips.none { it.status == SourceChipStatus.LOADING }
    LaunchedEffect(nothingFound) {
        if (!nothingFound) return@LaunchedEffect
        kotlinx.coroutines.delay(400)
        onLeaveToStart()
    }

    Column(modifier = modifier.padding(top = 24.dp, end = 24.dp)) {
        androidx.compose.animation.AnimatedVisibility(
            visible = enter,
            enter = fadeIn(animationSpec = tween(260)) +
                slideInHorizontally(
                    animationSpec = tween(300, easing = com.nuvio.tv.ui.kai.KaiEaseOut),
                    initialOffsetX = { fullWidth -> (fullWidth * 0.05f).toInt().towardEnd(isRtl) }
                ),
            exit = fadeOut(animationSpec = tween(120))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.height(46.dp).padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Fuentes",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                        color = kaiInk(),
                        modifier = Modifier.padding(end = 14.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = sourceChips.isNotEmpty() || (!isLoading && availableAddons.isNotEmpty()),
                            enter = fadeIn(animationSpec = tween(300)),
                            exit = fadeOut(animationSpec = tween(300))
                        ) {
                            AddonFilterChips(
                                addons = availableAddons,
                                sourceChips = sourceChips,
                                selectedAddon = selectedAddonFilter,
                                isStillFetching = sourceChips.any { it.status == SourceChipStatus.LOADING },
                                onRefresh = {
                                    userMovedFromFirstResult = false
                                    firstResultFocusAssigned = false
                                    onRefresh()
                                },
                                onAddonSelected = { onAddonFilterSelected(it) },
                                externalFocusRequesters = chipFocusRequesters,
                                externalOrderedNames = orderedAddonNames,
                                chipListState = chipListState,
                                alignment = Alignment.End,
                                modifier = Modifier.fillMaxWidth(),
                                debugTag = "StreamScreen"
                            )
                        }
                    }
                }

                // Streams / loading / error / empty
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        sharedStream == null && isLoading -> {
                            KaiStreamRowsLoading(
                                Modifier.align(Alignment.TopCenter).padding(horizontal = 12.dp, vertical = 10.dp),
                                count = 6
                            )
                        }
                        sharedStream == null && error != null -> {
                            ErrorState(
                                message = error,
                                onRetry = onRetry
                            )
                        }
                        sharedStream == null && streams.isEmpty() -> {
                            EmptyState()
                        }
                        else -> {
                            StreamsList(
                                streams = streams,
                                sharedStream = sharedStream,
                                partySource = partySource,
                                onSharedStreamSelected = onSharedStreamSelected,
                                onStreamSelected = onStreamSelected,
                                focusedStreamIndex = focusedStreamIndex,
                                shouldRestoreFocusedStream = shouldRestoreFocusedStream,
                                onRestoreFocusedStreamHandled = onRestoreFocusedStreamHandled,
                                firstStreamFocusRequestId = firstStreamFocusRequestId,
                                availableAddons = availableAddons,
                                selectedAddonFilter = selectedAddonFilter,
                                showFileSizeBadges = showFileSizeBadges,
                                showAddonLogo = showAddonLogo,
                                badgePlacement = badgePlacement,
                                hasBadgeRules = hasBadgeRules,
                                advice = advice,
                                runtimeMinutes = runtimeMinutes,
                                onStreamInFocus = onStreamInFocus,
                                onLeaveToStart = onLeaveToStart,
                                onAddonFilterSelected = { onAddonFilterSelectedGuarded(it) },
                                orderedAddonNames = orderedAddonNames,
                                onRequestChipFocus = { requestChipFocus(it) },
                                onUserNavigatedFromFirstResult = {
                                    userMovedFromFirstResult = true
                                },
                                onFocusedStreamKeyChanged = { focusedStreamKeyInList = it },
                                onFocusChanged = { listHasFocus = it },
                                onExpandStreams = onExpandStreams
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(NuvioTheme.spacing.xxl)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = kaiInk(),
            textAlign = TextAlign.Center
        )
        KaiPill(text = "Intentar otra vez", onClick = onRetry, height = 38.dp, fontSize = 13.5.sp)
    }
}

@Composable
private fun EmptyState() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(NuvioTheme.spacing.xxl)
    ) {
        Text(
            text = "Ningún complemento encontró fuentes",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = kaiInk(),
            textAlign = TextAlign.Center
        )
        Text(
            text = "Prueba con otro complemento, o pega el enlace de un video.",
            style = MaterialTheme.typography.bodyMedium,
            color = kaiInk().copy(alpha = 0.76f),
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun StreamsList(
    streams: List<Stream>,
    sharedStream: SharedStream?,
    partySource: PartySource?,
    onSharedStreamSelected: (Stream) -> Unit,
    onStreamSelected: (Stream) -> Unit,
    focusedStreamIndex: Int = 0,
    shouldRestoreFocusedStream: Boolean = false,
    onRestoreFocusedStreamHandled: () -> Unit = {},
    firstStreamFocusRequestId: Int = 0,
    availableAddons: List<String> = emptyList(),
    selectedAddonFilter: String? = null,
    showFileSizeBadges: Boolean = true,
    showAddonLogo: Boolean = true,
    badgePlacement: StreamBadgePlacement = StreamBadgePlacement.BOTTOM,
    hasBadgeRules: Boolean = false,
    advice: KaiStreamAdvice = KaiStreamAdvice.None,
    runtimeMinutes: Int? = null,
    onStreamInFocus: (Stream) -> Unit = {},
    onLeaveToStart: () -> Unit = {},
    onAddonFilterSelected: (String?) -> Unit = {},
    orderedAddonNames: List<String> = emptyList(),
    onRequestChipFocus: (Int) -> Unit = {},
    onUserNavigatedFromFirstResult: () -> Unit = {},
    onFocusedStreamKeyChanged: (String?) -> Unit = {},
    onFocusChanged: (Boolean) -> Unit = {},
    onExpandStreams: () -> Unit = {}
) {
    val isRtl = isRtlLayout()
    val lastKeyRepeatDispatchRef = remember { java.util.concurrent.atomic.AtomicLong(0L) }
    val restoreFocusRequester = remember { FocusRequester() }
    val streamListState = rememberLazyListState()
    val streamKeys = remember(streams) {
        val seen = mutableMapOf<String, Int>()
        streams.map { stream ->
            val base = stream.stableKey(0)
            val occurrence = seen.getOrDefault(base, 0)
            seen[base] = occurrence + 1
            stream.stableKey(occurrence)
        }
    }
    val firstStreamKey = streamKeys.firstOrNull()
    val streamFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    remember(streamKeys) {
        val validKeys = streamKeys.toHashSet()
        streamFocusRequesters.keys.retainAll(validKeys)
    }
    var firstCardHasFocus by remember(firstStreamKey) { mutableStateOf(false) }
    val sharedFocusRequester = remember { FocusRequester() }
    var sharedCardHasFocus by remember { mutableStateOf(false) }
    val partySourceLabel = stringResource(R.string.party_source)

    var focusedStreamKey by remember { mutableStateOf<String?>(null) }
    val prevStreamKeysRef = remember { mutableStateOf(streamKeys) }

    LaunchedEffect(streamKeys) {
        val prevKeys = prevStreamKeysRef.value
        prevStreamKeysRef.value = streamKeys
        val key = focusedStreamKey
        if (key != null && prevKeys !== streamKeys) {
            val oldIndex = prevKeys.indexOf(key)
            val newIndex = streamKeys.indexOf(key)
            if (oldIndex >= 0 && newIndex >= 0 && oldIndex != newIndex && oldIndex > 0) {
                val shift = newIndex - oldIndex
                val correctedFirst = (streamListState.firstVisibleItemIndex + shift)
                    .coerceIn(0, (streamKeys.size - 1).coerceAtLeast(0))
                try {
                    streamListState.scrollToItem(correctedFirst, streamListState.firstVisibleItemScrollOffset)
                } catch (_: Exception) { }
                withFrameNanos { }
                runCatching { streamFocusRequesters[key]?.requestFocus() }
            }
        }
    }

    // Reset scroll position to the top when the addon filter changes (#2538).
    LaunchedEffect(selectedAddonFilter) {
        streamListState.scrollToItem(0)
    }

    LaunchedEffect(firstStreamFocusRequestId) {
        val requestedKey = firstStreamKey
        if (firstStreamFocusRequestId <= 0 || requestedKey == null) return@LaunchedEffect
        streamListState.scrollToItem(0)
        repeat(30) {
            withFrameNanos { }
            if (firstCardHasFocus || sharedCardHasFocus) return@LaunchedEffect
            runCatching {
                if (sharedStream != null) sharedFocusRequester.requestFocus()
                else streamFocusRequesters.getValue(requestedKey).requestFocus()
            }
        }
    }

    val sharedStreamUrl = sharedStream?.stream?.url
    LaunchedEffect(sharedStreamUrl) {
        if (sharedStreamUrl == null || shouldRestoreFocusedStream) return@LaunchedEffect
        streamListState.scrollToItem(0)
        repeat(30) {
            withFrameNanos { }
            if (sharedCardHasFocus) return@LaunchedEffect
            runCatching { sharedFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(shouldRestoreFocusedStream, focusedStreamIndex, streams.size) {
        if (!shouldRestoreFocusedStream) return@LaunchedEffect
        val targetIndex = sourceSelectionRestoreTarget(focusedStreamIndex, streams.size)
        if (targetIndex == null) {
            onRestoreFocusedStreamHandled()
            return@LaunchedEffect
        }
        repeat(2) { withFrameNanos { } }
        try {
            streamListState.scrollToItem(targetIndex)
            withFrameNanos { }
            restoreFocusRequester.requestFocus()
        } catch (_: Exception) {
        }
        onRestoreFocusedStreamHandled()
    }

    // Load more streams when scrolling near the bottom of the current page. Read through
    // snapshotFlow, not in composition: the last visible index changes on every row the focus
    // moves through, and observing it here would recompose the whole list each time.
    LaunchedEffect(streamListState, streams.size) {
        androidx.compose.runtime.snapshotFlow {
            streamListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        }.collect { lastVisibleIndex ->
            if (lastVisibleIndex >= streams.size - 20) onExpandStreams()
        }
    }

    LazyColumn(
        state = streamListState,
        modifier = Modifier
            .fillMaxSize()
            .onFocusChanged { onFocusChanged(it.hasFocus) }
            .onKeyEvent { event ->
                if (event.nativeKeyEvent.action != KeyEvent.ACTION_DOWN) return@onKeyEvent false

                // Throttle rapid key repeats (long-press)
                if (event.nativeKeyEvent.repeatCount > 0) {
                    val now = android.os.SystemClock.uptimeMillis()
                    if (now - lastKeyRepeatDispatchRef.get() < 112L) return@onKeyEvent true
                    lastKeyRepeatDispatchRef.set(now)
                }
                if (event.key == Key.DirectionDown) {
                    onUserNavigatedFromFirstResult()
                }
                val allOptions = listOf<String?>(null) + orderedAddonNames
                val currentIdx = allOptions.indexOf(selectedAddonFilter)
                when (event.key) {
                    Key.DirectionLeft -> {
                        if (isRtl) {
                            if (currentIdx < allOptions.lastIndex) { onAddonFilterSelected(allOptions[currentIdx + 1]); true } else true
                        } else {
                            // Before the first filter are the buttons of the title.
                            if (currentIdx > 0) onAddonFilterSelected(allOptions[currentIdx - 1]) else onLeaveToStart()
                            true
                        }
                    }
                    Key.DirectionRight -> {
                        if (isRtl) {
                            if (currentIdx > 0) { onAddonFilterSelected(allOptions[currentIdx - 1]); true }
                            else { true }
                        } else {
                            if (currentIdx < allOptions.lastIndex) { onAddonFilterSelected(allOptions[currentIdx + 1]); true } else true
                        }
                    }
                    else -> false
                }
            },
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 34.dp)
    ) {
        sharedStream?.let { shared ->
            item(key = "party_shared_stream") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StreamProviderHeader(streamProviderHeader(shared.stream))
                    KaiStreamRow(
                        stream = shared.stream,
                        onClick = { onSharedStreamSelected(shared.stream) },
                        runtimeMinutes = runtimeMinutes,
                        limits = advice.limits,
                        mark = "La comparte ${shared.hostName}",
                        showSize = showFileSizeBadges,
                        showAddon = showAddonLogo,
                        badgesOnTop = badgePlacement == StreamBadgePlacement.TOP,
                        focusRequester = sharedFocusRequester,
                        onFocus = { focused ->
                            sharedCardHasFocus = focused
                            if (focused) onStreamInFocus(shared.stream)
                        },
                        onUpKey = {
                            val idx = if (selectedAddonFilter == null) 1
                                      else orderedAddonNames.indexOf(selectedAddonFilter) + 2
                            onRequestChipFocus(idx)
                        }
                    )
                }
            }
        }
        itemsIndexed(streams, key = { index, _ ->
            streamKeys[index]
        }) { index, stream ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StreamProviderHeader(streamProviderHeader(stream, streams.getOrNull(index - 1)))
                KaiStreamRow(
                    stream = stream,
                    onClick = { onStreamSelected(stream) },
                    runtimeMinutes = runtimeMinutes,
                    limits = advice.limits,
                    mark = when {
                        partySource?.matches(stream) == true -> partySourceLabel
                        advice.best === stream -> "La mejor para tu TV"
                        else -> null
                    },
                    showSize = showFileSizeBadges,
                    showAddon = showAddonLogo,
                    badgesOnTop = badgePlacement == StreamBadgePlacement.TOP,
                    badgeSpace = hasBadgeRules,
                    focusRequester = when {
                        shouldRestoreFocusedStream && index == focusedStreamIndex.coerceIn(0, (streams.lastIndex).coerceAtLeast(0)) -> restoreFocusRequester
                        else -> streamFocusRequesters.getOrPut(streamKeys[index]) { FocusRequester() }
                    },
                    onFocus = { focused ->
                        if (focused) {
                            focusedStreamKey = streamKeys.getOrNull(index)
                            onFocusedStreamKeyChanged(focusedStreamKey)
                            onStreamInFocus(stream)
                        }
                        if (index == 0) {
                            firstCardHasFocus = focused
                        }
                    },
                    onUpKey = if (index == 0 && sharedStream == null) {{
                        val idx = if (selectedAddonFilter == null) 1
                                  else orderedAddonNames.indexOf(selectedAddonFilter) + 2
                        onRequestChipFocus(idx)
                    }} else null
                )
            }
        }
    }
}

@Composable
private fun StreamProviderHeader(sourceName: String?) {
    sourceName?.let { sourceName ->
        Text(
            text = sourceName,
            modifier = Modifier.padding(start = 6.dp, top = 4.dp),
            style = MaterialTheme.typography.labelMedium.directedFor(sourceName),
            color = kaiInk().copy(alpha = 0.7f)
        )
    }
}

/** Which player opens the video, when the user asked to choose every time. */
@Composable
internal fun PlayerChoiceDialog(
    onInternalSelected: () -> Unit,
    onExternalSelected: () -> Unit,
    onDismiss: () -> Unit
) {
    val firstFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocusRequester.requestFocus() } }
    NuvioDialog(
        onDismiss = onDismiss,
        title = "¿Con qué lo quieres ver?",
        titleTextAlign = TextAlign.Center,
        width = 470.dp,
        usePlatformDefaultWidth = false
    ) {
        KaiOption(
            name = "Reproductor de Nuvio",
            explanation = "Recuerda dónde te quedaste y usa tus subtítulos y tus letras.",
            onClick = onInternalSelected,
            modifier = Modifier.focusRequester(firstFocusRequester)
        )
        KaiOption(
            name = "Otra aplicación",
            explanation = "Lo abre con un reproductor que ya tengas instalado en la TV.",
            onClick = onExternalSelected
        )
    }
}

