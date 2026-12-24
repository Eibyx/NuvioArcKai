package com.nuvio.tv.ui.screens.settings

/** Sections of the settings, in the order they are listed. */
internal enum class SettingsCategory {
    PROFILE,
    APPEARANCE,
    HOME,
    DETAILS,
    PLAYBACK,
    SUBTITLES,
    CLOUD,
    PHONE,
    TRACKING,
    ADDONS,
    NETWORK,
    ABOUT,
    DEBUG
}

/**
 * The simple mode keeps what a home needs and leaves out the sections that are only fine tuning;
 * the basics of the subtitles are then inside [SettingsCategory.PLAYBACK].
 */
internal fun visibleSettingsCategories(
    isEssentialMode: Boolean,
    isDebugBuild: Boolean
): List<SettingsCategory> = SettingsCategory.entries.filter { category ->
    when (category) {
        SettingsCategory.DETAILS, SettingsCategory.SUBTITLES -> !isEssentialMode
        SettingsCategory.DEBUG -> isDebugBuild && !isEssentialMode
        else -> true
    }
}
