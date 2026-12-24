package com.nuvio.tv.ui.components

import com.nuvio.tv.core.util.tr
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.qr.QrCodeGenerator
import com.nuvio.tv.core.server.DeviceIpAddress
import com.nuvio.tv.core.server.PasteLinkServer
import com.nuvio.tv.core.server.PastePage
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.KaiTextField
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.channels.Channel

/**
 * Asks for a text that is long to write with a remote: the phone opens [page] with the code and
 * pastes it there, or it is written here. The LAN page lives only while this is open. What comes
 * goes to [onText]; it is never logged.
 */
@Composable
internal fun PhonePasteDialog(
    page: PastePage,
    help: String,
    action: String,
    actionIcon: ImageVector,
    fieldIcon: ImageVector,
    onText: (String) -> Unit,
    onDismiss: () -> Unit,
    /** What to tell about the last text, and whether it is bad news. */
    message: String? = null,
    failed: Boolean = false,
    busy: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Uri
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val currentOnText by rememberUpdatedState(onText)
    val texts = remember { Channel<String>(Channel.CONFLATED) }
    val field = remember { FocusRequester() }
    val send = remember { FocusRequester() }
    var address by remember { mutableStateOf<String?>(null) }
    var code by remember { mutableStateOf<Bitmap?>(null) }
    var noWifi by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    var refused by remember { mutableStateOf(false) }
    fun submit() {
        if (busy) return
        val text = page.clean(typed)
        refused = text == null
        if (text != null) {
            keyboard?.hide()
            currentOnText(text)
        }
    }

    DisposableEffect(Unit) {
        val ip = DeviceIpAddress.get(context)
        val server = if (ip != null) PasteLinkServer.start(onLink = { texts.trySend(it) }, page = page) else null
        if (server == null || ip == null) {
            noWifi = true
        } else {
            val url = "http://$ip:${server.listeningPort}${server.path}"
            address = url
            code = runCatching { QrCodeGenerator.generate(url, 420, margin = 1) }.getOrNull()
        }
        onDispose { runCatching { server?.stop() } }
    }
    LaunchedEffect(Unit) {
        runCatching { field.requestFocus() }
        for (text in texts) {
            refused = false
            currentOnText(text)
        }
    }

    NuvioDialog(
        onDismiss = onDismiss,
        title = page.title,
        titleTextAlign = TextAlign.Center,
        width = 640.dp,
        usePlatformDefaultWidth = false,
        contentPadding = 26.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            code?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(172.dp).clip(RoundedCornerShape(18.dp))
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (noWifi) tr("Escríbelo aquí mismo", "Type it right here") else tr("Desde el celular o desde aquí", "From your phone or from here"),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = kaiInk()
                )
                Text(
                    text = if (noWifi) {
                        tr("La TV no está conectada al Wi-Fi, así que el código para el celular no se puede mostrar.", "The TV is not on Wi-Fi, so the code for your phone cannot be shown.")
                    } else {
                        help
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
                    color = kaiInk().copy(alpha = 0.8f)
                )
                address?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = kaiInk().copy(alpha = 0.6f)
                    )
                }
            }
        }
        KaiTextField(
            value = typed,
            onValueChange = { typed = it; refused = false },
            hint = page.hint,
            icon = fieldIcon,
            keyboardType = keyboardType,
            imeAction = ImeAction.Go,
            onDone = { submit() },
            focusRequester = field
        )
        val line = if (refused) page.refused else message
        if (line != null) {
            Text(
                text = line,
                style = MaterialTheme.typography.bodySmall,
                color = if (refused || failed) NuvioTheme.colors.Error else kaiInk().copy(alpha = 0.8f)
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            // With something written, Down goes to what keeps it and not to the button that closes.
            modifier = Modifier
                .fillMaxWidth()
                .focusProperties { onEnter = { if (typed.isNotBlank() && !busy) send.requestFocus() } }
                .focusGroup()
        ) {
            KaiPill(
                text = action,
                icon = actionIcon,
                onClick = { submit() },
                modifier = Modifier.focusRequester(send),
                enabled = typed.isNotBlank() && !busy,
                height = 40.dp,
                fontSize = 14.sp
            )
            KaiPill(text = tr("Cerrar", "Close"), onClick = onDismiss, height = 40.dp, fontSize = 14.sp)
        }
    }
}
