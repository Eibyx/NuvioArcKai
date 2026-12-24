package com.nuvio.tv.ui.screens.cast

import com.nuvio.tv.core.util.tr
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.domain.model.PersonPhoto
import com.nuvio.tv.ui.kai.KaiFullPage
import com.nuvio.tv.ui.kai.KaiPicture
import com.nuvio.tv.ui.kai.kaiInk
import kotlinx.coroutines.launch

/** The whole biography. Up and Down move it. */
@Composable
internal fun PersonBiography(name: String, text: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        KaiFullPage {
            val requester = remember { FocusRequester() }
            val scroll = rememberScrollState()
            val scope = rememberCoroutineScope()
            val step = with(LocalDensity.current) { 150.dp.toPx() }
            LaunchedEffect(Unit) {
                withFrameNanos { }
                runCatching { requester.requestFocus() }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .focusRequester(requester)
                    .onKeyEvent { event ->
                        val towards = when (event.key) {
                            Key.DirectionDown -> 1f
                            Key.DirectionUp -> -1f
                            else -> return@onKeyEvent false
                        }
                        if (event.type == KeyEventType.KeyDown) scope.launch { scroll.animateScrollBy(step * towards) }
                        true
                    }
                    .focusable()
                    .verticalScroll(scroll, enabled = false)
                    .padding(vertical = 44.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
                    color = kaiInk()
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 23.sp),
                    color = kaiInk().copy(alpha = 0.92f)
                )
            }
        }
    }
}

/** One photo, large. Left and Right go through the others. */
@Composable
internal fun PersonPhotoViewer(name: String, photos: List<PersonPhoto>, first: Int, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        KaiFullPage {
            var index by remember { mutableIntStateOf(first) }
            val requester = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                withFrameNanos { }
                runCatching { requester.requestFocus() }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(requester)
                    .onKeyEvent { event ->
                        val next = when (event.key) {
                            Key.DirectionRight -> index + 1
                            Key.DirectionLeft -> index - 1
                            else -> return@onKeyEvent false
                        }
                        if (event.type == KeyEventType.KeyDown && next in photos.indices) index = next
                        true
                    }
                    .focusable(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    key(index) {
                        KaiPicture(
                            url = photos[index].large,
                            fallback = photos[index].small,
                            size = DpSize(306.dp, 459.dp),
                            shape = RoundedCornerShape(24.dp),
                            description = name
                        )
                    }
                    Text(
                        text = if (photos.size == 1) name else tr("$name · ${index + 1} de ${photos.size}", "$name · ${index + 1} of ${photos.size}"),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        color = kaiInk().copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}
