@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import com.nuvio.tv.ui.kai.KaiBar
import com.nuvio.tv.ui.kai.KaiOption
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.util.isRtlLayout
import com.nuvio.tv.ui.util.keepLtr
import kotlin.math.roundToInt

@Composable
internal fun SliderSettingsItem(
    title: String,
    value: Int,
    valueText: String,
    minValue: Int,
    maxValue: Int,
    step: Int,
    onValueChange: (Int) -> Unit,
    subtitle: String? = null,
    onFocused: () -> Unit = {},
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    showStepper: Boolean = true
) {
    val span = (maxValue - minValue).toFloat()
    val progress = if (span > 0f) (value - minValue).toFloat() / span else 0f

    SliderSettingsItemLayout(
        title = title,
        valueText = valueText,
        subtitle = subtitle,
        enabled = enabled,
        progressFraction = progress,
        sliderValue = value.toFloat(),
        sliderRange = minValue.toFloat()..maxValue.toFloat(),
        onSliderProgressChange = { target ->
            val newValue = target.roundToInt().coerceIn(minValue, maxValue)
            if (newValue != value) onValueChange(newValue)
        },
        onDecrease = {
            val newValue = (value - step).coerceAtLeast(minValue)
            if (newValue != value) onValueChange(newValue)
        },
        onIncrease = {
            val newValue = (value + step).coerceAtMost(maxValue)
            if (newValue != value) onValueChange(newValue)
        },
        onFocused = onFocused,
        modifier = modifier,
        showStepper = showStepper
    )
}

@Composable
internal fun SliderSettingsItem(
    title: String,
    values: List<Int>,
    selected: Int,
    valueText: String,
    onValueChange: (Int) -> Unit,
    subtitle: String? = null,
    onFocused: () -> Unit = {},
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    require(values.isNotEmpty()) { "SliderSettingsItem.values must not be empty" }

    val index = values.indexOf(selected).coerceAtLeast(0)
    val lastIndex = values.lastIndex
    val progress = if (lastIndex > 0) index.toFloat() / lastIndex.toFloat() else 0f

    SliderSettingsItemLayout(
        title = title,
        valueText = valueText,
        subtitle = subtitle,
        enabled = enabled,
        progressFraction = progress,
        sliderValue = index.toFloat(),
        sliderRange = 0f..lastIndex.toFloat(),
        onSliderProgressChange = { target ->
            val newValue = values[target.roundToInt().coerceIn(0, lastIndex)]
            if (newValue != selected) onValueChange(newValue)
        },
        onDecrease = {
            val newValue = values[(index - 1).coerceAtLeast(0)]
            if (newValue != selected) onValueChange(newValue)
        },
        onIncrease = {
            val newValue = values[(index + 1).coerceAtMost(lastIndex)]
            if (newValue != selected) onValueChange(newValue)
        },
        onFocused = onFocused,
        modifier = modifier
    )
}

@Composable
private fun SliderSettingsItemLayout(
    title: String,
    valueText: String,
    subtitle: String?,
    enabled: Boolean,
    progressFraction: Float,
    sliderValue: Float,
    sliderRange: ClosedFloatingPointRange<Float>,
    onSliderProgressChange: (Float) -> Unit,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier,
    showStepper: Boolean = true
) {
    val isRtl = isRtlLayout()
    KaiOption(
        name = title,
        explanation = subtitle,
        value = valueText.keepLtr(),
        explanationLines = 4,
        // Focusable even while it is off, so what it does can still be read.
        dimmed = !enabled,
        onClick = { },
        onFocus = { if (it) onFocused() },
        modifier = modifier
            .onKeyEvent { event ->
                if (!enabled) return@onKeyEvent false
                if (event.nativeKeyEvent.action != KeyEvent.ACTION_DOWN) return@onKeyEvent false
                when (event.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (isRtl) onIncrease() else onDecrease()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (isRtl) onDecrease() else onIncrease()
                        true
                    }
                    else -> false
                }
            }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(sliderValue, sliderRange)
                setProgress { target ->
                    onSliderProgressChange(target)
                    true
                }
            },
        below = { focused ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)
            ) {
                // Left and right move the value: the signs say so while the row has the focus.
                SliderSign(Icons.Default.Remove, visible = focused && enabled)
                KaiBar(
                    part = progressFraction,
                    height = 6.dp,
                    modifier = Modifier.weight(1f).alpha(if (enabled) 1f else 0.4f)
                )
                SliderSign(Icons.Default.Add, visible = focused && enabled)
            }
        }
    )
}

@Composable
private fun SliderSign(icon: ImageVector, visible: Boolean) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = kaiInk(),
        modifier = Modifier.size(15.dp).alpha(if (visible) 1f else 0.35f)
    )
}

@Composable
internal fun ColorSettingsItem(
    title: String,
    currentColor: Color,
    showTransparent: Boolean = false,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
    enabled: Boolean = true,
    subtitle: String? = null
) {
    KaiOption(
        name = title,
        explanation = subtitle,
        enabled = enabled,
        onClick = { if (enabled) onClick() },
        onFocus = { if (it) onFocused() },
        trailing = {
            val none = showTransparent || currentColor.alpha == 0f
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .then(
                        if (none) {
                            Modifier.background(Brush.linearGradient(listOf(Color.White, Color.Gray, Color.White)))
                        } else {
                            Modifier.background(currentColor)
                        }
                    )
                    .border(1.5.dp, kaiInk().copy(alpha = 0.45f), CircleShape)
            )
        }
    )
}
