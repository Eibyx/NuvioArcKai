package com.nuvio.tv.ui.components

import com.nuvio.tv.core.util.tr
import com.nuvio.tv.ui.kai.kaiSolid
import com.nuvio.tv.ui.kai.kaiOnSolid
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.kai.kaiGlass
import com.nuvio.tv.ui.kai.PillShape
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiGlassPaint
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import kotlinx.coroutines.delay as coroutineDelay

@Composable
fun RefreshFilterChip(
    onClick: () -> Unit,
    isLoading: Boolean = false,
    onFocusChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val contentColor = if (isFocused) kaiOnSolid() else kaiInk()

    val rotationAnimatable = remember { Animatable(0f) }
    var hasCompletedFullRotation by remember { mutableStateOf(false) }
    LaunchedEffect(isLoading) {
        if (isLoading) {
            // Spin continuously while loading
            coroutineDelay(100)
            hasCompletedFullRotation = false
            while (true) {
                val remaining = 360f - rotationAnimatable.value
                rotationAnimatable.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(
                        durationMillis = (remaining / 360f * 1000).toInt(),
                        easing = LinearEasing
                    )
                )
                hasCompletedFullRotation = true
                rotationAnimatable.snapTo(0f)
            }
        } else {
            // Complete current rotation then stop
            if (hasCompletedFullRotation && rotationAnimatable.value > 0f) {
                val remaining = 360f - rotationAnimatable.value
                rotationAnimatable.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(
                        durationMillis = (remaining / 360f * 1000).toInt(),
                        easing = LinearEasing
                    )
                )
            }
            rotationAnimatable.snapTo(0f)
            hasCompletedFullRotation = false
        }
    }

    KaiPressable(
        onClick = onClick,
        modifier = modifier,
        shape = PillShape,
        focusedScale = 1.05f,
        contentAlignment = Alignment.Center,
        onFocus = {
            isFocused = it
            onFocusChanged(it)
        }
    ) { focused ->
        val fill = kaiSolid()
        Box(
            modifier = Modifier
                .size(30.dp)
                .then(
                    if (focused) Modifier.kaiGlass(KaiGlassPaint(fill, fill, fill, fill), PillShape)
                    else Modifier.kaiGlass(PillShape)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = tr("Buscar otra vez", "Search again"),
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { rotationZ = rotationAnimatable.value },
                tint = contentColor
            )
        }
    }
}
