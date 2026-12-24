package com.nuvio.tv.ui.screens.stream

import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.KaiTextField
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.components.NuvioDialog
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.Link
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.qr.QrCodeGenerator
import com.nuvio.tv.core.server.DeviceIpAddress
import com.nuvio.tv.core.server.PasteLinkServer
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.channels.Channel

/**
 * Shows a QR code for a phone page where a direct video link is pasted. The LAN page lives only
 * while this dialog is open. The received link goes to [onLink]; it is never shown or logged.
 */
@Composable
internal fun PasteLinkDialog(onLink: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val currentOnLink by rememberUpdatedState(onLink)
    val links = remember { Channel<String>(Channel.CONFLATED) }
    var address by remember { mutableStateOf<String?>(null) }
    var qr by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var failed by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var typed by remember { mutableStateOf("") }
    var badLink by remember { mutableStateOf(false) }
    fun submitTyped() {
        val link = PasteLinkServer.cleanLink(typed)
        if (link == null) {
            badLink = true
        } else {
            keyboard?.hide()
            currentOnLink(link)
        }
    }

    DisposableEffect(Unit) {
        val ip = DeviceIpAddress.get(context)
        val server = if (ip != null) PasteLinkServer.start(onLink = { links.trySend(it) }) else null
        if (server == null || ip == null) {
            failed = true
        } else {
            val url = "http://$ip:${server.listeningPort}${server.path}"
            address = url
            qr = runCatching { QrCodeGenerator.generate(url, 420, margin = 1) }.getOrNull()
        }
        onDispose { runCatching { server?.stop() } }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
        for (link in links) {
            currentOnLink(link)
        }
    }

    NuvioDialog(
        onDismiss = onDismiss,
        title = "Pegar un enlace",
        titleTextAlign = TextAlign.Center,
        width = 640.dp,
        usePlatformDefaultWidth = false,
        contentPadding = 26.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            qr?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(172.dp).clip(RoundedCornerShape(18.dp))
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (failed) "Escríbelo aquí mismo" else "Desde el celular o desde aquí",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = kaiInk()
                )
                Text(
                    text = if (failed) {
                        "La TV no está conectada al Wi-Fi, así que el código para el celular no se puede mostrar."
                    } else {
                        "Con el celular en el mismo Wi-Fi, apunta la cámara al código, pega el enlace del video y toca " +
                            "Reproducir. También puedes escribirlo abajo con el teclado de la TV."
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
            onValueChange = { typed = it; badLink = false },
            hint = "https://",
            icon = Icons.Rounded.Link,
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Go,
            onDone = { submitTyped() },
            focusRequester = focusRequester
        )
        if (badLink) {
            Text(
                text = "Eso no parece un enlace de video. Tiene que empezar con http:// o https://",
                style = MaterialTheme.typography.bodySmall,
                color = NuvioTheme.colors.Error
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth()
        ) {
            KaiPill(
                text = "Reproducir",
                icon = Icons.Rounded.PlayArrow,
                onClick = { submitTyped() },
                enabled = typed.isNotBlank(),
                height = 40.dp,
                fontSize = 14.sp
            )
            KaiPill(text = "Cerrar", onClick = onDismiss, height = 40.dp, fontSize = 14.sp)
        }
    }
}
