package com.nuvio.tv.core.util

import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import java.util.Locale

/**
 * Formats a duration as a compact label in the user's language, using the platform's ICU data:
 * "1h 20m" in English, "1 שע׳ 20 דק׳" in Hebrew, "1 ч 20 мин" in Russian, and so on.
 *
 * Returns null for a zero or negative duration so callers can drop the label instead of showing "0m".
 * Single implementation for every place that shows a runtime (hero, home carousel, episode cards,
 * post-play), which previously each hardcoded Latin "h" / "m" units.
 */
fun formatRuntimeMinutes(totalMinutes: Int, locale: Locale = Locale.getDefault()): String? {
    if (totalMinutes <= 0) return null
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    // The two languages the app is written in need no platform data. The narrow Spanish form of
    // the platform is "46min"; written out it is easier to read.
    when (locale.language) {
        "es" -> return listOfNotNull("$hours h".takeIf { hours > 0 }, "$minutes min".takeIf { minutes > 0 }).joinToString(" ")
        "en" -> return listOfNotNull("${hours}h".takeIf { hours > 0 }, "${minutes}m".takeIf { minutes > 0 }).joinToString(" ")
    }
    val parts = buildList {
        if (hours > 0) add(Measure(hours, MeasureUnit.HOUR))
        if (minutes > 0) add(Measure(minutes, MeasureUnit.MINUTE))
    }
    return MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.NARROW)
        .formatMeasures(*parts.toTypedArray())
}
