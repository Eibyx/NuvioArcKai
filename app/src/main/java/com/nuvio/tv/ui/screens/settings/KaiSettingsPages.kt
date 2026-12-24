package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.core.util.tr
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
        title = tr("Perfil", "Profile"),
        explanation = tr("Tu cuenta de Nuvio y las personas que usan esta TV.", "Your Nuvio account and the people who use this TV.")
    ) {
        if (isPrimaryProfile) {
            AccountSection(entry = entry, onSignIn = onSignIn)
            SettingsActionRow(
                title = tr("Perfiles", "Profiles"),
                subtitle = tr("Agrega a tu familia, cambia el nombre, la foto o el PIN de cada uno, o borra un perfil. Cada perfil guarda aparte su lista y lo que va viendo.", "Add your family, change the name, picture or PIN of each one, or delete a profile. Each profile keeps its own list and what it is watching."),
                leadingIcon = Icons.Outlined.ManageAccounts,
                onClick = onManageProfiles
            )
        } else {
            SettingsActionRow(
                title = tr("Cuenta y perfiles", "Account and profiles"),
                subtitle = tr("Se cambian desde el perfil principal de esta TV. Entra con ese perfil para editarlos.", "They are changed from the main profile of this TV. Switch to that profile to edit them."),
                leadingIcon = Icons.Outlined.ManageAccounts,
                onClick = {},
                modifier = entry
            )
        }
        if (onOpenWatchParty != null) {
            SettingsActionRow(
                title = tr("Ver en grupo", "Watch together"),
                subtitle = tr("Pon la misma película con otra persona, cada quien en su casa: si uno pausa o adelanta, a los demás les pasa lo mismo.", "Play the same movie with someone else, each at home: when one pauses or skips, it happens to everyone."),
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
                title = tr("Cerrar sesión", "Sign out"),
                subtitle = tr("Tu biblioteca y tu progreso siguen guardados en tu cuenta. En esta TV dejan de actualizarse hasta que vuelvas a entrar.", "Your library and progress stay in your account. This TV stops updating them until you sign in again."),
                leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                onClick = { askSignOut = true },
                modifier = entry
            )
        }
        AuthState.SignedOut -> SettingsActionRow(
            title = tr("Iniciar sesión", "Sign in"),
            subtitle = tr("Entra con la misma cuenta de Nuvio que usas en el celular y aquí aparecen tus perfiles, tus complementos, tu biblioteca y lo que estabas viendo.", "Sign in with the same Nuvio account you use on your phone and your profiles, add-ons, library and what you were watching show up here."),
            leadingIcon = Icons.Outlined.VpnKey,
            onClick = onSignIn,
            modifier = entry
        )
        else -> SettingsActionRow(
            title = tr("Revisando tu cuenta", "Checking your account"),
            subtitle = tr("Un momento, estoy viendo si ya hay una sesión abierta en esta TV.", "One moment, checking whether this TV is already signed in."),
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
            title = tr("¿Cerrar la sesión?", "Sign out?"),
            subtitle = tr("No se borra nada de tu cuenta. Para volver a ver aquí tus cosas tendrás que entrar de nuevo.", "Nothing is deleted from your account. To see your things here again you will have to sign in.")
        ) {
            SettingsDialogActionRow {
                SettingsDialogActionButton(
                    text = tr("Quedarme", "Stay"),
                    onClick = { askSignOut = false },
                    primary = true,
                    modifier = Modifier.focusRequester(stay)
                )
                SettingsDialogActionButton(
                    text = tr("Cerrar sesión", "Sign out"),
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
                text = tr("Sesión iniciada", "Signed in"),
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
                        tr("${overview.totalAddons} complementos", "${overview.totalAddons} add-ons"),
                        tr("${overview.totalLibrary} en la biblioteca", "${overview.totalLibrary} in the library"),
                        tr("${overview.totalWatchProgress} a medio ver", "${overview.totalWatchProgress} half watched"),
                        tr("${overview.totalWatchedItems} vistos", "${overview.totalWatchedItems} watched")
                    ).joinToString("  ·  ")
                    loading -> tr("Contando lo que tienes guardado…", "Counting what you have saved…")
                    else -> tr("Tus cosas se guardan solas en tu cuenta.", "Your things are saved to your account by themselves.")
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
                name = tr("TorBox y servicios parecidos", "TorBox and similar services"),
                explanation = tr("Conecta TorBox, Real-Debrid, Premiumize y otros para ver las fuentes sin esperar a que se descarguen, y elige cómo se ordenan.", "Connect TorBox, Real-Debrid, Premiumize and others to play sources without waiting for a download, and choose how they are sorted."),
                icon = Icons.Outlined.CloudQueue,
                whole = true
            ) { requester -> DebridSettingsContent(initialFocusRequester = requester) }
        )
        add(
            SettingsPage(
                id = "servers",
                name = tr("Mis nubes y servidores", "My clouds and servers"),
                explanation = tr("Google Drive, TeraBox, WebDAV, Plex, Jellyfin y otros. Lo que tengas ahí aparece como una fuente más de cada episodio.", "Google Drive, TeraBox, WebDAV, Plex, Jellyfin and others. What you have there shows as one more source of each episode."),
                icon = Icons.Outlined.Dns,
                whole = true
            ) { requester -> ServersPages(requester) }
        )
        add(
            SettingsPage(
                id = "usenet",
                name = "Usenet",
                explanation = tr("Para quien paga un proveedor de Usenet: pon tu servidor y tu buscador y la app baja y reproduce sola, sin complementos.", "For those who pay for a Usenet provider: enter your server and your indexer and the app downloads and plays by itself, without add-ons."),
                icon = Icons.Outlined.Newspaper,
                whole = true
            ) { requester -> UsenetSettingsContent(initialFocusRequester = requester) }
        )
    }
    SettingsPages(
        title = tr("TorBox y nube", "TorBox and cloud"),
        explanation = tr("De dónde salen los videos además de los complementos.", "Where videos come from besides the add-ons."),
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
        title = tr("Mi celular", "My phone"),
        explanation = tr("Pasa cosas del celular a la TV. Los dos tienen que estar en el mismo Wi-Fi: sale un código, le apuntas la cámara y se abre una página.", "Send things from your phone to the TV. Both have to be on the same Wi-Fi: a code shows, you point the camera at it and a page opens.")
    ) {
        SettingsActionRow(
            title = tr("Enviar subtítulos", "Send subtitles"),
            subtitle = tr("Elige los archivos .ass o .srt en el celular y quedan guardados en la TV. La app los propone sola cuando veas ese episodio.", "Choose the .ass or .srt files on your phone and they are saved on the TV. The app suggests them by itself when you watch that episode."),
            leadingIcon = Icons.Outlined.Subtitles,
            onClick = folders::startPhoneUpload,
            modifier = if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier
        )
        SettingsActionRow(
            title = tr("Enviar letras", "Send fonts"),
            subtitle = tr("Manda las fuentes (.ttf o .otf) que usan los subtítulos de los fansubs, para que los carteles y el karaoke se vean como deben.", "Send the fonts (.ttf or .otf) that fansub subtitles use, so signs and karaoke look as they should."),
            leadingIcon = Icons.Outlined.FontDownload,
            onClick = fonts::startImport
        )
        SettingsActionRow(
            title = tr("Conectar una carpeta de mi celular o mi nube", "Connect a folder of my phone or my cloud"),
            subtitle = tr("Con una app como Round Sync, tu celular comparte una carpeta por WebDAV y la TV lee de ahí los videos, subtítulos y letras. También sirve para entrar a TeraBox y Google Drive.", "With an app such as Round Sync, your phone shares a folder over WebDAV and the TV reads videos, subtitles and fonts from it. It also works to sign in to TeraBox and Google Drive."),
            leadingIcon = Icons.Outlined.FolderShared,
            onClick = { cloud.startSetup(CloudSetupMode.ACCOUNTS) }
        )
        SettingsActionRow(
            title = tr("Instalar complementos", "Install add-ons"),
            subtitle = tr("Pega la dirección del complemento en el celular en vez de escribirla con el control. Se hace desde la lista de complementos.", "Paste the add-on address on your phone instead of typing it with the remote. It is done from the list of add-ons."),
            leadingIcon = Icons.Outlined.Extension,
            onClick = onNavigateToAddons
        )
        SettingsActionRow(
            title = tr("Leer el diagnóstico en el celular", "Read the diagnostics on my phone"),
            subtitle = tr("Abre los registros de la app: dentro hay un botón que los muestra en el celular, para leerlos cómodo o enviarlos si algo falla.", "Opens the app logs: a button inside shows them on your phone, to read them comfortably or send them if something fails."),
            leadingIcon = Icons.Outlined.BugReport,
            onClick = { showLogs = true }
        )
    }
    PhoneUploadPage(folders)
    if (fontImport.isActive) {
        Dialog(onDismissRequest = fonts::stopImport, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            KaiQrPage(
                title = tr("Enviar letras a la TV", "Send fonts to the TV"),
                steps = listOf(
                    tr("Con el celular en el mismo Wi-Fi, apunta la cámara al código.", "With your phone on the same Wi-Fi, point the camera at the code."),
                    tr("Elige el archivo de la letra (.ttf o .otf). La nueva letra queda puesta en tus subtítulos.", "Choose the font file (.ttf or .otf). The new font is set for your subtitles.")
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
        title = tr("Complementos", "Add-ons"),
        explanation = tr("Los complementos traen los catálogos, las fuentes para ver y los subtítulos. Sin ellos la app no tiene qué mostrar.", "Add-ons bring the catalogs, the sources and the subtitles. Without them the app has nothing to show."),
        pages = buildList {
            add(
                SettingsPage(
                    id = "addons",
                    name = tr("Mis complementos", "My add-ons"),
                    explanation = tr("Mira los que tienes, instala otro, apaga el que no uses, cambia el orden y mide cuánto tarda en responder cada uno.", "See the ones you have, install another, turn off the ones you do not use, change the order and measure how long each takes to answer."),
                    icon = Icons.Outlined.Extension,
                    onOpen = onNavigateToAddons
                )
            )
            if (showPlugins) {
                add(
                    SettingsPage(
                        id = "plugins",
                        name = "Plugins",
                        explanation = tr("Buscadores de fuentes que corren dentro de la TV, sin servidor. Gastan más memoria que un complemento: en esta TV conviene tener pocos.", "Source finders that run inside the TV, without a server. They use more memory than an add-on: on this TV it is better to have few."),
                        icon = Icons.Outlined.Power,
                        onOpen = onNavigateToPlugins
                    )
                )
            }
        },
        initialFocusRequester = initialFocusRequester
    )
}
