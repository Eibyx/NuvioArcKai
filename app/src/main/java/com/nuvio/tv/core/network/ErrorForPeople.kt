package com.nuvio.tv.core.network

import com.nuvio.tv.core.util.tr

/**
 * What went wrong, said to the person in front of the TV. The servers and the network library answer
 * with things like "Method Not Allowed", "timeout" or nothing at all; [NetworkResult.Error.message]
 * keeps those, because other code reads them.
 */
fun NetworkResult.Error.forPeople(): String = errorForPeople(message, code)

internal fun errorForPeople(message: String, code: Int?): String {
    fun says(vararg parts: String) = parts.any { message.contains(it, ignoreCase = true) }
    return when {
        code == 401 || code == 403 -> tr(
            "El servidor no dio permiso ($code). Revisa el enlace o la clave.",
            "The server did not allow it ($code). Check the link or the key."
        )
        code == 404 -> tr("Ese enlace no existe en el servidor (404).", "That link does not exist on the server (404).")
        code == 429 -> tr(
            "El servidor pide esperar: hubo demasiados pedidos (429). Prueba en un minuto.",
            "The server asks to wait: too many requests (429). Try again in a minute."
        )
        code != null && code in 500..599 -> tr(
            "El servidor está fallando ($code). Prueba más tarde.",
            "The server is failing ($code). Try again later."
        )
        code != null && code in 400..499 -> tr("El servidor rechazó el pedido ($code).", "The server refused the request ($code).")
        says("Unable to resolve host", "UnknownHost") -> tr(
            "No se encuentra ese servidor. Revisa el enlace y el internet de la TV.",
            "That server cannot be found. Check the link and the internet of the TV."
        )
        says("timeout", "timed out") -> tr("El servidor tardó demasiado en responder.", "The server took too long to answer.")
        says("Failed to connect", "Connection refused", "Connection reset", "unexpected end of stream") ->
            tr("No se pudo conectar con el servidor.", "Could not connect to the server.")
        says("CertPath", "Trust anchor", "SSLHandshake", "Chain validation", "certificate") -> tr(
            "La conexión segura falló. Revisa que la fecha y la hora de la TV estén bien.",
            "The secure connection failed. Check that the date and time of the TV are right."
        )
        says("CLEARTEXT") -> tr("Android no permite ese enlace sin https.", "Android does not allow that link without https.")
        says("Required value", "Expected BEGIN", "Expected a ", "malformed JSON", "JsonReader", "End of input") -> tr(
            "El servidor respondió algo que la app no entiende. Revisa que el enlace sea el correcto.",
            "The server answered something the app does not understand. Check that the link is the right one."
        )
        message.isBlank() -> tr("El servidor no respondió bien.", "The server did not answer properly.")
        else -> message
    }
}
