package com.nuvio.tv.ui.screens.cast

import com.nuvio.tv.core.util.speaksSpanish
import com.nuvio.tv.core.util.tr
import com.nuvio.tv.domain.model.ContentType
import com.nuvio.tv.domain.model.PersonCredit
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale

internal enum class PersonTab(private val es: String, private val en: String) {
    SUMMARY("Resumen", "Summary"),
    FILMOGRAPHY("Filmografía", "Filmography"),
    PHOTOS("Fotos", "Photos");

    val title: String get() = tr(es, en)
}

internal enum class PersonMedia(private val es: String, private val en: String) {
    ALL("Todo", "All"),
    FILMS("Películas", "Movies"),
    SERIES("Series", "Series");

    val title: String get() = tr(es, en)
}

internal enum class PersonOrder(private val es: String, private val en: String) {
    NEWEST("Lo más nuevo", "Newest"),
    RATING("Mejor nota", "Best rated"),
    POPULAR("Más popular", "Most popular");

    val title: String get() = tr(es, en)

    fun next(): PersonOrder = entries[(ordinal + 1) % entries.size]
}

/** The jobs of a person and how many titles each has, the most frequent first. */
internal fun personJobs(credits: List<PersonCredit>): List<Pair<String, Int>> =
    credits.groupingBy { it.department }.eachCount()
        .entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .map { it.key to it.value }

/** The job shown first: what the person is known for. Null, which is every job, when there is only one. */
internal fun firstPersonJob(credits: List<PersonCredit>, knownFor: String?): String? {
    val jobs = personJobs(credits)
    if (jobs.size <= 1) return null
    return jobs.firstOrNull { it.first.equals(knownFor?.trim(), ignoreCase = true) }?.first ?: jobs.first().first
}

internal fun personTitles(
    credits: List<PersonCredit>,
    job: String?,
    media: PersonMedia,
    order: PersonOrder
): List<PersonCredit> {
    val chosen = credits.filter { credit ->
        (job == null || credit.department == job) && when (media) {
            PersonMedia.ALL -> true
            PersonMedia.FILMS -> credit.item.type == ContentType.MOVIE
            PersonMedia.SERIES -> credit.item.type != ContentType.MOVIE
        }
    }
    val sorted = when (order) {
        PersonOrder.NEWEST -> chosen.sortedByDescending { it.date.orEmpty() }
        // A 10 given by two people says little: those go after the titles with real votes.
        PersonOrder.RATING -> chosen.sortedWith(
            compareBy<PersonCredit> { it.votes < ENOUGH_VOTES || it.rating == null }
                .thenByDescending { it.rating ?: 0.0 }
        )
        PersonOrder.POPULAR -> chosen.sortedByDescending { it.popularity }
    }
    // Someone who directs and acts in the same film has it once when every job is shown.
    return sorted.distinctBy { it.item.apiType to it.item.id }
}

/** What comes out from [today] on, the nearest first. */
internal fun personUpcoming(credits: List<PersonCredit>, today: LocalDate): List<PersonCredit> =
    credits.filter { credit -> personDay(credit.date)?.isAfter(today) == true }
        .sortedBy { it.date }
        .distinctBy { it.item.apiType to it.item.id }

internal fun personJobName(job: String): String = when (job.trim().lowercase(Locale.ROOT)) {
    "acting", "actors" -> tr("Actuación", "Acting")
    "directing" -> tr("Dirección", "Directing")
    "writing" -> tr("Guion", "Writing")
    "production" -> tr("Producción", "Production")
    "camera" -> tr("Fotografía", "Photography")
    "editing" -> tr("Montaje", "Editing")
    "sound" -> tr("Sonido", "Sound")
    "art" -> tr("Arte", "Art")
    "costume & make-up" -> tr("Vestuario y maquillaje", "Costume and make-up")
    "visual effects" -> tr("Efectos visuales", "Visual effects")
    "lighting" -> tr("Iluminación", "Lighting")
    "creator" -> tr("Creación", "Creator")
    "crew" -> tr("Equipo", "Crew")
    else -> job
}

/** "27 de diciembre de 1995 (30 años)", or both dates and the age when the person died. */
internal fun personBirth(birthday: String?, deathday: String?, today: LocalDate): String? {
    val born = personDay(birthday) ?: return birthday?.takeIf { it.isNotBlank() }
    val died = personDay(deathday)
    val age = Period.between(born, died ?: today).years.takeIf { it >= 0 }
    val years = when (age) {
        null -> ""
        1 -> tr(" (1 año)", " (1 year old)")
        else -> tr(" ($age años)", " ($age years old)")
    }
    return if (died == null) born.inWords() + years else "${born.inWords()} – ${died.inWords()}$years"
}

/** "84 títulos desde 1998". */
internal fun personCount(credits: List<PersonCredit>): String? {
    val titles = credits.distinctBy { it.item.apiType to it.item.id }
    if (titles.isEmpty()) return null
    val count = if (titles.size == 1) tr("1 título", "1 title") else tr("${titles.size} títulos", "${titles.size} titles")
    val first = titles.mapNotNull { it.date?.take(4)?.toIntOrNull() }.minOrNull() ?: return count
    return tr("$count desde $first", "$count since $first")
}

internal fun personDay(text: String?): LocalDate? =
    text?.trim()?.takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

private fun LocalDate.inWords(): String =
    if (speaksSpanish()) format(DateTimeFormatter.ofPattern("d 'de' MMMM 'de' y", Locale.forLanguageTag("es")))
    else format(DateTimeFormatter.ofPattern("MMMM d, y", Locale.US))

private const val ENOUGH_VOTES = 10
