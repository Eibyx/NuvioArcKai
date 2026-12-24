package com.nuvio.tv.ui.kai

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Calendar

/** What is painted behind the screens. */
enum class KaiBackdropStyle {
    /** The artwork of the focused title, full screen. */
    IMAGE,

    /** A soft gradient made from the colours of that artwork. */
    GRADIENT,

    /** The flat colour of the theme. */
    PLAIN
}

/** What the cards, buttons and panels are made of. */
enum class KaiCardStyle {
    /** Solid, in the flat colour of the theme. */
    NORMAL,

    /** See-through, with a lit edge. */
    GLASS,

    /** A gradient in the colours of the theme. */
    GRADIENT
}

enum class KaiThemeMode {
    DARK,
    LIGHT,

    /** Light during the day and dark at night. */
    BY_TIME
}

/** Which titles Home shows. The top menu switches it. */
enum class KaiHomeSection { ALL, MOVIES, SERIES, ANIME }

/**
 * Look of the app, kept in memory so a change is drawn on the next frame and read from disk once,
 * before the first frame: reading it from DataStore would flash the dark theme on every start.
 */
object KaiAppearance {
    private const val PREFS = "kai_appearance"
    private const val KEY_LIGHT = "light"
    private const val KEY_MODE = "mode"
    private const val KEY_BACKDROP = "backdrop"
    private const val KEY_CARDS = "cards"
    private const val KEY_TOP_MENU = "top_menu"
    private const val KEY_BIG_CARDS = "big_cards"
    private const val KEY_INTRO = "intro"
    private const val KEY_OWN_FONT = "own_font"

    private var prefs: SharedPreferences? = null

    var mode by mutableStateOf(KaiThemeMode.DARK)
        private set
    private var daytime by mutableStateOf(false)

    val light: Boolean
        get() = when (mode) {
            KaiThemeMode.DARK -> false
            KaiThemeMode.LIGHT -> true
            KaiThemeMode.BY_TIME -> daytime
        }
    var backdrop by mutableStateOf(KaiBackdropStyle.IMAGE)
        private set

    var cards by mutableStateOf(KaiCardStyle.GLASS)
        private set

    /** The hidden menu at the top instead of the side bar. */
    var topMenu by mutableStateOf(true)
        private set

    /** The focused poster grows and pushes its neighbours aside. */
    var growingCards by mutableStateOf(true)
        private set

    /** The animation of the logo when the app is opened. */
    var intro by mutableStateOf(true)
        private set

    /** The family the user brought for every text, or null to use the one chosen among the app's own. */
    var ownFont by mutableStateOf<String?>(null)
        private set

    var homeSection by mutableStateOf(KaiHomeSection.ALL)

    fun init(context: Context) {
        val store = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = store
        mode = store.getString(KEY_MODE, null)
            ?.let { name -> KaiThemeMode.entries.firstOrNull { it.name == name } }
            ?: if (store.getBoolean(KEY_LIGHT, false)) KaiThemeMode.LIGHT else KaiThemeMode.DARK
        refreshTime()
        backdrop = store.getString(KEY_BACKDROP, null)
            ?.let { name -> KaiBackdropStyle.entries.firstOrNull { it.name == name } }
            ?: KaiBackdropStyle.IMAGE
        cards = store.getString(KEY_CARDS, null)
            ?.let { name -> KaiCardStyle.entries.firstOrNull { it.name == name } }
            ?: KaiCardStyle.GLASS
        topMenu = store.getBoolean(KEY_TOP_MENU, true)
        growingCards = store.getBoolean(KEY_BIG_CARDS, true)
        intro = store.getBoolean(KEY_INTRO, true)
        ownFont = store.getString(KEY_OWN_FONT, null)
    }

    /** Looks at the clock again, for [KaiThemeMode.BY_TIME]. Nothing watches it in the background. */
    fun refreshTime() {
        daytime = isDaytime(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    }

    internal fun isDaytime(hour: Int): Boolean = hour in 7..18

    fun chooseMode(value: KaiThemeMode) {
        refreshTime()
        mode = value
        prefs?.edit()?.putString(KEY_MODE, value.name)?.apply()
    }

    fun chooseLight(value: Boolean) = chooseMode(if (value) KaiThemeMode.LIGHT else KaiThemeMode.DARK)

    fun chooseBackdrop(value: KaiBackdropStyle) {
        backdrop = value
        prefs?.edit()?.putString(KEY_BACKDROP, value.name)?.apply()
    }

    fun chooseCards(value: KaiCardStyle) {
        cards = value
        prefs?.edit()?.putString(KEY_CARDS, value.name)?.apply()
    }

    fun chooseTopMenu(value: Boolean) {
        topMenu = value
        prefs?.edit()?.putBoolean(KEY_TOP_MENU, value)?.apply()
    }

    fun chooseGrowingCards(value: Boolean) {
        growingCards = value
        prefs?.edit()?.putBoolean(KEY_BIG_CARDS, value)?.apply()
    }

    fun chooseOwnFont(family: String?) {
        ownFont = family
        prefs?.edit()?.apply { if (family == null) remove(KEY_OWN_FONT) else putString(KEY_OWN_FONT, family) }?.apply()
    }

    fun chooseIntro(value: Boolean) {
        intro = value
        prefs?.edit()?.putBoolean(KEY_INTRO, value)?.apply()
    }
}
