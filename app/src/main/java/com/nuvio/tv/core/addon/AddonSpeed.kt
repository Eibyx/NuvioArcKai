package com.nuvio.tv.core.addon

import android.content.Context
import com.nuvio.tv.domain.model.Addon
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** How long an add-on took the last time it was asked, or that it did not answer. */
data class AddonSpeed(val millis: Long?, val measuredAt: Long) {
    enum class Level { FAST, NORMAL, SLOW, SILENT }

    val level: Level
        get() = when {
            millis == null -> Level.SILENT
            millis < 1_200 -> Level.FAST
            millis < 4_000 -> Level.NORMAL
            else -> Level.SLOW
        }

    companion object {
        /** The address of an add-on can carry a key of its user, so only its hash is kept. */
        fun keyOf(addon: Addon): String = MessageDigest.getInstance("SHA-256")
            .digest(addon.baseUrl.trimEnd('/').toByteArray())
            .take(12)
            .joinToString("") { "%02x".format(it) }
    }
}

/**
 * Asks each add-on for something it really does (the sources of a well known title, or its
 * manifest when it has no sources) and keeps how long the whole answer took.
 */
@Singleton
class AddonSpeedMeter @Inject constructor(
    @ApplicationContext context: Context,
    @Named("addonPermissive") client: OkHttpClient
) {
    private val saved = context.getSharedPreferences("kai_addon_speed", Context.MODE_PRIVATE)
    private val client = client.newBuilder().cache(null).callTimeout(LIMIT_SECONDS, TimeUnit.SECONDS).build()

    fun known(): Map<String, AddonSpeed> = saved.all.mapNotNull { (key, value) ->
        val (millis, at) = (value as? String)?.split('|')?.takeIf { it.size == 2 } ?: return@mapNotNull null
        key to AddonSpeed(millis.toLongOrNull()?.takeIf { it >= 0 }, at.toLongOrNull() ?: 0L)
    }.toMap()

    suspend fun measure(addon: Addon): AddonSpeed = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(testAddress(addon)).header("Cache-Control", "no-cache").build()
        val began = System.nanoTime()
        val answered = runCatching {
            runInterruptible {
                client.newCall(request).execute().use { response ->
                    val body = response.body?.source()
                    // The app has to wait for the whole answer, so the whole answer counts.
                    while (body != null && body.read(okio.Buffer(), CHUNK) >= 0L) Unit
                    response.isSuccessful
                }
            }
        }
        ensureActive()
        val millis = (System.nanoTime() - began) / 1_000_000
        val speed = AddonSpeed(millis.takeIf { answered.getOrDefault(false) }, System.currentTimeMillis())
        saved.edit().putString(AddonSpeed.keyOf(addon), "${speed.millis ?: -1}|${speed.measuredAt}").apply()
        speed
    }

    internal companion object {
        const val LIMIT_SECONDS = 15L
        private const val CHUNK = 16_384L

        fun testAddress(addon: Addon): String {
            val base = addon.baseUrl.trimEnd('/')
            val query = base.indexOf('?').let { if (it >= 0) base.substring(it) else "" }
            val path = base.substringBefore('?').trimEnd('/')
            val sources = addon.resources.firstOrNull { it.name.equals("stream", ignoreCase = true) }
            val title = sources?.let { testTitle(it.types.ifEmpty { addon.rawTypes }, it.idPrefixes ?: addon.idPrefixes) }
            return if (title != null) "$path/stream/$title.json$query" else "$path/manifest.json$query"
        }

        /** A title everybody has, in one of the ids the add-on understands. */
        private fun testTitle(types: List<String>, prefixes: List<String>): String? {
            fun understands(id: String) = prefixes.isEmpty() || prefixes.any { id.startsWith(it) }
            return when {
                "movie" in types && understands("tt0133093") -> "movie/tt0133093"
                "series" in types && understands("tt0944947") -> "series/tt0944947%3A1%3A1"
                "anime" in types && understands("kitsu:1") -> "anime/kitsu%3A1%3A1"
                "series" in types && understands("kitsu:1") -> "series/kitsu%3A1%3A1"
                else -> null
            }
        }
    }
}
