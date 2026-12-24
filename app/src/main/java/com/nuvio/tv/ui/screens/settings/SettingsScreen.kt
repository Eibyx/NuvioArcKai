@file:OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)

package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.core.util.tr
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.BuildConfig
import com.nuvio.tv.core.build.AppFeaturePolicy
import com.nuvio.tv.domain.model.ExperienceMode
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.screens.party.PartyViewModel
import com.nuvio.tv.ui.util.isRtlLayout
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal class SettingsSectionSpec(val category: SettingsCategory, val title: String, val icon: ImageVector)

private const val SETTINGS_DETAIL_FOCUS_DELAY_MS = 120L
// The rail gets the same treatment as the options pane: bring the item into view, then keep
// asking for a short while as it settles.
private const val SETTINGS_RAIL_FOCUS_RETRY_WINDOW_MS = 900L

/**
 * Stands for "no attempt handed focus to the rail container". Attempts are numbered from one, so
 * this has to sit outside that range: at zero it matches the number the counter starts on, and the
 * first time the rail takes focus the mark reads as set and the restoration is skipped.
 */
private const val NO_RAIL_FALLBACK = -1L
private const val SETTINGS_TAB_FOCUS_SELECT_DELAY_MS = 140L

/** How long the options are asked to take the focus, once per frame, before moving by direction. */
private const val SETTINGS_DETAIL_FOCUS_RETRY_WINDOW_MS = 260

private sealed interface ExperienceModeLoadState {
    data object Loading : ExperienceModeLoadState
    data class Loaded(val mode: ExperienceMode?) : ExperienceModeLoadState
}

internal fun settingsSection(category: SettingsCategory): SettingsSectionSpec = when (category) {
    SettingsCategory.PROFILE -> SettingsSectionSpec(category, tr("Perfil", "Profile"), Icons.Outlined.Person)
    SettingsCategory.APPEARANCE -> SettingsSectionSpec(category, tr("Apariencia", "Appearance"), Icons.Outlined.Palette)
    SettingsCategory.HOME -> SettingsSectionSpec(category, tr("Inicio", "Home"), Icons.Outlined.Home)
    SettingsCategory.DETAILS -> SettingsSectionSpec(category, tr("Detalles", "Details"), Icons.Outlined.Description)
    SettingsCategory.PLAYBACK -> SettingsSectionSpec(category, tr("Reproducción", "Playback"), Icons.Outlined.PlayCircle)
    SettingsCategory.SUBTITLES -> SettingsSectionSpec(category, tr("Subtítulos y letras", "Subtitles and fonts"), Icons.Outlined.Subtitles)
    SettingsCategory.CLOUD -> SettingsSectionSpec(category, tr("TorBox y nube", "TorBox and cloud"), Icons.Outlined.Cloud)
    SettingsCategory.PHONE -> SettingsSectionSpec(category, tr("Mi celular", "My phone"), Icons.Outlined.PhoneAndroid)
    SettingsCategory.TRACKING -> SettingsSectionSpec(category, tr("AniList y Trakt", "AniList and Trakt"), Icons.Outlined.Sync)
    SettingsCategory.ADDONS -> SettingsSectionSpec(category, tr("Complementos", "Add-ons"), Icons.Outlined.Extension)
    SettingsCategory.NETWORK -> SettingsSectionSpec(category, tr("Red y memoria", "Network and memory"), Icons.Outlined.NetworkCheck)
    SettingsCategory.ABOUT -> SettingsSectionSpec(category, tr("Acerca de", "About"), Icons.Outlined.Info)
    SettingsCategory.DEBUG -> SettingsSectionSpec(category, tr("Pruebas", "Tests"), Icons.Outlined.BugReport)
}

@Composable
fun SettingsScreen(
    showBuiltInHeader: Boolean = true,
    onNavigateToAddons: () -> Unit = {},
    onNavigateToPlugins: () -> Unit = {},
    onNavigateToAuthQrSignIn: () -> Unit = {},
    onNavigateToManageProfiles: () -> Unit = {},
    onNavigateToSupportersContributors: () -> Unit = {},
    onNavigateToLicensesAttributions: () -> Unit = {},
    onNavigateToWatchParty: () -> Unit = {},
    profileViewModel: ProfileSettingsViewModel = hiltViewModel(),
    experienceModeViewModel: ExperienceModeSettingsViewModel = hiltViewModel(),
    partyViewModel: PartyViewModel = hiltViewModel()
) {
    val isPrimaryProfileActive by profileViewModel.isPrimaryProfileActive.collectAsStateWithLifecycle()
    val isWatchPartyAvailable by partyViewModel.party.available.collectAsStateWithLifecycle()
    val experienceModeState by remember(experienceModeViewModel) {
        experienceModeViewModel.mode.map<ExperienceMode?, ExperienceModeLoadState> {
            ExperienceModeLoadState.Loaded(it)
        }
    }.collectAsStateWithLifecycle(initialValue = ExperienceModeLoadState.Loading)
    val loadedExperienceMode = (experienceModeState as? ExperienceModeLoadState.Loaded)?.mode
    val experienceModeLoaded = experienceModeState is ExperienceModeLoadState.Loaded

    if (!experienceModeLoaded) {
        Box(Modifier.fillMaxSize())
        return
    }

    val isEssentialMode = loadedExperienceMode == ExperienceMode.ESSENTIAL

    val visibleSections = remember(isEssentialMode) {
        visibleSettingsCategories(isEssentialMode = isEssentialMode, isDebugBuild = BuildConfig.IS_DEBUG_BUILD)
            .map(::settingsSection)
    }

    val isRtl = isRtlLayout()
    var selectedCategory by rememberSaveable {
        mutableStateOf(
            visibleSections.firstOrNull()?.category ?: SettingsCategory.APPEARANCE
        )
    }
    val railFocusRequesters = remember(visibleSections) {
        visibleSections.associate { it.category to FocusRequester() }
    }
    val contentFocusRequesters = remember { SettingsCategory.entries.associateWith { FocusRequester() } }
    val railContainerFocusRequester = remember { FocusRequester() }
    var pendingContentFocusCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var pendingContentFocusRequestId by remember { mutableLongStateOf(0L) }
    // Saveable so it survives a trip out to one of the screens a category opens. The pane bounces
    // focus back to the rail whenever it gains focus while this is false, so a plain remember made
    // every return from those screens land on the rail rather than where the user had been.
    var allowDetailAutofocus by rememberSaveable { mutableStateOf(false) }
    var detailHasFocus by remember { mutableStateOf(false) }
    // The rail item that last had focus. Not the same as the selected category: an external
    // category such as tracking never becomes the selected one, and moving along the rail without
    // opening anything does not change it either. Saveable so returning from the sidebar, or from
    // a screen a category opened, comes back to the item the user left from.
    var railFocusCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val railFocusCategory = railFocusCategoryName
        ?.let { name -> SettingsCategory.entries.firstOrNull { it.name == name } }
        // The name surviving is not enough. Which categories the rail shows depends on the profile
        // and on essential mode, so the one that was left can be gone by the time it is returned
        // to. Restoring to it would spend the whole retry window on an item that is not there.
        ?.takeIf { category -> visibleSections.any { it.category == category } }
        ?: selectedCategory
    val railListState = rememberLazyListState()
    val railScope = rememberCoroutineScope()

    // The rail is a lazy list, so an item that has scrolled out of view has no attached requester
    // and cannot take focus. Bring it back into view first, then ask, retrying while it composes.
    // Without this, restoring to a scrolled out item silently failed and focus was left to the
    // geometric search, which is how coming back from the sidebar landed on the wrong item.
    var railHadFocus by remember { mutableStateOf(false) }
    var railFocusJob by remember { mutableStateOf<Job?>(null) }
    // The attempt whose fallback handed focus to the rail container, or 0. The container gaining
    // focus is what triggers a restoration, so without this the fallback asks for the same
    // unavailable item again instead of ending the attempt. Numbered rather than a flag so a
    // newer attempt cannot inherit an older one's mark.
    var railFallbackAttempt by remember { mutableLongStateOf(NO_RAIL_FALLBACK) }
    // The category an attempt is currently working towards, so that item can end the attempt when
    // it takes focus by any route. Only that item: cancelling on any other is how an earlier
    // version let the rail's own choice of child kill a restoration and drift away from the user.
    var railRestoringCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    // Identifies an attempt. Cancellation is cooperative, so a stopped attempt can still run as
    // far as its next suspension point, and without this its cleanup would clear state belonging
    // to the attempt that replaced it.
    var railFocusAttempt by remember { mutableLongStateOf(0L) }
    val focusRailCategory: (SettingsCategory) -> Unit = { category ->
        railFocusJob?.cancel()
        railFocusJob = null
        // Cleared here, not only by the attempt that set it. A cancelled attempt is forbidden from
        // clearing it once the number has moved on, and an attempt that lands straight away never
        // sets one, so without this a target could outlive every attempt behind it.
        railRestoringCategory = null
        railFocusAttempt += 1L
        val attempt = railFocusAttempt
        // Try straight away first, without a coroutine: a suspension point before the request
        // leaves a gap for the rail to settle on a child of its own, and that child then records
        // itself as the item to come back to.
        //
        // The rail's own focusRestorer covers the ordinary case, where the item being returned to
        // is still composed and is the one the rail last had focus on. This is for what it cannot
        // do: a target that is off screen and so has no node to restore to, and a target that is
        // not the child the rail last held, such as the category a Back press names. Only those
        // reach the scroll and retry below.
        val landed = railFocusRequesters[category]
            ?.let { runCatching { it.requestFocus() }.getOrDefault(false) } ?: false
        if (!landed) {
            // Set before launching, so the attempt advertises its target from the start.
            railRestoringCategory = category
            railFocusJob = railScope.launch {
                try {
                    val index = visibleSections.indexOfFirst { it.category == category }
                    // Only when it is not on screen at all. An item that is even partly on screen
                    // can usually take focus as it is, and scrollToItem would drag it to the start
                    // of the viewport and move the whole rail under the user for nothing.
                    // Visibility is not the same as having an attached requester, which is what
                    // the retry below is for.
                    if (index >= 0 && !railListState.isItemVisible(index)) {
                        runCatching { railListState.scrollToItem(index) }
                    }
                    val deadline =
                        System.nanoTime() + SETTINGS_RAIL_FOCUS_RETRY_WINDOW_MS * 1_000_000L
                    var focused = false
                    while (!focused && attempt == railFocusAttempt && System.nanoTime() < deadline) {
                        focused = railFocusRequesters[category]
                            ?.let { runCatching { it.requestFocus() }.getOrDefault(false) } ?: false
                        if (!focused) withFrameNanos { }
                    }
                    // Only when the rail does not already hold focus. If it does, focus is
                    // somewhere sensible in it already, and asking the container again would
                    // neither move anything nor produce the transition that clears the mark.
                    if (!focused && !railHadFocus && attempt == railFocusAttempt) {
                        val handedOver = runCatching {
                            railContainerFocusRequester.requestFocus()
                        }.getOrDefault(false)
                        if (handedOver) railFallbackAttempt = attempt
                    }
                } finally {
                    // Also on cancellation, so a stopped attempt does not leave its target or its
                    // job behind, and only if this is still the current attempt.
                    if (attempt == railFocusAttempt) {
                        railRestoringCategory = null
                        railFocusJob = null
                    }
                }
            }
        }
    }

    // Back inside the options pane returns to the category rail before it leaves settings, the
    // way back inside a row returns to the start of that row. Anything the pane declares itself,
    // such as the integrations sub sections, composes later and so is asked first.
    BackHandler(enabled = detailHasFocus) {
        // Cleared up front rather than after the request. The rail reports its own focus a frame
        // later, and until it does a second quick press would be consumed here again instead of
        // leaving settings. The result of the request is deliberately not read: either way this
        // press was the step back, and with the flag already cleared the next one carries on out.
        detailHasFocus = false
        focusRailCategory(railFocusCategory)
    }

    val focusManager = LocalFocusManager.current

    LaunchedEffect(visibleSections) {
        if (visibleSections.none { it.category == selectedCategory }) {
            selectedCategory = visibleSections.firstOrNull()?.category ?: SettingsCategory.APPEARANCE
        }
    }

    LaunchedEffect(Unit) {
        // Categories such as plugins and addons open a destination of their own, so Settings leaves
        // composition and comes back with nothing asking for the options pane: the rail is simply
        // the first thing able to take focus. Landing there loses the user's place for a trip they
        // did not take through the rail. The saved flag says the pane was where they were, so aim
        // for it and leave the rail to the case where it really was the last thing focused.
        if (allowDetailAutofocus) {
            pendingContentFocusCategory = selectedCategory
            pendingContentFocusRequestId += 1L
        } else {
            // Asks again for a moment: the first frame of the page may still have nothing to focus.
            focusRailCategory(railFocusCategory)
        }
    }

    LaunchedEffect(pendingContentFocusRequestId) {
        val category = pendingContentFocusCategory ?: return@LaunchedEffect
        delay(SETTINGS_DETAIL_FOCUS_DELAY_MS)
        // Asked once per frame until the pane takes focus or the window closes, rather than
        // betting on one fixed delay. The pane is not always laid out when the delay expires,
        // and the fallback below moves by direction, which lands wherever is nearest the rail
        // row the user came from, usually the middle of the options.
        var requested = false
        val deadline = System.nanoTime() + SETTINGS_DETAIL_FOCUS_RETRY_WINDOW_MS * 1_000_000L
        while (!requested && System.nanoTime() < deadline) {
            requested = contentFocusRequesters[category]
                ?.let { runCatching { it.requestFocus() }.getOrDefault(false) } ?: false
            if (!requested) withFrameNanos { }
        }
        if (!requested) {
            // The detail pane sits at the END of the rail: to its right in LTR, to its left in RTL.
            focusManager.moveFocus(
                if (isRtl) FocusDirection.Left else FocusDirection.Right
            )
        }
        pendingContentFocusCategory = null
    }

    val onSectionClick: (SettingsSectionSpec) -> Unit = { section ->
        allowDetailAutofocus = true
        selectedCategory = section.category
        pendingContentFocusCategory = section.category
        pendingContentFocusRequestId += 1L
    }

    var focusedTabCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var lastRailFocusChangeMs by remember { mutableLongStateOf(0L) }

    // Moving over the list shows each section, but running through it does not build them all.
    LaunchedEffect(focusedTabCategory) {
        val category = focusedTabCategory ?: return@LaunchedEffect
        val now = android.os.SystemClock.uptimeMillis()
        val msSinceLast = now - lastRailFocusChangeMs
        lastRailFocusChangeMs = now
        if (msSinceLast <= SETTINGS_TAB_FOCUS_SELECT_DELAY_MS) delay(SETTINGS_TAB_FOCUS_SELECT_DELAY_MS)
        if (selectedCategory != category) {
            allowDetailAutofocus = false
            selectedCategory = category
        }
    }

            Row(
                modifier = Modifier.fillMaxSize().padding(start = 24.dp, end = 26.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(vertical = 21.dp)
                        .width(212.dp)
                        .fillMaxHeight()
                        .settingsPanel()
                        .padding(horizontal = 11.dp)
                ) {
                    Text(
                        text = tr("Ajustes", "Settings"),
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, fontWeight = FontWeight.SemiBold),
                        color = kaiInk(),
                        modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 5.dp)
                    )
                    LazyColumn(
                        state = railListState,
                        modifier = Modifier
                            .focusRequester(railContainerFocusRequester)
                            // Lets the rail resolve its own focus enter to the item that was on it when
                            // it last lost focus. Without this the enter is resolved by stepping on from
                            // whatever holds focus, which lands an item further along and drags the rail
                            // with it. It agrees with focusRailCategory rather than competing with it:
                            // both name the item the rail was left on. It cannot restore an item that is
                            // no longer composed, which is what the retry there is for.
                            .focusRestorer()
                            .fillMaxSize()
                            .onFocusChanged { state ->
                                val justGainedFocus = !railHadFocus && state.hasFocus
                                railHadFocus = state.hasFocus
                                if (justGainedFocus) {
                                    if (railFallbackAttempt == railFocusAttempt) {
                                        railFallbackAttempt = NO_RAIL_FALLBACK
                                    } else {
                                        focusRailCategory(railFocusCategory)
                                    }
                                }
                            }
                            .onPreviewKeyEvent { event ->
                                // The user moving is the one signal that is unambiguously theirs,
                                // unlike a focus change, which the rail also produces on its own.
                                // Stop a restoration still retrying.
                                if (event.type == KeyEventType.KeyDown && event.key.isDirection()) {
                                    // Retired by number as well as cancelled. The loops check the
                                    // attempt number rather than isActive, so bumping it is what
                                    // actually stops them; the cancel is just the quicker of the
                                    // two.
                                    railFocusAttempt += 1L
                                    railFocusJob?.cancel()
                                    railFocusJob = null
                                    railRestoringCategory = null
                                }
                                val toDetailKey = if (isRtl) Key.DirectionLeft else Key.DirectionRight
                                if (event.type == KeyEventType.KeyDown && event.key == toDetailKey) {
                                    val pendingSection = focusedTabCategory
                                        ?.takeIf { it != selectedCategory || !allowDetailAutofocus }
                                        ?.let { category -> visibleSections.firstOrNull { it.category == category } }
                                    if (pendingSection != null) {
                                        onSectionClick(pendingSection)
                                        true
                                    } else {
                                        allowDetailAutofocus = true
                                        false
                                    }
                                } else {
                                    false
                                }
                            },
                        contentPadding = PaddingValues(top = 3.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        items(items = visibleSections, key = { it.category }) { section ->
                                SettingsRailButton(
                                    onFocused = {
                                        val restoringTo = railRestoringCategory
                                        if (section.category == restoringTo) {
                                            // Cleared here rather than waiting for the attempt to
                                            // reach its next suspension point. The attempt is left
                                            // running: it ends on its own once the request lands, and
                                            // a directional press stops it early.
                                            railRestoringCategory = null
                                            railFocusCategoryName = section.category.name
                                        } else if (restoringTo == null) {
                                            railFocusCategoryName = section.category.name
                                        }
                                        focusedTabCategory = section.category
                                    },
                                    title = section.title,
                                    icon = section.icon,
                                    isSelected = selectedCategory == section.category,
                                    focusRequester = railFocusRequesters[section.category],
                                    onClick = { onSectionClick(section) },
                                    suppressSelectedVisual = railHadFocus
                                        && focusedTabCategory != null
                                        && focusedTabCategory != section.category
                                )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .onKeyEvent { event ->
                            val toRailKey = if (isRtl) Key.DirectionRight else Key.DirectionLeft
                            if (event.type == KeyEventType.KeyDown && event.key == toRailKey) {
                                val movedLeft = focusManager.moveFocus(if (isRtl) FocusDirection.Right else FocusDirection.Left)
                                if (!movedLeft) {
                                    allowDetailAutofocus = false
                                    focusRailCategory(railFocusCategory)
                                }
                                true
                            } else {
                                false
                            }
                        }
                        .onFocusChanged { state ->
                            detailHasFocus = state.hasFocus
                            if (state.hasFocus && !allowDetailAutofocus) {
                                focusRailCategory(railFocusCategory)
                            }
                        }
                ) {
                    CompositionLocalProvider(LocalBringIntoViewSpec provides rememberSettingsScrollSpec()) {
                        SettingsDetailPane(
                            selectedCategory = selectedCategory,
                            isEssentialMode = isEssentialMode,
                            isPrimaryProfile = isPrimaryProfileActive,
                            isWatchPartyAvailable = isWatchPartyAvailable,
                            focusRequester = contentFocusRequesters[selectedCategory].takeIf { allowDetailAutofocus },
                            experienceModeViewModel = experienceModeViewModel,
                            onNavigateToManageProfiles = onNavigateToManageProfiles,
                            onNavigateToAddons = onNavigateToAddons,
                            onNavigateToPlugins = onNavigateToPlugins,
                            onNavigateToAuthQrSignIn = onNavigateToAuthQrSignIn,
                            onNavigateToSupportersContributors = onNavigateToSupportersContributors,
                            onNavigateToLicensesAttributions = onNavigateToLicensesAttributions,
                            onNavigateToWatchParty = onNavigateToWatchParty
                        )
                    }
                }
            }
}

@Composable
private fun SettingsDetailPane(
    selectedCategory: SettingsCategory,
    isEssentialMode: Boolean,
    isPrimaryProfile: Boolean,
    isWatchPartyAvailable: Boolean,
    focusRequester: FocusRequester?,
    experienceModeViewModel: ExperienceModeSettingsViewModel,
    onNavigateToManageProfiles: () -> Unit,
    onNavigateToAddons: () -> Unit,
    onNavigateToPlugins: () -> Unit,
    onNavigateToAuthQrSignIn: () -> Unit,
    onNavigateToSupportersContributors: () -> Unit,
    onNavigateToLicensesAttributions: () -> Unit,
    onNavigateToWatchParty: () -> Unit
) {
    when (selectedCategory) {
        SettingsCategory.PROFILE -> ProfileSettingsContent(
            isPrimaryProfile = isPrimaryProfile,
            onManageProfiles = onNavigateToManageProfiles,
            onSignIn = onNavigateToAuthQrSignIn,
            onOpenWatchParty = onNavigateToWatchParty.takeIf { isWatchPartyAvailable },
            initialFocusRequester = focusRequester
        )
        SettingsCategory.APPEARANCE -> ThemeSettingsContent(initialFocusRequester = focusRequester)
        SettingsCategory.HOME -> LayoutSettingsContent(
            part = LayoutPart.HOME,
            initialFocusRequester = focusRequester,
            essentialMode = isEssentialMode
        )
        SettingsCategory.DETAILS -> LayoutSettingsContent(
            part = LayoutPart.DETAILS,
            initialFocusRequester = focusRequester
        )
        SettingsCategory.PLAYBACK -> if (isEssentialMode) {
            EssentialPlaybackSettingsContent(initialFocusRequester = focusRequester)
        } else {
            PlaybackSettingsContent(part = PlaybackPart.PLAYBACK, initialFocusRequester = focusRequester)
        }
        SettingsCategory.SUBTITLES -> PlaybackSettingsContent(
            part = PlaybackPart.SUBTITLES,
            initialFocusRequester = focusRequester
        )
        SettingsCategory.CLOUD -> CloudSettingsContent(initialFocusRequester = focusRequester)
        SettingsCategory.PHONE -> PhoneSettingsContent(
            onNavigateToAddons = onNavigateToAddons,
            initialFocusRequester = focusRequester
        )
        SettingsCategory.TRACKING -> TrackingSettingsContent(initialFocusRequester = focusRequester)
        SettingsCategory.ADDONS -> AddonsSettingsContent(
            onNavigateToAddons = onNavigateToAddons,
            onNavigateToPlugins = onNavigateToPlugins,
            showPlugins = AppFeaturePolicy.pluginsEnabled && !isEssentialMode,
            initialFocusRequester = focusRequester
        )
        SettingsCategory.NETWORK -> if (isEssentialMode) {
            EssentialAdvancedSettingsContent(
                experienceModeViewModel = experienceModeViewModel,
                initialFocusRequester = focusRequester
            )
        } else {
            NetworkSettingsContent(
                experienceModeViewModel = experienceModeViewModel,
                initialFocusRequester = focusRequester
            )
        }
        SettingsCategory.ABOUT -> AboutSettingsContent(
            onNavigateToSupportersContributors = onNavigateToSupportersContributors,
            onNavigateToLicensesAttributions = onNavigateToLicensesAttributions,
            initialFocusRequester = focusRequester
        )
        SettingsCategory.DEBUG -> DebugSettingsContent()
    }
}

@Composable
private fun EssentialAdvancedSettingsContent(
    experienceModeViewModel: ExperienceModeSettingsViewModel,
    initialFocusRequester: FocusRequester?
) {
    var showConfirmation by remember { mutableStateOf(false) }

    SettingsScroll(
        title = tr("Red y memoria", "Network and memory"),
        explanation = tr("Estás en el modo sencillo: solo ves lo necesario. Aquí puedes ver el estado de la app o mostrar todas las opciones.", "You are in simple mode: you only see what is needed. Here you can see the state of the app or show every option.")
    ) {
        SettingsActionRow(
            title = tr("Mostrar todas las opciones", "Show every option"),
            subtitle = tr("Pasa al modo completo: aparecen los ajustes finos del video, los subtítulos, la red y la memoria. Puedes volver al sencillo cuando quieras.", "Switches to full mode: the fine settings of video, subtitles, network and memory show up. You can go back to simple mode whenever you want."),
            value = tr("Modo sencillo", "Simple mode"),
            onClick = { showConfirmation = true },
            modifier = if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier
        )
        KaiDiagnosticsCard()
    }

    if (showConfirmation) {
        ExperienceModeConfirmationDialog(
            targetMode = ExperienceMode.ADVANCED,
            onConfirm = { experienceModeViewModel.setMode(ExperienceMode.ADVANCED) },
            onDismiss = { showConfirmation = false }
        )
    }
}

/**
 * Whether the item at [index] is on screen at all. Used to decide whether the rail has to be
 * scrolled before an item can be reached, not whether the item can take focus: being listed here
 * does not promise an attached requester, which is what the retry after the scroll is for.
 */
private fun LazyListState.isItemVisible(index: Int): Boolean =
    layoutInfo.visibleItemsInfo.any { it.index == index }

/** Whether [this] is one of the directional keys, so a press of it means the user is moving. */
private fun Key.isDirection(): Boolean =
    this == Key.DirectionUp ||
        this == Key.DirectionDown ||
        this == Key.DirectionLeft ||
        this == Key.DirectionRight
