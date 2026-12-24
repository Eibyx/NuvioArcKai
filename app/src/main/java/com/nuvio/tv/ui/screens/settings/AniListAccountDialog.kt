@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)
package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.util.tr
import com.nuvio.tv.data.anilist.AniListTvState
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.kai.KaiQrWindow
import com.nuvio.tv.ui.theme.NuvioTheme
import java.text.DateFormat
import java.util.Date

@Composable
internal fun AniListAccountDialog(state: AniListTvState, onConnect: () -> Unit, onDisconnect: () -> Unit,
    onSync: () -> Unit, onDismiss: () -> Unit, onConnectWithPhone: () -> Unit = {}) {
    // NuvioArcKai: the Auth Pin page on the TV (pinPageUrl) or LiteOG's optional HTTPS relay (authorizationUrl).
    val qrTarget = state.pinPageUrl ?: state.authorizationUrl
    if (qrTarget != null && !state.connected) {
        KaiQrWindow(
            title = tr("Conectar AniList", "Connect AniList"),
            steps = if (state.pinPageUrl != null) listOf(
                tr("Con el celular en el mismo Wi-Fi que la TV (uno de confianza, como el de tu casa), apunta la cámara al código. Se abre una página.", "With your phone on the same Wi-Fi as the TV (one you trust, like your home's), point the camera at the code. A page opens."),
                tr("Toca «Abrir AniList», entra a tu cuenta y autoriza a Nuvio. Copia entero el texto largo que te muestra.", "Tap “Open AniList”, sign in and authorize Nuvio. Copy all of the long text it shows."),
                tr("Vuelve a la página, escribe este código, pega el texto y envíalo a la TV:", "Go back to the page, type this code, paste the text and send it to the TV:")
            ) else listOf(stringResource(R.string.anilist_phone_instructions)),
            link = qrTarget,
            address = state.pinPageUrl,
            code = state.pinCode?.chunked(3)?.joinToString(" "),
            status = state.error ?: tr("Esperando a tu celular…", "Waiting for your phone…"),
            onClose = onDismiss
        )
        return
    }
    NuvioDialog(onDismiss = onDismiss, title = stringResource(R.string.anilist_name),
        subtitle = stringResource(R.string.anilist_description), width = 620.dp, suppressFirstKeyUp = false) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = com.nuvio.tv.ui.util.rememberRawSvgPainter(R.raw.anilist_logo, 40.dp),
                    contentDescription = stringResource(R.string.anilist_name),
                    modifier = Modifier.size(40.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                )
                Text(if (state.connected) stringResource(R.string.anilist_connected_as, state.accountName.orEmpty())
                    else stringResource(R.string.anilist_disconnected), color = NuvioTheme.colors.TextSecondary)
            }
            if (!state.configured) Text(stringResource(R.string.anilist_missing_config))
            state.error?.let { Text(it) }
            if (!state.connected && !state.pinAvailable)
                Text(stringResource(R.string.kai_anilist_pin_unavailable), color = NuvioTheme.colors.TextTertiary)
            if (!state.connected && state.configured && !com.nuvio.tv.data.anilist.AniListConfig.usesPhonePairing)
                Text(
                    if (state.pinAvailable) tr(
                        "Con el celular: escaneas un código y autorizas a Nuvio desde ahí, sin escribir tu clave en la TV. En esta TV: se abre la página de AniList y escribes con el control remoto.",
                        "With your phone: you scan a code and authorize Nuvio from there, without typing your password on the TV. On this TV: the AniList page opens and you type with the remote."
                    ) else stringResource(R.string.anilist_tv_browser_instructions),
                    color = NuvioTheme.colors.TextSecondary
                )
            state.lastSyncAt?.let { Text(stringResource(R.string.anilist_last_sync,
                DateFormat.getDateTimeInstance().format(Date(it)))) }
            if (state.pending > 0) Text(stringResource(R.string.anilist_pending, state.pending))
            if (state.syncing) Text(stringResource(R.string.anilist_syncing))
        }
        SettingsDialogActionRow {
                SettingsDialogActionButton(stringResource(R.string.action_close), onDismiss)
                if (state.connected) {
                    SettingsDialogActionButton(stringResource(R.string.anilist_sync_now), onSync)
                    SettingsDialogActionButton(stringResource(R.string.anilist_disconnect), onDisconnect)
                } else if (state.webAuthorizationUrl == null) {
                    if (state.pinAvailable) {
                        SettingsDialogActionButton(stringResource(R.string.kai_anilist_connect_phone), onConnectWithPhone, primary = true, opensHere = true)
                    }
                    if (state.configured) {
                        SettingsDialogActionButton(stringResource(R.string.kai_anilist_connect_tv), onConnect, primary = !state.pinAvailable, opensHere = !state.pinAvailable)
                    }
                }
        }
    }
}
