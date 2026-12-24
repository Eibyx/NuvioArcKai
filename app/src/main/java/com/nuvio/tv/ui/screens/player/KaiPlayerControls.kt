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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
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
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.kai.KaiEaseOut
import com.nuvio.tv.ui.kai.KaiFacts
import com.nuvio.tv.ui.kai.KaiAppearance
import com.nuvio.tv.ui.kai.KaiCardStyle
import com.nuvio.tv.ui.kai.KaiGlass
import com.nuvio.tv.ui.kai.KaiGlassPaint
import com.nuvio.tv.ui.kai.KaiLogo
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.contentTextDirection
import com.nuvio.tv.ui.util.localizeEpisodeTitle

internal val KAI_BALL = 43.dp
internal val KAI_PLAY_BALL = 66.dp
private val BALL_CELL = 64.dp
private val BAR_WIDTH = 670.dp
private val TIME_WIDTH = 62.dp

/** Colours of everything drawn over the video. They come from the chosen theme. */
@Immutable
internal class KaiPlayerColors(
    /** Almost black with a little of the theme in it: what darkens the picture behind the text. */
    val shade: Color,
    /** The light on the glass and around what has the focus. */
    val glow: Color,
    val gradient: List<Color>,
    val onGradient: Color,
    /** Paint of the panels when the cards of the app are not of glass. */
    private val ownPanel: KaiGlassPaint? = null
) {
    val fill: Brush = if (gradient.size == 1) SolidColor(gradient.first()) else Brush.linearGradient(gradient)

    val panel = ownPanel ?: KaiGlassPaint(
        top = shade.copy(alpha = 0.74f),
        bottom = shade.copy(alpha = 0.86f),
        rimTop = Color.White.copy(alpha = 0.34f),
        rimBottom = Color.White.copy(alpha = 0.09f)
    )
}

@Composable
internal fun rememberKaiPlayerColors(): KaiPlayerColors {
    val palette = NuvioTheme.palette
    val ownPanel = if (KaiAppearance.cards == KaiCardStyle.GLASS) null else KaiGlass.panel(isLight = false)
    return remember(palette, ownPanel) {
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
            gradient = palette.accentGradient,
            onGradient = palette.onSecondary,
            ownPanel = ownPanel
        )
    }
}

/**
 * A ball of glass: light on top, a bright rim and a reflection of the theme at the bottom. [lit]
 * fills it with the colours of the theme, [halo] is the light around it. Only drawing, no blur.
 */
private fun Modifier.kaiBall(colors: KaiPlayerColors, lit: () -> Float, halo: () -> Float): Modifier = drawWithCache {
    val radius = size.minDimension / 2f
    val middle = Offset(size.width / 2f, size.height / 2f)
    val haloRadius = radius * 1.66f
    val base = colors.shade.copy(alpha = 0.30f)
    val body = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.06f))
    )
    val reflection = Brush.radialGradient(
        colors = listOf(colors.glow.copy(alpha = 0.55f), Color.Transparent),
        center = Offset(middle.x, size.height * 1.02f),
        radius = radius * 0.98f
    )
    val shine = Brush.radialGradient(
        colors = listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.16f), Color.Transparent),
        center = Offset(middle.x, size.height * 0.02f),
        radius = radius * 1.08f
    )
    val rim = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.82f), Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.42f))
    )
    val light = Brush.radialGradient(
        0f to colors.glow.copy(alpha = 0.85f),
        0.58f to colors.glow.copy(alpha = 0.55f),
        1f to Color.Transparent,
        center = middle,
        radius = haloRadius
    )
    val stroke = Stroke(1.1.dp.toPx())
    val ring = Stroke(2.dp.toPx())
    val ringRadius = radius + 3.4.dp.toPx()
    onDrawBehind {
        val on = lit()
        val around = halo()
        if (around > 0f) drawCircle(light, haloRadius, middle, alpha = around)
        if (on < 1f) {
            drawCircle(base, radius, middle)
            drawCircle(body, radius, middle)
            drawCircle(reflection, radius, middle)
        }
        if (on > 0f) drawCircle(colors.fill, radius, middle, alpha = on)
        drawCircle(shine, radius, middle, alpha = 1f - 0.42f * on)
        drawCircle(rim, radius - stroke.width / 2f, middle, style = stroke)
        if (around > 0f) drawCircle(Color.White, ringRadius, middle, alpha = around, style = ring)
    }
}

@Composable
internal fun KaiBall(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    colors: KaiPlayerColors,
    modifier: Modifier = Modifier,
    size: Dp = KAI_BALL,
    cell: Dp = BALL_CELL,
    filled: Boolean = false,
    enabled: Boolean = true,
    showLabel: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onFocused: () -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val latestOnFocused by rememberUpdatedState(onFocused)
    val lift = animateFloatAsState(
        targetValue = if (focused && !pressed) 1f else 0f,
        animationSpec = tween(if (focused) 220 else 150, easing = KaiEaseOut),
        label = "ball"
    )
    Column(
        modifier = Modifier.width(if (showLabel) cell else size),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.height(KAI_PLAY_BALL), contentAlignment = Alignment.Center) {
            Box(
                modifier = modifier
                    .onFocusChanged {
                        if (focused != it.isFocused) {
                            focused = it.isFocused
                            if (it.isFocused) latestOnFocused()
                        }
                    }
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                        onLongClick = onLongClick,
                        onClick = onClick
                    )
                    .semantics { contentDescription = label }
                    .graphicsLayer {
                        val scale = 1f + 0.13f * lift.value
                        scaleX = scale
                        scaleY = scale
                        alpha = if (enabled) 1f else 0.45f
                    }
                    .size(size)
                    .kaiBall(colors, lit = { if (filled) 1f else lift.value }, halo = { lift.value }),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (filled || focused) colors.onGradient else Color.White,
                    modifier = Modifier.size(size * if (filled) 0.52f else 0.47f)
                )
            }
        }
        if (showLabel) {
            Text(
                text = label,
                color = Color.White.copy(alpha = if (focused) 1f else 0.86f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.5.sp,
                    fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium
                ),
                modifier = Modifier
                    .wrapContentWidth(unbounded = true)
                    .graphicsLayer { translationY = 4.dp.toPx() * lift.value - 4.dp.toPx() }
            )
        }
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
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 166.dp)
            ) {
                KaiMoreTray(actions, colors, focus.more)
            }

            Column(
                modifier = controlsModifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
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
                MainBalls(isPlaying, isLive, moreOpen, actions, focus, colors)
            }
        }
    }
}

@Composable
private fun MainBalls(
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
    fun RowScope.Side(alignment: Alignment.Horizontal, balls: @Composable () -> Unit) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp, alignment)
        ) { balls() }
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Side(Alignment.End) {
            actions.episodes?.let {
                KaiBall(Icons.Outlined.VideoLibrary, tr("Episodios", "Episodes"), it, colors, Modifier.keys(), onFocused = actions.userIsHere)
            }
            KaiBall(Icons.Outlined.Subtitles, tr("Subtítulos", "Subtitles"), actions.subtitles, colors, Modifier.keys(), onFocused = actions.userIsHere)
            actions.audio?.let {
                KaiBall(Icons.AutoMirrored.Rounded.VolumeUp, "Audio", it, colors, Modifier.keys(), onFocused = actions.userIsHere)
            }
        }
        Spacer(Modifier.width(18.dp))
        KaiBall(
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            label = if (isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
            onClick = actions.playPause,
            colors = colors,
            modifier = Modifier.focusRequester(focus.play).keys(),
            size = KAI_PLAY_BALL,
            filled = true,
            showLabel = false,
            onFocused = actions.userIsHere
        )
        Spacer(Modifier.width(18.dp))
        Side(Alignment.Start) {
            actions.next?.let {
                KaiBall(Icons.Rounded.SkipNext, tr("Siguiente", "Next"), it, colors, Modifier.keys(), onFocused = actions.userIsHere)
            }
            KaiBall(
                Icons.Outlined.Info, "Info", actions.info, colors,
                Modifier.focusRequester(focus.info).keys(), onFocused = actions.userIsHere
            )
            KaiBall(
                Icons.Rounded.MoreVert, tr("Más", "More"), actions.toggleMore, colors,
                Modifier.focusRequester(focus.more).keys(), filled = moreOpen, onFocused = actions.userIsHere
            )
        }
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
            .padding(start = 18.dp, end = 18.dp, top = 15.dp, bottom = 12.dp),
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
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            actions.more.forEachIndexed { index, action ->
                KaiBall(
                    icon = action.icon,
                    label = action.value?.let { "${action.name} $it" } ?: action.name,
                    onClick = action.onClick,
                    colors = colors,
                    enabled = action.enabled,
                    cell = 84.dp,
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
                val halo = colors.glow
                onDrawBehind {
                    val k = lift.value
                    val thick = (6.dp + 3.dp * k).toPx()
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
                        if (end > from) {
                            drawRoundRect(light, Offset(from, top), Size(minOf(end, to) - from, thick), corner)
                        }
                    }
                    val centre = Offset(end, size.height / 2f)
                    drawCircle(halo, (9.5.dp + 3.dp * k).toPx(), centre, alpha = 0.42f + 0.2f * k)
                    drawCircle(Color.White, (6.6.dp + 1.8.dp * k).toPx(), centre)
                }
            }
    )
}

/** The bar alone, while going forwards or back without the controls. */
@Composable
internal fun KaiSeekOnly(
    timeline: State<PlaybackTimelineState>,
    chapters: List<PlayerChapter>,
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
            KaiSeekBar(timeline = timeline, chapters = chapters, colors = colors)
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
