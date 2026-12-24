package com.nuvio.tv.core.util

import com.nuvio.tv.LocaleCache
import java.util.Locale

/** Whether the app is being read in Spanish: the language chosen in it, or the one of the TV. */
fun speaksSpanish(): Boolean {
    val chosen = LocaleCache.localeTag.takeIf { it != LocaleCache.UNSET && it.isNotEmpty() }
    return (chosen?.let(Locale::forLanguageTag) ?: Locale.getDefault()).language == "es"
}

/**
 * A text of Kai's own screens in the two languages they are written in, side by side. Any other
 * language of the app reads them in English. Do not keep the result in something that outlives the
 * screen: the language can be changed while the app is open.
 */
fun tr(es: String, en: String): String = if (speaksSpanish()) es else en
