package com.nuvio.tv.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.nuvio.tv.ui.kai.KaiCardStyle

private val ink = Color(0xFF16181F)

/** The same theme on a light page: its accent and ring stay, its surfaces turn light. */
fun ThemeColorPalette.toLight(): ThemeColorPalette {
    // White and graphite accents would vanish on a light page, so they become ink.
    val accentVanishes = accentGradient.all { it.luminance() > LIGHT_ACCENT_LUMINANCE }
    val accent = if (accentVanishes) ink else secondary
    val brushColors = if (accentVanishes) listOf(ink) else accentGradient
    fun tinted(base: Color, amount: Float) = lerp(base, accent, amount)

    return copy(
        secondary = accent,
        secondaryVariant = if (accentVanishes) ink else secondaryVariant,
        onSecondary = if (accentVanishes) Color.White else onSecondary,
        onSecondaryVariant = if (accentVanishes) Color.White else onSecondaryVariant,
        accentGradient = brushColors,
        focusRing = if (accentVanishes) ink else focusRing,
        focusRingGradient = if (accentVanishes) listOf(ink) else focusRingGradient,
        focusBackground = tinted(Color.White, 0.18f),
        background = tinted(Color(0xFFF5F6FA), 0.03f),
        backgroundElevated = tinted(Color.White, 0.012f),
        backgroundCard = tinted(Color.White, 0.02f),
        surface = tinted(Color.White, 0.016f),
        surfaceVariant = tinted(Color(0xFFEBEDF3), 0.03f),
        panel = tinted(Color.White, 0.012f),
        overlay = Color(0x99101218),
        field = tinted(Color(0xFFEFF1F6), 0.02f),
        menu = Color.White,
        modal = Color.White
    )
}

private const val LIGHT_ACCENT_LUMINANCE = 0.62f

/** The surfaces of the theme as sheets of glass over the page. Menus stay solid: text goes on them. */
fun ThemeColorPalette.toGlass(light: Boolean, style: KaiCardStyle = KaiCardStyle.GLASS): ThemeColorPalette {
    if (style == KaiCardStyle.NORMAL) return copy(background = Color.Transparent)
    val sheet = if (style == KaiCardStyle.GRADIENT) lerp(Color.White, secondary, if (light) 0.22f else 0.55f) else Color.White
    return if (light) {
        copy(
            background = Color.Transparent,
            backgroundElevated = sheet.copy(alpha = 0.46f),
            backgroundCard = sheet.copy(alpha = 0.54f),
            surface = sheet.copy(alpha = 0.50f),
            surfaceVariant = sheet.copy(alpha = 0.66f),
            panel = sheet.copy(alpha = 0.42f),
            field = sheet.copy(alpha = 0.62f),
            focusBackground = sheet.copy(alpha = 0.88f)
        )
    } else {
        copy(
            background = Color.Transparent,
            backgroundElevated = sheet.copy(alpha = 0.07f),
            backgroundCard = sheet.copy(alpha = 0.09f),
            surface = sheet.copy(alpha = 0.08f),
            surfaceVariant = sheet.copy(alpha = 0.13f),
            panel = sheet.copy(alpha = 0.06f),
            field = sheet.copy(alpha = 0.10f),
            focusBackground = sheet.copy(alpha = 0.20f)
        )
    }
}
