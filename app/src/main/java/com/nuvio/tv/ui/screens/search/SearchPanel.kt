package com.nuvio.tv.ui.screens.search

import com.nuvio.tv.core.util.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.core.qr.QrCodeGenerator
import com.nuvio.tv.core.server.DeviceIpAddress
import com.nuvio.tv.core.server.PhoneTypingServer
import com.nuvio.tv.ui.kai.KaiGlass
import com.nuvio.tv.ui.kai.KaiPill
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiQrPage
import com.nuvio.tv.ui.kai.KaiTextField
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiOnSolid
import com.nuvio.tv.ui.kai.kaiSolid
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.channels.Channel

private val LETTERS = "abcdefghijklmnñopqrstuvwxyz".map(Char::toString)
private val SIGNS = "1234567890-:'.,&!?/+()áéíóú".map(Char::toString)
private const val COLUMNS = 6
private val KEY_SHAPE = RoundedCornerShape(12.dp)
private val KEY_HEIGHT = 36.dp
private val KEY_GAP = 6.dp

/** Left side of the search page: what is being searched, the letters and the ways to write it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    keysRequester: FocusRequester,
    fieldRequester: FocusRequester,
    canSpeak: Boolean,
    listening: Boolean,
    onSpeak: () -> Unit,
    onWriteOnPhone: () -> Unit,
    recent: List<String>,
    onRecent: (String) -> Unit,
    onForget: (String) -> Unit,
    onForgetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ink = kaiInk()
    Column(modifier.focusGroup(), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        KaiTextField(
            value = query,
            onValueChange = onQueryChange,
            hint = tr("¿Qué quieres ver?", "What do you want to watch?"),
            icon = Icons.Rounded.Search,
            imeAction = ImeAction.Search,
            onDone = onSubmit,
            focusRequester = fieldRequester
        )
        Letters(
            onKey = { onQueryChange(query + it) },
            onSpace = { if (query.isNotEmpty() && !query.endsWith(' ')) onQueryChange("$query ") },
            onErase = { if (query.isNotEmpty()) onQueryChange(query.dropLast(1)) },
            onEraseAll = { if (query.isNotEmpty()) onQueryChange("") },
            modifier = Modifier.focusRequester(keysRequester)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (canSpeak) {
                KaiPill(
                    text = if (listening) tr("Te escucho", "Listening") else tr("Hablar", "Speak"),
                    icon = Icons.Rounded.Mic,
                    selected = listening,
                    onClick = onSpeak,
                    height = 36.dp,
                    modifier = Modifier.weight(0.72f)
                )
            }
            KaiPill(
                text = tr("Escribir en mi celular", "Type on my phone"),
                icon = Icons.Rounded.PhoneAndroid,
                onClick = onWriteOnPhone,
                height = 36.dp,
                modifier = Modifier.weight(1f)
            )
        }
        if (recent.isNotEmpty()) {
            Column(Modifier.padding(top = 3.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = tr("Búsquedas recientes", "Recent searches"),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = ink
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    maxLines = 2
                ) {
                    recent.take(5).forEach { text ->
                        KaiPill(
                            text = if (text.length > 22) text.take(21) + "…" else text,
                            onClick = { onRecent(text) },
                            // Holding the key forgets just this one.
                            onLongClick = { onForget(text) },
                            height = 27.dp,
                            fontSize = 12.sp
                        )
                    }
                    KaiPill(text = tr("Olvidar todas", "Forget all"), onClick = onForgetAll, height = 27.dp, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun Letters(
    onKey: (String) -> Unit,
    onSpace: () -> Unit,
    onErase: () -> Unit,
    onEraseAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var signs by remember { mutableStateOf(false) }
    val first = remember { FocusRequester() }
    Column(
        modifier = modifier.focusRestorer(first).focusGroup(),
        verticalArrangement = Arrangement.spacedBy(KEY_GAP)
    ) {
        val keys = if (signs) SIGNS else LETTERS
        val rows = keys.chunked(COLUMNS)
        rows.forEachIndexed { row, line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KEY_GAP)) {
                line.forEachIndexed { column, key ->
                    Key(
                        text = key,
                        onClick = { onKey(key) },
                        modifier = Modifier
                            .weight(1f)
                            .then(if (row == 0 && column == 0) Modifier.focusRequester(first) else Modifier)
                    )
                }
                if (row == rows.lastIndex) {
                    // The last line has three letters: the change of keys and the eraser end it.
                    Key(text = if (signs) "abc" else "123", onClick = { signs = !signs }, small = true, modifier = Modifier.weight(1f))
                    Key(
                        text = tr("borrar", "delete"),
                        onClick = onErase,
                        onLongClick = onEraseAll,
                        small = true,
                        modifier = Modifier.weight(2f)
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KEY_GAP)) {
            Key(text = tr("espacio", "space"), onClick = onSpace, small = true, modifier = Modifier.weight(4f))
            Key(text = tr("vaciar", "clear"), onClick = onEraseAll, small = true, modifier = Modifier.weight(2f))
        }
    }
}

@Composable
private fun Key(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    small: Boolean = false
) {
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    KaiPressable(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = KEY_SHAPE,
        focusedScale = 1.06f,
        modifier = modifier.semantics { contentDescription = text },
        contentAlignment = Alignment.Center
    ) { focused ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(KEY_HEIGHT)
                .then(if (focused) Modifier.background(kaiSolid(), KEY_SHAPE) else Modifier.kaiGlass(glass, KEY_SHAPE)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (small) 12.5.sp else 16.sp,
                    fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (focused) kaiOnSolid() else kaiInk(),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** The code that opens on the phone the page to write what to search. */
@Composable
internal fun PhoneTypingDialog(onText: (String) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val latestOnText by rememberUpdatedState(onText)
    val texts = remember { Channel<String>(Channel.CONFLATED) }
    var address by remember { mutableStateOf<String?>(null) }
    var qr by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var failed by remember { mutableStateOf(false) }
    var written by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val ip = DeviceIpAddress.get(context)
        val server = if (ip != null) PhoneTypingServer.start(onText = { texts.trySend(it) }) else null
        if (server == null || ip == null) {
            failed = true
        } else {
            val url = "http://$ip:${server.listeningPort}${server.path}"
            address = "http://$ip:${server.listeningPort}"
            qr = runCatching { QrCodeGenerator.generate(url, 420, margin = 1) }.getOrNull()
        }
        onDispose { runCatching { server?.stop() } }
    }
    LaunchedEffect(Unit) {
        for (text in texts) {
            written = text
            latestOnText(text)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        KaiQrPage(
            title = tr("Escribe desde tu celular", "Type from your phone"),
            steps = if (failed) {
                listOf(tr("La TV no está conectada al Wi-Fi, así que el código no se puede mostrar. Conéctala y vuelve a entrar.", "The TV is not on Wi-Fi, so the code cannot be shown. Connect it and come back."))
            } else {
                listOf(
                    tr("Conecta el celular al mismo Wi-Fi que la TV.", "Connect your phone to the same Wi-Fi as the TV."),
                    tr("Apunta la cámara al código y abre la página.", "Point the camera at the code and open the page."),
                    tr("Escribe el nombre. Los resultados aparecen aquí mientras escribes.", "Type the name. Results show here as you type.")
                )
            },
            qr = qr,
            address = null,
            status = written?.let { tr("Buscando «$it»", "Searching “$it”") },
            onClose = onDismiss,
            closeText = if (written != null) tr("Ver los resultados", "See the results") else tr("Cerrar", "Close")
        )
    }
}
