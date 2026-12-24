package com.nuvio.tv.ui.screens.stream

import com.nuvio.tv.core.util.tr
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import com.nuvio.tv.core.server.PasteLinkServer
import com.nuvio.tv.ui.components.PhonePasteDialog

/** A direct video link, pasted from the phone or written here. It is never shown or logged. */
@Composable
internal fun PasteLinkDialog(onLink: (String) -> Unit, onDismiss: () -> Unit) {
    PhonePasteDialog(
        page = PasteLinkServer.VIDEO_LINK,
        help = tr("Con el celular en el mismo Wi-Fi, apunta la cámara al código, pega el enlace del video y toca ", "With your phone on the same Wi-Fi, point the camera at the code, paste the link of the video and tap ") +
            tr("Reproducir. También puedes escribirlo abajo con el teclado de la TV.", "Play. You can also type it below with the TV keyboard."),
        action = tr("Reproducir", "Play"),
        actionIcon = Icons.Rounded.PlayArrow,
        fieldIcon = Icons.Rounded.Link,
        onText = onLink,
        onDismiss = onDismiss
    )
}
