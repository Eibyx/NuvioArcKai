package com.nuvio.tv.ui.kai

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.ui.theme.NuvioTheme

/**
 * Glass of the new look. A real blur of what is behind costs more than the whole screen on a TV
 * with 1 GB, so the glass is painted: a veil that fades downwards, a lit upper edge and a rim.
 */
@Immutable
data class KaiGlassPaint(
    val top: Color,
    val bottom: Color,
    val rimTop: Color,
    val rimBottom: Color
)

object KaiGlass {
    private val dark = KaiGlassPaint(
        top = Color.White.copy(alpha = 0.17f),
        bottom = Color.White.copy(alpha = 0.07f),
        rimTop = Color.White.copy(alpha = 0.34f),
        rimBottom = Color.White.copy(alpha = 0.10f)
    )
    private val light = KaiGlassPaint(
        top = Color.White.copy(alpha = 0.58f),
        bottom = Color.White.copy(alpha = 0.32f),
        rimTop = Color.White.copy(alpha = 0.95f),
        rimBottom = Color.White.copy(alpha = 0.45f)
    )
    private val darkPanel = KaiGlassPaint(
        top = Color(0xFF1B1826).copy(alpha = 0.78f),
        bottom = Color(0xFF0F0D17).copy(alpha = 0.86f),
        rimTop = Color.White.copy(alpha = 0.30f),
        rimBottom = Color.White.copy(alpha = 0.08f)
    )
    private val lightPanel = KaiGlassPaint(
        top = Color.White.copy(alpha = 0.86f),
        bottom = Color.White.copy(alpha = 0.76f),
        rimTop = Color.White,
        rimBottom = Color.White.copy(alpha = 0.6f)
    )

    /** Rows, buttons and chips over the artwork. */
    fun of(isLight: Boolean) = if (isLight) light else dark

    /** Panels with a lot of text, which need to hide more of what is behind. */
    fun panel(isLight: Boolean) = if (isLight) lightPanel else darkPanel

    fun quiet(isLight: Boolean) = of(isLight).let {
        it.copy(
            top = it.top.copy(alpha = it.top.alpha * 0.6f),
            bottom = it.bottom.copy(alpha = it.bottom.alpha * 0.6f),
            rimTop = it.rimTop.copy(alpha = it.rimTop.alpha * 0.5f),
            rimBottom = it.rimBottom.copy(alpha = it.rimBottom.alpha * 0.5f)
        )
    }
}

fun Modifier.kaiGlass(paint: KaiGlassPaint, shape: Shape, rim: Dp = 1.dp): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val fill = Brush.verticalGradient(listOf(paint.top, paint.bottom))
    val edge = Brush.verticalGradient(listOf(paint.rimTop, paint.rimBottom))
    val stroke = rim.toPx()
    val inner = shape.createOutline(
        Size((size.width - stroke).coerceAtLeast(0f), (size.height - stroke).coerceAtLeast(0f)),
        layoutDirection,
        this
    )
    onDrawBehind {
        drawOutline(outline, fill)
        translate(stroke / 2f, stroke / 2f) {
            drawOutline(inner, edge, style = Stroke(stroke))
        }
    }
}

@Composable
fun Modifier.kaiGlass(shape: Shape): Modifier = kaiGlass(KaiGlass.of(NuvioTheme.colors.isLight), shape)

@Composable
fun Modifier.kaiGlassPanel(shape: Shape): Modifier =
    kaiGlass(KaiGlass.panel(NuvioTheme.colors.isLight), shape)

/** Solid colour of what is chosen or in focus, and what is written on it. */
@Composable
@ReadOnlyComposable
fun kaiSolid(): Color = if (NuvioTheme.colors.isLight) {
    KaiArtwork.current?.tint?.lightInk ?: NuvioTheme.colors.TextPrimary
} else {
    Color.White
}

@Composable
@ReadOnlyComposable
fun kaiOnSolid(): Color = if (NuvioTheme.colors.isLight) Color.White else Color(0xFF0B0A12)

private fun Shape.grownBy(gap: Dp): Shape = when (this) {
    is RoundedCornerShape -> if (this == PillShape) this else GrownShape(this, gap)
    else -> this
}

private class GrownShape(private val base: CornerBasedShape, private val gap: Dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): Outline {
        val extra = with(density) { gap.toPx() }
        fun grow(corner: CornerSize) = CornerSize(corner.toPx(size, density) + extra)
        return base.copy(
            topStart = grow(base.topStart),
            topEnd = grow(base.topEnd),
            bottomEnd = grow(base.bottomEnd),
            bottomStart = grow(base.bottomStart)
        ).createOutline(size, layoutDirection, density)
    }
}

val PillShape = RoundedCornerShape(percent = 50)

/** Ring in the colours of the theme, outside of what it surrounds. Drawn only while in focus. */
fun Modifier.kaiRing(brush: Brush, shape: Shape, visible: () -> Float, gap: Dp = 3.dp, width: Dp = 2.2.dp): Modifier =
    drawWithCache {
        val inset = (gap + width / 2).toPx()
        val ring = shape.grownBy(gap + width / 2).createOutline(
            Size(size.width + inset * 2, size.height + inset * 2),
            layoutDirection,
            this
        )
        val stroke = Stroke(width.toPx())
        onDrawWithContent {
            drawContent()
            val alpha = visible()
            if (alpha > 0f) translate(-inset, -inset) { drawOutline(ring, brush, alpha = alpha, style = stroke) }
        }
    }

/**
 * Anything that can be pressed with the remote: it swells a little and gets the ring when it has
 * the focus. All of it happens while drawing, so moving the focus does not lay the screen out again.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KaiPressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    focusedScale: Float = 1.035f,
    ring: Boolean = true,
    onFocus: (Boolean) -> Unit = {},
    contentAlignment: Alignment = Alignment.CenterStart,
    content: @Composable BoxScope.(focused: Boolean) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val latestOnFocus by rememberUpdatedState(onFocus)
    val latestOnLongClick by rememberUpdatedState(onLongClick)
    val lift = animateFloatAsState(
        targetValue = if (focused && !pressed) 1f else 0f,
        animationSpec = tween(if (focused) 240 else 160, easing = KaiEaseOut),
        label = "lift"
    )
    val ringAlpha = animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = tween(140),
        label = "ring"
    )
    val brush = NuvioTheme.focusRing.brush()
    Box(
        modifier = modifier
            .onFocusChanged {
                if (focused != it.isFocused) {
                    focused = it.isFocused
                    latestOnFocus(it.isFocused)
                }
            }
            .then(
                if (onLongClick != null) {
                    // The menu key of the remote does what holding the centre key does.
                    Modifier.onPreviewKeyEvent { event ->
                        if (event.key != Key.Menu) return@onPreviewKeyEvent false
                        if (event.type == KeyEventType.KeyUp) latestOnLongClick?.invoke()
                        true
                    }
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onLongClick = onLongClick,
                onClick = onClick
            )
            .graphicsLayer {
                val scale = 1f + (focusedScale - 1f) * lift.value
                scaleX = scale
                scaleY = scale
            }
            .then(if (ring) Modifier.kaiRing(brush, shape, { ringAlpha.value }) else Modifier),
        contentAlignment = contentAlignment
    ) {
        content(focused)
    }
}

/** A pill of glass. Solid when [selected], or while it has the focus. */
@Composable
fun KaiPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    solidOnFocus: Boolean = true,
    height: Dp = 30.dp,
    fontSize: androidx.compose.ui.unit.TextUnit = 12.5.sp,
    onLongClick: (() -> Unit)? = null,
    onFocus: (Boolean) -> Unit = {}
) {
    KaiPressable(
        onClick = onClick,
        modifier = modifier,
        shape = PillShape,
        enabled = enabled,
        onLongClick = onLongClick,
        focusedScale = 1.05f,
        onFocus = onFocus,
        contentAlignment = Alignment.Center
    ) { focused ->
        val solid = selected || (focused && solidOnFocus)
        KaiPillBody(solid = solid, height = height, dim = !enabled) {
            val colour = if (solid) kaiOnSolid() else kaiInk()
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = colour, modifier = Modifier.size(height * 0.5f))
            }
            if (text.isNotEmpty()) {
                Text(
                    text = text,
                    color = colour,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = fontSize,
                        fontWeight = if (solid) FontWeight.SemiBold else FontWeight.Medium
                    )
                )
            }
        }
    }
}

@Composable
private fun KaiPillBody(
    solid: Boolean,
    height: Dp,
    dim: Boolean,
    content: @Composable RowScope.() -> Unit
) {
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    val fill = kaiSolid()
    Row(
        modifier = Modifier
            .height(height)
            .defaultMinSize(minWidth = height)
            .graphicsLayer { alpha = if (dim) 0.45f else 1f }
            .then(
                if (solid) Modifier.kaiGlass(KaiGlassPaint(fill, fill, fill, fill), PillShape)
                else Modifier.kaiGlass(glass, PillShape)
            )
            .padding(PaddingValues(horizontal = height * 0.42f)),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/** A round button with only an icon; its name shows under it while it has the focus. */
@Composable
fun KaiRound(
    icon: ImageVector,
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    selected: Boolean = false,
    enabled: Boolean = true,
    showName: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onFocus: (Boolean) -> Unit = {}
) {
    KaiPressable(
        onClick = onClick,
        modifier = modifier,
        shape = PillShape,
        enabled = enabled,
        onLongClick = onLongClick,
        focusedScale = 1.08f,
        onFocus = onFocus,
        contentAlignment = Alignment.Center
    ) { focused ->
        val solid = focused || selected
        val fill = kaiSolid()
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
                .then(
                    if (solid) Modifier.kaiGlass(KaiGlassPaint(fill, fill, fill, fill), PillShape)
                    else Modifier.kaiGlass(PillShape)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = name,
                tint = if (solid) kaiOnSolid() else kaiInk(),
                modifier = Modifier.size(size * 0.46f)
            )
        }
        if (focused && showName) KaiCaption(name, size)
    }
}

/** Drawn under a button without taking any room in the layout. */
@Composable
private fun BoxScope.KaiCaption(name: String, buttonSize: Dp) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .graphicsLayer { translationY = (buttonSize * 0.5f + 12.dp).toPx() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name,
            color = kaiInk(),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.wrapContentWidth(unbounded = true)
        )
    }
}

/** 0..1..0, for what is still loading. */
@Composable
internal fun androidx.compose.animation.core.InfiniteTransition.animateFloatValue(): androidx.compose.runtime.State<Float> =
    animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(900),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "breathing"
    )

/** Each one a little later than the one before, and dimmer the further it is. */
internal fun Modifier.kaiBreathing(value: androidx.compose.runtime.State<Float>, index: Int): Modifier = graphicsLayer {
    val wave = value.value
    alpha = (0.95f - 0.35f * wave) * (1f - index * 0.14f).coerceAtLeast(0.2f)
}
