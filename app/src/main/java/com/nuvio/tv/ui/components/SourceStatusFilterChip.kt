package com.nuvio.tv.ui.components

import com.nuvio.tv.core.util.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.nuvio.tv.ui.kai.KaiPill

enum class SourceChipStatus {
    LOADING,
    SUCCESS,
    ERROR
}

data class SourceChipItem(
    val name: String,
    val status: SourceChipStatus
)

/** A pill of glass with the name of an add-on: it shimmers while it answers, and dims if it fails. */
@Composable
fun SourceStatusFilterChip(
    name: String,
    isSelected: Boolean,
    status: SourceChipStatus = SourceChipStatus.SUCCESS,
    isSelectable: Boolean = true,
    onClick: () -> Unit,
    onFocusSelect: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isError = status == SourceChipStatus.ERROR
    val shakeOffsetPx = remember { Animatable(0f) }

    LaunchedEffect(isError) {
        shakeOffsetPx.snapTo(0f)
        if (!isError) return@LaunchedEffect
        // Two gentle shakes, once.
        shakeOffsetPx.animateTo(3f, tween(80, easing = FastOutSlowInEasing))
        shakeOffsetPx.animateTo(-3f, tween(110, easing = FastOutSlowInEasing))
        shakeOffsetPx.animateTo(2f, tween(90, easing = FastOutSlowInEasing))
        shakeOffsetPx.animateTo(-2f, tween(90, easing = FastOutSlowInEasing))
        shakeOffsetPx.animateTo(0f, tween(140, easing = FastOutSlowInEasing))
    }

    KaiPill(
        text = if (isError) tr("$name, sin respuesta", "$name, no answer") else name,
        onClick = { if (isSelectable) onClick() },
        selected = isSelected,
        solidOnFocus = isSelectable,
        modifier = modifier
            .graphicsLayer {
                alpha = if (isError) 0.62f else 1f
                translationX = shakeOffsetPx.value
            }
            .shimmer(status == SourceChipStatus.LOADING),
        onFocus = { focused ->
            if (focused && !isSelected && isSelectable) onFocusSelect?.invoke()
        }
    )
}
