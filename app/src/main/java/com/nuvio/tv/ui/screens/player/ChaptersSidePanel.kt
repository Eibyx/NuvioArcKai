package com.nuvio.tv.ui.screens.player

import com.nuvio.tv.core.util.tr
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.ui.kai.KaiPressable
import kotlinx.coroutines.delay

private val CHAPTER_WIDTH = 158.dp

/**
 * The file's chapters, side by side in the middle. Focus opens on the chapter playing, so the
 * next and previous ones are one key away; selecting one seeks to its start.
 */
@Composable
internal fun ChaptersSidePanel(
    chapters: List<PlayerChapter>,
    positionMs: Long,
    durationMs: Long,
    focusRequester: FocusRequester,
    onChapterSelected: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Fixed while the panel is open: it marks where focus starts, not a live highlight.
    val openedAtIndex = remember(chapters) {
        PlayerChapters.indexAt(chapters, positionMs).coerceAtLeast(0)
    }
    val listState = rememberLazyListState((openedAtIndex - 2).coerceAtLeast(0))
    val currentIndex = PlayerChapters.indexAt(chapters, positionMs)

    LaunchedEffect(chapters) {
        runCatching {
            listState.scrollToItem((openedAtIndex - 2).coerceAtLeast(0))
            delay(32)
            focusRequester.requestFocus()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 44.dp)
            .onPreviewKeyEvent { event ->
                // Down goes back to the video, the way the panel came.
                val native = event.nativeKeyEvent
                if (native.keyCode != KeyEvent.KEYCODE_DPAD_DOWN) return@onPreviewKeyEvent false
                if (native.action == KeyEvent.ACTION_DOWN && native.repeatCount == 0) onClose()
                true
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        KaiPanelTitle(tr("Capítulos", "Chapters"))
        Text(
            text = tr("Salta a la parte que quieras", "Jump to any part"),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
            color = Color.White.copy(alpha = 0.66f)
        )
        LazyRow(
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 44.dp, vertical = 20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(chapters, key = { _, chapter -> chapter.startMs }) { index, chapter ->
                val endMs = chapters.getOrNull(index + 1)?.startMs ?: durationMs
                val current = index == currentIndex
                ChapterCard(
                    name = chapter.title ?: stringResource(R.string.player_chapter_number, index + 1),
                    time = formatTime(chapter.startMs),
                    progress = if (current && endMs > chapter.startMs) {
                        ((positionMs - chapter.startMs).toFloat() / (endMs - chapter.startMs)).coerceIn(0f, 1f)
                    } else {
                        null
                    },
                    current = current,
                    modifier = if (index == openedAtIndex) Modifier.focusRequester(focusRequester) else Modifier,
                    onClick = { onChapterSelected(index) }
                )
            }
        }
    }
}

@Composable
private fun ChapterCard(
    name: String,
    time: String,
    progress: Float?,
    current: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = rememberKaiPlayerColors()
    val shape = RoundedCornerShape(18.dp)
    KaiPressable(onClick = onClick, modifier = modifier, shape = shape, focusedScale = 1.05f) { focused ->
        val ink = if (current) colors.onGradient else Color.White
        Column(
            modifier = Modifier
                .width(CHAPTER_WIDTH)
                .height(98.dp)
                .kaiPlayerChoice(selected = current, shape = shape, focused = focused)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = time,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, fontWeight = FontWeight.SemiBold),
                color = ink,
                maxLines = 1
            )
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 15.sp),
                color = ink.copy(alpha = 0.84f),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp)
            )
            if (progress != null) {
                Spacer(Modifier.height(7.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(ink.copy(alpha = 0.26f))
                ) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(ink))
                }
            }
        }
    }
}
