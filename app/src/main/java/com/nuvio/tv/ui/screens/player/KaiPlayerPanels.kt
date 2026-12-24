package com.nuvio.tv.ui.screens.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.ui.kai.KaiEaseOut
import com.nuvio.tv.ui.kai.KaiGlassPaint
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.PillShape
import com.nuvio.tv.ui.kai.kaiGlass

/** Darkens the video behind a panel, the same on both sides, with a little of the theme in it. */
internal fun Modifier.kaiPlayerShade(colors: KaiPlayerColors, strength: Float = 1f): Modifier = drawWithCache {
    val shade = Brush.verticalGradient(
        0f to colors.shade.copy(alpha = 0.62f * strength),
        0.45f to colors.shade.copy(alpha = 0.58f * strength),
        1f to colors.shade.copy(alpha = 0.92f * strength)
    )
    onDrawBehind { drawRect(shade) }
}

/** A panel over the video: the picture darkens and the panel comes up from where the balls are. */
@Composable
internal fun KaiPlayerSheet(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = rememberKaiPlayerColors()
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(170)),
        exit = fadeOut(tween(140)),
        modifier = modifier
    ) {
        Box(Modifier.fillMaxSize().kaiPlayerShade(colors)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .animateEnterExit(
                        enter = slideInVertically(tween(260, easing = KaiEaseOut)) { it / 12 },
                        exit = slideOutVertically(tween(150)) { it / 16 }
                    ),
                content = content
            )
        }
    }
}

internal val KaiPanelShape = RoundedCornerShape(28.dp)

/** The glass panel of the player, always in the middle, with its title centred on top. */
@Composable
internal fun BoxScope.KaiPlayerPanel(
    title: String,
    width: Dp,
    modifier: Modifier = Modifier,
    height: Dp = Dp.Unspecified,
    note: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = rememberKaiPlayerColors()
    Column(
        modifier = modifier
            .align(Alignment.Center)
            .width(width)
            .then(if (height == Dp.Unspecified) Modifier.heightIn(max = 484.dp) else Modifier.height(height))
            .kaiGlass(colors.panel, KaiPanelShape)
            .padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                KaiPanelTitle(title)
                if (!note.isNullOrBlank()) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = Color.White.copy(alpha = 0.66f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 1.dp, start = 90.dp, end = 90.dp)
                    )
                }
            }
            if (trailing != null) Box(Modifier.align(Alignment.CenterEnd)) { trailing() }
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
internal fun KaiPanelTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

/** What is chosen wears the colours of the theme; the rest is a thin sheet of glass. */
@Composable
internal fun Modifier.kaiPlayerChoice(selected: Boolean, shape: Shape, focused: Boolean = false): Modifier {
    val colors = rememberKaiPlayerColors()
    val paint = remember(selected, focused) {
        when {
            focused -> KaiGlassPaint(
                Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.20f),
                Color.White.copy(alpha = 0.46f), Color.White.copy(alpha = 0.16f)
            )
            else -> KaiGlassPaint(
                Color.White.copy(alpha = 0.115f), Color.White.copy(alpha = 0.06f),
                Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.06f)
            )
        }
    }
    return if (selected) background(colors.fill, shape) else kaiGlass(paint, shape)
}

/** One line of a panel: a name, something short after it, and the theme when it is the chosen one. */
@Composable
internal fun KaiPlayerRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    trailing: String? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    height: Dp = 40.dp,
    maxLines: Int = 1,
    onFocus: (Boolean) -> Unit = {}
) {
    val colors = rememberKaiPlayerColors()
    val shape = RoundedCornerShape(14.dp)
    KaiPressable(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        enabled = enabled,
        focusedScale = 1.015f,
        onFocus = onFocus
    ) { focused ->
        val ink = if (selected) colors.onGradient else Color.White
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = height)
                .kaiPlayerChoice(selected, shape, focused)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = if (selected || focused) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (enabled) ink else ink.copy(alpha = 0.45f),
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis
                )
                if (!detail.isNullOrBlank()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = ink.copy(alpha = 0.72f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!trailing.isNullOrBlank()) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = ink.copy(alpha = 0.78f),
                    maxLines = 1,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
    }
}

/** A pill over the video: white with the focus, the colours of the theme when it is what is chosen. */
@Composable
internal fun KaiPlayerPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    height: Dp = 38.dp,
    onFocus: (Boolean) -> Unit = {}
) {
    val colors = rememberKaiPlayerColors()
    KaiPressable(
        onClick = onClick,
        modifier = modifier,
        shape = PillShape,
        enabled = enabled,
        focusedScale = 1.04f,
        onFocus = onFocus,
        contentAlignment = Alignment.Center
    ) { focused ->
        val ink = when {
            focused -> Color(0xFF0B0A12)
            selected -> colors.onGradient
            else -> Color.White
        }
        Row(
            modifier = Modifier
                .height(height)
                .then(if (focused) Modifier.background(Color.White, PillShape) else Modifier.kaiPlayerChoice(selected, PillShape))
                .padding(horizontal = height * 0.42f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = ink.dim(enabled), modifier = Modifier.size(height * 0.46f))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold),
                color = ink.dim(enabled),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** A small round button over the video, like the ones for more and less. */
@Composable
internal fun KaiPlayerRound(icon: ImageVector, name: String?, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 32.dp) {
    KaiPressable(
        onClick = onClick,
        modifier = modifier.semantics { if (name != null) contentDescription = name },
        shape = CircleShape,
        focusedScale = 1.08f,
        contentAlignment = Alignment.Center
    ) { focused ->
        Box(
            modifier = Modifier
                .size(size)
                .then(if (focused) Modifier.background(Color.White, CircleShape) else Modifier.kaiPlayerChoice(false, CircleShape)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = if (focused) Color(0xFF0B0A12) else Color.White, modifier = Modifier.size(size * 0.52f))
        }
    }
}

private fun Color.dim(enabled: Boolean) = if (enabled) this else copy(alpha = alpha * 0.45f)
