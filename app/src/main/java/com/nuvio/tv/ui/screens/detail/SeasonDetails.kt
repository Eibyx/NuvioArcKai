package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.core.tmdb.TmdbEpisodeEnrichment
import com.nuvio.tv.core.util.selectEpisodeReleaseValue
import com.nuvio.tv.domain.model.TmdbSettings
import com.nuvio.tv.domain.model.Video

/**
 * How long the page of a title waits for its cast and its episodes before it opens with what is
 * already known. Under this they arrive together and nothing changes in front of the person.
 */
internal const val TITLE_DETAILS_WAIT_MS = 600L

/** The seasons to ask TMDB for as the page opens: the one on screen. The others wait to be chosen. */
internal fun seasonsToAsk(videos: List<Video>, onScreen: Int?, everySeason: Boolean): List<Int> {
    val seasons = videos.mapNotNull { it.season }.distinct()
    return when {
        everySeason || seasons.size <= 1 -> seasons
        onScreen != null && onScreen in seasons -> listOf(onScreen)
        else -> listOf(seasons.filter { it > 0 }.minOrNull() ?: seasons.min())
    }
}

/** The episodes with the texts and pictures of TMDB, where it has them. */
internal fun List<Video>.withEpisodeDetails(
    details: Map<Pair<Int, Int>, TmdbEpisodeEnrichment>,
    settings: TmdbSettings
): List<Video> = if (details.isEmpty()) this else map { video ->
    val season = video.season
    val episode = video.episode
    val found = (if (season != null && episode != null) details[season to episode] else null) ?: return@map video
    video.copy(
        title = if (settings.useEpisodes) found.title ?: video.title else video.title,
        released = selectEpisodeReleaseValue(video.released, found.airDate, useTmdbReleaseDates = false),
        overview = if (settings.useEpisodes) found.overview ?: video.overview else video.overview,
        thumbnail = if (settings.useEpisodes) found.thumbnail ?: video.thumbnail else video.thumbnail,
        runtime = if (settings.useEpisodes) found.runtimeMinutes ?: video.runtime else video.runtime,
        seasonPoster = if (settings.useSeasonPosters) found.seasonPoster ?: video.seasonPoster else video.seasonPoster
    )
}

/**
 * The episodes of the page when its details arrive late: those of [arrived] seasons come from
 * [late], and the rest stay as they are, because another season may have been filled in meanwhile.
 */
internal fun episodesAfterLateDetails(shown: List<Video>, late: List<Video>, arrived: Collection<Int>): List<Video> {
    if (arrived.isEmpty() || shown.isEmpty()) return shown.ifEmpty { late }
    val byId = late.filter { it.season in arrived }.associateBy { it.id }
    return shown.map { byId[it.id] ?: it }
}
