package com.nuvio.tv.core.artwork

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nuvio.tv.domain.model.LibraryEntry
import com.nuvio.tv.domain.model.Meta
import com.nuvio.tv.domain.model.MetaPreview
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class ArtworkKind { LOGO, BACKDROP, POSTER }

/** The artwork picked for one title; null keeps what the add-on or TMDB gives. */
@Immutable
@Serializable
data class ArtworkChoice(
    val logo: String? = null,
    val backdrop: String? = null,
    val poster: String? = null
) {
    val isEmpty: Boolean get() = logo == null && backdrop == null && poster == null

    fun of(kind: ArtworkKind): String? = when (kind) {
        ArtworkKind.LOGO -> logo
        ArtworkKind.BACKDROP -> backdrop
        ArtworkKind.POSTER -> poster
    }

    fun with(kind: ArtworkKind, url: String?): ArtworkChoice = when (kind) {
        ArtworkKind.LOGO -> copy(logo = url)
        ArtworkKind.BACKDROP -> copy(backdrop = url)
        ArtworkKind.POSTER -> copy(poster = url)
    }
}

/**
 * Artwork the user picked per title, kept on the device.
 *
 * It is snapshot state, so every screen that reads a title's choice while composing is redrawn
 * the moment another one is picked, without reloading the catalog behind it.
 */
object ArtworkChoices {
    private const val PREFS = "kai_artwork"
    private const val KEY_CHOICES = "choices"
    private val json = Json { ignoreUnknownKeys = true }
    private var prefs: SharedPreferences? = null

    private var choices by mutableStateOf<Map<String, ArtworkChoice>>(emptyMap())

    fun init(context: Context) {
        val store = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = store
        choices = decode(store.getString(KEY_CHOICES, null))
    }

    /** The same title is known by its catalog id and by its IMDb id, so both are looked up. */
    fun of(id: String?, imdbId: String? = null): ArtworkChoice? {
        val all = choices
        if (all.isEmpty()) return null
        return id?.let { all[it.contentKey()] } ?: imdbId?.let { all[it.contentKey()] }
    }

    fun choose(ids: Collection<String?>, kind: ArtworkKind, url: String?) {
        val keys = ids.mapNotNullTo(LinkedHashSet()) { it?.takeIf(String::isNotBlank)?.contentKey() }
        if (keys.isEmpty()) return
        val current = keys.firstNotNullOfOrNull { choices[it] } ?: ArtworkChoice()
        store(keys, current.with(kind, url))
    }

    fun reset(ids: Collection<String?>) {
        store(ids.mapNotNullTo(LinkedHashSet()) { it?.contentKey() }, ArtworkChoice())
    }

    private fun store(keys: Set<String>, choice: ArtworkChoice) {
        choices = if (choice.isEmpty) choices - keys else choices + keys.associateWith { choice }
        prefs?.edit()?.putString(KEY_CHOICES, json.encodeToString(choices))?.apply()
    }

    internal fun decode(stored: String?): Map<String, ArtworkChoice> {
        if (stored.isNullOrBlank()) return emptyMap()
        return runCatching { json.decodeFromString<Map<String, ArtworkChoice>>(stored) }.getOrDefault(emptyMap())
    }

    // An episode id such as "tt0903747:1:2" belongs to the series "tt0903747".
    private fun String.contentKey(): String =
        if (startsWith("tt")) substringBefore(':') else this
}

fun MetaPreview.withChosenArtwork(): MetaPreview {
    val choice = ArtworkChoices.of(id, imdbId) ?: return this
    return copy(
        logo = choice.logo ?: logo,
        background = choice.backdrop ?: background,
        poster = choice.poster ?: poster,
        landscapePoster = if (choice.backdrop != null) null else landscapePoster
    )
}

fun Meta.withChosenArtwork(): Meta {
    val choice = ArtworkChoices.of(id, imdbId) ?: return this
    return copy(
        logo = choice.logo ?: logo,
        background = choice.backdrop ?: background,
        poster = choice.poster ?: poster
    )
}

fun LibraryEntry.withChosenArtwork(): LibraryEntry {
    val choice = ArtworkChoices.of(id, imdbId) ?: return this
    return copy(
        logo = choice.logo ?: logo,
        background = choice.backdrop ?: background,
        poster = choice.poster ?: poster
    )
}
