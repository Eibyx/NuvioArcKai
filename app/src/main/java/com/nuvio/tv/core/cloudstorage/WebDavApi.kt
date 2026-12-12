package com.nuvio.tv.core.cloudstorage

import java.net.InetAddress
import java.net.URI
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.xml.parsers.DocumentBuilderFactory
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.w3c.dom.Element
import org.xml.sax.InputSource

/** One entry of a WebDAV folder listing. [path] is the decoded path on the server ("/dav/Subs/a.ass"). */
internal data class WebDavItem(
    val path: String,
    val name: String,
    val isDir: Boolean,
    val sizeBytes: Long,
    val modifiedEpochSec: Long
)

/**
 * A WebDAV server: a phone sharing a folder on the local network, Koofr, Nextcloud… Read only:
 * PROPFIND to list a folder, GET to read a file. The password only ever travels in the
 * Authorization header; it is never put in a URL, a log line or an error.
 */
internal class WebDavApi(
    private val http: CloudHttp,
    baseUrl: String,
    user: String,
    password: String
) {
    private val base: HttpUrl = normalizeBaseUrl(baseUrl) ?: throw CloudStorageException(CloudFailure.UNSUPPORTED, detail = "bad_url")

    /** The folder the user gave, as a decoded server path ending in '/'. */
    val basePath: String = base.encodedPath.let { decodePath(it) }.let { if (it.endsWith('/')) it else "$it/" }

    val requestHeaders: Map<String, String> =
        if (user.isEmpty() && password.isEmpty()) emptyMap()
        else mapOf("Authorization" to okhttp3.Credentials.basic(user, password, Charsets.UTF_8))

    /** Checks the address and the credentials with a PROPFIND of the base folder (Depth 0). */
    suspend fun check() {
        propfind(basePath, depth = 0)
    }

    /** Files and folders directly inside [path] (a decoded folder path). */
    suspend fun list(path: String): List<WebDavItem> {
        val folder = if (path.endsWith('/')) path else "$path/"
        return propfind(folder, depth = 1).filterNot { samePath(it.path, folder) }
    }

    /** The absolute URL of a server path, every segment encoded. */
    fun fileUrl(path: String): String = base.newBuilder().encodedPath("/").apply {
        path.split('/').filter { it.isNotEmpty() }.forEach { addPathSegment(it) }
        if (path.endsWith('/')) addPathSegment("")
    }.build().toString()

    private suspend fun propfind(path: String, depth: Int): List<WebDavItem> {
        val response = try {
            http.send(
                CloudHttpRequest(
                    method = "PROPFIND",
                    url = fileUrl(path),
                    headers = requestHeaders + mapOf("Depth" to depth.toString())
                )
            )
        } catch (error: CloudStorageException) {
            throw error
        } catch (error: Exception) {
            throw CloudStorageException(CloudFailure.NETWORK, error)
        }
        when (response.status) {
            207, 200 -> Unit
            401, 403 -> throw CloudStorageException(CloudFailure.AUTH)
            404 -> throw CloudStorageException(CloudFailure.NOT_FOUND)
            405, 501 -> throw CloudStorageException(CloudFailure.UNSUPPORTED, detail = "not_webdav")
            429, 503 -> throw CloudStorageException(CloudFailure.RATE_LIMITED)
            else -> throw CloudStorageException(CloudFailure.FAILED, detail = "http_${response.status}")
        }
        return try {
            parseMultistatus(response.body)
        } catch (error: Exception) {
            throw CloudStorageException(CloudFailure.UNSUPPORTED, error, detail = "not_webdav")
        }
    }

    companion object {
        /**
         * http is accepted only on the local network (a phone or a NAS at home); anything on the
         * internet must use https, so the password is never sent in clear over the internet.
         */
        fun normalizeBaseUrl(raw: String): HttpUrl? {
            val text = raw.trim().let { if (it.contains("://")) it else "http://$it" }
            val url = text.toHttpUrlOrNull() ?: return null
            if (url.username.isNotEmpty() || url.password.isNotEmpty()) return null
            if (url.scheme == "http" && !isLocalHost(url.host)) return null
            return url.newBuilder().query(null).fragment(null).build()
        }

        fun isLocalHost(host: String): Boolean {
            val h = host.lowercase(Locale.ROOT)
            if (h == "localhost" || h.endsWith(".local") || h.endsWith(".lan") || h.endsWith(".home.arpa")) return true
            val parts = h.split('.').mapNotNull { it.toIntOrNull() }
            if (parts.size == 4 && h.count { it == '.' } == 3) {
                return parts[0] == 10 || parts[0] == 127 ||
                    (parts[0] == 192 && parts[1] == 168) ||
                    (parts[0] == 172 && parts[1] in 16..31) ||
                    (parts[0] == 169 && parts[1] == 254) ||
                    (parts[0] == 100 && parts[1] in 64..127)
            }
            if (h.contains(':')) {
                return runCatching { InetAddress.getByName(h) }.getOrNull()?.let { it.isSiteLocalAddress || it.isLinkLocalAddress || it.isLoopbackAddress } == true ||
                    h.startsWith("fd") || h.startsWith("fc")
            }
            return false
        }

        internal fun parseMultistatus(xml: String): List<WebDavItem> {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                // No external entities or DTDs: the listing comes from a server we do not control.
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
                isExpandEntityReferences = false
            }
            val document = factory.newDocumentBuilder().parse(InputSource(xml.reader()))
            val root = document.documentElement
            if (root == null || root.namespaceURI != DAV || root.localName != "multistatus") throw IllegalArgumentException("not a multistatus")
            val responses = document.getElementsByTagNameNS(DAV, "response")
            val items = ArrayList<WebDavItem>(responses.length)
            for (i in 0 until responses.length) {
                val response = responses.item(i) as? Element ?: continue
                val href = response.child("href")?.textContent?.trim()?.takeIf { it.isNotEmpty() } ?: continue
                val path = decodePath(runCatching { URI(href).rawPath }.getOrNull() ?: href)
                // The successful propstat (servers may add a 404 one for unknown properties).
                val props = response.children("propstat")
                    .firstOrNull { it.child("status")?.textContent?.contains(" 200") != false }
                    ?.child("prop")
                val isDir = props?.child("resourcetype")?.child("collection") != null || path.endsWith('/')
                val name = path.trimEnd('/').substringAfterLast('/')
                items += WebDavItem(
                    path = path,
                    name = name,
                    isDir = isDir,
                    sizeBytes = props?.child("getcontentlength")?.textContent?.trim()?.toLongOrNull() ?: 0L,
                    modifiedEpochSec = props?.child("getlastmodified")?.textContent?.trim()?.let(::parseHttpDate) ?: 0L
                )
            }
            return items
        }

        internal fun decodePath(raw: String): String = raw.split('/').joinToString("/") { segment ->
            runCatching { URLDecoder.decode(segment.replace("+", "%2B"), "UTF-8") }.getOrDefault(segment)
        }

        private fun samePath(a: String, b: String) = a.trimEnd('/') == b.trimEnd('/')

        private fun parseHttpDate(text: String): Long? = runCatching {
            SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).apply { timeZone = TimeZone.getTimeZone("GMT") }
                .parse(text)?.time?.div(1000)
        }.getOrNull()

        private const val DAV = "DAV:"

        private fun Element.children(localName: String): List<Element> {
            val out = mutableListOf<Element>()
            val nodes = childNodes
            for (i in 0 until nodes.length) {
                val node = nodes.item(i) as? Element ?: continue
                if (node.namespaceURI == DAV && node.localName == localName) out += node
            }
            return out
        }

        private fun Element.child(localName: String): Element? = children(localName).firstOrNull()
    }
}

/** A WebDAV folder as a cloud account: listed live (folders are small), files read with GET. */
internal class WebDavCloudProvider(
    private val api: WebDavApi,
    private val limits: CloudIndexLimits = CloudIndexLimits.STANDARD,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) : CloudProvider {
    override suspend fun verify(): String? {
        api.check()
        return null
    }

    override fun rootFolder(): CloudFolderRef = CloudFolderRef(id = api.basePath, path = api.basePath)

    override suspend fun browse(folder: CloudFolderRef?): List<CloudEntry> =
        api.list(folder?.path ?: api.basePath)
            .filter { it.isDir || it.name.isCloudVideoName() }
            .map { CloudEntry(id = it.path, path = it.path, name = it.name, isFolder = it.isDir, sizeBytes = it.sizeBytes) }
            .sortedWith(compareByDescending<CloudEntry> { it.isFolder }.thenBy { it.name.lowercase() })

    override suspend fun index(folders: List<CloudFolderRef>, previous: CloudIndexSnapshot?): CloudIndexSnapshot {
        val files = mutableListOf<CloudFile>()
        val subtitles = mutableListOf<CloudFile>()
        val queue = ArrayDeque(folders.map { it.path to 0 })
        val seen = mutableSetOf<String>()
        while (queue.isNotEmpty() && files.size < limits.maxFiles && seen.size < limits.maxFolders) {
            val (path, depth) = queue.removeFirst()
            if (!seen.add(path.trimEnd('/'))) continue
            api.list(path).forEach { item ->
                when {
                    item.isDir -> if (depth < limits.maxDepth) queue.addLast(item.path to depth + 1)
                    item.name.isCloudVideoName() -> files += item.toCloudFile(cloudMimeTypeFor(item.name))
                    item.name.isCloudSubtitleName() && item.sizeBytes < CLOUD_MAX_SUBTITLE_BYTES ->
                        subtitles += item.toCloudFile(cloudSubtitleMimeTypeFor(item.name))
                }
            }
        }
        return CloudIndexSnapshot(
            files = files.take(limits.maxFiles),
            subtitles = subtitles.take(limits.maxFiles),
            folderIds = folders.map { it.id },
            builtAtEpochMs = nowMs(),
            truncated = queue.isNotEmpty() || files.size > limits.maxFiles,
        )
    }

    override suspend fun listFiles(folder: CloudFolderRef): List<CloudFile> =
        api.list(folder.path.ifEmpty { folder.id }).map { item ->
            item.toCloudFile(if (item.isDir) CLOUD_FOLDER_MIME else cloudMimeTypeFor(item.name))
        }

    override suspend fun resolve(file: CloudFile, forceRefresh: Boolean): CloudPlaybackSource =
        CloudPlaybackSource(url = api.fileUrl(file.path), headers = api.requestHeaders, sizeBytes = file.sizeBytes)

    private fun WebDavItem.toCloudFile(mime: String) = CloudFile(
        id = path,
        path = path,
        name = name,
        sizeBytes = sizeBytes,
        modifiedEpochSec = modifiedEpochSec,
        parentPath = path.trimEnd('/').substringBeforeLast('/', ""),
        mimeType = mime,
    )
}
