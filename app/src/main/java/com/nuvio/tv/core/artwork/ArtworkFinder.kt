package com.nuvio.tv.core.artwork

import android.util.Log
import androidx.compose.runtime.Immutable
import com.nuvio.tv.core.tmdb.TmdbService
import com.nuvio.tv.data.remote.api.TmdbApi
import com.nuvio.tv.data.remote.api.TmdbImage
import com.nuvio.tv.domain.model.isSeriesLikeType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

private const val TAG = "ArtworkFinder"
private const val TMDB_IMAGES = "https://image.tmdb.org/t/p"

/** One image a title can use, and where it comes from. */
@Immutable
data class ArtworkCandidate(
    val url: String,
    val previewUrl: String,
    val source: String,
    val language: String?
)

enum class FanartIssue { NO_KEY, NO_ID, EMPTY, BAD_KEY, NETWORK }

@Immutable
data class ArtworkCandidates(
    val logos: List<ArtworkCandidate> = emptyList(),
    val backdrops: List<ArtworkCandidate> = emptyList(),
    val posters: List<ArtworkCandidate> = emptyList(),
    val fanartIssue: FanartIssue? = null
) {
    fun of(kind: ArtworkKind): List<ArtworkCandidate> = when (kind) {
        ArtworkKind.LOGO -> logos
        ArtworkKind.BACKDROP -> backdrops
        ArtworkKind.POSTER -> posters
    }
}

/** Every logo, background and poster that TMDB, and Fanart.tv with a key, have for a title. */
@Singleton
class ArtworkFinder @Inject constructor(
    private val tmdbApi: TmdbApi,
    private val tmdbService: TmdbService,
    private val fanartKeys: FanartKeyStore,
    client: OkHttpClient
) {
    // The key travels in the address, so nothing that could write addresses to a log or to the disk
    // cache is kept.
    private val http = client.newBuilder().apply {
        interceptors().clear()
        networkInterceptors().clear()
        cache(null)
    }.build()
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun find(id: String, type: String, imdbId: String?): ArtworkCandidates = coroutineScope {
        val isMovie = !isSeriesLikeType(type)
        val tmdbId = attempt { tmdbService.ensureTmdbId(id, if (isMovie) "movie" else "tv", imdbId) }
            ?.toIntOrNull()
        val tmdb = async { tmdbId?.let { attempt { tmdbArtwork(it, isMovie) } } }
        val fanart = async { fanartArtwork(tmdbId, imdbId ?: id.takeIf { it.startsWith("tt") }, isMovie) }
        val fromTmdb = tmdb.await() ?: ArtworkCandidates()
        val fromFanart = fanart.await()
        ArtworkCandidates(
            logos = byLanguage(fromFanart.logos + fromTmdb.logos),
            backdrops = fromFanart.backdrops + fromTmdb.backdrops,
            posters = byLanguage(fromFanart.posters + fromTmdb.posters),
            fanartIssue = fromFanart.fanartIssue
        )
    }

    private suspend fun tmdbArtwork(tmdbId: Int, isMovie: Boolean): ArtworkCandidates? {
        val languages = "es,en,null,ja,ko,pt,fr,it,de,zh"
        val body = if (isMovie) {
            tmdbApi.getMovieImages(tmdbId, tmdbService.apiKey(), languages).body()
        } else {
            tmdbApi.getTvImages(tmdbId, tmdbService.apiKey(), languages).body()
        } ?: return null
        return ArtworkCandidates(
            logos = body.logos.candidates(full = "w500", preview = "w300"),
            backdrops = body.backdrops.candidates(full = "w1280", preview = "w300").take(MAX_PER_KIND),
            posters = body.posters.candidates(full = "w500", preview = "w185").take(MAX_PER_KIND)
        )
    }

    private fun List<TmdbImage>?.candidates(full: String, preview: String): List<ArtworkCandidate> =
        orEmpty().mapNotNull { image ->
            // The decoder of the TV cannot draw the vector logos of TMDB.
            val path = image.filePath?.takeIf { it.isNotBlank() && !it.endsWith(".svg", true) }
                ?: return@mapNotNull null
            ArtworkCandidate("$TMDB_IMAGES/$full$path", "$TMDB_IMAGES/$preview$path", "TMDB", image.iso6391)
        }

    private suspend fun fanartArtwork(tmdbId: Int?, imdbId: String?, isMovie: Boolean): ArtworkCandidates {
        val key = fanartKeys.key() ?: return ArtworkCandidates(fanartIssue = FanartIssue.NO_KEY)
        val target = if (isMovie) {
            tmdbId?.toString() ?: imdbId
        } else {
            tmdbId?.let { attempt { tmdbApi.getTvExternalIds(it, tmdbService.apiKey()).body()?.tvdbId?.toString() } }
        } ?: return ArtworkCandidates(fanartIssue = FanartIssue.NO_ID)
        return withContext(Dispatchers.IO) {
            try {
                val address = "https://webservice.fanart.tv/v3/${if (isMovie) "movies" else "tv"}/$target?api_key=$key"
                http.newCall(Request.Builder().url(address).build()).execute().use { response ->
                    when {
                        response.code == 401 || response.code == 403 ->
                            ArtworkCandidates(fanartIssue = FanartIssue.BAD_KEY)
                        response.code == 404 -> ArtworkCandidates(fanartIssue = FanartIssue.EMPTY)
                        !response.isSuccessful -> ArtworkCandidates(fanartIssue = FanartIssue.NETWORK)
                        else -> parseFanart(json, response.body?.string().orEmpty(), isMovie)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w(TAG, "Fanart.tv did not answer: ${error.javaClass.simpleName}")
                ArtworkCandidates(fanartIssue = FanartIssue.NETWORK)
            }
        }
    }

    private suspend fun <T> attempt(block: suspend () -> T): T? = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Log.w(TAG, "TMDB did not answer: ${error.javaClass.simpleName}")
        null
    }

    companion object {
        private const val MAX_PER_KIND = 60

        /** Spanish first, then English and artwork without text, then the rest. */
        internal fun byLanguage(items: List<ArtworkCandidate>): List<ArtworkCandidate> = items.sortedBy {
            when (it.language) {
                "es" -> 0
                "en", null, "", "00" -> 1
                else -> 2
            }
        }

        internal fun parseFanart(json: Json, body: String, isMovie: Boolean): ArtworkCandidates {
            val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull()
                ?: return ArtworkCandidates(fanartIssue = FanartIssue.EMPTY)
            fun list(name: String): List<ArtworkCandidate> =
                (root[name] as? JsonArray).orEmpty().mapNotNull { element ->
                    val item = element as? JsonObject ?: return@mapNotNull null
                    fun text(field: String) =
                        (item[field] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
                    val url = text("url")?.replaceFirst("http://", "https://") ?: return@mapNotNull null
                    ArtworkCandidate(
                        url = url,
                        previewUrl = url.replace("/fanart/", "/preview/"),
                        source = "Fanart.tv",
                        language = text("lang")
                    ) to (text("likes")?.toIntOrNull() ?: 0)
                }.sortedByDescending { it.second }.map { it.first }

            val found = if (isMovie) {
                ArtworkCandidates(
                    logos = list("hdmovielogo") + list("movielogo"),
                    backdrops = list("moviebackground"),
                    posters = list("movieposter")
                )
            } else {
                ArtworkCandidates(
                    logos = list("hdtvlogo") + list("clearlogo"),
                    backdrops = list("showbackground"),
                    posters = list("tvposter")
                )
            }
            val empty = found.logos.isEmpty() && found.backdrops.isEmpty() && found.posters.isEmpty()
            return if (empty) found.copy(fanartIssue = FanartIssue.EMPTY) else found
        }
    }
}
