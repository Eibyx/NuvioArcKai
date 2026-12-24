package com.nuvio.tv.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.brandWordmarkResource

@Composable
fun BrandWordmark(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Fit,
    alpha: Float = 1f,
    drawableOverride: Int? = null
) {
    val wordmark = painterResource(id = drawableOverride ?: NuvioTheme.currentTheme.brandWordmarkResource)
    val dark = drawableOverride == null && NuvioTheme.colors.isLight
    val ink = NuvioTheme.colors.TextPrimary
    Image(
        painter = if (dark) remember(wordmark, ink) { DarkLettersPainter(wordmark, ink) } else wordmark,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        alpha = alpha
    )
}

/** The letters of the wordmark are white, so on a light page they are drawn in the colour of the text. */
private class DarkLettersPainter(private val wordmark: Painter, ink: Color) : Painter() {
    private val letters = ColorFilter.tint(ink)
    private var strength = 1f

    override val intrinsicSize: Size get() = wordmark.intrinsicSize

    override fun applyAlpha(alpha: Float): Boolean {
        strength = alpha
        return true
    }

    override fun DrawScope.onDraw() {
        val split = size.width * MARK_SHARE
        clipRect(right = split) { with(wordmark) { draw(size, strength) } }
        val name = size.height * NAME_SHARE
        clipRect(left = split, bottom = name) { with(wordmark) { draw(size, strength, letters) } }
        clipRect(left = split, top = name) { with(wordmark) { draw(size, strength) } }
    }

    private companion object {
        /** The play mark ends at pixel 313 of 1085 and the letters begin at 380, in every colour of it. */
        const val MARK_SHARE = 0.32f

        /** The name ends at pixel 224 of 344 and "MODERN", which has colours of its own, begins at 268. */
        const val NAME_SHARE = 0.72f
    }
}
