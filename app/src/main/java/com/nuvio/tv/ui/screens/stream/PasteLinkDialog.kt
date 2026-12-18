package com.nuvio.tv.ui.screens.stream

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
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
    val fieldFocus = remember { FocusRequester() }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var typed by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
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

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(NuvioTheme.radii.xl))
                .background(NuvioTheme.colors.BackgroundCard)
                .width(560.dp)
                .padding(NuvioTheme.spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.stream_paste_link_title),
                style = MaterialTheme.typography.headlineSmall,
                color = NuvioTheme.colors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(NuvioTheme.spacing.md))
            Text(
                text = stringResource(if (failed) R.string.stream_paste_link_unavailable else R.string.stream_paste_link_steps),
                style = MaterialTheme.typography.bodyMedium,
                color = NuvioTheme.colors.TextSecondary,
                textAlign = TextAlign.Center
            )
            qr?.let {
                Spacer(Modifier.height(NuvioTheme.spacing.md))
                Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.size(240.dp))
            }
            address?.let {
                Spacer(Modifier.height(NuvioTheme.spacing.sm))
                Text(text = it, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary)
            }
            Spacer(Modifier.height(NuvioTheme.spacing.lg))
            // Typed or pasted with the TV keyboard (or a phone remote app's keyboard).
            Card(
                onClick = {
                    editing = true
                    runCatching { fieldFocus.requestFocus() }
                    keyboard?.show()
                },
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                colors = CardDefaults.colors(
                    containerColor = NuvioTheme.colors.BackgroundElevated,
                    focusedContainerColor = NuvioTheme.colors.BackgroundElevated
                ),
                border = CardDefaults.border(
                    focusedBorder = Border(
                        border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                        shape = RoundedCornerShape(NuvioTheme.radii.md)
                    )
                ),
                shape = CardDefaults.shape(shape = RoundedCornerShape(NuvioTheme.radii.md)),
                scale = CardDefaults.scale(focusedScale = 1f)
            ) {
                androidx.compose.foundation.layout.Box(modifier = Modifier.padding(NuvioTheme.spacing.md)) {
                    androidx.compose.foundation.text.BasicTextField(
                        value = typed,
                        onValueChange = { typed = it; badLink = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(fieldFocus)
                            .focusProperties { canFocus = editing }
                            .onFocusChanged { if (!it.isFocused && editing) { editing = false; keyboard?.hide() } },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Go
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = { submitTyped() }, onDone = { submitTyped() }),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = NuvioTheme.colors.TextPrimary),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(NuvioTheme.colors.Primary),
                        decorationBox = { inner ->
                            if (typed.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.stream_paste_link_field),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NuvioTheme.colors.TextTertiary
                                )
                            }
                            inner()
                        }
                    )
                }
            }
            if (badLink) {
                Spacer(Modifier.height(NuvioTheme.spacing.xs))
                Text(
                    text = stringResource(R.string.stream_paste_link_invalid),
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.Error
                )
            }
            Spacer(Modifier.height(NuvioTheme.spacing.lg))
            androidx.compose.foundation.layout.Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(NuvioTheme.spacing.lg)) {
            Card(
                onClick = { submitTyped() },
                colors = CardDefaults.colors(
                    containerColor = NuvioTheme.colors.BackgroundElevated,
                    focusedContainerColor = NuvioTheme.colors.BackgroundElevated
                ),
                border = CardDefaults.border(
                    focusedBorder = Border(
                        border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                        shape = RoundedCornerShape(NuvioTheme.radii.md)
                    )
                ),
                shape = CardDefaults.shape(shape = RoundedCornerShape(NuvioTheme.radii.md)),
                scale = CardDefaults.scale(focusedScale = 1.05f)
            ) {
                Text(
                    text = stringResource(R.string.stream_paste_link_play),
                    style = MaterialTheme.typography.titleMedium,
                    color = NuvioTheme.colors.TextPrimary,
                    modifier = Modifier.padding(horizontal = NuvioTheme.spacing.xl, vertical = 12.dp)
                )
            }
            Card(
                onClick = onDismiss,
                colors = CardDefaults.colors(
                    containerColor = NuvioTheme.colors.BackgroundElevated,
                    focusedContainerColor = NuvioTheme.colors.BackgroundElevated
                ),
                border = CardDefaults.border(
                    focusedBorder = Border(
                        border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                        shape = RoundedCornerShape(NuvioTheme.radii.md)
                    )
                ),
                shape = CardDefaults.shape(shape = RoundedCornerShape(NuvioTheme.radii.md)),
                scale = CardDefaults.scale(focusedScale = 1.05f)
            ) {
                Text(
                    text = stringResource(R.string.stream_paste_link_close),
                    style = MaterialTheme.typography.titleMedium,
                    color = NuvioTheme.colors.TextPrimary,
                    modifier = Modifier.padding(horizontal = NuvioTheme.spacing.xl, vertical = 12.dp)
                )
            }
            }
        }
    }
}

/** Small pill next to "Reanudar desde": opens [PasteLinkDialog]. */
@Composable
internal fun PasteLinkButton(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .padding(bottom = NuvioTheme.spacing.sm)
            .height(36.dp),
        colors = CardDefaults.colors(
            containerColor = NuvioTheme.colors.BackgroundCard,
            focusedContainerColor = NuvioTheme.colors.BackgroundElevated
        ),
        border = CardDefaults.border(
            border = Border(
                border = androidx.compose.foundation.BorderStroke(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border),
                shape = RoundedCornerShape(20.dp)
            ),
            focusedBorder = Border(
                border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                shape = RoundedCornerShape(20.dp)
            )
        ),
        shape = CardDefaults.shape(shape = RoundedCornerShape(20.dp)),
        scale = CardDefaults.scale(focusedScale = 1.05f)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(horizontal = NuvioTheme.spacing.lg).height(36.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.tv.material3.Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.Link,
                contentDescription = null,
                tint = NuvioTheme.colors.TextPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(NuvioTheme.spacing.xs))
            Text(
                text = stringResource(R.string.stream_paste_link_button),
                style = MaterialTheme.typography.labelLarge,
                color = NuvioTheme.colors.TextPrimary
            )
        }
    }
}
