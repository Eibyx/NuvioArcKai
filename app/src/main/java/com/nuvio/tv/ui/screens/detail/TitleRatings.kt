package com.nuvio.tv.ui.screens.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.nuvio.tv.core.util.tr
import com.nuvio.tv.domain.model.MDBListRatings
import com.nuvio.tv.ui.components.ratingIcon
import com.nuvio.tv.ui.kai.kaiNameStyle
import com.nuvio.tv.ui.kai.onPicture

/** What a site says about the title, already written the way that site counts, and its logo. */
@Immutable
internal data class SiteRating(val key: String, val site: String, val value: String, val icon: Int?)

/** The ratings of every site that has the title, the one most people know first. */
internal fun siteRatings(
    imdb: Double?,
    tmdb: Double?,
    all: MDBListRatings?,
    order: List<String>
): List<SiteRating> {
    val found = LinkedHashMap<String, SiteRating>()
    fun add(key: String, site: String, value: String) {
        found[key] = SiteRating(key, site, value, ratingIcon(key, all))
    }
    fun outOfTen(key: String, site: String, value: Double?) {
        if (value != null && value > 0.0) add(key, site, value.oneDecimal())
    }
    fun outOfHundred(key: String, site: String, value: Double?, percent: Boolean = true) {
        if (value != null && value > 0.0) add(key, site, value.toInt().toString() + if (percent) " %" else "")
    }
    outOfTen("imdb", "IMDb", all?.imdb ?: imdb)
    outOfHundred("trakt", "Trakt", all?.trakt)
    val fromTmdb = all?.tmdb ?: tmdb
    if (fromTmdb != null && fromTmdb > 10.0) outOfHundred("tmdb", "TMDB", fromTmdb) else outOfTen("tmdb", "TMDB", fromTmdb)
    outOfHundred("metacritic", "Metacritic", all?.metacritic, percent = false)
    outOfHundred("tomatoes", "Rotten Tomatoes", all?.tomatoes)
    outOfHundred("audience", tr("Público de Rotten Tomatoes", "Rotten Tomatoes audience"), all?.audience)
    outOfTen("letterboxd", "Letterboxd", all?.letterboxd)
    outOfTen("mal", "MyAnimeList", all?.mal)
    // IMDb leads; the others keep the order chosen in the settings.
    val keys = listOf("imdb") + order.filter { it != "imdb" } + found.keys
    return keys.distinct().mapNotNull(found::get)
}

/** Each site with its logo and its rating, in one line, and the user's own at the end. */
@Composable
internal fun TitleRatingsRow(sites: List<SiteRating>, mine: Double?, ink: Color, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val number = kaiNameStyle().copy(fontSize = 14.sp).onPicture()
    Row(
        modifier = modifier.height(RATINGS_ROW_HEIGHT),
        horizontalArrangement = Arrangement.spacedBy(17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        sites.forEach { rating ->
            Row(
                modifier = Modifier.clearAndSetSemantics { contentDescription = "${rating.site} ${rating.value}" },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (rating.icon != null) {
                    val model = remember(context, rating.icon) { ImageRequest.Builder(context).data(rating.icon).build() }
                    AsyncImage(
                        model = model,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = if (rating.key == "imdb") Modifier.size(33.dp, 17.dp) else Modifier.size(18.dp)
                    )
                } else {
                    Text(rating.site, style = number, color = ink.copy(alpha = 0.8f), maxLines = 1)
                }
                Text(rating.value, style = number, color = ink, maxLines = 1)
            }
        }
        if (mine != null) {
            val written = tr("Tu nota: ${formatRating(mine)}", "Your rating: ${formatRating(mine)}")
            Row(
                modifier = Modifier.clearAndSetSemantics { contentDescription = written },
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
                Text(written, style = number, color = ink, maxLines = 1)
            }
        }
    }
}

internal val RATINGS_ROW_HEIGHT = 20.dp
