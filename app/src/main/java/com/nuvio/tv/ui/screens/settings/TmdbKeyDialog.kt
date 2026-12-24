package com.nuvio.tv.ui.screens.settings

import com.nuvio.tv.core.util.tr
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Key
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.nuvio.tv.core.server.PastePage
import com.nuvio.tv.core.tmdb.TmdbKeyResult
import com.nuvio.tv.data.local.TmdbKeyStore
import com.nuvio.tv.ui.components.PhonePasteDialog
import kotlinx.coroutines.launch

private fun keyPage() = PastePage(
    title = tr("Tu clave de TMDB", "Your TMDB key"),
    help = tr("Es gratis. Entra a themoviedb.org con tu cuenta, abre Ajustes y luego API, copia la clave y pégala aquí.", "It is free. Sign in to themoviedb.org, open Settings and then API, copy the key and paste it here."),
    hint = tr("Clave de TMDB", "TMDB key"),
    button = tr("Enviar a la TV", "Send to the TV"),
    refused = tr("Eso no parece una clave de TMDB. Cópiala completa y vuelve a pegarla.", "That does not look like a TMDB key. Copy all of it and paste it again."),
    clean = TmdbKeyStore::find
)

/** Asks for the TMDB key and only closes once TMDB has said that it works. */
@Composable
internal fun TmdbKeyDialog(
    onSave: suspend (String) -> TmdbKeyResult,
    onSaved: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<TmdbKeyResult?>(null) }
    PhonePasteDialog(
        page = remember { keyPage() },
        help = tr("Es gratis. En el celular entra a themoviedb.org, crea tu cuenta y en Ajustes, API, copia tu clave. ", "It is free. On your phone go to themoviedb.org, create your account and in Settings, API, copy your key. ") +
            tr("Después apunta la cámara a este código y pégala. También puedes escribirla abajo.", "Then point the camera at this code and paste it. You can also type it below."),
        action = tr("Guardar", "Save"),
        actionIcon = Icons.Rounded.Check,
        fieldIcon = Icons.Rounded.Key,
        keyboardType = KeyboardType.Password,
        busy = busy,
        message = when {
            busy -> tr("Probando la clave con TMDB…", "Trying the key with TMDB…")
            result == TmdbKeyResult.REFUSED -> tr("TMDB dice que esa clave no existe. Revisa que la copiaste completa.", "TMDB says that key does not exist. Check that you copied all of it.")
            result == TmdbKeyResult.OFFLINE -> tr("No se pudo hablar con TMDB. Revisa el internet y prueba otra vez.", "TMDB could not be reached. Check your internet and try again.")
            result == TmdbKeyResult.NOT_A_KEY -> keyPage().refused
            else -> null
        },
        failed = !busy,
        onText = { key ->
            if (!busy) {
                busy = true
                scope.launch {
                    val answer = onSave(key)
                    result = answer
                    busy = false
                    if (answer == TmdbKeyResult.SAVED) onSaved()
                }
            }
        },
        onDismiss = onDismiss
    )
}
