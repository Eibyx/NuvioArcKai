package com.nuvio.tv.ui.kai

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** What is painted behind the screens. */
enum class KaiBackdropStyle {
    /** The artwork of the focused title, full screen. */
    IMAGE,

    /** A soft gradient made from the colours of that artwork. */
    GRADIENT,

    /** The flat colour of the theme. */
    PLAIN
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
    private const val KEY_BACKDROP = "backdrop"
    private const val KEY_TOP_MENU = "top_menu"
    private const val KEY_BIG_CARDS = "big_cards"

    private var prefs: SharedPreferences? = null

    var light by mutableStateOf(false)
        private set
    var backdrop by mutableStateOf(KaiBackdropStyle.IMAGE)
        private set

    /** The hidden menu at the top instead of the side bar. */
    var topMenu by mutableStateOf(true)
        private set

    /** The focused poster grows and pushes its neighbours aside. */
    var growingCards by mutableStateOf(true)
        private set

    var homeSection by mutableStateOf(KaiHomeSection.ALL)

    fun init(context: Context) {
        val store = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = store
        light = store.getBoolean(KEY_LIGHT, false)
        backdrop = store.getString(KEY_BACKDROP, null)
            ?.let { name -> KaiBackdropStyle.entries.firstOrNull { it.name == name } }
            ?: KaiBackdropStyle.IMAGE
        topMenu = store.getBoolean(KEY_TOP_MENU, true)
        growingCards = store.getBoolean(KEY_BIG_CARDS, true)
    }

    fun chooseLight(value: Boolean) {
        light = value
        prefs?.edit()?.putBoolean(KEY_LIGHT, value)?.apply()
    }

    fun chooseBackdrop(value: KaiBackdropStyle) {
        backdrop = value
        prefs?.edit()?.putString(KEY_BACKDROP, value.name)?.apply()
    }

    fun chooseTopMenu(value: Boolean) {
        topMenu = value
        prefs?.edit()?.putBoolean(KEY_TOP_MENU, value)?.apply()
    }

    fun chooseGrowingCards(value: Boolean) {
        growingCards = value
        prefs?.edit()?.putBoolean(KEY_BIG_CARDS, value)?.apply()
    }
}
