package com.nuvio.tv.ui.screens.cast

import com.nuvio.tv.LocaleCache
import com.nuvio.tv.SpokenLanguage
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.domain.model.PersonCredit
import com.nuvio.tv.domain.model.PosterShape
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class PersonFilmographyTest {
    @get:Rule
    val language = SpokenLanguage("es-PE")

    private val today = LocalDate.of(2026, 12, 24)

    private fun credit(
        id: Int,
        job: String = PersonCredit.ACTING,
        type: ContentType = ContentType.MOVIE,
        date: String? = null,
        rating: Double? = null,
        votes: Int = 100,
        popularity: Double = 0.0
    ) = PersonCredit(
        item = MetaPreview(
            id = "tmdb:$id", type = type, name = "Título $id", poster = null, posterShape = PosterShape.POSTER,
            background = null, logo = null, description = null, releaseInfo = date?.take(4), imdbRating = null,
            genres = emptyList()
        ),
        department = job, roles = emptyList(), date = date, rating = rating, votes = votes, popularity = popularity
    )

    @Test
    fun `says the same in english`() {
        LocaleCache.localeTag = "en"

        assertEquals("Filmography", PersonTab.FILMOGRAPHY.title)
        assertEquals("Newest", PersonOrder.NEWEST.title)
        assertEquals("Directing", personJobName("Directing"))
        assertEquals("December 27, 1995 (30 years old)", personBirth("1995-12-27", null, java.time.LocalDate.of(2026, 12, 24)))
    }

    private fun List<PersonCredit>.ids() = map { it.item.id.removePrefix("tmdb:").toInt() }

    @Test
    fun `the job shown first is the one the person is known for`() {
        val credits = listOf(credit(1), credit(2), credit(3, job = "Directing"))
        assertEquals("Directing", firstPersonJob(credits, "Directing"))
        assertEquals(PersonCredit.ACTING, firstPersonJob(credits, "Something else"))
        assertNull(firstPersonJob(listOf(credit(1)), "Acting"))
    }

    @Test
    fun `titles are filtered and sorted`() {
        val credits = listOf(
            credit(1, date = "2001-01-01", rating = 9.9, votes = 2, popularity = 5.0),
            credit(2, date = "2020-01-01", rating = 7.0, popularity = 1.0),
            credit(3, date = null, rating = 8.0, popularity = 9.0),
            credit(4, type = ContentType.SERIES, date = "2010-01-01", rating = 6.0, popularity = 2.0)
        )
        assertEquals(listOf(2, 4, 1, 3), personTitles(credits, null, PersonMedia.ALL, PersonOrder.NEWEST).ids())
        assertEquals(listOf(3, 2, 4, 1), personTitles(credits, null, PersonMedia.ALL, PersonOrder.RATING).ids())
        assertEquals(listOf(3, 1, 2), personTitles(credits, null, PersonMedia.FILMS, PersonOrder.POPULAR).ids())
        assertEquals(listOf(4), personTitles(credits, null, PersonMedia.SERIES, PersonOrder.NEWEST).ids())
    }

    @Test
    fun `a title with two jobs is shown once and a film and a series can share the number`() {
        val credits = listOf(credit(1), credit(1, job = "Directing"), credit(1, type = ContentType.SERIES))
        assertEquals(2, personTitles(credits, null, PersonMedia.ALL, PersonOrder.NEWEST).size)
        assertEquals(1, personTitles(credits, "Directing", PersonMedia.ALL, PersonOrder.NEWEST).size)
    }

    @Test
    fun `what comes next is sorted by its day`() {
        val credits = listOf(credit(1, date = "2027-05-01"), credit(2, date = "2026-12-25"), credit(3, date = "2026-12-24"), credit(4))
        assertEquals(listOf(2, 1), personUpcoming(credits, today).ids())
    }

    @Test
    fun `dates and counts are said in words`() {
        assertEquals("27 de diciembre de 1995 (30 años)", personBirth("1995-12-27", null, today))
        assertEquals("1 de enero de 1930 – 31 de diciembre de 1999 (69 años)", personBirth("1930-01-01", "1999-12-31", today))
        assertNull(personBirth(null, null, today))
        assertEquals("2 títulos desde 1998", personCount(listOf(credit(1, date = "1998-01-01"), credit(2, date = "2020-01-01"))))
        assertEquals("1 título", personCount(listOf(credit(1))))
        assertNull(personCount(emptyList()))
    }
}
