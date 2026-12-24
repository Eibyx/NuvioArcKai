package com.nuvio.tv.ui.screens.addon

import com.nuvio.tv.core.util.tr
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusRequester.Companion.Cancel
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.nuvio.tv.core.addon.AddonSpeed
import com.nuvio.tv.domain.model.Addon
import com.nuvio.tv.domain.model.ExperienceMode
import com.nuvio.tv.ui.components.LoadingIndicator
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.components.TrackingAddonConsentDialog
import com.nuvio.tv.ui.components.TvReorderList
import com.nuvio.tv.ui.kai.KaiBar
import com.nuvio.tv.ui.kai.KaiGlass
import com.nuvio.tv.ui.kai.KaiHeading
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiQrPage
import com.nuvio.tv.ui.kai.KaiRound
import com.nuvio.tv.ui.kai.KaiSwitch
import com.nuvio.tv.ui.kai.KaiTextField
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.kai.PillShape
import com.nuvio.tv.ui.kai.kaiDialog
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiRing
import com.nuvio.tv.ui.kai.lit
import com.nuvio.tv.ui.screens.settings.BuiltInUsenetNoticeDialog
import com.nuvio.tv.ui.screens.settings.SettingsDialogActionButton
import com.nuvio.tv.ui.screens.settings.SettingsDialogActionRow
import com.nuvio.tv.ui.screens.settings.SettingsVerticalScrollIndicators
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.contentTextDirection
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private sealed interface AddonExperienceModeState {
    data object Loading : AddonExperienceModeState
    data class Loaded(val mode: ExperienceMode?) : AddonExperienceModeState
}

private sealed interface AddonRow {
    val key: String

    data class Installed(val addon: Addon) : AddonRow {
        override val key: String get() = addon.baseUrl
    }

    data class BuiltInUsenet(val usenet: BuiltInUsenetRow) : AddonRow {
        override val key: String get() = BUILT_IN_USENET_KEY
    }
}

private enum class AddonManagerFocusTarget {
    CatalogOrder,
    Collections
}

private sealed interface AddonDeleteFocusRestore {
    data class Cancel(val addonUrl: String) : AddonDeleteFocusRestore
    data class AfterDelete(
        val deletedUrl: String,
        val deletedIndex: Int,
        val targetAddonUrl: String?
    ) : AddonDeleteFocusRestore
}

internal fun resolvePostDeleteTargetAddonUrl(
    addonsBeforeDelete: List<Addon>,
    deletedUrl: String
): String? {
    val deletedIndex = addonsBeforeDelete.indexOfFirst { it.baseUrl == deletedUrl }
    return resolveSurvivingPostDeleteAddonUrl(
        addons = addonsBeforeDelete,
        deletedUrl = deletedUrl,
        preferredTargetUrl = null,
        deletedIndex = deletedIndex
    )
}

internal fun resolveSurvivingPostDeleteAddonUrl(
    addons: List<Addon>,
    deletedUrl: String,
    preferredTargetUrl: String?,
    deletedIndex: Int
): String? {
    val surviving = addons.filterNot { it.baseUrl == deletedUrl }
    if (surviving.isEmpty()) return null
    preferredTargetUrl
        ?.takeIf { target -> surviving.any { it.baseUrl == target } }
        ?.let { return it }
    val fallbackIndex = if (deletedIndex >= 0) {
        deletedIndex.coerceIn(0, surviving.lastIndex)
    } else {
        0
    }
    return surviving[fallbackIndex].baseUrl
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
internal fun Modifier.addonManagerFocusRestorer(
    pendingRequester: FocusRequester?,
    fallbackRequester: FocusRequester
): Modifier = this
    .then(
        if (pendingRequester != null) {
            Modifier.focusProperties {
                onEnter = { pendingRequester.requestFocus() }
            }
        } else {
            Modifier
        }
    )
    .focusRestorer(pendingRequester ?: fallbackRequester)

@OptIn(ExperimentalTvMaterial3Api::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun AddonManagerScreen(
    viewModel: AddonManagerViewModel = hiltViewModel(),
    showBuiltInHeader: Boolean = true,
    onBackPress: () -> Unit = {},
    onNavigateToCatalogOrder: () -> Unit = {},
    onNavigateToCollections: () -> Unit = {},
    speedViewModel: AddonSpeedViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val speeds by speedViewModel.speeds.collectAsState()
    val measuring by speedViewModel.measuring.collectAsState()
    val addonToggleFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val addonRemoveFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    fun toggleFocusRequesterFor(baseUrl: String): FocusRequester =
        addonToggleFocusRequesters.getOrPut(baseUrl) { FocusRequester() }
    fun removeFocusRequesterFor(baseUrl: String): FocusRequester =
        addonRemoveFocusRequesters.getOrPut(baseUrl) { FocusRequester() }
    val refreshAddonsFocusRequester = remember { FocusRequester() }
    val catalogOrderFocusRequester = remember { FocusRequester() }
    val collectionsFocusRequester = remember { FocusRequester() }
    var pendingFocusRestore by rememberSaveable { mutableStateOf<AddonManagerFocusTarget?>(null) }
    val experienceModeState by remember(viewModel) {
        viewModel.experienceMode.map<ExperienceMode?, AddonExperienceModeState> {
            AddonExperienceModeState.Loaded(it)
        }
    }.collectAsState(initial = AddonExperienceModeState.Loading)
    val experienceMode = (experienceModeState as? AddonExperienceModeState.Loaded)?.mode
    if (experienceModeState is AddonExperienceModeState.Loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LoadingIndicator()
        }
        return
    }
    val isEssential = experienceMode == ExperienceMode.ESSENTIAL
    val webConfigMode = viewModel.webConfigMode(experienceMode ?: ExperienceMode.ADVANCED)
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val surfaceFocusRequester = remember { FocusRequester() }
    val manageFromPhoneFocusRequester = remember { FocusRequester() }
    val installButtonFocusRequester = remember { FocusRequester() }
    val textFieldFocusRequester = remember { FocusRequester() }
    val deleteDialogFocusRequester = remember { FocusRequester() }
    var isEditing by remember { mutableStateOf(false) }
    var addonUrlPendingDeletion by remember { mutableStateOf<String?>(null) }
    var usenetNotice by remember { mutableStateOf(false) }
    var pendingDeleteFocusRestore by remember { mutableStateOf<AddonDeleteFocusRestore?>(null) }
    var restoreManageFromPhoneFocus by remember { mutableStateOf(false) }
    var hasHandledInitialFocusState by remember { mutableStateOf(false) }
    val latestUiState by rememberUpdatedState(uiState)
    val latestIsEditing by rememberUpdatedState(isEditing)
    val latestPendingFocusRestore by rememberUpdatedState(pendingFocusRestore)
    val hasHomeVisibleCatalogs = remember(uiState.installedAddons) {
        uiState.installedAddons.any { addon ->
            addon.enabled && addon.catalogs.any { catalog -> !catalog.isSearchOnlyCatalog() }
        }
    }
    val onlyCollections = webConfigMode == com.nuvio.tv.core.server.AddonWebConfigMode.COLLECTIONS_ONLY
    val qrInstruction = if (onlyCollections) {
        tr("Lee este código con tu celular y arma ahí tus colecciones.", "Scan this code with your phone and build your collections there.")
    } else {
        tr("Lee este código con tu celular. Ahí pegas el enlace del complemento, cambias el orden o quitas los que no uses.", "Scan this code with your phone. There you can paste an add-on link, change the order or remove the ones you do not use.")
    }

    BackHandler { onBackPress() }

    val defaultRefreshAddonsSubtitle = tr("Traer los cambios de mi cuenta", "Get the changes from my account")
    val refreshedAddonsSubtitle = tr("Listo, ya está al día", "Done, all up to date")
    var refreshAddonsSubtitle by remember(defaultRefreshAddonsSubtitle) {
        mutableStateOf(defaultRefreshAddonsSubtitle)
    }

    LaunchedEffect(refreshAddonsSubtitle) {
        if (refreshAddonsSubtitle != defaultRefreshAddonsSubtitle) {
            delay(5_000)
            refreshAddonsSubtitle = defaultRefreshAddonsSubtitle
        }
    }

    // When isEditing changes to true, focus the text field and show keyboard
    LaunchedEffect(isEditing) {
        if (isEditing) {
            textFieldFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    val requestInputBarFocus = {
        coroutineScope.launch {
            repeat(2) { withFrameNanos { } }
            if (pendingFocusRestore == null &&
                pendingDeleteFocusRestore == null &&
                !uiState.isQrModeActive &&
                uiState.pendingChange == null &&
                !isEditing &&
                addonUrlPendingDeletion == null
            ) {
                runCatching { surfaceFocusRequester.requestFocus() }
            }
        }
    }

    val requestManageFromPhoneFocus = {
        coroutineScope.launch {
            repeat(2) { withFrameNanos { } }
            if (pendingFocusRestore == null &&
                pendingDeleteFocusRestore == null &&
                restoreManageFromPhoneFocus &&
                !uiState.isQrModeActive &&
                uiState.pendingChange == null &&
                !isEditing &&
                addonUrlPendingDeletion == null
            ) {
                runCatching { manageFromPhoneFocusRequester.requestFocus() }
            }
        }
    }

    LaunchedEffect(uiState.isQrModeActive, uiState.pendingChange) {
        if (uiState.isQrModeActive) {
            restoreManageFromPhoneFocus = true
        }
        if (!hasHandledInitialFocusState) {
            hasHandledInitialFocusState = true
            return@LaunchedEffect
        }
        if (pendingFocusRestore == null &&
            pendingDeleteFocusRestore == null &&
            !uiState.isQrModeActive &&
            uiState.pendingChange == null &&
            !isEditing &&
            addonUrlPendingDeletion == null
        ) {
            if (restoreManageFromPhoneFocus) {
                requestManageFromPhoneFocus()
            } else {
                requestInputBarFocus()
            }
        }
    }

    LaunchedEffect(pendingDeleteFocusRestore, addonUrlPendingDeletion) {
        val restore = pendingDeleteFocusRestore ?: return@LaunchedEffect
        if (addonUrlPendingDeletion != null) return@LaunchedEffect
        if (restore is AddonDeleteFocusRestore.AfterDelete) {
            withTimeoutOrNull(600) {
                snapshotFlow { latestUiState.installedAddons }
                    .first { addons -> addons.none { it.baseUrl == restore.deletedUrl } }
            }
        }
        repeat(2) { withFrameNanos { } }
        val currentState = latestUiState
        if (addonUrlPendingDeletion == null &&
            !currentState.isQrModeActive &&
            currentState.pendingChange == null &&
            !latestIsEditing &&
            latestPendingFocusRestore == null
        ) {
            val addons = currentState.installedAddons
            val targetRequester = when (restore) {
                is AddonDeleteFocusRestore.Cancel -> {
                    if (addons.any { it.baseUrl == restore.addonUrl }) {
                        removeFocusRequesterFor(restore.addonUrl)
                    } else {
                        currentState.addonOrderKeys.firstOrNull()?.let(::toggleFocusRequesterFor)
                            ?: refreshAddonsFocusRequester
                    }
                }
                is AddonDeleteFocusRestore.AfterDelete -> {
                    if (addons.any { it.baseUrl == restore.deletedUrl }) {
                        removeFocusRequesterFor(restore.deletedUrl)
                    } else {
                        resolveSurvivingPostDeleteAddonUrl(
                            addons = addons,
                            deletedUrl = restore.deletedUrl,
                            preferredTargetUrl = restore.targetAddonUrl,
                            deletedIndex = restore.deletedIndex
                        )?.let(::toggleFocusRequesterFor)
                            ?: currentState.builtInUsenet?.let { toggleFocusRequesterFor(BUILT_IN_USENET_KEY) }
                            ?: refreshAddonsFocusRequester
                    }
                }
            }
            runCatching { targetRequester.requestFocus() }
        }
        if (pendingDeleteFocusRestore == restore) {
            pendingDeleteFocusRestore = null
        }
    }

    // Claim focus as soon as the list is laid out so the default initial focus
    // (URL field / Manage) never flashes before ON_RESUME restores it.
    LaunchedEffect(Unit) {
        val earlyFocusRequester = when (pendingFocusRestore) {
            AddonManagerFocusTarget.CatalogOrder -> catalogOrderFocusRequester
            AddonManagerFocusTarget.Collections -> collectionsFocusRequester
            null -> return@LaunchedEffect
        }
        repeat(2) { withFrameNanos { } }
        runCatching { earlyFocusRequester.requestFocus() }
    }

    LaunchedEffect(addonUrlPendingDeletion) {
        if (addonUrlPendingDeletion != null) {
            repeat(2) { withFrameNanos { } }
            runCatching { deleteDialogFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(uiState.transientMessage) {
        if (uiState.transientMessage != null) {
            delay(3200)
            viewModel.clearTransientMessage()
        }
    }

    DisposableEffect(
        lifecycleOwner,
        uiState.isQrModeActive,
        uiState.pendingChange,
        addonUrlPendingDeletion,
        pendingFocusRestore
    ) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val focusRequester = when (pendingFocusRestore) {
                    AddonManagerFocusTarget.CatalogOrder -> catalogOrderFocusRequester
                    AddonManagerFocusTarget.Collections -> collectionsFocusRequester
                    else -> null
                }
                if (focusRequester != null) {
                    coroutineScope.launch {
                        repeat(2) { withFrameNanos { } }
                        if (focusRequester.requestFocus()) {
                            pendingFocusRestore = null
                        }
                    }
                } else if (
                    restoreManageFromPhoneFocus &&
                    !uiState.isQrModeActive &&
                    uiState.pendingChange == null &&
                    !isEditing &&
                    addonUrlPendingDeletion == null
                ) {
                    requestManageFromPhoneFocus()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.stopQrMode() }
    }

    val deleteRestoreFallback = when (val restore = pendingDeleteFocusRestore) {
        is AddonDeleteFocusRestore.Cancel ->
            restore.addonUrl
                .takeIf { url -> uiState.installedAddons.any { it.baseUrl == url } }
                ?.let(::removeFocusRequesterFor)
        is AddonDeleteFocusRestore.AfterDelete ->
            resolveSurvivingPostDeleteAddonUrl(
                addons = uiState.installedAddons,
                deletedUrl = restore.deletedUrl,
                preferredTargetUrl = restore.targetAddonUrl,
                deletedIndex = restore.deletedIndex
            )?.let(::toggleFocusRequesterFor)
                ?: uiState.builtInUsenet?.let { toggleFocusRequesterFor(BUILT_IN_USENET_KEY) }
                ?: refreshAddonsFocusRequester
        null -> null
    }

    val addonOrderScrollState = rememberScrollState()
    val addonOrderKeys = uiState.addonOrderKeys
    val addonsByUrl = remember(uiState.installedAddons) { uiState.installedAddons.associateBy { it.baseUrl } }
    val addonRows = addonOrderKeys.mapNotNull { key ->
        if (key == BUILT_IN_USENET_KEY) {
            uiState.builtInUsenet?.let(AddonRow::BuiltInUsenet)
        } else {
            addonsByUrl[key]?.let(AddonRow::Installed)
        }
    }
    val addonOrderMovingIndex = uiState.movingAddonKey?.let(addonOrderKeys::indexOf) ?: -1
    val canReorderAddons = !viewModel.isReadOnly && !isEssential && addonOrderKeys.size > 1

    val ink = kaiInk()
    Box(modifier = Modifier.fillMaxSize()) {
        TvReorderList(
            items = addonRows,
            key = { it.key },
            canMove = { canReorderAddons && uiState.movingAddonKey == null },
            movingKey = uiState.movingAddonKey,
            onStartMove = viewModel::enterAddonMoveMode,
            onMoveBy = viewModel::moveAddonDuringDrag,
            onConfirmMove = { viewModel.confirmAddonMove() },
            onCancelMove = viewModel::cancelAddonMove,
            modifier = Modifier
                .fillMaxSize()
                .addonManagerFocusRestorer(
                    pendingRequester = when (pendingFocusRestore) {
                        AddonManagerFocusTarget.CatalogOrder -> catalogOrderFocusRequester
                        AddonManagerFocusTarget.Collections -> collectionsFocusRequester
                        null -> null
                    },
                    fallbackRequester = deleteRestoreFallback ?: manageFromPhoneFocusRequester
                ),
            scrollState = addonOrderScrollState,
            rowSpacing = 9.dp,
            contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 30.dp, bottom = 40.dp),
            header = {
                Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    if (showBuiltInHeader) {
                        Column {
                            Text(
                                text = tr("Complementos", "Add-ons"),
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, fontWeight = FontWeight.SemiBold),
                                color = ink
                            )
                            Text(
                                text = tr("De aquí salen los catálogos, las fuentes y los subtítulos. Mientras más tengas, más tarda cada búsqueda.", "Catalogs, sources and subtitles come from here. The more you have, the longer each search takes."),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp),
                                color = ink.copy(alpha = 0.78f),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }

                    if (viewModel.isReadOnly) {
                        Text(
                            text = tr("Este perfil usa los complementos del perfil principal. Para cambiarlos entra con ese perfil.", "This profile uses the add-ons of the main profile. Switch to that profile to change them."),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = ink,
                            modifier = Modifier
                                .fillMaxWidth()
                                .kaiGlass(RoundedCornerShape(18.dp))
                                .padding(horizontal = 18.dp, vertical = 13.dp)
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KaiTextField(
                                value = uiState.installUrl,
                                onValueChange = viewModel::onInstallUrlChange,
                                hint = tr("Escribe o pega el enlace del complemento", "Type or paste the add-on link"),
                                icon = Icons.Rounded.Link,
                                keyboardType = KeyboardType.Uri,
                                focusRequester = surfaceFocusRequester,
                                onDone = {
                                    viewModel.installAddon()
                                    runCatching { installButtonFocusRequester.requestFocus() }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            KaiPill(
                                text = if (uiState.isInstalling) tr("Instalando…", "Installing…") else tr("Instalar", "Install"),
                                icon = Icons.Rounded.Add,
                                height = 46.dp,
                                fontSize = 14.sp,
                                enabled = !uiState.isInstalling,
                                onClick = {
                                    viewModel.installAddon()
                                    runCatching { installButtonFocusRequester.requestFocus() }
                                },
                                modifier = Modifier.focusRequester(installButtonFocusRequester)
                            )
                        }
                        AnimatedVisibility(visible = uiState.error != null) {
                            Text(
                                text = uiState.error.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = NuvioTheme.colors.Error,
                                modifier = Modifier.padding(start = 18.dp)
                            )
                        }
                    }

                    // What can be done with all of them, in cards of the same size.
                    val cards = buildList<@Composable (Modifier) -> Unit> {
                        add { place ->
                            AddonActionCard(
                                icon = Icons.Rounded.PhoneAndroid,
                                name = if (onlyCollections) tr("Armar desde mi celular", "Build from my phone") else tr("Instalar desde mi celular", "Install from my phone"),
                                explanation = if (onlyCollections) {
                                    tr("Arma tus colecciones con un código QR.", "Build your collections with a QR code.")
                                } else {
                                    tr("Con un código QR. Es lo más fácil para enlaces largos.", "With a QR code. The easiest way for long links.")
                                },
                                onClick = { viewModel.startQrMode(webConfigMode) },
                                onFocus = { isFocused ->
                                    if (!isFocused && !uiState.isQrModeActive && uiState.pendingChange == null) {
                                        restoreManageFromPhoneFocus = false
                                    }
                                },
                                modifier = place.focusRequester(manageFromPhoneFocusRequester)
                            )
                        }
                        if (uiState.installedAddons.any { it.enabled }) {
                            add { place ->
                                AddonActionCard(
                                    icon = Icons.Rounded.Speed,
                                    name = if (measuring != null) tr("Midiendo ${measuring!!.first} de ${measuring!!.second}", "Measuring ${measuring!!.first} of ${measuring!!.second}") else tr("Medir velocidad", "Measure speed"),
                                    explanation = tr("Prueba cuánto tarda cada uno en traer fuentes. Así ves cuál te demora.", "Checks how long each one takes to bring sources, so you see which one slows you down."),
                                    onClick = {
                                        if (measuring != null) speedViewModel.stop()
                                        else speedViewModel.measure(uiState.installedAddons.filter { it.enabled })
                                    },
                                    part = measuring?.let { (now, all) -> now / all.toFloat() },
                                    modifier = place
                                )
                            }
                        }
                        if (!viewModel.isReadOnly && !isEssential && hasHomeVisibleCatalogs) {
                            add { place ->
                                AddonActionCard(
                                    icon = Icons.Rounded.SwapVert,
                                    name = tr("Filas del inicio", "Home rows"),
                                    explanation = tr("Elige qué catálogos se ven en el inicio y en qué orden.", "Choose which catalogs show on Home and in what order."),
                                    onClick = {
                                        restoreManageFromPhoneFocus = false
                                        pendingFocusRestore = AddonManagerFocusTarget.CatalogOrder
                                        onNavigateToCatalogOrder()
                                    },
                                    modifier = place.focusRequester(catalogOrderFocusRequester)
                                )
                            }
                        }
                        if (!isEssential) {
                            add { place ->
                                AddonActionCard(
                                    icon = Icons.Rounded.FolderSpecial,
                                    name = tr("Colecciones", "Collections"),
                                    explanation = tr("Junta varios catálogos en una tarjeta con su propia imagen.", "Put several catalogs in one card with its own image."),
                                    onClick = {
                                        restoreManageFromPhoneFocus = false
                                        pendingFocusRestore = AddonManagerFocusTarget.Collections
                                        onNavigateToCollections()
                                    },
                                    modifier = place.focusRequester(collectionsFocusRequester)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(11.dp)
                    ) {
                        cards.forEach { card -> card(Modifier.weight(1f).fillMaxHeight()) }
                    }

                    val firstAddonToggleRequester = if (!viewModel.isReadOnly) {
                        addonOrderKeys.firstOrNull()?.let(::toggleFocusRequesterFor)
                    } else {
                        null
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KaiHeading(
                            text = when (val count = addonOrderKeys.size) {
                                0 -> tr("Instalados", "Installed")
                                1 -> tr("1 instalado", "1 installed")
                                else -> tr("$count instalados", "$count installed")
                            }
                        )
                        if (uiState.isLoading && uiState.installedAddons.isEmpty()) {
                            LoadingIndicator(modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        KaiPill(
                            text = refreshAddonsSubtitle,
                            icon = Icons.Rounded.Refresh,
                            onClick = {
                                viewModel.requestAddonSyncNow()
                                refreshAddonsSubtitle = refreshedAddonsSubtitle
                            },
                            modifier = Modifier
                                .focusRequester(refreshAddonsFocusRequester)
                                .then(
                                    if (firstAddonToggleRequester != null) {
                                        Modifier.focusProperties { down = firstAddonToggleRequester }
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }

                    if (addonOrderKeys.isEmpty() && !uiState.isLoading) {
                        Text(
                            text = tr("Todavía no tienes ninguno. Instala uno con su enlace o desde tu celular para empezar a ver.", "You do not have any yet. Install one with its link or from your phone to start watching."),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                            color = ink.copy(alpha = 0.8f)
                        )
                    }
                    Spacer(modifier = Modifier.height(1.dp))
                }
            },
        ) { row, isMoving, onStartMove, onConfirmMove ->
            val key = row.key
            val actionsEnabled = uiState.movingAddonKey == null || isMoving
            val toggleFocusRequester = if (viewModel.isReadOnly) null else toggleFocusRequesterFor(key)
            when (row) {
                is AddonRow.BuiltInUsenet -> AddonRowCard(
                    name = "Usenet",
                    logo = null,
                    explanation = tr("Las fuentes de tus propios servidores de Usenet. Su lugar en la lista decide dónde salen.", "Sources from your own Usenet servers. Their place in the list decides where they show."),
                    gives = listOf(tr("Fuentes", "Sources")),
                    version = null,
                    speed = null,
                    enabled = row.usenet.enabled,
                    isMoving = isMoving,
                    canMove = canReorderAddons,
                    actionsEnabled = actionsEnabled,
                    onStartMove = onStartMove,
                    onConfirmMove = onConfirmMove,
                    onRemove = null,
                    onEnabledChange = { enabled ->
                        if (enabled && !row.usenet.firstUseAccepted) usenetNotice = true
                        else viewModel.setBuiltInUsenetEnabled(enabled)
                    },
                    isReadOnly = viewModel.isReadOnly,
                    showReorder = !isEssential,
                    toggleFocusRequester = toggleFocusRequester,
                    removeFocusRequester = null
                )
                is AddonRow.Installed -> AddonRowCard(
                    name = row.addon.displayName,
                    logo = row.addon.logo,
                    // Without a version it is only its place in the list: the add-on itself has not answered.
                    explanation = if (row.addon.enabled && row.addon.version.isBlank()) {
                        tr("Todavía no responde. La app lo vuelve a intentar sola.", "It has not answered yet. The app keeps trying on its own.")
                    } else {
                        row.addon.description
                    },
                    gives = remember(row.addon) { row.addon.gives() },
                    version = row.addon.version.takeIf { it.isNotBlank() },
                    speed = speeds[AddonSpeed.keyOf(row.addon)],
                    enabled = row.addon.enabled,
                    isMoving = isMoving,
                    canMove = canReorderAddons,
                    actionsEnabled = actionsEnabled,
                    onStartMove = onStartMove,
                    onConfirmMove = onConfirmMove,
                    onRemove = {
                        pendingDeleteFocusRestore = null
                        addonUrlPendingDeletion = key
                    },
                    onEnabledChange = { enabled -> viewModel.setAddonEnabled(key, enabled) },
                    isReadOnly = viewModel.isReadOnly,
                    showReorder = !isEssential,
                    toggleFocusRequester = toggleFocusRequester,
                    removeFocusRequester = if (viewModel.isReadOnly) null else removeFocusRequesterFor(key)
                )
            }
        }

        SettingsVerticalScrollIndicators(
            state = addonOrderScrollState,
            suppressBackward = addonOrderMovingIndex == 0,
            suppressForward = addonOrderMovingIndex >= 0 &&
                addonOrderMovingIndex == addonOrderKeys.lastIndex,
            forceBackward = addonOrderMovingIndex > 0,
            forceForward = addonOrderMovingIndex in 0 until addonOrderKeys.lastIndex
        )

        if (uiState.isQrModeActive || uiState.pendingChange != null) {
            if (uiState.isQrModeActive) {
                QrCodeOverlay(
                    qrBitmap = uiState.qrCodeBitmap,
                    serverUrl = uiState.serverUrl,
                    instruction = qrInstruction,
                    onClose = viewModel::stopQrMode,
                    hasPendingChange = uiState.pendingChange != null
                )
            }

            uiState.pendingChange?.let { pending ->
                ConfirmAddonChangesDialog(
                    pendingChange = pending,
                    onConfirm = { viewModel.confirmPendingChange() },
                    onReject = viewModel::rejectPendingChange
                )
                if (pending.awaitingTrackingConsent) {
                    TrackingAddonConsentDialog(
                        addonName = pending.trackingAddonNames.orEmpty().joinToString(", "),
                        onInstall = { viewModel.confirmPendingChange(trackingConsentGiven = true) },
                        onDismiss = viewModel::dismissPendingTrackingConsent
                    )
                }
            }
        }

        if (usenetNotice) {
            BuiltInUsenetNoticeDialog(
                onTurnOn = {
                    viewModel.setBuiltInUsenetEnabled(true)
                    usenetNotice = false
                },
                onDismiss = { usenetNotice = false }
            )
        }

        addonUrlPendingDeletion?.let { addonUrl ->
            val dismissDeleteDialog = {
                addonUrlPendingDeletion = null
                pendingDeleteFocusRestore = AddonDeleteFocusRestore.Cancel(addonUrl)
            }
            val name = addonsByUrl[addonUrl]?.displayName
            NuvioDialog(
                onDismiss = dismissDeleteDialog,
                title = if (name != null) tr("¿Quitar $name?", "Remove $name?") else tr("¿Quitar este complemento?", "Remove this add-on?"),
                subtitle = tr("Dejan de salir sus catálogos y sus fuentes, también en tus otros equipos con esta cuenta. Lo puedes instalar otra vez cuando quieras.", "Its catalogs and sources stop showing, also on your other devices with this account. You can install it again whenever you want."),
                suppressFirstKeyUp = false
            ) {
                SettingsDialogActionRow {
                    SettingsDialogActionButton(
                        text = tr("Dejarlo", "Keep it"),
                        onClick = dismissDeleteDialog,
                        modifier = Modifier.focusRequester(deleteDialogFocusRequester)
                    )
                    SettingsDialogActionButton(
                        text = tr("Quitar", "Remove"),
                        primary = true,
                        onClick = {
                            val currentAddons = uiState.installedAddons
                            val deletedIndex = currentAddons.indexOfFirst { it.baseUrl == addonUrl }
                            val targetAddonUrl = resolvePostDeleteTargetAddonUrl(currentAddons, addonUrl)
                            pendingDeleteFocusRestore = AddonDeleteFocusRestore.AfterDelete(
                                deletedUrl = addonUrl,
                                deletedIndex = deletedIndex,
                                targetAddonUrl = targetAddonUrl
                            )
                            viewModel.removeAddon(addonUrl)
                            addonUrlPendingDeletion = null
                        }
                    )
                }
            }
        }

        AddonMessageOverlay(
            message = uiState.transientMessage,
            isError = uiState.transientMessageIsError
        )
    }
}

/** Says in a pill at the bottom how the last thing went. */
@Composable
internal fun AddonMessageOverlay(
    message: String?,
    isError: Boolean
) {
    var shown by remember { mutableStateOf(message) }
    if (message != null && shown != message) shown = message
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 30.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(visible = message != null, enter = fadeIn(), exit = fadeOut()) {
            Row(
                modifier = Modifier
                    .kaiDialog(PillShape)
                    .padding(start = 13.dp, end = 20.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val color = if (isError) NuvioTheme.colors.Error else NuvioTheme.colors.Success
                Icon(
                    imageVector = if (isError) Icons.Default.Close else Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp).background(color, PillShape).padding(4.dp)
                )
                Text(
                    text = shown.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    color = kaiInk()
                )
            }
        }
    }
}

/** One thing to do with all the add-ons. While it works, a bar says how far it is. */
@Composable
private fun AddonActionCard(
    icon: ImageVector,
    name: String,
    explanation: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocus: (Boolean) -> Unit = {},
    part: Float? = null
) {
    val shape = RoundedCornerShape(20.dp)
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    val ink = kaiInk()
    KaiPressable(onClick = onClick, shape = shape, focusedScale = 1.03f, onFocus = onFocus, modifier = modifier) { focused ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .kaiGlass(if (focused) glass.lit() else glass, shape)
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(22.dp).padding(bottom = 2.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                color = ink.copy(alpha = 0.76f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (part != null) KaiBar(part, Modifier.padding(top = 5.dp))
        }
    }
}

@Composable
internal fun QrCodeOverlay(
    qrBitmap: Bitmap?,
    serverUrl: String?,
    instruction: String,
    onClose: () -> Unit,
    hasPendingChange: Boolean = false,
    status: String? = null,
    modifier: Modifier = Modifier,
    title: String = tr("Sigue en tu celular", "Continue on your phone")
) {
    BackHandler { onClose() }
    KaiQrPage(
        title = title,
        steps = listOf(instruction),
        qr = qrBitmap,
        address = serverUrl,
        status = status,
        takeFocus = !hasPendingChange,
        onClose = onClose,
        modifier = modifier
    )
}

/** What was changed from the phone, to accept it or not on the TV. */
@Composable
internal fun ConfirmAddonChangesDialog(
    pendingChange: PendingChangeInfo,
    onConfirm: () -> Unit,
    onReject: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(pendingChange.isApplying, pendingChange.awaitingTrackingConsent) {
        if (!pendingChange.isApplying && !pendingChange.awaitingTrackingConsent) {
            focusRequester.requestFocusAfterFrames(frames = 2)
        }
    }

    NuvioDialog(
        onDismiss = onReject,
        title = tr("¿Guardar los cambios de tu celular?", "Save the changes from your phone?"),
        subtitle = tr("Esto es lo que cambiaste. Si no eres tú, no lo aceptes.", "This is what you changed. If it was not you, do not accept it."),
        width = 500.dp,
        suppressFirstKeyUp = false,
        contentSpacing = 12.dp
    ) {
        val added = pendingChange.addedUrls.map { pendingChange.addedNames[it] ?: hostOf(it) }
        val removed = pendingChange.removedUrls.map { pendingChange.removedNames[it] ?: hostOf(it) }
        val good = NuvioTheme.colors.Success
        val bad = NuvioTheme.colors.Error
        val lines = buildList {
            if (added.isNotEmpty()) add(Triple(tr("Se instalan", "To install"), added.inWords(), good))
            if (removed.isNotEmpty()) add(Triple(tr("Se quitan", "To remove"), removed.inWords(), bad))
            if (pendingChange.enabledCatalogNames.isNotEmpty()) {
                add(Triple(tr("Vuelven al inicio", "Back on Home"), pendingChange.enabledCatalogNames.inWords(), good))
            }
            if (pendingChange.disabledCatalogNames.isNotEmpty()) {
                add(Triple(tr("Ya no salen en el inicio", "No longer on Home"), pendingChange.disabledCatalogNames.inWords(), bad))
            }
            if (pendingChange.catalogsReordered) add(Triple(tr("Orden", "Order"), tr("Las filas del inicio cambian de lugar", "The Home rows change places"), null))
            if (pendingChange.collectionsChanged) {
                add(Triple(tr("Colecciones", "Collections"), tr("Quedan ${pendingChange.proposedCollectionCount}, en lugar de las de ahora", "${pendingChange.proposedCollectionCount} remain, instead of the current ones"), null))
            }
        }
        if (lines.isEmpty()) {
            Text(
                text = tr("Todo queda como estaba.", "Everything stays as it was."),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                color = kaiInk().copy(alpha = 0.8f)
            )
        }
        lines.forEach { (what, which, color) ->
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = what,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = color ?: kaiInk()
                )
                Text(
                    text = which,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 18.sp),
                    color = kaiInk().copy(alpha = 0.85f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = tr("En total quedan ${pendingChange.proposedUrls.size} complementos.", "${pendingChange.proposedUrls.size} add-ons in total."),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = kaiInk().copy(alpha = 0.65f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            KaiPill(
                text = if (pendingChange.isApplying) tr("Guardando…", "Saving…") else tr("Guardar", "Save"),
                onClick = onConfirm,
                enabled = !pendingChange.isApplying,
                height = 40.dp,
                fontSize = 14.sp,
                modifier = Modifier.focusRequester(focusRequester)
            )
            KaiPill(
                text = tr("No cambiar nada", "Change nothing"),
                onClick = onReject,
                enabled = !pendingChange.isApplying,
                height = 40.dp,
                fontSize = 14.sp
            )
        }
    }
}

/** The address of an add-on can carry a key of its user, so only its site is ever shown. */
private fun hostOf(url: String): String =
    runCatching { java.net.URI(url).host }.getOrNull()?.removePrefix("www.") ?: tr("Un complemento", "An add-on")

private fun List<String>.inWords(): String =
    if (size <= 6) joinToString(", ") else take(5).joinToString(", ") + tr(" y ${size - 5} más", " and ${size - 5} more")

/** What an add-on brings, said in words. */
private fun Addon.gives(): List<String> = buildList {
    val names = resources.map { it.name.lowercase() }
    if ("stream" in names) add(tr("Fuentes", "Sources"))
    val shown = catalogs.count { !it.isSearchOnlyCatalog() }
    if (shown == 1) add(tr("1 catálogo", "1 catalog")) else if (shown > 1) add(tr("$shown catálogos", "$shown catalogs"))
    if ("meta" in names) add(tr("Datos", "Details"))
    if ("subtitles" in names) add(tr("Subtítulos", "Subtitles"))
    if (catalogs.any { it.isSearchOnlyCatalog() }) add(tr("Búsqueda", "Search"))
}

/**
 * One add-on: its picture, what it brings and how long it takes, and at the right the switch, its
 * place in the list and the way to remove it.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun AddonRowCard(
    name: String,
    logo: String?,
    explanation: String?,
    gives: List<String>,
    version: String?,
    speed: AddonSpeed?,
    enabled: Boolean,
    isMoving: Boolean,
    canMove: Boolean,
    actionsEnabled: Boolean,
    onStartMove: () -> Unit,
    onConfirmMove: () -> Unit,
    onRemove: (() -> Unit)?,
    onEnabledChange: (Boolean) -> Unit,
    isReadOnly: Boolean,
    showReorder: Boolean,
    toggleFocusRequester: FocusRequester?,
    removeFocusRequester: FocusRequester?
) {
    val shape = RoundedCornerShape(20.dp)
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    val ink = kaiInk().copy(alpha = if (enabled) 1f else 0.55f)
    val internalToggleFocusRequester = remember { FocusRequester() }
    val toggle = toggleFocusRequester ?: internalToggleFocusRequester
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isReadOnly) Modifier else Modifier.focusProperties { onEnter = { toggle.requestFocus() } }.focusGroup())
            .kaiGlass(if (isMoving) glass.lit() else glass, shape)
            .kaiRing(NuvioTheme.focusRing.brush(), shape, visible = { if (isMoving) 1f else 0f })
            .padding(horizontal = 15.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AddonPicture(name = name, logo = logo, dimmed = !enabled)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (version != null) {
                    Text(
                        text = version,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = ink.copy(alpha = ink.alpha * 0.6f),
                        maxLines = 1
                    )
                }
            }
            if (!explanation.isNullOrBlank()) {
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        textDirection = explanation.contentTextDirection()
                    ),
                    color = ink.copy(alpha = ink.alpha * 0.76f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
            Row(
                modifier = Modifier.padding(top = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!enabled) AddonTag(tr("Apagado", "Off"), ink)
                gives.forEach { AddonTag(it, ink) }
                if (speed != null) AddonTag(speed.words(), ink, dot = speed.color())
            }
        }
        if (!isReadOnly) {
            AddonToggle(
                enabled = enabled,
                label = if (enabled) tr("Apagar $name", "Turn off $name") else tr("Activar $name", "Turn on $name"),
                focusRequester = toggle,
                onToggle = { if (actionsEnabled && !isMoving) onEnabledChange(!enabled) }
            )
            if (showReorder) {
                KaiRound(
                    icon = if (isMoving) Icons.Rounded.Check else Icons.Rounded.SwapVert,
                    name = if (isMoving) tr("Dejar aquí", "Leave here") else tr("Mover", "Move"),
                    selected = isMoving,
                    enabled = isMoving || (canMove && actionsEnabled),
                    onClick = if (isMoving) onConfirmMove else onStartMove
                )
            }
            if (onRemove != null) {
                KaiRound(
                    icon = Icons.Rounded.DeleteOutline,
                    name = tr("Quitar", "Remove"),
                    enabled = actionsEnabled && !isMoving,
                    onClick = onRemove,
                    modifier = if (removeFocusRequester != null) Modifier.focusRequester(removeFocusRequester) else Modifier
                )
            }
        }
    }
}

@Composable
private fun AddonPicture(name: String, logo: String?, dimmed: Boolean) {
    val shape = RoundedCornerShape(13.dp)
    val ink = kaiInk()
    var missing by remember(logo) { mutableStateOf(logo.isNullOrBlank()) }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(shape)
            .background(ink.copy(alpha = 0.12f))
            .alpha(if (dimmed) 0.5f else 1f),
        contentAlignment = Alignment.Center
    ) {
        if (missing) {
            Text(
                text = name.trim().take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
                color = ink
            )
        } else {
            val context = LocalContext.current
            val pixels = with(LocalDensity.current) { 44.dp.roundToPx() }
            AsyncImage(
                model = remember(logo, pixels) { ImageRequest.Builder(context).data(logo).size(pixels).build() },
                contentDescription = null,
                contentScale = ContentScale.Fit,
                onError = { missing = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun AddonTag(text: String, ink: Color, dot: Color? = null) {
    Row(
        modifier = Modifier
            .background(ink.copy(alpha = ink.alpha * 0.11f), PillShape)
            .padding(horizontal = 9.dp, vertical = 2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (dot != null) Box(Modifier.size(7.dp).background(dot, CircleShape))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
            color = ink,
            maxLines = 1
        )
    }
}

@Composable
private fun AddonToggle(enabled: Boolean, label: String, focusRequester: FocusRequester, onToggle: () -> Unit) {
    KaiPressable(
        onClick = onToggle,
        shape = PillShape,
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .focusRequester(focusRequester)
            .semantics {
                role = Role.Switch
                contentDescription = label
                toggleableState = if (enabled) ToggleableState.On else ToggleableState.Off
            }
    ) {
        Box(Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) { KaiSwitch(enabled) }
    }
}

private fun AddonSpeed.words(): String {
    val time = millis?.let { "%.1f s".format(Locale(tr("es", "en")), it / 1000f) }
    return when (level) {
        AddonSpeed.Level.FAST -> tr("Rápido, $time", "Fast, $time")
        AddonSpeed.Level.NORMAL -> "Normal, $time"
        AddonSpeed.Level.SLOW -> tr("Lento, $time", "Slow, $time")
        AddonSpeed.Level.SILENT -> tr("No responde", "No answer")
    }
}

private fun AddonSpeed.color(): Color = when (level) {
    AddonSpeed.Level.FAST -> Color(0xFF3CCB7F)
    AddonSpeed.Level.NORMAL -> Color(0xFFF2C14B)
    AddonSpeed.Level.SLOW -> Color(0xFFF28A3C)
    AddonSpeed.Level.SILENT -> Color(0xFFE5484D)
}
