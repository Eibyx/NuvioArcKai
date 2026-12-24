package com.nuvio.tv.ui.kai

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.Border
import com.nuvio.tv.ui.theme.NuvioTheme

/** How much the card in focus grows, upwards and to the right: its row keeps its edge and base. */
internal const val KAI_CARD_GROWTH = 1.08f
internal val CARD_GROWS_FROM = TransformOrigin(0f, 1f)
internal val CARD_GROW_SPEC = kaiGlide()

/**
 * The movement of everything that follows the focus. A spring without bounce: it starts and stops
 * softly, and when the next key comes half way it goes on from the speed it had instead of starting
 * again. It ends once it is [still] close, which has to be little next to the way it goes.
 */
internal fun kaiGlide(still: Float = 0.0005f): SpringSpec<Float> =
    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 210f, visibilityThreshold = still)

/**
 * The same for a page or a row that scrolls, in pixels. Not calmer than this: the top of the home
 * page waits for its rows to stop before it changes the title.
 */
internal val KAI_SCROLL_SPEC: SpringSpec<Float> =
    spring(dampingRatio = 0.95f, stiffness = 180f, visibilityThreshold = 0.5f)

/** Which card of a row holds the focus, so that the cards after it can make room for it. */
@Stable
class KaiRowFocus {
    private var index by mutableIntStateOf(NONE)

    fun onCard(card: Int, focused: Boolean) {
        if (focused) index = card else if (index == card) index = NONE
    }

    fun isBefore(card: Int): Boolean = index != NONE && index < card

    private companion object {
        const val NONE = -1
    }
}

/** 0 at rest, 1 once the card has moved aside. Read it while drawing, never while composing. */
@Composable
internal fun rememberCardShift(row: KaiRowFocus?, card: Int, enabled: Boolean): State<Float> {
    val aside by remember(row, card, enabled) {
        derivedStateOf { enabled && row != null && row.isBefore(card) }
    }
    return animateFloatAsState(
        targetValue = if (aside) 1f else 0f,
        animationSpec = CARD_GROW_SPEC,
        label = "cardShift"
    )
}

/** The line of the card in focus, on its very edge. */
@Composable
internal fun kaiRing(cornerRadius: Dp): Border {
    val ring = NuvioTheme.focusRing.border(KaiRingWidth)
    return remember(ring, cornerRadius) { Border(border = ring, shape = RoundedCornerShape(cornerRadius)) }
}
