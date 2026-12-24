package com.nuvio.tv

import java.util.Locale
import org.junit.rules.ExternalResource

/** Runs a test with the app set to [tag], and leaves the language as it was. */
class SpokenLanguage(private val tag: String) : ExternalResource() {
    private val locale = Locale.getDefault()
    private val chosen = LocaleCache.localeTag

    override fun before() {
        Locale.setDefault(Locale.forLanguageTag(tag))
        LocaleCache.localeTag = tag
    }

    override fun after() {
        Locale.setDefault(locale)
        LocaleCache.localeTag = chosen
    }
}
