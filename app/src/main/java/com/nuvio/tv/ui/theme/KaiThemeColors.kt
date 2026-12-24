package com.nuvio.tv.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Colours of this build, next to the ones that came with the app. */
object KaiThemeColors {
    val Amethyst = palette(
        gradient = listOf(Color(0xFF7B3FE4), Color(0xFFA45CFF), Color(0xFFE0A8FF)),
        secondary = Color(0xFFA45CFF),
        secondaryVariant = Color(0xFF7B3FE4),
        onSecondary = NuvioPrimitives.white,
        ring = Color(0xFFC79BFF),
        focus = Color(0xFF2C1A4A),
        background = Color(0xFF0D0B14),
        elevated = Color(0xFF19152A),
        card = Color(0xFF201A33)
    )

    val Blossom = palette(
        gradient = listOf(Color(0xFFE0407F), Color(0xFFFF6FA5), Color(0xFFFFB3CC)),
        secondary = Color(0xFFF0508F),
        secondaryVariant = Color(0xFFD9366F),
        onSecondary = NuvioPrimitives.white,
        ring = Color(0xFFFF9CC2),
        focus = Color(0xFF43182B),
        background = Color(0xFF120B0F),
        elevated = Color(0xFF20141B),
        card = Color(0xFF281922)
    )

    val Lagoon = palette(
        gradient = listOf(Color(0xFF0C9AA8), Color(0xFF22D3EE), Color(0xFF7CF0DC)),
        secondary = Color(0xFF14B8C4),
        secondaryVariant = Color(0xFF0E8F9C),
        onSecondary = NuvioPrimitives.neutral925,
        ring = Color(0xFF6FE6EA),
        focus = Color(0xFF0F3338),
        background = Color(0xFF080F11),
        elevated = Color(0xFF101C1F),
        card = Color(0xFF142528)
    )

    val Sunset = palette(
        gradient = listOf(Color(0xFFE8403A), Color(0xFFFF7A1A), Color(0xFFFFC15A)),
        secondary = Color(0xFFFF7A1A),
        secondaryVariant = Color(0xFFE5471F),
        onSecondary = NuvioPrimitives.neutral925,
        ring = Color(0xFFFFB27A),
        focus = Color(0xFF43240F),
        background = Color(0xFF120C08),
        elevated = Color(0xFF201710),
        card = Color(0xFF281D14)
    )

    val Sky = palette(
        gradient = listOf(Color(0xFF1B74E4), Color(0xFF3FA9FF), Color(0xFFA5DCFF)),
        secondary = Color(0xFF2E9BFF),
        secondaryVariant = Color(0xFF1B74E4),
        onSecondary = NuvioPrimitives.white,
        ring = Color(0xFF8CCBFF),
        focus = Color(0xFF12304D),
        background = Color(0xFF090D13),
        elevated = Color(0xFF121A26),
        card = Color(0xFF17212F)
    )

    private fun palette(
        gradient: List<Color>,
        secondary: Color,
        secondaryVariant: Color,
        onSecondary: Color,
        ring: Color,
        focus: Color,
        background: Color,
        elevated: Color,
        card: Color
    ): ThemeColorPalette {
        val surface = lerp(elevated, card, 0.5f)
        return ThemeColorPalette(
            secondary = secondary,
            secondaryVariant = secondaryVariant,
            onSecondary = onSecondary,
            accentGradient = gradient,
            focusRing = ring,
            focusRingGradient = gradient,
            focusBackground = focus,
            background = background,
            backgroundElevated = elevated,
            backgroundCard = card,
            surface = surface,
            surfaceVariant = lerp(card, Color.White, 0.05f),
            panel = elevated,
            field = lerp(card, Color.White, 0.02f),
            menu = surface,
            modal = elevated
        )
    }
}
