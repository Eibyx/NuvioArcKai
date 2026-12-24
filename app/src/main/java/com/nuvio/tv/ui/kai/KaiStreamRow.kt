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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * A source with everything its add-on says about it: the name and all the lines of the
 * description, as they come. The row is a thin sheet of glass in the colour of the artwork, so the
 * picture is seen through it and the text can still be read.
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
    val text = remember(stream, limits, runtimeMinutes) { StreamRowText.of(stream, limits, runtimeMinutes) }
    val light = NuvioTheme.colors.isLight
    val art = KaiArtwork.current
    val glass = meltedGlass(art, light)
    val ink = kaiCardInk()
    KaiPressable(
        onClick = onClick,
        shape = RowShape,
        focusedScale = 1.02f,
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val badges: @Composable (Modifier) -> Unit = { place ->
                    // The room is kept from the start, so the list does not move when they arrive.
                    if (showBadges && stream.badges.isNotEmpty()) {
                        StreamBadgeChips(badges = stream.badges, focused = focused, modifier = place)
                    } else if (badgeSpace) {
                        Box(place.height(20.dp))
                    }
                }
                if (mark != null) {
                    Text(
                        text = mark,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold),
                        color = markInk,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .padding(bottom = 5.dp)
                            .clip(TagShape)
                            .background(markFill)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                if (badgesOnTop) badges(Modifier.padding(bottom = 5.dp))
                Text(
                    text = text.name,
                    style = MaterialTheme.typography.titleMedium
                        .copy(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                        .directedFor(text.name),
                    color = ink,
                    modifier = Modifier.fillMaxWidth()
                )
                if (text.description != null) {
                    Text(
                        text = text.description,
                        style = MaterialTheme.typography.bodySmall
                            .copy(fontSize = 12.sp, lineHeight = 16.5.sp)
                            .directedFor(text.description),
                        color = ink.copy(alpha = 0.86f),
                        modifier = Modifier.fillMaxWidth().padding(top = 3.dp)
                    )
                }
                if (!badgesOnTop) badges(Modifier.padding(top = 5.dp))
            }
            if (showAddon || (showSize && text.size != null)) {
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 14.dp)) {
                    if (showSize && text.size != null) {
                        Text(
                            text = text.size,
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
}

/** What a row says: the words of the add-on, or those of the app for a source that brings none. */
private class StreamRowText(val name: String, val description: String?, val size: String?) {
    companion object {
        fun of(stream: Stream, limits: TvLimits?, runtimeMinutes: Int?): StreamRowText {
            val facts = StreamWords.read(stream)
            val name = stream.getDisplayNameOrNull()?.trim()?.takeIf { it.isNotEmpty() }
            val description = stream.getDisplayDescription()?.trim()?.takeIf { it.isNotEmpty() && it != name }
            return StreamRowText(
                name = name ?: StreamWords.about(facts) ?: stream.addonName,
                description = description ?: listOfNotNull(
                    StreamWords.about(facts)?.takeIf { name != null },
                    StreamWords.state(stream, facts, limits?.tooHeavy(facts, runtimeMinutes) == true).takeIf { it.isNotBlank() }
                ).joinToString("\n").ifEmpty { null },
                size = StreamWords.size(facts.sizeBytes)
            )
        }
    }
}

/** Glass in the colour of the artwork itself: the row melts into it instead of lying on top. */
@Composable
@ReadOnlyComposable
private fun meltedGlass(art: ArtColors?, light: Boolean): KaiGlassPaint {
    if (art == null || KaiAppearance.cards != KaiCardStyle.GLASS) return KaiGlass.of(light)
    val tint = art.tint.veil(light)
    return if (light) {
        KaiGlassPaint(tint.copy(alpha = 0.76f), tint.copy(alpha = 0.66f), Color.White.copy(alpha = 0.80f), Color.White.copy(alpha = 0.35f))
    } else {
        KaiGlassPaint(tint.copy(alpha = 0.46f), tint.copy(alpha = 0.34f), Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.06f))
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
