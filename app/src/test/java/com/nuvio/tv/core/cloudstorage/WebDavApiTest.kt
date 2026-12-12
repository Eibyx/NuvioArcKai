package com.nuvio.tv.core.cloudstorage

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WebDavApiTest {
    private val listing = """
        <?xml version="1.0" encoding="utf-8"?>
        <d:multistatus xmlns:d="DAV:">
          <d:response>
            <d:href>/dav/Koofr/Subs/</d:href>
            <d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat>
          </d:response>
          <d:response>
            <d:href>/dav/Koofr/Subs/Fonts/</d:href>
            <d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat>
          </d:response>
          <d:response>
            <d:href>https://app.koofr.net/dav/Koofr/Subs/%5BGrupo%5D%20Mi%20Anime%20-%2001.ass</d:href>
            <d:propstat><d:prop><d:resourcetype/><d:getcontentlength>123456</d:getcontentlength>
              <d:getlastmodified>Wed, 09 Dec 2026 13:37:48 GMT</d:getlastmodified></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat>
            <d:propstat><d:prop><d:quota/></d:prop><d:status>HTTP/1.1 404 Not Found</d:status></d:propstat>
          </d:response>
        </d:multistatus>
    """.trimIndent()

    @Test
    fun listsAFolderWithoutItself() = runBlocking {
        val http = FakeCloudHttp { json(listing, status = 207) }
        val api = WebDavApi(http, "https://app.koofr.net/dav/Koofr", "me@example.com", "app-pass")
        val items = api.list("/dav/Koofr/Subs/")
        assertEquals(listOf("Fonts", "[Grupo] Mi Anime - 01.ass"), items.map { it.name })
        assertTrue(items[0].isDir)
        val file = items[1]
        assertFalse(file.isDir)
        assertEquals("/dav/Koofr/Subs/[Grupo] Mi Anime - 01.ass", file.path)
        assertEquals(123456L, file.sizeBytes)
        assertTrue(file.modifiedEpochSec > 0)
        val request = http.requests.single()
        assertEquals("PROPFIND", request.method)
        assertEquals("1", request.headers["Depth"])
        assertTrue(request.headers.getValue("Authorization").startsWith("Basic "))
        // The password is never part of the URL.
        assertFalse(request.url.contains("app-pass"))
    }

    @Test
    fun encodesFileUrls() {
        val api = WebDavApi(FakeCloudHttp { json("") }, "http://192.168.1.5:8080/", "", "")
        val url = api.fileUrl("/Subs/[Grupo] Mi Anime - 01.ass")
        assertTrue(url.startsWith("http://192.168.1.5:8080/Subs/"))
        assertTrue(url.endsWith("Mi%20Anime%20-%2001.ass"))
        assertEquals("/", api.basePath)
        assertTrue(api.requestHeaders.isEmpty())
    }

    @Test
    fun plainHttpOnlyOnTheLocalNetwork() {
        assertEquals("http://192.168.1.5:8080/", WebDavApi.normalizeBaseUrl("192.168.1.5:8080")?.toString())
        assertEquals("http://10.0.0.2/dav/", WebDavApi.normalizeBaseUrl("http://10.0.0.2/dav/")?.toString())
        assertNull(WebDavApi.normalizeBaseUrl("http://example.com/dav"))
        assertEquals("https://app.koofr.net/dav/Koofr", WebDavApi.normalizeBaseUrl("https://app.koofr.net/dav/Koofr")?.toString())
        // Credentials inside the address are refused: they would end up in logs.
        assertNull(WebDavApi.normalizeBaseUrl("https://user:pass@app.koofr.net/dav"))
    }

    @Test
    fun rejectedCredentialsAreAnAuthFailure() = runBlocking {
        val api = WebDavApi(FakeCloudHttp { json("", status = 401) }, "https://app.koofr.net/dav/Koofr", "u", "p")
        val error = assertFailsWith<CloudStorageException> { api.check() }
        assertEquals(CloudFailure.AUTH, error.failure)
    }

    @Test
    fun aPageThatIsNotWebDavIsReported() = runBlocking {
        val api = WebDavApi(FakeCloudHttp { json("<html>hi</html>", status = 200) }, "http://192.168.1.5:8080", "", "")
        val error = assertFailsWith<CloudStorageException> { api.list("/") }
        assertEquals("not_webdav", error.detail)
    }

    @Test
    fun providerListsFilesForTheSubtitleFolders() = runBlocking {
        val api = WebDavApi(FakeCloudHttp { json(listing, status = 207) }, "https://app.koofr.net/dav/Koofr", "u", "p")
        val files = WebDavCloudProvider(api).listFiles(CloudFolderRef(id = "/dav/Koofr/Subs/", path = "/dav/Koofr/Subs/"))
        assertEquals(CLOUD_FOLDER_MIME, files[0].mimeType)
        assertEquals("/dav/Koofr/Subs", files[1].parentPath)
        val source = WebDavCloudProvider(api).resolve(files[1], forceRefresh = false)
        assertTrue(source.url.startsWith("https://app.koofr.net/dav/Koofr/Subs/"))
        assertTrue(source.headers.containsKey("Authorization"))
    }
}
