package com.nuvio.tv.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Power
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.cloudstorage.CloudSetupMode
import com.nuvio.tv.domain.model.AuthState
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.kai.KaiGlass
import com.nuvio.tv.ui.kai.KaiQrPage
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.screens.account.AccountViewModel
import com.nuvio.tv.ui.screens.account.SyncOverview
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme

/** Nuvio account, profiles and watching together. */
@Composable
internal fun ProfileSettingsContent(
    isPrimaryProfile: Boolean,
    onManageProfiles: () -> Unit,
    onSignIn: () -> Unit,
    onOpenWatchParty: (() -> Unit)?,
    initialFocusRequester: FocusRequester? = null
) {
    val entry = if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier
    SettingsScroll(
        title = "Perfil",
        explanation = "Tu cuenta de Nuvio y las personas que usan esta TV."
    ) {
        if (isPrimaryProfile) {
            AccountSection(entry = entry, onSignIn = onSignIn)
            SettingsActionRow(
                title = "Perfiles",
                subtitle = "Agrega a tu familia, cambia el nombre, la foto o el PIN de cada uno, o borra un perfil. Cada perfil guarda aparte su lista y lo que va viendo.",
                leadingIcon = Icons.Outlined.ManageAccounts,
                onClick = onManageProfiles
            )
        } else {
            SettingsActionRow(
                title = "Cuenta y perfiles",
                subtitle = "Se cambian desde el perfil principal de esta TV. Entra con ese perfil para editarlos.",
                leadingIcon = Icons.Outlined.ManageAccounts,
                onClick = {},
                modifier = entry
            )
        }
        if (onOpenWatchParty != null) {
            SettingsActionRow(
                title = "Ver en grupo",
                subtitle = "Pon la misma película con otra persona, cada quien en su casa: si uno pausa o adelanta, a los demás les pasa lo mismo.",
                leadingIcon = Icons.Outlined.Groups,
                onClick = onOpenWatchParty
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun AccountSection(entry: Modifier, onSignIn: () -> Unit, viewModel: AccountViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var askSignOut by remember { mutableStateOf(false) }
    when (val auth = uiState.authState) {
        is AuthState.FullAccount -> {
            AccountCard(email = auth.email, overview = uiState.syncOverview, loading = uiState.isSyncOverviewLoading)
            SettingsActionRow(
                title = "Cerrar sesión",
                subtitle = "Tu biblioteca y tu progreso siguen guardados en tu cuenta. En esta TV dejan de actualizarse hasta que vuelvas a entrar.",
                leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                onClick = { askSignOut = true },
                modifier = entry
            )
        }
        AuthState.SignedOut -> SettingsActionRow(
            title = "Iniciar sesión",
            subtitle = "Entra con la misma cuenta de Nuvio que usas en el celular y aquí aparecen tus perfiles, tus complementos, tu biblioteca y lo que estabas viendo.",
            leadingIcon = Icons.Outlined.VpnKey,
            onClick = onSignIn,
            modifier = entry
        )
        else -> SettingsActionRow(
            title = "Revisando tu cuenta",
            subtitle = "Un momento, estoy viendo si ya hay una sesión abierta en esta TV.",
            leadingIcon = Icons.Outlined.PersonOutline,
            onClick = {},
            modifier = entry
        )
    }
    if (askSignOut) {
        val stay = remember { FocusRequester() }
        LaunchedEffect(Unit) { stay.requestFocusAfterFrames() }
        NuvioDialog(
            onDismiss = { askSignOut = false },
            title = "¿Cerrar la sesión?",
            subtitle = "No se borra nada de tu cuenta. Para volver a ver aquí tus cosas tendrás que entrar de nuevo."
        ) {
            SettingsDialogActionRow {
                SettingsDialogActionButton(
                    text = "Quedarme",
                    onClick = { askSignOut = false },
                    primary = true,
                    modifier = Modifier.focusRequester(stay)
                )
                SettingsDialogActionButton(
                    text = "Cerrar sesión",
                    onClick = {
                        viewModel.signOut()
                        askSignOut = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun AccountCard(email: String, overview: SyncOverview?, loading: Boolean) {
    val ink = kaiInk()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .kaiGlass(KaiGlass.quiet(NuvioTheme.colors.isLight), settingsGroupShape())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = ink, modifier = Modifier.size(26.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Sesión iniciada",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = ink
            )
            Text(
                text = email,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = ink.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    overview != null -> listOf(
                        "${overview.totalAddons} complementos",
                        "${overview.totalLibrary} en la biblioteca",
                        "${overview.totalWatchProgress} a medio ver",
                        "${overview.totalWatchedItems} vistos"
                    ).joinToString("  ·  ")
                    loading -> "Contando lo que tienes guardado…"
                    else -> "Tus cosas se guardan solas en tu cuenta."
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = ink.copy(alpha = 0.7f)
            )
        }
    }
}

/** Services and accounts the videos come from. */
@Composable
internal fun CloudSettingsContent(initialFocusRequester: FocusRequester?) {
    val pages = buildList {
        add(
            SettingsPage(
                id = "debrid",
                name = "TorBox y servicios parecidos",
                explanation = "Conecta TorBox, Real-Debrid, Premiumize y otros para ver las fuentes sin esperar a que se descarguen, y elige cómo se ordenan.",
                icon = Icons.Outlined.CloudQueue,
                whole = true
            ) { requester -> DebridSettingsContent(initialFocusRequester = requester) }
        )
        add(
            SettingsPage(
                id = "servers",
                name = "Mis nubes y servidores",
                explanation = "Google Drive, TeraBox, WebDAV, Plex, Jellyfin y otros. Lo que tengas ahí aparece como una fuente más de cada episodio.",
                icon = Icons.Outlined.Dns,
                whole = true
            ) { requester -> ServersPages(requester) }
        )
        add(
            SettingsPage(
                id = "usenet",
                name = "Usenet",
                explanation = "Para quien paga un proveedor de Usenet: pon tu servidor y tu buscador y la app baja y reproduce sola, sin complementos.",
                icon = Icons.Outlined.Newspaper,
                whole = true
            ) { requester -> UsenetSettingsContent(initialFocusRequester = requester) }
        )
    }
    SettingsPages(
        title = "TorBox y nube",
        explanation = "De dónde salen los videos además de los complementos.",
        pages = pages,
        initialFocusRequester = initialFocusRequester
    )
}

/** The list of servers and accounts, and the page of the one that was opened. */
@Composable
private fun ServersPages(requester: FocusRequester) {
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val pageRequester = remember(openId) { FocusRequester() }
    val backToList = {
        openId = null
    }
    BackHandler(enabled = openId != null) { backToList() }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(openId) {
        if (first) first = false else (if (openId == null) requester else pageRequester).requestFocusAfterFrames()
    }
    val page = openId
    when {
        page == null -> MediaServersSettingsContent(initialFocusRequester = requester, onOpenServer = { openId = it })
        page.startsWith(CLOUD_ACCOUNT_PAGE_PREFIX) -> CloudAccountSettingsContent(
            accountId = page.removePrefix(CLOUD_ACCOUNT_PAGE_PREFIX),
            initialFocusRequester = pageRequester,
            onBack = backToList
        )
        else -> MediaServerSettingsContent(
            connectionId = page,
            initialFocusRequester = pageRequester,
            onOpenServer = { openId = it },
            onBack = backToList
        )
    }
}

/** Everything that is done with the phone in the hand. */
@Composable
internal fun PhoneSettingsContent(
    onNavigateToAddons: () -> Unit,
    initialFocusRequester: FocusRequester?,
    folders: SubtitleFoldersViewModel = hiltViewModel(),
    fonts: SubtitleFontsViewModel = hiltViewModel(),
    cloud: CloudStorageViewModel = hiltViewModel()
) {
    val fontImport by fonts.importState.collectAsStateWithLifecycle()
    var showLogs by remember { mutableStateOf(false) }
    SettingsScroll(
        title = "Mi celular",
        explanation = "Pasa cosas del celular a la TV. Los dos tienen que estar en el mismo Wi-Fi: sale un código, le apuntas la cámara y se abre una página."
    ) {
        SettingsActionRow(
            title = "Enviar subtítulos",
            subtitle = "Elige los archivos .ass o .srt en el celular y quedan guardados en la TV. La app los propone sola cuando veas ese episodio.",
            leadingIcon = Icons.Outlined.Subtitles,
            onClick = folders::startPhoneUpload,
            modifier = if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier
        )
        SettingsActionRow(
            title = "Enviar letras",
            subtitle = "Manda las fuentes (.ttf o .otf) que usan los subtítulos de los fansubs, para que los carteles y el karaoke se vean como deben.",
            leadingIcon = Icons.Outlined.FontDownload,
            onClick = fonts::startImport
        )
        SettingsActionRow(
            title = "Conectar una carpeta de mi celular o mi nube",
            subtitle = "Con una app como Round Sync, tu celular comparte una carpeta por WebDAV y la TV lee de ahí los videos, subtítulos y letras. También sirve para entrar a TeraBox y Google Drive.",
            leadingIcon = Icons.Outlined.FolderShared,
            onClick = { cloud.startSetup(CloudSetupMode.ACCOUNTS) }
        )
        SettingsActionRow(
            title = "Instalar complementos",
            subtitle = "Pega la dirección del complemento en el celular en vez de escribirla con el control. Se hace desde la lista de complementos.",
            leadingIcon = Icons.Outlined.Extension,
            onClick = onNavigateToAddons
        )
        SettingsActionRow(
            title = "Leer el diagnóstico en el celular",
            subtitle = "Abre los registros de la app: dentro hay un botón que los muestra en el celular, para leerlos cómodo o enviarlos si algo falla.",
            leadingIcon = Icons.Outlined.BugReport,
            onClick = { showLogs = true }
        )
    }
    PhoneUploadPage(folders)
    if (fontImport.isActive) {
        Dialog(onDismissRequest = fonts::stopImport, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            KaiQrPage(
                title = "Enviar letras a la TV",
                steps = listOf(
                    "Con el celular en el mismo Wi-Fi, apunta la cámara al código.",
                    "Elige el archivo de la letra (.ttf o .otf). La nueva letra queda puesta en tus subtítulos."
                ),
                qr = fontImport.qrCodeBitmap,
                address = fontImport.serverUrl,
                status = fontImport.error,
                onClose = fonts::stopImport
            )
        }
    }
    CloudSetupOverlay(cloud)
    CloudErrorToast(cloud)
    if (showLogs) AppLogsDialog(onDismiss = { showLogs = false })
}

/** What gives titles and links to the app. */
@Composable
internal fun AddonsSettingsContent(
    onNavigateToAddons: () -> Unit,
    onNavigateToPlugins: () -> Unit,
    showPlugins: Boolean,
    initialFocusRequester: FocusRequester?
) {
    SettingsPages(
        title = "Complementos",
        explanation = "Los complementos traen los catálogos, las fuentes para ver y los subtítulos. Sin ellos la app no tiene qué mostrar.",
        pages = buildList {
            add(
                SettingsPage(
                    id = "addons",
                    name = "Mis complementos",
                    explanation = "Mira los que tienes, instala otro, apaga el que no uses, cambia el orden y mide cuánto tarda en responder cada uno.",
                    icon = Icons.Outlined.Extension,
                    onOpen = onNavigateToAddons
                )
            )
            if (showPlugins) {
                add(
                    SettingsPage(
                        id = "plugins",
                        name = "Plugins",
                        explanation = "Buscadores de fuentes que corren dentro de la TV, sin servidor. Gastan más memoria que un complemento: en esta TV conviene tener pocos.",
                        icon = Icons.Outlined.Power,
                        onOpen = onNavigateToPlugins
                    )
                )
            }
        },
        initialFocusRequester = initialFocusRequester
    )
}
