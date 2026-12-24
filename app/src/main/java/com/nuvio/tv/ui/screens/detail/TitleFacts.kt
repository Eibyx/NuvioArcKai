package com.nuvio.tv.ui.screens.detail

import com.nuvio.tv.core.util.formatRuntimeMinutes
import com.nuvio.tv.core.util.parseRuntimeMinutes
import com.nuvio.tv.core.util.tr
import com.nuvio.tv.domain.model.Meta
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Genres the line under the logo names; the rest are among the details. */
private const val GENRES_ON_TOP = 3

/** The line under the logo: when it is from, what it is about and how long. */
internal fun heroFacts(meta: Meta, seasonCount: Int, genreName: (String) -> String): List<String> = buildList {
    yearsOf(meta.releaseInfo)?.let(::add)
    meta.genres.take(GENRES_ON_TOP)
        .map(genreName)
        .mapIndexed { index, genre -> if (index == 0) genre else genre.replaceFirstChar(Char::lowercase) }
        .joinToString(", ")
        .takeIf { it.isNotBlank() }
        ?.let(::add)
    if (seasonCount > 0) {
        add(if (seasonCount == 1) tr("1 temporada", "1 season") else tr("$seasonCount temporadas", "$seasonCount seasons"))
    } else {
        lengthOf(meta)?.let(::add)
    }
}

/** The small print at the end of the page: only what the line under the logo has not said. */
internal fun moreFacts(
    meta: Meta,
    seasonCount: Int,
    showFullReleaseDate: Boolean,
    genreName: (String) -> String
): List<Pair<String, String>> = buildList {
    fun fact(name: String, value: String?) {
        if (!value.isNullOrBlank()) add(name to value)
    }
    fact(tr("Estreno", "Release"), fullDate(meta.released).takeIf { showFullReleaseDate })
    fact(tr("Estado", "Status"), statusName(meta.status))
    fact(tr("Cada episodio", "Each episode"), lengthOf(meta).takeIf { seasonCount > 0 })
    fact(tr("Edad", "Age rating"), meta.ageRating?.trim())
    fact(tr("País", "Country"), countryNames(meta.country))
    fact(tr("Idioma", "Language"), languageName(meta.language))
    fact(tr("Más géneros", "More genres"), meta.genres.drop(GENRES_ON_TOP).joinToString(", ", transform = genreName))
}

private fun lengthOf(meta: Meta): String? = parseRuntimeMinutes(meta.runtime)?.let(::formatRuntimeMinutes)

/** "2026-" is a series that has not ended. */
private fun yearsOf(raw: String?): String? {
    val years = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (!years.endsWith("-") && !years.endsWith("–")) return years
    val since = years.dropLast(1).trim()
    return if (since.isEmpty()) null else tr("Desde $since", "Since $since")
}

private fun pageLocale(): Locale = Locale.forLanguageTag(tr("es", "en"))

private fun fullDate(released: String?): String? {
    val raw = released?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val date = runCatching { OffsetDateTime.parse(raw).toLocalDate() }
        .recoverCatching { LocalDate.parse(raw.take(10)) }
        .getOrNull() ?: return null
    return date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(pageLocale()))
}

private fun statusName(status: String?): String? = when (val raw = status?.trim()?.lowercase()) {
    null, "" -> null
    "ended" -> tr("Terminada", "Ended")
    "continuing", "returning series", "current" -> tr("En emisión", "On air")
    "cancelled", "canceled" -> tr("Cancelada", "Canceled")
    "released" -> tr("Estrenada", "Released")
    "planned" -> tr("Anunciada", "Announced")
    "rumored" -> tr("Solo un rumor", "Only a rumor")
    "in production" -> tr("En producción", "In production")
    "post production" -> tr("En edición", "In post-production")
    else -> raw.replaceFirstChar(Char::uppercase)
}

/** Add-ons write a country as its code or as its English name: both end in the user's language. */
private fun countryNames(raw: String?): String? = raw?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
    ?.map { written ->
        val code = when (written.length) {
            2 -> written.uppercase()
            3 -> COUNTRY_CODES[written.lowercase()] ?: threeLetterCountries[written.uppercase()]
            else -> COUNTRY_CODES[written.lowercase()]
        }
        code?.let { Locale("", it).getDisplayCountry(pageLocale()) }?.takeIf { it.isNotBlank() && it != code } ?: written
    }
    ?.distinct()
    ?.joinToString(", ")

private fun languageName(raw: String?): String? {
    val code = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (code.length > 3) return code
    return Locale.forLanguageTag(code).getDisplayLanguage(pageLocale()).ifBlank { code }
        .replaceFirstChar(Char::uppercase)
}

/** TheTVDB writes the three letters: "jpn". */
private val threeLetterCountries: Map<String, String> by lazy {
    Locale.getISOCountries().mapNotNull { code ->
        runCatching { Locale("", code).isO3Country }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { it to code }
    }.toMap()
}

/** The countries most titles come from, as TMDB and IMDb write them. */
private val COUNTRY_CODES: Map<String, String> by lazy(LazyThreadSafetyMode.PUBLICATION) {
    ("japan=JP;united states=US;united states of america=US;usa=US;united kingdom=GB;uk=GB;great britain=GB;" +
        "south korea=KR;korea=KR;republic of korea=KR;north korea=KP;china=CN;hong kong=HK;taiwan=TW;thailand=TH;" +
        "india=IN;indonesia=ID;philippines=PH;malaysia=MY;singapore=SG;vietnam=VN;france=FR;germany=DE;west germany=DE;" +
        "spain=ES;italy=IT;portugal=PT;ireland=IE;belgium=BE;netherlands=NL;luxembourg=LU;switzerland=CH;austria=AT;" +
        "denmark=DK;sweden=SE;norway=NO;finland=FI;iceland=IS;poland=PL;czech republic=CZ;czechia=CZ;slovakia=SK;" +
        "hungary=HU;romania=RO;bulgaria=BG;greece=GR;croatia=HR;serbia=RS;slovenia=SI;ukraine=UA;russia=RU;" +
        "turkey=TR;turkiye=TR;türkiye=TR;israel=IL;iran=IR;lebanon=LB;egypt=EG;saudi arabia=SA;united arab emirates=AE;" +
        "morocco=MA;south africa=ZA;nigeria=NG;canada=CA;mexico=MX;peru=PE;chile=CL;argentina=AR;colombia=CO;" +
        "venezuela=VE;ecuador=EC;bolivia=BO;uruguay=UY;paraguay=PY;brazil=BR;cuba=CU;dominican republic=DO;" +
        "puerto rico=PR;costa rica=CR;guatemala=GT;panama=PA;australia=AU;new zealand=NZ;estonia=EE;latvia=LV;lithuania=LT")
        .split(";").associate { it.substringBefore("=") to it.substringAfter("=") }
}
