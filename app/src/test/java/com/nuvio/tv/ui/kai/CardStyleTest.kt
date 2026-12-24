package com.nuvio.tv.ui.kai

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import com.nuvio.tv.domain.model.AppTheme
import com.nuvio.tv.ui.theme.ThemeColors
import com.nuvio.tv.ui.theme.accentBrush
import com.nuvio.tv.ui.theme.createFocusRingStyle
import com.nuvio.tv.ui.theme.toLight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardStyleTest {
    private fun contrast(one: Color, other: Color): Float {
        val (high, low) = listOf(one.luminance(), other.luminance()).sortedDescending()
        return (high + 0.05f) / (low + 0.05f)
    }

    @Test
    fun `letters read well on the gradient of every theme`() {
        AppTheme.entries.forEach { theme ->
            val dark = ThemeColors.getColorPalette(theme)
            listOf(true, false).forEach { strong ->
                gradientPaint(dark, isLight = false, strong = strong).across!!.forEach {
                    assertTrue("$theme dark", contrast(Color.White, it.copy(alpha = 1f)) >= 4.5f)
                }
                gradientPaint(dark.toLight(), isLight = true, strong = strong).across!!.forEach {
                    assertTrue("$theme light", contrast(Color(0xFF16181F), it.copy(alpha = 1f)) >= 4.5f)
                }
            }
        }
    }

    @Test
    fun `the gradient changes from one side to the other`() {
        AppTheme.entries.forEach { theme ->
            val across = gradientPaint(ThemeColors.getColorPalette(theme), isLight = false, strong = true).across!!
            assertNotEquals("$theme", across.first(), across.last())
        }
    }

    @Test
    fun `a normal card hides what is behind it, also while it has the focus`() {
        listOf(Color(0xFF1D1B2B) to false, Color.White to true).forEach { (card, light) ->
            val paint = flatPaint(card, light)
            assertEquals(1f, paint.top.alpha, 0f)
            assertEquals(1f, paint.lit().top.alpha, 0f)
            assertNotEquals(paint.top, paint.lit().top)
        }
    }

    @Test
    fun `the line of the focus has the colour of the chosen theme`() {
        AppTheme.entries.forEach { theme ->
            val palette = ThemeColors.getColorPalette(theme)
            assertEquals("$theme", palette.accentGradient, palette.focusRingGradient)
        }
        val red = ThemeColors.getColorPalette(AppTheme.CRIMSON)
        assertEquals(SolidColor(red.secondary), createFocusRingStyle(red).brush())
        assertEquals(red.accentBrush(), createFocusRingStyle(red).brush())
    }
}
