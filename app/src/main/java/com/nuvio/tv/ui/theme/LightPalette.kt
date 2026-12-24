package com.nuvio.tv.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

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
