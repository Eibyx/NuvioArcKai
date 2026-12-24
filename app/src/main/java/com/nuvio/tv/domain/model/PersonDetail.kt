package com.nuvio.tv.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class PersonDetail(
    val tmdbId: Int,
    val name: String,
    val biography: String?,
    val birthday: String?,
    val deathday: String?,
    val placeOfBirth: String?,
    val profilePhoto: String?,
    val knownFor: String?,
    val movieCredits: List<MetaPreview>,
    val tvCredits: List<MetaPreview>,
    /** Every title with what the person did in it, for the filmography. */
    val filmography: List<PersonCredit> = emptyList()
)

/** One title of a person, for one job: acting or a department of the crew. */
@Immutable
data class PersonCredit(
    val item: MetaPreview,
    /** [ACTING] or the department as TMDB calls it: "Directing", "Writing"… */
    val department: String,
    /** The characters played, or the jobs done. */
    val roles: List<String>,
    /** Day of release, "2021-09-15", when it is known. */
    val date: String?,
    val rating: Double?,
    val votes: Int,
    val popularity: Double
) {
    companion object {
        const val ACTING = "Acting"
    }
}

/** A photo of a person: a small one for the grid and the large one. */
@Immutable
data class PersonPhoto(val small: String, val large: String)
