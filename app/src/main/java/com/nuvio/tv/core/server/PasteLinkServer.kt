package com.nuvio.tv.core.server

import com.nuvio.tv.core.util.tr
import fi.iki.elonen.NanoHTTPD
import java.security.SecureRandom

/** What the phone shows, and what is taken as good from what it sends. */
internal class PastePage(
    val title: String,
    val help: String,
    val hint: String,
    val button: String,
    val refused: String,
    val clean: (String) -> String?
)

/**
 * A LAN page, alive only while its dialog is open, where the phone pastes a direct video link (for
 * example a TorBox download link) or a key. Every request needs the random token from the QR code.
 * What comes is handed to [onLink] and never logged: such links usually carry an access token.
 */
internal class PasteLinkServer private constructor(
    private val token: String,
    port: Int,
    private val page: PastePage,
    private val onLink: (String) -> Unit
) : NanoHTTPD(port) {

    val path: String get() = "/p/$token/"

    override fun serve(session: IHTTPSession): Response {
        val prefix = "/p/$token/"
        if (!session.uri.startsWith(prefix)) return status(Response.Status.NOT_FOUND, "not found")
        val rest = session.uri.removePrefix(prefix)
        return when {
            session.method == Method.GET && rest.isEmpty() ->
                newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", html(page)).withSafeHeaders()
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
        val link = page.clean(String(bytes, Charsets.UTF_8)) ?: return status(Response.Status.BAD_REQUEST, "bad_link")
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

        val VIDEO_LINK get() = PastePage(
            title = tr("Pegar un enlace", "Paste a link"),
            help = tr("Copia el enlace del video, por ejemplo el de descarga de TorBox, y pégalo aquí.", "Copy the link of the video, for example the download link from TorBox, and paste it here."),
            hint = "https://",
            button = tr("Reproducir en la TV", "Play on the TV"),
            refused = tr("Eso no parece un enlace de video. Tiene que empezar con http:// o https://", "That does not look like a video link. It has to start with http:// or https://"),
            clean = ::cleanLink
        )

        fun start(onLink: (String) -> Unit, page: PastePage = VIDEO_LINK, startPort: Int = 8150, attempts: Int = 10): PasteLinkServer? {
            val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val token = bytes.joinToString("") { "%02x".format(it) }
            for (port in startPort until startPort + attempts) {
                try {
                    return PasteLinkServer(token, port, page, onLink).also { it.start(SOCKET_READ_TIMEOUT, false) }
                } catch (_: Exception) {
                }
            }
            return null
        }

        private fun html(page: PastePage) = """
<!doctype html><html lang="${tr("es", "en")}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>${page.title}</title><style>body{font-family:system-ui,sans-serif;background:linear-gradient(160deg,#1b2a5c,#3a1f5e);min-height:100vh;color:#fff;margin:0}
main{max-width:520px;margin:0 auto;padding:44px 20px}h1{font-size:26px;margin:0 0 6px}p{opacity:.85;margin:0 0 22px;line-height:1.45}
textarea{width:100%;box-sizing:border-box;height:130px;font-size:17px;padding:16px 18px;border-radius:22px;border:1px solid #ffffff55;background:#ffffff22;color:#fff;outline:0;resize:none}
textarea::placeholder{color:#ffffffaa}button{width:100%;margin-top:12px;font-size:18px;font-weight:600;padding:15px;border:0;border-radius:999px;background:#fff;color:#1d1440}
#paste{background:#ffffff2e;color:#fff}#msg{margin-top:18px;min-height:24px;text-align:center;line-height:1.4}</style></head><body><main>
<h1>${page.title}</h1><p>${page.help}</p>
<textarea id="link" autocomplete="off" autocapitalize="off" spellcheck="false" placeholder="${page.hint}"></textarea>
<button id="paste">${tr("Pegar", "Paste")}</button><button id="send">${page.button}</button><div id="msg"></div></main>
<script>
const box=document.getElementById('link'),msg=document.getElementById('msg');
document.getElementById('paste').onclick=async()=>{try{box.value=await navigator.clipboard.readText();}catch(e){box.focus();msg.textContent='${tr("Mantén presionado el cuadro y elige Pegar.", "Hold the box and choose Paste.")}';}};
document.getElementById('send').onclick=async()=>{
 const v=box.value.trim();if(!v){msg.textContent='${tr("Primero pega el texto en el cuadro.", "Paste the text in the box first.")}';return;}
 try{const r=await fetch('link',{method:'POST',headers:{'Content-Type':'text/plain'},body:v});
  msg.textContent=r.ok?'${tr("Enviado. Mira la TV.", "Sent. Look at the TV.")}':'${page.refused}';}catch(e){msg.textContent='${tr("La TV cerró esta página. Abre el código otra vez.", "The TV closed this page. Open the code again.")}';}
};
</script></body></html>
""".trimIndent()
    }
}
