package com.nuvio.tv.ui.screens.settings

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

private val KEY_PAGE = PastePage(
    title = "Tu clave de TMDB",
    help = "Es gratis. Entra a themoviedb.org con tu cuenta, abre Ajustes y luego API, copia la clave y pégala aquí.",
    hint = "Clave de TMDB",
    button = "Enviar a la TV",
    refused = "Eso no parece una clave de TMDB. Cópiala completa y vuelve a pegarla.",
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
        page = KEY_PAGE,
        help = "Es gratis. En el celular entra a themoviedb.org, crea tu cuenta y en Ajustes, API, copia tu clave. " +
            "Después apunta la cámara a este código y pégala. También puedes escribirla abajo.",
        action = "Guardar",
        actionIcon = Icons.Rounded.Check,
        fieldIcon = Icons.Rounded.Key,
        keyboardType = KeyboardType.Password,
        busy = busy,
        message = when {
            busy -> "Probando la clave con TMDB…"
            result == TmdbKeyResult.REFUSED -> "TMDB dice que esa clave no existe. Revisa que la copiaste completa."
            result == TmdbKeyResult.OFFLINE -> "No se pudo hablar con TMDB. Revisa el internet y prueba otra vez."
            result == TmdbKeyResult.NOT_A_KEY -> KEY_PAGE.refused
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
