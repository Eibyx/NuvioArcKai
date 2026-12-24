package com.nuvio.tv.ui.kai

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import com.nuvio.tv.ui.theme.NuvioTheme

internal const val KAI_GROW_MS = 280

/** How much the card in focus grows, upwards and to the right: its row keeps its edge and base. */
internal const val KAI_CARD_GROWTH = 1.19f
internal val CARD_GROWS_FROM = TransformOrigin(0f, 1f)
internal val CARD_GROW_SPEC = tween<Float>(KAI_GROW_MS, easing = KaiEaseOut)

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
        animationSpec = tween(KAI_GROW_MS, easing = KaiEaseOut),
        label = "cardShift"
    )
}

/** The ring of the card in focus: outside of it, with a little air in between. */
@Composable
internal fun kaiRing(cornerRadius: Dp, gap: Dp = 3.2.dp, width: Dp = 2.2.dp): Border {
    val ring = NuvioTheme.focusRing.border(width)
    return remember(ring, cornerRadius, gap) {
        Border(border = ring, inset = gap, shape = RoundedCornerShape(cornerRadius + gap))
    }
}
