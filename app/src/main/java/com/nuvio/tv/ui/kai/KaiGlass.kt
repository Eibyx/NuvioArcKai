package com.nuvio.tv.ui.kai

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.theme.ThemeColorPalette
import kotlin.math.abs

/**
 * Glass of the new look. A real blur of what is behind costs more than the whole screen on a TV
 * with 1 GB, so the glass is painted: a veil that fades downwards, a lit upper edge and a rim.
 */
@Immutable
data class KaiGlassPaint(
    val top: Color,
    val bottom: Color,
    val rimTop: Color,
    val rimBottom: Color,
    /** From left to right, in the place of [top] and [bottom]. */
    val across: List<Color>? = null
)

/** What the cards, buttons and panels are made of: glass, or one of the other two of [KaiCardStyle]. */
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
    @Composable
    @ReadOnlyComposable
    fun of(isLight: Boolean): KaiGlassPaint = sample(KaiAppearance.cards, isLight)

    /** The same in a style that is not the one in use, to choose it from its picture. */
    @Composable
    @ReadOnlyComposable
    fun sample(style: KaiCardStyle, isLight: Boolean): KaiGlassPaint = when (style) {
        KaiCardStyle.GLASS -> if (isLight) light else dark
        KaiCardStyle.NORMAL -> flatPaint(ownCard(isLight, NuvioTheme.palette.backgroundCard), isLight)
        KaiCardStyle.GRADIENT -> gradientPaint(NuvioTheme.palette, isLight, strong = true)
    }

    /** Panels with a lot of text, which need to hide more of what is behind. */
    @Composable
    @ReadOnlyComposable
    fun panel(isLight: Boolean): KaiGlassPaint = when (KaiAppearance.cards) {
        KaiCardStyle.GLASS -> if (isLight) lightPanel else darkPanel
        KaiCardStyle.NORMAL -> flatPaint(ownCard(isLight, NuvioTheme.palette.backgroundElevated), isLight)
        KaiCardStyle.GRADIENT -> gradientPaint(NuvioTheme.palette, isLight, strong = false)
    }

    /** What groups other things without calling the eye. */
    @Composable
    @ReadOnlyComposable
    fun quiet(isLight: Boolean): KaiGlassPaint {
        if (KaiAppearance.cards != KaiCardStyle.GLASS) return panel(isLight)
        return of(isLight).let {
            it.copy(
                top = it.top.copy(alpha = it.top.alpha * 0.6f),
                bottom = it.bottom.copy(alpha = it.bottom.alpha * 0.6f),
                rimTop = it.rimTop.copy(alpha = it.rimTop.alpha * 0.5f),
                rimBottom = it.rimBottom.copy(alpha = it.rimBottom.alpha * 0.5f)
            )
        }
    }

    /** Some pieces are dark on the light theme too, and there the card of the theme would be white. */
    @Composable
    @ReadOnlyComposable
    private fun ownCard(isLight: Boolean, card: Color): Color = when {
        isLight == NuvioTheme.colors.isLight && card.alpha == 1f -> card
        isLight -> Color.White
        else -> Color(0xFF201F29)
    }
}

internal fun flatPaint(card: Color, isLight: Boolean): KaiGlassPaint {
    val fill = if (isLight) card else lerp(card, Color.White, 0.04f)
    val rim = if (isLight) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.09f)
    return KaiGlassPaint(top = fill, bottom = fill, rimTop = rim, rimBottom = rim)
}

/**
 * From the first colour of the theme at the left to a hint of the last one at the right. Text goes
 * on top, so a bright accent is mixed with more of the page until the letters read well on it.
 */
internal fun gradientPaint(palette: ThemeColorPalette, isLight: Boolean, strong: Boolean): KaiGlassPaint {
    val accents = palette.accentGradient.takeIf { it.size > 1 }
        ?: listOf(palette.secondary, palette.secondaryVariant, palette.secondaryVariant)
    val page = if (isLight) Color.White else Color(0xFF14121C)
    val (from, to) = when {
        isLight -> if (strong) 0.44f to 0.14f else 0.26f to 0.08f
        else -> if (strong) 0.62f to 0.22f else 0.34f to 0.14f
    }
    val across = accents.mapIndexed { index, accent ->
        var amount = from + (to - from) * index / (accents.size - 1)
        fun mixed() = lerp(page, accent, amount)
        while (amount > 0.05f && (if (isLight) mixed().luminance() < 0.45f else mixed().luminance() > 0.13f)) amount -= 0.04f
        mixed().copy(alpha = if (strong) 0.90f else 0.96f)
    }
    val rim = if (isLight) accents.first() else lerp(accents.first(), Color.White, 0.35f)
    return KaiGlassPaint(
        top = across.first(),
        bottom = across.last(),
        rimTop = rim.copy(alpha = 0.46f),
        rimBottom = rim.copy(alpha = 0.16f),
        across = across
    )
}

fun Modifier.kaiGlass(paint: KaiGlassPaint, shape: Shape, rim: Dp = 1.dp): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val fill = paint.across?.let { Brush.linearGradient(it) } ?: Brush.verticalGradient(listOf(paint.top, paint.bottom))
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

val PillShape = RoundedCornerShape(percent = 50)

/** Line of the focus in the colours of the theme. It goes on the very edge, in the place of the rim of the glass. */
fun Modifier.kaiRing(brush: Brush, shape: Shape, visible: () -> Float, width: Dp = KaiRingWidth): Modifier =
    drawWithCache {
        val ring = shape.createOutline(size, layoutDirection, this)
        val stroke = Stroke(width.toPx())
        onDrawWithContent {
            drawContent()
            val alpha = visible()
            if (alpha > 0f) drawOutline(ring, brush, alpha = alpha, style = stroke)
        }
    }

/** Lights the whole piece up while it is pressed, in the drawing alone. */
internal fun Modifier.kaiLight(shape: Shape, amount: () -> Float): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    onDrawWithContent {
        drawContent()
        val alpha = amount()
        if (alpha > 0f) drawOutline(outline, Color.White, alpha = alpha)
    }
}

/**
 * The light of a press: it comes on at once and goes out by itself. Holding OK opens a menu over the
 * piece, and the key is let go there: waiting for the release would leave it lit.
 */
@Composable
internal fun rememberPressLight(presses: Int): State<Float> {
    val light = remember { Animatable(0f) }
    LaunchedEffect(presses) {
        if (presses == 0) return@LaunchedEffect
        light.animateTo(PRESS_LIGHT, tween(80, easing = KaiEaseOut))
        light.animateTo(0f, tween(520, easing = KaiEaseOut))
    }
    return light.asState()
}

private const val PRESS_LIGHT = 0.2f

internal val KaiRingWidth = 2.4.dp

/**
 * What is chosen but not in focus. With a white line on a white button nobody could tell which of
 * two is in focus, so in those themes the one without the focus steps back.
 */
@Composable
@ReadOnlyComposable
private fun kaiSolidFor(focused: Boolean): Color {
    val fill = kaiSolid()
    val ring = NuvioTheme.focusRing.solidColor
    val sameAsRing = abs(fill.luminance() - ring.luminance()) < 0.18f
    return if (!focused && sameAsRing) fill.copy(alpha = 0.72f) else fill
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
        targetValue = if (focused) 1f else 0f,
        animationSpec = tween(if (focused) 240 else 160, easing = KaiEaseOut),
        label = "lift"
    )
    // It lights up when it is pressed and keeps its size: shrinking looked like a fault.
    val presses = remember { mutableIntStateOf(0) }
    LaunchedEffect(pressed) { if (pressed) presses.intValue++ }
    val light = rememberPressLight(presses.intValue)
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
            // A button that switches off while it has the focus ("Otro código" while the code comes) keeps
            // it until the person moves: Android sent the focus wherever it could, often out of sight.
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled || focused,
                role = Role.Button,
                onLongClick = onLongClick?.let { action -> { if (enabled) action() } },
                onClick = { if (enabled) onClick() }
            )
            .then(if (enabled) Modifier else Modifier.semantics { disabled() })
            .graphicsLayer {
                val scale = 1f + (focusedScale - 1f) * lift.value
                scaleX = scale
                scaleY = scale
            }
            .kaiLight(shape) { light.value }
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
    /** Looks switched off but takes the focus, for a button that explains why it cannot do its work. */
    dimmed: Boolean = false,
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
        KaiPillBody(solid = solid, focused = focused, height = height, dim = !enabled || dimmed) {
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
    focused: Boolean,
    height: Dp,
    dim: Boolean,
    content: @Composable RowScope.() -> Unit
) {
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    val fill = kaiSolidFor(focused)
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
        val fill = kaiSolidFor(focused)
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
        if (showName) KaiBubble(name, size, focused)
    }
}

/**
 * Balloon with the name of a round button, in the colours of the theme. It pops out of the button
 * with a small bounce, above it or below it where there is room, and never leaves the screen.
 */
@Composable
private fun BoxScope.KaiBubble(name: String, buttonSize: Dp, focused: Boolean) {
    val shown = animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = if (focused) spring(dampingRatio = 0.52f, stiffness = 420f) else tween(110),
        label = "bubble"
    )
    val visible by remember(focused) { derivedStateOf { focused || shown.value > 0.01f } }
    if (!visible) return
    val colors = NuvioTheme.colors
    val gradient = NuvioTheme.palette.accentGradient
    val ink = NuvioTheme.palette.onSecondary
    val screen = LocalWindowInfo.current.containerSize
    var centre by remember { mutableStateOf(Offset(-1f, -1f)) }
    val fits = { width: Float, margin: Float ->
        if (centre.x < 0f || width + margin * 2 >= screen.width) 0f
        else centre.x.coerceIn(width / 2 + margin, screen.width - width / 2 - margin) - centre.x
    }
    Box(
        modifier = Modifier
            .matchParentSize()
            .onGloballyPositioned { centre = it.boundsInWindow(clipBounds = false).center },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .wrapContentSize(unbounded = true)
                .graphicsLayer {
                    val away = (buttonSize * 0.5f + 9.dp).toPx() + size.height / 2
                    val above = centre.y - away - size.height / 2 > 0f
                    val shift = fits(size.width, 10.dp.toPx())
                    val grown = shown.value
                    // It comes out of the button: it grows from its tail and moves away from it.
                    transformOrigin = TransformOrigin(0.5f - shift / size.width.coerceAtLeast(1f), if (above) 1f else 0f)
                    scaleX = grown.coerceAtLeast(0f)
                    scaleY = grown.coerceAtLeast(0f)
                    alpha = (grown * 1.8f).coerceIn(0f, 1f)
                    translationX = shift
                    translationY = away * if (above) -1f else 1f
                }
                .drawWithCache {
                    val brush = if (gradient.size > 1) {
                        Brush.linearGradient(gradient, Offset.Zero, Offset(size.width, size.height))
                    } else {
                        SolidColor(gradient.firstOrNull() ?: colors.Primary)
                    }
                    val shine = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.3f), Color.Transparent), endY = size.height * 0.6f)
                    val radius = CornerRadius(size.height / 2)
                    val half = 5.5.dp.toPx()
                    val tall = 5.dp.toPx()
                    val tail = Path()
                    onDrawBehind {
                        val above = centre.y - (buttonSize * 0.5f + 9.dp).toPx() - size.height > 0f
                        val x = (size.width / 2 - fits(size.width, 10.dp.toPx()))
                            .coerceIn(size.height / 2, (size.width - size.height / 2).coerceAtLeast(size.height / 2))
                        val edge = if (above) size.height - 1f else 1f
                        val tip = if (above) edge + tall else edge - tall
                        tail.rewind()
                        tail.moveTo(x - half, edge)
                        tail.quadraticTo(x - half * 0.3f, edge, x, tip)
                        tail.quadraticTo(x + half * 0.3f, edge, x + half, edge)
                        tail.close()
                        drawPath(tail, brush)
                        drawRoundRect(brush, cornerRadius = radius)
                        drawRoundRect(shine, cornerRadius = radius)
                    }
                }
                .padding(horizontal = 13.dp, vertical = 5.5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name,
                color = ink,
                maxLines = 1,
                softWrap = false,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            )
        }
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
