package com.nuvio.tv.ui.kai

import com.nuvio.tv.core.util.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.ui.components.AutoScrollingText
import com.nuvio.tv.ui.util.directedFor

@Composable
private fun kaiFactsStyle() = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp)

/** Facts of a title in one line, separated by dots: "2026 • Romance • 1 h 48 min". */
@Composable
fun KaiFacts(
    facts: List<String>,
    ink: Color,
    modifier: Modifier = Modifier,
    style: TextStyle = kaiFactsStyle().onPicture(),
    centred: Boolean = false
) {
    if (facts.isEmpty()) return
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp, if (centred) Alignment.CenterHorizontally else Alignment.Start)
    ) {
        facts.forEachIndexed { index, fact ->
            if (index > 0) {
                Box(Modifier.size(3.5.dp).background(ink.copy(alpha = 0.7f), CircleShape))
            }
            Text(
                text = fact,
                style = style.directedFor(fact),
                color = ink,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                // Only the last fact gives way when the line is too long.
                modifier = if (index == facts.lastIndex) Modifier.weight(1f, fill = false) else Modifier
            )
        }
    }
}

/** Logo, facts and synopsis of a title, written over its artwork. */
@Composable
fun KaiHeroText(
    logo: String?,
    title: String,
    facts: List<String>,
    synopsis: String?,
    ink: Color,
    modifier: Modifier = Modifier,
    width: Dp = 380.dp,
    logoHeight: Dp = 112.dp,
    synopsisLines: Int = 2,
    autoScroll: Boolean = false,
    paused: () -> Boolean = { false },
    factsEnd: (@Composable () -> Unit)? = null
) {
    Column(modifier = modifier.width(width)) {
        KaiLogo(
            url = logo,
            title = title,
            ink = ink,
            maxWidth = width - 20.dp,
            maxHeight = logoHeight,
            titleStyle = MaterialTheme.typography.displaySmall.copy(
                fontSize = if (title.length > 26) 34.sp else 46.sp
            ),
            modifier = Modifier.height(logoHeight).widthIn(max = width - 20.dp).fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Row(
            // The facts are short words and may go on past the synopsis before the last one is cut.
            modifier = Modifier.wrapContentWidth(Alignment.Start, unbounded = true).widthIn(max = width + 170.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KaiFacts(
                facts = facts,
                ink = ink,
                style = kaiFactsStyle().onPicture(),
                modifier = Modifier.weight(1f, fill = false)
            )
            factsEnd?.invoke()
        }
        val bodyStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 19.sp).onPicture()
        Spacer(Modifier.height(5.dp))
        Box(Modifier.heightIn(min = 19.dp * synopsisLines)) {
            if (!synopsis.isNullOrBlank()) {
                AutoScrollingText(
                    text = synopsis,
                    style = bodyStyle.directedFor(synopsis),
                    color = ink.copy(alpha = 0.95f),
                    maxLines = synopsisLines,
                    autoScrollEnabled = autoScroll,
                    paused = paused
                )
            }
        }
    }
}

/** "8,3 en IMDb", with the decimal separator of the device. */
fun kaiRating(value: String?): String? {
    val number = value?.trim()?.replace(',', '.')?.toFloatOrNull()?.takeIf { it > 0f } ?: return null
    return String.format(java.util.Locale.getDefault(), tr("%.1f en IMDb", "%.1f on IMDb"), number)
}
