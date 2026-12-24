package com.nuvio.tv.core.server

import fi.iki.elonen.NanoHTTPD
import java.security.SecureRandom

/**
 * "Escribir en mi celular": a LAN page, alive only while its dialog is open, where the phone writes
 * what the TV has to search. Every request needs the random token of the QR code.
 */
internal class PhoneTypingServer private constructor(
    private val token: String,
    port: Int,
    private val onText: (String) -> Unit
) : NanoHTTPD(port) {

    val path: String get() = "/b/$token/"

    override fun serve(session: IHTTPSession): Response {
        val prefix = "/b/$token/"
        if (!session.uri.startsWith(prefix)) return status(Response.Status.NOT_FOUND, "not found")
        val rest = session.uri.removePrefix(prefix)
        return when {
            session.method == Method.GET && rest.isEmpty() ->
                newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", PAGE).withSafeHeaders()
            session.method == Method.POST && rest == "text" -> receive(session)
            else -> status(Response.Status.NOT_FOUND, "not found")
        }
    }

    private fun receive(session: IHTTPSession): Response {
        val length = session.headers["content-length"]?.toLongOrNull()
            ?: return status(Response.Status.BAD_REQUEST, "length")
        if (length <= 0 || length > MAX_BODY_BYTES) return status(Response.Status.BAD_REQUEST, "size")
        val bytes = ByteArray(length.toInt())
        var offset = 0
        val input = session.inputStream
        while (offset < bytes.size) {
            val read = input.read(bytes, offset, bytes.size - offset)
            if (read <= 0) return status(Response.Status.BAD_REQUEST, "body")
            offset += read
        }
        val text = cleanText(String(bytes, Charsets.UTF_8)) ?: return status(Response.Status.BAD_REQUEST, "empty")
        onText(text)
        return status(Response.Status.OK, "ok")
    }

    private fun status(code: Response.Status, message: String): Response =
        newFixedLengthResponse(code, "text/plain; charset=utf-8", message).withSafeHeaders()

    private fun Response.withSafeHeaders(): Response = apply {
        addHeader("Cache-Control", "no-store")
        addHeader("X-Content-Type-Options", "nosniff")
        addHeader("Referrer-Policy", "no-referrer")
    }

    companion object {
        private const val MAX_BODY_BYTES = 1024L
        private const val MAX_TEXT = 120

        /** One line of plain text: line breaks become spaces, control characters go away. */
        fun cleanText(raw: String): String? =
            raw.replace(Regex("\\s+"), " ")
                .filterNot { it.isISOControl() }
                .trim()
                .take(MAX_TEXT)
                .ifEmpty { null }

        fun start(onText: (String) -> Unit, startPort: Int = 8170, attempts: Int = 10): PhoneTypingServer? {
            val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val token = bytes.joinToString("") { "%02x".format(it) }
            for (port in startPort until startPort + attempts) {
                try {
                    return PhoneTypingServer(token, port, onText).also { it.start(SOCKET_READ_TIMEOUT, false) }
                } catch (_: Exception) {
                }
            }
            return null
        }

        private val PAGE = """
<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Buscar en la TV</title><style>body{font-family:system-ui,sans-serif;background:linear-gradient(160deg,#1b2a5c,#3a1f5e);min-height:100vh;color:#fff;margin:0}
main{max-width:520px;margin:0 auto;padding:44px 20px}h1{font-size:26px;margin:0 0 6px}p{opacity:.8;margin:0 0 22px;line-height:1.45}
input{width:100%;box-sizing:border-box;font-size:19px;padding:16px 20px;border-radius:999px;border:1px solid #ffffff55;background:#ffffff22;color:#fff;outline:0}
input::placeholder{color:#ffffffaa}button{width:100%;margin-top:14px;font-size:18px;font-weight:600;padding:15px;border:0;border-radius:999px;background:#fff;color:#1d1440}
#msg{margin-top:18px;min-height:24px;text-align:center}</style></head><body><main>
<h1>Buscar en la TV</h1><p>Escribe el nombre de una serie, una película o una persona. Aparece en la TV mientras escribes.</p>
<input id="t" autofocus autocomplete="off" autocapitalize="off" placeholder="¿Qué quieres ver?" enterkeyhint="search">
<button id="s">Buscar</button><div id="msg"></div></main>
<script>
const t=document.getElementById('t'),m=document.getElementById('msg');let timer;
const send=async()=>{const v=t.value.trim();if(!v)return;
 try{const r=await fetch('text',{method:'POST',headers:{'Content-Type':'text/plain'},body:v});m.textContent=r.ok?'Mira la TV.':'No se pudo enviar.';}
 catch(e){m.textContent='La TV cerró esta página. Abre el código otra vez.';}};
t.oninput=()=>{clearTimeout(timer);timer=setTimeout(send,350);};
t.onkeydown=e=>{if(e.key==='Enter'){clearTimeout(timer);send();t.blur();}};
document.getElementById('s').onclick=()=>{clearTimeout(timer);send();};
</script></body></html>
""".trimIndent()
    }
}
