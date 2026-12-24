package com.nuvio.tv.ui.kai

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.ui.theme.NuvioTheme

/** Paint of the windows that open over a screen: nearly solid, in the colours of the artwork. */
@Composable
fun kaiDialogPaint(): KaiGlassPaint {
    val light = NuvioTheme.colors.isLight
    val style = KaiAppearance.cards
    if (style != KaiCardStyle.GLASS) {
        // Text over text would not read: the windows of the gradient hide everything behind them.
        return KaiGlass.panel(light).let { paint -> paint.copy(across = paint.across?.map { it.copy(alpha = 1f) }) }
    }
    val tint = if (KaiAppearance.backdrop == KaiBackdropStyle.PLAIN) null else KaiArtwork.current?.tint
    return remember(light, tint) {
        if (light) {
            val base = tint?.lightVeil ?: Color(0xFFF6F5FA)
            KaiGlassPaint(
                top = lerp(base, Color.White, 0.75f).copy(alpha = 0.985f),
                bottom = base.copy(alpha = 0.985f),
                rimTop = Color.White,
                rimBottom = Color.White.copy(alpha = 0.7f)
            )
        } else {
            val base = tint?.darkVeil ?: Color(0xFF12101A)
            KaiGlassPaint(
                top = lerp(base, Color.White, 0.11f).copy(alpha = 0.975f),
                bottom = lerp(base, Color.White, 0.035f).copy(alpha = 0.985f),
                rimTop = Color.White.copy(alpha = 0.27f),
                rimBottom = Color.White.copy(alpha = 0.08f)
            )
        }
    }
}

@Composable
fun Modifier.kaiDialog(shape: Shape = RoundedCornerShape(26.dp)): Modifier = kaiGlass(kaiDialogPaint(), shape)

/** A switch without focus of its own: the row it belongs to is what gets pressed. */
@Composable
fun KaiSwitch(checked: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val place = animateFloatAsState(if (checked) 1f else 0f, tween(180, easing = KaiEaseOut), label = "switch")
    val on = NuvioTheme.focusRing.brush()
    val off = kaiInk().copy(alpha = 0.22f)
    val knob = if (NuvioTheme.colors.isLight) Color.White else Color.White
    Box(
        modifier
            .size(width = 40.dp, height = 23.dp)
            .drawBehind {
                val round = CornerRadius(size.height / 2f)
                val value = place.value
                val dim = if (enabled) 1f else 0.4f
                if (value < 1f) drawRoundRect(off, cornerRadius = round, alpha = dim)
                if (value > 0f) drawRoundRect(on, cornerRadius = round, alpha = value * dim)
                val gap = 2.6.dp.toPx()
                val radius = size.height / 2f - gap
                val travel = size.width - size.height
                drawCircle(knob, radius, Offset(size.height / 2f + travel * value, size.height / 2f), alpha = dim)
            }
    )
}

/**
 * One option: its name, and under it what it does in one or two sentences. What it is set to goes
 * at the right, as a switch or as a word.
 */
@Composable
fun KaiOption(
    name: String,
    explanation: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    value: String? = null,
    checked: Boolean? = null,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onFocus: (Boolean) -> Unit = {},
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.(focused: Boolean) -> Unit)? = null,
    valueColor: Color = Color.Unspecified,
    nameFont: FontFamily? = null,
    nameIcon: ImageVector? = null,
    nameIconTint: Color = Color.Unspecified,
    explanationLines: Int = 3,
    minHeight: Dp = 60.dp,
    /** Already chosen: with the light on although the focus is somewhere else. */
    lit: Boolean = false,
    /** Off for now, but it can still get the focus to be read. */
    dimmed: Boolean = false,
    /** What goes under the text, across the whole row: a bar, some choices. */
    below: (@Composable ColumnScope.(focused: Boolean) -> Unit)? = null
) {
    val shape = RoundedCornerShape(18.dp)
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    KaiPressable(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        enabled = enabled,
        onLongClick = onLongClick,
        focusedScale = 1.018f,
        onFocus = onFocus
    ) { focused ->
        val ink = kaiInk().copy(alpha = if (enabled && !dimmed) 1f else 0.45f)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .kaiGlass(if (focused || lit) glass.lit() else glass, shape)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterVertically)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
            leading?.invoke()
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            .let { if (nameFont != null) it.copy(fontFamily = nameFont) else it },
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (nameIcon != null) {
                        Icon(
                            imageVector = nameIcon,
                            contentDescription = null,
                            tint = if (nameIconTint.isSpecified) nameIconTint else ink,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (!explanation.isNullOrBlank()) {
                    Text(
                        text = explanation,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                        color = ink.copy(alpha = ink.alpha * 0.76f),
                        maxLines = explanationLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            if (!value.isNullOrBlank()) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = if (valueColor.isSpecified) valueColor else ink.copy(alpha = ink.alpha * 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 6.dp).widthIn(max = 230.dp)
                )
            }
            if (checked != null) KaiSwitch(checked, enabled = enabled)
            trailing?.invoke(this, focused)
        }
        below?.invoke(this, focused)
        }
    }
}

/** The same glass with more light, for what has the focus. */
fun KaiGlassPaint.lit(): KaiGlassPaint = when {
    across != null -> copy(across = across.map { lerp(it, Color.White, 0.08f).copy(alpha = 1f) })
    // A solid card: a white one gets a little darker, any other a little lighter.
    top.alpha == 1f -> lerp(top, if (top.luminance() > 0.5f) Color.Black else Color.White, 0.09f).let { copy(top = it, bottom = it) }
    else -> copy(
        top = top.copy(alpha = (top.alpha * 1.45f).coerceAtMost(0.92f)),
        bottom = bottom.copy(alpha = (bottom.alpha * 1.7f).coerceAtMost(0.86f))
    )
}

/**
 * A line to write on. Moving over it does not open the keyboard; pressing it does.
 */
@Composable
fun KaiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    secret: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onDone: () -> Unit = {},
    focusRequester: FocusRequester? = null,
    height: Dp = 46.dp
) {
    val field = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var writing by remember { mutableStateOf(false) }
    val ink = kaiInk()
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    KaiPressable(
        onClick = {
            writing = true
            runCatching { field.requestFocus() }
            keyboard?.show()
        },
        shape = PillShape,
        focusedScale = 1.012f,
        modifier = modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
    ) { focused ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = height)
                .kaiGlass(if (focused || writing) glass.lit() else glass, PillShape)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(18.dp))
            val style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, color = ink)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = style,
                cursorBrush = SolidColor(ink),
                visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (secret) KeyboardType.Password else keyboardType,
                    imeAction = imeAction,
                    autoCorrectEnabled = false
                ),
                keyboardActions = KeyboardActions {
                    keyboard?.hide()
                    onDone()
                },
                modifier = Modifier
                    .weight(1f)
                    // One line only: up and down always leave it, whatever remote sends them.
                    .onPreviewKeyEvent { event ->
                        val way = when (event.key) {
                            Key.DirectionUp -> FocusDirection.Up
                            Key.DirectionDown -> FocusDirection.Down
                            else -> null
                        }
                        way != null && (event.type != KeyEventType.KeyDown || focusManager.moveFocus(way))
                    }
                    .focusRequester(field)
                    .focusProperties { canFocus = writing }
                    .onFocusChanged {
                        if (!it.isFocused && writing) {
                            writing = false
                            keyboard?.hide()
                        }
                    },
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                text = hint,
                                style = style,
                                color = ink.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        inner()
                    }
                }
            )
        }
    }
}

/** A bar that fills with the colours of the theme. */
@Composable
fun KaiBar(part: Float, modifier: Modifier = Modifier, height: Dp = 5.dp) {
    val fill = NuvioTheme.focusRing.brush()
    val rest = kaiInk().copy(alpha = 0.18f)
    val shape = RoundedCornerShape(50)
    Box(modifier.fillMaxWidth().heightIn(min = height).background(rest, shape)) {
        Box(Modifier.fillMaxWidth(part.coerceIn(0f, 1f)).heightIn(min = height).background(fill, shape))
    }
}

/** Title of a block inside a screen, with a short line under it when it needs one. */
@Composable
fun KaiHeading(text: String, modifier: Modifier = Modifier, note: String? = null) {
    val ink = kaiInk()
    Column(modifier) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!note.isNullOrBlank()) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = ink.copy(alpha = 0.72f),
                modifier = Modifier.padding(top = 2.dp).width(560.dp)
            )
        }
    }
}
