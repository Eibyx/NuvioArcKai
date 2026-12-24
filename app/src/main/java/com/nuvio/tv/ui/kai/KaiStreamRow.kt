package com.nuvio.tv.ui.kai

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.nuvio.tv.core.streams.StreamWords
import com.nuvio.tv.core.streams.TvLimits
import com.nuvio.tv.domain.model.Stream
import com.nuvio.tv.ui.components.StreamBadgeChips
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.directedFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** What the TV can play and which of the sources suits it best. */
class KaiStreamAdvice(val limits: TvLimits?, val best: Stream?) {
    companion object {
        val None = KaiStreamAdvice(null, null)
    }
}

/** Reads the whole list away from the main thread, and again a moment after new sources arrive. */
@Composable
fun rememberStreamAdvice(streams: List<Stream>, runtimeMinutes: Int?): KaiStreamAdvice {
    val context = LocalContext.current
    val advice by produceState(KaiStreamAdvice.None, streams, runtimeMinutes) {
        if (streams.isEmpty()) return@produceState
        delay(120)
        value = withContext(Dispatchers.Default) {
            val limits = TvLimits.of(context)
            KaiStreamAdvice(limits, limits.best(streams, runtimeMinutes))
        }
    }
    return advice
}

private val RowShape = RoundedCornerShape(16.dp)
private val TagShape = RoundedCornerShape(50)

/**
 * A source: its quality in large letters, what it is in plain words, and where it comes from. The
 * row is a thin sheet of glass, so the artwork is seen through it.
 *
 * @param mark short text on the colours of the theme, such as "La mejor para tu TV".
 */
@Composable
fun KaiStreamRow(
    stream: Stream,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    runtimeMinutes: Int? = null,
    limits: TvLimits? = null,
    mark: String? = null,
    markFill: Brush = NuvioTheme.focusRing.brush(),
    markInk: Color = NuvioTheme.colors.OnSecondary,
    showSize: Boolean = true,
    showAddon: Boolean = true,
    showBadges: Boolean = true,
    badgesOnTop: Boolean = false,
    badgeSpace: Boolean = false,
    focusRequester: FocusRequester? = null,
    onFocus: (Boolean) -> Unit = {},
    onUpKey: (() -> Unit)? = null
) {
    val facts = remember(stream) { StreamWords.read(stream) }
    val quality = remember(facts) { StreamWords.quality(facts) }
    val lines = remember(stream, facts, limits, runtimeMinutes) {
        val state = StreamWords.state(stream, facts, limits?.tooHeavy(facts, runtimeMinutes) == true)
        val about = StreamWords.about(facts)
        // With nothing to say about the video, the add-on's own words are better than a blank.
        val title = about ?: stream.getDisplayNameOrNull()?.lineSequence()?.firstOrNull { it.isNotBlank() }?.trim()
        (title ?: stream.addonName) to state
    }
    val size = remember(facts) { StreamWords.size(facts.sizeBytes) }
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    val ink = kaiInk()
    KaiPressable(
        onClick = onClick,
        shape = RowShape,
        focusedScale = 1.035f,
        onFocus = onFocus,
        modifier = modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(
                if (onUpKey != null) {
                    Modifier.onKeyEvent { event ->
                        val native = event.nativeKeyEvent
                        if (native.action == KeyEvent.ACTION_DOWN && native.keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                            onUpKey()
                            true
                        } else {
                            false
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) { focused ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .kaiGlass(if (focused) glass.lit() else glass, RowShape)
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.width(76.dp)) {
                if (quality != null) {
                    Text(
                        text = quality,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = ink,
                        maxLines = 1
                    )
                } else {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                val badges: @Composable (Modifier) -> Unit = { place ->
                    // The room is kept from the start, so the list does not move when they arrive.
                    if (showBadges && stream.badges.isNotEmpty()) {
                        StreamBadgeChips(badges = stream.badges, focused = focused, modifier = place)
                    } else if (badgeSpace) {
                        Box(place.height(20.dp))
                    }
                }
                if (badgesOnTop) badges(Modifier.padding(bottom = 5.dp))
                Text(
                    text = lines.first,
                    style = MaterialTheme.typography.titleMedium
                        .copy(fontSize = 14.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                        .directedFor(lines.first),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 3.dp)
                ) {
                    if (mark != null) {
                        Text(
                            text = mark,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
                            color = markInk,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(TagShape)
                                .background(markFill)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = lines.second,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = ink.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!badgesOnTop) badges(Modifier.padding(top = 5.dp))
            }
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 14.dp)) {
                if (showSize && size != null) {
                    Text(
                        text = size,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                        color = ink,
                        maxLines = 1
                    )
                }
                if (showAddon) AddonTag(stream, ink)
            }
        }
    }
}

@Composable
private fun AddonTag(stream: Stream, ink: Color) {
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { 14.dp.roundToPx() } * 2
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.padding(top = 3.dp).widthIn(max = 124.dp)
    ) {
        val logo = stream.addonLogo
        if (!logo.isNullOrBlank()) {
            val model = remember(context, logo, sizePx) {
                ImageRequest.Builder(context).data(logo).size(sizePx).memoryCacheKey("${logo}_$sizePx").build()
            }
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(14.dp).clip(RoundedCornerShape(4.dp))
            )
        }
        Text(
            text = stream.addonName,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp).directedFor(stream.addonName),
            color = ink.copy(alpha = 0.62f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** The add-on's own text about the source in focus, once the focus rests on it. */
@Composable
fun KaiStreamOriginal(
    stream: Stream?,
    modifier: Modifier = Modifier,
    maxLines: Int = 5,
    centred: Boolean = false,
    ink: Color = kaiInk()
) {
    var shown by remember { mutableStateOf<Stream?>(null) }
    LaunchedEffect(stream) {
        delay(260)
        shown = stream
    }
    val text = remember(shown) { shown?.let(StreamWords::original).orEmpty() }
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 11.5.sp,
            lineHeight = 15.5.sp,
            textAlign = if (centred) TextAlign.Center else TextAlign.Start
        ),
        color = ink.copy(alpha = 0.66f),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** Rows of glass that breathe while the sources arrive. */
@Composable
fun KaiStreamRowsLoading(modifier: Modifier = Modifier, count: Int = 5) {
    val breathing = androidx.compose.animation.core.rememberInfiniteTransition(label = "waiting").animateFloatValue()
    val glass = KaiGlass.of(NuvioTheme.colors.isLight)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(count) { index ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .kaiBreathing(breathing, index)
                    .kaiGlass(glass, RowShape)
            )
        }
    }
}
