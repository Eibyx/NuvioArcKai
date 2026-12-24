package com.nuvio.tv.ui.screens.player

import com.nuvio.tv.core.util.tr
import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Toc
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.data.repository.SkipInterval
import com.nuvio.tv.data.repository.segmentCategory
import com.nuvio.tv.ui.kai.KaiEaseOut
import com.nuvio.tv.ui.kai.KaiFacts
import com.nuvio.tv.ui.kai.KaiGlassPaint
import com.nuvio.tv.ui.kai.KaiLogo
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.localizeEpisodeTitle
import kotlin.math.roundToInt

private val ITEM = 44.dp
private val PLAY = 48.dp
private val ITEM_ICON = 23.dp
private val BAR_WIDTH = 690.dp
private val TIME_WIDTH = 62.dp
private val SKIP_MARK = Color(0xFFFFD166)

/** Colours of everything drawn over the video. They come from the chosen theme. */
@Immutable
internal class KaiPlayerColors(
    /** Almost black with a little of the theme in it: what darkens the picture behind the text. */
    val shade: Color,
    /** The theme, light enough to be read over the picture. */
    val glow: Color,
    /** What the bar of buttons, the panels and the skip button are made of. It is solid. */
    val surface: Color,
    val gradient: List<Color>,
    val onGradient: Color
) {
    val fill: Brush = if (gradient.size == 1) SolidColor(gradient.first()) else Brush.linearGradient(gradient)

    /** The play button while it does not have the focus. In a white theme, white is the focus. */
    val play: Color = if (gradient.minOf { it.luminance() } > 0.7f) Color(0xFF3B3B44) else Color.White
    val onPlay: Color = if (play == Color.White) Color(0xFF101014) else Color.White

    /** In the player nothing is of glass, whatever the cards of the app are made of. */
    val panel = KaiGlassPaint(
        top = surface,
        bottom = surface,
        rimTop = Color.White.copy(alpha = 0.07f),
        rimBottom = Color.White.copy(alpha = 0.07f)
    )
}

@Composable
internal fun rememberKaiPlayerColors(): KaiPlayerColors {
    val palette = NuvioTheme.palette
    return remember(palette) {
        val accent = palette.secondary
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(accent.toArgb(), hsl)
        val grey = hsl[1] < 0.12f
        KaiPlayerColors(
            shade = Color(
                ColorUtils.HSLToColor(floatArrayOf(hsl[0], if (grey) 0.04f else hsl[1].coerceIn(0.4f, 0.62f), 0.07f))
            ),
            glow = Color(
                ColorUtils.HSLToColor(
                    floatArrayOf(hsl[0], if (grey) hsl[1] else hsl[1].coerceAtLeast(0.7f), hsl[2].coerceAtLeast(0.72f))
                )
            ),
            surface = Color(ColorUtils.HSLToColor(floatArrayOf(hsl[0], if (grey) 0.03f else 0.13f, 0.105f))),
            gradient = palette.accentGradient,
            onGradient = palette.onSecondary
        )
    }
}

/** Focus, click and the small push of everything that can be pressed over the video. */
@Composable
private fun Modifier.playerButton(
    label: String,
    enabled: Boolean,
    interaction: MutableInteractionSource,
    onFocus: (Boolean) -> Unit,
    onClick: () -> Unit
): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val push = animateFloatAsState(if (pressed) 1f else 0f, tween(110), label = "push")
    return this
        .onFocusChanged { onFocus(it.isFocused) }
        .combinedClickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick
        )
        .semantics { contentDescription = label }
        .graphicsLayer {
            val scale = 1f - 0.06f * push.value
            scaleX = scale
            scaleY = scale
            alpha = if (enabled) 1f else 0.4f
        }
}

/**
 * One option of the bar: an icon alone, and while it has the focus a pill of the theme that opens
 * to say its name. The width only changes when it is measured, so opening it composes nothing.
 */
@Composable
private fun KaiBarItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    colors: KaiPlayerColors,
    modifier: Modifier = Modifier,
    lit: Boolean = false,
    onFocused: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val latestOnFocused by rememberUpdatedState(onFocused)
    val on = focused || lit
    val open = animateFloatAsState(if (on) 1f else 0f, tween(if (on) 210 else 150, easing = KaiEaseOut), label = "item")
    Layout(
        content = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (on) colors.onGradient else Color.White,
                modifier = Modifier.size(ITEM_ICON)
            )
            Text(
                text = label,
                color = colors.onGradient,
                maxLines = 1,
                softWrap = false,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.graphicsLayer { alpha = ((open.value - 0.35f) / 0.65f).coerceIn(0f, 1f) }
            )
        },
        modifier = modifier
            .playerButton(label, enabled = true, remember { MutableInteractionSource() }, { has ->
                if (focused != has) {
                    focused = has
                    if (has) latestOnFocused()
                }
            }, onClick)
            .drawBehind {
                if (open.value > 0f) drawRoundRect(colors.fill, cornerRadius = CornerRadius(size.height / 2f), alpha = open.value)
            }
            .clipToBounds()
    ) { (iconPart, textPart), _ ->
        val symbol = iconPart.measure(Constraints())
        val name = textPart.measure(Constraints())
        val closed = ITEM.roundToPx()
        val side = 14.dp.roundToPx()
        val gap = 7.dp.roundToPx()
        val opened = side + symbol.width + gap + name.width + 18.dp.roundToPx()
        val part = open.value
        layout((closed + (opened - closed) * part).roundToInt(), closed) {
            val rest = (closed - symbol.width) / 2f
            symbol.place((rest + (side - rest) * part).roundToInt(), (closed - symbol.height) / 2)
            if (part > 0f) name.place(side + symbol.width + gap, (closed - name.height) / 2)
        }
    }
}

@Composable
private fun KaiPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    colors: KaiPlayerColors,
    modifier: Modifier,
    onFocused: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val latestOnFocused by rememberUpdatedState(onFocused)
    val lift = animateFloatAsState(if (focused) 1f else 0f, tween(180, easing = KaiEaseOut), label = "play")
    Box(
        modifier = modifier
            .playerButton(
                label = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                enabled = true,
                interaction = remember { MutableInteractionSource() },
                onFocus = { has ->
                    if (focused != has) {
                        focused = has
                        if (has) latestOnFocused()
                    }
                },
                onClick = onClick
            )
            .size(PLAY)
            .drawBehind {
                val k = lift.value
                val radius = size.minDimension / 2f
                if (k < 1f) drawCircle(colors.play, radius)
                if (k > 0f) drawCircle(colors.fill, radius * (0.86f + 0.24f * k), alpha = k)
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = if (focused) colors.onGradient else colors.onPlay,
            modifier = Modifier.size(31.dp)
        )
    }
}

/** What the user can do from the controls. Null when it does not apply to this video. */
internal class KaiPlayerActions(
    val playPause: () -> Unit,
    val next: (() -> Unit)?,
    val episodes: (() -> Unit)?,
    val subtitles: () -> Unit,
    val audio: (() -> Unit)?,
    val info: () -> Unit,
    val toggleMore: () -> Unit,
    /** The rest, inside the three dots. */
    val more: List<KaiMoreAction>,
    val userIsHere: () -> Unit,
    val hide: () -> Unit
)

@Immutable
internal class KaiMoreAction(
    val icon: ImageVector,
    val name: String,
    /** One line that says what it is for, shown while it has the focus. */
    val explanation: String,
    val enabled: Boolean = true,
    /** Something short under the name, like the current speed. */
    val value: String? = null,
    val onClick: () -> Unit
)

internal class KaiPlayerFocus(
    val play: FocusRequester,
    val bar: FocusRequester,
    val info: FocusRequester,
    val more: FocusRequester,
    /** Where Up goes from the bar: the skip button or the next episode, when they are there. */
    val aboveBar: FocusRequester?
)

@Immutable
internal class KaiPauseInfo(
    val title: String,
    val logo: String?,
    val facts: List<String>,
    val episodeTitle: String?,
    val description: String?,
    val cast: String?
)

@Composable
internal fun KaiPlayerControls(
    isPlaying: Boolean,
    nowTitle: String?,
    moreOpen: Boolean,
    pause: KaiPauseInfo?,
    chapters: List<PlayerChapter>,
    skipIntervals: List<SkipInterval>,
    jump: SeekJump?,
    showChapterTitle: Boolean,
    timeline: State<PlaybackTimelineState>,
    actions: KaiPlayerActions,
    focus: KaiPlayerFocus,
    onSeekPreview: (Long) -> Unit,
    onSeekCommit: () -> Unit,
    modifier: Modifier = Modifier,
    controlsModifier: Modifier = Modifier,
    barModifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    badges: (@Composable () -> Unit)? = null
) {
    val colors = rememberKaiPlayerColors()
    val isLive by remember(timeline) { androidx.compose.runtime.derivedStateOf { timeline.value.isLive } }
    val dim = animateFloatAsState(if (pause != null || moreOpen) 1f else 0f, tween(320), label = "dim")

    Box(modifier.fillMaxSize().drawBehind {
        // The picture gets darker towards the controls, and all over while it is paused.
        drawRect(
            Brush.verticalGradient(
                0f to colors.shade.copy(alpha = 0.55f),
                0.16f to Color.Transparent,
                0.52f to Color.Transparent,
                0.78f to colors.shade.copy(alpha = 0.72f),
                1f to colors.shade.copy(alpha = 0.95f)
            )
        )
        val darker = dim.value
        if (darker > 0f) drawRect(colors.shade, alpha = 0.58f * darker)
    }) {
        AnimatedVisibility(
            visible = pause != null && !moreOpen,
            enter = fadeIn(tween(320)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            var last by remember { mutableStateOf(pause) }
            if (pause != null) last = pause
            last?.let { KaiPauseText(it, Modifier.padding(top = 46.dp)) }
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            AnimatedVisibility(
                visible = moreOpen,
                enter = fadeIn(tween(200)) + slideInVertically(tween(240, easing = KaiEaseOut)) { it / 6 },
                exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { it / 6 },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 146.dp)
            ) {
                KaiMoreTray(actions, colors, focus.more)
            }

            Column(
                modifier = controlsModifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (jump != null && !moreOpen) {
                    KaiJumpText(jump)
                } else AnimatedVisibility(
                    visible = nowTitle != null && !moreOpen && pause == null,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(120))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        badges?.invoke()
                        KaiNowLine(nowTitle.orEmpty(), chapters, showChapterTitle, timeline, titleModifier)
                    }
                }
                Spacer(Modifier.height(9.dp))
                if (isLive) {
                    Text(
                        text = stringResource(R.string.player_live_watched, formatTime(timeline.value.watchedDurationMs)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                } else {
                    KaiSeekBar(
                        timeline = timeline,
                        chapters = chapters,
                        skipIntervals = skipIntervals,
                        colors = colors,
                        modifier = barModifier,
                        focusRequester = focus.bar,
                        upFocusRequester = focus.aboveBar,
                        downFocusRequester = focus.play,
                        onUpKey = actions.hide,
                        onFocused = actions.userIsHere,
                        onClick = actions.playPause,
                        onSeekPreview = onSeekPreview,
                        onSeekCommit = onSeekCommit
                    )
                }
                Spacer(Modifier.height(12.dp))
                MainBar(isPlaying, isLive, moreOpen, actions, focus, colors)
            }
        }
    }
}

/** The options, all in one solid bar. Down hides everything and Up goes to the bar of the time. */
@Composable
private fun MainBar(
    isPlaying: Boolean,
    isLive: Boolean,
    moreOpen: Boolean,
    actions: KaiPlayerActions,
    focus: KaiPlayerFocus,
    colors: KaiPlayerColors
) {
    val up = if (isLive) focus.aboveBar else focus.bar
    fun Modifier.keys(): Modifier = this
        .then(if (up != null) Modifier.focusProperties { this.up = up } else Modifier)
        .onPreviewKeyEvent { event ->
            val native = event.nativeKeyEvent
            if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
            when (native.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> {
                    if (up != null) runCatching { up.requestFocus() } else actions.hide()
                    true
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    actions.hide()
                    true
                }
                else -> false
            }
        }

    @Composable
    fun Item(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, lit: Boolean = false) =
        KaiBarItem(icon, label, onClick, colors, modifier.keys(), lit, actions.userIsHere)

    Row(
        modifier = Modifier
            .drawBehind { drawRoundRect(colors.surface, cornerRadius = CornerRadius(size.height / 2f)) }
            .padding(horizontal = 9.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        actions.episodes?.let { Item(Icons.Outlined.VideoLibrary, tr("Episodios", "Episodes"), it) }
        Item(Icons.Rounded.Subtitles, tr("Subtítulos", "Subtitles"), actions.subtitles)
        actions.audio?.let { Item(Icons.AutoMirrored.Rounded.VolumeUp, "Audio", it) }
        KaiPlayButton(
            isPlaying = isPlaying,
            onClick = actions.playPause,
            colors = colors,
            modifier = Modifier.padding(horizontal = 6.dp).focusRequester(focus.play).keys(),
            onFocused = actions.userIsHere
        )
        actions.next?.let { Item(Icons.Rounded.SkipNext, tr("Siguiente", "Next"), it) }
        Item(Icons.Outlined.Info, "Info", actions.info, Modifier.focusRequester(focus.info))
        Item(Icons.Rounded.MoreHoriz, tr("Más", "More"), actions.toggleMore, Modifier.focusRequester(focus.more), lit = moreOpen)
    }
}

/** One option of the three dots: icon and name, on the theme while it has the focus. */
@Composable
private fun KaiTrayItem(
    action: KaiMoreAction,
    colors: KaiPlayerColors,
    modifier: Modifier,
    onFocused: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val latestOnFocused by rememberUpdatedState(onFocused)
    val lift = animateFloatAsState(if (focused) 1f else 0f, tween(if (focused) 180 else 130, easing = KaiEaseOut), label = "tray")
    val ink = if (focused) colors.onGradient else Color.White
    val label = action.value?.let { "${action.name} $it" } ?: action.name
    Column(
        modifier = modifier
            .playerButton(label, action.enabled, remember { MutableInteractionSource() }, { has ->
                if (focused != has) {
                    focused = has
                    if (has) latestOnFocused()
                }
            }, action.onClick)
            .size(width = 84.dp, height = 68.dp)
            .drawBehind {
                if (lift.value > 0f) drawRoundRect(colors.fill, cornerRadius = CornerRadius(18.dp.toPx()), alpha = lift.value)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(action.icon, contentDescription = null, tint = ink, modifier = Modifier.size(25.dp))
        Text(
            text = label,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 11.5.sp,
                fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium
            ),
            modifier = Modifier.padding(top = 5.dp, start = 4.dp, end = 4.dp)
        )
    }
}

/** Everything that is not used every day, with a line that says what each thing is for. */
@Composable
private fun KaiMoreTray(actions: KaiPlayerActions, colors: KaiPlayerColors, moreRequester: FocusRequester) {
    val first = remember { FocusRequester() }
    var current by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        repeat(2) { withFrameNanos { } }
        runCatching { first.requestFocus() }
    }
    Column(
        modifier = Modifier
            .kaiGlass(colors.panel, RoundedCornerShape(28.dp))
            .padding(start = 14.dp, end = 14.dp, top = 15.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = actions.more.getOrNull(current)?.explanation.orEmpty(),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
            color = Color.White.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 420.dp, max = 720.dp)
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            actions.more.forEachIndexed { index, action ->
                KaiTrayItem(
                    action = action,
                    colors = colors,
                    modifier = Modifier
                        .then(if (index == 0) Modifier.focusRequester(first) else Modifier)
                        .onPreviewKeyEvent { event ->
                            val native = event.nativeKeyEvent
                            when (native.keyCode) {
                                KeyEvent.KEYCODE_DPAD_DOWN -> {
                                    if (native.action == KeyEvent.ACTION_DOWN && native.repeatCount == 0) {
                                        runCatching { moreRequester.requestFocus() }
                                        actions.toggleMore()
                                    }
                                    true
                                }
                                KeyEvent.KEYCODE_DPAD_UP -> true
                                KeyEvent.KEYCODE_DPAD_LEFT -> index == 0
                                KeyEvent.KEYCODE_DPAD_RIGHT -> index == actions.more.lastIndex
                                else -> false
                            }
                        },
                    onFocused = {
                        current = index
                        actions.userIsHere()
                    }
                )
            }
        }
    }
}

/** "Episodio 5. La casa del maestro", and the chapter of the file when it has them. */
@Composable
private fun KaiNowLine(
    title: String,
    chapters: List<PlayerChapter>,
    showChapterTitle: Boolean,
    timeline: State<PlaybackTimelineState>,
    modifier: Modifier
) {
    val chapter by remember(chapters, timeline) {
        androidx.compose.runtime.derivedStateOf { PlayerChapters.indexAt(chapters, timeline.value.currentPosition) }
    }
    val chapterName = if (showChapterTitle && chapter >= 0) {
        chapters[chapter].title ?: stringResource(R.string.player_chapter_number, chapter + 1)
    } else {
        null
    }
    Row(modifier.widthIn(max = 720.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textDirection = title.contentTextDirection()
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (chapterName != null) {
            Text(
                text = "  •  $chapterName",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 260.dp)
            )
        }
    }
}

/** Logo, facts, name of the episode and what it is about, in the middle of the screen. */
@Composable
internal fun KaiPauseText(info: KaiPauseInfo, modifier: Modifier = Modifier) {
    Column(modifier.width(620.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        KaiLogo(
            url = info.logo,
            title = info.title,
            ink = Color.White,
            maxWidth = 330.dp,
            maxHeight = 88.dp,
            alignment = Alignment.Center,
            modifier = Modifier.size(330.dp, 88.dp)
        )
        if (info.facts.isNotEmpty()) {
            Spacer(Modifier.height(11.dp))
            KaiFacts(facts = info.facts, ink = Color.White, centred = true)
        }
        if (!info.episodeTitle.isNullOrBlank()) {
            Text(
                text = info.episodeTitle.localizeEpisodeTitle(LocalContext.current),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDirection = info.episodeTitle.contentTextDirection()
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
        if (!info.description.isNullOrBlank()) {
            Text(
                text = info.description,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textDirection = info.description.contentTextDirection()
                ),
                color = Color.White.copy(alpha = 0.84f),
                textAlign = TextAlign.Center,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 7.dp).widthIn(max = 520.dp)
            )
        }
        if (!info.cast.isNullOrBlank()) {
            Text(
                text = tr("Con ${info.cast}", "With ${info.cast}"),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                color = Color.White.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 9.dp).widthIn(max = 520.dp)
            )
        }
    }
}

@Composable
internal fun KaiSeekBar(
    timeline: State<PlaybackTimelineState>,
    chapters: List<PlayerChapter>,
    colors: KaiPlayerColors,
    skipIntervals: List<SkipInterval> = emptyList(),
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    onUpKey: (() -> Unit)? = null,
    onFocused: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onSeekPreview: (Long) -> Unit = {},
    onSeekCommit: () -> Unit = {}
) {
    val now = timeline.value
    val style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    Row(
        modifier = modifier.width(BAR_WIDTH + TIME_WIDTH * 2),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = formatTime(now.currentPosition),
            style = style,
            color = Color.White,
            maxLines = 1,
            textAlign = TextAlign.End,
            modifier = Modifier.width(TIME_WIDTH).padding(end = 14.dp)
        )
        KaiTrack(
            position = now.currentPosition,
            duration = now.duration,
            buffered = now.bufferedPosition,
            chapters = chapters,
            skipIntervals = skipIntervals,
            colors = colors,
            modifier = Modifier.weight(1f).seekKeys(
                focusRequester = focusRequester,
                upFocusRequester = upFocusRequester,
                downFocusRequester = downFocusRequester,
                onUpKey = onUpKey,
                onClick = onClick,
                onSeekPreview = onSeekPreview,
                onSeekCommit = onSeekCommit
            ),
            canFocus = focusRequester != null,
            onFocused = onFocused
        )
        Text(
            text = formatTime(now.duration),
            style = style,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier.width(TIME_WIDTH).padding(start = 14.dp)
        )
    }
}

private fun Modifier.seekKeys(
    focusRequester: FocusRequester?,
    upFocusRequester: FocusRequester?,
    downFocusRequester: FocusRequester?,
    onUpKey: (() -> Unit)?,
    onClick: (() -> Unit)?,
    onSeekPreview: (Long) -> Unit,
    onSeekCommit: () -> Unit
): Modifier = this
    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
    .then(
        if (upFocusRequester != null || downFocusRequester != null) {
            Modifier.focusProperties {
                upFocusRequester?.let { up = it }
                downFocusRequester?.let { down = it }
            }
        } else {
            Modifier
        }
    )
    .onPreviewKeyEvent { event ->
        val native = event.nativeKeyEvent
        val centre = native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
            native.keyCode == KeyEvent.KEYCODE_ENTER ||
            native.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
        val sideways = native.keyCode == KeyEvent.KEYCODE_DPAD_LEFT || native.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
        when {
            native.action == KeyEvent.ACTION_UP && sideways -> {
                onSeekCommit()
                true
            }
            native.action == KeyEvent.ACTION_UP -> centre && onClick != null
            native.action != KeyEvent.ACTION_DOWN -> false
            centre -> {
                // Holding OK sends the key many times; only the first one counts.
                if (native.repeatCount == 0) onClick?.invoke()
                onClick != null
            }
            sideways -> {
                onSeekPreview(
                    PlayerScrubRates.deltaMsForKeyRepeat(
                        repeatCount = native.repeatCount,
                        forward = native.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
                    )
                )
                true
            }
            native.keyCode == KeyEvent.KEYCODE_DPAD_DOWN && downFocusRequester != null -> {
                runCatching { downFocusRequester.requestFocus() }
                true
            }
            native.keyCode == KeyEvent.KEYCODE_DPAD_UP && upFocusRequester != null -> {
                runCatching { upFocusRequester.requestFocus() }
                true
            }
            native.keyCode == KeyEvent.KEYCODE_DPAD_UP && onUpKey != null -> {
                onUpKey()
                true
            }
            else -> false
        }
    }

/** The bar, cut where each chapter starts, with what is loaded and what has been seen. */
@Composable
private fun KaiTrack(
    position: Long,
    duration: Long,
    buffered: Long,
    chapters: List<PlayerChapter>,
    skipIntervals: List<SkipInterval>,
    colors: KaiPlayerColors,
    modifier: Modifier,
    canFocus: Boolean,
    onFocused: (() -> Unit)?
) {
    fun part(ms: Long) = if (duration > 0) (ms.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
    var focused by remember { mutableStateOf(false) }
    val played = animateFloatAsState(part(position), tween(100), label = "played")
    val loaded = animateFloatAsState(if (buffered > position) part(buffered) else 0f, tween(200), label = "loaded")
    val lift = animateFloatAsState(if (focused) 1f else 0f, tween(160), label = "bar")
    val label = stringResource(R.string.cd_seek_bar)
    val seen = part(position)
    val cuts = remember(chapters, duration) {
        if (duration <= 0) {
            emptyList()
        } else {
            chapters.map { it.startMs.toFloat() / duration.toFloat() }.filter { it > 0.004f && it < 0.996f }
        }
    }
    val marks = remember(skipIntervals, duration) { SeekJumps.marks(skipIntervals, duration) }
    Box(
        modifier = modifier
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused?.invoke()
            }
            .then(if (canFocus) Modifier.focusable() else Modifier)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(seen, 0f..1f)
            }
            .height(24.dp)
            .drawWithCache {
                val gap = 3.dp.toPx()
                val edges = listOf(0f) + cuts + 1f
                val light = Brush.horizontalGradient(
                    if (colors.gradient.size == 1) List(2) { colors.gradient.first() } else colors.gradient,
                    startX = 0f,
                    endX = size.width
                )
                val ring = colors.glow
                onDrawBehind {
                    val k = lift.value
                    val thick = (5.dp + 3.dp * k).toPx()
                    val top = (size.height - thick) / 2f
                    val corner = CornerRadius(thick / 2f)
                    val end = size.width * played.value
                    val ready = size.width * loaded.value
                    for (i in 0 until edges.lastIndex) {
                        val from = size.width * edges[i] + if (i == 0) 0f else gap / 2f
                        val to = size.width * edges[i + 1] - if (i == edges.lastIndex - 1) 0f else gap / 2f
                        if (to <= from) continue
                        drawRoundRect(
                            Color.White.copy(alpha = 0.26f + 0.10f * k),
                            Offset(from, top), Size(to - from, thick), corner
                        )
                        if (ready > from) {
                            drawRoundRect(
                                Color.White.copy(alpha = 0.26f),
                                Offset(from, top), Size(minOf(ready, to) - from, thick), corner
                            )
                        }
                        // The intro and the credits, so that it is seen how far they go.
                        for (mark in marks) {
                            val start = maxOf(from, size.width * mark.start)
                            val stop = minOf(to, size.width * mark.endInclusive)
                            if (stop > start) drawRoundRect(SKIP_MARK, Offset(start, top), Size(stop - start, thick), corner)
                        }
                        if (end > from) {
                            drawRoundRect(light, Offset(from, top), Size(minOf(end, to) - from, thick), corner)
                        }
                    }
                    val centre = Offset(end, size.height / 2f)
                    if (k > 0f) drawCircle(ring, (7.dp + 5.dp * k).toPx(), centre)
                    drawCircle(Color.White, (6.5.dp + 1.dp * k).toPx(), centre)
                }
            }
    )
}

/** "+30 s" while the arrows are pressed, or the part of the episode that has just been skipped. */
@Composable
internal fun KaiJumpText(jump: SeekJump, modifier: Modifier = Modifier) {
    val amount = remember(jump.ms) { jumpAmount(jump.ms) }
    val part = when (jump.segment?.let(::segmentCategory)) {
        "opening" -> tr("Intro saltada", "Intro skipped")
        "recap" -> tr("Resumen saltado", "Recap skipped")
        else -> if (jump.segment == null) null else tr("Créditos saltados", "Credits skipped")
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            imageVector = if (jump.ms < 0) Icons.Rounded.FastRewind else Icons.Rounded.FastForward,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = if (part != null) "$part  $amount" else amount,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1
        )
    }
}

/** "+30 s", "-10 s", "+1:30". */
internal fun jumpAmount(ms: Long): String {
    val seconds = (kotlin.math.abs(ms) + 500L) / 1_000L
    val sign = if (ms < 0) "\u2212" else "+"
    return if (seconds < 60) "$sign$seconds s" else "$sign${formatTime(seconds * 1_000L)}"
}

/** The bar alone, while going forwards or back without the controls. */
@Composable
internal fun KaiSeekOnly(
    timeline: State<PlaybackTimelineState>,
    chapters: List<PlayerChapter>,
    skipIntervals: List<SkipInterval>,
    jump: SeekJump?,
    showChapterTitle: Boolean
) {
    val colors = rememberKaiPlayerColors()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, colors.shade.copy(alpha = 0.82f))))
                }
                .padding(top = 40.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val chapter by remember(chapters, timeline) {
                androidx.compose.runtime.derivedStateOf { PlayerChapters.indexAt(chapters, timeline.value.currentPosition) }
            }
            if (jump != null) KaiJumpText(jump, Modifier.padding(bottom = 6.dp))
            if (showChapterTitle && chapter >= 0) {
                Text(
                    text = chapters[chapter].title ?: stringResource(R.string.player_chapter_number, chapter + 1),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
            }
            KaiSeekBar(timeline = timeline, chapters = chapters, colors = colors, skipIntervals = skipIntervals)
        }
    }
}

/** What is inside the three dots, in the order in which it is most used. */
internal object KaiMoreIcons {
    val Sources = Icons.Outlined.Dns
    val Chapters = Icons.AutoMirrored.Rounded.Toc
    val Speed = Icons.Outlined.Speed
    val Aspect = Icons.Outlined.AspectRatio
    val Timing = Icons.Rounded.GraphicEq
    val Engine = Icons.Rounded.Autorenew
    val OtherApp = Icons.AutoMirrored.Outlined.OpenInNew
    val Party = Icons.Rounded.Groups
    val Disc = Icons.Outlined.Album
    val Report = Icons.Outlined.BugReport
}
