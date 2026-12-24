package com.nuvio.tv.ui.screens.settings

/** Sections of the settings, in the order they are listed. */
internal enum class SettingsCategory {
    PROFILE,
    APPEARANCE,
    HOME,
    DETAILS,
    PLAYBACK,
    ADDONS,
    TRACKING,
    PHONE,
    NETWORK,
    ABOUT,
    DEBUG
}

/**
 * The simple mode keeps what a home needs and leaves out the sections that are only fine tuning.
 * One place for each thing: the subtitles are part of [SettingsCategory.PLAYBACK], and everything the
 * videos come from, add-ons, TorBox, clouds and servers, is in [SettingsCategory.ADDONS].
 */
internal fun visibleSettingsCategories(
    isEssentialMode: Boolean,
    isDebugBuild: Boolean
): List<SettingsCategory> = SettingsCategory.entries.filter { category ->
    when (category) {
        SettingsCategory.DETAILS -> !isEssentialMode
        SettingsCategory.DEBUG -> isDebugBuild && !isEssentialMode
        else -> true
    }
}
