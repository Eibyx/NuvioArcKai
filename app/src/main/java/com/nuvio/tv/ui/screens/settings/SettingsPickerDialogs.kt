@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.data.local.AVAILABLE_SUBTITLE_LANGUAGES
import com.nuvio.tv.data.local.AVAILABLE_TMDB_LANGUAGES
import com.nuvio.tv.data.local.AudioLanguageOption
import com.nuvio.tv.data.local.displayName
import com.nuvio.tv.domain.model.formatHexColor
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.kai.KaiBar
import com.nuvio.tv.ui.kai.KaiPressable
import com.nuvio.tv.ui.kai.KaiRound
import com.nuvio.tv.ui.kai.kaiInk
import com.nuvio.tv.ui.screens.detail.requestFocusAfterFrames
import com.nuvio.tv.ui.theme.NuvioTheme
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun LanguageSelectionDialog(
    title: String,
    selectedLanguage: String?,
    showNoneOption: Boolean,
    extraOptions: List<Pair<String, String>> = emptyList(),
    onLanguageSelected: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val tmdbTitle = stringResource(R.string.tmdb_language_dialog_title)
    val sortedLanguages = remember {
        val baseList = if (title == tmdbTitle) AVAILABLE_TMDB_LANGUAGES else AVAILABLE_SUBTITLE_LANGUAGES
        baseList.sortedBy { it.displayName.lowercase() }
    }
    val originalHint = stringResource(R.string.audio_lang_original_hint)
    val languageOptions: List<SettingsPickerOption<String?>> = buildList {
        if (showNoneOption) {
            add(SettingsPickerOption(null, stringResource(R.string.action_none)))
        }
        extraOptions.forEach { (code, name) ->
            add(SettingsPickerOption(
                code, name,
                description = if (code == AudioLanguageOption.ORIGINAL) originalHint else null,
                trailing = if (code == AudioLanguageOption.ORIGINAL) null else code.uppercase()
            ))
        }
        sortedLanguages.forEach { language ->
            add(SettingsPickerOption(language.code, language.displayName, trailing = language.code.uppercase()))
        }
    }

    SettingsSingleChoiceDialog(
        title = title,
        options = languageOptions,
        selectedValue = selectedLanguage,
        onOptionSelected = onLanguageSelected,
        onDismiss = onDismiss,
        width = 400.dp,
        maxHeight = 320.dp
    )
}

@Composable
internal fun ColorSelectionDialog(
    title: String,
    colors: List<Color>,
    selectedColor: Color,
    showTransparentOption: Boolean = false,
    onColorSelected: (Color) -> Unit,
    onDismiss: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    // The opacity stepper buttons are glyph-only, so they need their own names.
    val decreaseLabel = stringResource(R.string.cd_decrease)
    val increaseLabel = stringResource(R.string.cd_increase)

    val initialChip = colors.find { it.toArgb() == selectedColor.toArgb() }
        ?: colors.find { it.copy(alpha = 1f).toArgb() == selectedColor.copy(alpha = 1f).toArgb() }
        ?: colors.firstOrNull()
        ?: selectedColor
    val focusedColorIndex = colors.indexOfFirst { it.toArgb() == initialChip.toArgb() }
        .let { if (it >= 0) it else 0 }
    val colorListState = rememberLazyListState(initialFirstVisibleItemIndex = focusedColorIndex)
    var currentChipColor by remember { mutableStateOf(initialChip) }
    var alphaPercent by remember { mutableIntStateOf((selectedColor.alpha * 100f).roundToInt().coerceIn(0, 100)) }

    NuvioDialog(
        onDismiss = onDismiss,
        title = title,
        suppressFirstKeyUp = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
        ) {
            val firstColorFocusRequester = remember { FocusRequester() }
            LazyRow(
                state = colorListState,
                horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .settingsOptionRow(firstColorFocusRequester)
            ) {
                items(
                    count = colors.size,
                    key = { index -> colors[index].toArgb() }
                ) { index ->
                    val color = colors[index]
                    ColorOption(
                        color = color,
                        isSelected = color.toArgb() == currentChipColor.toArgb(),
                        isTransparent = color.alpha == 0f,
                        onClick = {
                            currentChipColor = color
                            if (color.alpha < 1f) {
                                alphaPercent = (color.alpha * 100f).roundToInt().coerceIn(0, 100)
                            }
                        },
                        modifier = if (index == focusedColorIndex) {
                            Modifier.focusRequester(focusRequester)
                        } else {
                            Modifier
                        }.then(
                            if (index == 0) {
                                Modifier.focusRequester(firstColorFocusRequester)
                            } else {
                                Modifier
                            }
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.sub_opacity),
                    style = MaterialTheme.typography.bodyMedium,
                    color = kaiInk().copy(alpha = 0.8f)
                )
                KaiRound(
                    icon = Icons.Default.Remove,
                    name = decreaseLabel,
                    showName = false,
                    size = 34.dp,
                    onClick = { alphaPercent = (alphaPercent - 10).coerceAtLeast(0) }
                )
                KaiBar(part = alphaPercent / 100f, height = 6.dp, modifier = Modifier.weight(1f))
                KaiRound(
                    icon = Icons.Default.Add,
                    name = increaseLabel,
                    showName = false,
                    size = 34.dp,
                    onClick = { alphaPercent = (alphaPercent + 10).coerceAtMost(100) }
                )
                Text(
                    text = "$alphaPercent %",
                    style = MaterialTheme.typography.bodyMedium,
                    color = kaiInk(),
                    modifier = Modifier.width(48.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            SettingsDialogActionRow {
                SettingsDialogActionButton(text = stringResource(R.string.action_cancel), onClick = onDismiss)
                SettingsDialogActionButton(
                    text = stringResource(R.string.action_apply),
                    onClick = { onColorSelected(currentChipColor.copy(alpha = alphaPercent / 100f)) },
                    primary = true
                )
            }
        }
    }

    LaunchedEffect(focusedColorIndex) {
        focusRequester.requestFocusAfterFrames()
    }
}

@Composable
internal fun ColorOption(
    color: Color,
    isSelected: Boolean,
    isTransparent: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // The swatch is a bare circle, so announce the colour itself (hex, like the theme picker).
    // Translucent swatches (e.g. the "transparent" option) keep their alpha in the label.
    val swatchColorLabel = if (color.alpha < 1f) {
        String.format(Locale.US, "#%08X", color.toArgb())
    } else {
        formatHexColor(color.toArgb() and 0xFFFFFF)
    }
    val swatchDescription = stringResource(R.string.cd_color_swatch, swatchColorLabel)

    KaiPressable(
        onClick = onClick,
        shape = CircleShape,
        focusedScale = 1.08f,
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .semantics {
                contentDescription = swatchDescription
                role = Role.RadioButton
                this.selected = isSelected
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .then(
                    if (isTransparent) {
                        Modifier.background(Brush.linearGradient(listOf(Color.White, Color.Gray, Color.White)))
                    } else {
                        Modifier.background(color)
                    }
                )
                .border(1.dp, kaiInk().copy(alpha = 0.35f), CircleShape)
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = if (isTransparent || color.luminance() > 0.55f) Color.Black else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
