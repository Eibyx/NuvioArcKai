package com.nuvio.tv.ui.screens.home

import com.nuvio.tv.ui.kai.KaiHomeSection
import com.nuvio.tv.ui.util.asStable

private val animeMarks = listOf("anime", "kitsu", "anilist", "myanimelist", "crunchyroll")
private val animeIdPrefixes = listOf("kitsu:", "anilist:", "mal:", "anidb:")

internal val HeroCarouselRow.isAnime: Boolean
    get() = listOf(apiType, title, catalogId, addonId).any { text ->
        text != null && animeMarks.any { text.contains(it, ignoreCase = true) }
    }

private fun HeroCarouselRow.belongsTo(section: KaiHomeSection): Boolean = when (section) {
    KaiHomeSection.ALL -> true
    KaiHomeSection.ANIME -> isAnime
    KaiHomeSection.MOVIES -> apiType.equals("movie", ignoreCase = true) && !isAnime
    KaiHomeSection.SERIES -> !isAnime &&
        (apiType.equals("series", ignoreCase = true) || apiType.equals("tv", ignoreCase = true))
}

private fun ContinueWatchingItem.belongsTo(section: KaiHomeSection): Boolean {
    val (id, type, genres) = when (this) {
        is ContinueWatchingItem.InProgress -> Triple(progress.contentId, progress.contentType, genres)
        is ContinueWatchingItem.NextUp -> Triple(info.contentId, info.contentType, info.genres)
    }
    val anime = type.contains("anime", ignoreCase = true) ||
        animeIdPrefixes.any { id.startsWith(it, ignoreCase = true) } ||
        genres.any { it.equals("anime", ignoreCase = true) }
    return when (section) {
        KaiHomeSection.ALL -> true
        KaiHomeSection.ANIME -> anime
        KaiHomeSection.MOVIES -> type.equals("movie", ignoreCase = true)
        KaiHomeSection.SERIES -> !anime && !type.equals("movie", ignoreCase = true)
    }
}

/** The same Home with only the rows of one kind of title. Nothing is asked again to the add-ons. */
internal fun ModernHomePresentationState.only(section: KaiHomeSection): ModernHomePresentationState {
    if (section == KaiHomeSection.ALL) return this
    val kept = rows.list.mapNotNull { row ->
        if (row.key == MODERN_CONTINUE_WATCHING_ROW_KEY || row.key == MODERN_UPCOMING_ROW_KEY) {
            val items = row.items.list.filter { item ->
                (item.payload as? ModernPayload.ContinueWatching)?.item?.belongsTo(section) == true
            }
            row.copy(items = items.asStable()).takeIf { items.isNotEmpty() }
        } else {
            row.takeIf { it.belongsTo(section) }
        }
    }
    return ModernHomePresentationState(rows = kept.asStable(), lookups = buildCarouselRowLookups(kept))
}

/** Where each section was left, for as long as the app is open. */
internal object HomeSectionFocus {
    private val states = mutableMapOf<KaiHomeSection, HomeScreenFocusState>()

    fun of(section: KaiHomeSection): HomeScreenFocusState = states[section] ?: HomeScreenFocusState()

    fun save(section: KaiHomeSection, state: HomeScreenFocusState) {
        states[section] = state
    }
}
