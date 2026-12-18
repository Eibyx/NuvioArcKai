package com.nuvio.tv.core.server

import fi.iki.elonen.NanoHTTPD
import java.security.SecureRandom

/**
 * "Pegar enlace": a LAN page, alive only while its dialog is open on the stream screen, where the
 * phone pastes a direct video link (for example a TorBox download link). Every request needs the
 * random token from the QR code. The link is handed to [onLink] and never logged: such links
 * usually carry an access token.
 */
internal class PasteLinkServer private constructor(
    private val token: String,
    port: Int,
    private val onLink: (String) -> Unit
) : NanoHTTPD(port) {

    val path: String get() = "/p/$token/"

    override fun serve(session: IHTTPSession): Response {
        val prefix = "/p/$token/"
        if (!session.uri.startsWith(prefix)) return status(Response.Status.NOT_FOUND, "not found")
        val rest = session.uri.removePrefix(prefix)
        return when {
            session.method == Method.GET && rest.isEmpty() ->
                newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", PAGE).withSafeHeaders()
            session.method == Method.POST && rest == "link" -> receive(session)
            else -> status(Response.Status.NOT_FOUND, "not found")
        }
    }

    private fun receive(session: IHTTPSession): Response {
        val length = session.headers["content-length"]?.toLongOrNull() ?: return status(Response.Status.BAD_REQUEST, "length")
        if (length <= 0 || length > MAX_BODY_BYTES) return status(Response.Status.BAD_REQUEST, "size")
        val bytes = ByteArray(length.toInt())
        var offset = 0
        val input = session.inputStream
        while (offset < bytes.size) {
            val read = input.read(bytes, offset, bytes.size - offset)
            if (read <= 0) return status(Response.Status.BAD_REQUEST, "body")
            offset += read
        }
        val link = cleanLink(String(bytes, Charsets.UTF_8)) ?: return status(Response.Status.BAD_REQUEST, "bad_link")
        onLink(link)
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
        private const val MAX_BODY_BYTES = 8L * 1024

        /** Accepts one http(s) link; pasted text around it (spaces, new lines) is dropped. */
        fun cleanLink(raw: String): String? {
            val candidate = raw.trim().split(Regex("\\s+")).firstOrNull { it.startsWith("http://", true) || it.startsWith("https://", true) }
                ?: return null
            if (candidate.length > 4096) return null
            val uri = runCatching { java.net.URI(candidate) }.getOrNull() ?: return null
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "http" && scheme != "https") return null
            if (uri.host.isNullOrBlank()) return null
            return candidate
        }

        fun start(onLink: (String) -> Unit, startPort: Int = 8150, attempts: Int = 10): PasteLinkServer? {
            val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val token = bytes.joinToString("") { "%02x".format(it) }
            for (port in startPort until startPort + attempts) {
                try {
                    return PasteLinkServer(token, port, onLink).also { it.start(SOCKET_READ_TIMEOUT, false) }
                } catch (_: Exception) {
                }
            }
            return null
        }

        private val PAGE = """
<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Nuvio Lite Kai</title><style>body{font-family:sans-serif;background:#111;color:#eee;max-width:560px;margin:24px auto;padding:0 16px}
textarea{width:100%;box-sizing:border-box;height:140px;font-size:16px;background:#222;color:#eee;border:1px solid #555;border-radius:8px;padding:8px}
button{font-size:20px;padding:12px 24px;margin:12px 8px 0 0;border-radius:8px;border:0;background:#3b82f6;color:#fff}#msg{margin-top:16px;font-size:16px}</style></head><body>
<h2>Pegar enlace → TV</h2>
<p>Copia el enlace del video (por ejemplo el enlace de descarga de TorBox), pégalo aquí y toca <b>Reproducir</b>.</p>
<p>Paste a direct video link and tap <b>Play</b>.</p>
<textarea id="link" placeholder="https://..."></textarea><br>
<button id="paste">Pegar / Paste</button><button id="send">Reproducir / Play</button>
<div id="msg"></div>
<script>
const box=document.getElementById('link'),msg=document.getElementById('msg');
document.getElementById('paste').onclick=async()=>{try{box.value=await navigator.clipboard.readText();}catch(e){box.focus();msg.textContent='Mantén presionado el cuadro y elige Pegar.';}};
document.getElementById('send').onclick=async()=>{
 const v=box.value.trim();if(!/^https?:\/\//i.test(v)){msg.textContent='El enlace debe empezar con http:// o https://';return;}
 try{const r=await fetch('link',{method:'POST',headers:{'Content-Type':'text/plain'},body:v});
  msg.textContent=r.ok?'✓ Enviado. Mira la TV.':'✗ Enlace no válido.';}catch(e){msg.textContent='✗ No se pudo conectar con la TV.';}
};
</script></body></html>
""".trimIndent()
    }
}
