package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.core.util.tr
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.R
import com.nuvio.tv.ui.kai.KaiAppearance
import com.nuvio.tv.ui.screens.addon.QrCodeOverlay

@Composable
fun LayoutSettingsScreen(
    viewModel: LayoutSettingsViewModel = hiltViewModel(),
    onBackPress: () -> Unit
) {
    BackHandler { onBackPress() }

    SettingsStandaloneScaffold(title = tr("Inicio", "Home"), subtitle = "") {
        LayoutSettingsContent(part = LayoutPart.HOME, viewModel = viewModel)
    }
}

@Composable
internal fun LayoutSettingsContent(
    part: LayoutPart,
    viewModel: LayoutSettingsViewModel = hiltViewModel(),
    initialFocusRequester: FocusRequester? = null,
    essentialMode: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val streamBadgeUiState by viewModel.streamBadgeUiState.collectAsStateWithLifecycle()
    val customPosterQrState by viewModel.customPosterQrState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val sections = visibleLayoutSections(
        essentialMode = essentialMode,
        focusedPosterHasOptions = uiState.focusedPosterHasOptions()
    ).filter { it.part == part }
    val customPosterQrFocusRequester = remember { FocusRequester() }
    val streamBadgeQrFocusRequester = remember { FocusRequester() }

    LaunchedEffect(streamBadgeUiState.serverError) {
        val error = streamBadgeUiState.serverError ?: return@LaunchedEffect
        Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
    }

    val pages = sections.map { section ->
        SettingsPage(
            id = section.name,
            name = stringResource(section.title),
            explanation = stringResource(section.description),
            icon = section.icon,
            tag = LayoutSettingsTestTags.section(section)
        ) {
            LayoutSectionContent(
                section = section,
                uiState = uiState,
                streamBadgeUiState = streamBadgeUiState,
                viewModel = viewModel,
                customPosterQrFocusRequester = customPosterQrFocusRequester,
                streamBadgeQrFocusRequester = streamBadgeQrFocusRequester
            )
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        when (part) {
            LayoutPart.HOME -> SettingsPages(
                title = tr("Inicio", "Home"),
                explanation = tr("Cómo se ve y qué muestra la pantalla de inicio.", "How the Home screen looks and what it shows."),
                pages = pages,
                initialFocusRequester = initialFocusRequester,
                before = { first ->
                    SettingsToggleRow(
                        title = tr("Menú escondido arriba", "Hidden top menu"),
                        subtitle = tr("El menú no ocupa espacio: aparece cuando subes con el control y se esconde al bajar. Si lo apagas, vuelve la barra de siempre a la izquierda.", "The menu takes no space: it shows when you go up with the remote and hides when you go down. If you turn it off, the usual bar on the left returns."),
                        checked = KaiAppearance.topMenu,
                        onToggle = { KaiAppearance.chooseTopMenu(!KaiAppearance.topMenu) },
                        modifier = first
                    )
                    SettingsToggleRow(
                        title = tr("Crecer al elegir", "Grow when selected"),
                        subtitle = tr("El póster en el que estás se agranda un poco más que los demás, para que se note cuál elegiste.", "The poster you are on grows a little more than the others, so you can tell which one is selected."),
                        checked = KaiAppearance.growingCards,
                        onToggle = { KaiAppearance.chooseGrowingCards(!KaiAppearance.growingCards) }
                    )
                    SettingsToggleRow(
                        title = tr("Animación al abrir", "Opening animation"),
                        subtitle = tr("El logo de Nuvio aparece animado mientras la app carga. No la hace más lenta, y con cualquier tecla te la saltas.", "The Nuvio logo is animated while the app loads. It does not make it slower, and any key skips it."),
                        checked = KaiAppearance.intro,
                        onToggle = { KaiAppearance.chooseIntro(!KaiAppearance.intro) }
                    )
                }
            )
            LayoutPart.DETAILS -> SettingsPages(
                title = tr("Detalles", "Details"),
                explanation = tr("Qué sale en la página de cada serie y película, y en la lista de fuentes para verla.", "What shows on the page of each series and movie, and in its list of sources."),
                pages = pages + listOf(
                    SettingsPage(
                        id = "tmdb",
                        name = tr("Datos de TMDB", "TMDB data"),
                        explanation = tr("Completa cada título con mejores imágenes, reparto, tráilers y descripciones en tu idioma, sacados de la base de datos TMDB.", "Completes each title with better images, cast, trailers and descriptions in your language, taken from the TMDB database."),
                        logo = R.raw.mdblist_tmdb,
                        whole = true
                    ) { requester -> TmdbSettingsContent(initialFocusRequester = requester) },
                    SettingsPage(
                        id = "mdblist",
                        name = tr("Notas de MDBList", "MDBList ratings"),
                        explanation = tr("Junta en un solo lugar las notas de IMDb, Trakt, Rotten Tomatoes, Metacritic, Letterboxd y MyAnimeList.", "Puts the ratings of IMDb, Trakt, Rotten Tomatoes, Metacritic, Letterboxd and MyAnimeList in one place."),
                        logo = R.raw.mdblist_logo,
                        whole = true
                    ) { requester -> MDBListSettingsContent(initialFocusRequester = requester) }
                ),
                initialFocusRequester = initialFocusRequester
            )
        }

        if (streamBadgeUiState.isQrModeActive) {
            QrCodeOverlay(
                qrBitmap = streamBadgeUiState.qrCodeBitmap,
                serverUrl = streamBadgeUiState.serverUrl,
                instruction = stringResource(R.string.stream_badge_qr_instruction),
                onClose = {
                    streamBadgeQrFocusRequester.requestFocus()
                    viewModel.stopStreamBadgeQrMode()
                },
                modifier = Modifier.clip(settingsGroupShape())
            )
        }

        if (customPosterQrState.isActive) {
            QrCodeOverlay(
                qrBitmap = customPosterQrState.qrCodeBitmap,
                serverUrl = customPosterQrState.serverUrl,
                instruction = stringResource(R.string.custom_poster_qr_instruction),
                onClose = {
                    customPosterQrFocusRequester.requestFocus()
                    viewModel.stopCustomPosterQrMode()
                },
                modifier = Modifier.clip(settingsGroupShape())
            )
        }
    }
}

@Composable
private fun LayoutSectionContent(
    section: LayoutSection,
    uiState: LayoutSettingsUiState,
    streamBadgeUiState: StreamBadgeSettingsUiState,
    viewModel: LayoutSettingsViewModel,
    customPosterQrFocusRequester: FocusRequester,
    streamBadgeQrFocusRequester: FocusRequester
) {
    val onEvent: (LayoutSettingsEvent) -> Unit = viewModel::onEvent
    when (section) {
        LayoutSection.HOME_LAYOUT -> LayoutHomeLayoutSection(uiState, onEvent)
        LayoutSection.HOME_CONTENT -> LayoutHomeContentSection(uiState, onEvent)
        LayoutSection.SIDEBAR -> LayoutSidebarSection(uiState, onEvent)
        LayoutSection.CONTINUE_WATCHING -> LayoutContinueWatchingSection(uiState, onEvent)
        LayoutSection.FOCUSED_POSTER -> LayoutFocusedPosterSection(uiState, onEvent)
        LayoutSection.POSTER_CARD -> LayoutPosterCardSection(uiState, onEvent)
        LayoutSection.CARD_DEPTH -> LayoutCardDepthSection(uiState, onEvent)
        LayoutSection.CUSTOM_POSTERS -> LayoutCustomPosterSection(
            uiState = uiState,
            onEvent = onEvent,
            onConfigureViaPhone = viewModel::startCustomPosterQrMode,
            focusRequester = customPosterQrFocusRequester
        )
        LayoutSection.DETAIL_PAGE -> LayoutDetailPageSection(uiState, onEvent)
        LayoutSection.STREAMS -> LayoutStreamsSection(
            streamBadgeUiState = streamBadgeUiState,
            onShowFileSizeBadgesChange = viewModel::setShowFileSizeBadges,
            onShowAddonLogoChange = viewModel::setShowAddonLogo,
            onBadgePlacementSelected = viewModel::setStreamBadgePlacement,
            onConfigureBadges = viewModel::startStreamBadgeQrMode,
            onShowInPlayerChange = viewModel::setShowBadgesInPlayer,
            onPlayerBadgeSourceSelected = viewModel::setPlayerBadgeSource,
            configureBadgesFocusRequester = streamBadgeQrFocusRequester
        )
    }
}
