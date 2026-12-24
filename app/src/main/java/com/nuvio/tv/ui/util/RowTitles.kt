package com.nuvio.tv.ui.util

import java.util.Locale

/**
 * The name of a row as a person would say it. The add-ons call theirs "Popular" or "New": on a TV
 * in Spanish those become "Películas populares" and "Series nuevas". A name the add-on made up
 * stays as it is, followed by what it holds when [typeLabel] is given.
 */
fun rowTitle(name: String, apiType: String, typeLabel: String?, locale: Locale = Locale.getDefault()): String {
    val given = name.trim().replaceFirstChar { it.uppercase() }
    if (locale.language == "es") {
        spanishNames[given.lowercase(Locale.ROOT)]?.let { known ->
            val what = when (apiType.lowercase(Locale.ROOT)) {
                "movie" -> "Películas"
                "series" -> "Series"
                else -> null
            }
            return if (what == null || typeLabel.isNullOrBlank()) known.replaceFirstChar { it.uppercase() } else "$what $known"
        }
        if (typeLabel.isNullOrBlank() || given.isEmpty()) return given
        // "Películas de terror" already says it.
        if (typeLabel.lowercase(locale).take(5) in given.lowercase(locale)) return given
        return "$given · " + if (typeLabel == "Película") "Películas" else typeLabel
    }
    return if (typeLabel.isNullOrBlank() || given.isEmpty()) given else "$given - $typeLabel"
}

private val spanishNames = mapOf(
    "popular" to "populares",
    "popular movies" to "populares",
    "popular series" to "populares",
    "popular shows" to "populares",
    "new" to "nuevas",
    "featured" to "destacadas",
    "trending" to "del momento",
    "trending movies" to "del momento",
    "trending series" to "del momento",
    "trending shows" to "del momento",
    "top" to "más vistas",
    "top rated" to "mejor calificadas",
    "top rated movies" to "mejor calificadas",
    "top rated series" to "mejor calificadas",
    "latest" to "recientes",
    "recently added" to "agregadas hace poco",
    "now playing" to "en el cine",
    "upcoming" to "por estrenarse",
    "airing today" to "con episodio hoy",
    "on the air" to "en emisión"
)
