@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.nuvio.tv.core.util.tr
import com.nuvio.tv.domain.model.AppFont
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.kai.KaiAppearance
import com.nuvio.tv.ui.kai.KaiFullPage
import com.nuvio.tv.ui.kai.KaiQrPage
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.getFontFamily

/** The font of every text of the app: one of its own, or a .ttf or .otf file of the user. */
@Composable
internal fun AppFontDialog(
    fonts: List<AppFont>,
    selected: AppFont,
    onSelect: (AppFont) -> Unit,
    onDismiss: () -> Unit,
    viewModel: AppFontViewModel = hiltViewModel()
) {
    val files by viewModel.files.collectAsStateWithLifecycle()
    val folder by viewModel.folder.collectAsStateWithLifecycle()
    val phone by viewModel.phone.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(message) {
        message?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); viewModel.clearMessage() }
    }

    fun refused() = Toast.makeText(
        context,
        tr("Sin ese permiso la app no puede ver tus archivos. Puedes enviar la letra desde el celular.", "Without that permission the app cannot see your files. You can send the font from your phone."),
        Toast.LENGTH_LONG
    ).show()

    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.openDrives() else refused()
    }
    val allFiles = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (viewModel.canReadFiles()) viewModel.openDrives() else refused()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        viewModel.use(result.data?.data)
    }
    val fromFiles: () -> Unit = {
        val system = viewModel.pickerIntent()
        val permission = viewModel.allFilesIntent()
        when {
            viewModel.canReadFiles() -> viewModel.openDrives()
            system != null -> runCatching { picker.launch(system) }.onFailure { refused() }
            android.os.Build.VERSION.SDK_INT < 30 -> storagePermission.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
            permission != null -> runCatching { allFiles.launch(permission) }.onFailure { refused() }
            else -> refused()
        }
    }

    val families = files.map { it.family }.distinct()
    val own = KaiAppearance.ownFont?.takeIf { it in families }
    val current = own?.let { fonts.size + families.indexOf(it) } ?: fonts.indexOf(selected).coerceAtLeast(0)
    val start = remember { current }
    val focus = remember { FocusRequester() }

    NuvioDialog(
        onDismiss = onDismiss,
        title = tr("Letra de la app", "App font"),
        subtitle = tr("Cambia la letra de todos los menús y textos. Se ve al instante.", "Changes the font of every menu and text. It shows right away."),
        width = 560.dp,
        suppressFirstKeyUp = false
    ) {
        // From inside the window: before it is on screen, the system would move the focus to the first row.
        LaunchedEffect(Unit) { focus.requestFocusAfterFrames(4) }
        LazyColumn(
            state = rememberLazyListState(initialFirstVisibleItemIndex = start),
            modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
            verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm),
            contentPadding = PaddingValues(vertical = NuvioTheme.spacing.xs)
        ) {
            items(fonts, key = { it.name }) { font ->
                FontOption(
                    fontFamily = getFontFamily(font),
                    label = font.displayName,
                    selected = own == null && font == selected,
                    onClick = {
                        KaiAppearance.chooseOwnFont(null)
                        onSelect(font)
                    },
                    modifier = if (fonts.indexOf(font) == start) Modifier.focusRequester(focus) else Modifier
                )
            }
            items(families, key = { "own-$it" }) { family ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
                ) {
                    FontOption(
                        fontFamily = remember(family, files) { viewModel.fontFamily(family) },
                        label = family,
                        selected = family == own,
                        onClick = { viewModel.choose(family) },
                        modifier = Modifier
                            .weight(1f)
                            .then(if (fonts.size + families.indexOf(family) == start) Modifier.focusRequester(focus) else Modifier)
                    )
                    FontActionCard(
                        icon = Icons.Outlined.Delete,
                        label = tr("Quitar $family", "Remove $family"),
                        onClick = { viewModel.remove(family) }
                    )
                }
            }
            item(key = "files") {
                FontActionCard(
                    icon = Icons.Outlined.FolderOpen,
                    label = tr("Traer una letra de la TV o de un USB", "Bring a font from the TV or a USB drive"),
                    showLabel = true,
                    onClick = fromFiles,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item(key = "phone") {
                FontActionCard(
                    icon = Icons.Default.QrCode2,
                    label = tr("Enviar una letra desde mi celular", "Send a font from my phone"),
                    showLabel = true,
                    onClick = viewModel::startPhone,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    folder?.let { FontFolderPage(it, viewModel) }

    if (phone.isActive) {
        Dialog(onDismissRequest = viewModel::stopPhone, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            KaiQrPage(
                title = tr("Tu letra para toda la app", "Your font for the whole app"),
                steps = listOf(
                    tr("Con el celular en el mismo Wi-Fi, apunta la cámara al código.", "With your phone on the same Wi-Fi, point the camera at the code."),
                    tr("Elige el archivo de la letra (.ttf u .otf). La app cambia en cuanto llega.", "Choose the font file (.ttf or .otf). The app changes as soon as it arrives."),
                    tr("Si tiene un archivo aparte para la negrita, envíalo también.", "If it has a separate file for the bold, send it too.")
                ),
                qr = phone.qrCodeBitmap,
                address = phone.serverUrl,
                status = phone.error ?: own?.let { tr("Puesta ahora: $it", "In use now: $it") },
                closeText = tr("Listo", "Done"),
                onClose = viewModel::stopPhone
            )
        }
    }
}

/** The folders and the fonts of a drive of the TV. */
@Composable
private fun FontFolderPage(state: FontFolder, viewModel: AppFontViewModel) {
    Dialog(onDismissRequest = viewModel::up, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BackHandler { viewModel.up() }
        val first = remember { FocusRequester() }
        LaunchedEffect(state.folder, state.loading) { first.requestFocusAfterFrames() }
        KaiFullPage {
            Column(
                Modifier.align(Alignment.TopCenter).widthIn(max = 780.dp).fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 32.dp)
            ) {
                SettingsDetailHeader(
                    title = tr("Elige tu letra", "Choose your font"),
                    subtitle = state.folder?.absolutePath ?: tr("¿Dónde está el archivo?", "Where is the file?")
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 16.dp)) {
                    item(key = "up") {
                        SettingsActionRow(
                            title = if (state.folder == null) tr("Volver", "Back") else tr("Subir una carpeta", "Up one folder"),
                            subtitle = null,
                            leadingIcon = Icons.Default.ArrowUpward,
                            onClick = viewModel::up,
                            modifier = Modifier.focusRequester(first)
                        )
                    }
                    items(state.fonts, key = { "f-${it.path}" }) { file ->
                        SettingsActionRow(
                            title = file.name,
                            subtitle = null,
                            leadingIcon = Icons.Outlined.FontDownload,
                            onClick = { viewModel.use(file) }
                        )
                    }
                    items(state.folders, key = { "d-${it.first.path}" }) { (target, name) ->
                        SettingsActionRow(title = name, subtitle = null, leadingIcon = Icons.Default.Folder, onClick = { viewModel.open(target) })
                    }
                    if (!state.loading && state.fonts.isEmpty() && state.folders.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                tr("Aquí no hay letras .ttf u .otf.", "There are no .ttf or .otf fonts here."),
                                color = kaiInk().copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}
